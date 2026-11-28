package wod.blbackport.world;

import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry;

/**
 * 1.12 SurfaceSpawnEntry.setCanSpawnInWater(true) for water creatures: the spot itself must be swamp water (the 1.7.10
 * setCanSpawnOnWater means standing on water). Optional 1.12 setSurfacePredicate: the block under the spot must be one
 * of the given blocks (bottom dwellers: Freshwater Urchin, Rock Snot).
 * Weight: the 1.7.10 SurfaceSpawnEntry gives 0 at y <= 70, but the floor of Deep Waters lies lower; with a surface set
 * the full weight applies from y FLOOR_MIN_Y (above the cave water layer, 20) up.
 */
public class WaterSpawnEntry extends SurfaceSpawnEntry {

    public static final int FLOOR_MIN_Y = 45;

    private final Set<Block> surfaces;

    public WaterSpawnEntry(Class<? extends EntityLiving> entity, short weight) {
        this(entity, weight, null);
    }

    public WaterSpawnEntry(Class<? extends EntityLiving> entity, short weight, Set<Block> surfaces) {
        super(entity, weight);
        this.surfaces = surfaces;
    }

    @Override
    protected void update(World world, int x, int y, int z) {
        if (this.surfaces == null) {
            super.update(world, x, y, z);
        } else {
            this.setWeight(y >= FLOOR_MIN_Y ? this.getBaseWeight() : (short) 0);
        }
    }

    @Override
    protected boolean canSpawn(World world, Chunk chunk, int x, int y, int z, Block block, Block surfaceBlock) {
        return block == BLBlockRegistry.swampWater && (this.surfaces == null || this.surfaces.contains(surfaceBlock));
    }
}
