package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.dungeon.EntityWallLivingRoot;
import wod.blbackport.entity.dungeon.EntityWallLivingRoot.ArmSegment;

/**
 * 1.12 RenderWallLivingRoot: the hole painted on the wall (RenderWallHole.drawHole) and the root arm as a hull through the
 * arm segments (square cross section, thinner toward the tip and with the arm size while it grows), texture root_middle
 * repeated along the arm (uv scale 2 / arm size).
 */
@SideOnly(Side.CLIENT)
public class RenderWallLivingRoot extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/wall_living_root.png");

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntityWallLivingRoot r = (EntityWallLivingRoot) e;
        RenderWallHole.drawHole(r, x, y, z, pt, r.getHoleDepthPercent(pt));
        if (r.armSegments.isEmpty()) return;
        this.bindEntityTexture(e); // bindEntityTexture
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_CULL_FACE);
        this.renderHull(r, pt);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    private static float contraction(EntityWallLivingRoot e, int i, float armSize) {
        return (1 - i / (float) (e.armSegments.size() - 1)) * armSize;
    }

    private void renderHull(EntityWallLivingRoot e, float pt) {
        for (ArmSegment s : e.armSegments) if (s.pos == null || s.prevPos == null) return;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads(); // startDrawingQuads
        float uOffset = 0;
        int i = 0;
        float armSize = e.getArmSize(pt);
        float uvScale = 2.0F / Math.max(0.001F, armSize);
        double p1x = 0, p1y = 0, p1z = 0;
        ArmSegment s1 = null;
        for (ArmSegment s2 : e.armSegments) {
            double p2x = s2.prevPos[0] + (s2.pos[0] - s2.prevPos[0]) * pt;
            double p2y = s2.prevPos[1] + (s2.pos[1] - s2.prevPos[1]) * pt;
            double p2z = s2.prevPos[2] + (s2.pos[2] - s2.prevPos[2]) * pt;
            if (s1 != null) {
                float maxUW = 0;
                int verts = Math.min(s1.offsetX.length, s2.offsetX.length);
                float c1 = contraction(e, i - 1, armSize), c2 = contraction(e, i, armSize);
                for (int v = 0; v < verts; v++) {
                    int nv = (v + 1) % verts;
                    double v11x = p1x + s1.offsetX[v] * c1, v11y = p1y + s1.offsetY[v] * c1, v11z = p1z + s1.offsetZ[v] * c1;
                    double v12x = p1x + s1.offsetX[nv] * c1, v12y = p1y + s1.offsetY[nv] * c1, v12z = p1z + s1.offsetZ[nv] * c1;
                    double v21x = p2x + s2.offsetX[v] * c2, v21y = p2y + s2.offsetY[v] * c2, v21z = p2z + s2.offsetZ[v] * c2;
                    double v22x = p2x + s2.offsetX[nv] * c2, v22y = p2y + s2.offsetY[nv] * c2, v22z = p2z + s2.offsetZ[nv] * c2;
                    float uw = Math.max(dist(v12x, v12y, v12z, v11x, v11y, v11z), dist(v22x, v22y, v22z, v21x, v21y, v21z)) * 0.5F * uvScale;
                    float vw = Math.max(dist(v21x, v21y, v21z, v11x, v11y, v11z), dist(v22x, v22y, v22z, v12x, v12y, v12z)) * uvScale;
                    float d1x = (float) (v21x - v12x), d1y = (float) (v21y - v12y), d1z = (float) (v21z - v12z);
                    float d2x = (float) (v22x - v11x), d2y = (float) (v22y - v11y), d2z = (float) (v22z - v11z);
                    float nx = d1y * d2z - d1z * d2y, ny = d1z * d2x - d1x * d2z, nz = d1x * d2y - d1y * d2x;
                    float l = MathHelper.sqrt_float(nx * nx + ny * ny + nz * nz);
                    if (l > 1.0E-6F) t.setNormal(nx / l, ny / l, nz / l); // setNormal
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
        t.draw(); // draw
    }

    private static float dist(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        return MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEXTURE; }
}
