package wod.blbackport.client.model.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Port of the 3.9.6 ModelBoneShield (decompiled; same SRG names as 1.7.10). */
@SideOnly(Side.CLIENT)
public class ModelBoneShield extends ModelBase {

   public ModelRenderer handle;
   public ModelRenderer shield_main;
   public ModelRenderer bone1;
   public ModelRenderer bone4;
   public ModelRenderer midrope1;
   public ModelRenderer midrope4;
   public ModelRenderer shoulderblade1;
   public ModelRenderer shoulderblade3;
   public ModelRenderer bone2;
   public ModelRenderer bone3;
   public ModelRenderer bone5;
   public ModelRenderer bone6;
   public ModelRenderer midrope2;
   public ModelRenderer midrope3;
   public ModelRenderer midrope5;
   public ModelRenderer midrope6;
   public ModelRenderer shoulderblade2;
   public ModelRenderer shoulderblade4;


   public ModelBoneShield() {
      this.textureWidth = 128; // the 1.12 texture size (ModelFromModelBase divides UVs by it; 1.7.10 by these fields)
      this.textureHeight = 128;
      this.midrope3 = new ModelRenderer(this, 36, 0);
      this.midrope3.setRotationPoint(-3.0F, 0.0F, -1.5F);
      this.midrope3.addBox(-5.0F, 0.0F, 0.0F, 5, 2, 3, 0.0F);
      this.setRotateAngle(this.midrope3, 0.0F, 0.22759093F, 0.0F);
      this.midrope1 = new ModelRenderer(this, 17, 0);
      this.midrope1.setRotationPoint(0.0F, 5.5F, -1.0F);
      this.midrope1.addBox(-3.0F, 0.0F, -1.5F, 6, 2, 3, 0.0F);
      this.midrope4 = new ModelRenderer(this, 53, 0);
      this.midrope4.setRotationPoint(0.0F, -1.5F, -1.0F);
      this.midrope4.addBox(-3.0F, 0.0F, -1.5F, 6, 2, 3, 0.0F);
      this.bone3 = new ModelRenderer(this, 27, 13);
      this.bone3.setRotationPoint(-2.0F, 0.0F, 0.0F);
      this.bone3.addBox(-2.0F, -14.0F, -2.0F, 2, 14, 2, 0.0F);
      this.setRotateAngle(this.bone3, 0.0F, 0.091106184F, 0.0F);
      this.midrope6 = new ModelRenderer(this, 72, 0);
      this.midrope6.setRotationPoint(-3.0F, 0.0F, -1.5F);
      this.midrope6.addBox(-5.0F, 0.0F, 0.0F, 5, 2, 3, 0.0F);
      this.setRotateAngle(this.midrope6, 0.0F, 0.22759093F, 0.0F);
      this.shoulderblade2 = new ModelRenderer(this, 19, 30);
      this.shoulderblade2.setRotationPoint(0.0F, 8.0F, 0.0F);
      this.shoulderblade2.addBox(0.0F, 0.0F, -2.0F, 5, 2, 2, 0.0F);
      this.handle = new ModelRenderer(this, 0, 0);
      this.handle.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.handle.addBox(-1.0F, -3.0F, -1.0F, 2, 6, 6, 0.0F);
      this.bone1 = new ModelRenderer(this, 9, 13);
      this.bone1.setRotationPoint(-1.0F, 6.0F, 0.0F);
      this.bone1.addBox(-2.0F, -14.0F, -2.0F, 2, 14, 2, 0.0F);
      this.setRotateAngle(this.bone1, -0.045553092F, 0.091106184F, 0.0F);
      this.bone2 = new ModelRenderer(this, 18, 13);
      this.bone2.setRotationPoint(-2.0F, 0.0F, 0.0F);
      this.bone2.addBox(-2.0F, -12.0F, -2.0F, 2, 12, 2, 0.0F);
      this.setRotateAngle(this.bone2, 0.045727625F, 0.091106184F, 0.0F);
      this.shield_main = new ModelRenderer(this, 0, 13);
      this.shield_main.setRotationPoint(0.0F, -3.0F, -1.0F);
      this.shield_main.addBox(-1.0F, -8.0F, -2.0F, 2, 14, 2, 0.0F);
      this.midrope2 = new ModelRenderer(this, 17, 6);
      this.midrope2.setRotationPoint(3.0F, 0.0F, -1.5F);
      this.midrope2.addBox(0.0F, 0.0F, 0.0F, 5, 2, 3, 0.0F);
      this.setRotateAngle(this.midrope2, 0.0F, -0.22759093F, 0.0F);
      this.shoulderblade4 = new ModelRenderer(this, 19, 41);
      this.shoulderblade4.setRotationPoint(0.0F, 8.0F, 0.0F);
      this.shoulderblade4.addBox(-5.0F, 0.0F, -2.0F, 5, 2, 2, 0.0F);
      this.bone4 = new ModelRenderer(this, 36, 13);
      this.bone4.setRotationPoint(1.0F, 6.0F, 0.0F);
      this.bone4.addBox(0.0F, -13.0F, -2.0F, 2, 13, 2, 0.0F);
      this.setRotateAngle(this.bone4, 0.0F, -0.091106184F, 0.0F);
      this.shoulderblade1 = new ModelRenderer(this, 0, 30);
      this.shoulderblade1.setRotationPoint(0.0F, 7.0F, 0.0F);
      this.shoulderblade1.addBox(0.0F, 0.0F, -2.0F, 7, 8, 2, 0.0F);
      this.setRotateAngle(this.shoulderblade1, 0.045553092F, -0.13665928F, 0.0F);
      this.bone6 = new ModelRenderer(this, 54, 13);
      this.bone6.setRotationPoint(2.0F, 0.0F, 0.0F);
      this.bone6.addBox(0.0F, -14.0F, -2.0F, 2, 14, 2, 0.0F);
      this.setRotateAngle(this.bone6, 0.0F, -0.091106184F, 0.026354471F);
      this.shoulderblade3 = new ModelRenderer(this, 0, 41);
      this.shoulderblade3.setRotationPoint(0.0F, 7.0F, 0.0F);
      this.shoulderblade3.addBox(-7.0F, 0.0F, -2.0F, 7, 8, 2, 0.0F);
      this.setRotateAngle(this.shoulderblade3, 0.045553092F, 0.13665928F, 0.0F);
      this.midrope5 = new ModelRenderer(this, 53, 6);
      this.midrope5.setRotationPoint(3.0F, 0.0F, -1.5F);
      this.midrope5.addBox(0.0F, 0.0F, 0.0F, 5, 2, 3, 0.0F);
      this.setRotateAngle(this.midrope5, 0.0F, -0.22759093F, 0.0F);
      this.bone5 = new ModelRenderer(this, 45, 13);
      this.bone5.setRotationPoint(2.0F, 0.0F, 0.0F);
      this.bone5.addBox(0.0F, -14.0F, -2.0F, 2, 14, 2, 0.0F);
      this.setRotateAngle(this.bone5, 0.0F, -0.091106184F, 0.0F);
      this.midrope1.addChild(this.midrope3);
      this.shield_main.addChild(this.midrope1);
      this.shield_main.addChild(this.midrope4);
      this.bone2.addChild(this.bone3);
      this.midrope4.addChild(this.midrope6);
      this.shoulderblade1.addChild(this.shoulderblade2);
      this.shield_main.addChild(this.bone1);
      this.bone1.addChild(this.bone2);
      this.midrope1.addChild(this.midrope2);
      this.shoulderblade3.addChild(this.shoulderblade4);
      this.shield_main.addChild(this.bone4);
      this.shield_main.addChild(this.shoulderblade1);
      this.bone5.addChild(this.bone6);
      this.shield_main.addChild(this.shoulderblade3);
      this.midrope4.addChild(this.midrope5);
      this.bone4.addChild(this.bone5);
   }

   public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.handle.render(f5);
      this.shield_main.render(f5);
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
