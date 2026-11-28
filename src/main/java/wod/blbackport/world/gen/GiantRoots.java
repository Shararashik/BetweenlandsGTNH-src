package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.BiomeCoarseIslands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.util.PosRandom;

/**
 * 1.12 MapGenGiantRoots + WorldGenGiantRoot, line by line: giant root arches in Coarse Islands, written straight into
 * the block/meta arrays of a chunk being generated (BL 1.7.10 ChunkProviderBetweenlands.provideChunk, just before the
 * Chunk is built, see MixinBLChunkProviderGiantRoots). Like a vanilla MapGenBase (range 5 chunks): every chunk recomputes
 * the roots starting around it and draws only its own part, so the roots are seamless and need no neighbour chunks.
 * Start/end points at the 1.12 depth below the surface layer (LAYER_HEIGHT - 6; 1.12: 120 - 6, 1.7.10: 80 - 6).
 * Moss on the roots is the 1.7.10 wallPlants moss; the rest uses 1.7.10 blocks (weedwood leaves, root,
 * hanger, shelf fungus).
 */
public final class GiantRoots {

    public static boolean enabled = true;
    private static final int RANGE = 5;

    private GiantRoots() {
    }

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Giant Roots", "worldgen", true, "1.12 giant roots in new Coarse Islands chunks.");
    }

    /** Block/meta arrays of a 1.7.10 chunk in generation: index (x * 16 + z) * 256 + y. */
    static final class Primer {
        final Block[] blocks;
        final byte[] metas;
        final int cx, cz;

        Primer(Block[] blocks, byte[] metas, int cx, int cz) {
            this.blocks = blocks; this.metas = metas; this.cx = cx; this.cz = cz;
        }

        private int index(int x, int y, int z) {
            int lx = x - this.cx * 16, lz = z - this.cz * 16;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || y < 0 || y > 255) return -1;
            return (lx * 16 + lz) * 256 + y;
        }

        Block get(int x, int y, int z) {
            int i = index(x, y, z);
            Block b = i < 0 ? null : this.blocks[i];
            return b == null ? Blocks.air : b; // air
        }

        boolean air(int x, int y, int z) {
            return get(x, y, z) == Blocks.air;
        }

        void set(int x, int y, int z, Block b, int meta) {
            int i = index(x, y, z);
            if (i < 0) return;
            this.blocks[i] = b;
            this.metas[i] = (byte) meta;
        }
    }

    /** Called with the arrays of chunk (chunkX, chunkZ) before the Chunk object is made. */
    public static void generate(World world, int chunkX, int chunkZ, Block[] blocks, byte[] metas) {
        if (!enabled || blocks == null || metas == null || blocks.length != 65536 || metas.length != 65536) return;
        Random rand = new Random(world.getSeed()); // getSeed
        long a = rand.nextLong(), b = rand.nextLong();
        List<Root> roots = new ArrayList<Root>();
        for (int x = chunkX - RANGE; x <= chunkX + RANGE; x++) {
            for (int z = chunkZ - RANGE; z <= chunkZ + RANGE; z++) {
                rand.setSeed((long) x * a ^ (long) z * b ^ world.getSeed());
                recursiveGenerate(world, rand, x, z, roots);
            }
        }
        if (roots.isEmpty()) return;
        Primer p = new Primer(blocks, metas, chunkX, chunkZ);
        int[] bounds = {chunkX * 16, 0, chunkZ * 16, chunkX * 16 + 15, 256, chunkZ * 16 + 15};
        for (Root root : roots) {
            root.bounds = bounds;
            Random rootRand = new Random();
            rootRand.setSeed(root.start[0] ^ root.start[1] ^ root.start[2] ^ world.getSeed());
            root.generate(p, chunkX, chunkZ, rootRand);
        }
    }

    private static void recursiveGenerate(World world, Random rand, int chunkX, int chunkZ, List<Root> out) {
        int subDivs = 2, step = 16 / subDivs;
        int y = WorldProviderBetweenlands.LAYER_HEIGHT - 6;
        List<int[]> starts = new ArrayList<int[]>();
        int inX = 0, inZ = 0;
        for (int xs = 0; xs < subDivs; xs++) {
            for (int zs = 0; zs < subDivs; zs++) {
                BiomeGenBase biome = world.getWorldChunkManager().getBiomeGenAt(chunkX * 16 + inX, chunkZ * 16 + inZ); // getWorldChunkManager().getBiomeGenAt
                if (biome instanceof BiomeCoarseIslands && rand.nextInt(28) == 0) {
                    starts.add(new int[]{chunkX * 16 + inX, y, chunkZ * 16 + inZ});
                }
                inZ += step; // 1.12 never resets inChunkZ per row; kept for the same positions
            }
            inX += step;
        }
        Collections.shuffle(starts, rand);
        for (int[] start : starts) {
            int[] end = findEndpoint(rand, start[0] >> 4, start[2] >> 4, start, 2, y);
            if (end != null) {
                Root gen = new Root(start, end, rand.nextInt(11) == 0 ? 35 : 14);
                if (distSq(gen.start, gen.end) >= 60 * 60 && rand.nextInt(15) == 0) {
                    gen.maxWidth = 4;
                    gen.minWidth = 4;
                }
                out.add(gen);
            }
        }
    }

    private static int[] findEndpoint(Random rand, int chunkX, int chunkZ, int[] start, int chunkRange, int y) {
        List<int[]> ends = new ArrayList<int[]>();
        int subDivs = 4, step = 16 / subDivs;
        for (int nx = chunkX - chunkRange; nx <= chunkX + chunkRange; nx++) {
            for (int nz = chunkZ - chunkRange; nz <= chunkZ + chunkRange; nz++) {
                int inX = 0, inZ = 0;
                for (int xs = 0; xs < subDivs; xs++) {
                    for (int zs = 0; zs < subDivs; zs++) {
                        if (rand.nextInt(100) == 0) ends.add(new int[]{nx * 16 + inX, y, nz * 16 + inZ});
                        inZ += step;
                    }
                    inX += step;
                }
            }
        }
        if (!ends.isEmpty()) {
            Collections.shuffle(ends, rand);
            for (int[] e : ends) {
                if (distSq(e, start) >= 40 * 40) return e;
            }
        }
        return null;
    }

    private static double distSq(int[] a, int[] b) {
        double dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
        return dx * dx + dy * dy + dz * dz;
    }

    private static int floor(double d) {
        int i = (int) d;
        return d < i ? i - 1 : i;
    }

    /** EnumFacing / ForgeDirection order: down, up, north, south, west, east. */
    private static final int[][] FACING_OFFSETS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    /** 1.12 WorldGenGiantRoot. */
    static final class Root {
        final int[] start, end;
        double minWidth, maxWidth, randXZOffsetRange, randYOffsetRange, maxArcHeight;
        boolean genLeafyBranches, genSmallerRoots, genLeaves, genFungi;
        int[] bounds;

        Root(int[] start, int[] end, int arcHeight) {
            this(start, end, 2, 3, 8, 5, arcHeight, true, false, true, true, null);
        }

        Root(int[] start, int[] end, double minWidth, double maxWidth, double randXZ, double randY, double arc,
             boolean leafyBranches, boolean leaves, boolean fungi, boolean smallerRoots, int[] bounds) {
            this.start = start; this.end = end; this.minWidth = minWidth; this.maxWidth = maxWidth;
            this.randXZOffsetRange = randXZ; this.randYOffsetRange = randY; this.maxArcHeight = arc;
            this.genLeafyBranches = leafyBranches; this.genLeaves = leaves; this.genFungi = fungi;
            this.genSmallerRoots = smallerRoots; this.bounds = bounds;
        }

        private static int[] blockPos(double[] v) {
            return new int[]{floor(v[0]), floor(v[1]), floor(v[2])};
        }

        void generate(Primer w, int chunkX, int chunkZ, Random rand) {
            double[] diff = {end[0] - start[0], end[1] - start[1], end[2] - start[2]};
            double len = Math.sqrt(diff[0] * diff[0] + diff[1] * diff[1] + diff[2] * diff[2]);
            double[] dir = len < 1.0E-4 ? new double[]{0, 0, 0} : new double[]{diff[0] / len, diff[1] / len, diff[2] / len};
            double[] offsetDir = {dir[2], 0, -dir[0]}; // up x dir
            List<double[]> pts = new ArrayList<double[]>();
            pts.add(new double[]{start[0] - dir[0], start[1] - dir[1] - 16, start[2] - dir[2]});
            pts.add(new double[]{start[0], start[1], start[2]});
            int randPts = 5;
            for (int i = 0; i < randPts; i++) {
                double f = i / (float) randPts;
                pts.add(new double[]{
                        start[0] + diff[0] * f + offsetDir[0] * (rand.nextDouble() - 0.5D) * this.randXZOffsetRange * 2.0D,
                        start[1] + diff[1] * f + (rand.nextDouble() - 0.5D) * this.randYOffsetRange * 2.0D + Math.sin(i / (float) randPts * Math.PI) * this.maxArcHeight,
                        start[2] + diff[2] * f + offsetDir[2] * (rand.nextDouble() - 0.5D) * this.randXZOffsetRange * 2.0D});
            }
            pts.add(new double[]{end[0], end[1], end[2]});
            pts.add(new double[]{end[0] + dir[0], end[1] + dir[1] - 16, end[2] + dir[2]});
            double[][] spline = pts.toArray(new double[0][]);

            Block bark = WoDBetweenlandsBackport.giantRoot;
            Block leaves = BLBlockRegistry.weedwoodLeaves;
            Block root = BLBlockRegistry.root;
            Block hanger = BLBlockRegistry.hanger;
            Block fungus = BLBlockRegistry.treeFungus;

            int steps = 20 + (int) (Math.sqrt(distSq(start, end)) * 4);
            long rootWidthRandSeed = rand.nextLong();
            Random rootWidthRand = new Random();
            Random smallerRootRand = new Random();
            smallerRootRand.setSeed(rand.nextLong());
            rootWidthRand.setSeed(rootWidthRandSeed);

            int[] prev = {0, 0, 0};
            for (int i = 0; i < steps; i++) {
                int[] pos = blockPos(interpolate(spline, i / (float) steps));
                if (same(pos, prev)) continue;
                prev = pos;
                if (this.genLeafyBranches && smallerRootRand.nextInt(12) == 0) {
                    int[] e = blockPos(new double[]{pos[0] + offsetDir[0] * (smallerRootRand.nextDouble() - 0.5D) * 16,
                            pos[1] + smallerRootRand.nextDouble() * 8, pos[2] + offsetDir[2] * (smallerRootRand.nextDouble() - 0.5D) * 16});
                    new Root(pos, e, 0.5D, 0.5D, 3, 3, 0, false, true, false, false, this.bounds).generate(w, chunkX, chunkZ, smallerRootRand);
                }
                if (this.genSmallerRoots && smallerRootRand.nextInt(12) == 0) {
                    int[] e = blockPos(new double[]{pos[0] + offsetDir[0] * (smallerRootRand.nextDouble() - 0.5D) * 16,
                            pos[1] - smallerRootRand.nextDouble() * 8, pos[2] + offsetDir[2] * (smallerRootRand.nextDouble() - 0.5D) * 16});
                    new Root(pos, e, 0.5D, 0.5D, 3, 3, 0, false, false, false, false, this.bounds).generate(w, chunkX, chunkZ, smallerRootRand);
                }
                double widthMul = widthMul(i, steps);
                int radius = (int) ((rootWidthRand.nextDouble() * (this.maxWidth - this.minWidth) * widthMul) + this.minWidth);
                if (!shouldCheckAtPos(pos, chunkX, chunkZ, radius)) continue;
                for (int xo = -radius; xo <= radius; xo++) for (int yo = -radius; yo <= radius; yo++) for (int zo = -radius; zo <= radius; zo++) {
                    int gx = pos[0] + xo, gy = pos[1] + yo, gz = pos[2] + zo;
                    if (inBounds(gx, gy, gz) && xo * xo + yo * yo + zo * zo <= radius * radius) w.set(gx, gy, gz, bark, 0);
                }
            }

            if (this.genLeaves) {
                rootWidthRand.setSeed(rootWidthRandSeed);
                prev = new int[]{0, 0, 0};
                for (int i = 0; i < steps; i++) {
                    int[] pos = blockPos(interpolate(spline, i / (float) steps));
                    if (same(pos, prev)) continue;
                    prev = pos;
                    int radius = 1 + (int) ((rootWidthRand.nextDouble() * (this.maxWidth - this.minWidth) * widthMul(i, steps)) + this.minWidth);
                    if (!shouldCheckAtPos(pos, chunkX, chunkZ, radius)) continue;
                    for (int xo = -radius; xo <= radius; xo++) for (int yo = -radius; yo <= radius; yo++) for (int zo = -radius; zo <= radius; zo++) {
                        int gx = pos[0] + xo, gy = pos[1] + yo, gz = pos[2] + zo;
                        int d = xo * xo + yo * yo + zo * zo;
                        if (inBounds(gx, gy, gz) && w.get(gx, gy, gz) != bark && d > (radius - 1) * (radius - 1) && d <= radius * radius) {
                            w.set(gx, gy, gz, leaves, 0);
                        }
                    }
                }
            }

            if (this.genFungi) {
                rootWidthRand.setSeed(rootWidthRandSeed);
                prev = new int[]{0, 0, 0};
                for (int i = 0; i < steps; i++) {
                    int[] pos = blockPos(interpolate(spline, i / (float) steps));
                    if (same(pos, prev)) continue;
                    prev = pos;
                    int radius = (int) ((rootWidthRand.nextDouble() * (this.maxWidth - this.minWidth) * widthMul(i, steps)) + this.minWidth) - 1;
                    if (!shouldCheckAtPos(pos, chunkX, chunkZ, radius + 4 + radius / 5)) continue;
                    for (int xo = -radius; xo <= radius; xo++) for (int yo = -radius + 1; yo <= radius - 1; yo++) for (int zo = -radius; zo <= radius; zo++) {
                        if (xo * xo + yo * yo + zo * zo < radius * radius) continue;
                        int gx = pos[0] + xo, gy = pos[1] + yo, gz = pos[2] + zo;
                        Random fungiRand = new Random(PosRandom.hash(gx, gy, gz));
                        if (fungiRand.nextInt(160) != 0) continue;
                        int fr = fungiRand.nextInt(2) + radius / 5 + 2;
                        for (int fx = -fr; fx <= fr; fx++) for (int fz = -fr; fz <= fr; fz++) {
                            if ((fx + 0.5D) * (fx + 0.5D) + (fz + 0.5D) * (fz + 0.5D) <= fr * fr && inBounds(gx + fx, gy, gz + fz)
                                    && w.get(gx + fx, gy, gz + fz) != bark) {
                                w.set(gx + fx, gy, gz + fz, fungus, 0);
                            }
                        }
                    }
                }
            }

            Random foliageRand = new Random();
            foliageRand.setSeed(rand.nextLong());
            rootWidthRand.setSeed(rootWidthRandSeed);
            prev = new int[]{0, 0, 0};
            for (int i = 0; i < steps; i++) {
                int[] pos = blockPos(interpolate(spline, i / (float) steps));
                if (same(pos, prev)) continue;
                prev = pos;
                int radius = 1 + (int) ((rootWidthRand.nextDouble() * (this.maxWidth - this.minWidth) * widthMul(i, steps)) + this.minWidth);
                if (!shouldCheckAtPos(pos, chunkX, chunkZ, radius)) continue;
                for (int xo = -radius; xo <= radius; xo++) for (int yo = -radius; yo <= radius; yo++) for (int zo = -radius; zo <= radius; zo++) {
                    if (this.genLeaves) continue;
                    int gx = pos[0] + xo, gy = pos[1] + yo, gz = pos[2] + zo;
                    int d = xo * xo + yo * yo + zo * zo;
                    if (inBounds(gx, gy, gz) && foliageRand.nextInt(60) == 0 && yo >= radius - 2 && d <= (radius - 1) * (radius - 1)
                            && !w.air(gx, gy, gz) && w.air(gx, gy + 1, gz) && w.air(gx, gy + 2, gz)) {
                        int h = 2 + foliageRand.nextInt(3);
                        for (int r = 0; r < h; r++) {
                            if (w.air(gx, gy + 1 + r, gz)) w.set(gx, gy + 1 + r, gz, root, 0); else break;
                        }
                    }
                    if (inBounds(gx, gy, gz) && foliageRand.nextInt(10) == 0 && yo <= radius - 2 && d <= (radius - 1) * (radius - 1)
                            && !w.air(gx, gy, gz) && w.air(gx, gy - 1, gz) && w.air(gx, gy - 2, gz)) {
                        int h = 3 + foliageRand.nextInt(16);
                        for (int r = 0; r < h; r++) {
                            if (w.air(gx, gy - 1 - r, gz)) w.set(gx, gy - 1 - r, gz, hanger, 0); else break;
                        }
                    }
                    // 1.12 moss on the root surface: facing away from the root (every direction that touches the root
                    // core is tried in random order, the last one wins, as in 1.12)
                    if (inBounds(gx, gy, gz) && foliageRand.nextInt(10) == 0 && d > (radius - 1) * (radius - 1) && w.air(gx, gy, gz)) {
                        List<Integer> dirs = new ArrayList<Integer>(java.util.Arrays.asList(0, 1, 2, 3, 4, 5));
                        Collections.shuffle(dirs, foliageRand);
                        for (int f : dirs) {
                            int[] o = FACING_OFFSETS[f];
                            int ox = xo + o[0], oy = yo + o[1], oz = zo + o[2];
                            if (ox * ox + oy * oy + oz * oz <= (radius - 1) * (radius - 1)) {
                                w.set(gx, gy, gz, BLBlockRegistry.wallPlants, wod.blbackport.world.CaveDecor.MOSS_META + (f ^ 1)); // facing.getOpposite()
                            }
                        }
                    }
                }
            }
        }

        private static double widthMul(int i, int steps) {
            return 1 - ((i > steps / 2) ? ((steps - i) / (float) steps * 2) : (i / (float) steps * 2));
        }

        private static boolean same(int[] a, int[] b) {
            return a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
        }

        private static boolean shouldCheckAtPos(int[] pos, int chunkX, int chunkZ, int radius) {
            double dx = pos[0] >= chunkX * 16 && pos[0] <= chunkX * 16 + 16 ? 0 : Math.min(Math.abs(chunkX * 16 - pos[0]), Math.abs(pos[0] - (chunkX * 16 + 16)));
            double dz = pos[2] >= chunkZ * 16 && pos[2] <= chunkZ * 16 + 16 ? 0 : Math.min(Math.abs(chunkZ * 16 - pos[2]), Math.abs(pos[2] - (chunkZ * 16 + 16)));
            return dx * dx + dz * dz <= radius * radius;
        }

        private boolean inBounds(int x, int y, int z) {
            return this.bounds == null || (this.bounds[0] <= x && this.bounds[1] <= y && this.bounds[2] <= z
                    && this.bounds[3] >= x && this.bounds[4] >= y && this.bounds[5] >= z);
        }

        /** 1.12 CatmullRomSpline (centripetal) over n points. */
        private static double[] interpolate(double[][] pts, float s) {
            int numSections = pts.length - 3;
            int currPt = (int) Math.min(Math.floor(s * (float) numSections), numSections - 1);
            double[] p0 = pts[currPt], p1 = pts[currPt + 1], p2 = pts[currPt + 2], p3 = pts[currPt + 3];
            float t0 = 0.0F, t1 = getT(t0, p0, p1), t2 = getT(t1, p1, p2), t3 = getT(t2, p2, p3);
            float t = t1 + (s * (float) numSections - (float) currPt) * (t2 - t1);
            double[] a1 = lerp(p0, p1, (t1 - t) / (t1 - t0), (t - t0) / (t1 - t0));
            double[] a2 = lerp(p1, p2, (t2 - t) / (t2 - t1), (t - t1) / (t2 - t1));
            double[] a3 = lerp(p2, p3, (t3 - t) / (t3 - t2), (t - t2) / (t3 - t2));
            double[] b1 = lerp(a1, a2, (t2 - t) / (t2 - t0), (t - t0) / (t2 - t0));
            double[] b2 = lerp(a2, a3, (t3 - t) / (t3 - t1), (t - t1) / (t3 - t1));
            return lerp(b1, b2, (t2 - t) / (t2 - t1), (t - t1) / (t2 - t1));
        }

        private static double[] lerp(double[] a, double[] b, double ma, double mb) {
            return new double[]{a[0] * ma + b[0] * mb, a[1] * ma + b[1] * mb, a[2] * ma + b[2] * mb};
        }

        private static float getT(float t, double[] p0, double[] p1) {
            double dx = p1[0] - p0[0], dy = p1[1] - p0[1], dz = p1[2] - p0[2];
            return (float) Math.pow(Math.sqrt(dx * dx + dy * dy + dz * dz), 0.5F) + t;
        }
    }
}
