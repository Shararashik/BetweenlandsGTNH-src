package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.util.PosRandom;

/**
 * 1.12 WorldGenHearthgroveTree, line by line: trunk on roots, Catmull-Rom branches with log supports, a canopy built
 * from layers around the support points, hangers, sub-branches and roots. Positions as int[] {x, y, z}.
 */
public class WorldGenHearthgroveTree extends TreeGenBase {

    public WorldGenHearthgroveTree(boolean notify) {
        super(notify);
    }

    private static final class Support {
        final int x, y, z;
        final float radius;

        Support(int x, int y, int z, float radius) {
            this.x = x; this.y = y; this.z = z; this.radius = radius;
        }
    }

    @Override
    public boolean generate(final World world, final Random rand, final int x, final int y, final int z) {
        final int height = rand.nextInt(4) + 9;
        final int canopySize = (int) (((rand.nextDouble() * height) / 12.0D) * 4 + 5);

        if (cantReplace(world, x, y + 2, z, 0, 0, 0, 1, height, 1)
                || cantReplace(world, x, y + 2, z, -canopySize + 2, 0, -canopySize + 2, canopySize * 2 - 4, height, canopySize * 2 - 4)) {
            return false;
        }

        Block logBlock = WoDBetweenlandsBackport.hearthgroveLog;
        final int logMeta = 12, logYMeta = 0; // EnumAxis.NONE / Y, not tarred
        Block leaves = WoDBetweenlandsBackport.hearthgroveLeaves;
        final Block hangers = BLBlockRegistry.hanger;

        int rootHeight = rand.nextInt(3) + 1;
        int canopyStart = canopySize / 2 - 1;

        for (int i = rootHeight; i <= height - canopyStart - 1; i++) this.set(world, x, y + i, z, logBlock, logYMeta);

        // 1.12 creates 4 random "blobs" here that are never used; the random calls are kept for the same sequence
        for (int i = 0; i < 4; i++) {
            rand.nextInt(canopySize * 2);
            rand.nextInt(canopySize * 2);
        }

        double circumference = Math.PI * (canopySize - 1);
        int branches = (int) (circumference / 4.0D) + 1;
        double angleStep = Math.PI * 2 / (branches - 1);

        final List<Support> supports = new ArrayList<Support>();
        List<int[]> subbranchEndpoints = new ArrayList<int[]>();

        if (canopySize > 3) {
            for (int i = 0; i < branches; i++) {
                int sy = y + height - canopyStart - 2;
                double randRot = rand.nextDouble() * angleStep / 3.0D;
                double ang = Math.PI * 2 / (branches - 1) * i + randRot;
                int ex = MathHelper.floor_double(x + Math.cos(ang) * (canopySize - 4)); // floor
                int ey = y + height - canopyStart;
                int ez = MathHelper.floor_double(z + Math.sin(ang) * (canopySize - 4));

                double[][] pts = {{x, sy + 1, z}, {x, sy, z}, {ex, ey, ez}, {ex, ey + 1, ez}};

                int[] setBranchPos = null;
                boolean support = false;
                int steps = 30;
                for (int j = 0; j < steps; j++) {
                    double[] p = catmullRom(pts, 1.0F / (steps - 1) * j);
                    int[] bp = {MathHelper.floor_double(p[0] + 0.5), MathHelper.floor_double(p[1] + 0.5), MathHelper.floor_double(p[2] + 0.5)};
                    if (!same(bp, setBranchPos) && air(world, bp[0], bp[1], bp[2])) {
                        this.set(world, bp[0], bp[1], bp[2], logBlock, logMeta);
                        double dsq = (double) (bp[0] - x) * (bp[0] - x) + (double) (bp[2] - z) * (bp[2] - z);
                        if (!support && dsq >= 2.5D) {
                            int[] dir = horizontalFacing(bp[0] - x, bp[2] - z);
                            int supportYO = 0, supportXO = 0, supportZO = 0;
                            int supportHeight = height - (bp[1] - y) + (canopySize <= 6 ? -1 : 0);
                            for (int k = 0; k < supportHeight; k++) {
                                this.set(world, bp[0] + supportXO, bp[1] + 1 + supportYO, bp[2] + supportZO, logBlock, logYMeta);
                                if ((k + 1) % 3 == 0) {
                                    supportXO += dir[0];
                                    supportZO += dir[1];
                                    k++;
                                }
                                supportYO++;
                            }
                            supports.add(new Support(bp[0] + supportXO, bp[1] + 1 + supportYO, bp[2] + supportZO, 6.0F));
                            support = true;
                        }
                    }
                    setBranchPos = bp;
                }
                if (setBranchPos != null) {
                    supports.add(new Support(setBranchPos[0], setBranchPos[1], setBranchPos[2], 10.0F));
                    if (canopySize >= 5) subbranchEndpoints.add(setBranchPos);
                }
            }
        }

        final float centerSquashX = 0.8F + rand.nextFloat() * 0.4F;
        final float centerSquashZ = 0.8F + rand.nextFloat() * 0.4F;
        for (int i = 0; i < canopyStart + 2; i++) {
            final int k = i;
            PosPredicate pred = new PosPredicate() {
                public boolean test(int px, int py, int pz) {
                    boolean nearSupport = false;
                    Random supportRand = new Random();
                    for (Support s : supports) {
                        supportRand.setSeed(PosRandom.hash(s.x, s.y, s.z));
                        float squashX = 0.6F + supportRand.nextFloat() * 1.2F;
                        float squashY = 0.6F + supportRand.nextFloat() * 1.2F;
                        float squashZ = 0.6F + supportRand.nextFloat() * 1.2F;
                        if ((s.x - px) * (s.x - px) * squashX + (s.y - py) * (s.y - py) * squashY
                                + (s.z - pz) * (s.z - pz) * squashZ <= s.radius + rand.nextFloat() * 0.8F) {
                            nearSupport = true;
                            break;
                        }
                    }
                    if (!nearSupport) return false;
                    return world.isAirBlock(px, py, pz) && (k > 1 || (canopySize - k) < 4
                            || Math.sqrt((px - x) * (px - x) * centerSquashX + (pz - z) * (pz - z) * centerSquashZ)
                            >= canopySize - k - 3 - rand.nextFloat() * 0.8F);
                }
            };
            PosConsumer post = new PosConsumer() {
                public void accept(int px, int py, int pz) {
                    if (k == 0 && rand.nextInt(6) == 0) {
                        int hangerLength = rand.nextInt(5) + 1;
                        for (int yo = 0; yo < hangerLength; yo++) {
                            if (world.isAirBlock(px, py - 1 - yo, pz)) {
                                WorldGenHearthgroveTree.this.set(world, px, py - 1 - yo, pz, hangers, 0);
                            } else {
                                break;
                            }
                        }
                    }
                }
            };
            this.canopyLayer(world, x, y + height - canopyStart + i, z, canopySize - i, leaves, pred, post);
        }

        for (int[] e : subbranchEndpoints) {
            if (e[0] == x && e[2] == z) continue; // 1.12 would get DOWN here and fail in rotateY
            int[] dir = horizontalFacing(e[0] - x, e[2] - z);
            int[] cw = {-dir[1], dir[0]};  // rotateY (clockwise seen from above)
            int[] ccw = {dir[1], -dir[0]};
            int b1x = e[0] + dir[0] + cw[0], b1z = e[2] + dir[1] + cw[1];
            int b2x = e[0] + dir[0] + ccw[0], b2z = e[2] + dir[1] + ccw[1];
            if (air(world, b1x, e[1], b1z)) this.set(world, b1x, e[1], b1z, logBlock, logMeta);
            if (air(world, b2x, e[1], b2z)) this.set(world, b2x, e[1], b2z, logBlock, logMeta);
        }

        boolean[] generatedRoots = new boolean[5 * 5];
        int roots = 0;
        for (int i = 0; i < 50 && roots < 3; i++) {
            int rootX = rand.nextInt(3) - 1;
            int rootZ = rand.nextInt(3) - 1;
            if (rootX != 0 || rootZ != 0) {
                int idx = rootX + 1 + 1 + (rootZ + 1 + 1) * 5;
                if (!generatedRoots[idx] && !generatedRoots[idx - 5] && !generatedRoots[idx + 5]
                        && !generatedRoots[idx + 1] && !generatedRoots[idx - 1]) {
                    int rootXO = 0, rootZO = 0;
                    for (int j = rootHeight; j >= -4; j--) {
                        if (j < rootHeight && rand.nextInt(3) == 0) {
                            int[] off = HORIZONTALS[rand.nextInt(4)];
                            rootXO += rootX * Math.abs(off[0]);
                            rootZO += rootZ * Math.abs(off[1]);
                        }
                        int rx = x + rootX + rootXO, ry = y + j, rz = z + rootZ + rootZO;
                        if (world.getBlock(rx, ry, rz).isReplaceable(world, rx, ry, rz)) {
                            this.set(world, rx, ry, rz, logBlock, logMeta);
                        } else {
                            break;
                        }
                    }
                    generatedRoots[idx] = true;
                    roots++;
                }
            }
        }
        return true;
    }

