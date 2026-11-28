package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.entity.spirit.EntityWallFace;

/**
 * Hole in a wall for wall-dwelling dungeon mobs (1.12 RenderWallHole). 1.12 cuts a real tunnel into the block with the
 * stencil buffer; that is unreliable under Angelica shaderpacks, so here the hole is painted onto the face of the block
 * the entity lives in: four walls in perspective (the wall's own texture, darker inward) and a dark back, sized by
 * {@link #openness}. Drawn with a polygon offset just over the block face, lit by the light in front of it, red while
 * hurt.
 */
@SideOnly(Side.CLIENT)
public abstract class RenderWallHole extends Render {

    private static final int[][] DIR = EntityWallFace.DIR;

    protected RenderWallHole() {
        this.shadowSize = 0.0F;
    }

    /** 0 = closed (flat wall), 1 = fully open. */
    protected abstract float openness(EntityWallFace e, float pt);

    /** Draws the hole; subclasses may draw something coming out of it after calling this. */
    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
        EntityWallFace e = (EntityWallFace) entity;
        drawHole(e, x, y, z, pt, openness(e, pt));
    }

    /** Paints the hole on the face of the block the wall entity lives in (x, y, z: the entity relative to the camera). */
    public static void drawHole(EntityWallFace e, double x, double y, double z, float pt, float open) {
        if (open < 0.02F) return;
        int f = e.getFacing();
        int[] a = e.getAnchor();
        Block block = e.worldObj.getBlock(a[0], a[1], a[2]);
        IIcon icon = block.getIcon(e.worldObj, a[0], a[1], a[2], f); // getIcon(world, x, y, z, side)
        if (icon == null) return;
        // block face centre relative to the camera
        double ex = e.lastTickPosX + (e.posX - e.lastTickPosX) * pt, ey = e.lastTickPosY + (e.posY - e.lastTickPosY) * pt,
                ez = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt;
        double cx = a[0] + 0.5 + DIR[f][0] * 0.5 - (ex - x), cy = a[1] + 0.5 + DIR[f][1] * 0.5 - (ey - y), cz = a[2] + 0.5 + DIR[f][2] * 0.5 - (ez - z);
        // face axes: u across, v up (for a ceiling hole v runs along z)
        double[] u, v;
        if (f >= 2) {
            u = new double[]{DIR[f][2], 0, -DIR[f][0]};
            v = new double[]{0, 1, 0};
        } else {
            u = new double[]{1, 0, 0};
            v = new double[]{0, 0, 1};
        }
        double[] n = {DIR[f][0], DIR[f][1], DIR[f][2]};
        int light = e.worldObj.getLightBrightnessForSkyBlocks(a[0] + DIR[f][0], a[1] + DIR[f][1], a[2] + DIR[f][2], 0); // getLightBrightnessForSkyBlocks
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-2.0F, -4.0F);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        float red = e.hurtTime > 0 || e.deathTime > 0 ? 0.55F : 1.0F;

        double outer = 7.0 / 16.0, inner = outer * (1.0 - 0.42 * open);
        double off = 0.003; // just over the face
        // corner k: (su, sv) signs, uv in the icon
        int[][] sg = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int k = 0; k < 4; k++) {
            int[] s0 = sg[k], s1 = sg[(k + 1) & 3];
            float co = 0.62F, ci = 0.62F - 0.5F * open;
            vtx(t, cx, cy, cz, u, v, n, s0[0] * outer, s0[1] * outer, off, icon, s0[0] * outer, s0[1] * outer, co, red);
            vtx(t, cx, cy, cz, u, v, n, s1[0] * outer, s1[1] * outer, off, icon, s1[0] * outer, s1[1] * outer, co, red);
            vtx(t, cx, cy, cz, u, v, n, s1[0] * inner, s1[1] * inner, off, icon, s1[0] * outer * 0.75, s1[1] * outer * 0.75, ci, red);
            vtx(t, cx, cy, cz, u, v, n, s0[0] * inner, s0[1] * inner, off, icon, s0[0] * outer * 0.75, s0[1] * outer * 0.75, ci, red);
        }
        float back = 0.12F - 0.08F * open;
        for (int k = 0; k < 4; k++) {
            vtx(t, cx, cy, cz, u, v, n, sg[k][0] * inner, sg[k][1] * inner, off, icon, sg[k][0] * inner, sg[k][1] * inner, back, red);
        }
        t.draw();
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void vtx(Tessellator t, double cx, double cy, double cz, double[] u, double[] v, double[] n, double du, double dv, double dn,
                            IIcon icon, double tu, double tv, float c, float red) {
        t.setColorOpaque_F(c, c * red, c * red);
        t.addVertexWithUV(cx + u[0] * du + v[0] * dv + n[0] * dn, cy + u[1] * du + v[1] * dv + n[1] * dn, cz + u[2] * du + v[2] * dv + n[2] * dn,
                icon.getInterpolatedU((tu + 0.5) * 16), icon.getInterpolatedV((0.5 - tv) * 16));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TextureMap.locationBlocksTexture;
    }

    /** 1.12 RenderMovingSpawnerHole: only the hole. */
    public static class SpawnerHole extends RenderWallHole {
        @Override
        protected float openness(EntityWallFace e, float pt) {
            return ((wod.blbackport.entity.dungeon.EntityMovingSpawnerHole) e).getHoleDepthPercent(pt);
        }
    }
}
