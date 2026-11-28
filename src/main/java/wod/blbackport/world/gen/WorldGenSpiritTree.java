package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Random;
import java.util.function.BiFunction;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 (1.12-dev source) WorldGenSpiritTree and WorldGenSpiritTreeStructure, line by line with int[] {x, y, z}
 * for BlockPos. Tree: a 2x2 trunk 8..11 high, 4 side branches (with two forks each), 1..3 diagonal branches, two top
 * branches, strands of leaves (top / middle / bottom) hanging from the branches, 4 roots with sub-roots, root plants on
 * a quarter of the root blocks farther than 3 from the trunk; refused if a full block stands within 9 blocks at
 * height 3..15. Structure: the tree, two circles of mossy betweenstone brick wall posts on mossy bricks (radius 6:
 * 1..3 high, radius 14: 1..2 high, every 2nd or 3rd circle block) with a wisp on 1 in 4 posts (the other spots are
 * remembered: in 1.12 the large face relights them), 13 log roots crawling from 16..32 blocks out towards the tree, 120
 * root plant columns (2..5) around. Face anchors and wisp spots go to {@link SpiritTrees}; the faces themselves, the
 * location guard (blocks unbreakable while the tree lives) come with the faces.
 */
public class WorldGenSpiritTree {

    public static final int RADIUS_INNER_CIRCLE = 6, RADIUS_OUTER_CIRCLE = 14;
    private static final int[][] LEAVES_OFFSETS = {{0, 0, 1}, {-1, 0, 0}, {0, 0, -1}, {1, 0, 0}, {0, 1, 0}}; // horizontals + up
    private static boolean generating;

    private SpiritTrees.Tree location;
    /** Command use: skip the free-space check of the tree. */
    public boolean force;
    /** The tree of the last successful generateStructure. */
    public SpiritTrees.Tree lastTree;

    private static int[] p(int x, int y, int z) {
        return new int[]{x, y, z};
    }

    private static int[] add(int[] a, int x, int y, int z) {
        return new int[]{a[0] + x, a[1] + y, a[2] + z};
    }

    // ----------------------------------------------------------------------------------------------- structure

