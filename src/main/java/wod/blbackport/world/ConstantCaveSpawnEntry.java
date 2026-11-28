package wod.blbackport.world;

import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.spawning.spawners.CaveSpawnEntry;

/**
 * 1.12 CaveSpawnEntry with setConstantWeight(true) (Swarm): the base weight everywhere below the cave start (1.12: 110,
 * here the 1.7.10 CAVE_START 70), 0 above. The 1.7.10 CaveSpawnEntry always lowers the weight with height.
 */
public class ConstantCaveSpawnEntry extends CaveSpawnEntry {

    public ConstantCaveSpawnEntry(Class<? extends EntityLiving> entityType, short baseWeight) {
        super(entityType, baseWeight);
    }

    @Override
    protected void update(World world, int x, int y, int z) {
        this.setWeight(y < WorldProviderBetweenlands.CAVE_START ? this.getBaseWeight() : 0);
    }
}
