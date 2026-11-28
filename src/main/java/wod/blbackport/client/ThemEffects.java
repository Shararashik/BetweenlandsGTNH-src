package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Shader;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityThem;

/**
 * 0.129: the screen breaking up while "Them" figures are close (author: like the DimDoors monolith gaze, weaker and
 * without the red). A post shader group of our own (shaders/post/them.json: program wodblb_them, then a copy back with
 * our own blit copy wodblb_blit, so the 1.7.10 shader cache by file name can't swap it with the Betweenlands blit), run
 * as DimDoors runs its monolith effect: after the world (and a shaderpack's final pass) is drawn, before the HUD, here
 * from RenderGameOverlayEvent.Pre ALL (the submod has late mixins only). Strength grows as the closest figure of this
 * player comes within 12 blocks, scaled by "Them Screen Distortion" (client; 0 = off).
 */
@SideOnly(Side.CLIENT)
public class ThemEffects {

    public static float maxStrength = 0.6F;
    private static final ResourceLocation SHADER = new ResourceLocation(WoDBetweenlandsBackport.MODID, "shaders/post/them.json");
    private static final long STARTED = System.nanoTime();

    private float strength, prevStrength;
    private ShaderGroup group;
    private int width, height;
    private boolean failed;
    private double pulsePhase;
    private long lastFrame;
    private static Field listShaders;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP p = mc.thePlayer;
        this.prevStrength = this.strength;
        if (p == null || mc.theWorld == null) { this.strength = 0; return; }
        double closest = 12.0D;
        for (Object o : mc.theWorld.loadedEntityList) {
            if (o instanceof EntityThem && ((EntityThem) o).target() == p && ((EntityThem) o).dissolveTicks() == 0) {
                closest = Math.min(closest, ((EntityThem) o).getDistanceToEntity(p));
            }
        }
        float want = (float) Math.max(0.0D, 1.0D - closest / 12.0D) * maxStrength;
        this.strength += Math.max(-0.04F, Math.min(0.04F, want - this.strength));
        if (this.strength < 0.002F) this.strength = 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        float s = this.prevStrength + (this.strength - this.prevStrength) * event.partialTicks;
        if (s < 0.001F || this.failed || !OpenGlHelper.shadersSupported) return; // shadersSupported
        Minecraft mc = Minecraft.getMinecraft();
        try {
            if (this.group == null) {
                this.group = new ShaderGroup(mc.getTextureManager(), mc.getResourceManager(), mc.getFramebuffer(), SHADER);
                this.width = -1;
            }
            if (this.width != mc.displayWidth || this.height != mc.displayHeight) {
                this.width = mc.displayWidth;
                this.height = mc.displayHeight;
                this.group.createBindFramebuffers(this.width, this.height); // createBindFramebuffers
            }
        } catch (Exception ex) {
            this.failed = true;
            cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Couldn't load the 'Them' screen effect: %s", ex);
            return;
        }
        long now = System.nanoTime();
        double dt = this.lastFrame == 0 ? 0 : Math.min((now - this.lastFrame) / 1.0E9D, 1.0D);
        this.lastFrame = now;
        this.pulsePhase = (this.pulsePhase + dt * (0.5D + 0.8D * s) * 2.0D * Math.PI) % (Math.PI * 2);
        float pulse = (float) (0.5D + 0.5D * Math.sin(this.pulsePhase));
        float clock = (float) ((now - STARTED) / 1.0E9D % 1000.0D);
        try {
            if (listShaders == null) {
                listShaders = ShaderGroup.class.getDeclaredField("field_148031_d");
                listShaders.setAccessible(true);
            }
            for (Object o : (List<?>) listShaders.get(this.group)) {
                net.minecraft.client.shader.ShaderManager m = ((Shader) o).getShaderManager();
                if (m.func_147984_b("Intensity") != null) {
                    m.func_147984_b("Intensity").func_148090_a(s);
                    m.func_147984_b("Pulse").func_148090_a(pulse);
                    m.func_147984_b("Clock").func_148090_a(clock);
                }
            }
        } catch (Exception ex) {
            this.failed = true;
            cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] 'Them' screen effect: %s", ex);
            return;
        }
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        this.group.loadShaderGroup(event.partialTicks); // loadShaderGroup
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        mc.getFramebuffer().bindFramebuffer(true); // bindFramebuffer
        mc.entityRenderer.setupOverlayRendering(); // setupOverlayRendering: back to the HUD state
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
