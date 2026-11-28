package wod.blbackport.world;

import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.spawning.spawners.CaveSpawnEntry;

/**
 * Port of thebetweenlands.common.world.biome.spawning.spawners.BetweenstoneCaveSpawnEntry (1.12): constant base
 * weight in the betweenstone layer between the pitstone layer and the cave start, 0 elsewhere. 1.12 used 45..110
 * (PITSTONE_HEIGHT, CAVE_START of its taller world); here the 1.7.10 WorldProviderBetweenlands values (34..70).
 */
public class BetweenstoneCaveSpawnEntry extends CaveSpawnEntry {

    public BetweenstoneCaveSpawnEntry(Class<? extends EntityLiving> entityType, short baseWeight) {
        super(entityType, baseWeight);
    }

    @Override
    protected void update(World world, int x, int y, int z) {
        boolean inLayer = y > WorldProviderBetweenlands.PITSTONE_HEIGHT && y < WorldProviderBetweenlands.CAVE_START;
        // not under a Sludge Plains Clearing (the Sludge Worm Dungeon) and never inside a dungeon
        if (inLayer && (BiomeClearings.isSludgePlainsClearing(world.getBiomeGenForCoords(x, z))
                || wod.blbackport.world.gen.mud.SludgeDungeons.get(world).dungeonAt(x, y, z) != null)) inLayer = false;
        this.setWeight(inLayer ? this.getBaseWeight() : 0);
    }
}
