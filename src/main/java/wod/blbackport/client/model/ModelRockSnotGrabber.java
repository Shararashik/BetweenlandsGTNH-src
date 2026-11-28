package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;
import thebetweenlands.client.model.MowzieModelRenderer;
import wod.blbackport.entity.EntityRockSnotTendril;

/** Port of the 1.12 ModelRockSnotGrabber. */
@SideOnly(Side.CLIENT)
public class ModelRockSnotGrabber extends ModelBase {

   ModelRenderer grabbybit_base;
   ModelRenderer grabber1a;
   ModelRenderer grabber2a;
   ModelRenderer grabber3a;
   ModelRenderer grabber4a;
   ModelRenderer grabber1b;
   ModelRenderer grabber2b;
   ModelRenderer grabber3b;
   ModelRenderer grabber4b;


   public ModelRockSnotGrabber() {
      this.textureWidth = 32;
      this.textureHeight = 32;
      this.grabbybit_base = new ModelRenderer(this, 0, 0);
      this.grabbybit_base.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.grabbybit_base.addBox(-1.0F, -2.0F, -1.0F, 2, 2, 2, 0.0F);
      this.grabber1b = new ModelRenderer(this, 0, 8);
      this.grabber1b.setRotationPoint(0.0F, -2.0F, 0.0F);
      this.grabber1b.addBox(-2.0F, -3.0F, 0.0F, 4, 3, 0, 0.0F);
      this.setRotateAngle(this.grabber1b, -0.8196066F, 0.0F, 0.0F);
      this.grabber3a = new ModelRenderer(this, 0, 17);
      this.grabber3a.setRotationPoint(-1.0F, -1.0F, 0.0F);
      this.grabber3a.addBox(0.0F, -2.0F, -1.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.grabber3a, 0.0F, 0.0F, -0.5462881F);
      this.grabber2a = new ModelRenderer(this, 0, 10);
      this.grabber2a.setRotationPoint(1.0F, -1.0F, 0.0F);
      this.grabber2a.addBox(0.0F, -2.0F, -1.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.grabber2a, 0.0F, 0.0F, 0.5462881F);
      this.grabber2b = new ModelRenderer(this, 0, 11);
      this.grabber2b.setRotationPoint(0.0F, -2.0F, 0.0F);
      this.grabber2b.addBox(0.0F, -3.0F, -2.0F, 0, 3, 4, 0.0F);
      this.setRotateAngle(this.grabber2b, 0.0F, 0.0F, -0.8196066F);
      this.grabber4b = new ModelRenderer(this, 0, 29);
      this.grabber4b.setRotationPoint(0.0F, -2.0F, 0.0F);
      this.grabber4b.addBox(-2.0F, -3.0F, 0.0F, 4, 3, 0, 0.0F);
      this.setRotateAngle(this.grabber4b, 0.8196066F, 0.0F, 0.0F);
      this.grabber1a = new ModelRenderer(this, 0, 5);
      this.grabber1a.setRotationPoint(0.0F, -1.0F, -1.0F);
      this.grabber1a.addBox(-1.0F, -2.0F, 0.0F, 2, 2, 0, 0.0F);
      this.setRotateAngle(this.grabber1a, 0.5462881F, 0.0F, 0.0F);
      this.grabber3b = new ModelRenderer(this, 0, 18);
      this.grabber3b.setRotationPoint(0.0F, -2.0F, 0.0F);
      this.grabber3b.addBox(0.0F, -3.0F, -2.0F, 0, 3, 4, 0.0F);
      this.setRotateAngle(this.grabber3b, 0.0F, 0.0F, 0.8196066F);
      this.grabber4a = new ModelRenderer(this, 0, 26);
      this.grabber4a.setRotationPoint(0.0F, -1.0F, 1.0F);
      this.grabber4a.addBox(-1.0F, -2.0F, 0.0F, 2, 2, 0, 0.0F);
      this.setRotateAngle(this.grabber4a, -0.5462881F, 0.0F, 0.0F);
      this.grabber1a.addChild(this.grabber1b);
      this.grabbybit_base.addChild(this.grabber3a);
      this.grabbybit_base.addChild(this.grabber2a);
      this.grabber2a.addChild(this.grabber2b);
      this.grabber4a.addChild(this.grabber4b);
      this.grabbybit_base.addChild(this.grabber1a);
      this.grabber3a.addChild(this.grabber3b);
      this.grabbybit_base.addChild(this.grabber4a);
   }

   public void render(Entity entity, float limbSwing, float limbSwingAngle, float entityTickTime, float rotationYaw, float rotationPitch, float scale) {
      this.setRotationAngles(limbSwing, limbSwingAngle, entityTickTime, rotationYaw, rotationPitch, scale, entity);
      this.grabbybit_base.render(scale);
   }

   public void setRotationAngles(float limbSwing, float limbSwingAngle, float entityTickTime, float rotationYaw, float rotationPitch, float scale, Entity entity) {
      super.setRotationAngles(limbSwing, limbSwingAngle, entityTickTime, rotationYaw, rotationPitch, scale, entity);
      EntityRockSnotTendril grabber = (EntityRockSnotTendril)entity;
      this.grabber1a.rotateAngleX = 0.5462881F + (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 4.0F):this.convertDegtoRad(80.0F));
      this.grabber2a.rotateAngleZ = 0.5462881F + (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 4.0F):this.convertDegtoRad(80.0F));
      this.grabber3a.rotateAngleZ = -0.5462881F - (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 4.0F):this.convertDegtoRad(80.0F));
      this.grabber4a.rotateAngleX = -0.5462881F - (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 4.0F):this.convertDegtoRad(80.0F));
      this.grabber1b.rotateAngleX = -0.8196066F + (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 2.0F):this.convertDegtoRad(40.0F));
      this.grabber2b.rotateAngleZ = -0.8196066F + (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 2.0F):this.convertDegtoRad(40.0F));
      this.grabber3b.rotateAngleZ = 0.8196066F - (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 2.0F):this.convertDegtoRad(40.0F));
      this.grabber4b.rotateAngleX = 0.8196066F - (grabber.getExtending()?this.convertDegtoRad((float)grabber.ticksExisted * 2.0F):this.convertDegtoRad(40.0F));
   }

   public float convertDegtoRad(float angleIn) {
      return angleIn * 0.017453292F;
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
