package thebetweenlands.world.biomes.decorators;

import thebetweenlands.world.biomes.decorators.base.BiomeDecoratorBaseBetweenlands;

/**
 * WoDBetweenlandsBackport: decorator of the 3.9.6 Sludge Plains Clearing with the BL 1.7.10 DecorationHelper. 3.9.6
 * BiomeDecoratorSludgePlainsClearing: Sludge Worm Dungeon 1 (not yet), mud structures 5, spawner structure 0.25 (1.7.10
 * Sludge Plains has none either), small hollow logs 15, sludgecreep clusters 50, dead weedwood bush clusters 10, roots
 * 0.8. 1.12 Sludge Plains has the same numbers for these, so the 1.7.10 Sludge Plains ones are used (hollow logs 5,
 * mud structures 5, sludgecreep 50, dead bushes 10, roots 10/2). No trees and no tar pools (unlike Sludge Plains).
 */
public class WoDDecoratorSludgePlainsClearing extends BiomeDecoratorBaseBetweenlands {

    @Override
    public void postChunkGen(int pass) {
        DecorationHelper h = new DecorationHelper(this.rand, this.world, this.x, this.world.getHeightValue(this.x, this.z), this.z, true); // WoD: centered (+8), no cascades into the chunk on the -x/-z side
        h.populateCave();
        h.generateSmallHollowLog(5);
        h.generateMudStructures(5);
        h.generateSludgecreep(50);
        h.generateDeadWeedwoodBush(10);
        h.generateRoots(10.0D, 2);
        h.generateUnderGroundStructures(100);
    }
}
