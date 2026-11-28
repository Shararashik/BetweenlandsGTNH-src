package wod.blbackport.shield;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import mods.battlegear2.api.PlayerEventChild;
import mods.battlegear2.api.core.IBattlePlayer;
import mods.battlegear2.api.core.IInventoryPlayerBattle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

/**
 * Shield perks on top of the Battlegear 2 blocking (BG2 handles stamina, angle, durability and posts ShieldBlockEvent):
 * Octine sets the attacker (immediate source) on fire for 4 s (1.12); Valonite returns 30% of the blocked melee damage
 * to the attacker and reflects arrows back (1.12 reflects any IProjectile; in 1.7.10 only arrows can be turned around:
 * thrown entities and fireballs act in their own impact code); Dentrothyst keeps out splash potions (1.12
 * SplashPotionEvent, absent in 1.7.10: harming is cancelled as an attack, other effects added by a potion that burst
 * within 4 blocks during the tick are taken back); Syrmorite blocks anything with an attacker while charging.
 */
public final class ShieldEvents {

    /** Living Weedwood: share of the blocked damage that still goes through (author: 9 s block, but blocks less). */
    public static final float LIVING_PASS = 0.4F;

    /** Living Weedwood breaks: the small mask stays in the hand (1.12 onShieldBreak; the slot is still BG2's offhand slot here). */
    @SubscribeEvent
    public void onDestroy(net.minecraftforge.event.entity.player.PlayerDestroyItemEvent event) {
        if (event.original == null || !(event.original.getItem() instanceof ItemBLShield) || ((ItemBLShield) event.original.getItem()).perk != ItemBLShield.Perk.LIVING) return;
        EntityPlayer p = event.entityPlayer;
        if (p.worldObj.isRemote || wod.blbackport.WoDBetweenlandsBackport.spiritTreeFaceSmallMask == null) return;
        ItemStack mask = new ItemStack(wod.blbackport.WoDBetweenlandsBackport.spiritTreeFaceSmallMask);
        int slot = p.inventory.currentItem;
        if (p.inventory.getStackInSlot(slot) == null) p.inventory.setInventorySlotContents(slot, mask);
        else if (!p.inventory.addItemStackToInventory(mask)) p.dropPlayerItemWithRandomChoice(mask, false); // addItemStackToInventory / dropPlayerItemWithRandomChoice
    }

