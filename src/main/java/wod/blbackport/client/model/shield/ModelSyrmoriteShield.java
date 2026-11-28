package wod.blbackport.client.model.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Port of the 3.9.6 ModelSyrmoriteShield (decompiled; same SRG names as 1.7.10). */
@SideOnly(Side.CLIENT)
public class ModelSyrmoriteShield extends ModelBase {

   public ModelRenderer handle1;
   public ModelRenderer handle2;
   public ModelRenderer shield_main;
   public ModelRenderer shieldplate1;
   public ModelRenderer rimplate1;
   public ModelRenderer rimplate2;
   public ModelRenderer midrim1;
   public ModelRenderer rimplate3;
   public ModelRenderer rimplate4;
   public ModelRenderer midrim2;
   public ModelRenderer midrim3;


   public ModelSyrmoriteShield() {
      this.textureWidth = 128; // the 1.12 texture size (ModelFromModelBase divides UVs by it; 1.7.10 by these fields)
      this.textureHeight = 128;
      this.shieldplate1 = new ModelRenderer(this, 21, 14);
      this.shieldplate1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.shieldplate1.addBox(-4.0F, -14.0F, -2.0F, 8, 14, 2, 0.0F);
      this.setRotateAngle(this.shieldplate1, -0.091106184F, 0.0F, 0.0F);
      this.rimplate2 = new ModelRenderer(this, 11, 31);
      this.rimplate2.setRotationPoint(-4.0F, 0.0F, -2.0F);
      this.rimplate2.addBox(-3.0F, 0.0F, 0.0F, 3, 15, 2, 0.0F);
      this.setRotateAngle(this.rimplate2, 0.0F, 0.27314404F, 0.0F);
      this.handle1 = new ModelRenderer(this, 0, 0);
      this.handle1.setRotationPoint(-3.0F, 0.0F, 0.0F);
      this.handle1.addBox(-1.0F, -3.0F, -2.0F, 2, 6, 7, 0.0F);
      this.handle2 = new ModelRenderer(this, 19, 0);
      this.handle2.setRotationPoint(6.0F, 0.0F, 0.0F);
      this.handle2.addBox(-1.0F, -3.0F, -2.0F, 2, 6, 7, 0.0F);
      this.midrim1 = new ModelRenderer(this, 38, 0);
      this.midrim1.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.midrim1.addBox(-4.0F, -1.0F, -1.0F, 8, 2, 2, 0.0F);
      this.setRotateAngle(this.midrim1, -0.045553092F, 0.0F, 0.0F);
      this.midrim3 = new ModelRenderer(this, 55, 5);
      this.midrim3.setRotationPoint(-4.0F, 0.0F, -1.0F);
      this.midrim3.addBox(-4.0F, -1.0F, 0.0F, 4, 2, 4, 0.0F);
      this.setRotateAngle(this.midrim3, 0.0F, 0.31869712F, 0.0F);
      this.rimplate1 = new ModelRenderer(this, 0, 31);
      this.rimplate1.setRotationPoint(4.0F, 0.0F, -2.0F);
      this.rimplate1.addBox(0.0F, 0.0F, 0.0F, 3, 15, 2, 0.0F);
      this.setRotateAngle(this.rimplate1, 0.0F, -0.27314404F, 0.0F);
      this.rimplate4 = new ModelRenderer(this, 33, 31);
      this.rimplate4.setRotationPoint(-4.0F, 0.0F, -2.0F);
      this.rimplate4.addBox(-3.0F, -15.0F, 0.0F, 3, 15, 2, 0.0F);
      this.setRotateAngle(this.rimplate4, 0.0F, 0.27314404F, 0.0F);
      this.midrim2 = new ModelRenderer(this, 38, 5);
      this.midrim2.setRotationPoint(4.0F, 0.0F, -1.0F);
      this.midrim2.addBox(0.0F, -1.0F, 0.0F, 4, 2, 4, 0.0F);
      this.setRotateAngle(this.midrim2, 0.0F, -0.31869712F, 0.0F);
      this.shield_main = new ModelRenderer(this, 0, 14);
      this.shield_main.setRotationPoint(3.0F, 0.0F, -2.0F);
      this.shield_main.addBox(-4.0F, 0.0F, -2.0F, 8, 14, 2, 0.0F);
      this.setRotateAngle(this.shield_main, 0.045553092F, 0.0F, 0.0F);
      this.rimplate3 = new ModelRenderer(this, 22, 31);
      this.rimplate3.setRotationPoint(4.0F, 0.0F, -2.0F);
      this.rimplate3.addBox(0.0F, -15.0F, 0.0F, 3, 15, 2, 0.0F);
      this.setRotateAngle(this.rimplate3, 0.0F, -0.27314404F, 0.0F);
      this.shield_main.addChild(this.shieldplate1);
      this.shield_main.addChild(this.rimplate2);
      this.handle1.addChild(this.handle2);
      this.shield_main.addChild(this.midrim1);
      this.midrim1.addChild(this.midrim3);
      this.shield_main.addChild(this.rimplate1);
      this.shieldplate1.addChild(this.rimplate4);
      this.midrim1.addChild(this.midrim2);
      this.handle1.addChild(this.shield_main);
      this.shieldplate1.addChild(this.rimplate3);
   }

   public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.handle1.render(f5);
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
