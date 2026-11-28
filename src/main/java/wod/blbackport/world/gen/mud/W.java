package wod.blbackport.world.gen.mud;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** World access for the ported generator (1.12 World methods on BlockPos / IBlockState). */
public final class W {
    private W() {}

    public static IBlockState get(World w, BlockPos p) {
        return IBlockState.of(w.getBlock(p.getX(), p.getY(), p.getZ()), w.getBlockMetadata(p.getX(), p.getY(), p.getZ()));
    }

    public static boolean isAir(World w, BlockPos p) {
        return w.isAirBlock(p.getX(), p.getY(), p.getZ());
    }

    public static void set(World w, BlockPos p, IBlockState s, int flags) {
        w.setBlock(p.getX(), p.getY(), p.getZ(), s.block, s.meta, flags);
    }

    public static TileEntity tile(World w, BlockPos p) {
        return w.getTileEntity(p.getX(), p.getY(), p.getZ());
    }

    public static void notify(World w, BlockPos p) {
        w.markBlockForUpdate(p.getX(), p.getY(), p.getZ());
    }

    public static boolean isLoaded(World w, BlockPos p) {
        return w.blockExists(p.getX(), p.getY(), p.getZ());
    }

    public static Block block(World w, BlockPos p) {
        return w.getBlock(p.getX(), p.getY(), p.getZ());
    }

    public static boolean isSideSolid(World w, BlockPos p, EnumFacing side) {
        return w.getBlock(p.getX(), p.getY(), p.getZ()).isSideSolid(w, p.getX(), p.getY(), p.getZ(), net.minecraftforge.common.util.ForgeDirection.getOrientation(side.getIndex()));
    }

    /** 1.12 IBlockState.isFullBlock: a full cube (here renderAsNormalBlock). */
    public static boolean isFullBlock(IBlockState s) {
        return !s.isAir() && s.block.renderAsNormalBlock();
    }

    /** 1.12 SoilHelper.canSustainPlant: grass and dirt surfaces, mud bricks, giant roots, mossy cragrock, mud brick shingles, mud tiles, compacted mud. */
    public static boolean canSustainPlant(IBlockState s) {
        Block b = s.block;
        net.minecraft.block.material.Material m = b.getMaterial();
        return m == net.minecraft.block.material.Material.grass || m == net.minecraft.block.material.Material.ground
                || b == thebetweenlands.blocks.BLBlockRegistry.mudBrick || b == wod.blbackport.WoDBetweenlandsBackport.giantRoot
                || (b == thebetweenlands.blocks.BLBlockRegistry.genericStone && s.meta >= 2) || b == wod.blbackport.content.BackportStone.mudBrickShingles
                || b == wod.blbackport.content.MudDungeonBlocks.mudTiles || b == wod.blbackport.WoDBetweenlandsBackport.compactedMud;
    }
}
