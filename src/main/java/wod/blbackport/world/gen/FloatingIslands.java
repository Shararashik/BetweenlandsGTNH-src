package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.world.BiomeRaisedIsles;

/**
 * Port of the 3.9.6 MapGenFloatingIslands (Raised Isles): as a MapGenBase with range 5, every chunk looks at the
 * chunks around; in a Raised Isles chunk (1 in 80) an island centre is placed 145..184 (1.12 layers; here 40 lower,
 * 105..144), 3..6 giant roots from the ground under it up to it, 1 root to another island and 0..2 small roots on it.
 * Islands within 52 blocks of the chunk are drawn into its block arrays: overlapping ellipses with Perlin noise,
 * swamp grass/dirt over betweenstone or a mossy cragrock crown, sometimes a pond, hanging roots and hangers below; the
 * ground under the island is dug out as deep as the island's underside and filled with swamp water below the 1.12
 * water level (120, here 80). The 3.9.6 "floating_island" location (invisible, for its own systems) is not ported.
 * Runs in the chunk-array hook of the giant roots (MixinBLChunkProviderGiantRoots), before them.
 */
public final class FloatingIslands {

    private static final int RANGE = 5, Y_SHIFT = 120 - WorldProviderBetweenlands.LAYER_HEIGHT;
    /** Lowest island centre (1.12: 145). */
    public static final int ISLAND_MIN_Y = 145 - Y_SHIFT;

    private static long noiseSeed = Long.MIN_VALUE;
    private static NoiseGeneratorPerlin islandNoiseGen, cragNoiseGen;

    private FloatingIslands() {}

    public static void generate(World world, int chunkX, int chunkZ, Block[] blocks, byte[] metas) {
        if (BiomeRaisedIsles.instance == null || blocks == null || metas == null || blocks.length != 65536) return;
        long seed = world.getSeed();
        synchronized (FloatingIslands.class) {
            if (seed != noiseSeed) {
                Random rng = new Random(seed);
                islandNoiseGen = new NoiseGeneratorPerlin(rng, 3);
                cragNoiseGen = new NoiseGeneratorPerlin(rng, 5);
                noiseSeed = seed;
            }
        }
        List<int[]> islands = new ArrayList<int[]>();
        List<GiantRoots.Root> roots = new ArrayList<GiantRoots.Root>();
        Random rand = new Random(seed);
        long a = rand.nextLong(), b = rand.nextLong();
        for (int x = chunkX - RANGE; x <= chunkX + RANGE; x++) {
            for (int z = chunkZ - RANGE; z <= chunkZ + RANGE; z++) {
                rand.setSeed((long) x * a ^ (long) z * b ^ seed);
                recursiveGenerate(world, rand, x, z, islands, roots);
            }
        }
        if (islands.isEmpty() && roots.isEmpty()) return;
        GiantRoots.Primer p = new GiantRoots.Primer(blocks, metas, chunkX, chunkZ);
        for (int[] c : islands) {
            double dx = c[0] - chunkX * 16, dz = c[2] - chunkZ * 16;
            if (Math.sqrt(dx * dx + dz * dz) <= 52.0D) { // BlockPos.getDistance(x * 16, y, z * 16)
                Random r = new Random();
                r.setSeed((long) (c[0] ^ c[1] ^ c[2]) ^ seed);
                generateIsland(c, r, chunkX, chunkZ, p);
            }
        }
        int[] bounds = {chunkX * 16, 0, chunkZ * 16, chunkX * 16 + 15, 256, chunkZ * 16 + 15};
        for (GiantRoots.Root root : roots) {
            root.bounds = bounds;
            Random r = new Random();
            r.setSeed(root.start[0] ^ root.start[1] ^ root.start[2] ^ seed);
            root.generate(p, chunkX, chunkZ, r);
        }
    }

    private static void recursiveGenerate(World world, Random rand, int chunkX, int chunkZ, List<int[]> islands, List<GiantRoots.Root> roots) {
        if (rand.nextInt(80) != 0) return;
        int inX = rand.nextInt(16), inZ = rand.nextInt(16);
        if (world.getWorldChunkManager().getBiomeGenAt(chunkX * 16 + inX, chunkZ * 16 + inZ) != BiomeRaisedIsles.instance) return; // getBiomeGenAt
        List<int[]> surfaceStarts = new ArrayList<int[]>(), islandStarts = new ArrayList<int[]>();
        int[] c = {chunkX * 16 + inX, 145 + rand.nextInt(40) - Y_SHIFT, chunkZ * 16 + inZ};
        int numRoots = rand.nextInt(4) + 3;
        for (int i = 0; i < numRoots; i++) {
            int spread = (i + 1) * 5 + 10;
            surfaceStarts.add(new int[]{c[0] + rand.nextInt(spread) - spread / 2, c[1] - 6, c[2] + rand.nextInt(spread) - spread / 2});
        }
        islandStarts.add(new int[]{c[0] + rand.nextInt(32) - 16, c[1] + 1, c[2] + rand.nextInt(32) - 16});
        int small = rand.nextInt(3);
        for (int i = 0; i < small; i++) {
            int[] s = {c[0] + rand.nextInt(32) - 16, c[1] + 1, c[2] + rand.nextInt(32) - 16};
            int[] e = {c[0] + rand.nextInt(32) - 16, c[1] + 1, c[2] + rand.nextInt(32) - 16};
            roots.add(new GiantRoots.Root(s, e, 1.0D, 1.5D, 3.0D, 2.0D, 7.0D, false, false, true, true, null));
        }
        Collections.shuffle(surfaceStarts, rand);
        Collections.shuffle(islandStarts, rand);
        islands.add(c);
        for (int[] s : surfaceStarts) {
            int[] e = findSurfaceEndpoint(rand, s[0] >> 4, s[2] >> 4, s, 2);
            if (e != null) roots.add(new GiantRoots.Root(s, e, 2.0D, 4.0D, 10.0D, 7.0D, -12.0D, true, false, true, true, null));
        }
        for (int[] s : islandStarts) {
            int[] e = findIslandEndpoint(rand, s[0] >> 4, s[2] >> 4, s, 3, islands);
            if (e != null) roots.add(new GiantRoots.Root(s, e, 1.0D, 2.0D, 6.0D, 4.0D, 25.0D, false, false, true, true, null));
        }
    }

