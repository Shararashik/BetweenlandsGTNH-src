package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiFunction;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.spirit.EntityTamedSpiritTreeFace;
import wod.blbackport.entity.spirit.EntityWallFace;

/**
 * Port of the 1.12 WorldGenSmallSpiritTree (line by line, int[] instead of BlockPos): grown from the Spirit Tree
 * Sapling. Refused if a full block stands within 4 blocks at heights 2..9. A 1x1 trunk 5..7 high, two main side
 * branches (N + E or W + S), 1..2 diagonal ones, 4 short top branches, strands of spirit leaves on every branch block
 * from the first, 4 roots (one block up where they leave the trunk), root plants (BL root) 1..3 high on a quarter of
 * the root blocks farther than 3 blocks from the trunk, and a tamed face ({@link EntityTamedSpiritTreeFace}) on a free
 * side of a random trunk block.
 */
public class WorldGenSmallSpiritTree extends WorldGenerator {

    private static final int[][] LEAVES_OFFSETS = {{0, 0, 1}, {-1, 0, 0}, {0, 0, -1}, {1, 0, 0}, {0, 1, 0}}; // horizontals + up

    public WorldGenSmallSpiritTree() {
        super(true); // notify: grown by a sapling
    }

    private static int[] p(int x, int y, int z) { return new int[]{x, y, z}; }

    private static int[] add(int[] a, int x, int y, int z) { return new int[]{a[0] + x, a[1] + y, a[2] + z}; }

