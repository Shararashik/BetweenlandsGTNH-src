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
 * 3.9.6 BiomeSludgePlainsClearing: compacted mud on top (1 filler block), patches of sludgy dirt, swamp dirt and mud,
 * no flat-land feature; decorator: Sludge Worm Dungeon (later), mud structures, small hollow logs, sludgecreep, dead
 * weedwood bushes, roots. Spawns as Sludge Plains (3.9.6 has nearly the same list), so it is a BiomeSludgePlains
 * subclass: the submod's Sludge Plains spawns (Smol Sludge, stalkers, swarms) apply too.
 */
public class BiomeSludgePlainsClearing extends BiomeSludgePlains {
    public BiomeSludgePlainsClearing(int id) {
        super(id, new WoDDecoratorSludgePlainsClearing());
        this.setHeightAndVariation(88, 2); // as Sludge Plains; ClearingLandFeature makes the ground
        this.setBiomeName("sludgePlainsClearing");
        Block top = WoDBetweenlandsBackport.compactedMud != null ? WoDBetweenlandsBackport.compactedMud : BLBlockRegistry.mud;
        this.setBlocks(BLBlockRegistry.betweenstone, BLBlockRegistry.swampDirt, top, BLBlockRegistry.mud, BLBlockRegistry.betweenlandsBedrock);
        this.setFillerBlockHeight((byte) 1);
        this.featureList.clear();
        this.addFeature(new ClearingLandFeature(4, 0)); // 0.42: dry ground at layer + 4 (0.41 had open water)
        this.addFeature(new PatchNoiseFeature(0.1796875D, 0.1796875D, BLBlockRegistry.sludgyDirt))
                .addFeature(new PatchNoiseFeature(0.74D, 0.74D, BLBlockRegistry.swampDirt))
                .addFeature(new PatchNoiseFeature(0.65D, 0.65D, BLBlockRegistry.mud, 0.7407407407407407D, 1.72D));
    }
}
