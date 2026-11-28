package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BeamBlocks;

/**
 * Light tower puzzle visuals.
 * <p>
 * Origin (after 1.12 RenderBeamOrigin, the stencil mirror reflection is not ported): an inverted square crystal prism
 * over the block, turning with the tile's rotation. Faces with the prism_mirror texture shaded per face, glowing green
 * edges, a pulsing core and halo inside (brighter with every lit brazier, much brighter when active), one orange mote
 * orbiting it per lit brazier. Rising green sparks come from the tile itself (BeamBlocks.TileOrigin).
 * <p>
 * Beams (1.12 PUZZLE_BEAM_2 particles): a soft strip always turned to the camera (bright core, fading edges, light
 * pulses running along it), green from the active origin and from powered relays to the block they hit, orange from each
 * lit brazier to the origin.
 * <p>
 * GL state is set and restored explicitly, never with glPushAttrib/glPopAttrib: Angelica caches GL state, and a pop
 * behind its back left the next tile renderers (rune doors) with the wrong blending and face culling.
 */
@SideOnly(Side.CLIENT)
public class RenderBeams extends TileEntitySpecialRenderer {

    private static final ResourceLocation MIRROR = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/tiles/prism_mirror.png");
    private static final int[][] DIR = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static final float[] GREEN = {0.16F, 0.86F, 0.51F}, ORANGE = {1.0F, 0.45F, 0.05F};

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
        World w = te.getWorldObj();
        if (w == null) return;
        float time = (w.getTotalWorldTime() % 24000L + pt) / 20.0F;
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        if (te instanceof BeamBlocks.TileOrigin) {
            BeamBlocks.TileOrigin o = (BeamBlocks.TileOrigin) te;
            boolean active = te.getBlockMetadata() != 0;
            this.prism(o, x, y, z, pt, time, active);
            beginAdditive();
            for (int i = 0; i < 4; i++) {
                int[] b = BeamBlocks.TileOrigin.BRAZIERS[i];
                if (o.litBrazier(i)) beam(x + 0.5 + b[0], y + 0.6 + b[1], z + 0.5 + b[2], x + 0.5, y + 0.3, z + 0.5, 0.09, ORANGE, 0.7F, time + i);
            }
            if (active) {
                int d = BeamBlocks.distance(w, te.xCoord, te.yCoord, te.zCoord, 0);
                beam(x + 0.5, y + 0.3, z + 0.5, x + 0.5, y + 0.5 - d, z + 0.5, 0.17, GREEN, 1.0F, time);
            }
            endAdditive();
        } else if (te instanceof BeamBlocks.TileRelay) {
            int m = te.getBlockMetadata();
            if ((m & 8) != 0) {
                int f = (m & 7) % 6;
                int d = BeamBlocks.distance(w, te.xCoord, te.yCoord, te.zCoord, f);
                beginAdditive();
                beam(x + 0.5, y + 0.5, z + 0.5, x + 0.5 + DIR[f][0] * d, y + 0.5 + DIR[f][1] * d, z + 0.5 + DIR[f][2] * d, 0.17, GREEN, 1.0F, time);
                endAdditive();
            }
        }
        restore();
        GL11.glPopMatrix();
    }

    static void beginAdditive() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        GL11.glShadeModel(GL11.GL_SMOOTH);
    }

    static void endAdditive() {
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** The usual state for the next tile renderers. */
    static void restore() {
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /**
     * Soft beam strip turned to the camera (the TESR origin is the camera): across the strip alpha 0 at the edges, full in
     * the middle, a white-ish core line; along it light pulses run from start to end.
     */
    static void beam(double x0, double y0, double z0, double x1, double y1, double z1, double hw, float[] c, float strength, float time) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-3) return;
        dx /= len;
        dy /= len;
        dz /= len;
        double mx = (x0 + x1) / 2, my = (y0 + y1) / 2, mz = (z0 + z1) / 2;
        // side = beam x (direction to the camera)
        double sx = dy * -mz - dz * -my, sy = dz * -mx - dx * -mz, sz = dx * -my - dy * -mx;
        double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1.0E-6) return;
        sx /= sl;
        sy /= sl;
        sz /= sl;
        float width = (float) hw * (1.0F + 0.12F * (float) Math.sin(time * 5.0F));
        int segs = Math.max(1, (int) Math.ceil(len * 2));
        // offsets across the strip and alpha there
        double[] off = {-1.0, -0.35, 0.0, 0.35, 1.0};
        float[] alp = {0.0F, 0.55F, 1.0F, 0.55F, 0.0F};
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int s = 0; s < segs; s++) {
            double a = len * s / segs, b = len * (s + 1) / segs;
            float pa = pulse(a, time) * strength, pb = pulse(b, time) * strength;
            for (int k = 0; k < 4; k++) {
                double o0 = off[k] * width, o1 = off[k + 1] * width;
                float w0 = alp[k], w1 = alp[k + 1];
                vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, a, o0, c, w0 * pa);
                vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, a, o1, c, w1 * pa);
                vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, b, o1, c, w1 * pb);
                vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, b, o0, c, w0 * pb);
            }
            // bright core
            float[] core = {Math.min(1, c[0] + 0.5F), Math.min(1, c[1] + 0.3F), Math.min(1, c[2] + 0.4F)};
            double cw = width * 0.18;
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, a, -cw, core, 0.0F);
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, a, 0, core, 0.9F * pa);
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, b, 0, core, 0.9F * pb);
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, b, -cw, core, 0.0F);
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, a, 0, core, 0.9F * pa);
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, a, cw, core, 0.0F);
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, b, cw, core, 0.0F);
            vtx(t, x0, y0, z0, dx, dy, dz, sx, sy, sz, b, 0, core, 0.9F * pb);
        }
        t.draw();
    }

    private static float pulse(double along, float time) {
        return 0.6F + 0.4F * (float) Math.pow(0.5 + 0.5 * Math.sin(along * 1.6 - time * 7.0), 3);
    }

    private static void vtx(Tessellator t, double x0, double y0, double z0, double dx, double dy, double dz, double sx, double sy, double sz,
                            double along, double across, float[] c, float a) {
        t.setColorRGBA_F(c[0], c[1], c[2], a);
        t.addVertex(x0 + dx * along + sx * across, y0 + dy * along + sy * across, z0 + dz * along + sz * across);
    }

    /** Soft disc turned to the camera, centre (cx, cy, cz) relative to the camera. */
    private static void glow(double cx, double cy, double cz, double r, float[] c, float a) {
        double nl = Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (nl < 1.0E-6) return;
        double nx = -cx / nl, ny = -cy / nl, nz = -cz / nl;
        double ux = 0, uy = 1, uz = 0;
        if (Math.abs(ny) > 0.95) { ux = 1; uy = 0; }
        double px = uy * nz - uz * ny, py = uz * nx - ux * nz, pz = ux * ny - uy * nx;
        double pl = Math.sqrt(px * px + py * py + pz * pz);
        px /= pl; py /= pl; pz /= pl;
        double qx = ny * pz - nz * py, qy = nz * px - nx * pz, qz = nx * py - ny * px;
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLES);
        int n = 16;
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            t.setColorRGBA_F(c[0], c[1], c[2], a);
            t.addVertex(cx, cy, cz);
            t.setColorRGBA_F(c[0], c[1], c[2], 0.0F);
            t.addVertex(cx + (px * Math.cos(a0) + qx * Math.sin(a0)) * r, cy + (py * Math.cos(a0) + qy * Math.sin(a0)) * r, cz + (pz * Math.cos(a0) + qz * Math.sin(a0)) * r);
            t.addVertex(cx + (px * Math.cos(a1) + qx * Math.sin(a1)) * r, cy + (py * Math.cos(a1) + qy * Math.sin(a1)) * r, cz + (pz * Math.cos(a1) + qz * Math.sin(a1)) * r);
        }
        t.draw();
    }

    private void prism(BeamBlocks.TileOrigin te, double x, double y, double z, float pt, float time, boolean active) {
        float vis = te.prevVisibility + (te.visibility - te.prevVisibility) * pt;
        float rot = te.prevRotation + (te.rotation - te.prevRotation) * pt;
        int lit = te.litBraziers();
        double h = 1.65D, w = 0.45D;
        double cos = Math.cos(rot), sin = Math.sin(rot);
        // 1.12 geometry, relative to (x + 0.5, y - 1.5, z + 0.5): apex down at y 1, top square at y 1 + h
        double ox = x + 0.5, oy = y - 1.5, oz = z + 0.5;
        double[] apex = {ox, oy + 1, oz};
        double[][] top = {{w, h + 1, w}, {-w, h + 1, w}, {-w, h + 1, -w}, {w, h + 1, -w}};
        for (double[] p : top) {
            double rx = p[0] * cos + p[2] * sin, rz = -p[0] * sin + p[2] * cos;
            p[0] = ox + rx;
            p[1] = oy + p[1];
            p[2] = oz + rz;
        }
        double cy = oy + 1 + h * 0.62; // centre of the crystal mass
        Tessellator t = Tessellator.instance;

        // crystal faces: mirror texture, darker below, each face shaded by its turn
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        this.bindTexture(MIRROR);
        float base = 0.35F + 0.65F * vis;
        for (int i = 0; i < 4; i++) {
            double[] a = top[i], b = top[(i + 1) & 3];
            float shade = 0.65F + 0.35F * (float) Math.abs(Math.cos(rot * 1.0 + i * Math.PI / 2 + 0.6));
            float r = base * shade * 0.7F, g = base * shade, bl = base * shade * 0.85F;
            t.startDrawing(GL11.GL_TRIANGLES);
            t.setColorRGBA_F(r, g, bl, 0.9F);
            t.addVertexWithUV(b[0], b[1], b[2], 0.25, 0);
            t.addVertexWithUV(a[0], a[1], a[2], 0.75, 0);
            t.setColorRGBA_F(r * 0.45F, g * 0.45F, bl * 0.45F, 0.9F);
            t.addVertexWithUV(apex[0], apex[1], apex[2], 0.5, 1);
            t.draw();
        }
        t.startDrawingQuads();
        t.setColorRGBA_F(base * 0.8F, base, base * 0.9F, 0.9F);
        double[][] uv = {{0.25, 0.25}, {0.25, 0.75}, {0.75, 0.75}, {0.75, 0.25}};
        for (int i = 0; i < 4; i++) t.addVertexWithUV(top[i][0], top[i][1], top[i][2], uv[i][0], uv[i][1]);
        t.draw();

        // glow: edges, core, halo, orbiting motes
        beginAdditive();
        float pulse = 0.75F + 0.25F * (float) Math.sin(time * (active ? 6.0F : 2.5F));
        float power = active ? 1.0F : 0.25F + 0.15F * lit;
        GL11.glLineWidth(2.0F);
        t.startDrawing(GL11.GL_LINES);
        for (int i = 0; i < 4; i++) {
            double[] a = top[i], b = top[(i + 1) & 3];
            t.setColorRGBA_F(GREEN[0], GREEN[1], GREEN[2], 0.9F * power * pulse);
            t.addVertex(a[0], a[1], a[2]);
            t.addVertex(b[0], b[1], b[2]);
            t.addVertex(a[0], a[1], a[2]);
            t.setColorRGBA_F(GREEN[0], GREEN[1], GREEN[2], 0.3F * power);
            t.addVertex(apex[0], apex[1], apex[2]);
        }
        t.draw();
        GL11.glLineWidth(1.0F);
        glow(ox, cy, oz, (0.35 + 0.15 * pulse) * (0.6 + 0.4 * power), GREEN, 0.9F * power * pulse);
        glow(ox, cy, oz, 0.12 + 0.05 * pulse, new float[]{0.8F, 1.0F, 0.9F}, 0.8F * power);
        glow(ox, cy, oz, 1.6 * (0.5 + 0.5 * power), GREEN, 0.18F * power);
        if (active) glow(ox, oy + 1, oz, 0.4 + 0.1 * pulse, GREEN, 0.8F); // where the beam leaves the apex
        int n = 0;
        for (int i = 0; i < 4; i++) {
            if (!te.litBrazier(i)) continue;
            double ang = time * 1.4 + i * Math.PI / 2;
            double mx = ox + Math.cos(ang) * 1.05, my = cy + Math.sin(time * 2.0 + i) * 0.25, mz = oz + Math.sin(ang) * 1.05;
            glow(mx, my, mz, 0.16, ORANGE, 0.9F);
            glow(mx, my, mz, 0.05, new float[]{1.0F, 0.9F, 0.6F}, 0.9F);
            n++;
        }
        endAdditive();
    }
}
