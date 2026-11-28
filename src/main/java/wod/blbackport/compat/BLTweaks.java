package wod.blbackport.compat;

import net.minecraftforge.common.config.Configuration;

/** Gameplay-side tweaks of the 1.7.10 Betweenlands (both sides). */
public final class BLTweaks {

    /** Block light a firefly puts at its position (EntityFirefly.lightUp, the mod uses 15). */
    public static int fireflyLight = 6;
    /** 0.149 (author): attempts per chunk of the BL 1.7.10 Swamplands decorator (BiomeDecoratorSwampLands.postChunkGen). */
    public static int swampPlants = 65, pitcherPlants = 18, flatHeadMushrooms = 11, blackHatMushrooms = 12;

    private BLTweaks() {
    }

    public static void init(Configuration config) {
        swampPlants = config.getInt("Swamplands Swamp Plants", "worldgen", 65, 0, 1000, "Attempts per chunk of swamp plants in Swamplands (Betweenlands 1.7.10: 75).");
        pitcherPlants = config.getInt("Swamplands Pitcher Plants", "worldgen", 18, 0, 1000, "Attempts per chunk of pitcher plants in Swamplands (Betweenlands 1.7.10: 20).");
        flatHeadMushrooms = config.getInt("Swamplands Flat Head Mushrooms", "worldgen", 11, 0, 1000, "Attempts per chunk of flat head mushrooms in Swamplands (Betweenlands 1.7.10: 15).");
        blackHatMushrooms = config.getInt("Swamplands Black Hat Mushrooms", "worldgen", 12, 0, 1000, "Attempts per chunk of black hat mushrooms in Swamplands (Betweenlands 1.7.10: 15).");
        fireflyLight = config.get("general", "Betweenlands Firefly Light Level", 6,
                "Block light level (0-15) a Betweenlands firefly gives at its position. The mod uses 15; under a shaderpack "
                        + "it lights the ground very brightly.", 0, 15).getInt(6);
    }
}
