package wod.blbackport.client.model.chiromaw;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;
import thebetweenlands.client.model.MowzieModelRenderer;
import wod.blbackport.client.model.MowzieModelBaseBL;
import wod.blbackport.entity.EntityChiromawHatchling;
import wod.blbackport.entity.EntityChiromawTame;



@SideOnly(Side.CLIENT)
public class ModelChiromawEgg extends ModelBase {
    ModelRenderer egg_base;
    ModelRenderer egg1;
    ModelRenderer egg2;
    ModelRenderer egg3;

    public ModelChiromawEgg() {
        this.textureWidth = 64;
        this.textureHeight = 64;
        egg1 = new ModelRenderer(this, 0, 13);
        egg1.setRotationPoint(0.0F, -2.0F, 0.0F);
        egg1.addBox(-6.0F, -8.0F, -6.0F, 12, 8, 12, 0.0F);
        egg_base = new ModelRenderer(this, 0, 0);
        egg_base.setRotationPoint(0.0F, 24.0F, 0.0F);
        egg_base.addBox(-5.0F, -2.0F, -5.0F, 10, 2, 10, 0.0F);
        egg3 = new ModelRenderer(this, 0, 49);
        egg3.setRotationPoint(0.0F, -4.0F, 0.0F);
        egg3.addBox(-3.0F, -2.0F, -3.0F, 6, 2, 6, 0.0F);
        egg2 = new ModelRenderer(this, 0, 34);
        egg2.setRotationPoint(0.0F, -8.0F, 0.0F);
        egg2.addBox(-5.0F, -4.0F, -5.0F, 10, 4, 10, 0.0F);
        egg_base.addChild(egg1);
        egg2.addChild(egg3);
        egg1.addChild(egg2);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAngle, float entityTickTime, float rotationYaw, float rotationPitch, float scale) {
    	egg_base.render(scale);
    }

	public void renderEgg(EntityChiromawHatchling entity, float partialTicks, float scale) {
		EntityChiromawHatchling chiromaw = (EntityChiromawHatchling) entity;
		float flap = MathHelper.sin((chiromaw.hatchAnimation + partialTicks) * 0.125F) * 0.03125F * 1F / 60F * chiromaw.getHatchTick();
		if(chiromaw.getHatchTick() < 1)
			flap = 0F;
		GL11.glPushMatrix();
		GL11.glScalef(1F + flap, 1F - flap, 1F + flap);
		GL11.glTranslatef(0F, 0F + flap * 2F, 0F);
        egg_base.render(scale);
        GL11.glPopMatrix();
	}

    public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.rotateAngleX = x;
        modelRenderer.rotateAngleY = y;
        modelRenderer.rotateAngleZ = z;
    }
}
