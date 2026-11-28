package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 RenderCCGroundSpawner: the Crypt Crawler pit. 1.12 draws a funnel (four sloped walls of mud brick shingles from
 * the floor level down one block, a hole texture at the bottom) into the roof blocks around the pit through a stencil
 * window. Since 0.83 the generator leaves a real 3 x 3 pit one block deep (the 8 roof blocks around the hole are air), so
 * the same funnel (renderModel of 1.12: slopes with cc_ground_spawner_shingles, the bottom with cc_ground_spawner_hole) is
 * drawn plainly into it, without stencil. The outer walls of the 1.12 model coincide with the pit walls and are left out.
 * Older dungeons keep the stairs around the hole; there only the hole at the bottom shows, as in 0.80..0.82.
 */
@SideOnly(Side.CLIENT)
public class RenderCCGroundSpawner extends Render {

    private static final ResourceLocation SHINGLES = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/cc_ground_spawner_shingles.png");
    private static final ResourceLocation HOLE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/cc_ground_spawner_hole.png");

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        GL11.glPushMatrix();
        GL11.glTranslated(x - 0.5D, y + 0.01D, z - 0.5D);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;

        this.bindTexture(SHINGLES);
        t.startDrawingQuads();
        // north slope
        t.setNormal(0, 0.7F, 0.7F);
        t.addVertexWithUV(-1, 1, -1, 0, 0);
        t.addVertexWithUV(-1, 0, 0, 0, 1);
        t.addVertexWithUV(2, 0, 0, 3, 1);
        t.addVertexWithUV(2, 1, -1, 3, 0);
        // south slope
        t.setNormal(0, 0.7F, -0.7F);
        t.addVertexWithUV(-1, 1, 2, 0, 0);
        t.addVertexWithUV(-1, 0, 1, 0, 1);
        t.addVertexWithUV(2, 0, 1, 3, 1);
        t.addVertexWithUV(2, 1, 2, 3, 0);
        // west slope
        t.setNormal(0.7F, 0.7F, 0);
        t.addVertexWithUV(-1, 1, -1, 0, 0);
        t.addVertexWithUV(0, 0, -1, 0, 1);
        t.addVertexWithUV(0, 0, 2, 3, 1);
        t.addVertexWithUV(-1, 1, 2, 3, 0);
        // east slope
        t.setNormal(-0.7F, 0.7F, 0);
        t.addVertexWithUV(2, 1, -1, 0, 0);
        t.addVertexWithUV(1, 0, -1, 0, 1);
        t.addVertexWithUV(1, 0, 2, 3, 1);
        t.addVertexWithUV(2, 1, 2, 3, 0);
        t.draw();

        this.bindTexture(HOLE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-3.0F, -3.0F);
        t.startDrawingQuads();
        t.setNormal(0, 1, 0);
        t.addVertexWithUV(-1, 0, -1, 0, 0);
        t.addVertexWithUV(-1, 0, 2, 0, 1);
        t.addVertexWithUV(2, 0, 2, 1, 1);
        t.addVertexWithUV(2, 0, -1, 1, 0);
        t.draw();
        GL11.glPolygonOffset(0.0F, 0.0F);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glDisable(GL11.GL_BLEND);

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return HOLE; }
}
