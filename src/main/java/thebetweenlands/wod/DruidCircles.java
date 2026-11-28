package thebetweenlands.wod;

import cpw.mods.fml.common.FMLLog;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.config.Configuration;

/**
 * WoD: from WoDCompat 1.28 (MixinWorldGenDruidCircle + DruidCircles), now called by WorldGenDruidCircle itself.
 * Chooses sites for the druid circles of The Betweenlands. The mod compares the block at World.getHeightValue with the
 * biome top block, but that height is the first block above the ground, so its check almost never passes.
 */
public final class DruidCircles {

    /** Tries per chosen chunk. Trees and uneven ground reject many sites. */
    public static final int ATTEMPTS = 16;
    /** With centers at 8..23, a circle of radius 7 stays in the chunks that exist during population. */
    private static final int CENTER_OFFSET = 8;
    private static final int CENTER_RANGE = 16;
    private static final int CIRCLE_RADIUS = 6;
    private static final int MAX_HEIGHT_DIFFERENCE = 2;

    /** Chunks of the grid cell where its one candidate can be, along each axis. */
    private static final int CANDIDATE_RANGE = 7;
    private static final long SEED_SALT = 7236419L;

    private static int spacing = 14;
    private static boolean swampOnly;

    private DruidCircles() {}

    public static void init(Configuration config) {
        int minDistance = config.getInt("Druid Circle Min Distance", "worldgen", spacing - CANDIDATE_RANGE + 1, 1, 1000,
                "The smallest distance in chunks between two druid circles, along x or z."
                        + " They are tried in swamp, forest, plains and snowy biomes on a grid, so a higher number also means fewer circles.");
        spacing = minDistance + CANDIDATE_RANGE - 1;
        swampOnly = config.getBoolean("Druid Circles Swamp Only", "worldgen", false,
                "Druid circles only in swamp biomes (SWAMP in the biome dictionary, plus Land of Lakes Marsh), as the original mod. false = also forests, plains and snowy biomes.");
    }

    /**
     * Each grid cell has one candidate chunk, placed like vanilla villages: the free part of a cell keeps the candidates
     * of neighbour cells apart, with no saved list of circles. Takes block coordinates of the chunk origin.
     */
    public static boolean isCandidateChunk(World world, int blockX, int blockZ) {
        int chunkX = blockX >> 4;
        int chunkZ = blockZ >> 4;
        int cellX = Math.floorDiv(chunkX, spacing);
        int cellZ = Math.floorDiv(chunkZ, spacing);
        Random cell = new Random(world.getSeed() + cellX * 341873128712L + cellZ * 132897987541L + SEED_SALT);
        return chunkX == cellX * spacing + cell.nextInt(CANDIDATE_RANGE)
                && chunkZ == cellZ * spacing + cell.nextInt(CANDIDATE_RANGE);
    }

    /** Takes a block coordinate of the chunk origin. */
    public static int randomCenter(Random random, int chunkOrigin) {
        return chunkOrigin + CENTER_OFFSET + random.nextInt(CENTER_RANGE);
    }

    public static void logPlaced(World world, int x, int y, int z) {
        FMLLog.info("[Betweenlands] Druid circle at %d %d %d", x, y, z);
        onPlaced(world, x, y, z, x - CIRCLE_RADIUS - 1, z - CIRCLE_RADIUS - 1, x + CIRCLE_RADIUS + 1, z + CIRCLE_RADIUS + 1);
    }

    /**
     * Called for every druid circle built: center, then its box (minX, minZ, maxX, maxZ). Empty on purpose: WoDCompat
     * hooks it (mixin) to record the circle for its structure compass.
     */
    public static void onPlaced(World world, int x, int y, int z, int minX, int minZ, int maxX, int maxZ) {
    }

    /** Why the last findGround call returned -1, for the log. */
    public static String lastReason = "";

    /**
     * Returns the ground height of a suitable site, or -1. The top solid block is used, not the height map: the height
     * map stops on tree crowns, so in forests the old check almost always found leaves instead of ground.
     */
    public static int findGround(World world, int x, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (!isSuitableBiome(biome)) {
            lastReason = "biome " + biome.biomeName;
            return -1;
        }
        int y = world.getTopSolidOrLiquidBlock(x, z) - 1;
        if (y <= 0) {
            lastReason = "no ground";
            return -1;
        }
        Block ground = world.getBlock(x, y, z);
        if (!isGround(ground, biome)) {
            lastReason = "ground " + Block.blockRegistry.getNameForObject(ground);
            return -1;
        }
        for (int dx = -CIRCLE_RADIUS; dx <= CIRCLE_RADIUS; dx += CIRCLE_RADIUS) {
            for (int dz = -CIRCLE_RADIUS; dz <= CIRCLE_RADIUS; dz += CIRCLE_RADIUS) {
                int height = world.getTopSolidOrLiquidBlock(x + dx, z + dz) - 1;
                if (Math.abs(height - y) > MAX_HEIGHT_DIFFERENCE) {
                    lastReason = "slope";
                    return -1;
                }
            }
        }
        return y;
    }

    /**
     * Ancient Warfare and other structures may already stand here: a circle next to a fenced camp or a village looks
     * like a generation bug. Looks a few blocks beyond the circle.
     */
    public static boolean isNearBuilding(World world, int x, int y, int z) {
        if (BuiltUpArea.isBuiltUp(world, x, y, z, CIRCLE_RADIUS + 8, 6, 10, 1)) {
            lastReason = "buildings near: " + BuiltUpArea.lastFound;
            return true;
        }
        return false;
    }

    public static void logNoSite(int chunkX, int chunkZ, String reasons) {
        FMLLog.info("[Betweenlands] Druid circle candidate chunk %d %d: no site (%s)", chunkX >> 4, chunkZ >> 4, reasons);
    }

    /** Biomes O' Plenty leaves its Land of Lakes Marsh sub-biome without any dictionary tag. */
    private static boolean isSuitableBiome(BiomeGenBase biome) {
        if (swampOnly) {
            return BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SWAMP) || "Land of Lakes Marsh".equals(biome.biomeName);
        }
        return BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SWAMP)
                || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.FOREST)
                || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.PLAINS)
                || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)
                || "Land of Lakes Marsh".equals(biome.biomeName);
    }

    private static boolean isGround(Block block, BiomeGenBase biome) {
        if (block == biome.topBlock || block == biome.fillerBlock) {
            return true;
        }
        Material material = block.getMaterial();
        return material == Material.grass // grass
                || material == Material.ground // ground
                || material == Material.sand // sand
                || material == Material.clay // clay
                || material == Block.getBlockFromName("snow").getMaterial(); // snow block
    }
}
