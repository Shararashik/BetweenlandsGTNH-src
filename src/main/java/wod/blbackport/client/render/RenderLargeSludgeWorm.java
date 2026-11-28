package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelLargeSludgeWorm;
import wod.blbackport.client.model.dungeon.ModelTinyWormEggSac;
import wod.blbackport.entity.dungeon.EntityLargeSludgeWorm;

/**
 * 1.12 RenderLargeSludgeWorm: head and tail models (1.12 ModelLargeSludgeWorm) at the first and last hull segment, spine
 * bones along the spline, the egg sac sliding along the body, and the translucent sludge hull: a tube with the 12-point
 * cross section through the 15 hull segments, pulsing (contraction 0.8..1 travelling along the body, not at the ends),
 * texture repeated by length. 1.12 draws solids in the normal pass and the translucent parts in its multipass; here both in
 * one call: solids, then the translucent parts back faces without depth writes, then front faces with depth writes.
 */
@SideOnly(Side.CLIENT)
public class RenderLargeSludgeWorm extends Render {

    private static final ResourceLocation MODEL_TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/large_sludge_worm.png");
    private static final ResourceLocation HULL_TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/large_sludge_worm_hull.png");
    private static final ResourceLocation EGG_SAC_TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/worm_egg_sac.png");
    private final ModelLargeSludgeWorm model = new ModelLargeSludgeWorm();
    private final ModelTinyWormEggSac eggSac = new ModelTinyWormEggSac();

