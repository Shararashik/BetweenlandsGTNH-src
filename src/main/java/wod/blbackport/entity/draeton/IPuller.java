package wod.blbackport.entity.draeton;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/** 1.12 IPullerEntity: an entity that pulls a Draeton (spawned from a puller slot item, follows a physics part). */
public interface IPuller {

    /** Server: attach to the carriage; the client gets the carriage and slot from the spawn data. */
    void setPuller(EntityDraeton carriage, int slot);

    int getCarriageId();

    int getSlot();

    float getPull(float pull);

    float getCarriageDrag(float drag);

    float getDrag(float drag);

    /** The free entity that replaces this puller when it is released (not spawned). */
    Entity createReleasedEntity();

    /** The puller slot item holding this puller now. */
    ItemStack toItem();
}
