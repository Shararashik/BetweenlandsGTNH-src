package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.client.model.chiromaw.ModelChiromawTame;
import wod.blbackport.entity.EntityChiromawTame;

/** 1.12 RenderChiromawTame: flapping bob in flight, glow layer (chiromaw_glow, or the lightning glow for the lightning one). */
@SideOnly(Side.CLIENT)
public class RenderChiromawTame extends RenderLiving {
    private static final ResourceLocation TEXTURE = new ResourceLocation("wodblbackport:textures/entity/chiromaw_tame.png");
    private static final ResourceLocation TEXTURE_LIGHTNING = new ResourceLocation("wodblbackport:textures/entity/chiromaw_tame_lightning.png");
    private static final ResourceLocation GLOW = new ResourceLocation("wodblbackport:textures/entity/chiromaw_glow.png");
    private static final ResourceLocation GLOW_LIGHTNING = new ResourceLocation("wodblbackport:textures/entity/chiromaw_tame_lightning_glow.png");

    public RenderChiromawTame() {
        super(new ModelChiromawTame(), 0.5F);
        this.setRenderPassModel(this.mainModel); // setRenderPassModel: the same model for the glow
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) { // preRenderCallback
        EntityChiromawTame c = (EntityChiromawTame) e;
        if (!c.isSitting() && !c.isRiding()) {
            float flap = MathHelper.sin((c.ticksExisted + pt) * 0.5F) * 0.6F;
            GL11.glTranslatef(0.0F, -flap * 0.5F, 0.0F);
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float pt) { // shouldRenderPass
        if (pass == 0) {
            this.bindTexture(((EntityChiromawTame) entity).getElectricBoogaloo() ? GLOW_LIGHTNING : GLOW);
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
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float pt) { return -1; } // inheritRenderPass

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityChiromawTame) e).getElectricBoogaloo() ? TEXTURE_LIGHTNING : TEXTURE;
    }
}
