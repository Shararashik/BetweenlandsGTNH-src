package thebetweenlands.world.genlayer;

import net.minecraft.world.WorldType;
import net.minecraft.world.gen.layer.*;

public abstract class GenLayerBetweenlands
        extends GenLayer
{
    public GenLayerBetweenlands(long seed) {
        super(seed);
    }

    /** WoD: the chain with the 3.9.6 clearing branches (wod.blbackport.world.layer.ClearingLayers). */
    public static GenLayer[] initializeAllBiomeGenerators(long seed, WorldType worldType) {
        return wod.blbackport.world.layer.ClearingLayers.build(seed, worldType);
    }

    /** The original 1.7.10 chain (ClearingLayers rebuilds it with the same layers and seeds). */
    public static GenLayer[] initializeAllBiomeGeneratorsOriginal(long seed, WorldType worldType) {
        byte biomeSize = getModdedBiomeSize(worldType, (byte) (worldType == WorldType.LARGE_BIOMES ? 7 : 5));

        GenLayer genLayer = new GenLayerIsland(1L);
        genLayer = new GenLayerFuzzyZoom(2000L, genLayer);

        genLayer = new GenLayerBetweenlandsBiome(100L, genLayer);
        genLayer = GenLayerZoom.magnify(2000L, genLayer, 1);

        genLayer = new GenLayerSubBiomes(101L, genLayer);
        genLayer = GenLayerZoom.magnify(2100L, genLayer, biomeSize);

        genLayer = new GenLayerVoronoiZoom(10L, genLayer);
        genLayer.initWorldGenSeed(seed);
        return new GenLayer[]{null, genLayer, null};
    }
}
