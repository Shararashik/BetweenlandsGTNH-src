package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.event.render.FogHandler;
import thebetweenlands.world.WorldProviderBetweenlands;

/**
 * 0.140, client.
 * 1) Dense fog after entering the Betweenlands (BL 1.7.10): FogHandler.onClientTick snaps the current fog range to the
 *    target only once (current < 0), on the first tick of the session it can (far plane known), which is often while the
 *    terrain is still loading and the client player still stands at y 0 or in unloaded chunks: below y 70 BL shrinks the
 *    fog to its minimum 2..6 blocks. Afterwards it moves toward the real range by |difference| / farPlaneDistance / 2 a
 *    tick, so with a far render distance the fog clears over a minute or more and looks like the Dense Fog event. The
 *    current range also carries over from the previous Betweenlands visit. For the first 100 ticks of every new client
 *    world in the Betweenlands (joining, changing dimension, respawn) after the terrain screen, the current range is reset
 *    to -1 at the start of every tick, so BL snaps it to the right target (BL runs in both tick phases).
 * 2) Blood Sky under a shaderpack: BL turns the fog colour to 188/45/20 (normal fog 10/30/12); shaderpacks take it for
 *    the fog, the sky and often the light, and the whole picture glows red. While a shaderpack is in use, a red fog colour
 *    (Blood Sky, measured by the share of red, so it fades in and out with the event) is scaled by Blood Sky Fog
 *    Brightness With Shaderpack. Works with any shaderpack, without a patched pack.
 */
@SideOnly(Side.CLIENT)
public class BLFogTweaks {

    public static float bloodSkyFog = 0.35F;
    public static boolean fixFogOnJoin = true;

    public static void loadConfig(Configuration config) {
        bloodSkyFog = config.getFloat("Blood Sky Fog Brightness With Shaderpack", "client", 0.35F, 0.0F, 1.0F,
                "With a shaderpack in use, the Blood Sky fog colour (it is also the sky and light colour of most packs) is multiplied by this. 1.0 = as Betweenlands.");
        fixFogOnJoin = config.getBoolean("Fix Dense Fog On Join", "client", true,
                "Betweenlands 1.7.10 starts with a 2..6 block fog range after entering the dimension and clears it slowly (looks like Dense Fog). Snap it to the right range instead.");
    }

    private World lastWorld;
    private int ticks;
    private boolean logged;
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (!fixFogOnJoin || event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getMinecraft();
        World w = mc.theWorld;
        if (w != this.lastWorld) {
            this.lastWorld = w;
            this.ticks = 0;
            this.logged = false;
        }
        if (w == null || mc.thePlayer == null || !(w.provider instanceof WorldProviderBetweenlands)) return;
        try {
            float fp = FogHandler.INSTANCE.farPlaneDistance;
            if (this.ticks < 100) {
                if (fp > 0.0F && !(mc.currentScreen instanceof net.minecraft.client.gui.GuiDownloadTerrain)) {
                    this.ticks++;
                    FogHandler.INSTANCE.currentFogStart = -1.0F;
                    FogHandler.INSTANCE.currentFogEnd = -1.0F;
                }
            } else if (!this.logged) {
                this.logged = true;
                cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Betweenlands fog after joining: %.1f..%.1f (far plane %.0f), Dense Fog event %s",
                        FogHandler.INSTANCE.currentFogStart, FogHandler.INSTANCE.currentFogEnd, fp, wod.blbackport.block.Simulacrum.eventActive(w, "denseFog"));
            }
        } catch (Exception e) {
            fixFogOnJoin = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onFogColor(EntityViewRenderEvent.FogColors event) {
        if (bloodSkyFog >= 1.0F) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || !(mc.theWorld.provider instanceof WorldProviderBetweenlands)) return;
        if (!wod.blbackport.compat.BetweenlandsShaderTweaks.shaderPackInUse()) return;
        float sum = event.red + event.green + event.blue;
        if (sum <= 0.0001F) return;
        float share = event.red / sum; // normal fog 0.19, Blood Sky 0.74
        float blood = Math.max(0.0F, Math.min(1.0F, (share - 0.35F) / 0.3F));
        float k = 1.0F + (bloodSkyFog - 1.0F) * blood;
        event.red *= k;
        event.green *= k;
        event.blue *= k;
    }
}
