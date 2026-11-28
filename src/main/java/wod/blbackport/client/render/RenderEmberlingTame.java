package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelEmberlingWild;
import wod.blbackport.entity.EntityEmberlingTame;

/** 0.137: 1.12 RenderEmberling: the sleeping texture while sitting, the glow layer only when awake. */
@SideOnly(Side.CLIENT)
public class RenderEmberlingTame extends RenderLiving {

    private static final ResourceLocation SLEEPING = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/emberling_sleeping.png");

    public RenderEmberlingTame() {
        super(new ModelEmberlingWild(), 0.5F);
        this.setRenderPassModel(new ModelEmberlingWild());
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTicks) {
        if (((EntityEmberlingTame) entity).isSitting()) return -1; // asleep: no glow
        if (pass == 0) {
            this.bindTexture(RenderEmberlingWild.GLOW);
            return GlowOverlay.begin(entity);
        }
        if (pass == 1) GlowOverlay.end(entity, partialTicks);
        return -1;
    }

    @Override
    protected void func_82408_c(EntityLivingBase entity, int pass, float partialTicks) {
        GlowOverlay.additive(entity);
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float partialTicks) { return -1; }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityEmberlingTame) entity).isSitting() ? SLEEPING : RenderEmberlingWild.TEXTURE;
    }
}
