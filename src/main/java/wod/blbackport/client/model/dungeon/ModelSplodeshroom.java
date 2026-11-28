package wod.blbackport.client.model.dungeon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import wod.blbackport.entity.dungeon.EntitySplodeshroom;

/** 1.12 ModelSplodeshroom: the cap swells and shakes before it bursts; nothing is drawn once it has burst. */
@SideOnly(Side.CLIENT)
public class ModelSplodeshroom extends ModelBase {

    ModelRenderer stem1, hat_main, stem2, hat_right, hat_mid_front, hat_left, hat_mid_back;

    public ModelSplodeshroom() {
        this.textureWidth = 64;
        this.textureHeight = 32;
        hat_main = new ModelRenderer(this, 26, 0);
        hat_main.setRotationPoint(0.0F, 13.2F, 0.0F);
        hat_main.addBox(-4.0F, 0.0F, -3.5F, 7, 8, 7, 0.0F);
        hat_mid_front = new ModelRenderer(this, 15, 22);
        hat_mid_front.setRotationPoint(0.0F, -3.0F, 0.0F);
        hat_mid_front.addBox(-1.0F, -1.0F, -2.5F, 1, 4, 2, 0.0F);
        hat_right = new ModelRenderer(this, 22, 19);
        hat_right.setRotationPoint(0.0F, -3.0F, 0.0F);
        hat_right.addBox(-3.0F, -1.0F, -2.5F, 2, 4, 5, 0.0F);
        stem1 = new ModelRenderer(this, 13, 0);
        stem1.setRotationPoint(0.0F, 24.0F, 0.0F);
        stem1.addBox(-1.5F, -4.0F, -1.5F, 3, 5, 3, 0.0F);
        stem1.rotateAngleZ = -0.13665927946567535F;
        stem2 = new ModelRenderer(this, 0, 0);
        stem2.setRotationPoint(-1.5F, -4.0F, 0.0F);
        stem2.addBox(0.0F, -10.0F, -1.5F, 3, 10, 3, 0.0F);
        stem2.rotateAngleZ = 0.136659280431156F;
        hat_left = new ModelRenderer(this, 0, 19);
        hat_left.setRotationPoint(0.0F, -3.0F, 0.0F);
        hat_left.addBox(0.0F, -1.0F, -2.5F, 2, 4, 5, 0.0F);
        hat_mid_back = new ModelRenderer(this, 37, 22);
        hat_mid_back.setRotationPoint(0.0F, -3.0F, 0.0F);
        hat_mid_back.addBox(-1.0F, -1.0F, 0.5F, 1, 4, 2, 0.0F);
        stem1.addChild(stem2);
        hat_main.addChild(hat_mid_front);
        hat_main.addChild(hat_right);
        hat_main.addChild(hat_left);
        hat_main.addChild(hat_mid_back);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAngle, float ticks, float yaw, float pitch, float scale) {
        EntitySplodeshroom s = (EntitySplodeshroom) entity;
        if (s.getHasExploded()) return;
        float swell = s.getSwellCount() * 0.02F;
        java.util.Random r = s.worldObj.rand;
        float shake = (r.nextFloat() - r.nextFloat() * 0.5F) * swell;
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(true);
        stem1.render(scale);
        GL11.glPushMatrix();
        GL11.glRotatef(shake * 10F, 1F, 1F, 1F);
        GL11.glTranslatef(0F, -swell * 0.25F, 0F);
        GL11.glScalef(1F + swell, 1F + swell * 0.25F, 1F + swell);
        hat_main.render(scale);
        GL11.glPopMatrix();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }
}
