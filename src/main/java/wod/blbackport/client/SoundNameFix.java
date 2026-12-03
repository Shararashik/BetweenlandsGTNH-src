package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;

/**
 * WoD (wod.20): in the pack some sounds of the Betweenlands and of the backport arrive as
 * "minecraft:thebetweenlands:snailLiving" (another mod prefixes the vanilla domain to the full name), and the sound
 * manager logs "Unable to play unknown soundEvent" and plays nothing. Such a location is turned back into
 * "thebetweenlands:snailLiving" before the lookup (Forge posts PlaySoundEvent17 first). The first such sound writes
 * its call stack to the log, to see which mod does it.
 */
public class SoundNameFix {

    private boolean logged;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlaySound(PlaySoundEvent17 event) {
        ISound sound = event.result;
        if (sound == null || !(sound instanceof PositionedSoundRecord)) return;
        ResourceLocation loc = sound.getPositionedSoundLocation();
        if (loc == null || !"minecraft".equals(loc.getResourceDomain()) || loc.getResourcePath().indexOf(':') <= 0) return;
        ResourceLocation fixed = new ResourceLocation(loc.getResourcePath());
        event.result = new PositionedSoundRecord(fixed, sound.getVolume(), sound.getPitch(), sound.getXPosF(),
                sound.getYPosF(), sound.getZPosF());
        if (!logged) {
            logged = true;
            StringBuilder b = new StringBuilder();
            for (StackTraceElement e : new Throwable().getStackTrace()) {
                String c = e.getClassName();
                if (c.startsWith("cpw.") || c.startsWith("net.minecraftforge.") || c.startsWith("wod.blbackport.client.SoundNameFix")) continue;
                b.append("\n    at ").append(e);
            }
            cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Sound %s played as %s (wrong vanilla domain); caller:%s", loc, fixed, b);
        }
    }
}