    public RenderLargeSludgeWorm() {
        this.shadowSize = 0.0F;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntityLargeSludgeWorm w = (EntityLargeSludgeWorm) e;
        if (!w.segmentsAvailable || w.segments[0] == null) return;
        boolean hurt = w.hurtTime > 0 || w.deathTime > 0; // hurtTime, deathTime
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        if (hurt) GL11.glColor4f(1.0F, 0.6F, 0.6F, 1);
        else GL11.glColor4f(1, 1, 1, 1);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 0.55D, z);
        GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);

        GL11.glDisable(GL11.GL_CULL_FACE);
        this.parts(w, true, pt);

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glCullFace(GL11.GL_FRONT);
        GL11.glDepthMask(false);
        this.parts(w, false, pt);
        GL11.glCullFace(GL11.GL_BACK);
        GL11.glDepthMask(true);
        this.parts(w, false, pt);

        GL11.glDisable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void parts(EntityLargeSludgeWorm w, boolean solids, float pt) {
        this.head(w, solids, pt);
        this.tail(w, solids, pt);
        if (!solids) {
            GL11.glPushMatrix();
            GL11.glTranslated(0, 0.055D, 0);
            this.hull(w, pt);
            GL11.glPopMatrix();
        } else {
            this.spine(w, pt);
            this.eggSac(w, pt);
        }
    }

    private void head(EntityLargeSludgeWorm w, boolean solids, float pt) {
        this.bindTexture(MODEL_TEXTURE);
        EntityLargeSludgeWorm.HullSegment s = w.segments[0];
        GL11.glPushMatrix();
        GL11.glScalef(-1, -1, 1);
        GL11.glRotatef(lerp(s.prevYaw, s.yaw, pt), 0, 1, 0);
        GL11.glTranslatef(0, -1, 0);
        this.model.renderHead(w, 0, 0, pt, solids);
        GL11.glPopMatrix();
    }

    private void tail(EntityLargeSludgeWorm w, boolean solids, float pt) {
        this.bindTexture(MODEL_TEXTURE);
        EntityLargeSludgeWorm.HullSegment s = w.segments[w.segments.length - 1];
        GL11.glPushMatrix();
        GL11.glTranslated(lerp(s.prevPos[0], s.pos[0], pt), lerp(s.prevPos[1], s.pos[1], pt), lerp(s.prevPos[2], s.pos[2], pt));
        GL11.glScalef(-1, -1, 1);
        GL11.glRotatef(lerp(s.prevYaw, s.yaw, pt), 0, 1, 0);
        GL11.glTranslated(0, -1, -1.8D);
        this.model.renderTail(w, 0, 0, pt, solids);
        GL11.glPopMatrix();
    }

    private void spine(EntityLargeSludgeWorm w, float pt) {
        this.bindTexture(MODEL_TEXTURE);
        int i = 0;
        for (EntityLargeSludgeWorm.SpineBone b : w.bones) {
            if (b.pos == null) continue;
            GL11.glPushMatrix();
            GL11.glTranslated(lerp(b.prevPos[0], b.pos[0], pt), lerp(b.prevPos[1], b.pos[1], pt) + Math.sin(-(w.ticksExisted + pt) * 0.25F + i * 0.2F) * 0.05F,
                    lerp(b.prevPos[2], b.pos[2], pt));
            this.model.renderSpinePiece(i % 6, lerp(b.prevYaw, b.yaw, pt));
            GL11.glPopMatrix();
            i++;
        }
    }

    private void eggSac(EntityLargeSludgeWorm w, float pt) {
        double[] p = w.eggSacPosition, pp = w.prevEggSacPosition;
        if (p == null || pp == null) return;
        this.bindTexture(EGG_SAC_TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(lerp(pp[0], p[0], pt), lerp(pp[1], p[1], pt) - 0.4D + Math.sin((w.ticksExisted + pt) * 0.25D) * 0.025D, lerp(pp[2], p[2], pt));
        GL11.glScalef(-1, -1, 1);
        float s = Math.max(0, Math.min(1, w.getEggSacPercentage()));
        GL11.glScalef(s, s, s);
        GL11.glTranslated(0, -1.5D, 0);
        this.eggSac.renderAll(0.0625F);
        GL11.glPopMatrix();
    }

    private void hull(EntityLargeSludgeWorm w, float pt) {
        this.bindTexture(HULL_TEXTURE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        float uOffset = 0;
        double p1x = 0, p1y = 0, p1z = 0;
        EntityLargeSludgeWorm.HullSegment s1 = null;
        int n = w.segments.length;
        for (int i = 0; i < n; i++) {
            EntityLargeSludgeWorm.HullSegment s2 = w.segments[i];
            double p2x = lerp(s2.prevPos[0], s2.pos[0], pt), p2y = lerp(s2.prevPos[1], s2.pos[1], pt), p2z = lerp(s2.prevPos[2], s2.pos[2], pt);
            if (s1 != null) {
                float maxUW = 0;
                int verts = s1.offsetX.length;
                float c1 = this.contraction(w, (i - 1) / (float) (n - 1), pt), c2 = this.contraction(w, i / (float) (n - 1), pt);
                for (int v = 0; v < verts; v++) {
                    int nv = (v + 1) % verts;
                    double v11x = p1x + s1.offsetX[v] * c1, v11y = p1y + s1.offsetY[v] * c1, v11z = p1z + s1.offsetZ[v] * c1;
                    double v12x = p1x + s1.offsetX[nv] * c1, v12y = p1y + s1.offsetY[nv] * c1, v12z = p1z + s1.offsetZ[nv] * c1;
                    double v21x = p2x + s2.offsetX[v] * c2, v21y = p2y + s2.offsetY[v] * c2, v21z = p2z + s2.offsetZ[v] * c2;
                    double v22x = p2x + s2.offsetX[nv] * c2, v22y = p2y + s2.offsetY[nv] * c2, v22z = p2z + s2.offsetZ[nv] * c2;
                    float uw = Math.max(dist(v12x, v12y, v12z, v11x, v11y, v11z), dist(v22x, v22y, v22z, v21x, v21y, v21z)) * 0.5F;
                    float vw = Math.max(dist(v21x, v21y, v21z, v11x, v11y, v11z), dist(v22x, v22y, v22z, v12x, v12y, v12z));
                    float d1x = (float) (v21x - v12x), d1y = (float) (v21y - v12y), d1z = (float) (v21z - v12z);
                    float d2x = (float) (v22x - v11x), d2y = (float) (v22y - v11y), d2z = (float) (v22z - v11z);
                    float nx = d1y * d2z - d1z * d2y, ny = d1z * d2x - d1x * d2z, nz = d1x * d2y - d1y * d2x;
                    float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    if (len > 1.0E-6F) { nx /= len; ny /= len; nz /= len; }
                    t.setNormal(nx, ny, nz);
                    t.addVertexWithUV(v11x, v11y, v11z, uOffset, 0);
                    t.addVertexWithUV(v21x, v21y, v21z, uOffset, vw);
                    t.addVertexWithUV(v22x, v22y, v22z, uOffset + uw, vw);
                    t.addVertexWithUV(v12x, v12y, v12z, uOffset + uw, 0);
                    maxUW = Math.max(maxUW, uw);
                }
                uOffset += maxUW;
            }
            s1 = s2;
            p1x = p2x; p1y = p2y; p1z = p2z;
        }
        t.draw();
    }

    private float contraction(EntityLargeSludgeWorm w, float percent, float pt) {
        double arc = w.spline.getArcLength();
        float minBound = (float) (1.8F / arc), maxBound = 1.0F - minBound, lerp = 1;
        if (percent < minBound) lerp = percent / minBound;
        else if (percent > maxBound) lerp = 1 - (percent - maxBound) / minBound;
        float c = ((float) Math.sin(percent * arc * 4 - (w.ticksExisted + pt) * 0.25F) + 1.0F) / 2.0F * 0.2F + 0.8F;
        return 0.99F + (c - 0.99F) * lerp;
    }

    private static float dist(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static double lerp(double a, double b, float t) { return a + (b - a) * t; }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return MODEL_TEXTURE; }
}
