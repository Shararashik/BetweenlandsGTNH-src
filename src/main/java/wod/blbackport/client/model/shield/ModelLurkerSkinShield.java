package wod.blbackport.client.model.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Port of the 3.9.6 ModelLurkerSkinShield (decompiled; same SRG names as 1.7.10). */
@SideOnly(Side.CLIENT)
public class ModelLurkerSkinShield extends ModelBase {

   public ModelRenderer handle;
   public ModelRenderer shield_main;
   public ModelRenderer plate1;
   public ModelRenderer plate3;
   public ModelRenderer beam_mid1;
   public ModelRenderer beam_left1;
   public ModelRenderer beam_right1;
   public ModelRenderer skin1;
   public ModelRenderer plate2;
   public ModelRenderer beam_mid2;
   public ModelRenderer beam_mid4;
   public ModelRenderer beam_mid3;
   public ModelRenderer beam_left2;
   public ModelRenderer beam_left5;
   public ModelRenderer beam_left3;
   public ModelRenderer beam_left4;
   public ModelRenderer beam_left6;
   public ModelRenderer beam_right2;
   public ModelRenderer beam_right5;
   public ModelRenderer beam_right3;
   public ModelRenderer beam_right4;
   public ModelRenderer beam_right6;
   public ModelRenderer skin2;


   public ModelLurkerSkinShield() {
      this(128);
   }

