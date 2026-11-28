package wod.blbackport.world;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry;

/**
 * 1.12 SurfaceSpawnEntry with setSurfacePredicate(state -> state.getBlock() == X): surface spawn (above y 70, as the
 * 1.7.10 SurfaceSpawnEntry) only on top of the given block. The last canSpawn argument is the block below the spot.
 * 1.12 setSpawnCheckRangeY has no 1.7.10 counterpart.
 */
public class SurfaceBlockSpawnEntry extends SurfaceSpawnEntry {

    private final java.util.Set<Block> surface;

    public SurfaceBlockSpawnEntry(Class<? extends EntityLiving> entity, short weight, Block... surface) {
        super(entity, weight);
        this.surface = new java.util.HashSet<Block>(java.util.Arrays.asList(surface));
    }

    @Override
    protected boolean canSpawn(World world, Chunk chunk, int x, int y, int z, Block block, Block surfaceBlock) {
        return this.surface.contains(surfaceBlock);
    }
}