    /** 1.12 generateCanopyLayer. */
    private void canopyLayer(World world, final int x, int y, final int z, final int size, Block leaves,
                             final PosPredicate pred, final PosConsumer post) {
        switch (size) {
            default: {
                final int radius = size - 1;
                int span = MathHelper.floor_float(size / 2.0F); // floor_float
                span += (span - 1) % 2;
                final boolean[] setStates = new boolean[(size * 2) * (size * 2)];
                PosPredicate full = new PosPredicate() {
                    public boolean test(int px, int py, int pz) {
                        if (pred.test(px, py, pz)) {
                            int index = px - x + radius + 1 + (pz - z + radius + 1) * (size * 2);
                            return !setStates[index];
                        }
                        return false;
                    }
                };
                PosConsumer consumer = new PosConsumer() {
                    public void accept(int px, int py, int pz) {
                        setStates[px - x + radius + 1 + (pz - z + radius + 1) * (size * 2)] = true;
                        if (post != null) post.accept(px, py, pz);
                    }
                };
                for (int i = 0; i <= span; i++) {
                    this.cube(world, full, x, y, z, -(radius - i), 0, -(span + 2 * i - 1) / 2, leaves, 0, (radius - i) * 2 + 1, 1, span + 2 * i, consumer);
                    this.cube(world, full, x, y, z, -(span + 2 * i - 1) / 2, 0, -(radius - i), leaves, 0, span + 2 * i, 1, (radius - i) * 2 + 1, consumer);
                }
                break;
            }
            case 4:
                this.cube(world, pred, x, y, z, -2, 0, -2, leaves, 0, 5, 1, 5, post);
                this.cube(world, pred, x, y, z, -3, 0, 0, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 3, 0, 0, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 0, 0, -3, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 0, 0, 3, leaves, 0, 1, 1, 1, post);
                break;
            case 3:
                this.cube(world, pred, x, y, z, -1, 0, -1, leaves, 0, 3, 1, 3, post);
                this.cube(world, pred, x, y, z, -2, 0, 0, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 2, 0, 0, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 0, 0, -2, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 0, 0, 2, leaves, 0, 1, 1, 1, post);
                break;
            case 2:
                this.cube(world, pred, x, y, z, 0, 0, 0, leaves, 0, 2, 1, 1, post);
                this.cube(world, pred, x, y, z, -1, 0, 0, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 0, 0, 1, leaves, 0, 1, 1, 1, post);
                this.cube(world, pred, x, y, z, 0, 0, -1, leaves, 0, 1, 1, 1, post);
                break;
            case 1:
                this.cube(world, pred, x, y, z, 0, 0, 0, leaves, 0, 1, 1, 1, post);
                break;
        }
    }