    public boolean generateStructure(World world, Random rand, int x, int y, int z) {
        if (generating) return false; // 1.12 CASCADING_GEN_MUTEX
        generating = true;
        try {
            SpiritTrees.Tree t = new SpiritTrees.Tree();
            t.x = x;
            t.y = y;
            t.z = z;
            t.seed = rand.nextLong();
            this.location = t;
            int[] position = p(x, y, z);
            if (!this.generateTree(world, rand, position)) return false;
            this.generateWispCircle(world, rand, position, RADIUS_INNER_CIRCLE, 1, 2);
            this.generateWispCircle(world, rand, position, RADIUS_OUTER_CIRCLE, 1, 1);
            int rootsGenerated = 0;
            for (int i = 0; i < 80; i++) {
                double dir = rand.nextDouble() * Math.PI * 2, dx = Math.cos(dir), dz = Math.sin(dir);
                double bx = dx * 16 + dx * rand.nextDouble() * 16, bz = dz * 16 + dz * rand.nextDouble() * 16;
                int[] root = this.findGroundPosition(world, p(net.minecraft.util.MathHelper.floor_double(x + bx), y, net.minecraft.util.MathHelper.floor_double(z + bz))); // BlockPos.add(double) floors
                if (root != null && world.isAirBlock(root[0], root[1], root[2]) && world.isAirBlock(root[0], root[1] + 1, root[2])) {
                    this.generateStructureRoot(world, rand, root);
                    if (rootsGenerated++ > 12) break;
                }
            }
            for (int i = 0; i < 120; i++) {
                double dir = rand.nextDouble() * Math.PI * 2, dx = Math.cos(dir), dz = Math.sin(dir);
                double bx = dx * 16 + dx * rand.nextDouble() * 16, bz = dz * 16 + dz * rand.nextDouble() * 16;
                int[] root = this.findGroundPosition(world, p(net.minecraft.util.MathHelper.floor_double(x + bx), y, net.minecraft.util.MathHelper.floor_double(z + bz))); // BlockPos.add(double) floors
                if (root != null && world.isAirBlock(root[0], root[1], root[2]) && world.isAirBlock(root[0], root[1] + 1, root[2])) {
                    int height = 2 + rand.nextInt(4);
                    for (int yo = 0; yo < height; yo++) this.setStructureBlock(world, add(root, 0, yo, 0), BLBlockRegistry.root);
                }
            }
            SpiritTrees data = SpiritTrees.get(world);
            data.trees.add(t);
            this.lastTree = t;
            data.markDirty();
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Spirit tree at %d %d %d (%d large face anchors, %d small, %d wisps + %d spots)",
                    x, y, z, t.largeFaces.size(), t.smallFaces.size(), t.wispsGenerated.size(), t.wispsNotGenerated.size());
            return true;
        } finally {
            generating = false;
            this.location = null;
        }
    }

    /** 1.12 SurfaceType.MIXED_GROUND with the 1.7.10 blocks (grass, dirt, sand, peat, cragrock). */
    public static boolean mixedGround(Block b) {
        return b == BLBlockRegistry.swampGrass || b == BLBlockRegistry.deadGrass || b == BLBlockRegistry.swampDirt || b == BLBlockRegistry.mud
                || b == BLBlockRegistry.sludgyDirt || b == BLBlockRegistry.peat || b == BLBlockRegistry.silt || b == BLBlockRegistry.genericStone
                || b == WoDBetweenlandsBackport.coarseSwampDirt || b == WoDBetweenlandsBackport.compactedMud;
    }

    private int[] findGroundPosition(World world, int[] pos) {
        boolean hadAir = false;
        for (int yo = 6; yo >= -6; yo--) {
            int[] o = add(pos, 0, yo, 0);
            Block b = world.getBlock(o[0], o[1], o[2]);
            if (hadAir && mixedGround(b)) return add(o, 0, 1, 0);
            if (b.isAir(world, o[0], o[1], o[2])) hadAir = true;
        }
        return null;
    }

    private static List<int[]> getCircle(int[] pos, int radius) { // 1.12 BlockShapeUtils.getCircle
        int xo = radius, zo = 0, err = 1 - radius;
        List<List<int[]>> s = new ArrayList<List<int[]>>();
        for (int i = 0; i < 8; i++) s.add(new ArrayList<int[]>());
        while (xo >= zo) {
            s.get(0).add(add(pos, xo, 0, zo));
            if (xo != zo) s.get(1).add(add(pos, zo, 0, xo));
            if (zo != 0) s.get(2).add(add(pos, -zo, 0, xo));
            if (xo != zo) s.get(3).add(add(pos, -xo, 0, zo));
            if (zo != 0) s.get(4).add(add(pos, -xo, 0, -zo));
            if (xo != zo) s.get(5).add(add(pos, -zo, 0, -xo));
            if (zo != 0) s.get(6).add(add(pos, zo, 0, -xo));
            if (xo != zo && zo != 0) s.get(7).add(add(pos, xo, 0, -zo));
            if (err < 0) {
                zo++;
                err = err + 2 * zo + 1;
            } else {
                zo++;
                xo--;
                err = err + 2 * (zo - xo) + 1;
            }
        }
        List<int[]> list = new ArrayList<int[]>();
        for (int i = 0; i < 8; i++) {
            List<int[]> part = s.get(i);
            if (i % 2 == 0) list.addAll(part);
            else for (ListIterator<int[]> it = part.listIterator(part.size()); it.hasPrevious(); ) list.add(it.previous());
        }
        return list;
    }

    private void generateWispCircle(World world, Random rand, int[] center, int radius, int minHeight, int heightVar) {
        List<int[]> circle = getCircle(center, radius);
        for (int i = 0; i < circle.size(); i += 2 + rand.nextInt(2)) {
            if (i == circle.size() - 1) break;
            int[] pos = this.findGroundPosition(world, circle.get(i));
            if (pos == null) continue;
            Block at = world.getBlock(pos[0], pos[1], pos[2]);
            if (world.isAirBlock(pos[0], pos[1], pos[2]) || at instanceof IPlantable) {
                this.setStructureBlock(world, add(pos, 0, -1, 0), BLBlockRegistry.betweenstoneBricksMossy);
                int height = minHeight + rand.nextInt(heightVar + 1);
                for (int yo = 0; yo < height; yo++) this.setStructureBlock(world, add(pos, 0, yo, 0), BLBlockRegistry.betweenstoneBrickWallMossy);
                int[] wisp = add(pos, 0, height, 0);
                if (rand.nextInt(4) == 0) {
                    this.setStructureBlock(world, wisp, BLBlockRegistry.wisp);
                    this.location.wispsGenerated.add(wisp);
                } else {
                    this.location.wispsNotGenerated.add(wisp);
                }
            }
        }
    }

    private void generateStructureRoot(World world, Random rand, int[] pos) {
        List<int[]> potential = this.generateBranchPositions(rand, pos, rand.nextInt(7), 32, 0.4D, 0.3D,
                (i, remaining) -> i < 2 ? 1 : (i > 4 ? -1 : 0), (i, length) -> true);
        int length = 0;
        for (int i = 0; i < potential.size(); i++) {
            int[] b = potential.get(i);
            if (i > 2 && !world.isAirBlock(b[0], b[1], b[2])) {
                length = i + 1;
                break;
            }
        }
        int[] prev = null;
        for (int i = 0; i < length; i++) {
            int[] block = potential.get(i);
            if (prev != null) {
                int xo = block[0] - prev[0], yo = block[1] - prev[1], zo = block[2] - prev[2];
                int moves = Math.abs(xo) + Math.abs(yo) + Math.abs(zo);
                if (moves > 1) {
                    List<int[]> choices = new ArrayList<int[]>();
                    if (xo != 0) choices.add(p(xo, 0, 0));
                    if (yo != 0) choices.add(p(0, yo, 0));
                    if (zo != 0) choices.add(p(0, 0, zo));
                    int[] filler = prev;
                    for (int j = 0; j < moves; j++) {
                        int[] c = choices.remove(rand.nextInt(choices.size()));
                        filler = add(filler, c[0], c[1], c[2]);
                        this.setStructureBlock(world, filler, WoDBetweenlandsBackport.spiritTreeLog);
                    }
                }
            }
            this.setStructureBlock(world, block, WoDBetweenlandsBackport.spiritTreeLog);
            prev = block;
        }
    }

    private void setStructureBlock(World world, int[] pos, Block block) {
        world.setBlock(pos[0], pos[1], pos[2], block, 0, 2);
        if (block == WoDBetweenlandsBackport.spiritTreeLog) this.location.smallFaces.add(pos);
    }

    // ----------------------------------------------------------------------------------------------- tree

    public boolean generateTree(World world, Random rand, int[] position) {
        int checkRadius = this.force ? -1 : 9;
        for (int xx = -checkRadius; xx <= checkRadius; xx++) for (int zz = -checkRadius; zz <= checkRadius; zz++) for (int yy = 3; yy < 16; yy++) {
            int bx = position[0] + xx, by = position[1] + yy, bz = position[2] + zz;
            if (!world.isAirBlock(bx, by, bz) && world.getBlock(bx, by, bz).isNormalCube()) return false; // isNormalCube
        }
        int trunkX = position[0], trunkY = position[1], trunkZ = position[2];
        int height = 8 + rand.nextInt(4);
        for (int yo = 0; yo < height; yo++) {
            for (int xo = 0; xo < 2; xo++) for (int zo = 0; zo < 2; zo++) this.setBlock(world, p(trunkX + xo, trunkY + yo, trunkZ + zo), WoDBetweenlandsBackport.spiritTreeLog, false, trunkX, trunkZ);
            if (this.location != null) this.location.largeFaces.add(p(trunkX, trunkY + yo, trunkZ));
        }
        // 1.12 uses a HashMap<List<BlockPos>, BlockPos>; the order of its entries only changes the order of the leaves
        Map<List<int[]>, int[]> branches = new LinkedHashMap<List<int[]>, int[]>();
        int[] side;
        side = p(trunkX + rand.nextInt(2), trunkY + height - 3, trunkZ);
        branches.put(this.generateSideBranch(world, rand, side, 0, trunkX, trunkZ), side);
        side = p(trunkX, trunkY + height - 3, trunkZ + rand.nextInt(2));
        branches.put(this.generateSideBranch(world, rand, side, 2, trunkX, trunkZ), side);
        side = p(trunkX + rand.nextInt(2), trunkY + height - 3, trunkZ + 1);
        branches.put(this.generateSideBranch(world, rand, side, 4, trunkX, trunkZ), side);
        side = p(trunkX + 1, trunkY + height - 3, trunkZ + rand.nextInt(2));
        branches.put(this.generateSideBranch(world, rand, side, 6, trunkX, trunkZ), side);
        List<Integer> diagonals = new ArrayList<Integer>(Arrays.asList(1, 3, 5, 7));
        int numDiagonals = 1 + rand.nextInt(3);
        for (int i = 0; i < numDiagonals; i++) {
            int dir = diagonals.remove(rand.nextInt(diagonals.size()));
            int[] offset = getDirOffset(dir);
            int bx = trunkX + (offset[0] > 0 ? offset[0] * 2 : offset[0]), bz = trunkZ + (offset[1] > 0 ? offset[1] * 2 : offset[1]);
            side = p(bx, trunkY + height, bz);
            branches.put(this.generateSideBranch(world, rand, side, dir, trunkX, trunkZ), side);
        }
        if (rand.nextBoolean()) {
            side = p(trunkX, trunkY + height, trunkZ);
            branches.put(this.generateTopBranch(world, rand, side, 1, trunkX, trunkZ), side);
            side = p(trunkX + 1, trunkY + height, trunkZ + 1);
            branches.put(this.generateTopBranch(world, rand, side, 5, trunkX, trunkZ), side);
        } else {
            side = p(trunkX, trunkY + height, trunkZ + 1);
            branches.put(this.generateTopBranch(world, rand, side, 3, trunkX, trunkZ), side);
            side = p(trunkX + 1, trunkY + height, trunkZ);
            branches.put(this.generateTopBranch(world, rand, side, 7, trunkX, trunkZ), side);
        }
        for (Map.Entry<List<int[]>, int[]> branch : branches.entrySet()) this.generateBranchLeaves(world, rand, branch.getValue(), branch.getKey(), trunkX, trunkZ);
        List<int[]> rootBlocks = new ArrayList<int[]>();
        side = p(trunkX + rand.nextInt(2), trunkY, trunkZ);
        rootBlocks.addAll(this.generateRoot(world, rand, side, 0, trunkX, trunkZ));
        side = p(trunkX, trunkY, trunkZ + rand.nextInt(2));
        rootBlocks.addAll(this.generateRoot(world, rand, side, 2, trunkX, trunkZ));
        side = p(trunkX + rand.nextInt(2), trunkY, trunkZ + 1);
        rootBlocks.addAll(this.generateRoot(world, rand, side, 4, trunkX, trunkZ));
        side = p(trunkX + 1, trunkY, trunkZ + rand.nextInt(2));
        rootBlocks.addAll(this.generateRoot(world, rand, side, 6, trunkX, trunkZ));
        for (int[] rootBlock : rootBlocks) {
            double dx = rootBlock[0] + 0.5D - (trunkX + 1.0D), dz = rootBlock[2] + 0.5D - (trunkZ + 1.0D);
            if (rand.nextInt(4) == 0 && dx * dx + dz * dz >= 9 && world.isAirBlock(rootBlock[0], rootBlock[1] + 1, rootBlock[2])) {
                int rootHeight = 1 + rand.nextInt(3);
                for (int yo = 0; yo < rootHeight; yo++) {
                    int[] pos = add(rootBlock, 0, 1 + yo, 0);
                    if (world.isAirBlock(pos[0], pos[1], pos[2])) this.setBlock(world, pos, BLBlockRegistry.root, true, trunkX, trunkZ);
                    else break;
                }
            }
        }
        return true;
    }

    static int[] getDirOffset(int dir) {
        switch (dir) {
            case 0: return new int[]{0, -1}; // N
            case 1: return new int[]{-1, -1}; // NW
            case 2: return new int[]{-1, 0}; // W
            case 3: return new int[]{-1, 1}; // SW
            case 4: return new int[]{0, 1}; // S
            case 5: return new int[]{1, 1}; // SE
            case 6: return new int[]{1, 0}; // E
            case 7: return new int[]{1, -1}; // NE
            default: return new int[]{0, 0};
        }
    }

    /** The two neighbouring directions of 1.12's switch (case 7: 6 and 1). */
    private static int[] forks(int dir) {
        return new int[]{dir == 0 ? 1 : dir - 1, dir == 0 ? 7 : dir == 7 ? 1 : dir + 1};
    }

    private List<int[]> generateRoot(World world, Random rand, int[] start, int dir, int trunkX, int trunkZ) {
        List<int[]> root = this.generateBranchPositions(rand, start, dir, 2 + rand.nextInt(2), 0.9D, 0.8D,
                (i, remaining) -> i < 2 ? 0 : rand.nextInt((i - 2) * 2 + 2) == 0 ? 0 : -1, (i, length) -> true);
        for (int k = 0; k < root.size(); k++) {
            int[] pos = root.get(k);
            if (Math.abs(pos[0] - start[0]) + Math.abs(pos[1] - start[1]) + Math.abs(pos[2] - start[2]) >= 1) {
                root.add(k, add(pos, 0, 1, 0));
                break;
            }
        }
        int[] end = root.get(root.size() - 1);
        int[] f = dir == 0 ? new int[]{1, 7} : dir == 7 ? new int[]{6, 1} : new int[]{dir - 1, dir + 1};
        root.addAll(this.generateBranchPositions(rand, end, f[0], 1 + rand.nextInt(4), 0.5D, 1, (i, remaining) -> rand.nextInt(i * 2 + 1) == 0 ? 0 : -1, (i, length) -> true));
        root.addAll(this.generateBranchPositions(rand, end, f[1], 1 + rand.nextInt(4), 0.5D, 1, (i, remaining) -> rand.nextInt(i * 2 + 1) == 0 ? 0 : -1, (i, length) -> true));
        for (int[] pos : root) this.setBlock(world, pos, WoDBetweenlandsBackport.spiritTreeLog, true, trunkX, trunkZ);
        return root;
    }

    private List<int[]> sideBranchPositions(Random rand, int[] start, int dir) {
        return this.generateBranchPositions(rand, start, dir, 6 + rand.nextInt(5), 0.3D, 0.6D,
                (i, remaining) -> i < remaining / 2 ? 1 : (i >= remaining - 1 && rand.nextInt(2) == 0 ? -1 : 0), (i, length) -> true);
    }

    private List<int[]> generateSideBranch(World world, Random rand, int[] start, int dir, int trunkX, int trunkZ) {
        List<int[]> branch = this.sideBranchPositions(rand, start, dir);
        if (branch.size() > 3) {
            int[] end = branch.get(3);
            int[] f = dir == 0 ? new int[]{1, 7} : dir == 7 ? new int[]{6, 1} : new int[]{dir - 1, dir + 1};
            branch.addAll(this.sideBranchPositions(rand, end, f[0]));
            branch.addAll(this.sideBranchPositions(rand, end, f[1]));
        }
        for (int[] pos : branch) this.setBlock(world, pos, WoDBetweenlandsBackport.spiritTreeLog, true, trunkX, trunkZ);
        return branch;
    }

    private List<int[]> generateTopBranch(World world, Random rand, int[] start, int dir, int trunkX, int trunkZ) {
        List<int[]> branch = this.generateBranchPositions(rand, start, dir, 5 + rand.nextInt(5), 0.1D, 0.2D,
                (i, remaining) -> i < remaining - 1 ? 1 : 0, (i, length) -> i >= length - 1);
        for (int[] pos : branch) this.setBlock(world, pos, WoDBetweenlandsBackport.spiritTreeLog, true, trunkX, trunkZ);
        return branch;
    }

    public List<int[]> generateBranchPositions(Random rand, int[] start, int dir, int length, double defaultCurveWeight, double directedCurveWeight,
                                              BiFunction<Integer, Double, Integer> heightFunction, BiFunction<Integer, Double, Boolean> forceMoveFunction) {
        double remainingBlocks = length;
        List<int[]> blocks = new ArrayList<int[]>(length);
        int[] branch = start;
        double rx = rand.nextDouble() * defaultCurveWeight * 2 - defaultCurveWeight;
        double rz = rand.nextDouble() * defaultCurveWeight * 2 - defaultCurveWeight;
        int[] offset = getDirOffset(dir);
        if (offset[0] != 0) rx = offset[0] * directedCurveWeight;
        if (offset[1] != 0) rz = offset[1] * directedCurveWeight;
        blocks.add(branch);
        for (int i = 0; i < remainingBlocks; i++) {
            int xo = rand.nextDouble() < Math.abs(rx) ? (int) Math.signum(rx) : 0;
            int zo = rand.nextDouble() < Math.abs(rz) ? (int) Math.signum(rz) : 0;
            if (zo == 0 && xo == 0 && forceMoveFunction.apply(i, remainingBlocks)) {
                if (rand.nextDouble() * Math.abs(rx) > rand.nextDouble() * Math.abs(rz)) xo = (int) Math.signum(rx);
                else zo = (int) Math.signum(rz);
            }
            if (Math.abs(xo) == Math.abs(zo) && xo != 0) remainingBlocks -= 0.414D;
            branch = add(branch, xo, heightFunction.apply(i, remainingBlocks), zo);
            blocks.add(branch);
        }
        return blocks;
    }

    private void generateBranchLeaves(World world, Random rand, int[] start, List<int[]> branchBlocks, int trunkX, int trunkZ) {
        for (int[] b : branchBlocks) {
            double ddx = b[0] - start[0], ddy = b[1] - start[1], ddz = b[2] - start[2];
            int dist = (int) Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz);
            if (dist < 2) continue;
            for (int[] s : LEAVES_OFFSETS) {
                int leavesLength = 3 + (rand.nextInt(5) == 0 ? rand.nextInt(dist + 1) : rand.nextInt(dist / 2 + 1));
                for (int yo = 0; yo > -leavesLength; yo--) {
                    int[] leaf = add(b, s[0], s[1] + yo, s[2]);
                    Block state = yo == 0 ? WoDBetweenlandsBackport.spiritTreeLeavesTop : WoDBetweenlandsBackport.spiritTreeLeavesMiddle;
                    if (world.isAirBlock(leaf[0], leaf[1], leaf[2])) {
                        if (yo == -leavesLength + 1 || (yo < -1 && !world.isAirBlock(leaf[0], leaf[1] - 1, leaf[2]))) {
                            this.setBlock(world, leaf, WoDBetweenlandsBackport.spiritTreeLeavesBottom, true, trunkX, trunkZ);
                            break;
                        }
                        this.setBlock(world, leaf, state, true, trunkX, trunkZ);
                    } else {
                        break;
                    }
                }
            }
        }
    }

    private void setBlock(World world, int[] pos, Block block, boolean registerSmallFace, int trunkX, int trunkZ) {
        world.setBlock(pos[0], pos[1], pos[2], block, 0, 2);
        if (!(pos[0] >= trunkX && pos[2] >= trunkZ && pos[0] <= trunkX + 1 && pos[2] <= trunkZ + 1) && registerSmallFace && this.location != null
                && block == WoDBetweenlandsBackport.spiritTreeLog) {
            this.location.smallFaces.add(pos);
        }
    }

    /** 3.9.6 DecorationHelper.generateSubBiomeStructure(gen, 0, 0, 36, SWAMPLANDS_CLEARING, MIXED_GROUND). */
    public static boolean generateInClearing(World world, Random rand, int cx, int cz, net.minecraft.world.biome.BiomeGenBase clearing) {
        List<int[]> candidates = new ArrayList<int[]>();
        int r = 36;
        for (int xo = 0; xo < 32; xo += 3) for (int zo = 0; zo < 32; zo += 3) {
            int x = cx + xo, z = cz + zo;
            if (world.getBiomeGenForCoords(x, z - r) != clearing || world.getBiomeGenForCoords(x + r, z) != clearing
                    || world.getBiomeGenForCoords(x, z + r) != clearing || world.getBiomeGenForCoords(x - r, z) != clearing) continue;
            int y = world.getHeightValue(x, z); // heightmap (1.12: chunk.getHeightValue)
            for (int i = 0; i > -8; i--, y--) {
                if (mixedGround(world.getBlock(x, y, z))) {
                    candidates.add(p(x, y + 1, z));
                    break;
                }
            }
        }
        Collections.shuffle(candidates, rand);
        for (int[] c : candidates) if (new WorldGenSpiritTree().generateStructure(world, rand, c[0], c[1], c[2])) return true;
        return false;
    }
}
