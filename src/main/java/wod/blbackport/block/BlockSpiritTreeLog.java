package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.WeedwoodBarkVariants;

/**
 * 1.12 log_spirit_tree (BlockLogBetweenlands, generated with axis NONE): the bark texture on all faces; by the position
 * random of 1.8+ models one block in 6 (weights 5 : 1) has one horizontal face carved (carved_1..3, rotated 0/90/180/270,
 * 12 equal choices). Wood, hardness 2, axe, does not burn (BL 1.12 wood does not; 0.42 crashed at start calling setFireInfo before registration); drops itself. Spreading rot of a defeated tree
 * (BlockSpreadingRottenLog) turns these into rotten bark.
 */
public class BlockSpiritTreeLog extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon[] carved;

    public BlockSpiritTreeLog() {
        super(Material.wood); // wood
        this.setHardness(2.0F);
        this.setStepSound(Block.soundTypeWood); // soundTypeWood
        this.setHarvestLevel("axe", 0);
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".spiritTreeLog");
        this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":spirit_tree/log_spirit_tree");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        super.registerBlockIcons(reg);
        this.carved = new IIcon[3];
        for (int i = 0; i < 3; i++) this.carved[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":spirit_tree/log_spirit_tree_carved_" + (i + 1));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) { // getIcon(world, ...)
        if (side < 2 || this.carved == null) return this.blockIcon;
        long h = WeedwoodBarkVariants.positionHash(x, y, z);
        if ((h >>> 16) % 6 != 5) return this.blockIcon;
        int choice = (int) ((h >>> 24) % 12); // texture = choice / 4, rotation = choice % 4
        // carved face "north" (side 2) rotated by y 0/90/180/270: north, east, south, west
        int[] rotated = {2, 5, 3, 4};
        return side == rotated[choice % 4] ? this.carved[choice / 4] : this.blockIcon;
    }

    @Override
    public boolean isWood(IBlockAccess world, int x, int y, int z) {
        return true;
    }
}