    @Override
    public boolean generate(World world, Random rand, int px, int py, int pz) { // generate
        int checkRadius = 4;
        for (int xx = -checkRadius; xx <= checkRadius; xx++) for (int zz = -checkRadius; zz <= checkRadius; zz++) for (int yy = 2; yy < 10; yy++) {
            if (!world.isAirBlock(px + xx, py + yy, pz + zz) && world.getBlock(px + xx, py + yy, pz + zz).isNormalCube()) return false; // isNormalCube
        }
        Block log = WoDBetweenlandsBackport.spiritTreeLog;
        int trunkX = px, trunkY = py, trunkZ = pz;
        int height = 5 + rand.nextInt(3);
        List<int[]> facePositions = new ArrayList<int[]>();
        for (int yo = 0; yo < height; yo++) {
            int[] pos = p(trunkX, trunkY + yo, trunkZ);
            this.setBlock(world, pos, log);
            facePositions.add(pos);
        }

        Map<List<int[]>, int[]> branches = new HashMap<List<int[]>, int[]>();
        int[] sideBranch;
        // 4 main branches in the cardinal directions
        if (rand.nextInt(2) == 0) {
            sideBranch = p(trunkX, trunkY + height - 2, trunkZ);
            branches.put(this.generateSideBranch(world, rand, sideBranch, 0), sideBranch);
            sideBranch = p(trunkX + 1, trunkY + height - 2, trunkZ);
            branches.put(this.generateSideBranch(world, rand, sideBranch, 6), sideBranch);
        } else {
            sideBranch = p(trunkX, trunkY + height - 2, trunkZ);
            branches.put(this.generateSideBranch(world, rand, sideBranch, 2), sideBranch);
            sideBranch = p(trunkX, trunkY + height - 2, trunkZ + 1);
            branches.put(this.generateSideBranch(world, rand, sideBranch, 4), sideBranch);
        }
        // 1-2 diagonal branches
        List<Integer> diagonals = new ArrayList<Integer>(Arrays.asList(1, 3, 5, 7));
        int numDiagonals = 1 + rand.nextInt(2);
        for (int i = 0; i < numDiagonals; i++) {
            int dir = diagonals.remove(rand.nextInt(diagonals.size()));
            int[] offset = WorldGenSpiritTree.getDirOffset(dir);
            sideBranch = p(trunkX + offset[0], trunkY + height, trunkZ + offset[1]);
            branches.put(this.generateSideBranch(world, rand, sideBranch, dir), sideBranch);
        }
        // tall branches at the top of the trunk
        sideBranch = p(trunkX, trunkY + height, trunkZ);
        branches.put(this.generateTopBranch(world, rand, sideBranch, 1), sideBranch);
        sideBranch = p(trunkX + 1, trunkY + height, trunkZ + 1);
        branches.put(this.generateTopBranch(world, rand, sideBranch, 5), sideBranch);
        sideBranch = p(trunkX, trunkY + height, trunkZ + 1);
        branches.put(this.generateTopBranch(world, rand, sideBranch, 3), sideBranch);
        sideBranch = p(trunkX + 1, trunkY + height, trunkZ);
        branches.put(this.generateTopBranch(world, rand, sideBranch, 7), sideBranch);

        for (Map.Entry<List<int[]>, int[]> branch : branches.entrySet()) {
            this.generateBranchLeaves(world, rand, branch.getValue(), branch.getKey());
        }

        // roots
        List<int[]> rootBlocks = new ArrayList<int[]>();
        rootBlocks.addAll(this.generateRoot(world, rand, p(trunkX + rand.nextInt(2), trunkY - 1, trunkZ), 0, trunkX, trunkY, trunkZ));
        rootBlocks.addAll(this.generateRoot(world, rand, p(trunkX, trunkY - 1, trunkZ + rand.nextInt(2)), 2, trunkX, trunkY, trunkZ));
        rootBlocks.addAll(this.generateRoot(world, rand, p(trunkX + rand.nextInt(2), trunkY - 1, trunkZ + 1), 4, trunkX, trunkY, trunkZ));
        rootBlocks.addAll(this.generateRoot(world, rand, p(trunkX + 1, trunkY - 1, trunkZ + rand.nextInt(2)), 6, trunkX, trunkY, trunkZ));
        for (int[] rootBlock : rootBlocks) {
            double dx = rootBlock[0] + 0.5D - (trunkX + 1.0D), dz = rootBlock[2] + 0.5D - (trunkZ + 1.0D);
            if (rand.nextInt(4) == 0 && dx * dx + dz * dz >= 9 && world.isAirBlock(rootBlock[0], rootBlock[1] + 1, rootBlock[2])) {
                int rootHeight = 1 + rand.nextInt(3);
                for (int yo = 0; yo < rootHeight; yo++) {
                    int[] pos = add(rootBlock, 0, 1 + yo, 0);
                    if (world.isAirBlock(pos[0], pos[1], pos[2])) this.setBlock(world, pos, BLBlockRegistry.root);
                    else break;
                }
            }
        }

        if (!world.isRemote) this.trySpawnFace(world, rand, new EntityTamedSpiritTreeFace(world), facePositions);
        return true;
    }

    private void trySpawnFace(World world, Random rand, EntityTamedSpiritTreeFace face, List<int[]> locations) {
        List<int[]> anchors = new ArrayList<int[]>(locations);
        Collections.shuffle(anchors, rand);
        for (int[] anchor : anchors) {
            List<Integer> facings = new ArrayList<Integer>();
            for (int f : EntityWallFace.HORIZONTALS) facings.add(f);
            Collections.shuffle(facings, rand);
            for (int facing : facings) {
                if (face.checkAnchorAt(anchor, facing, EntityWallFace.UP, EntityWallFace.CHECK_ALL) == 0) {
                    face.onSpawnWithEgg(null); // onSpawnWithEgg: variant
                    face.setPositionToAnchor(anchor, facing, EntityWallFace.UP);
                    world.spawnEntityInWorld(face);
                    return;
                }
            }
        }
    }

