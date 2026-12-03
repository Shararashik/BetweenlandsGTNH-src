package wod.blbackport;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Mixins into The Betweenlands 1.7.10 (UniMixins / GTNH late mixins, remap = false, SRG names). */
@LateMixin
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.wodblbackport.late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<String>();
        // Merged into the Betweenlands sources: the BL mixins became direct code changes. Only the one into another mod is left.
        if (loadedMods.contains("MFQM")) mixins.add("MixinMfqmMireRing");
        // wod.20: RiftFlux's Titan Band placed the riding wight above the player's head (was in WoDCompat 1.72)
        if (loadedMods.contains("riftflux")) mixins.add("MixinRFTitanBandWight");
        return mixins;
    }
}
