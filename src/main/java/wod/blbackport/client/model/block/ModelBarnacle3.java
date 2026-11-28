package wod.blbackport.client.model.block;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

public class ModelBarnacle3 extends ModelBase {

   public ModelRenderer bone;
   public ModelRenderer Bornacle7;
   public ModelRenderer bornacle7_r1;
   public ModelRenderer Bornacle6;
   public ModelRenderer bornacle6_r1;
   public ModelRenderer Bornacle5;
   public ModelRenderer Bornacle4;
   public ModelRenderer bornacle4_r1;
   public ModelRenderer Bornacle3;
   public ModelRenderer Bornacle2;
   public ModelRenderer Stalk2;
   public ModelRenderer Flesh2a;
   public ModelRenderer Flesh2b;
   public ModelRenderer Bornacle1;
   public ModelRenderer Flesh1a;
   public ModelRenderer flesh1a_r1;
   public ModelRenderer Flesh1b;
   public ModelRenderer Stalk1;


   public ModelBarnacle3() {
      this.textureWidth = 32;
      this.textureHeight = 32;
      this.bone = new ModelRenderer(this);
      this.bone.setRotationPoint(0.0F, 24.0F, 0.0F);
      this.Bornacle7 = new ModelRenderer(this);
      this.Bornacle7.setRotationPoint(4.5F, 0.0F, -0.5F);
      this.bone.addChild(this.Bornacle7);
      this.setRotationAngle(this.Bornacle7, 0.1745F, -2.0944F, 0.0F);
      this.bornacle7_r1 = new ModelRenderer(this, 0, 24);
      this.bornacle7_r1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.Bornacle7.addChild(this.bornacle7_r1);
      this.setRotationAngle(this.bornacle7_r1, 0.0F, -0.1745F, -0.1745F);
      this.bornacle7_r1.addBox(-2.0F, -1.0F, -2.0F, 2, 1, 2, 0.0F);
      this.Bornacle6 = new ModelRenderer(this);
      this.Bornacle6.setRotationPoint(-0.5F, 0.0F, -4.0F);
      this.bone.addChild(this.Bornacle6);
      this.setRotationAngle(this.Bornacle6, -0.2182F, -1.5708F, 0.0F);
      this.bornacle6_r1 = new ModelRenderer(this, 18, 19);
      this.bornacle6_r1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.Bornacle6.addChild(this.bornacle6_r1);
      this.setRotationAngle(this.bornacle6_r1, 0.0F, -0.1745F, -0.1745F);
      this.bornacle6_r1.addBox(-2.0F, -1.0F, 0.0F, 2, 1, 2, 0.0F);
      this.Bornacle5 = new ModelRenderer(this, 9, 19);
      this.Bornacle5.setRotationPoint(0.5F, 0.0F, 4.0F);
      this.bone.addChild(this.Bornacle5);
      this.setRotationAngle(this.Bornacle5, 0.3491F, -1.8762F, -0.4363F);
      this.Bornacle5.addBox(0.0F, -1.0F, 0.0F, 2, 1, 2, 0.0F);
      this.Bornacle4 = new ModelRenderer(this);
      this.Bornacle4.setRotationPoint(-1.0F, -1.0F, 2.0F);
      this.bone.addChild(this.Bornacle4);
      this.setRotationAngle(this.Bornacle4, 0.0873F, -2.0944F, -0.4363F);
      this.bornacle4_r1 = new ModelRenderer(this, 13, 6);
      this.bornacle4_r1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.Bornacle4.addChild(this.bornacle4_r1);
      this.setRotationAngle(this.bornacle4_r1, 0.0873F, 0.0F, -0.0873F);
      this.bornacle4_r1.addBox(0.0F, -2.0F, 0.0F, 3, 2, 3, 0.0F);
      this.Bornacle3 = new ModelRenderer(this, 0, 6);
      this.Bornacle3.setRotationPoint(0.0F, 0.0F, -3.0F);
      this.bone.addChild(this.Bornacle3);
      this.setRotationAngle(this.Bornacle3, 0.0873F, 0.6545F, 0.2182F);
      this.Bornacle3.addBox(0.0F, -3.0F, 0.0F, 3, 2, 3, 0.0F);
      this.Bornacle2 = new ModelRenderer(this, 13, 0);
      this.Bornacle2.setRotationPoint(1.0F, -2.0F, 1.0F);
      this.bone.addChild(this.Bornacle2);
      this.setRotationAngle(this.Bornacle2, -0.0873F, 0.1309F, 0.1309F);
      this.Bornacle2.addBox(0.0F, -2.0F, 0.0F, 3, 2, 3, 0.0F);
      this.Stalk2 = new ModelRenderer(this, 0, 19);
      this.Stalk2.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.Bornacle2.addChild(this.Stalk2);
      this.setRotationAngle(this.Stalk2, 0.0F, 0.0F, -0.1309F);
      this.Stalk2.addBox(0.0F, 0.0F, 0.01F, 2, 2, 2, 0.0F);
      this.Flesh2a = new ModelRenderer(this, 16, 12);
      this.Flesh2a.setRotationPoint(1.5F, -2.0F, 1.5F);
      this.Bornacle2.addChild(this.Flesh2a);
      this.setRotationAngle(this.Flesh2a, 0.0F, 0.0F, -0.1745F);
      this.Flesh2a.addBox(0.0F, -3.0F, -1.5F, 0, 3, 3, 0.0F);
      this.Flesh2b = new ModelRenderer(this, 16, 24);
      this.Flesh2b.setRotationPoint(1.5F, -2.0F, 1.5F);
      this.Bornacle2.addChild(this.Flesh2b);
      this.setRotationAngle(this.Flesh2b, 0.1745F, 0.0F, 0.0F);
      this.Flesh2b.addBox(-1.5F, -3.0F, 0.0F, 3, 3, 0, 0.0F);
      this.Bornacle1 = new ModelRenderer(this, 0, 0);
      this.Bornacle1.setRotationPoint(-1.0F, -2.0F, -1.0F);
      this.bone.addChild(this.Bornacle1);
      this.setRotationAngle(this.Bornacle1, 0.2182F, 0.2618F, 0.0F);
      this.Bornacle1.addBox(-3.0F, -2.0F, -3.0F, 3, 2, 3, 0.0F);
      this.Flesh1a = new ModelRenderer(this);
      this.Flesh1a.setRotationPoint(-1.5F, -2.0F, -1.5F);
      this.Bornacle1.addChild(this.Flesh1a);
      this.flesh1a_r1 = new ModelRenderer(this, 9, 24);
      this.flesh1a_r1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.Flesh1a.addChild(this.flesh1a_r1);
      this.setRotationAngle(this.flesh1a_r1, -0.1309F, 0.0F, 0.0F);
      this.flesh1a_r1.addBox(-1.5F, -3.0F, 0.0F, 3, 3, 0, 0.0F);
      this.Flesh1b = new ModelRenderer(this, 9, 12);
      this.Flesh1b.setRotationPoint(-1.5F, -2.0F, -1.5F);
      this.Bornacle1.addChild(this.Flesh1b);
      this.setRotationAngle(this.Flesh1b, 0.0F, 0.0F, 0.1309F);
      this.Flesh1b.addBox(0.0F, -3.0F, -1.5F, 0, 3, 3, 0.0F);
      this.Stalk1 = new ModelRenderer(this, 0, 12);
      this.Stalk1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.Bornacle1.addChild(this.Stalk1);
      this.setRotationAngle(this.Stalk1, -0.1309F, 0.0F, 0.0F);
      this.Stalk1.addBox(-2.01F, 0.0F, -2.0F, 2, 2, 2, 0.0F);
   }

   public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.bone.render(f5);
   }

   public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
