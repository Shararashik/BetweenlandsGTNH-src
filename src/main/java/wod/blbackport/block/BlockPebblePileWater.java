package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.terrain.BlockSwampWater;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockBetweenstonePebblePileWater: a pebble pile standing in swamp water. Built like the 1.7.10 underwater
 * plants (BlockWaterWeeds): a non-spreading BlockSwampWater with its own fluid and a special renderer that draws the
 * pebbles, BL's water renderer draws the water around them. Meta = pile type as on land (no level: the block does
 * not spread, getQuantaValue is always full). Breaking or emptying it leaves swamp water.
 */
public class BlockPebblePileWater extends BlockSwampWater {

    public static final Fluid FLUID = new Fluid("wodblbackport.swampWaterPebblePile").setDensity(1000).setViscosity(1000)
            .setUnlocalizedName("swampWaterPebblePile");

    private static final float[] HALF = {0.25F, 0.25F, 0.3125F, 0.375F};

    @SideOnly(Side.CLIENT)
    public IIcon sheet;

    public BlockPebblePileWater() {
        super(registerFluid(), Material.water); // water
        this.setHardness(0.5F);
        this.setStepSound(Block.soundTypeStone);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".betweenstonePebblePileWater");
        this.canSpread = false;
        this.hasBoundingBox = true; // selectable
        this.canReplenish = false;
    }

    private static Fluid registerFluid() {
        FluidRegistry.registerFluid(FLUID);
        return FLUID;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.sheet = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":betweenstone_pebble_pile_water");
        this.setSpecialRenderer(new wod.blbackport.client.render.WaterPebblePileRenderer(this));
        super.registerBlockIcons(reg);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) { // setBlockBoundsBasedOnState
        float h = HALF[world.getBlockMetadata(x, y, z) & 3];
        this.setBlockBounds(0.5F - h, 0.0F, 0.5F - h, 0.5F + h, 0.1875F, 0.5F + h);
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) { // canPlaceBlockAt
        return World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) { // onNeighborBlockChange
        super.onNeighborBlockChange(world, x, y, z, neighbor);
        if (!World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)) {
            this.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlock(x, y, z, BLBlockRegistry.swampWater, 0, 3);
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy, float hz) {
        return PebblePiles.activate(world, x, y, z, player, true);
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        return world.setBlock(x, y, z, BLBlockRegistry.swampWater, 0, 3);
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
}