    private static boolean same(int[] a, int[] b) {
        return b != null && a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
    }

    /** 1.12 EnumFacing.getFacingFromVector(dx, 0, dz) for a non-zero horizontal vector: {x, z} offset. */
    private static int[] horizontalFacing(int dx, int dz) {
        // order DOWN, UP, NORTH, SOUTH, WEST, EAST, first strict maximum of the dot product wins
        int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        int[] best = dirs[0];
        float max = Float.NEGATIVE_INFINITY;
        if (0 > max) max = 0; // DOWN and UP give 0 first; a horizontal one must beat it
        boolean found = false;
        for (int[] d : dirs) {
            float dot = dx * d[0] + dz * d[1];
            if (dot > max) {
                max = dot;
                best = d;
                found = true;
            }
        }
        return found ? best : dirs[0];
    }

    /** 1.12 CatmullRomSpline (centripetal, alpha 0.5) over 4 points, s in [0, 1]. */
    private static double[] catmullRom(double[][] pts, float s) {
        int numSections = pts.length - 3;
        int currPt = (int) Math.min(Math.floor(s * (float) numSections), numSections - 1);
        double[] p0 = pts[currPt], p1 = pts[currPt + 1], p2 = pts[currPt + 2], p3 = pts[currPt + 3];
        float t0 = 0.0F;
        float t1 = getT(t0, p0, p1);
        float t2 = getT(t1, p1, p2);
        float t3 = getT(t2, p2, p3);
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
