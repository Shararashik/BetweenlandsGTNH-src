package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityBLLightningBolt;

/**
 * 0.143, client: the arcs of the Betweenlands lightning (1.12 ParticleLightningArc in the BEAM batch: a jagged violet line
 * 0.5/0.4/1.0, subdivided, with side splits, drawn additive). Here: a polyline with random sideways offsets that shrink
 * toward both ends, regenerated every tick (it flickers as in 1.12), 3 splits for the strike beam, a wide faint glow and a
 * thin bright core, both facing the camera; drawn in RenderWorldLastEvent with explicit GL state (no push/popAttrib,
 * Angelica caches GL state).
 * - charge: while the bolt charges, small arcs from the target to points 2 blocks around (1.12 spawnArcs: within 100
 *   blocks, near the end every tick, otherwise every delay/20+1 ticks; low quality beyond 30 blocks; zap sound within 16);
 * - strike: the beam from 80 blocks above to the target (base size 0.8, 15 subdivisions, offsets 4, 3 splits, 20 ticks),
 *   and from the target down to the ground for a target in the air.
 * - 0.145 flash (1.12: setLastLightningBolt(2) for the 4 strike ticks lights the sky; the Betweenlands sky and shaderpacks
 *   ignore it here): a pale violet full-screen wash over the frame (before the HUD), 0.45 at the strike, fading over 6 ticks,
 *   weaker with the distance (full within 32 blocks, none beyond 256).
 */
@SideOnly(Side.CLIENT)
public class LightningArcs {

    static final class Arc {
        final double sx, sy, sz, ex, ey, ez;
        final float size, offset;
        final int subdivs, splits, maxAge;
        int age;
        double[][] points;
        final List<double[][]> branches = new ArrayList<double[][]>();

        Arc(double sx, double sy, double sz, double ex, double ey, double ez, float size, int subdivs, float offset, int splits, int maxAge) {
            this.sx = sx;
            this.sy = sy;
            this.sz = sz;
            this.ex = ex;
            this.ey = ey;
            this.ez = ez;
            this.size = size;
            this.subdivs = subdivs;
            this.offset = offset;
            this.splits = splits;
            this.maxAge = maxAge;
            this.regenerate();
        }

        void regenerate() {
            this.points = jag(RAND, this.sx, this.sy, this.sz, this.ex, this.ey, this.ez, this.subdivs, this.offset);
            this.branches.clear();
            for (int i = 0; i < this.splits && this.points.length > 3; i++) {
                int at = 1 + RAND.nextInt(this.points.length - 2);
                double[] p = this.points[at];
                double rest = (this.points.length - at) / (double) this.points.length;
                double len = Math.sqrt(sq(this.ex - this.sx) + sq(this.ey - this.sy) + sq(this.ez - this.sz)) * rest * (0.15D + RAND.nextDouble() * 0.25D);
                double dx = (this.ex - this.sx), dy = (this.ey - this.sy), dz = (this.ez - this.sz);
                double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                dx = dx / l + (RAND.nextDouble() - 0.5D) * 1.4D;
                dy = dy / l + (RAND.nextDouble() - 0.5D) * 1.4D;
                dz = dz / l + (RAND.nextDouble() - 0.5D) * 1.4D;
                l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                this.branches.add(jag(RAND, p[0], p[1], p[2], p[0] + dx / l * len, p[1] + dy / l * len, p[2] + dz / l * len,
                        Math.max(2, this.subdivs / 3), this.offset * 0.4F));
            }
        }
    }

    private static final Random RAND = new Random();
    private static final List<Arc> ARCS = new ArrayList<Arc>();
    private static float flash, prevFlash;

    private static double sq(double d) { return d * d; }

