package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityThem;

/**
 * 0.128: a "Them" figure as the 1.12 ParticleThem sprite (5 silhouettes in textures/particle/them.png), turned to the
 * camera around the vertical axis. Translucent and without depth writes (1.12 depthMask(false)), so whatever is behind
 * (and the shaderpack fog over it) stays visible. Fades in over 2 s, out while it dissolves, fainter when looked at
 * straight (1.12: they are seen from the corner of the eye) and when very close.
 */
@SideOnly(Side.CLIENT)
public class RenderThem extends Render {

    private static final ResourceLocation TEX = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/particle/them.png");
    private static final float TEX_H = 0.1279F;

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) { // doRender
        EntityThem e = (EntityThem) entity;
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.renderViewEntity;
        // 0.132 (author: far too transparent): nearly opaque; only fading in, dissolving and right next to the player
        float alpha = 1.0F;
        float age = e.age() + pt;
        if (age < 40) alpha *= age / 40.0F;
        if (e.dissolveTicks() > 0) alpha *= Math.max(0.0F, 1.0F - (e.dissolveTicks() + pt) / 20.0F);
        double dist = Math.sqrt(x * x + (y + 0.9D) * (y + 0.9D) + z * z);
        if (dist < 2.5D) alpha *= (float) Math.max(0.6D, dist / 2.5D);
        if (alpha <= 0.01F) return;

        float v0 = e.sprite() / 5.0F, v1 = v0 + TEX_H;
        this.bindTexture(TEX);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-this.renderManager.playerViewY, 0, 1, 0); // playerViewY: face the camera
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.0F);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_FOG); // 0.131: dark against the fog (with the fog on, only the eyes showed in the Dense Fog)
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1.0F, 1.0F, 1.0F, alpha); // setColorRGBA_F
        t.setBrightness(e.getBrightnessForRender(pt)); // setBrightness
        float w = 0.55F, h = 1.9F;
        t.addVertexWithUV(-w, 0, 0, 1, v1);
        t.addVertexWithUV(w, 0, 0, 0, v1);
        t.addVertexWithUV(w, h, 0, 0, v0);
        t.addVertexWithUV(-w, h, 0, 1, v0);
        t.draw();
        // the sprite itself is soft (alpha well under 1 in most of the silhouette): a second pass makes it solid
        t.startDrawingQuads();
        t.setColorRGBA_F(1.0F, 1.0F, 1.0F, alpha);
        t.setBrightness(e.getBrightnessForRender(pt));
        t.addVertexWithUV(-w, 0, 0, 1, v1);
        t.addVertexWithUV(w, 0, 0, 0, v1);
        t.addVertexWithUV(w, h, 0, 0, v0);
        t.addVertexWithUV(-w, h, 0, 1, v0);
        t.draw();
        GL11.glEnable(GL11.GL_FOG);
        GL11.glDepthMask(true);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEX; }
}