    /**
     * Living Weedwood while blocking (1.12 ItemLivingWeedwoodShield.onUpdate): every 30..59 ticks spits sap (damage 4.5)
     * at the nearest hostile mob within 8 blocks (3 up/down) and 70 degrees of the look; now and then the face's sound.
     */
    private static void livingTick(EntityPlayer owner, ItemStack stack) {
        World world = owner.worldObj;
        net.minecraft.nbt.NBTTagCompound nbt = stack.getTagCompound();
        if (nbt == null) stack.setTagCompound(nbt = new net.minecraft.nbt.NBTTagCompound());
        int cd = nbt.getInteger("wodSpitCooldown");
        if (cd > 0) {
            nbt.setInteger("wodSpitCooldown", cd - 1);
        } else {
            nbt.setInteger("wodSpitCooldown", 30 + world.rand.nextInt(30));
            net.minecraft.util.Vec3 look = owner.getLookVec(); // getLookVec
            net.minecraft.util.Vec3 eyes = net.minecraft.util.Vec3.createVectorHelper(owner.posX, owner.posY + owner.getEyeHeight(), owner.posZ);
            EntityLivingBase target = null;
            for (Object o : world.getEntitiesWithinAABB(EntityLivingBase.class, owner.boundingBox.expand(8, 3, 8))) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (!(e instanceof net.minecraft.entity.monster.IMob) || !e.isEntityAlive()) continue;
                net.minecraft.util.Vec3 to = eyes.subtract(net.minecraft.util.Vec3.createVectorHelper(e.posX, e.posY + e.getEyeHeight(), e.posZ)).normalize(); // eyes -> e, normalize
                if (Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, look.dotProduct(to))))) > 70) continue; // dotProduct
                if (target == null || target.getDistanceToEntity(owner) > e.getDistanceToEntity(owner)) target = e;
            }
            if (target != null) {
                wod.blbackport.entity.spirit.EntitySapSpit spit = new wod.blbackport.entity.spirit.EntitySapSpit(world, owner, 4.5F);
                double side = -0.35D; // the shield is in the left hand
                double yawR = Math.toRadians(owner.renderYawOffset); // renderYawOffset
                double fx = -Math.sin(yawR), fz = Math.cos(yawR);
                spit.setPosition(owner.posX + fx * 0.9D - fz * side, owner.posY + owner.getEyeHeight() + look.yCoord * 0.5D - 0.4D, owner.posZ + fz * 0.9D + fx * side);
                double dx = target.posX - spit.posX, dz = target.posZ - spit.posZ;
                double dy = target.boundingBox.minY + target.height / 3.0F - spit.posY;
                double dist = Math.sqrt(dx * dx + dz * dz);
                spit.setThrowableHeading(dx, dy + dist * 0.2D, dz, 1.0F, 1.0F); // setThrowableHeading
                world.spawnEntityInWorld(spit);
                world.playSoundEffect(spit.posX, spit.posY, spit.posZ, wod.blbackport.WoDBetweenlandsBackport.MODID + ":spiritTreeFace.smallSpit", 1.0F, 1.0F);
            }
        }
        if (world.rand.nextInt(60) == 0) {
            world.playSoundEffect(owner.posX, owner.posY + owner.height / 2, owner.posZ, wod.blbackport.WoDBetweenlandsBackport.MODID + ":spiritTreeFace.smallLiving", 0.35F, 1.4F);
        }
    }

    /** The shield the player is blocking with (BG2 battle mode, offhand), or null. */
    public static ItemStack blockingShield(EntityPlayer player) {
        if (!(player instanceof IBattlePlayer) || !((IBattlePlayer) player).battlegear2$isBlockingWithShield()) return null;
        if (!(player.inventory instanceof IInventoryPlayerBattle)) return null;
        ItemStack s = ((IInventoryPlayerBattle) player.inventory).battlegear2$getCurrentOffhandWeapon();
        return s != null && s.getItem() instanceof ItemBLShield ? s : null;
    }

    public static ItemBLShield.Perk perk(ItemStack shield) {
        return shield == null ? ItemBLShield.Perk.NONE : ((ItemBLShield) shield.getItem()).perk;
    }

    /** BG2 shieldHook angle test: the attacker within the shield's block angle in front of the player. */
    static boolean inFront(EntityPlayer player, Entity opponent, float angle) {
        if (opponent == null) return true;
        double dx = opponent.posX - player.posX, dz = opponent.posZ - player.posZ;
        if (dx * dx + dz * dz < 1.0E-4D) return true;
        float yaw = MathHelper.wrapAngleTo180_float((float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - player.rotationYaw - 90.0F);
        return yaw < angle && yaw > -angle;
    }

    @SubscribeEvent
    public void onShieldBlock(PlayerEventChild.ShieldBlockEvent event) {
        EntityPlayer player = event.entityPlayer;
        if (player.worldObj.isRemote || !(event.shield.getItem() instanceof ItemBLShield)) return;
        ItemBLShield.Perk perk = perk(event.shield);
        Entity immediate = event.source.getSourceOfDamage(); // getSourceOfDamage
        Entity attacker = event.source.getEntity(); // getEntity
        if (perk == ItemBLShield.Perk.LIVING) {
            event.ammountRemaining = Math.max(event.ammountRemaining, event.ammount * LIVING_PASS);
        }
        if (perk == ItemBLShield.Perk.FIRE && immediate != null) {
            immediate.setFire(4); // setFire
        } else if (perk == ItemBLShield.Perk.REFLECT && attacker instanceof EntityLivingBase && attacker == immediate && attacker != player) {
            attacker.attackEntityFrom(DamageSource.causePlayerDamage(player), event.ammount * 0.3F); // causePlayerDamage
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAttack(LivingAttackEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer) || event.entityLiving.worldObj.isRemote) return;
        EntityPlayer player = (EntityPlayer) event.entityLiving;
        ItemStack shield = blockingShield(player);
        if (shield == null) return;
        ItemBLShield item = (ItemBLShield) shield.getItem();
        Entity immediate = event.source.getSourceOfDamage();
        if (item.perk == ItemBLShield.Perk.CHARGE && ShieldCharge.isCharging(player) && immediate != null) {
            event.setCanceled(true);
            return;
        }
        if (!item.canBlock(shield, event.source) || !inFront(player, event.source.getEntity() != null ? event.source.getEntity() : immediate,
                item.getBlockAngle(shield))) {
            return;
        }
        if (item.perk == ItemBLShield.Perk.SPLASH && immediate instanceof EntityPotion) {
            event.setCanceled(true); // instant harming
            return;
        }
        if (item.perk == ItemBLShield.Perk.REFLECT && immediate instanceof EntityArrow && !((EntityArrow) immediate).isDead) {
            EntityArrow arrow = (EntityArrow) immediate;
            Entity shooter = arrow.shootingEntity; // shootingEntity
            double speed = Math.sqrt(arrow.motionX * arrow.motionX + arrow.motionY * arrow.motionY + arrow.motionZ * arrow.motionZ);
            double dx, dy, dz;
            if (shooter != null && shooter != player) {
                dx = shooter.posX - arrow.posX;
                dy = shooter.posY + shooter.getEyeHeight() - arrow.posY;
                dz = shooter.posZ - arrow.posZ;
            } else {
                dx = -arrow.motionX;
                dy = -arrow.motionY;
                dz = -arrow.motionZ;
            }
            double len = Math.max(1.0E-4D, Math.sqrt(dx * dx + dy * dy + dz * dz));
            speed = Math.max(1.0D, speed * 1.2D);
            // EntityArrow multiplies the motion by -0.1 when the hit is refused (attackEntityFrom false): pre-scale by -10
            arrow.motionX = -10.0D * dx / len * speed;
            arrow.motionY = -10.0D * dy / len * speed;
            arrow.motionZ = -10.0D * dz / len * speed;
            arrow.shootingEntity = player;
            event.setCanceled(true);
            item.blockAnimation(player, event.ammount);
            shield.damageItem(1, player); // damageItem
        }
    }

    // ---- Dentrothyst: splash potions -------------------------------------------------------------------------------

    private final List<EntityPotion> potions = new ArrayList<EntityPotion>();
    private final Map<EntityPlayer, Map<Integer, PotionEffect>> snapshots = new HashMap<EntityPlayer, Map<Integer, PotionEffect>>();

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (!event.world.isRemote && event.entity instanceof EntityPotion) this.potions.add((EntityPotion) event.entity);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (world.isRemote) return;
        if (event.phase == TickEvent.Phase.START) {
            for (Object o : world.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                ItemStack s = blockingShield(p);
                if (perk(s) == ItemBLShield.Perk.LIVING) livingTick(p, s);
            }
            this.snapshots.clear();
            for (Object o : world.playerEntities) { // playerEntities
                EntityPlayer p = (EntityPlayer) o;
                if (perk(blockingShield(p)) != ItemBLShield.Perk.SPLASH) continue;
                Map<Integer, PotionEffect> effects = new HashMap<Integer, PotionEffect>();
                for (Object e : p.getActivePotionEffects()) { // getActivePotionEffects
                    PotionEffect pe = (PotionEffect) e;
                    effects.put(pe.getPotionID(), new PotionEffect(pe)); // getPotionID
                }
                this.snapshots.put(p, effects);
            }
            return;
        }
        for (Iterator<EntityPotion> it = this.potions.iterator(); it.hasNext(); ) {
            EntityPotion potion = it.next();
            if (potion.worldObj != world) continue;
            if (!potion.isDead) continue;
            it.remove();
            for (Map.Entry<EntityPlayer, Map<Integer, PotionEffect>> e : this.snapshots.entrySet()) {
                EntityPlayer p = e.getKey();
                if (p.worldObj != world || p.getDistanceSqToEntity(potion) > 4.0D * 4.0D) continue;
                revert(p, e.getValue());
            }
        }
        if (this.potions.size() > 256) this.potions.clear(); // potions of unloaded worlds
    }

    private static void revert(EntityPlayer p, Map<Integer, PotionEffect> before) {
        List<PotionEffect> now = new ArrayList<PotionEffect>();
        for (Object o : p.getActivePotionEffects()) now.add((PotionEffect) o);
        for (PotionEffect pe : now) {
            if (pe.getIsAmbient()) continue; // isAmbient (beacons)
            PotionEffect old = before.get(pe.getPotionID());
            boolean added = old == null || pe.getAmplifier() > old.getAmplifier() || pe.getDuration() > old.getDuration() + 1; // amplifier, duration
            if (!added) continue;
            p.removePotionEffect(pe.getPotionID()); // removePotionEffect
            if (old != null) p.addPotionEffect(new PotionEffect(old)); // addPotionEffect
        }
    }
}
