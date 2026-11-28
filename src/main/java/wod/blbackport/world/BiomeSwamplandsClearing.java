package wod.blbackport.world;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.block.Block;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.biomes.BiomeSludgePlains;
import thebetweenlands.world.biomes.base.BiomeGenBaseBetweenlands;
import thebetweenlands.world.biomes.decorators.WoDDecoratorSludgePlainsClearing;
import thebetweenlands.world.biomes.decorators.WoDDecoratorSwamplandsClearing;
import thebetweenlands.world.biomes.feature.PatchNoiseFeature;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 3.9.6 BiomeSwamplandsClearing: swamp grass on swamp dirt, flat, no features; decorator: Spirit Tree (later),
 * venus fly traps, pitcher plants, swamp plants, tall grass, mushrooms, cattails, moss, pebbles. Spawns: only the
 * base ones of every Betweenlands biome (blood sky events, pyrads), as in 3.9.6 (no own spawn entries).
 * Not a Swamplands subclass: Swamplands spawns and decoration of the submod do not apply.
 */
public class BiomeSwamplandsClearing extends BiomeGenBaseBetweenlands {
    public BiomeSwamplandsClearing(int id) {
        super(id, new WoDDecoratorSwamplandsClearing());
        this.setFogColor((byte) 10, (byte) 30, (byte) 12);
        this.setColors(3231025, 3231025);
        this.setHeightAndVariation(70, 0); // as Swamplands: the noise terrain is under water, ClearingLandFeature makes the ground
        this.addFeature(new ClearingLandFeature(2, 1)); // 0.42: dry ground at layer + 2..3 (0.41 had open water)
        this.setBiomeName("swamplandsClearing"); // setBiomeName
        this.setBlocks(BLBlockRegistry.betweenstone, BLBlockRegistry.swampDirt, BLBlockRegistry.swampGrass, BLBlockRegistry.mud, BLBlockRegistry.betweenlandsBedrock);
        this.waterColorMultiplier = 1589792; // waterColorMultiplier
        BiomeDictionary.registerBiomeType(this, BiomeDictionary.Type.SWAMP, BiomeDictionary.Type.DENSE, BiomeDictionary.Type.FOREST,
                BiomeDictionary.Type.WET, BiomeDictionary.Type.WATER);
    }
}
