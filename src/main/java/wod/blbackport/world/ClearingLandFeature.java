package wod.blbackport.world;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import thebetweenlands.world.ChunkProviderBetweenlands;
import thebetweenlands.world.biomes.base.BiomeGenBaseBetweenlands;
import thebetweenlands.world.biomes.feature.base.BiomeNoiseFeature;

/**
 * Dry flat ground of the clearings. In BL 1.7.10 the noise terrain of Swamplands and Sludge Plains lies well under the
 * water layer (y 80) and the land is made by FlatLandNoiseFeature (fills betweenstone up to the layer plus a noise height,
 * with river channels); without it (0.41) the clearings were open water. 1.12 clearings are dry and nearly flat (layer
 * height + 2 for Swamplands Clearing, + 4 for Sludge Plains Clearing, variation 1 / 0.5): here betweenstone is filled
 * from the top of the noise terrain up to layer + offset, plus 0..variation by a Perlin noise; higher terrain is left.
 */
public class ClearingLandFeature extends BiomeNoiseFeature {

    private static final int LAYER = 80;
    private final int offset, variation;
    private NoiseGeneratorPerlin noiseGen;
    private double[] noise = new double[256];

    public ClearingLandFeature(int offset, int variation) {
        this.offset = offset;
        this.variation = variation;
    }

    @Override
    public void initializeNoiseGen(Random rng, BiomeGenBaseBetweenlands biome) {
        this.noiseGen = new NoiseGeneratorPerlin(rng, 4);
    }

    @Override
    public void generateNoise(int chunkX, int chunkZ, BiomeGenBaseBetweenlands biome) {
        this.noise = this.noiseGen.func_151599_a(this.noise, chunkX * 16, chunkZ * 16, 16, 16, 0.04D, 0.04D, 1.0D); // getRegion
    }

    @Override
    public void preReplaceStackBlocks(int x, int z, Block[] blocks, byte[] meta, BiomeGenBaseBetweenlands biome, ChunkProviderBetweenlands provider,
                                      BiomeGenBase[] biomes, Random rng) {
        int slice = blocks.length / 256;
        int lowest = 0;
        for (int i = 0; i < LAYER; i++) {
            int y = LAYER - i;
            Block at = blocks[BiomeGenBaseBetweenlands.getBlockArrayIndex(x, y, z, slice)];
            if (at != null && at != provider.layerBlock && at.getMaterial() != net.minecraft.block.material.Material.air) {
                lowest = y + 1;
                break;
            }
        }
        double n = this.noise[x * 16 + z] / 8.0D; // about -1..1
        int extra = this.variation <= 0 ? 0 : (int) Math.floor((n * 0.5D + 0.5D) * (this.variation + 1));
        int top = LAYER + this.offset + Math.max(0, Math.min(this.variation, extra));
        for (int y = lowest; y < top; y++) {
            int idx = BiomeGenBaseBetweenlands.getBlockArrayIndex(x, y, z, slice);
            Block b = blocks[idx];
            if (b == null || b == provider.layerBlock || b.getMaterial() == net.minecraft.block.material.Material.air) blocks[idx] = provider.baseBlock;
        }
    }
}
