package wod.blbackport.world;

import cpw.mods.fml.common.IWorldGenerator;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.BiomeCoarseIslands;
import thebetweenlands.world.biomes.BiomeDeepWaters;
import thebetweenlands.world.biomes.BiomeMarsh;
import thebetweenlands.world.biomes.BiomePatchyIslands;
import thebetweenlands.world.biomes.BiomeSwampLands;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Pebble piles of the 1.12 biome decorators (DecorationHelper.generatePebbleClusterLand / Water + WorldGenPebbleCluster),
 * run after BL's own decoration of the chunk, with the 1.12 frequencies (author's decision, 0.10): Swamplands, Coarse
 * Islands, Patchy Islands 4 land + 10 water attempts per chunk, Marsh 2 + 4, Deep Waters 50 water, Sludge Plains none.
 * An attempt starts where 1.12 DecoratorPositionProvider.getRandomPos puts it: x/z = chunk corner + 8..23, y = height at
 * the chunk corner + nextInt(16) - 8. It must be air above ground (land: 1.12 MIXED_GROUND_AND_UNDERGROUND, water:
 * MIXED_GROUND), so most attempts fail, as in 1.12. In 0.7-0.9 every attempt started on the surface, which gave far
 * more pebbles than 1.12. The cluster then tries 128 spots within +-8 blocks (+-4 vertically): land piles on free
 * ground, water piles in swamp water sources. Positions stay inside the 2x2 chunks being populated.
 */
public class PebbleGenerator implements IWorldGenerator {

    public static boolean enabled = true, shallowWater = false;

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Pebble Piles", "worldgen", true,
                "1.12 pebble piles (land and underwater) in new Betweenlands chunks.");
        shallowWater = config.getBoolean("Pebble Piles In Shallow Water", "worldgen", false,
                "Underwater pebble piles also outside Deep Waters (1.12: Swamplands, Coarse Islands, Patchy Islands, Marsh, Swamplands Clearing). Off by the author's request (0.42).");
        // 0.8-0.9 options, replaced by the 1.12 frequencies
        if (config.hasCategory("worldgen")) {
            config.getCategory("worldgen").remove("Pebble Amount");
            config.getCategory("worldgen").remove("Pebble Cluster Tries");
        }
    }

    @Override
    public void generate(Random rand, int chunkX, int chunkZ, World world, IChunkProvider gen, IChunkProvider provider) {
        if (!enabled || !(world.provider instanceof WorldProviderBetweenlands)) return;
        int cx = chunkX * 16, cz = chunkZ * 16;
        BiomeGenBase biome = world.getBiomeGenForCoords(cx + 16, cz + 16); // getBiomeGenForCoords
        int land, water;
        if (biome instanceof BiomeSwampLands || biome instanceof BiomeCoarseIslands || biome instanceof BiomePatchyIslands) {
            land = 4;
            water = 10;
        } else if (BiomeClearings.isSwamplandsClearing(biome)) { // 3.9.6 BiomeDecoratorSwamplandsClearing
            land = 6;
            water = 8;
        } else if (biome instanceof BiomeMarsh) {
            land = 2;
            water = 4;
        } else if (biome instanceof BiomeDeepWaters) {
            land = 0;
            water = 50;
        } else {
            return;
        }
        if (!shallowWater && !(biome instanceof BiomeDeepWaters)) water = 0;
        int baseY = world.getHeightValue(cx, cz); // height at the chunk corner, as DecoratorPositionProvider.init
        for (int i = 0; i < land; i++) attempt(world, rand, cx, cz, baseY, false);
        for (int i = 0; i < water; i++) attempt(world, rand, cx, cz, baseY, true);
    }

    private static void attempt(World world, Random rand, int cx, int cz, int baseY, boolean water) {
        int x = cx + 8 + rand.nextInt(16), y = baseY + rand.nextInt(16) - 8, z = cz + 8 + rand.nextInt(16);
        Block below = world.getBlock(x, y - 1, z);
        if (!world.isAirBlock(x, y, z) || !(isGround(below) || !water && isUnderground(below))) return;
        cluster(world, rand, x, y, z, water);
    }

    /** 1.12 SurfaceType.UNDERGROUND (part of MIXED_GROUND_AND_UNDERGROUND for land piles). */
    private static boolean isUnderground(Block b) {
        return b == BLBlockRegistry.betweenstone || b == BLBlockRegistry.pitstone
                || b instanceof thebetweenlands.blocks.ores.BlockGenericOre;
    }

    /** 1.12 WorldGenPebbleCluster(state, offset 8, attempts 128). */
    static void cluster(World world, Random rand, int x, int y, int z, boolean water) {
        while (y > 0 && (world.isAirBlock(x, y, z) || world.getBlock(x, y, z).isLeaves(world, x, y, z))) y--;
        for (int i = 0; i < 128; i++) {
            int px = x + rand.nextInt(8) - rand.nextInt(8);
            int py = y + rand.nextInt(5) - rand.nextInt(5);
            int pz = z + rand.nextInt(8) - rand.nextInt(8);
            Block b = world.getBlock(px, py, pz);
            int type = rand.nextInt(9);
            if (wod.blbackport.world.gen.mud.SludgeDungeons.get(world).dungeonAt(px, py, pz) != null) continue; // not in the Sludge Worm Dungeon // 1.12: nextInt(values + 1), byMetadata(8) = ONE
            if (type == 8) type = 0;
            if (!water) {
                if (b.isAir(world, px, py, pz) && WoDBetweenlandsBackport.pebblePile.canPlaceBlockAt(world, px, py, pz)) {
                    world.setBlock(px, py, pz, WoDBetweenlandsBackport.pebblePile, type, 2);
                }
            } else if (b == BLBlockRegistry.swampWater && world.getBlockMetadata(px, py, pz) == 0
                    && WoDBetweenlandsBackport.pebblePileWater.canPlaceBlockAt(world, px, py, pz)) {
                world.setBlock(px, py, pz, WoDBetweenlandsBackport.pebblePileWater, type, 2);
            }
        }
    }

    /** 1.12 SurfaceType.MIXED_GROUND (grass, dirt, sand types) with the 1.7.10 blocks. */
    private static boolean isGround(Block b) {
        return b == BLBlockRegistry.swampGrass || b == BLBlockRegistry.deadGrass || b == BLBlockRegistry.swampDirt
                || b == BLBlockRegistry.mud || b == BLBlockRegistry.peat || b == BLBlockRegistry.sludgyDirt
                || b == BLBlockRegistry.silt;
    }
}
