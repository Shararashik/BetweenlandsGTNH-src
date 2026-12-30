package wod.blbackport.shield;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import mods.battlegear2.api.PlayerEventChild;
import mods.battlegear2.api.core.IBattlePlayer;
import mods.battlegear2.api.core.IInventoryPlayerBattle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

/** Battlegear 2: it handles stamina, angle and durability itself and posts ShieldBlockEvent. Only loaded with BG2. */
public final class Battlegear2Shields implements OffhandShields {

    @Override
    public ItemBLShield create(String name, ItemBLShield.Perk perk, float seconds, int durability, float decay, int ench, ItemStack repair) {
        return new ItemBLShieldBG2(name, perk, seconds, durability, decay, ench, repair);
    }

    @Override
    public void register() {
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    @Override
    public ItemStack blockingShield(EntityPlayer player) {
        if (!(player instanceof IBattlePlayer) || !((IBattlePlayer) player).battlegear2$isBlockingWithShield()) return null;
        if (!(player.inventory instanceof IInventoryPlayerBattle)) return null;
        ItemStack s = ((IInventoryPlayerBattle) player.inventory).battlegear2$getCurrentOffhandWeapon();
        return s != null && s.getItem() instanceof ItemBLShield ? s : null;
    }

    @Override
    public void clearOffhand(EntityPlayer player, ItemStack stack) {
        InventoryPlayer inv = player.inventory;
        if (inv instanceof IInventoryPlayerBattle && ((IInventoryPlayerBattle) inv).battlegear2$getCurrentOffhandWeapon() == stack) {
            ((IInventoryPlayerBattle) inv).battlegear2$setInventorySlotContents(inv.currentItem + IInventoryPlayerBattle.WEAPON_SETS, null, true);
        }
    }

    @Override
    public String blockSound(ItemStack shield) {
        return "battlegear2:shield";
    }

    public static final class Events {

        @SubscribeEvent
        public void onShieldBlock(PlayerEventChild.ShieldBlockEvent event) {
            if (event.entityPlayer.worldObj.isRemote || !(event.shield.getItem() instanceof ItemBLShield)) return;
            event.ammountRemaining = Math.max(event.ammountRemaining,
                    ShieldEvents.blocked(event.entityPlayer, event.shield, event.source, event.ammount));
        }
    }
}
