package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelSmollSludge;
import wod.blbackport.entity.EntitySmollSludge;

/**
 * Port of RenderSmollSludge / RenderSludge (1.12): no shadow; the translucent body is drawn twice without depth write
 * (back faces first, then front faces) and then once more into the depth buffer only; squish and the hide animation
 * (sinks 2.5 blocks when hiding) in preRenderCallback.
 */
@SideOnly(Side.CLIENT)
public class RenderSmollSludge extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/smoll_sludge.png");

    public RenderSmollSludge() {
        super(new ModelSmollSludge(), 0.0F);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) { // preRenderCallback
        EntitySmollSludge s = (EntitySmollSludge) e;
        float squish = s.getSquishFactor(pt) / 1.5F;
        float scale = 1.0F / (squish + 1.0F);
        GL11.glTranslatef(0, (1.0F - s.scale.getAnimationProgressSin(pt)) * 2.5F, 0);
        GL11.glScalef(scale, 1.0F / scale, scale);
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { // doRender
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glCullFace(GL11.GL_FRONT);
        super.doRender(e, x, y, z, yaw, pt);
        GL11.glCullFace(GL11.GL_BACK);
        super.doRender(e, x, y, z, yaw, pt);
        GL11.glDepthMask(true);
        GL11.glColorMask(false, false, false, false);
        super.doRender(e, x, y, z, yaw, pt);
        GL11.glColorMask(true, true, true, true);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
