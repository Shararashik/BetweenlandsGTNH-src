package wod.blbackport.client.model.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Port of the 3.9.6 ModelValoniteShield (decompiled; same SRG names as 1.7.10). */
@SideOnly(Side.CLIENT)
public class ModelValoniteShield extends ModelBase {

   public ModelRenderer handle;
   public ModelRenderer shield_main;
   public ModelRenderer shieldpiece1;
   public ModelRenderer shieldpiece5;
   public ModelRenderer shieldpiece10;
   public ModelRenderer midpiece1;
   public ModelRenderer shieldpiece2;
   public ModelRenderer shieldpiece7;
   public ModelRenderer shieldpiece3;
   public ModelRenderer shieldpiece8;
   public ModelRenderer shieldpiece6;
   public ModelRenderer shieldpiece11;
   public ModelRenderer midpiece2;
   public ModelRenderer midpiece3;


   public ModelValoniteShield() {
      this.textureWidth = 128; // the 1.12 texture size (ModelFromModelBase divides UVs by it; 1.7.10 by these fields)
      this.textureHeight = 128;
      this.shieldpiece5 = new ModelRenderer(this, 17, 16);
      this.shieldpiece5.setRotationPoint(3.0F, -3.0F, -2.0F);
      this.shieldpiece5.addBox(0.0F, 0.0F, 0.0F, 3, 15, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece5, 0.0F, -0.13665928F, 0.0F);
      this.shieldpiece2 = new ModelRenderer(this, 36, 0);
      this.shieldpiece2.setRotationPoint(3.0F, -2.0F, -2.0F);
      this.shieldpiece2.addBox(0.0F, -2.0F, 0.0F, 3, 4, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece2, 0.0F, -0.13665928F, 0.0F);
      this.shieldpiece1 = new ModelRenderer(this, 19, 0);
      this.shieldpiece1.setRotationPoint(0.0F, -3.0F, 0.0F);
      this.shieldpiece1.addBox(-3.0F, -4.0F, -2.0F, 6, 4, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece1, -0.22759093F, 0.0F, 0.0F);
      this.shieldpiece3 = new ModelRenderer(this, 47, 0);
      this.shieldpiece3.setRotationPoint(3.0F, 0.0F, 0.0F);
      this.shieldpiece3.addBox(0.0F, -3.0F, 0.0F, 3, 5, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece3, 0.0F, -0.13665928F, 0.0F);
      this.midpiece3 = new ModelRenderer(this, 21, 42);
      this.midpiece3.setRotationPoint(-3.0F, 0.0F, -1.0F);
      this.midpiece3.addBox(-7.0F, 0.0F, 0.0F, 7, 2, 4, 0.0F);
      this.setRotateAngle(this.midpiece3, 0.0F, 0.31869712F, 0.0F);
      this.shieldpiece10 = new ModelRenderer(this, 39, 16);
      this.shieldpiece10.setRotationPoint(-3.0F, -3.0F, -2.0F);
      this.shieldpiece10.addBox(-3.0F, 0.0F, 0.0F, 3, 16, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece10, 0.0F, 0.13665928F, 0.0F);
      this.shieldpiece8 = new ModelRenderer(this, 47, 8);
      this.shieldpiece8.setRotationPoint(-3.0F, 0.0F, 0.0F);
      this.shieldpiece8.addBox(-3.0F, -3.0F, 0.0F, 3, 5, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece8, 0.0F, 0.13665928F, 0.0F);
      this.midpiece1 = new ModelRenderer(this, 0, 35);
      this.midpiece1.setRotationPoint(0.0F, -4.0F, -2.0F);
      this.midpiece1.addBox(-3.0F, 0.0F, -1.0F, 6, 5, 4, 0.0F);
      this.setRotateAngle(this.midpiece1, -0.091106184F, 0.0F, 0.0F);
      this.shield_main = new ModelRenderer(this, 0, 16);
      this.shield_main.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.shield_main.addBox(-3.0F, -3.0F, -2.0F, 6, 14, 2, 0.0F);
      this.setRotateAngle(this.shield_main, 0.091106184F, 0.0F, 0.0F);
      this.shieldpiece6 = new ModelRenderer(this, 28, 16);
      this.shieldpiece6.setRotationPoint(3.0F, 0.0F, 0.0F);
      this.shieldpiece6.addBox(0.0F, 0.0F, 0.0F, 3, 7, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece6, 0.0F, -0.13665928F, 0.0F);
      this.shieldpiece7 = new ModelRenderer(this, 36, 8);
      this.shieldpiece7.setRotationPoint(-3.0F, -2.0F, -2.0F);
      this.shieldpiece7.addBox(-3.0F, -2.0F, 0.0F, 3, 4, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece7, 0.0F, 0.13665928F, 0.0F);
      this.handle = new ModelRenderer(this, 0, 0);
      this.handle.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.handle.addBox(-1.0F, -3.0F, -2.0F, 2, 6, 6, 0.0F);
      this.shieldpiece11 = new ModelRenderer(this, 50, 16);
      this.shieldpiece11.setRotationPoint(-3.0F, 0.0F, 0.0F);
      this.shieldpiece11.addBox(-3.0F, 0.0F, 0.0F, 3, 9, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece11, 0.0F, 0.13665928F, 0.0F);
      this.midpiece2 = new ModelRenderer(this, 21, 35);
      this.midpiece2.setRotationPoint(3.0F, 0.0F, -1.0F);
      this.midpiece2.addBox(0.0F, 0.0F, 0.0F, 7, 2, 4, 0.0F);
      this.setRotateAngle(this.midpiece2, 0.0F, -0.31869712F, 0.0F);
      this.shield_main.addChild(this.shieldpiece5);
      this.shieldpiece1.addChild(this.shieldpiece2);
      this.shield_main.addChild(this.shieldpiece1);
      this.shieldpiece2.addChild(this.shieldpiece3);
      this.midpiece1.addChild(this.midpiece3);
      this.shield_main.addChild(this.shieldpiece10);
      this.shieldpiece7.addChild(this.shieldpiece8);
      this.shield_main.addChild(this.midpiece1);
      this.shieldpiece5.addChild(this.shieldpiece6);
      this.shieldpiece1.addChild(this.shieldpiece7);
      this.shieldpiece10.addChild(this.shieldpiece11);
      this.midpiece1.addChild(this.midpiece2);
   }

   public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.shield_main.render(f5);
      this.handle.render(f5);
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