    static double[][] jag(Random r, double sx, double sy, double sz, double ex, double ey, double ez, int n, float offset) {
        double[][] pts = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            double s = (i == 0 || i == n) ? 0.0D : offset * (1.0D - Math.abs(2.0D * t - 1.0D)) * 0.5D + offset * 0.15D;
            pts[i] = new double[]{sx + (ex - sx) * t + (r.nextDouble() - 0.5D) * s, sy + (ey - sy) * t + (r.nextDouble() - 0.5D) * s * 0.5D,
                    sz + (ez - sz) * t + (r.nextDouble() - 0.5D) * s};
        }
        return pts;
    }

    /** Called from EntityBLLightningBolt.onUpdate on the client every tick (1.12 spawnArcs). */
    public static void charge(EntityBLLightningBolt b) {
        Entity view = Minecraft.getMinecraft().renderViewEntity;
        if (view == null || !(b.delay < 30 || b.ticksExisted % (b.delay / 20 + 1) == 0)) return;
        float dst = (float) view.getDistanceToEntity(b); // getDistanceToEntity
        if (dst >= 100) return;
        Random r = b.worldObj.rand;
        float ox = (r.nextFloat() - 0.5F) * 4, oy = b.floatingTarget ? (r.nextFloat() - 0.5F) * 4 : r.nextFloat() * 2, oz = (r.nextFloat() - 0.5F) * 4;
        boolean low = dst > 30;
        ARCS.add(new Arc(b.posX, b.posY, b.posZ, b.posX + ox, b.posY + oy, b.posZ + oz,
                low ? 0.1F : 0.25F, low ? 2 : 6, 0.8F, low ? 0 : 2, 4 + r.nextInt(4)));
        if (dst < 16) b.worldObj.playSound(b.posX, b.posY, b.posZ, WoDBetweenlandsBackport.MODID + ":zap", 1.0F, 1.0F, false); // playSound
    }

    /** The strike (delay 6). */
    public static void strike(EntityBLLightningBolt b) {
        Entity view = Minecraft.getMinecraft().renderViewEntity;
        if (view != null) {
            float d = (float) view.getDistanceToEntity(b);
            flash = Math.max(flash, 0.45F * Math.max(0.0F, Math.min(1.0F, 1.0F - (d - 32.0F) / 224.0F)));
        }
        ARCS.add(new Arc(b.startX + 0.5D, b.startY, b.startZ + 0.5D, b.posX, b.posY, b.posZ, 0.8F, 15, 4.0F, 3, 20));
        if (b.floatingTarget) {
            int gx = MathHelper.floor_double(b.posX), gz = MathHelper.floor_double(b.posZ);
            int gy = b.worldObj.getHeightValue(gx, gz); // getHeightValue
            ARCS.add(new Arc(b.posX, b.posY, b.posZ, gx + 0.5D, gy, gz + 0.5D, 0.8F, 15, 4.0F, 3, 20));
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getMinecraft().isGamePaused()) return; // isGamePaused
        if (Minecraft.getMinecraft().theWorld == null) {
            ARCS.clear();
            flash = prevFlash = 0.0F;
            return;
        }
        prevFlash = flash;
        flash = Math.max(0.0F, flash - 0.075F);
        for (Iterator<Arc> it = ARCS.iterator(); it.hasNext(); ) {
            Arc a = it.next();
            if (++a.age >= a.maxAge) it.remove();
            else a.regenerate();
        }
    }

    @SubscribeEvent
    public void onOverlay(net.minecraftforge.client.event.RenderGameOverlayEvent.Pre event) {
        if (event.type != net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.ALL) return;
        float a = prevFlash + (flash - prevFlash) * event.partialTicks;
        if (a <= 0.001F) return;
        int w = event.resolution.getScaledWidth(), h = event.resolution.getScaledHeight(); // getScaledWidth, getScaledHeight
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(0.75F, 0.7F, 1.0F, a);
        t.addVertex(0, h, -90);
        t.addVertex(w, h, -90);
        t.addVertex(w, 0, -90);
        t.addVertex(0, 0, -90);
        t.draw();
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        if (ARCS.isEmpty()) return;
        double cx = RenderManager.renderPosX, cy = RenderManager.renderPosY, cz = RenderManager.renderPosZ; // renderPosX/Y/Z
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads(); // startDrawingQuads
        t.setBrightness(0xF000F0); // setBrightness: full
        for (Arc a : ARCS) {
            float life = 1.0F - a.age / (float) a.maxAge;
            float w = a.size * (0.7F + 0.3F * life);
            quads(t, a.points, cx, cy, cz, w * 3.0F, 0.5F, 0.4F, 1.0F, 0.25F * life);
            quads(t, a.points, cx, cy, cz, w * 0.6F, 0.85F, 0.8F, 1.0F, 0.9F * life);
            for (double[][] b : a.branches) {
                quads(t, b, cx, cy, cz, w * 1.5F, 0.5F, 0.4F, 1.0F, 0.2F * life);
                quads(t, b, cx, cy, cz, w * 0.35F, 0.85F, 0.8F, 1.0F, 0.8F * life);
            }
        }
        t.draw(); // draw
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private static void quads(Tessellator t, double[][] pts, double cx, double cy, double cz, float width, float r, float g, float b, float alpha) {
        t.setColorRGBA_F(r, g, b, alpha); // setColorRGBA_F
        for (int i = 0; i + 1 < pts.length; i++) {
            double ax = pts[i][0] - cx, ay = pts[i][1] - cy, az = pts[i][2] - cz;
            double bx = pts[i + 1][0] - cx, by = pts[i + 1][1] - cy, bz = pts[i + 1][2] - cz;
            double sx = bx - ax, sy = by - ay, sz = bz - az;
            double vx = (ax + bx) * 0.5D, vy = (ay + by) * 0.5D, vz = (az + bz) * 0.5D; // view direction: camera at the origin
            double px = sy * vz - sz * vy, py = sz * vx - sx * vz, pz = sx * vy - sy * vx;
            double l = Math.sqrt(px * px + py * py + pz * pz);
            if (l < 1.0E-6D) continue;
            double h = width * 0.5D / l;
            px *= h;
            py *= h;
            pz *= h;
            t.addVertex(ax - px, ay - py, az - pz); // addVertex
            t.addVertex(ax + px, ay + py, az + pz);
            t.addVertex(bx + px, by + py, bz + pz);
            t.addVertex(bx - px, by - py, bz - pz);
        }
    }
}
