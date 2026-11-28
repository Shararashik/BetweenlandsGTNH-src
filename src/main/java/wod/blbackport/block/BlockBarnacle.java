package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.terrain.BlockSwampWater;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockBarnacle_1_2 / BlockBarnacle_3_4: a barnacle cluster under swamp water, attached to a solid face. Built
 * like the underwater pebble pile (non-spreading BlockSwampWater + IWaterRenderer). Two blocks as in 1.12: early
 * (stages 1-2) and late (3-4). Meta = stageInBlock * 6 + attachSide (ForgeDirection index of the block it sits on).
 * Grows only on a tarred Hearthgrove log: a tick every 100 game ticks, a quarter chance to advance. Stage 4 drops 1-2
 * larvae and Barnacle Flesh, earlier stages one larva. Breaking leaves swamp water.
 */
public class BlockBarnacle extends BlockSwampWater {

    private final boolean late;

    @SideOnly(Side.CLIENT)
    public static IIcon[] sheets;

    public BlockBarnacle(boolean late) {
        super(registerFluid(late), Material.water);
        this.late = late;
        this.setHardness(0.2F);
        this.setStepSound(Block.soundTypeStone);
        this.setBlockName(WoDBetweenlandsBackport.MODID + (late ? ".barnacleLate" : ".barnacle"));
        this.canSpread = false;
        this.hasBoundingBox = true;
        this.canReplenish = false;
    }

    private static Fluid registerFluid(boolean late) {
        Fluid f = new Fluid(late ? "wodblbackport.swampWaterBarnacleLate" : "wodblbackport.swampWaterBarnacle")
                .setDensity(1000).setViscosity(1000);
        FluidRegistry.registerFluid(f);
        return f;
    }

    /** Overall growth stage 0..3. */
    public int stage(int meta) {
        return (this.late ? 2 : 0) + Math.min(meta / 6, 1);
    }

    public static int attachSide(int meta) {
        return meta % 6;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) { // registerBlockIcons
        if (sheets == null) sheets = new IIcon[4];
        for (int i = 0; i < 4; i++) sheets[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":barnacle_" + (i + 1));
        this.setSpecialRenderer(new wod.blbackport.client.render.WaterBarnacleRenderer(this));
        super.registerBlockIcons(reg);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) { // setBlockBoundsBasedOnState
        float[] b = {0.125F, 0.125F, 0.125F, 0.875F, 0.875F, 0.875F};
        switch (attachSide(world.getBlockMetadata(x, y, z))) {
            case 0: b[1] = 0.0F; b[4] = 0.25F; break;
            case 1: b[1] = 0.75F; b[4] = 1.0F; break;
            case 2: b[2] = 0.0F; b[5] = 0.25F; break;
            case 3: b[2] = 0.75F; b[5] = 1.0F; break;
            case 4: b[0] = 0.0F; b[3] = 0.25F; break;
            default: b[0] = 0.75F; b[3] = 1.0F; break;
        }
        this.setBlockBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    /**
     * 1.12 canPlaceBlock asks for an opaque cube with a solid face. BL 1.7.10 mud (the floor and shores of Deep Waters)
     * is a full block with solid faces but isOpaqueCube = false, so here a full block (renderAsNormalBlock) with a
     * solid face towards the barnacle is enough; glass and leaves still do not count (their sides are not solid).
     */
    public static boolean canAttach(World world, int x, int y, int z, int side) {
        ForgeDirection d = ForgeDirection.getOrientation(side);
        int ax = x + d.offsetX, ay = y + d.offsetY, az = z + d.offsetZ;
        Block b = world.getBlock(ax, ay, az);
        return b.renderAsNormalBlock() && b.isSideSolid(world, ax, ay, az, d.getOpposite());
    }

    private static boolean onTarredHearthgrove(World world, int x, int y, int z, int meta) {
        ForgeDirection d = ForgeDirection.getOrientation(attachSide(meta));
        int ax = x + d.offsetX, ay = y + d.offsetY, az = z + d.offsetZ;
        return world.getBlock(ax, ay, az) == WoDBetweenlandsBackport.hearthgroveLog
                && BlockHearthgroveLog.isTarred(world.getBlockMetadata(ax, ay, az));
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) { // onBlockAdded
        super.onBlockAdded(world, x, y, z);
        if (!world.isRemote && onTarredHearthgrove(world, x, y, z, world.getBlockMetadata(x, y, z))) {
            world.scheduleBlockUpdate(x, y, z, this, 100); // scheduleBlockUpdate
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) { // updateTick
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (this.stage(meta) >= 3 || !onTarredHearthgrove(world, x, y, z, meta)) return;
        if (world.rand.nextInt(4) == 0) {
            int side = attachSide(meta);
            if (meta < 6) {
                world.setBlockMetadataWithNotify(x, y, z, side + 6, 2);
            } else {
                world.setBlock(x, y, z, WoDBetweenlandsBackport.barnacleLate, side, 2);
                return; // the late block schedules itself in onBlockAdded
            }
        }
        world.scheduleBlockUpdate(x, y, z, this, 100);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) { // onNeighborBlockChange
        int meta = world.getBlockMetadata(x, y, z);
        if (!canAttach(world, x, y, z, attachSide(meta))) {
            this.dropBlockAsItem(world, x, y, z, meta, 0);
            world.setBlock(x, y, z, BLBlockRegistry.swampWater, 0, 3);
        } else if (!world.isRemote && this.stage(meta) < 3 && onTarredHearthgrove(world, x, y, z, meta)) {
            world.scheduleBlockUpdate(x, y, z, this, 100);
        }
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        return world.setBlock(x, y, z, BLBlockRegistry.swampWater, 0, 3);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        if (this.stage(meta) == 3) {
            if (world.rand.nextBoolean()) drops.add(new ItemStack(WoDBetweenlandsBackport.barnacleLarvae));
            drops.add(new ItemStack(WoDBetweenlandsBackport.barnacleLarvae));
            drops.add(new ItemStack(WoDBetweenlandsBackport.barnacleFlesh));
        } else {
            drops.add(new ItemStack(WoDBetweenlandsBackport.barnacleLarvae));
        }
        return drops;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(WoDBetweenlandsBackport.barnacleLarvae);
    }
}
