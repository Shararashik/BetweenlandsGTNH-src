package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelSludgeWallJet;

/** 1.12 RenderTriggeredSludgeWallJet: the turret model turned by its yaw, with the glowing overlay sludge_wall_jet_glow. */
@SideOnly(Side.CLIENT)
public class RenderTriggeredSludgeWallJet extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/sludge_wall_jet.png");
    private static final ResourceLocation GLOW = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/sludge_wall_jet_glow.png");

    public RenderTriggeredSludgeWallJet() {
        super(new ModelSludgeWallJet(), 0.5F);
        this.setRenderPassModel(new ModelSludgeWallJet()); // setRenderPassModel
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float pt) { // rotateCorpse
        GL11.glRotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float pt) {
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
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float pt) {
        return -1;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
