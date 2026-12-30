package wod.blbackport.shield;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.network.BLBNetwork;
import xonin.backhand.api.core.BackhandUtils;

/**
 * Backhand: it only gives the player an offhand, so blocking is done here, with the rules of the Battlegear 2 shields the
 * stats were made for. A raised shield (item in use) takes stamina 1 / (block time x 20) a tick, a blocked hit takes its
 * damage x the shield's rate; at 0 the shield drops and cannot be raised until EXHAUSTED_UNTIL; stamina comes back while
 * it is down. A hit from within the block angle is blocked whole (Living Weedwood lets its share through) and wears the
 * shield by its damage. Both sides count, the server's value goes to the player with every block. Only loaded with Backhand.
 */
public final class BackhandShields implements OffhandShields {

    public static final float EXHAUSTED_UNTIL = 0.25F;

    /** getItemInUse is client only in 1.7.10. */
    private static final Field ITEM_IN_USE = ReflectionHelper.findField(EntityPlayer.class, "itemInUse", "field_71074_e");
    private static final Map<EntityPlayer, Stamina> SERVER = new WeakHashMap<EntityPlayer, Stamina>();
    private static final Map<EntityPlayer, Stamina> CLIENT = new WeakHashMap<EntityPlayer, Stamina>();
    /** From the network thread, taken on the client's next tick. */
    public static volatile Stamina received;

    public static final class Stamina {
        public float value = 1.0F;
        public boolean exhausted;
        float recovery = 0.01F;

        public Stamina() {}

        public Stamina(float value, boolean exhausted) {
            this.value = value;
            this.exhausted = exhausted;
        }
    }

    public static Stamina stamina(EntityPlayer player) {
        Map<EntityPlayer, Stamina> map = player.worldObj.isRemote ? CLIENT : SERVER;
        Stamina s = map.get(player);
        if (s == null) map.put(player, s = new Stamina());
        return s;
    }

