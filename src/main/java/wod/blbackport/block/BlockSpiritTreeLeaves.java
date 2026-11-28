package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockLeavesSpiritTree, three blocks (top, middle, bottom) hanging in strands under the spirit tree branches: a
 * cross of two planes plus four side planes (the top one also a lid), drawn by {@link #renderId} (SpiritLeavesRenderer).
 * No collision, climbable, hit box 0.4..0.6. Middle and bottom need a top or middle strand block above, otherwise they
 * drop off (with no item). They do not decay (1.12 generates them with decay off). Drops: Spirit Fruit 1 in 140, nothing
 * else. Spirit butterflies of 1.12 (1 in 100 per random display tick) are not ported.
 */
public class BlockSpiritTreeLeaves extends Block {

    public static final int TOP = 0, MIDDLE = 1, BOTTOM = 2;
    public static int renderId = -1;
    public final int type;
    @SideOnly(Side.CLIENT)
    public IIcon topIcon;

    public BlockSpiritTreeLeaves(int type) {
        super(Material.leaves); // leaves
        this.type = type;
        String name = type == TOP ? "Top" : type == MIDDLE ? "Middle" : "Bottom";
        this.setHardness(0.2F);
        this.setStepSound(Block.soundTypeGrass); // soundTypeGrass
        this.setCreativeTab(BLCreativeTabs.plants);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".spiritTreeLeaves" + name);
        this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":spirit_tree/leaves_spirit_tree_" + name.toLowerCase());
        this.setBlockBounds(0.4F, 0.4F, 0.4F, 0.6F, 0.6F, 0.6F); // setBlockBounds
        this.setTickRandomly(true); // setTickRandomly
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        super.registerBlockIcons(reg);
        this.topIcon = this.type == TOP ? reg.registerIcon(WoDBetweenlandsBackport.MODID + ":spirit_tree/leaves_spirit_tree_top_top") : this.blockIcon;
    }

    public boolean canBlockStay(World world, int x, int y, int z) {
        if (this.type == TOP) return true;
        Block above = world.getBlock(x, y + 1, z);
        if (this.type == BOTTOM) return above == WoDBetweenlandsBackport.spiritTreeLeavesMiddle;
        return above == WoDBetweenlandsBackport.spiritTreeLeavesTop || above == WoDBetweenlandsBackport.spiritTreeLeavesMiddle;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) { // canPlaceBlockAt
        return super.canPlaceBlockAt(world, x, y, z) && this.canBlockStay(world, x, y, z);
    }

    private void checkAndDrop(World world, int x, int y, int z) {
        if (!world.isRemote && !this.canBlockStay(world, x, y, z)) {
            this.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0); // dropBlockAsItem
            world.setBlock(x, y, z, net.minecraft.init.Blocks.air, 0, 3);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) { // onNeighborBlockChange
        this.checkAndDrop(world, x, y, z);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) { // updateTick
        this.checkAndDrop(world, x, y, z);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        if (world.rand.nextInt(140) == 0 && WoDBetweenlandsBackport.spiritFruit != null) drops.add(new ItemStack(WoDBetweenlandsBackport.spiritFruit));
        return drops;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) { // getCollisionBoundingBoxFromPool
        return null;
    }

    @Override
    public boolean isLadder(IBlockAccess world, int x, int y, int z, EntityLivingBase entity) {
        return true;
    }

    @Override
    public boolean isLeaves(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean isOpaqueCube() { // isOpaqueCube
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() { // renderAsNormalBlock
        return false;
    }

    @Override
    public int getRenderType() { // getRenderType
        return renderId;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() { // getRenderBlockPass: cutout is pass 0
        return 0;
    }
}
