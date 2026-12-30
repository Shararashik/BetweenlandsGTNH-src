package wod.blbackport.shield;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** What the shields need from the mod that gives the player an offhand: Battlegear2Shields or BackhandShields. */
interface OffhandShields {

    ItemBLShield create(String name, ItemBLShield.Perk perk, float seconds, int durability, float decay, int ench, ItemStack repair);

    /** Event handlers of this offhand mod only. */
    void register();

    /** The shield the player is blocking with, or null. Both sides. */
    ItemStack blockingShield(EntityPlayer player);

    /** Empties the offhand if it holds exactly this stack. */
    void clearOffhand(EntityPlayer player, ItemStack stack);

    String blockSound(ItemStack shield);
}
