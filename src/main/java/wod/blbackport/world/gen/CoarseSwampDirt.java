package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.BiomeSwampLands;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 Swamplands terrain with Coarse Swamp Dirt, applied to the block arrays of a new chunk (same hook as the giant
 * roots, before the Chunk is built):
 *  - filler: 1.12 BiomeSwamplands.setFillerBlockState(COARSE_SWAMP_DIRT); in 1.7.10 the filler is swamp dirt, so the
 *    swamp dirt right under the surface block of a Swamplands column becomes coarse dirt (a 1.7.10 surface patch of
 *    swamp dirt stays swamp dirt on top);
 *  - patches: 1.12 PatchFeature(0.74, 0.74, COARSE_SWAMP_DIRT): 4 octave Perlin noise seeded by the world seed,
 *    where noise / 1.6 + 1.5 <= 0 the top block (dead grass here and in 1.12) with air above becomes coarse dirt.
 *    The 1.12 biome weight (1 inside the biome, less at the borders) is taken as 1.
 */
public final class CoarseSwampDirt {

    public static boolean enabled = true;

    private static long noiseSeed;
    private static NoiseGeneratorPerlin noise;
    private static final double[] buf = new double[256];
    private static final BiomeGenBase[] biomes = new BiomeGenBase[256];

    private CoarseSwampDirt() {
    }

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Coarse Swamp Dirt", "worldgen", true,
                "1.12 Swamplands: coarse swamp dirt as the filler under the surface and in surface patches (new chunks only).");
    }

    /** Index of the block arrays BL 1.7.10 builds a chunk from. */
    private static int idx(int x, int z, int y) {
        return (x * 16 + z) * 256 + y;
    }

    public static synchronized void generate(World world, int chunkX, int chunkZ, Block[] blocks, byte[] metas) {
        if (!enabled || blocks.length < 65536) return;
        Block coarse = WoDBetweenlandsBackport.coarseSwampDirt;
        long seed = world.getSeed(); // getSeed
        if (noise == null || seed != noiseSeed) {
            noise = new NoiseGeneratorPerlin(new Random(seed), 4);
            noiseSeed = seed;
        }
        // biomes of the 16x16 columns (loadBlockGeneratorData: x + z * 16)
        BiomeGenBase[] biomes = world.getWorldChunkManager().loadBlockGeneratorData(CoarseSwampDirt.biomes, chunkX * 16, chunkZ * 16, 16, 16);
        // getRegion(..., chunkX * 16, chunkZ * 16, 16, 16, 0.74, 0.74, 1); 1.12 reads it as [x * 16 + z]
        noise.func_151599_a(buf, chunkX * 16, chunkZ * 16, 16, 16, 0.74D, 0.74D, 1.0D);
        int top = WorldProviderBetweenlands.LAYER_HEIGHT + 20;

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                BiomeGenBase biome = biomes[x + z * 16];
                if (!(biome instanceof BiomeSwampLands)) continue;
                // patch: the top block with air above
                if (buf[x * 16 + z] * (1.0D / 1.6D) + 1.5D <= 0) {
                    for (int y = top; y > 0; y--) {
                        Block above = blocks[idx(x, z, y + 1)];
                        if (blocks[idx(x, z, y)] == biome.topBlock && (above == null || above == Blocks.air)) {
                            blocks[idx(x, z, y)] = coarse;
                            metas[idx(x, z, y)] = 0;
                            break;
                        }
                    }
                }
                // filler: swamp dirt under the first solid block from the top
                int y = top;
                while (y > 0 && isOpen(blocks[idx(x, z, y)])) y--;
                for (y--; y > 0 && blocks[idx(x, z, y)] == BLBlockRegistry.swampDirt; y--) {
                    blocks[idx(x, z, y)] = coarse;
                    metas[idx(x, z, y)] = 0;
                }
            }
        }
    }

    private static boolean isOpen(Block b) {
        return b == null || b == Blocks.air || b == BLBlockRegistry.swampWater;
    }
}
