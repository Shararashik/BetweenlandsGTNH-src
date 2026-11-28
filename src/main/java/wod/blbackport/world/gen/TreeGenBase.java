package wod.blbackport.world.gen;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

/**
 * The parts of the 1.12 WorldGenHelper the backported tree generators use, with width = depth = 0 (no recentering)
 * and rotation 0 only. Positions are int triples; "state" = block + meta.
 */
public abstract class TreeGenBase extends WorldGenerator {

    /** 1.12 EnumFacing.HORIZONTALS order: south, west, north, east (x, z offsets). */
    protected static final int[][] HORIZONTALS = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};

    protected TreeGenBase(boolean notify) {
        super(notify);
    }

    /** setBlockAndNotifyAdequately. */
    protected void set(World world, int x, int y, int z, Block block, int meta) {
        this.setBlockAndNotifyAdequately(world, x, y, z, block, meta);
    }

    protected static boolean air(World world, int x, int y, int z) {
        return world.isAirBlock(x, y, z);
    }

    /** 1.12 rotatedCubeCantReplace with rotation 0: true if any block in the box is unloaded or not replaceable. */
    protected static boolean cantReplace(World world, int x, int y, int z, int ox, int oy, int oz, int sx, int sy, int sz) {
        for (int yy = y + oy; yy < y + oy + sy; yy++) {
            for (int xx = x + ox; xx < x + ox + sx; xx++) {
                for (int zz = z + oz; zz < z + oz + sz; zz++) {
                    if (!world.blockExists(xx, yy, zz) // blockExists
                            || !world.getBlock(xx, yy, zz).isReplaceable(world, xx, yy, zz)) return true;
                }
            }
        }
        return false;
    }

    public interface PosPredicate {
        boolean test(int x, int y, int z);
    }

    public interface PosConsumer {
        void accept(int x, int y, int z);
    }

    /** 1.12 rotatedCubeVolume with rotation 0: places in the box where the predicate (if any) allows. */
    protected void cube(World world, PosPredicate pred, int x, int y, int z, int ox, int oy, int oz, Block block, int meta,
                        int sx, int sy, int sz, PosConsumer callback) {
        for (int yy = y + oy; yy < y + oy + sy; yy++) {
            for (int xx = x + ox; xx < x + ox + sx; xx++) {
                for (int zz = z + oz; zz < z + oz + sz; zz++) {
                    if (pred == null || pred.test(xx, yy, zz)) {
                        this.set(world, xx, yy, zz, block, meta);
                        if (callback != null) callback.accept(xx, yy, zz);
                    }
                }
            }
        }
    }

    /** Vine meta bit (BlockVine / BL poison ivy) for the side the vine leans on: south 1, west 2, north 4, east 8. */
    protected static int vineBit(int dx, int dz) {
        if (dz > 0) return 1;
        if (dx < 0) return 2;
        if (dz < 0) return 4;
        return 8;
    }
}