    private static double distSq(int[] p, int[] q) {
        double dx = p[0] - q[0], dy = p[1] - q[1], dz = p[2] - q[2];
        return dx * dx + dy * dy + dz * dz;
    }

    private static int[] findIslandEndpoint(Random rand, int chunkX, int chunkZ, int[] start, int range, List<int[]> islands) {
        List<int[]> ends = new ArrayList<int[]>();
        int subDivs = 2, step = 16 / subDivs;
        for (int nx = chunkX - range; nx <= chunkX + range; nx++) {
            for (int nz = chunkZ - range; nz <= chunkZ + range; nz++) {
                int inX = 0, inZ = 0;
                for (int xs = 0; xs < subDivs; xs++) {
                    for (int zs = 0; zs < subDivs; zs++) {
                        if (rand.nextInt(60) == 0) {
                            int wx = nx * 16 + inX, wz = nz * 16 + inZ;
                            for (int[] island : islands) {
                                if (island[0] == start[0] && island[1] == start[1] && island[2] == start[2]) continue;
                                int dx = island[0] - wx, dz = island[2] - wz;
                                if ((dx * dx + dz * dz) >> 4 <= 2) ends.add(new int[]{wx, island[1], wz});
                            }
                        }
                        inZ += step; // 1.12 never resets it per row
                    }
                    inX += step;
                }
            }
        }
        Collections.shuffle(ends, rand);
        for (int[] e : ends) if (distSq(e, start) >= 400.0D) return e;
        return null;
    }

    private static int[] findSurfaceEndpoint(Random rand, int chunkX, int chunkZ, int[] start, int range) {
        List<int[]> ends = new ArrayList<int[]>();
        int subDivs = 4, step = 16 / subDivs;
        for (int nx = chunkX - range; nx <= chunkX + range; nx++) {
            for (int nz = chunkZ - range; nz <= chunkZ + range; nz++) {
                int inX = 0, inZ = 0;
                for (int xs = 0; xs < subDivs; xs++) {
                    for (int zs = 0; zs < subDivs; zs++) {
                        if (rand.nextInt(60) == 0) ends.add(new int[]{nx * 16 + inX, 114 - Y_SHIFT, nz * 16 + inZ});
                        inZ += step;
                    }
                    inX += step;
                }
            }
        }
        Collections.shuffle(ends, rand);
        for (int[] e : ends) if (distSq(e, start) >= 1600.0D) return e;
        return null;
    }

    private static boolean liquid(Block b) {
        return b.getMaterial().isLiquid(); // getMaterial().isLiquid()
    }

