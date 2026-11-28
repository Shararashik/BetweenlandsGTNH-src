package wod.blbackport.world;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.biomes.spawning.spawners.CaveSpawnEntry;

/** 1.12 CaveSpawnEntry.setCanSpawnInWater(true): cave spawn (weight of the 1.7.10 CaveSpawnEntry) only in swamp water. */
public class CaveWaterSpawnEntry extends CaveSpawnEntry {

    public CaveWaterSpawnEntry(Class<? extends EntityLiving> entity, short weight) {
        super(entity, weight);
    }

    @Override
    protected boolean canSpawn(World world, Chunk chunk, int x, int y, int z, Block block, Block surfaceBlock) {
        return block == BLBlockRegistry.swampWater;
    }
}
