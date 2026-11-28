package wod.blbackport.entity;

/**
 * Entities whose natural spawns are logged by BLSpawns.SpawnLog. The flags are not saved: loadedFromDisk is set in
 * readEntityFromNBT, fromEgg by ItemSpawnEggBL before the entity joins the world.
 */
public interface ISpawnLogged {
    /** @return true once: when the entity joins the world for the first time from natural spawning. */
    boolean takeNaturalSpawnLog();

    void markFromEgg();
}
