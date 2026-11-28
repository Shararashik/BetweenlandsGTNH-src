package wod.blbackport.entity.dungeon;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;

/**
 * 0.141: 1.12 EntityWormGroundSpawner, the Heavy Rain pit: a Crypt Crawler pit of the world kind (dug into the ground,
 * see EntityCCGroundSpawner and world/EventPits) that works while Heavy Rain lasts and gives sludge worms instead
 * (1 in 5 a Large Sludge Worm, 2 in 5 a Sludge Worm, 2 in 5 a Tiny Sludge Worm; no new one if 4 sludge worms of any kind are
 * close), up to 8, then closes; the worm appears at the pit bottom and jumps up as the crawlers do.
 */
public class EntityWormGroundSpawner extends EntityCCGroundSpawner {

    public EntityWormGroundSpawner(World world) {
        super(world);
    }

    @Override
    protected String eventName() { return "heavyRain"; }

    @Override
    protected int maxUses() { return 8; }

    @Override
    protected Class<? extends Entity> countedClass() { return EntitySludgeWorm.class; }

    @Override
    protected EntityLiving createSpawn(int x, int y, int z) {
        World w = this.worldObj;
        int r = this.rand.nextInt(5);
        EntityLiving worm = r == 0 ? new EntityLargeSludgeWorm(w) : r < 3 ? new EntitySludgeWorm(w) : new EntityTinySludgeWorm(w);
        worm.setLocationAndAngles(x + 0.5D, y, z + 0.5D, this.rand.nextFloat() * 360F, 0.0F);
        return worm;
    }

    @Override
    protected String pitName() { return "Heavy Rain worm pit"; }
}
