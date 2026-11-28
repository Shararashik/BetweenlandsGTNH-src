package wod.blbackport.world;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.block.Block;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.biomes.BiomeSludgePlains;
import thebetweenlands.world.biomes.base.BiomeGenBaseBetweenlands;
import thebetweenlands.world.biomes.decorators.WoDDecoratorSludgePlainsClearing;
import thebetweenlands.world.biomes.decorators.WoDDecoratorSwamplandsClearing;
import thebetweenlands.world.biomes.feature.PatchNoiseFeature;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Stage 6 groundwork: the 3.9.6 clearing sub-biomes (placed by the biome layers, see world/layer/ClearingLayers; weight
 * 0, they are never drawn from the weighted list). 3.9.6: Swamplands Clearing (the Spirit Tree stands in it) and Sludge
 * Plains Clearing (the Sludge Worm Dungeon).
 * Heights: 1.12 Swamplands Clearing 122 = layer height + 2, Sludge Plains Clearing 124 = layer + 4, both nearly flat
 * (variation 1 and 0.5), no flat-land/island feature, so they are dry ground raised above the water. 1.7.10 terrain:
 * the noise terrain of these biomes lies under the water layer (0.41 estimate of y 82/84 from the root height was wrong,
 * the clearings were open water), so since 0.42 they keep the parents' heights and ClearingLandFeature fills the ground.
 * IDs: no free ID below 128 in the WoD pack; free ones at the AntiIDConflict check are taken later by other mods or kept
 * for them (150/152 ASJCore, 241 Ars Magica 2, 248 Mo'Creatures, 253-255 Alfheim Niflheim); 247 and 249 are free, only
 * the EnviroMine RWG profile mentions them (Jungle (RWG) 247: dirty water 29 C, Temperate Forest 249: dirty water).
 */
public class BiomeClearings {

    public static final BiomeClearings INSTANCE = new BiomeClearings();
    public static boolean enabled = true;
    public static int swampId = 247, sludgeId = 249;
    /** Thinning passes of the Sludge Plains clearing branch (1.12: 20; fewer passes = more clearings). */
    public static int sludgeThinPasses = 12;
    public BiomeGenBaseBetweenlands swamplandsClearing, sludgePlainsClearing;

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Clearings", "worldgen", true,
                "3.9.6 clearing sub-biomes: Swamplands Clearing (circle of about 40 blocks inside Swamplands) and Sludge Plains Clearing "
                        + "(about 48 blocks inside Sludge Plains). Changes the biome layout of new chunks.");
        swampId = config.getInt("Swamplands Clearing Biome ID", "worldgen", 247, 0, 255, "Biome ID of Swamplands Clearing.");
        sludgeId = config.getInt("Sludge Plains Clearing Biome ID", "worldgen", 249, 0, 255, "Biome ID of Sludge Plains Clearing.");
        sludgeThinPasses = config.getInt("Sludge Plains Clearing Thinning", "worldgen", 12, 0, 40,
                "Thinning passes of Sludge Plains Clearings (3.9.6: 20). Fewer passes leave more clearings (and Sludge Worm Dungeons).");
    }

    private static boolean free(int id, String name) {
        if (BiomeGenBase.getBiomeGenArray()[id] == null) return true;
        FMLLog.severe("[WoDBLBackport] %s: biome ID %d is taken by %s, the biome is not added", name, id, BiomeGenBase.getBiomeGenArray()[id].biomeName);
        return false;
    }

    public void register() {
        if (!enabled) return;
        if (free(swampId, "Swamplands Clearing")) {
            this.swamplandsClearing = new BiomeSwamplandsClearing(swampId);
            FMLLog.info("[WoDBLBackport] Swamplands Clearing added, biome ID %d", swampId);
        }
        if (free(sludgeId, "Sludge Plains Clearing")) {
            this.sludgePlainsClearing = new BiomeSludgePlainsClearing(sludgeId);
            FMLLog.info("[WoDBLBackport] Sludge Plains Clearing added, biome ID %d", sludgeId);
        }
    }

    /** Server start: a biome registered later over the ID (see Raised Isles) takes the clearing out of the layers. */
    public void checkStillRegistered() {
        if (this.swamplandsClearing != null && BiomeGenBase.getBiomeGenArray()[this.swamplandsClearing.biomeID] != this.swamplandsClearing) {
            FMLLog.severe("[WoDBLBackport] Swamplands Clearing: biome ID %d was taken later, the clearing is not generated", this.swamplandsClearing.biomeID);
            this.swamplandsClearing = null;
        }
        if (this.sludgePlainsClearing != null && BiomeGenBase.getBiomeGenArray()[this.sludgePlainsClearing.biomeID] != this.sludgePlainsClearing) {
            FMLLog.severe("[WoDBLBackport] Sludge Plains Clearing: biome ID %d was taken later, the clearing is not generated", this.sludgePlainsClearing.biomeID);
            this.sludgePlainsClearing = null;
        }
    }

    public static boolean isSwamplandsClearing(BiomeGenBase b) {
        return b != null && b == INSTANCE.swamplandsClearing;
    }

    public static boolean isSludgePlainsClearing(BiomeGenBase b) {
        return b instanceof BiomeSludgePlainsClearing;
    }
}
