package wod.blbackport.item;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 ItemMisc BETWEENSTONE_PEBBLE: placing it makes a pebble pile, in swamp water the underwater pile; a random half
 * of new piles get the plant variant (1.12 getStateForPlacement). Adding to an existing pile is done by the pile block.
 */
public class ItemBetweenstonePebble extends Item {

    public ItemBetweenstonePebble() {
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".betweenstonePebble");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":betweenstone_pebble");
        this.setCreativeTab(BLCreativeTabs.items);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
                                float hx, float hy, float hz) { // onItemUse
        Block clicked = world.getBlock(x, y, z);
        if (!clicked.isReplaceable(world, x, y, z)) {
            switch (side) {
                case 0: y--; break;
                case 1: y++; break;
                case 2: z--; break;
                case 3: z++; break;
                case 4: x--; break;
                default: x++; break;
            }
        }
        Block there = world.getBlock(x, y, z);
        Block pile;
        if (there.getMaterial() == Material.water) {
            if (there != BLBlockRegistry.swampWater || world.getBlockMetadata(x, y, z) != 0) return false;
            pile = WoDBetweenlandsBackport.pebblePileWater;
        } else {
            pile = WoDBetweenlandsBackport.pebblePile;
        }
        if (stack.stackSize <= 0 || !player.canPlayerEdit(x, y, z, side, stack)) return false; // canPlayerEdit
        if (!pile.canPlaceBlockAt(world, x, y, z)) return false;
        if (pile == WoDBetweenlandsBackport.pebblePile && !world.canPlaceEntityOnSide(pile, x, y, z, false, side, player, stack)) return false;
        if (world.isRemote) return true;
        if (world.setBlock(x, y, z, pile, world.rand.nextBoolean() ? 4 : 0, 3)) {
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, pile.stepSound.func_150496_b(),
                    (pile.stepSound.getVolume() + 1.0F) / 2.0F, pile.stepSound.getPitch() * 0.8F); // playSound place
            stack.stackSize--;
        }
        return true;
    }
}
