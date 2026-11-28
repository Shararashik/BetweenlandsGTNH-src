package wod.blbackport.compat;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.world.World;

/**
 * Client-only. The Betweenlands removes its post-processing ShaderGroup from Forge's RenderHandEvent, and the hand
 * renderer of a shaderpack may not post that event, so the group could stay active after leaving the dimension.
 * This applies the rule of ShaderHelper.isRequired every client tick. It logs the group on each dimension change.
 */
public final class BetweenlandsShaderCleanup {

    private int lastDimension = Integer.MIN_VALUE;

    public static void init() {
        FMLCommonHandler.instance().bus().register(new Lazy());
    }

    /** Ticks once a world exists. */
    public static final class Lazy {

        private final BetweenlandsShaderCleanup cleanup = new BetweenlandsShaderCleanup();

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getMinecraft().theWorld == null) {
                return;
            }
            cleanup.tick();
        }
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityRenderer renderer = mc.entityRenderer;
        World world = mc.theWorld;
        if (renderer == null) {
            return;
        }
        ShaderGroup group = renderer.theShaderGroup;
        int dimension = world.provider.dimensionId;
        if (dimension != lastDimension) {
            lastDimension = dimension;
            FMLLog.info("[WoDBLBackport] Dimension %d, post-processing group: %s", dimension,
                    group == null ? "none" : group.getClass().getName());
        }
        if (!(group instanceof thebetweenlands.client.render.shader.base.CShaderGroup)) {
            return;
        }
        if (!thebetweenlands.client.render.shader.ShaderHelper.INSTANCE.isRequired()) {
            renderer.theShaderGroup = null;
            FMLLog.info("[WoDBLBackport] Removed the stale Betweenlands post-processing group in dimension %d", dimension);
        }
    }
}
