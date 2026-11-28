package wod.blbackport.world;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.spawning.MobSpawnHandler.BLSpawnEntry;

/**
 * Port of the 1.12 SkySpawnEntry (Chiromaw Greebling Rider): in the air from 30 blocks above the layer height (1.12
 * 150, here 80 + 30 = 110), the weight growing over 16 blocks and scaled down with the distance to the closest player
 * (full within 32 blocks, 10% beyond 64; height counts 1.5x); the spot and the block below must be air. The BL spawner
 * tries heights up to the top filled chunk section, so sky spawns happen over tall things (giant trees, floating
 * islands), as in 1.12.
 */
public class SkySpawnEntry extends BLSpawnEntry {

    public SkySpawnEntry(Class<? extends EntityLiving> entity, short weight) {
        super(entity, weight);
    }

    @Override
    protected void update(World world, int x, int y, int z) {
        int skyHeight = WorldProviderBetweenlands.LAYER_HEIGHT + 30;
        if (y < skyHeight) {
            this.setWeight((short) 0);
            return;
        }
        float weightPercent = MathHelper.clamp_float((y - skyHeight) / 16.0f, 0, 1);
        float closest = Float.MAX_VALUE;
        for (Object o : world.playerEntities) { // playerEntities
            EntityPlayer p = (EntityPlayer) o;
            float dstSq = (float) p.getDistanceSq(x + 0.5f, p.posY, z + 0.5f);
            float dy = Math.max(skyHeight, (float) p.posY) - y;
            dstSq += dy * dy * 1.5f;
            if (dstSq < closest) closest = dstSq;
        }
        float playerWeight = 0.1f + 0.9f * MathHelper.clamp_float(1 - ((float) Math.sqrt(closest) - 32) / 32.0f, 0, 1);
        this.setWeight((short) MathHelper.floor_float(weightPercent * playerWeight * this.getBaseWeight()));
    }

    @Override
    protected boolean canSpawn(World world, Chunk chunk, int x, int y, int z, Block block, Block surfaceBlock) {
        return block.isAir(world, x, y, z) && surfaceBlock.isAir(world, x, y - 1, z);
    }
}
