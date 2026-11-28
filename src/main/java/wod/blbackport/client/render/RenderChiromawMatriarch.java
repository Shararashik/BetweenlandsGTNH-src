package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelChiromawMatriarch;
import wod.blbackport.entity.EntityChiromawMatriarch;

/**
 * Port of RenderChiromawMatriarch (1.12): scale 1.5, wing-flap bob and 20 degrees forward tilt while flying (blended out
 * by the landing, nesting and spinning timers), the spin while firing barbs, and the glowing overlay
 * chiromaw_matriarch_glow.png (LayerOverlay setGlow, see GlowOverlay).
 */
@SideOnly(Side.CLIENT)
public class RenderChiromawMatriarch extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw_matriarch.png");
    public static final ResourceLocation GLOW = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw_matriarch_glow.png");

    public RenderChiromawMatriarch() {
        super(new ModelChiromawMatriarch(), 1.5F);
        this.setRenderPassModel(this.mainModel); // the overlay pass uses the same, already animated model
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) { // preRenderCallback
        EntityChiromawMatriarch c = (EntityChiromawMatriarch) e;
        GL11.glScalef(1.5F, 1.5F, 1.5F);
        float flying = Math.max(0, 1.0F - c.landingTimer.getAnimationProgressSmooth(pt) - c.nestingTimer.getAnimationProgressSmooth(pt)
                - c.spinningTimer.getAnimationProgressSmooth(pt));
        float flap = MathHelper.sin((c.ticksExisted + pt) * 0.5F) * 0.6F;
        GL11.glTranslatef(0.0F, -flap * 0.5F * flying, 0.0F);
        GL11.glRotatef(20F * flying, 1F, 0F, 0F);
        if (c.getIsSpinning()) {
            GL11.glRotatef(c.previousSpinAngle + (c.spinAngle - c.previousSpinAngle) * pt, 0F, 1F, 0F);
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float pt) { // shouldRenderPass
        if (pass == 0) {
            this.bindTexture(GLOW);
            return GlowOverlay.begin(entity);
        }
        if (pass == 1) GlowOverlay.end(entity, pt);
        return -1;
    }

    @Override
    protected void func_82408_c(EntityLivingBase entity, int pass, float pt) {
        GlowOverlay.additive(entity);
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float pt) { // inheritRenderPass
        return -1;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
