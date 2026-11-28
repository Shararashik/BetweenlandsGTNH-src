package wod.blbackport.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/** Right click logic of the 1.12 pebble piles (land and water): add a pebble from the hand or take one. */
final class PebblePiles {

    private PebblePiles() {
    }

    static boolean activate(World world, int x, int y, int z, EntityPlayer player, boolean water) {
        ItemStack held = player.getCurrentEquippedItem(); // getCurrentEquippedItem
        boolean pebble = held != null && held.getItem() == WoDBetweenlandsBackport.betweenstonePebble;
        if (!pebble && held != null) return false;
        if (world.isRemote) return true;
        int meta = world.getBlockMetadata(x, y, z);
        if (pebble) {
            if ((meta & 3) == 3) return false;
            if (!player.capabilities.isCreativeMode) held.stackSize--; // !capabilities.isCreativeMode
            world.setBlockMetadataWithNotify(x, y, z, meta + 1, 3); // setBlockMetadataWithNotify
        } else {
            BlockPebblePile.dropPebble(world, x, y, z);
            if ((meta & 3) == 0) {
                if (water) world.setBlock(x, y, z, BLBlockRegistry.swampWater, 0, 3);
                else world.setBlockToAir(x, y, z);
            } else {
                world.setBlockMetadataWithNotify(x, y, z, meta - 1, 3);
            }
        }
        return true;
    }
}