   /** texHeight 128 for the shield item texture, 64 for the raft entity texture (1.12 entity render, model sheet 128x64). */
   public ModelLurkerSkinShield(int texHeight) {
      this.textureWidth = 128; // the 1.12 texture size (ModelFromModelBase divides UVs by it; 1.7.10 by these fields)
      this.textureHeight = texHeight;
      this.beam_left5 = new ModelRenderer(this, 38, 39);
      this.beam_left5.setRotationPoint(0.0F, 10.0F, 0.0F);
      this.beam_left5.addBox(-1.0F, 0.0F, 0.0F, 2, 4, 2, 0.0F);
      this.setRotateAngle(this.beam_left5, 0.5009095F, 0.0F, 0.0F);
      this.beam_mid1 = new ModelRenderer(this, 29, 0);
      this.beam_mid1.setRotationPoint(0.0F, 0.09F, -4.0F);
      this.beam_mid1.addBox(-1.0F, 0.0F, 0.0F, 2, 11, 2, 0.0F);
      this.setRotateAngle(this.beam_mid1, 0.091106184F, 0.0F, 0.0F);
      this.beam_right3 = new ModelRenderer(this, 47, 26);
      this.beam_right3.setRotationPoint(0.0F, -10.0F, 0.0F);
      this.beam_right3.addBox(-0.99F, -4.0F, 0.0F, 2, 4, 2, 0.0F);
      this.setRotateAngle(this.beam_right3, -0.5009095F, 0.0F, 0.0F);
      this.skin2 = new ModelRenderer(this, 56, 11);
      this.skin2.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.skin2.addBox(-5.0F, -10.0F, 0.0F, 10, 10, 0, 0.0F);
      this.setRotateAngle(this.skin2, -0.27314404F, 0.0F, 0.0F);
      this.beam_right5 = new ModelRenderer(this, 47, 39);
      this.beam_right5.setRotationPoint(0.0F, 10.0F, 0.0F);
      this.beam_right5.addBox(-1.0F, 0.0F, 0.0F, 2, 4, 2, 0.0F);
      this.setRotateAngle(this.beam_right5, 0.5009095F, 0.0F, 0.0F);
      this.plate3 = new ModelRenderer(this, 0, 46);
      this.plate3.setRotationPoint(0.0F, 10.0F, -2.0F);
      this.plate3.addBox(-6.0F, 0.0F, 0.0F, 12, 3, 2, 0.0F);
      this.setRotateAngle(this.plate3, 0.5009095F, 0.0F, 0.0F);
      this.beam_right1 = new ModelRenderer(this, 47, 0);
      this.beam_right1.setRotationPoint(-6.0F, 0.0F, -3.5F);
      this.beam_right1.addBox(-0.99F, 0.0F, 0.0F, 2, 10, 2, 0.0F);
      this.setRotateAngle(this.beam_right1, 0.091106184F, 0.0F, 0.0F);
      this.handle = new ModelRenderer(this, 0, 0);
      this.handle.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.handle.addBox(-1.0F, -3.0F, -2.0F, 2, 6, 7, 0.0F);
      this.shield_main = new ModelRenderer(this, 0, 14);
      this.shield_main.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.shield_main.addBox(-6.0F, 0.0F, -2.0F, 12, 10, 2, 0.0F);
      this.setRotateAngle(this.shield_main, 0.045553092F, 0.0F, 0.0F);
      this.beam_right4 = new ModelRenderer(this, 47, 33);
      this.beam_right4.setRotationPoint(-1.0F, -4.0F, 1.0F);
      this.beam_right4.addBox(0.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
      this.setRotateAngle(this.beam_right4, 0.0F, 0.0F, 0.5462881F);
      this.plate1 = new ModelRenderer(this, 0, 27);
      this.plate1.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.plate1.addBox(-6.0F, -10.0F, 0.0F, 12, 10, 2, 0.0F);
      this.setRotateAngle(this.plate1, -0.091106184F, 0.0F, 0.0F);
      this.beam_left1 = new ModelRenderer(this, 38, 0);
      this.beam_left1.setRotationPoint(6.0F, 0.0F, -3.5F);
      this.beam_left1.addBox(-1.01F, 0.0F, 0.0F, 2, 10, 2, 0.0F);
      this.setRotateAngle(this.beam_left1, 0.091106184F, 0.0F, 0.0F);
      this.beam_mid3 = new ModelRenderer(this, 29, 28);
      this.beam_mid3.setRotationPoint(0.0F, -11.0F, 0.0F);
      this.beam_mid3.addBox(-1.0F, -5.0F, 0.0F, 2, 5, 2, 0.0F);
      this.setRotateAngle(this.beam_mid3, -0.5009095F, 0.0F, 0.0F);
      this.beam_mid2 = new ModelRenderer(this, 29, 14);
      this.beam_mid2.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.beam_mid2.addBox(-1.01F, -11.0F, 0.0F, 2, 11, 2, 0.0F);
      this.setRotateAngle(this.beam_mid2, -0.27314404F, 0.0F, 0.0F);
      this.plate2 = new ModelRenderer(this, 0, 40);
      this.plate2.setRotationPoint(0.0F, -10.0F, 0.0F);
      this.plate2.addBox(-6.0F, -3.0F, 0.0F, 12, 3, 2, 0.0F);
      this.setRotateAngle(this.plate2, -0.5009095F, 0.0F, 0.0F);
      this.beam_mid4 = new ModelRenderer(this, 29, 36);
      this.beam_mid4.setRotationPoint(0.0F, 11.0F, 0.0F);
      this.beam_mid4.addBox(-1.01F, 0.0F, 0.0F, 2, 4, 2, 0.0F);
      this.setRotateAngle(this.beam_mid4, 0.5009095F, 0.0F, 0.0F);
      this.beam_left3 = new ModelRenderer(this, 38, 26);
      this.beam_left3.setRotationPoint(0.0F, -10.0F, 0.0F);
      this.beam_left3.addBox(-1.01F, -4.0F, 0.0F, 2, 4, 2, 0.0F);
      this.setRotateAngle(this.beam_left3, -0.5009095F, 0.0F, 0.0F);
      this.beam_left2 = new ModelRenderer(this, 38, 13);
      this.beam_left2.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.beam_left2.addBox(-1.0F, -10.0F, 0.0F, 2, 10, 2, 0.0F);
      this.setRotateAngle(this.beam_left2, -0.27314404F, 0.0F, 0.0F);
      this.beam_right6 = new ModelRenderer(this, 47, 46);
      this.beam_right6.setRotationPoint(-1.0F, 4.0F, 1.0F);
      this.beam_right6.addBox(0.0F, 0.0F, -1.0F, 2, 3, 2, 0.0F);
      this.setRotateAngle(this.beam_right6, 0.0F, 0.0F, -0.5462881F);
      this.beam_left4 = new ModelRenderer(this, 38, 33);
      this.beam_left4.setRotationPoint(1.0F, -4.0F, 1.0F);
      this.beam_left4.addBox(-2.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
      this.setRotateAngle(this.beam_left4, 0.0F, 0.0F, -0.5462881F);
      this.beam_right2 = new ModelRenderer(this, 47, 13);
      this.beam_right2.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.beam_right2.addBox(-1.0F, -10.0F, 0.0F, 2, 10, 2, 0.0F);
      this.setRotateAngle(this.beam_right2, -0.27314404F, 0.0F, 0.0F);
      this.beam_left6 = new ModelRenderer(this, 38, 46);
      this.beam_left6.setRotationPoint(1.0F, 4.0F, 1.0F);
      this.beam_left6.addBox(-2.0F, 0.0F, -1.0F, 2, 3, 2, 0.0F);
      this.setRotateAngle(this.beam_left6, 0.0F, 0.0F, 0.5462881F);
      this.skin1 = new ModelRenderer(this, 56, 0);
      this.skin1.setRotationPoint(0.0F, 0.0F, -3.5F);
      this.skin1.addBox(-5.0F, 0.0F, 0.0F, 10, 10, 0, 0.0F);
      this.setRotateAngle(this.skin1, 0.091106184F, 0.0F, 0.0F);
      this.beam_left1.addChild(this.beam_left5);
      this.shield_main.addChild(this.beam_mid1);
      this.beam_right2.addChild(this.beam_right3);
      this.skin1.addChild(this.skin2);
      this.beam_right1.addChild(this.beam_right5);
      this.shield_main.addChild(this.plate3);
      this.shield_main.addChild(this.beam_right1);
      this.handle.addChild(this.shield_main);
      this.beam_right3.addChild(this.beam_right4);
      this.shield_main.addChild(this.plate1);
      this.shield_main.addChild(this.beam_left1);
      this.beam_mid2.addChild(this.beam_mid3);
      this.beam_mid1.addChild(this.beam_mid2);
      this.plate1.addChild(this.plate2);
      this.beam_mid1.addChild(this.beam_mid4);
      this.beam_left2.addChild(this.beam_left3);
      this.beam_left1.addChild(this.beam_left2);
      this.beam_right5.addChild(this.beam_right6);
      this.beam_left3.addChild(this.beam_left4);
      this.beam_right1.addChild(this.beam_right2);
      this.beam_left5.addChild(this.beam_left6);
      this.shield_main.addChild(this.skin1);
   }

   public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.handle.render(f5);
   }

   public void renderAsRaft(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      GL11.glPushMatrix();
      GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
      this.shield_main.render(f5);
      GL11.glPopMatrix();
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
