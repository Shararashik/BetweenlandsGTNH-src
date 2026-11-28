package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelEmberlingShaman;

/**
 * Port of RenderEmberlingShaman: emberling.png plus the glowing overlay emberling_glow.png
 * (1.12 LayerOverlay with setGlow(true), see GlowOverlay).
 */
@SideOnly(Side.CLIENT)
public class RenderEmberlingShaman extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/emberling.png");
    public static final ResourceLocation GLOW = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/emberling_glow.png");

    public RenderEmberlingShaman() {
        super(new ModelEmberlingShaman(), 0.5F);
        this.setRenderPassModel(new ModelEmberlingShaman()); // setRenderPassModel
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTicks) { // shouldRenderPass
        if (pass == 0) {
            this.bindTexture(GLOW); // bindTexture
            return GlowOverlay.begin(entity);
        }
        if (pass == 1) GlowOverlay.end(entity, partialTicks);
        return -1;
    }

    @Override
    protected void func_82408_c(EntityLivingBase entity, int pass, float partialTicks) { // second draw of the pass
        GlowOverlay.additive(entity);
    }

    /** The red hurt/death tint skips the overlay, as in 1.12 (LayerOverlay.shouldCombineTextures = false). */
    @Override
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float partialTicks) { // inheritRenderPass
        return -1;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { // getEntityTexture
        return TEXTURE;
    }
}
