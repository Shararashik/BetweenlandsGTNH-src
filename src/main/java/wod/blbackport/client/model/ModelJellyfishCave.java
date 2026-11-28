package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Port of the 1.12 ModelJellyfishCave (static model; the renderer scales and tilts it). */
@SideOnly(Side.CLIENT)
public class ModelJellyfishCave extends ModelBase {

   ModelRenderer mesoglea_base;
   ModelRenderer mouth;
   ModelRenderer tentacles_back1a;
   ModelRenderer tentacles_right1a;
   ModelRenderer tentacles_front1a;
   ModelRenderer tentacles_left1a;
   ModelRenderer tentacles_front1b;
   ModelRenderer tentacles_front1c;
   ModelRenderer tentacles_left1b;
   ModelRenderer tentacles_left1c;
   ModelRenderer oral_arm1a;
   ModelRenderer oral_arm1b;
   ModelRenderer oral_arm1c;
   ModelRenderer oral_arm1d;
   ModelRenderer oral_arm1e;
   ModelRenderer tentacles_back1b;
   ModelRenderer tentacles_back1c;
   ModelRenderer tentacles_right1b;
   ModelRenderer tentacles_right1c;
   ModelRenderer main;


   public ModelJellyfishCave() {
      this.textureWidth = 32;
      this.textureHeight = 32;
      this.tentacles_front1a = new ModelRenderer(this, 0, 11);
      this.tentacles_front1a.setRotationPoint(0.0F, 0.0F, -1.5F);
      this.tentacles_front1a.addBox(-1.5F, 0.0F, 0.0F, 3, 3, 0, 0.0F);
      this.setRotateAngle(this.tentacles_front1a, 0.091106184F, 0.0F, 0.0F);
      this.tentacles_left1a = new ModelRenderer(this, 0, 18);
      this.tentacles_left1a.setRotationPoint(1.5F, 0.0F, 0.0F);
      this.tentacles_left1a.addBox(0.0F, 0.0F, -1.5F, 0, 3, 3, 0.0F);
      this.setRotateAngle(this.tentacles_left1a, 0.0F, 0.0F, 0.091106184F);
      this.tentacles_right1c = new ModelRenderer(this, 7, 24);
      this.tentacles_right1c.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_right1c.addBox(0.0F, 0.0F, -1.5F, 0, 3, 3, 0.0F);
      this.setRotateAngle(this.tentacles_right1c, 0.0F, 0.0F, 0.091106184F);
      this.mouth = new ModelRenderer(this, 0, 7);
      this.mouth.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.mouth.addBox(-1.0F, 0.0F, -1.0F, 2, 1, 2, 0.0F);
      this.tentacles_front1c = new ModelRenderer(this, 0, 17);
      this.tentacles_front1c.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_front1c.addBox(-1.5F, 0.0F, 0.0F, 3, 3, 0, 0.0F);
      this.setRotateAngle(this.tentacles_front1c, -0.091106184F, 0.0F, 0.0F);
      this.oral_arm1b = new ModelRenderer(this, 17, 4);
      this.oral_arm1b.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.oral_arm1b.addBox(-1.0F, 0.0F, 0.0F, 2, 4, 0, 0.0F);
      this.setRotateAngle(this.oral_arm1b, -0.5009095F, 0.0F, 0.0F);
      this.oral_arm1e = new ModelRenderer(this, 17, 16);
      this.oral_arm1e.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.oral_arm1e.addBox(-1.0F, 0.0F, 0.0F, 2, 4, 0, 0.0F);
      this.setRotateAngle(this.oral_arm1e, 0.091106184F, 0.0F, 0.0F);
      this.tentacles_left1c = new ModelRenderer(this, 0, 24);
      this.tentacles_left1c.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_left1c.addBox(0.0F, 0.0F, -1.5F, 0, 3, 3, 0.0F);
      this.setRotateAngle(this.tentacles_left1c, 0.0F, 0.0F, -0.091106184F);
      this.tentacles_right1b = new ModelRenderer(this, 7, 21);
      this.tentacles_right1b.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_right1b.addBox(0.0F, 0.0F, -1.5F, 0, 3, 3, 0.0F);
      this.setRotateAngle(this.tentacles_right1b, 0.0F, 0.0F, 0.091106184F);
      this.mesoglea_base = new ModelRenderer(this, 0, 0);
      this.mesoglea_base.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.mesoglea_base.addBox(-2.0F, -2.0F, -2.0F, 4, 2, 4, 0.0F);
      this.oral_arm1c = new ModelRenderer(this, 17, 8);
      this.oral_arm1c.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.oral_arm1c.addBox(-1.0F, 0.0F, 0.0F, 2, 4, 0, 0.0F);
      this.setRotateAngle(this.oral_arm1c, 0.5009095F, 0.0F, 0.0F);
      this.tentacles_right1a = new ModelRenderer(this, 7, 18);
      this.tentacles_right1a.setRotationPoint(-1.5F, 0.0F, 0.0F);
      this.tentacles_right1a.addBox(0.0F, 0.0F, -1.5F, 0, 3, 3, 0.0F);
      this.setRotateAngle(this.tentacles_right1a, 0.0F, 0.0F, -0.091106184F);
      this.tentacles_back1a = new ModelRenderer(this, 7, 11);
      this.tentacles_back1a.setRotationPoint(0.0F, 0.0F, 1.5F);
      this.tentacles_back1a.addBox(-1.5F, 0.0F, 0.0F, 3, 3, 0, 0.0F);
      this.setRotateAngle(this.tentacles_back1a, -0.091106184F, 0.0F, 0.0F);
      this.tentacles_front1b = new ModelRenderer(this, 0, 14);
      this.tentacles_front1b.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_front1b.addBox(-1.5F, 0.0F, 0.0F, 3, 3, 0, 0.0F);
      this.setRotateAngle(this.tentacles_front1b, -0.091106184F, 0.0F, 0.0F);
      this.oral_arm1a = new ModelRenderer(this, 17, 0);
      this.oral_arm1a.setRotationPoint(0.0F, 1.0F, 0.0F);
      this.oral_arm1a.addBox(-1.0F, 0.0F, 0.0F, 2, 4, 0, 0.0F);
      this.setRotateAngle(this.oral_arm1a, 0.22759093F, 0.7853982F, 0.0F);
      this.tentacles_back1c = new ModelRenderer(this, 7, 17);
      this.tentacles_back1c.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_back1c.addBox(-1.5F, 0.0F, 0.0F, 3, 3, 0, 0.0F);
      this.setRotateAngle(this.tentacles_back1c, 0.091106184F, 0.0F, 0.0F);
      this.tentacles_left1b = new ModelRenderer(this, 0, 21);
      this.tentacles_left1b.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_left1b.addBox(0.0F, 0.0F, -1.5F, 0, 3, 3, 0.0F);
      this.setRotateAngle(this.tentacles_left1b, 0.0F, 0.0F, -0.091106184F);
      this.oral_arm1d = new ModelRenderer(this, 17, 12);
      this.oral_arm1d.setRotationPoint(0.0F, 4.0F, 0.0F);
      this.oral_arm1d.addBox(-1.0F, 0.0F, 0.0F, 2, 4, 0, 0.0F);
      this.setRotateAngle(this.oral_arm1d, -0.31869712F, 0.0F, 0.0F);
      this.tentacles_back1b = new ModelRenderer(this, 7, 14);
      this.tentacles_back1b.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.tentacles_back1b.addBox(-1.5F, 0.0F, 0.0F, 3, 3, 0, 0.0F);
      this.setRotateAngle(this.tentacles_back1b, 0.091106184F, 0.0F, 0.0F);
      this.mesoglea_base.addChild(this.tentacles_front1a);
      this.mesoglea_base.addChild(this.tentacles_left1a);
      this.tentacles_right1b.addChild(this.tentacles_right1c);
      this.tentacles_front1b.addChild(this.tentacles_front1c);
      this.oral_arm1a.addChild(this.oral_arm1b);
      this.oral_arm1d.addChild(this.oral_arm1e);
      this.tentacles_left1b.addChild(this.tentacles_left1c);
      this.tentacles_right1a.addChild(this.tentacles_right1b);
      this.oral_arm1b.addChild(this.oral_arm1c);
      this.tentacles_front1a.addChild(this.tentacles_front1b);
      this.mouth.addChild(this.oral_arm1a);
      this.tentacles_back1b.addChild(this.tentacles_back1c);
      this.tentacles_left1a.addChild(this.tentacles_left1b);
      this.oral_arm1c.addChild(this.oral_arm1d);
      this.tentacles_back1a.addChild(this.tentacles_back1b);
      this.main = new ModelRenderer(this, 0, 0);
      this.main.setRotationPoint(0.0F, 16.0F, 0.0F);
      this.main.addChild(this.mouth);
      this.main.addChild(this.mesoglea_base);
      this.main.addChild(this.tentacles_right1a);
      this.main.addChild(this.tentacles_back1a);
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
