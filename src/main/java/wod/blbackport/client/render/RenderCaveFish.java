package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelCaveFish;
import wod.blbackport.entity.EntityCaveFish;

/**
 * Port of RenderCaveFish (1.12): followers at half size, raised 0.5 and pitched, blended; the leader glows
 * (cave_fish_leader_glow, 1.12 LayerOverlay with glow only for leaders, see GlowOverlay).
 */
@SideOnly(Side.CLIENT)
public class RenderCaveFish extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/cave_fish.png");
    public static final ResourceLocation GLOW = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/cave_fish_leader_glow.png");

    public RenderCaveFish() {
        super(new ModelCaveFish(), 0.5F);
        this.setRenderPassModel(new ModelCaveFish()); // setRenderPassModel
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partialTicks) { // preRenderCallback
        if (!((EntityCaveFish) e).isLeader()) GL11.glScalef(0.5F, 0.5F, 0.5F);
        GL11.glTranslatef(0.0F, 0.5F, 0.0F);
        float pitch = e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partialTicks;
        GL11.glRotatef(pitch, 1.0F, 0.0F, 0.0F);
    }

    @Override
    protected void renderModel(EntityLivingBase e, float f, float f1, float f2, float f3, float f4, float f5) { // renderModel
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        super.renderModel(e, f, f1, f2, f3, f4, f5);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTicks) { // shouldRenderPass
        if (!((EntityCaveFish) entity).isLeader()) return -1;
        if (pass == 0) {
            this.bindTexture(GLOW);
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
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float partialTicks) { // inheritRenderPass
        return -1;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
