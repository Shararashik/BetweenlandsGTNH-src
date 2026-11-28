package wod.blbackport.world;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.world.biomes.BiomeCoarseIslands;
import thebetweenlands.world.biomes.base.BLBiomeRegistry;

/**
 * Stage 4A: 3.9.6 Raised Isles. In 3.9.6 the biome has the Coarse Islands terrain, decoration and spawns (base height
 * LAYER_HEIGHT - 5, variation 4, weight 16 like Coarse Islands) plus the floating islands (MapGenFloatingIslands, here
 * FloatingIslands) and the giant roots (Coarse Islands and Raised Isles). So here it is a BiomeCoarseIslands with its
 * own ID and name: everything that checks "instanceof BiomeCoarseIslands" (giant roots, Root Sprite, Anadia, pebbles,
 * Greebling spawns of the submod) works for it too. 3.9.6 decorations of the biome not ported yet: Chiromaw Matriarch
 * nests (stage 5) and the Rootman Simulacrum (4C).
 * BL 1.7.10 adds only direct BiomeGenBaseBetweenlands subclasses to BLBiomeRegistry.biomeList (the weighted list the
 * biome layer draws from), so the biome adds itself. No "M" variant (ID + 128): all IDs below 128 are taken in the WoD
 * pack, the default 153 has no room above it (241 was taken later by the Ars Magica 2 Moo Moo Farm). Only new chunks; next to old ones there are seams.
 */
public class BiomeRaisedIsles extends BiomeCoarseIslands {

    public static boolean enabled = true;
    public static int biomeId = 153;
    public static BiomeRaisedIsles instance;

    public BiomeRaisedIsles(int id) {
        super(id);
        this.setBiomeName("raisedIsles"); // setBiomeName
    }

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Raised Isles", "worldgen", true,
                "3.9.6 Raised Isles biome (Coarse Islands terrain with floating islands) in the Betweenlands biome mix, weight as Coarse Islands. "
                        + "Changes the biome layout of new chunks.");
        biomeId = config.getInt("Raised Isles Biome ID", "worldgen", 153, 0, 255,
                "Biome ID of Raised Isles. Must be free also of biomes other mods register late (Ars Magica 2 Moo Moo Farm took 241 "
                        + "after this mod, AntiIDConflict lists only what exists at its check).");
    }

    /**
     * Server start: a mod that registers its biome later (Ars Magica 2 Moo Moo Farm at 241 in 0.28) overwrites the
     * biome array entry; the layer then puts that biome where Raised Isles should be. If so, Raised Isles leaves the
     * weighted list and an error goes to the log.
     */
    public static void checkStillRegistered() {
        if (instance == null) return;
        BiomeGenBase now = BiomeGenBase.getBiomeGenArray()[instance.biomeID]; // biomeID
        if (now == instance) return;
        BLBiomeRegistry.biomeList.remove(instance);
        BLBiomeRegistry.biomeList.recalculateWeight();
        FMLLog.severe("[WoDBLBackport] Raised Isles: biome ID %d was taken later by %s (%s); Raised Isles removed from the Betweenlands "
                + "biome mix, set another \"Raised Isles Biome ID\"", instance.biomeID, now == null ? "nothing" : now.biomeName,
                now == null ? "-" : now.getClass().getName());
        instance = null;
    }

    public static void register() {
        if (!enabled) return;
        if (BiomeGenBase.getBiomeGenArray()[biomeId] != null) { // getBiomeGenArray
            FMLLog.severe("[WoDBLBackport] Raised Isles: biome ID %d is taken by %s, the biome is not added", biomeId,
                    BiomeGenBase.getBiomeGenArray()[biomeId].biomeName);
            return;
        }
        instance = new BiomeRaisedIsles(biomeId);
        BLBiomeRegistry.biomeList.add(instance);
        BLBiomeRegistry.biomeList.recalculateWeight();
        FMLLog.info("[WoDBLBackport] Raised Isles added, biome ID %d, weight %d of %d", biomeId, instance.getWeight(),
                BLBiomeRegistry.biomeList.getTotalWeight());
    }
}
