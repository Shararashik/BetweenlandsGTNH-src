package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;

/**
 * Log of the backported trees, like vanilla BlockLog: meta & 3 = type, meta & 12 = axis (0 y, 4 x, 8 z, 12 = bark on
 * all sides, 1.12 EnumAxis.NONE). Bark keeps its meta when placed and dropped (1.12 has bark as its own item). Holds
 * leaves like BlockLog (canSustainLeaves, decay of leaves around a broken log).
 */
public abstract class BlockBackportLog extends BlockRotatedPillar {

    protected BlockBackportLog(Material material, String name) {
        super(material);
        this.setHardness(2.0F);
        this.setStepSound(Block.soundTypeWood); // wood sound
        this.setCreativeTab(BLCreativeTabs.plants);
        this.setBlockName(wod.blbackport.WoDBetweenlandsBackport.MODID + "." + name);
        this.setHarvestLevel("axe", 0);
    }

    /** Types used by this log (meta & 3), for the creative tab. */
    protected abstract int[] types();

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hx, float hy, float hz, int meta) { // onBlockPlaced
        if ((meta & 12) == 12) return meta;
        return super.onBlockPlaced(world, x, y, z, side, hx, hy, hz, meta);
    }

    @Override
    public int damageDropped(int meta) { // damageDropped
        return (meta & 12) == 12 ? meta : meta & 3;
    }

    @Override
    protected ItemStack createStackedBlock(int meta) { // createStackedBlock (silk touch)
        return new ItemStack(Item.getItemFromBlock(this), 1, this.damageDropped(meta));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) { // getSubBlocks
        for (int t : this.types()) {
            list.add(new ItemStack(item, 1, t));
            list.add(new ItemStack(item, 1, t | 12));
        }
    }

    @Override
    public boolean canSustainLeaves(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean isWood(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) { // breakBlock, as BlockLog
        byte r = 4;
        int c = r + 1;
        if (world.checkChunksExist(x - c, y - c, z - c, x + c, y + c, z + c)) { // checkChunksExist
            for (int i = -r; i <= r; i++) {
                for (int j = -r; j <= r; j++) {
                    for (int k = -r; k <= r; k++) {
                        Block b = world.getBlock(x + i, y + j, z + k);
                        if (b.isLeaves(world, x + i, y + j, z + k)) b.beginLeavesDecay(world, x + i, y + j, z + k);
                    }
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
