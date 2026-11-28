package thebetweenlands.world.biomes.decorators;

import thebetweenlands.world.biomes.decorators.base.BiomeDecoratorBaseBetweenlands;

/**
 * WoDBetweenlandsBackport: decorator of the 3.9.6 Swamplands Clearing with the BL 1.7.10 DecorationHelper (package-private,
 * hence this package). 3.9.6 BiomeDecoratorSwamplandsClearing: Spirit Tree 1 (not yet), venus fly trap clusters 3,
 * pitcher plants 4, swamp plant clusters 10, swamp tallgrass clusters 15, flat head and black hat mushroom clusters 5,
 * cattail clusters 5, moss clusters 5, pebbles 6 land + 8 water (WoD PebbleGenerator). The 1.7.10 helper places single
 * plants, so the numbers are scaled as 1.7.10 Swamplands does against 1.12 Swamplands (venus 3 -> 10, pitcher 4 -> 20,
 * swamp plant 26 -> 75, mushrooms 12 -> 15, cattail 5 -> 5, moss 40 -> 20); tallgrass as 1.7.10 Patchy Islands. No trees.
 */
public class WoDDecoratorSwamplandsClearing extends BiomeDecoratorBaseBetweenlands {

    @Override
    public void postChunkGen(int pass) {
        DecorationHelper h = new DecorationHelper(this.rand, this.world, this.x, this.world.getHeightValue(this.x, this.z), this.z, true); // WoD: centered (+8), no cascades into the chunk on the -x/-z side
        h.populateCave();
        h.generateVenusFlyTrap(10);
        h.generatePitcherPlant(20);
        h.generateSwampPlant(29);
        h.generateSwampTallGrass(100);
        h.generateFlatHeadMushrooms(6);
        h.generateBlackHatMushrooms(6);
        h.generateCattail(5);
        h.generateMossPatch(3);
        h.generateUnderGroundStructures(100);
    }
}