    private static void generateIsland(int[] center, Random rand, int chunkX, int chunkZ, GiantRoots.Primer p) {
        rand.nextLong(); // 1.12 location seed
        float[] mask = new float[256];
        int ellipses = rand.nextInt(4) + 6;
        float size = rand.nextFloat();
        float minSize = 20.0F + size * 8.0F, maxSize = 40.0F + size * 18.0F;
        int relX = center[0] - chunkX * 16, relZ = center[2] - chunkZ * 16;
        for (int i = 0; i < ellipses; i++) {
            float rx = rand.nextFloat() * (maxSize - minSize) + minSize;
            float rz = rand.nextFloat() * (maxSize - minSize) + minSize;
            float ox = 32.0F + (rand.nextFloat() - 0.5F) * rx * 0.5F;
            float oz = 32.0F + (rand.nextFloat() - 0.5F) * rz * 0.5F;
            for (int bx = 0; bx < 16; bx++) {
                for (int bz = 0; bz < 16; bz++) {
                    int ix = bx - relX + 32, iz = bz - relZ + 32;
                    if (ix >= 0 && ix < 64 && iz >= 0 && iz < 64) {
                        float dx = (ix - ox) / rx, dz = (iz - oz) / rz;
                        mask[bx * 16 + bz] = Math.max(mask[bx * 16 + bz], 1.0F - (dx * dx + dz * dz));
                    }
                }
            }
        }
        double[] islandNoise, cragNoise;
        synchronized (FloatingIslands.class) {
            islandNoise = islandNoiseGen.func_151599_a(new double[256], chunkX * 16, chunkZ * 16, 16, 16, 0.4D, 0.4D, 1.0D);
            cragNoise = cragNoiseGen.func_151599_a(new double[256], chunkX * 16, chunkZ * 16, 16, 16, 0.55D, 0.55D, 1.0D);
        }
        float minVal = 0.8F;
        boolean hasPond = rand.nextInt(3) == 0;
        int x0 = chunkX * 16, z0 = chunkZ * 16, cy = center[1];
        int waterLevel = 120 - Y_SHIFT;
        for (int bx = 0; bx < 16; bx++) {
            for (int bz = 0; bz < 16; bz++) {
                if (mask[bx * 16 + bz] <= minVal) continue;
                int wx = x0 + bx, wz = z0 + bz;
                double iNoise = islandNoise[bz * 16 + bx] / 0.8999999761581421D + 2.0999999046325684D;
                double cNoise = cragNoise[bz * 16 + bx] / 2.0999999046325684D + 2.0D;
                boolean crag = cNoise <= 0.0D;
                double v = mask[bx * 16 + bz] - minVal;
                int depth = MathHelper.ceiling_double_int(v * v * 200.0D + iNoise * iNoise * v); // ceiling
                int height = MathHelper.floor_double(v * 12.0D - iNoise * v * 0.10000000149011612D + (cNoise < 0.20000000298023224D ? 1 : 0));
                int lowering = 0;
                if (hasPond && v * 12.0D > 1.5D) lowering = MathHelper.ceiling_double_int((v * 12.0D - 1.5D) * 5.0D);

                // dig the ground under the island out as deep as its underside
                int water = -1, surface;
                for (surface = cy; surface > depth + 1; --surface) {
                    Block b = p.get(wx, surface, wz);
                    boolean liq = liquid(b);
                    if (liq && water < 0) water = surface;
                    if (b != Blocks.air && !liq) break;
                }
                for (int d = 0; d > -depth; --d) {
                    if (surface + d > 0 && !liquid(p.get(wx, surface, wz))) {
                        if (surface + d <= waterLevel) p.set(wx, surface + d, wz, BLBlockRegistry.swampWater, 0);
                        else p.set(wx, surface + d, wz, Blocks.air, 0);
                    }
                }

                boolean pondColumn = height - lowering < 0 && lowering > 0;
                for (int d = height - lowering; d > -depth - lowering; --d) {
                    int y = cy + d;
                    if (y <= 0) continue;
                    if (crag) {
                        if (d == height - lowering) p.set(wx, y, wz, BLBlockRegistry.genericStone, 2); // mossy cragrock top
                        else if (d == height - lowering - 1) p.set(wx, y, wz, BLBlockRegistry.genericStone, 3); // mossy cragrock bottom
                        else if (d == height - lowering - 2) p.set(wx, y, wz, BLBlockRegistry.genericStone, 1); // cragrock
                        else p.set(wx, y, wz, BLBlockRegistry.betweenstone, 0);
                    } else if (pondColumn) {
                        p.set(wx, y, wz, BLBlockRegistry.mud, 0);
                    } else if (d == height - lowering) {
                        p.set(wx, y, wz, BLBlockRegistry.swampGrass, 0);
                    } else if (d >= height - lowering - 2) {
                        p.set(wx, y, wz, BLBlockRegistry.swampDirt, 0);
                    } else {
                        p.set(wx, y, wz, BLBlockRegistry.betweenstone, 0);
                    }
                }
                if (pondColumn) {
                    for (int d = 0; d > height - lowering; --d) {
                        int y = cy + d;
                        if (y > 0) p.set(wx, y, wz, BLBlockRegistry.swampWater, 0);
                    }
                }

                if (rand.nextInt(20) == 0 && height + depth <= 3 && !crag) {
                    int len = 1 + rand.nextInt(12);
                    for (int y = -depth - lowering; y > -depth - len - lowering; --y) {
                        if (cy + y > 0) p.set(wx, cy + y, wz, BLBlockRegistry.root, 0);
                    }
                } else if (rand.nextInt(13) == 0) {
                    int len = 1 + rand.nextInt(8);
                    for (int y = -depth - lowering; y > -depth - len - lowering; --y) {
                        if (cy + y > 0) p.set(wx, cy + y, wz, BLBlockRegistry.hanger, 0);
                    }
                } else if (rand.nextInt(400) == 0 && water > 0 && height + depth >= 4 && cy - depth - lowering + 3 > 0) {
                    // a waterfall from the island down to the water below
                    p.set(wx, cy - depth - lowering + 3, wz, BLBlockRegistry.swampWater, 0);
                    for (int y = cy - depth - lowering + 2; y > water; --y) {
                        if (y > 0) p.set(wx, y, wz, BLBlockRegistry.swampWater, 1);
                    }
                }
            }
        }
    }
}
