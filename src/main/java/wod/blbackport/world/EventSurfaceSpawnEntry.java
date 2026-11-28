package wod.blbackport.world;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.world.World;
import thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry;

/**
 * 0.141: 1.12 ConditionalSpawnEntry(event) around a SurfaceSpawnEntry: a surface spawn (1.7.10 SurfaceSpawnEntry) that has
 * weight only while a Betweenlands event is active. 1.7.10 has the Blood Sky entries as plain EventSpawnEntry (any spot);
 * the 1.12 ones are surface entries, and two of them make the mob faster: speed is the new base movement speed, or added
 * to it when speedAdd.
 */
public class EventSurfaceSpawnEntry extends SurfaceSpawnEntry {

    private final String event;
    private final double speed;
    private final boolean speedAdd;

    public EventSurfaceSpawnEntry(Class<? extends EntityLiving> type, short weight, String event, double speed, boolean speedAdd) {
        super(type, weight);
        this.event = event;
        this.speed = speed;
        this.speedAdd = speedAdd;
    }

    @Override
    protected void update(World world, int x, int y, int z) {
        super.update(world, x, y, z);
        if (!wod.blbackport.block.Simulacrum.eventActive(world, this.event)) this.setWeight((short) 0);
    }

    @Override
    protected EntityLiving createEntity(World world) {
        EntityLiving e = super.createEntity(world);
        if (e != null && this.speed > 0.0D) {
            IAttributeInstance a = e.getEntityAttribute(SharedMonsterAttributes.movementSpeed); // movementSpeed
            if (a != null) a.setBaseValue(this.speedAdd ? a.getBaseValue() + this.speed : this.speed); // setBaseValue, getBaseValue
        }
        return e;
    }
}
