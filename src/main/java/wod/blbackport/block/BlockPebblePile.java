package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockBetweenstonePebblePile (land). Meta = EnumPileType: 0..3 one..four pebbles, 4..7 the same with plants.
 * Right click with a pebble adds one, with an empty hand takes one; drops 1 + count pebbles. Random XZ offset like
 * 1.12 (EnumOffsetType.XZ). No item block: placed by the Betweenstone Pebble item.
 */
public class BlockPebblePile extends Block {

    public static int renderId = -1;

    /** 1.12 AABB_1..4_STONE half sizes (x/z), height 3 px. */
    private static final float[] HALF = {0.25F, 0.25F, 0.3125F, 0.375F};

    @SideOnly(Side.CLIENT)
    public IIcon sheet;

    public BlockPebblePile() {
        super(Material.ground); // ground
        this.setHardness(0.5F); // hardness
        this.setResistance(2.0F); // resistance
        this.setStepSound(Block.soundTypeStone); // stone sound
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".betweenstonePebblePile");
    }

    /** 1.12 Block.getOffset for EnumOffsetType.XZ, {x, z}. */
    public static float[] offset(int x, int z) {
        long h = wod.blbackport.util.PosRandom.hash(x, 0, z);
        return new float[]{((float) (h >> 16 & 15L) / 15.0F - 0.5F) * 0.5F, ((float) (h >> 24 & 15L) / 15.0F - 0.5F) * 0.5F};
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) { // setBlockBoundsBasedOnState
        float h = HALF[world.getBlockMetadata(x, y, z) & 3];
        float[] o = offset(x, z);
        this.setBlockBounds(0.5F - h + o[0], 0.0F, 0.5F - h + o[1], 0.5F + h + o[0], 0.1875F, 0.5F + h + o[1]);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) { // getCollisionBoundingBoxFromPool
        this.setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public void setBlockBoundsForItemRender() { // setBlockBoundsForItemRender
        this.setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 0.1875F, 0.75F);
    }

    @Override
    public boolean isOpaqueCube() { return false; } // isOpaqueCube

    @Override
    public boolean renderAsNormalBlock() { return false; } // renderAsNormalBlock

    @Override
    public int getRenderType() { return renderId; } // getRenderType

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) { // registerBlockIcons
        this.sheet = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":betweenstone_pebble_pile");
        this.blockIcon = this.sheet; // blockIcon (break particles)
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) { // canPlaceBlockAt
        return world.getBlock(x, y, z).isReplaceable(world, x, y, z) && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) { // onNeighborBlockChange
        if (world.isAirBlock(x, y - 1, z)) { // isAirBlock
            this.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0); // dropBlockAsItem
            world.setBlockToAir(x, y, z); // setBlockToAir
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy, float hz) {
        return PebblePiles.activate(world, x, y, z, player, false);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        drops.add(new ItemStack(WoDBetweenlandsBackport.betweenstonePebble, 1 + (meta & 3)));
        return drops;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(WoDBetweenlandsBackport.betweenstonePebble);
    }

    /** Server side helper shared with the water pile. */
    static void dropPebble(World world, int x, int y, int z) {
        EntityItem item = new EntityItem(world, x + 0.5, y + 1.0, z + 0.5, new ItemStack(WoDBetweenlandsBackport.betweenstonePebble));
        item.motionX = item.motionY = item.motionZ = 0.0; // motion
        world.spawnEntityInWorld(item); // spawnEntityInWorld
    }
}
