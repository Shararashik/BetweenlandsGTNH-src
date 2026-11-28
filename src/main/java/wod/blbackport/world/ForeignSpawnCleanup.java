package wod.blbackport.world;

import cpw.mods.fml.common.FMLLog;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.world.biomes.base.BiomeGenBaseBetweenlands;

/**
 * Other mods (Mob Rewind, ...) add their mobs to Betweenlands biomes with EntityRegistry.addSpawn by BiomeDictionary
 * type. BL clears these vanilla lists in its biome constructor and spawns from its own lists (MobSpawnHandler), but
 * ChunkProviderBetweenlands.populate still runs SpawnerAnimals.performWorldGenSpawning on the vanilla creature list,
 * and getPossibleCreatures returns them too, so those mobs appear with every new chunk regardless of the JAS biome
 * blacklist. Here every entry that is not a Betweenlands or submod entity is removed from the four vanilla lists of
 * all BL biomes, when the server is about to start (after every mod has added its spawns).
 */
public final class ForeignSpawnCleanup {

    public static boolean enabled = true;

    private ForeignSpawnCleanup() {
    }

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Remove Foreign Spawns", "spawning", true,
                "Remove mobs of other mods from the vanilla spawn lists of Betweenlands biomes (new chunk spawns).");
    }

    public static void run() {
        if (!enabled) return;
        Map<String, Integer> removed = new TreeMap<String, Integer>();
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) { // getBiomeGenArray
            if (!(biome instanceof BiomeGenBaseBetweenlands)) continue;
            for (EnumCreatureType type : EnumCreatureType.values()) {
                List<?> list = biome.getSpawnableList(type); // getSpawnableList
                if (list == null) continue;
                for (Iterator<?> it = list.iterator(); it.hasNext(); ) {
                    BiomeGenBase.SpawnListEntry e = (BiomeGenBase.SpawnListEntry) it.next();
                    String name = e.entityClass.getName(); // entityClass
                    if (name.startsWith("thebetweenlands.") || name.startsWith("wod.blbackport.")) continue;
                    it.remove();
                    Integer n = removed.get(name);
                    removed.put(name, n == null ? 1 : n + 1);
                }
            }
        }
        FMLLog.info("[WoDBLBackport] Removed foreign spawn entries from Betweenlands biomes: %s", removed);
    }
}
