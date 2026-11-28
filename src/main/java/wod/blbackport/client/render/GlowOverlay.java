package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import wod.blbackport.compat.BetweenlandsShaderTweaks;

/**
 * 1.12 thebetweenlands LayerOverlay.renderOverlay with glow = true, as a 1.7.10 render pass:
 * the overlay texture is drawn twice at full brightness (lightmap 240/240, lighting off, polygon offset -0.01/-3):
 * first with normal alpha blending and no depth writes, then additively (GL_ONE, GL_ONE) with depth writes
 * unless the entity is invisible.
 * Differences, for shaderpacks (Angelica does not cut transparent pixels with the alpha test there): the additive pass
 * uses GL_SRC_ALPHA, GL_ONE (same result for opaque texels, transparent ones add nothing), overlay textures have black
 * RGB in transparent pixels (tools/ClearTransparentRgb.java), and the lightmap under a shaderpack is capped by
 * BetweenlandsShaderTweaks.glowLightmap() like the Betweenlands' own glowing models.
 * Usage in RendererLivingEntity: shouldRenderPass(pass 0) binds the texture and returns begin(),
 * func_82408_c calls additive(), shouldRenderPass(pass 1) calls end().
 */
@SideOnly(Side.CLIENT)
public final class GlowOverlay {

    private GlowOverlay() {
    }

    /** Colour and alpha of the overlay (1.12 LayerOverlay setColor / setAlpha); renderers reset it to 1 after end(). */
    public static float tintR = 1, tintG = 1, tintB = 1, tintA = 1;

    public static void tint(float r, float g, float b, float a) {
        tintR = r;
        tintG = g;
        tintB = b;
        tintA = a;
    }

    /** @return 17: draw the pass model, call func_82408_c, draw it again. */
    public static int begin(Entity entity) {
        GL11.glPolygonOffset(-0.01F, -3.0F);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(false);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(tintR, tintG, tintB, tintA);
        float light = BetweenlandsShaderTweaks.glowLightmap();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light, light); // setLightmapTextureCoords
        GL11.glDisable(GL11.GL_LIGHTING);
        return 17;
    }

    public static void additive(Entity entity) {
        GL11.glDepthMask(entity == null || !entity.isInvisible()); // isInvisible
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glColor4f(tintR, tintG, tintB, tintA);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
    }

    public static void end(Entity entity, float partialTicks) {
        int light = entity.getBrightnessForRender(partialTicks); // getBrightnessForRender
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) (light % 65536), (float) (light / 65536));
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPolygonOffset(0.0F, 0.0F);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
    }
}
