package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 WorldGenRootPodRoots: what a planted Root Pod grows into. On plant soil: a stack of 1.7.10 roots (1 to height
 * of free air + 0..3, needs 2 free blocks), giant root blocks under it, around it and in up to 32 spots of plant soil
 * within 3 blocks, plus 10 rounds of swamp plants within 3 blocks (+-1 in height): double swamp tallgrass, tall cattail,
 * swamp tallgrass, 1 in 5 cattail, 1 in 3 shoots. 1.12 DecorationHelper clusters are single plants here.
 */
public class WorldGenRootPodRoots extends WorldGenerator {

    public WorldGenRootPodRoots() {
        super(true);
    }

    /** 1.12 SurfaceType.PLANT_DECORATION_SOIL with 1.7.10 blocks. */
    static boolean isPlantSoil(Block b) {
        return b == BLBlockRegistry.swampGrass || b == BLBlockRegistry.deadGrass || b == BLBlockRegistry.swampDirt
                || b == BLBlockRegistry.mud || b == BLBlockRegistry.peat || b == BLBlockRegistry.sludgyDirt
                || b == BLBlockRegistry.slimyGrass || b == WoDBetweenlandsBackport.coarseSwampDirt;
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) { // generate
        if (!isPlantSoil(world.getBlock(x, y - 1, z)) || !this.generateRootsStack(world, rand, x, y, z)) return false;
        for (int i = 0; i < 10; ++i) {
            this.plantDouble(world, rand, x, y, z, BLBlockRegistry.doubleSwampTallgrass);
            this.plantDouble(world, rand, x, y, z, BLBlockRegistry.tallCattail);
            this.plant(world, rand, x, y, z, BLBlockRegistry.swampTallGrass);
            if (rand.nextInt(5) == 0) this.plant(world, rand, x, y, z, BLBlockRegistry.catTail);
            if (rand.nextInt(3) == 0) this.plant(world, rand, x, y, z, BLBlockRegistry.shoots);
        }
        Block root = WoDBetweenlandsBackport.giantRoot;
        world.setBlock(x, y - 1, z, root, 0, 3);
        int[][] sides = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}}; // 1.12 HORIZONTALS
        for (int[] s : sides) {
            if (isPlantSoil(world.getBlock(x + s[0], y - 1, z + s[1]))) world.setBlock(x + s[0], y - 1, z + s[1], root, 0, 3);
        }
        for (int i = 0; i < 32; ++i) {
            int rx = rand.nextInt(7) - 3, rz = rand.nextInt(7) - 3;
            if (rx != 0 || rz != 0) {
                int py = y + rand.nextInt(3) - 2;
                if (isPlantSoil(world.getBlock(x + rx, py, z + rz))) world.setBlock(x + rx, py, z + rz, root, 0, 3);
            }
        }
        return true;
    }

    private boolean generateRootsStack(World world, Random rand, int x, int y, int z) {
        int height = 6;
        for (int yo = 0; yo < 6; ++yo) {
            if (!world.isAirBlock(x, y + yo, z)) {
                height = yo;
                break;
            }
        }
        if (height < 2) return false;
        height = rand.nextInt(height) + 1 + rand.nextInt(4);
        for (int yo = 0; yo < height; ++yo) {
            if (!world.isAirBlock(x, y + yo, z)) break;
            world.setBlock(x, y + yo, z, BLBlockRegistry.root, 0, 2);
        }
        return true;
    }

    private void plant(World world, Random rand, int x, int y, int z, Block plant) {
        int px = x + rand.nextInt(7) - 3, py = y + rand.nextInt(3) - 1, pz = z + rand.nextInt(7) - 3;
        if (world.isAirBlock(px, py, pz) && isPlantSoil(world.getBlock(px, py - 1, pz))) world.setBlock(px, py, pz, plant, 0, 2);
    }

    private void plantDouble(World world, Random rand, int x, int y, int z, Block plant) {
        int px = x + rand.nextInt(7) - 3, py = y + rand.nextInt(3) - 1, pz = z + rand.nextInt(7) - 3;
        if (world.isAirBlock(px, py, pz) && world.isAirBlock(px, py + 1, pz) && isPlantSoil(world.getBlock(px, py - 1, pz))) {
            world.setBlock(px, py, pz, plant, 0, 2);
            world.setBlock(px, py + 1, pz, plant, 8, 2);
        }
    }
}
