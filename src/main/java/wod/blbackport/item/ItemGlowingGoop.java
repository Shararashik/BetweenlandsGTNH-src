package wod.blbackport.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import wod.blbackport.entity.EntityGlowingGoop;

/**
 * 1.12 ItemGlowingGoop: placed on a face like a block, or held (right click in the air) and released after more than
 * a second to throw it; where it lands on a solid face it sticks as a goop block. The 1.12 amphibious armour charge
 * check is not ported.
 */
public class ItemGlowingGoop extends ItemBlock {

    public ItemGlowingGoop(Block block) {
        super(block);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) { // getMaxItemUseDuration
        return 72000;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) { // getItemUseAction
        return EnumAction.bow;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) { // onItemRightClick (air)
        player.setItemInUse(stack, this.getMaxItemUseDuration(stack)); // setItemInUse
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) { // onPlayerStoppedUsing
        if (world.isRemote || this.getMaxItemUseDuration(stack) - timeLeft <= 20) return;
        EntityGlowingGoop goop = new EntityGlowingGoop(world, player);
        world.spawnEntityInWorld(goop);
        world.playSoundAtEntity(player, "random.bow", 1.0F, 0.6F);
        if (!player.capabilities.isCreativeMode) --stack.stackSize;
    }
}
