package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.dungeon.EntitySludgeMenace;
import wod.blbackport.entity.dungeon.EntityWallLivingRoot.ArmSegment;

/**
 * 1.12 RenderSludgeMenace: the sludge arm as a hull through the arm segments (square cross section 0.55, thicker at the
 * base: (1 - i / n + 0.2) x arm size, pulsing 0.8..1 along the arm; bulges travelling to the tip widen it up to 1.2),
 * texture sludge_menace_hull at uv scale 1. The 1.12 texture is semi-transparent and blended; here it is drawn opaque (the
 * author does not want see-through bosses). Around the base the decay pit hole as on the pit floor (hole_1 opaque, the two
 * swirls turning, fading with the arm size). Hurt: reddish.
 */
@SideOnly(Side.CLIENT)
public class RenderSludgeMenace extends Render {

    private static ResourceLocation tex(String n) { return new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/" + n + ".png"); }

    private static final ResourceLocation HULL = tex("sludge_menace_hull"), HOLE_1 = tex("decay_pit_hole_1"), HOLE_2 = tex("decay_pit_hole_2"), HOLE_3 = tex("decay_pit_hole_3");

    public RenderSludgeMenace() {
        this.shadowSize = 0.0F;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntitySludgeMenace m = (EntitySludgeMenace) e;
        float armSize = m.getArmSize(pt);
        this.hole(m, x, y, z, pt, armSize);
        if (m.armSegments.isEmpty()) return;
        this.bindTexture(HULL);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(true);
        if (m.hurtTime > 0 || m.deathTicks > 0) GL11.glColor4f(1.0F, 0.6F, 0.6F, 1);
        else GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_CULL_FACE);
        this.hull(m, pt, armSize);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    private float contraction(EntitySludgeMenace m, int i, float armSize, float pt, List<EntitySludgeMenace.Bulge> bulges) {
        int n = m.armSegments.size();
        float bulge = 0;
        for (EntitySludgeMenace.Bulge b : bulges) {
            float bp = b.renderPosition * n;
            bulge += (float) Math.cos(Math.min(Math.abs(bp - i) / b.type.length, Math.PI / 2)) * b.renderSize;
        }
        float base = (1 - i / (float) (n - 1) + 0.2F) * armSize;
        float anim = ((float) Math.sin(-(m.ticksExisted + pt) * 0.2F + i) + 0.5F) * 0.5F * 0.2F + 0.8F;
        return Math.max(Math.min(bulge, 1.2F), base * anim);
    }

    private void hull(EntitySludgeMenace m, float pt, float armSize) {
        for (ArmSegment s : m.armSegments) if (s.pos == null || s.prevPos == null) return;
        List<EntitySludgeMenace.Bulge> bulges = m.getBulges(pt);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        float uOffset = 0;
        int i = 0;
        double p1x = 0, p1y = 0, p1z = 0;
        ArmSegment s1 = null;
        for (ArmSegment s2 : m.armSegments) {
            double p2x = s2.prevPos[0] + (s2.pos[0] - s2.prevPos[0]) * pt;
            double p2y = s2.prevPos[1] + (s2.pos[1] - s2.prevPos[1]) * pt;
            double p2z = s2.prevPos[2] + (s2.pos[2] - s2.prevPos[2]) * pt;
            if (s1 != null) {
                float maxUW = 0;
                int verts = Math.min(s1.offsetX.length, s2.offsetX.length);
                float c1 = this.contraction(m, i - 1, armSize, pt, bulges), c2 = this.contraction(m, i, armSize, pt, bulges);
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
                    float l = MathHelper.sqrt_float(nx * nx + ny * ny + nz * nz);
                    if (l > 1.0E-6F) t.setNormal(nx / l, ny / l, nz / l);
                    t.addVertexWithUV(v11x, v11y, v11z, uOffset, 0);
                    t.addVertexWithUV(v21x, v21y, v21z, uOffset, vw);
                    t.addVertexWithUV(v22x, v22y, v22z, uOffset + uw, vw);
                    t.addVertexWithUV(v12x, v12y, v12z, uOffset + uw, 0);
                    maxUW = Math.max(maxUW, uw);
                }
                uOffset += maxUW;
            }
            s1 = s2;
            p1x = p2x;
            p1y = p2y;
            p1z = p2z;
            i++;
        }
        t.draw();
    }

    /** The decay pit hole around the base of the arm, on top of the anchor block (1.12: the same rings as the pit floor). */
    private void hole(EntitySludgeMenace m, double x, double y, double z, float pt, float armSize) {
        int[] a = m.getAnchor();
        double hx = x + (a[0] + 0.5D - m.posX), hy = y + (a[1] + 1 - m.posY), hz = z + (a[2] + 0.5D - m.posZ);
        float rot = m.ticksExisted + pt;
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
        this.ring(HOLE_1, hx, hy + 0.003D, hz, 2.25D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glColor4f(1, 1, 1, armSize);
        texRotation(rot);
        this.ring(HOLE_2, hx, hy + 0.503D, hz, 2.0D);
        texRotation(rot * 2.0F);
        this.ring(HOLE_3, hx, hy + 0.753D, hz, 2.25D);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void texRotation(float deg) {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glTranslatef(0.5F, 0.5F, 0);
        GL11.glRotatef(deg, 0, 0, 1);
        GL11.glTranslatef(-0.5F, -0.5F, 0);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private void ring(ResourceLocation texture, double x, double y, double z, double r) {
        this.bindTexture(texture);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int part = 0; part < 24; part++) {
            double a1 = Math.toRadians(15.0D * part), a2 = Math.toRadians(15.0D * part + 15.0D);
            double x1 = -Math.sin(a1) * r, z1 = Math.cos(a1) * r, x2 = -Math.sin(a2) * r, z2 = Math.cos(a2) * r;
            t.addVertexWithUV(x + x1, y, z + z1, z1 / r / 2 + 0.5, 1 - (x1 / r / 2 + 0.5));
            t.addVertexWithUV(x, y, z, 0.5, 0.5);
            t.addVertexWithUV(x, y, z, 0.5, 0.5);
            t.addVertexWithUV(x + x2, y, z + z2, z2 / r / 2 + 0.5, 1 - (x2 / r / 2 + 0.5));
        }
        t.draw();
    }

    private static float dist(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        return MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return HULL; }
}
