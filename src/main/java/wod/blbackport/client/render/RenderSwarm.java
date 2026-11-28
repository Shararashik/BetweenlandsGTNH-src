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
import wod.blbackport.client.model.ModelSwarm;
import wod.blbackport.entity.EntitySwarm;

/**
 * Port of RenderSwarm (1.12): no body rotation, no shadow, no death tilt; 1..4 small bugs (round(size x 4)) hovering
 * in a ring around the swarm, turned to its yaw, drawn with alpha blending at 0.4 scale.
 */
@SideOnly(Side.CLIENT)
public class RenderSwarm extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/swarm.png");
    private float partialTicks;

    public RenderSwarm() {
        super(new ModelSwarm(), 0.0F);
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        this.partialTicks = pt;
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase e) { // getDeathMaxRotation
        return 0;
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float pt) { // rotateCorpse: no
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) { // renderModel
        EntitySwarm entity = (EntitySwarm) e;
        if (entity.isInvisible()) return; // isInvisible
        this.bindEntityTexture(entity); // bindEntityTexture
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glPushMatrix();
        GL11.glScalef(0.4f, 0.4f, 0.4f);
        int count = Math.round(entity.getSwarmSize() * 4);
        float offset = (float) Math.abs(Math.sin(ageInTicks * 0.01f) * 0.05f) + 0.15f;
        float radius = count == 1 ? 0 : (count / 4.0f * 0.45f + 0.2f);
        float entityYaw = entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * this.partialTicks;
        float move = Math.max((1 - limbSwingAmount / 0.3f), 0);
        for (int i = 0; i < count; i++) {
            float time = ageInTicks;
            float ox = MathHelper.cos(i / 4.0f * (float) Math.PI * 2) * radius + MathHelper.sin(time * 0.1f * (1 + i / 4.0f * 0.3f) + i * 0.34f) * offset;
            float oy = i / 4.0f * 0.5f + 1.5f + MathHelper.sin(time * 0.2f * (1 + i / 4.0f * 0.2f) + i * 1.5f) * offset;
            float oz = MathHelper.sin(i / 4.0f * (float) Math.PI * 2) * radius + MathHelper.sin(time * 0.05f * (1 + i / 4.0f * 0.5f) - i * 2.4f) * offset;
            GL11.glPushMatrix();
            GL11.glTranslatef(ox, oy, oz);
            GL11.glRotatef(entityYaw + 180, 0, 1, 0);
            GL11.glTranslatef(0, 0, (1 - move) * 0.5f);
            this.mainModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale); // mainModel.render
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
        GL11.glDisable(GL11.GL_BLEND);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
