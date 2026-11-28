package wod.blbackport.client.model;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Port of the 1.12 ModelJellyfish (static model; the renderer scales and tilts it). */
@SideOnly(Side.CLIENT)
public class ModelJellyfish extends ModelBase {

   ModelRenderer mesogloea_base;
   ModelRenderer mouth;
   ModelRenderer tentacles_front1a;
   ModelRenderer tentacles_left1a;
   ModelRenderer tentacles_right1a;
   ModelRenderer tentacles_back1a;
   ModelRenderer oral_arm_front1a;
   ModelRenderer oral_arm_left1a;
   ModelRenderer oral_arm_right1a;
   ModelRenderer oral_arm_back1a;
   ModelRenderer tentacles_front1b;
   ModelRenderer tentacles_front_1c;
   ModelRenderer tentacles_left1b;
   ModelRenderer tentacles_left1c;
   ModelRenderer tentacles_right1b;
   ModelRenderer tentacles_right1c;
   ModelRenderer tentacles_back1b;
   ModelRenderer tentacles_back1c;
   ModelRenderer main;


   public ModelJellyfish() {
      this.textureWidth = 32;
      this.textureHeight = 32;
      this.tentacles_right1a = new ModelRenderer(this, 21, -3);
      this.tentacles_right1a.setRotationPoint(-1.5F, 0.0F, 0.0F);
      this.tentacles_right1a.addBox(0.0F, 0.0F, -1.5F, 0, 4, 3, 0.0F);
      this.setRotateAngle(this.tentacles_right1a, 0.0F, 0.0F, 0.091106184F);
      this.tentacles_left1b = new ModelRenderer(this, 14, 17);
      this.tentacles_left1b.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_left1b.addBox(0.0F, 0.0F, -1.5F, 0, 4, 3, 0.0F);
      this.setRotateAngle(this.tentacles_left1b, 0.0F, 0.0F, 0.13665928F);
      this.oral_arm_right1a = new ModelRenderer(this, 7, 16);
      this.oral_arm_right1a.setRotationPoint(-1.0F, 2.0F, 0.0F);
      this.oral_arm_right1a.addBox(0.0F, 0.0F, -1.5F, 0, 5, 3, 0.0F);
      this.tentacles_left1a = new ModelRenderer(this, 14, 12);
      this.tentacles_left1a.setRotationPoint(1.5F, 0.0F, 0.0F);
      this.tentacles_left1a.addBox(0.0F, 0.0F, -1.5F, 0, 4, 3, 0.0F);
      this.setRotateAngle(this.tentacles_left1a, 0.0F, 0.0F, -0.091106184F);
      this.tentacles_left1c = new ModelRenderer(this, 14, 22);
      this.tentacles_left1c.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_left1c.addBox(0.0F, 0.0F, -1.5F, 0, 4, 3, 0.0F);
      this.setRotateAngle(this.tentacles_left1c, 0.0F, 0.0F, -0.091106184F);
      this.oral_arm_left1a = new ModelRenderer(this, 0, 22);
      this.oral_arm_left1a.setRotationPoint(1.0F, 2.0F, 0.0F);
      this.oral_arm_left1a.addBox(0.0F, 0.0F, -1.5F, 0, 5, 3, 0.0F);
      this.tentacles_front1a = new ModelRenderer(this, 14, 0);
      this.tentacles_front1a.setRotationPoint(0.0F, 0.0F, -1.5F);
      this.tentacles_front1a.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 0, 0.0F);
      this.setRotateAngle(this.tentacles_front1a, -0.091106184F, 0.0F, 0.0F);
      this.tentacles_right1c = new ModelRenderer(this, 21, 7);
      this.tentacles_right1c.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_right1c.addBox(0.0F, 0.0F, -1.5F, 0, 4, 3, 0.0F);
      this.setRotateAngle(this.tentacles_right1c, 0.0F, -0.0017453292F, 0.091106184F);
      this.oral_arm_front1a = new ModelRenderer(this, 0, 19);
      this.oral_arm_front1a.setRotationPoint(0.0F, 2.0F, -1.0F);
      this.oral_arm_front1a.addBox(-1.5F, 0.0F, 0.0F, 3, 5, 0, 0.0F);
      this.tentacles_back1a = new ModelRenderer(this, 21, 15);
      this.tentacles_back1a.setRotationPoint(0.0F, 0.0F, 1.5F);
      this.tentacles_back1a.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 0, 0.0F);
      this.setRotateAngle(this.tentacles_back1a, 0.091106184F, 0.0F, 0.0F);
      this.tentacles_front1b = new ModelRenderer(this, 14, 5);
      this.tentacles_front1b.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_front1b.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 0, 0.0F);
      this.setRotateAngle(this.tentacles_front1b, 0.13665928F, 0.0F, 0.0F);
      this.mesogloea_base = new ModelRenderer(this, 0, 0);
      this.mesogloea_base.setRotationPoint(0.0F, 12.0F, 0.0F);
      this.mesogloea_base.addBox(-1.5F, -10.0F, -1.5F, 3, 10, 3, 0.0F);
      this.tentacles_back1c = new ModelRenderer(this, 21, 25);
      this.tentacles_back1c.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_back1c.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 0, 0.0F);
      this.setRotateAngle(this.tentacles_back1c, 0.091106184F, 0.0F, 0.0F);
      this.oral_arm_back1a = new ModelRenderer(this, 7, 25);
      this.oral_arm_back1a.setRotationPoint(0.0F, 1.5F, 1.0F);
      this.oral_arm_back1a.addBox(-1.5F, 0.0F, 0.0F, 3, 5, 0, 0.0F);
      this.tentacles_back1b = new ModelRenderer(this, 21, 20);
      this.tentacles_back1b.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_back1b.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 0, 0.0F);
      this.setRotateAngle(this.tentacles_back1b, -0.13665928F, 0.0F, 0.0F);
      this.mouth = new ModelRenderer(this, 0, 14);
      this.mouth.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.mouth.addBox(-1.0F, 0.0F, -1.0F, 2, 2, 2, 0.0F);
      this.tentacles_right1b = new ModelRenderer(this, 21, 2);
      this.tentacles_right1b.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_right1b.addBox(0.0F, 0.0F, -1.5F, 0, 4, 3, 0.0F);
      this.setRotateAngle(this.tentacles_right1b, 0.0F, 0.0F, -0.13665928F);
      this.tentacles_front_1c = new ModelRenderer(this, 14, 10);
      this.tentacles_front_1c.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.tentacles_front_1c.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 0, 0.0F);
      this.setRotateAngle(this.tentacles_front_1c, -0.091106184F, 0.0F, 0.0F);
      this.mesogloea_base.addChild(this.tentacles_right1a);
      this.tentacles_left1a.addChild(this.tentacles_left1b);
      this.mouth.addChild(this.oral_arm_right1a);
      this.mesogloea_base.addChild(this.tentacles_left1a);
      this.tentacles_left1b.addChild(this.tentacles_left1c);
      this.mouth.addChild(this.oral_arm_left1a);
      this.mesogloea_base.addChild(this.tentacles_front1a);
      this.tentacles_right1b.addChild(this.tentacles_right1c);
      this.mouth.addChild(this.oral_arm_front1a);
      this.mesogloea_base.addChild(this.tentacles_back1a);
      this.tentacles_front1a.addChild(this.tentacles_front1b);
      this.tentacles_back1b.addChild(this.tentacles_back1c);
      this.mouth.addChild(this.oral_arm_back1a);
      this.tentacles_back1a.addChild(this.tentacles_back1b);
      this.mesogloea_base.addChild(this.mouth);
      this.tentacles_right1a.addChild(this.tentacles_right1b);
      this.tentacles_front1b.addChild(this.tentacles_front_1c);
      this.main = new ModelRenderer(this, 0, 0);
      this.main.setRotationPoint(0.0F, 16.0F, 0.0F);
      this.main.addChild(this.mesogloea_base);
   }

   public void setLivingAnimations(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTickTime) {
      float adjustedLimbSwingAmount = Math.min(limbSwingAmount, 0.2F);
      this.tentacles_left1a.rotateAngleZ = -0.18221237F + MathHelper.cos(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
      this.tentacles_right1a.rotateAngleZ = 0.18221237F - MathHelper.cos(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
      this.tentacles_front1a.rotateAngleX = -0.18221237F + MathHelper.cos(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
      this.tentacles_back1a.rotateAngleX = 0.18221237F - MathHelper.cos(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
      this.tentacles_left1b.rotateAngleZ = 0.13665928F + MathHelper.sin(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
      this.tentacles_right1b.rotateAngleZ = -0.13665928F - MathHelper.sin(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
      this.tentacles_front1b.rotateAngleX = 0.13665928F + MathHelper.sin(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
      this.tentacles_back1b.rotateAngleX = -0.13665928F - MathHelper.sin(limbSwing * 1.0F) * adjustedLimbSwingAmount * 1.0F;
   }

   public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
      this.main.render(scale);
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
