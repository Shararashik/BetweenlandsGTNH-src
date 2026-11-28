package wod.blbackport.world;

import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.spawning.spawners.CaveSpawnEntry;

/**
 * Port of the 1.12 PitstoneCaveSpawnEntry with constant weight (Stalker): the base weight below the top of the pitstone
 * layer (1.12: y 45, here the 1.7.10 PITSTONE_HEIGHT 34), 0 above. 1.12 setSpawnCheckRangeY (16) has no 1.7.10 counterpart.
 * Author's request (0.35): also the lowest part of the betweenstone layer, up to y PITSTONE_HEIGHT + extraHeight, with
 * the base weight times extraWeightFactor there.
 */
public class PitstoneCaveSpawnEntry extends CaveSpawnEntry {

    private final int extraHeight;
    private final float extraWeightFactor;

    public PitstoneCaveSpawnEntry(Class<? extends EntityLiving> entityType, short baseWeight, int extraHeight, float extraWeightFactor) {
        super(entityType, baseWeight);
        this.extraHeight = extraHeight;
        this.extraWeightFactor = extraWeightFactor;
    }

    @Override
    protected void update(World world, int x, int y, int z) {
        if (y < WorldProviderBetweenlands.PITSTONE_HEIGHT) {
            this.setWeight(this.getBaseWeight());
        } else if (y < WorldProviderBetweenlands.PITSTONE_HEIGHT + this.extraHeight) {
            this.setWeight((short) Math.max(1, Math.round(this.getBaseWeight() * this.extraWeightFactor)));
        } else {
            this.setWeight((short) 0);
        }
    }
}
