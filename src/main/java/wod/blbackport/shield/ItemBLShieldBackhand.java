package wod.blbackport.shield;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * The shield with Backhand: held up with the use key, in the offhand or in the main hand, like a shield of newer versions.
 * Blocking, stamina and wear are in BackhandShields. Uses no Backhand class itself.
 */
public class ItemBLShieldBackhand extends ItemBLShield {

    public ItemBLShieldBackhand(String name, Perk perk, float blockSeconds, int durability, float damageDecay, int enchantability, ItemStack repair) {
        super(name, perk, blockSeconds, durability, damageDecay, enchantability, repair);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.block;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        // the raft first, but a sneaking player raises the shield next to water too
        if (this.perk == Perk.RAFT && !player.isSneaking() && EntityLurkerSkinRaft.tryPlace(stack, world, player)) return stack;
        if (BackhandShields.canRaise(player)) player.setItemInUse(stack, this.getMaxItemUseDuration(stack));
        return stack;
    }
}
