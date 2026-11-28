package wod.blbackport.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry;
import wod.blbackport.entity.EntityGreebling;

/**
 * 1.12 GreeblingSpawnEntry: a surface spawn that also needs a ledge, an open block on one side whose block below is
 * open too (checked in random order); the greebling faces it. 1.12 shares a GreeblingGroup through onInitialSpawn so a
 * group gets both types; the 1.7.10 spawner calls onSpawnWithEgg(null) for each one, so the group is tracked here:
 * spawns of the same tick continue the group.
 */
public class GreeblingSpawnEntry extends SurfaceSpawnEntry {

    private static final int[][] OFFSETS = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}}; // S, W, N, E as 1.12 horizontal index
    private int facing = 2;
    private long groupTime = -1;
    private int groupCount;
    private boolean hasType0, hasType1;

    public GreeblingSpawnEntry(short weight) {
        super(EntityGreebling.class, weight);
    }

    @Override
    protected boolean canSpawn(World world, Chunk chunk, int x, int y, int z, Block block, Block surfaceBlock) {
        if (!super.canSpawn(world, chunk, x, y, z, block, surfaceBlock)) return false;
        List<Integer> order = new ArrayList<Integer>();
        for (int i = 0; i < 4; i++) order.add(i);
        Collections.shuffle(order, world.rand);
        for (int f : order) {
            int ox = x + OFFSETS[f][0], oz = z + OFFSETS[f][1];
            if (world.blockExists(ox, y, oz) && world.isAirBlock(ox, y, oz) && world.isAirBlock(ox, y - 1, oz)) { // blockExists, isAirBlock
                this.facing = f;
                return true;
            }
        }
        return false;
    }

    @Override
    protected EntityLiving createEntity(World world) {
        EntityLiving e = super.createEntity(world);
        if (e instanceof EntityGreebling) {
            EntityGreebling g = (EntityGreebling) e;
            long now = world.getTotalWorldTime();
            if (now != this.groupTime) {
                this.groupTime = now;
                this.groupCount = 0;
                this.hasType0 = this.hasType1 = false;
            }
            int type = this.groupCount > 0 && (!this.hasType0 || !this.hasType1) ? (this.hasType0 ? 1 : 0) : world.rand.nextInt(2);
            if (type == 0) this.hasType0 = true;
            else this.hasType1 = true;
            this.groupCount++;
            g.presetType = type;
            g.presetFacing = this.facing;
        }
        return e;
    }
}
