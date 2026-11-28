package wod.blbackport.client.particle;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.util.V3;

/**
 * Port of the 1.12 ParticleSonicScream (Stalker screech): a ring quad facing its flight direction, growing from 0 to
 * 0.1 * 2 * scale blocks over its life (30 ticks), fading out, animated (18 frames of sonic_scream.png, one per tick,
 * starting at the frame the stalker gives), drawn additively (1.12 batch TRANSLUCENT_GLOWING) without depth test
 * (1.12 shouldDisableDepth), fullbright. Moves with its motion (damped 0.98 per tick like 1.12 Particle) and stops at
 * blocks. Drawn in RenderWorldLastEvent with its own texture, as the BL wisps.
 */
@SideOnly(Side.CLIENT)
public final class SonicScreamFX {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/particle/sonic_scream.png");
    private static final int FRAMES = 18;
    private static final List<SonicScreamFX> ACTIVE = new ArrayList<SonicScreamFX>();

    private final World world;
    private double x, y, z, prevX, prevY, prevZ, mx, my, mz;
    private final V3 dir, up, perp2;
    private final float scale, r, g, b, alpha;
    private final int maxAge, initialFrame;
    private int age;

    private SonicScreamFX(World world, double x, double y, double z, double mx, double my, double mz, float scale, int maxAge, int initialFrame,
                          float r, float g, float b, float a) {
        this.world = world;
        this.x = this.prevX = x;
        this.y = this.prevY = y;
        this.z = this.prevZ = z;
        this.mx = mx;
        this.my = my;
        this.mz = mz;
        this.dir = new V3(mx, my, mz).normalize();
        this.up = new V3(1, 0, 0).cross(this.dir).normalize();
        this.perp2 = this.up.cross(this.dir);
        this.scale = scale;
        this.maxAge = maxAge;
        this.initialFrame = initialFrame;
        this.r = r;
        this.g = g;
        this.b = b;
        this.alpha = a;
    }

    /** One sonic scream ring (BLParticles.SONIC_SCREAM with ParticleArgs: motion, scale, data max age and first frame, colour). */
    public static void spawn(World w, double x, double y, double z, double mx, double my, double mz, float scale, int maxAge, int frame, float r, float g, float b, float a) {
        if (Minecraft.getMinecraft().gameSettings.particleSetting == 2) return;
        ACTIVE.add(new SonicScreamFX(w, x, y, z, mx, my, mz, scale, maxAge, frame, r, g, b, a));
    }

    /** EntityStalker.spawnScreechingParticles (1.12). */
    public static void spawnScreech(EntityLivingBase stalker, int screechingTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.particleSetting == 2) return; // particles: minimal
        float angle = (float) Math.toRadians(-stalker.renderYawOffset); // renderYawOffset
        float ox = MathHelper.sin(angle) * 0.725f, oz = MathHelper.cos(angle) * 0.725f;
        float strength = MathHelper.clamp_float((screechingTicks - 20) / 30.0f, 0, 1);
        float headRot = MathHelper.sin(stalker.ticksExisted * 0.4f) * strength;
        float osx = MathHelper.sin(angle + (float) Math.PI * 0.5f) * 0.05f * headRot;
        float osz = MathHelper.cos(angle + (float) Math.PI * 0.5f) * 0.05f * headRot;
        ACTIVE.add(new SonicScreamFX(stalker.worldObj, stalker.posX + ox, stalker.posY + 1.5f, stalker.posZ + oz,
                osx, 0.3f, osz, 10, 30, MathHelper.floor_float(stalker.ticksExisted * 3.3f), 1.0f, 0.9f, 0.8f, 1.0f));
    }

    private boolean blocked(double nx, double ny, double nz) {
        int bx = MathHelper.floor_double(nx), by = MathHelper.floor_double(ny), bz = MathHelper.floor_double(nz);
        return this.world.getBlock(bx, by, bz).getCollisionBoundingBoxFromPool(this.world, bx, by, bz) != null;
    }

    private void tick() {
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevZ = this.z;
        if (this.age++ >= this.maxAge) return;
        if (!this.blocked(this.x + this.mx, this.y, this.z)) this.x += this.mx; else this.mx = 0;
        if (!this.blocked(this.x, this.y + this.my, this.z)) this.y += this.my; else this.my = 0;
        if (!this.blocked(this.x, this.y, this.z + this.mz)) this.z += this.mz; else this.mz = 0;
        this.mx *= 0.98D;
        this.my *= 0.98D;
        this.mz *= 0.98D;
    }

    /** Tick (FML bus) and render (Forge bus) handler. */
    public static final class Handler {
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            ACTIVE.clear();
            return;
        }
        for (Iterator<SonicScreamFX> it = ACTIVE.iterator(); it.hasNext(); ) {
            SonicScreamFX p = it.next();
            p.tick();
            if (p.age > p.maxAge || p.world != mc.theWorld) it.remove();
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase view = mc.renderViewEntity; // renderViewEntity
        float pt = event.partialTicks;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        mc.getTextureManager().bindTexture(TEXTURE); // bindTexture
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR); // mcmeta blur
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F); // fullbright lightmap
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads(); // startDrawingQuads
        for (SonicScreamFX p : ACTIVE) {
            if (p.age > p.maxAge) continue;
            float life = (p.age + pt) / (float) p.maxAge;
            float a = p.alpha * (1.0f - Math.min(1.0f, life));
            float s = 0.1F * p.scale * 2 * (p.age / (float) p.maxAge);
            int frame = (p.initialFrame + p.age) % FRAMES;
            float minU = 1.0f / 64.0f, maxU = 1.0f - 1.0f / 64.0f; // 1.12: one texel inset
            float minV = (frame + 1.0f / 64.0f) / FRAMES, maxV = (frame + 1.0f - 1.0f / 64.0f) / FRAMES;
            double rx = p.prevX + (p.x - p.prevX) * pt - cx, ry = p.prevY + (p.y - p.prevY) * pt - cy, rz = p.prevZ + (p.z - p.prevZ) * pt - cz;
            V3 u = p.up, w = p.perp2;
            double yo = 0.125D;
            V3[] v = {u.add(w.scale(-1)).add(u.scale(yo)).scale(s), u.scale(-1).add(w.scale(-1)).add(u.scale(yo)).scale(s),
                    u.scale(-1).add(w).add(u.scale(yo)).scale(s), u.add(w).add(u.scale(yo)).scale(s)};
            t.setColorRGBA_F(p.r, p.g, p.b, a); // setColorRGBA_F
            t.addVertexWithUV(rx + v[0].x, ry + v[0].y, rz + v[0].z, maxU, maxV);
            t.addVertexWithUV(rx + v[1].x, ry + v[1].y, rz + v[1].z, maxU, minV);
            t.addVertexWithUV(rx + v[2].x, ry + v[2].y, rz + v[2].z, minU, minV);
            t.addVertexWithUV(rx + v[3].x, ry + v[3].y, rz + v[3].z, minU, maxV);
        }
        t.draw(); // draw
        GL11.glDepthMask(true);
        GL11.glPopAttrib();
    }
    }
}
