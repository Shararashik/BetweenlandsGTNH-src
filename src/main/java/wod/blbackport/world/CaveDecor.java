package wod.blbackport.world;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * The parts of the 3.9.6 DecorationHelper.populateCaves (all biomes) that BL 1.7.10 does not have: Lyestone (100
 * attempts), underground moss (25), underground lichen (5), underground pebble piles on land and in water (8 each).
 * Moss and lichen are the 1.7.10 wallPlants (same plates; the lichen texture is identical, 1.7.10 moss is pre-coloured).
 * Speleothems, life crystal stalactites, cave pots, thorns, cave moss, hangers and cave grass already exist in 1.7.10.
 * Heights are the 1.12 ones mapped onto the 1.7.10 layers (1.12: pitstone 45, caves up to 110; 1.7.10: 34 and 70).
 */
public final class CaveDecor {

    public static boolean enabled = true;
    /** Stage 4C: Deepman and Lake Cavern simulacra (part of the 3.9.6 populateCaves), Rootman in Raised Isles. */
    public static boolean simulacra = true;

    private CaveDecor() {
    }

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Cave Decor", "worldgen", true,
                "1.12 cave decor in new Betweenlands chunks: Lyestone, underground moss and lichen, pebble piles in caves.");
        simulacra = config.getBoolean("Simulacra", "worldgen", true,
                "3.9.6 simulacrum statues (decoration only): Deepman on betweenstone (5 attempts per chunk), Lake Cavern on pitstone by water (0.6), Rootman on giant roots under Raised Isles floating islands (3).");
    }

    /** 1.12 y (layer 120, pitstone 45, caves to 110) to 1.7.10 y (layer 80, pitstone 34, caves to 70). */
    static int mapY(float y12) {
        if (y12 <= 45) return Math.round(y12 * 34.0F / 45.0F);
        return 34 + Math.round((y12 - 45) * (70.0F - 34.0F) / (110.0F - 45.0F));
    }

    /** 1.12 CubicBezier.eval: y of a cubic Bezier from 0 to 1 with control values b1, b2. */
    static float bezier(float b1, float b2, float t) {
        float u = 1 - t;
        return 3 * t * u * u * b1 + 3 * t * t * u * b2 + t * t * t;
    }

    private static int padXZ(Random rand) {
        return rand.nextInt(16) + 8; // DecoratorPositionProvider.offsetXZ() (padding 8)
    }

    public static void populate(World world, Random rand, int cx, int cz) {
        if (!enabled) return;
        // 3.9.6: generate(100, generateLyestone): y = 110 - nextInt(65) on limestone with air above
        for (int i = 0; i < 100; i++) {
            int x = cx + padXZ(rand), y = mapY(110 - rand.nextInt(65)), z = cz + padXZ(rand);
            lyestone(world, rand, x, y, z);
        }
        // generate(25, generateUndergroundMossCluster) / generate(5, ...Lichen): y = CAVE_MOSS_Y_CDF(0.5, 0.8) * 95 + 15
        for (int i = 0; i < 25; i++) {
            int x = cx + padXZ(rand), y = mapY(bezier(1.0F, 1.0F, rand.nextFloat()) * 95 + 15.5F), z = cz + padXZ(rand);
            mossCluster(world, rand, x, y, z, MOSS_META, 4, 80);
        }
        for (int i = 0; i < 5; i++) {
            int x = cx + padXZ(rand), y = mapY(bezier(1.0F, 1.0F, rand.nextFloat()) * 95 + 15.5F), z = cz + padXZ(rand);
            mossCluster(world, rand, x, y, z, LICHEN_META, 3, 40);
        }
        // generate(8, generateUndergroundPebbleClusterLand / Water): y = PEBBLE_Y_CDF(0, 1, 0, 1), b1 = b2 = 1 * 95 + 15
        if (PebbleGenerator.enabled) {
            for (int i = 0; i < 8; i++) {
                int x = cx + padXZ(rand), y = mapY(bezier(1.0F, 1.0F, rand.nextFloat()) * 95 + 15.5F), z = cz + padXZ(rand);
                PebbleGenerator.cluster(world, rand, x, y, z, false);
            }
            for (int i = 0; i < 8; i++) {
                int x = cx + padXZ(rand), y = mapY(bezier(1.0F, 1.0F, rand.nextFloat()) * 95 + 15.5F), z = cz + padXZ(rand);
                PebbleGenerator.cluster(world, rand, x, y, z, true);
            }
        }
        if (simulacra) {
            // generate(5, generateDeepmanSimulacrum): y = 100 + nextInt(55)
            for (int i = 0; i < 5; i++) {
                int x = cx + padXZ(rand), y = mapY(100 + rand.nextInt(55)), z = cz + padXZ(rand);
                wod.blbackport.world.gen.WorldGenSimulacrum.generate(world, rand, x, y, z, wod.blbackport.world.gen.WorldGenSimulacrum.DEEPMAN);
            }
            // generate(0.6F, generateLakeCavernSimulacrum): y = 18
            if (rand.nextFloat() <= 0.6F) {
                int x = cx + padXZ(rand), z = cz + padXZ(rand);
                for (int start = 22; start >= 10; start -= 4) { // 1.12: exactly y 18 (here 14), which in 1.7.10 caves is almost never air
                    if (wod.blbackport.world.gen.WorldGenSimulacrum.generate(world, rand, x, start, z, wod.blbackport.world.gen.WorldGenSimulacrum.LAKE_CAVERN)) break;
                }
            }
        }
    }

    /** 3.9.6 WorldGenLyestone: a limestone surface spot becomes a patch of Lyestone (1 in 36 tries, config 35 + 1). */
    private static void lyestone(World world, Random rand, int x, int y, int z) {
        if (world.getBlock(x, y, z) != BLBlockRegistry.limestone || !world.isAirBlock(x, y + 1, z)) return;
        if (rand.nextInt(1 + 35) != 0) return;
        for (int xx = -2; xx <= 2; xx++) for (int zz = -2; zz <= 2; zz++) for (int yy = -1; yy <= 1; yy++) {
            double dst = Math.sqrt(xx * xx + yy * yy + zz * zz);
            if (rand.nextInt((int) Math.ceil(dst / 1.4D) + 1) == 0
                    && world.isAirBlock(x + xx, y + yy + 1, z + zz)
                    && world.getBlock(x + xx, y + yy, z + zz) == BLBlockRegistry.limestone) {
                world.setBlock(x + xx, y + yy, z + zz, WoDBetweenlandsBackport.lyestone, 0, 2);
            }
        }
    }

    /** 1.7.10 wallPlants: moss meta 2 + facing, lichen 8 + facing (facing = ForgeDirection away from the support). */
    public static final int MOSS_META = 2, LICHEN_META = 8;

    /** 1.12 BlockMoss.canPlaceAt: horizontal facings need a solid side, up/down a solid top on the block behind. */
    public static boolean canStay(World world, int x, int y, int z, int facing) {
        ForgeDirection f = ForgeDirection.getOrientation(facing);
        int bx = x - f.offsetX, by = y - f.offsetY, bz = z - f.offsetZ;
        if (facing >= 2) return world.isSideSolid(bx, by, bz, f, true);
        return world.isSideSolid(bx, by, bz, ForgeDirection.UP, true);
    }

    /** 1.12 WorldGenMossCluster(state, offset, attempts) with the 1.7.10 wallPlants block. */
    public static void mossCluster(World world, Random rand, int x, int y, int z, int baseMeta, int offset, int attempts) {
        Block block = BLBlockRegistry.wallPlants;
        while (y > 0 && (world.isAirBlock(x, y, z) || world.getBlock(x, y, z).isLeaves(world, x, y, z))) y--;
        for (int i = 0; i < attempts; i++) {
            int px = x + rand.nextInt(offset) - rand.nextInt(offset);
            int py = y + rand.nextInt(offset / 2 + 1) - rand.nextInt(offset / 2 + 1);
            int pz = z + rand.nextInt(offset) - rand.nextInt(offset);
            if (world.isAirBlock(px, py, pz) && block.canPlaceBlockAt(world, px, py, pz)) {
                int facing = rand.nextInt(6);
                if (canStay(world, px, py, pz, facing)) {
                    world.setBlock(px, py, pz, block, baseMeta + facing, 2);
                }
            }
        }
    }
}