    private List<int[]> generateRoot(World world, Random rand, int[] start, int dir, int trunkX, int trunkY, int trunkZ) {
        List<int[]> root = this.generateBranchPositions(rand, start, dir, 1 + rand.nextInt(2), 0.9D, 0.8D,
                (i, remaining) -> i < 2 ? 0 : rand.nextInt((i - 2) * 2 + 2) == 0 ? 0 : -1, (i, length) -> true);
        for (int k = 0; k < root.size(); k++) {
            int[] pos = root.get(k);
            if (Math.abs(pos[0] - trunkX) + Math.abs(pos[2] - trunkZ) == 1) {
                root.add(k, add(pos, 0, 1, 0));
                break;
            }
        }
        for (int[] pos : root) this.setBlock(world, pos, WoDBetweenlandsBackport.spiritTreeLog);
        return root;
    }

    private List<int[]> generateSideBranch(World world, Random rand, int[] start, int dir) {
        List<int[]> branch = this.generateBranchPositions(rand, start, dir, 1 + rand.nextInt(2), 0.3D, 0.6D,
                (i, remaining) -> i < remaining / 2 ? 1 : (i >= remaining - 1 && rand.nextInt(2) == 0 ? -1 : 0), (i, length) -> true);
        for (int[] pos : branch) this.setBlock(world, pos, WoDBetweenlandsBackport.spiritTreeLog);
        return branch;
    }

    private List<int[]> generateTopBranch(World world, Random rand, int[] start, int dir) {
        List<int[]> branch = this.generateBranchPositions(rand, start, dir, 1 + rand.nextInt(3), 0.1D, 0.2D,
                (i, remaining) -> i < remaining - 1 ? 1 : 0, (i, length) -> i >= length - 1);
        for (int[] pos : branch) this.setBlock(world, pos, WoDBetweenlandsBackport.spiritTreeLog);
        return branch;
    }

    private List<int[]> generateBranchPositions(Random rand, int[] start, int dir, int length, double defaultCurveWeight, double directedCurveWeight,
                                               BiFunction<Integer, Double, Integer> heightFunction, BiFunction<Integer, Double, Boolean> forceMoveFunction) {
        double remainingBlocks = length;
        List<int[]> blocks = new ArrayList<int[]>(length);
        int[] branch = start;
        double rx = rand.nextDouble() * defaultCurveWeight * 2 - defaultCurveWeight;
        double rz = rand.nextDouble() * defaultCurveWeight * 2 - defaultCurveWeight;
        int[] offset = WorldGenSpiritTree.getDirOffset(dir);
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
            if (Math.abs(xo) == Math.abs(zo) && xo != 0) remainingBlocks -= 0.414D; // sqrt(2)-1
            branch = add(branch, xo, heightFunction.apply(i, remainingBlocks), zo);
            blocks.add(branch);
        }
        return blocks;
    }

    private void generateBranchLeaves(World world, Random rand, int[] start, List<int[]> branchBlocks) {
        for (int[] b : branchBlocks) {
            double ddx = b[0] - start[0], ddy = b[1] - start[1], ddz = b[2] - start[2];
            int dist = (int) Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz);
            if (dist < 1) continue;
            for (int[] s : LEAVES_OFFSETS) {
                int leavesLength = 3 + (rand.nextInt(5) == 0 ? rand.nextInt(dist + 1) : rand.nextInt(dist / 2 + 1));
                for (int yo = 0; yo > -leavesLength; yo--) {
                    int[] leaf = add(b, s[0], s[1] + yo, s[2]);
                    Block state = yo == 0 ? WoDBetweenlandsBackport.spiritTreeLeavesTop : WoDBetweenlandsBackport.spiritTreeLeavesMiddle;
                    if (world.isAirBlock(leaf[0], leaf[1], leaf[2])) {
                        if (yo == -leavesLength + 1 || (yo < -1 && !world.isAirBlock(leaf[0], leaf[1] - 1, leaf[2]))) {
                            this.setBlock(world, leaf, WoDBetweenlandsBackport.spiritTreeLeavesBottom);
                            break;
                        }
                        this.setBlock(world, leaf, state);
                    } else {
                        break;
                    }
                }
            }
        }
    }

    private void setBlock(World world, int[] pos, Block block) {
        this.func_150515_a(world, pos[0], pos[1], pos[2], block); // setBlockAndNotifyAdequately
    }
}