    static ItemStack inUse(EntityPlayer player) {
        try {
            return (ItemStack) ITEM_IN_USE.get(player);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean canRaise(EntityPlayer player) {
        Stamina s = stamina(player);
        if (!s.exhausted) return true;
        if (!player.worldObj.isRemote) sync(player, s); // the client raised it: its count is ahead
        return false;
    }

    private static void sync(EntityPlayer player, Stamina s) {
        if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
            BLBNetwork.channel.sendTo(new BLBNetwork.ShieldStamina(s.value, s.exhausted), (EntityPlayerMP) player);
        }
    }

    @Override
    public ItemBLShield create(String name, ItemBLShield.Perk perk, float seconds, int durability, float decay, int ench, ItemStack repair) {
        return new ItemBLShieldBackhand(name, perk, seconds, durability, decay, ench, repair);
    }

    @Override
    public void register() {
        Events events = new Events();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance().bus().register(events);
    }

    @Override
    public ItemStack blockingShield(EntityPlayer player) {
        ItemStack s = inUse(player);
        return s != null && s.getItem() instanceof ItemBLShield ? s : null;
    }

    @Override
    public void clearOffhand(EntityPlayer player, ItemStack stack) {
        if (BackhandUtils.getOffhandItem(player) == stack) BackhandUtils.setPlayerOffhandItem(player, null);
    }

    @Override
    public String blockSound(ItemStack shield) {
        ItemBLShield.Perk perk = ((ItemBLShield) shield.getItem()).perk;
        return perk == ItemBLShield.Perk.FIRE || perk == ItemBLShield.Perk.CHARGE || perk == ItemBLShield.Perk.REFLECT
                ? "mob.zombie.metal" : "mob.zombie.wood";
    }

    public static final class Events {

        @SubscribeEvent
        public void onPlayerTick(TickEvent.PlayerTickEvent event) {
            EntityPlayer p = event.player;
            boolean client = p.worldObj.isRemote;
            if (client && !WoDBetweenlandsBackport.proxy.isLocalPlayer(p)) return;
            ItemStack shield = BLShields.blockingShield(p);
            if (event.phase == TickEvent.Phase.START) {
                if (client && shield != null) keepRaised(p, shield);
                return;
            }
            Stamina s = stamina(p);
            if (client) {
                Stamina r = received;
                if (r != null) {
                    received = null;
                    s.value = r.value;
                    s.exhausted = r.exhausted;
                }
            }
            if (shield == null) {
                s.value = Math.min(1.0F, s.value + s.recovery);
                if (s.value >= EXHAUSTED_UNTIL) s.exhausted = false;
                return;
            }
            ItemBLShield item = (ItemBLShield) shield.getItem();
            s.recovery = item.getRecoveryRate(shield);
            if (!s.exhausted && !p.capabilities.isCreativeMode) s.value -= item.getDecayRate(shield);
            if (s.value <= 0.0F || s.exhausted) exhaust(p, s);
        }

        /**
         * A changed stack (wear) comes back from the server as a new object, and 1.7.10 stops using an item whose stack is
         * not the held one any more, without telling the server. The use goes on with the new stack.
         */
        private static void keepRaised(EntityPlayer p, ItemStack shield) {
            ItemStack offhand = BackhandUtils.getOffhandItem(p), main = p.inventory.getCurrentItem();
            if (shield == offhand || shield == main) return;
            boolean off = BackhandShieldsClient.offhandInUse(p);
            ItemStack now = off ? offhand : main;
            if (now != null && now.getItem() == shield.getItem()) p.setItemInUse(now, BackhandShieldsClient.useCount(p));
        }

        private static void exhaust(EntityPlayer p, Stamina s) {
            s.value = Math.max(0.0F, s.value);
            s.exhausted = true;
            if (p.worldObj.isRemote) {
                BackhandShieldsClient.release(p);
            } else {
                p.stopUsingItem();
                sync(p, s);
            }
        }

        /** As the Battlegear 2 shieldHook; here only what comes from somebody or explodes, not cactus or lava (1.12). */
        @SubscribeEvent
        public void onHurt(LivingHurtEvent event) {
            if (!(event.entityLiving instanceof EntityPlayer) || event.entityLiving.worldObj.isRemote || event.ammount <= 0.0F) return;
            EntityPlayer p = (EntityPlayer) event.entityLiving;
            ItemStack shield = BLShields.blockingShield(p);
            if (shield == null) return;
            ItemBLShield item = (ItemBLShield) shield.getItem();
            DamageSource source = event.source;
            Entity from = source.getEntity() != null ? source.getEntity() : source.getSourceOfDamage();
            if (from == null && !source.isExplosion()) return;
            if (!item.canBlock(shield, source) || !ShieldEvents.inFront(p, from, item.getBlockAngle(shield))) return;

            float amount = event.ammount;
            float through = ShieldEvents.blocked(p, shield, source, amount);
            item.blockAnimation(p, amount);
            Stamina s = stamina(p);
            if (!p.capabilities.isCreativeMode) {
                s.value -= item.getDamageDecayRate(shield, amount);
                wear(p, shield, Math.round(amount));
            }
            if (through > 0.0F) event.ammount = through; else event.setCanceled(true);
            if (s.value <= 0.0F) exhaust(p, s); else sync(p, s);
        }

        private static void wear(EntityPlayer p, ItemStack shield, int amount) {
            if (amount <= 0) return;
            ItemStack before = shield.copy();
            shield.damageItem(amount, p);
            if (shield.stackSize > 0) return;
            p.clearItemInUse();
            if (BackhandUtils.getOffhandItem(p) == shield) {
                BackhandUtils.setPlayerOffhandItem(p, null);
                // PlayerDestroyItemEvent handlers look at the current slot
                BackhandUtils.useOffhandItem(p, false, () -> ForgeEventFactory.onPlayerDestroyItem(p, before));
            } else {
                if (p.inventory.getCurrentItem() == shield) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                ForgeEventFactory.onPlayerDestroyItem(p, before);
            }
        }

        /** Vanilla halves every hit on a player in a blocking pose, (1 + damage) / 2, also from behind: not with a shield. */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onHurtLast(LivingHurtEvent event) {
            if (!(event.entityLiving instanceof EntityPlayer) || event.source.isUnblockable() || event.ammount <= 0.0F) return;
            if (BLShields.blockingShield((EntityPlayer) event.entityLiving) == null) return;
            event.ammount = Math.max(0.01F, event.ammount * 2.0F - 1.0F);
        }
    }
}
