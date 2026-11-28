package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;
import thebetweenlands.client.model.MowzieModelRenderer;
import wod.blbackport.entity.EntityOlm;

/** Port of the 1.12 ModelOlm (Mowzie model, animations in setLivingAnimations as in 1.12). */
@SideOnly(Side.CLIENT)
public class ModelOlm extends MowzieModelBaseBL {

   MowzieModelRenderer body_main;
   MowzieModelRenderer body2;
   MowzieModelRenderer tail1;
   MowzieModelRenderer leg_back_left1a;
   MowzieModelRenderer leg_back_right1a;
   MowzieModelRenderer body3;
   MowzieModelRenderer body4;
   MowzieModelRenderer head1;
   MowzieModelRenderer leg_front_left1a;
   MowzieModelRenderer leg_front_right1a;
   MowzieModelRenderer head2;
   MowzieModelRenderer gills_left1a;
   MowzieModelRenderer gills_right1a;
   MowzieModelRenderer snout;
   MowzieModelRenderer gills_top;
   MowzieModelRenderer gills_left1b;
   MowzieModelRenderer gills_right1b;
   MowzieModelRenderer leg_front_left1b;
   MowzieModelRenderer leg_front_right1b;
   MowzieModelRenderer tail2;
   MowzieModelRenderer tail3;
   MowzieModelRenderer tail2_fin;
   MowzieModelRenderer tail4;
   MowzieModelRenderer tail3_fin;
   MowzieModelRenderer tail4_fin;
   MowzieModelRenderer leg_back_left1b;
   MowzieModelRenderer leg_back_right1b;
   private MowzieModelRenderer[] parts;


   public ModelOlm() {
      this.textureWidth = 32;
      this.textureHeight = 32;
      this.leg_back_right1a = new MowzieModelRenderer(this, 20, 21);
      this.leg_back_right1a.setRotationPoint(-1.0F, 1.0F, -0.5F);
      this.leg_back_right1a.addBox(-2.0F, 0.0F, -1.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_back_right1a, 0.0F, -0.22759093F, -0.4553564F);
      this.head2 = new MowzieModelRenderer(this, 11, 28);
      this.head2.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.head2.addBox(-1.0F, 0.0F, -2.0F, 2, 2, 2, 0.0F);
      this.tail2_fin = new MowzieModelRenderer(this, 22, -3);
      this.tail2_fin.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.tail2_fin.addBox(0.0F, -0.5F, 0.0F, 0, 1, 3, 0.0F);
      this.tail3_fin = new MowzieModelRenderer(this, 22, -1);
      this.tail3_fin.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.tail3_fin.addBox(0.0F, -1.5F, 0.0F, 0, 2, 3, 0.0F);
      this.leg_front_left1b = new MowzieModelRenderer(this, 13, 24);
      this.leg_front_left1b.setRotationPoint(2.0F, 0.0F, 1.0F);
      this.leg_front_left1b.addBox(0.0F, 0.01F, -1.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_front_left1b, 0.0F, 0.91053826F, 0.0F);
      this.tail3 = new MowzieModelRenderer(this, 13, 12);
      this.tail3.setRotationPoint(0.0F, 1.0F, 3.0F);
      this.tail3.addBox(-0.5F, 0.0F, 0.0F, 1, 1, 3, 0.0F);
      this.setRotateAngle(this.tail3, -0.045553092F, 0.0F, 0.0F);
      this.snout = new MowzieModelRenderer(this, 20, 29);
      this.snout.setRotationPoint(0.01F, 0.0F, -2.0F);
      this.snout.addBox(-1.0F, 0.0F, -1.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.snout, 0.8196066F, 0.0F, 0.0F);
      this.tail2 = new MowzieModelRenderer(this, 13, 6);
      this.tail2.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.tail2.addBox(-0.5F, 0.0F, 0.0F, 1, 2, 3, 0.0F);
      this.setRotateAngle(this.tail2, -0.045553092F, 0.0F, 0.0F);
      this.tail4_fin = new MowzieModelRenderer(this, 22, 2);
      this.tail4_fin.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.tail4_fin.addBox(0.0F, -1.5F, 0.0F, 0, 3, 3, 0.0F);
      this.leg_back_right1b = new MowzieModelRenderer(this, 20, 24);
      this.leg_back_right1b.setRotationPoint(-2.0F, 0.0F, 0.0F);
      this.leg_back_right1b.addBox(-2.0F, 0.01F, -1.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_back_right1b, 0.0F, -0.3642502F, 0.0F);
      this.body2 = new MowzieModelRenderer(this, 0, 7);
      this.body2.setRotationPoint(0.0F, 0.0F, -4.0F);
      this.body2.addBox(-1.0F, 0.0F, -4.0F, 2, 2, 4, 0.0F);
      this.body4 = new MowzieModelRenderer(this, 0, 21);
      this.body4.setRotationPoint(0.0F, 0.0F, -4.0F);
      this.body4.addBox(-1.0F, 0.0F, -4.0F, 2, 2, 4, 0.0F);
      this.gills_left1a = new MowzieModelRenderer(this, 22, 10);
      this.gills_left1a.setRotationPoint(1.5F, 2.0F, 0.0F);
      this.gills_left1a.addBox(0.0F, -2.0F, 0.0F, 0, 2, 1, 0.0F);
      this.setRotateAngle(this.gills_left1a, 0.22759093F, 0.18203785F, 0.0F);
      this.leg_back_left1a = new MowzieModelRenderer(this, 20, 21);
      this.leg_back_left1a.setRotationPoint(1.0F, 1.0F, -0.5F);
      this.leg_back_left1a.addBox(0.0F, 0.0F, -1.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_back_left1a, 0.0F, 0.22759093F, 0.4553564F);
      this.body3 = new MowzieModelRenderer(this, 0, 14);
      this.body3.setRotationPoint(0.0F, 0.0F, -4.0F);
      this.body3.addBox(-1.0F, 0.0F, -4.0F, 2, 2, 4, 0.0F);
      this.gills_top = new MowzieModelRenderer(this, 21, 9);
      this.gills_top.setRotationPoint(0.0F, 0.0F, 2.0F);
      this.gills_top.addBox(-1.5F, 0.0F, 0.0F, 3, 0, 1, 0.0F);
      this.setRotateAngle(this.gills_top, 0.4553564F, 0.0F, 0.0F);
      this.gills_left1b = new MowzieModelRenderer(this, 25, 10);
      this.gills_left1b.setRotationPoint(0.0F, 0.0F, 1.0F);
      this.gills_left1b.addBox(0.0F, -2.0F, 0.0F, 0, 2, 1, 0.0F);
      this.setRotateAngle(this.gills_left1b, 0.0F, 0.13665928F, 0.0F);
      this.leg_front_right1b = new MowzieModelRenderer(this, 13, 24);
      this.leg_front_right1b.setRotationPoint(-2.0F, 0.0F, 1.0F);
      this.leg_front_right1b.addBox(-2.0F, 0.01F, -1.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_front_right1b, 0.0F, -0.91053826F, 0.0F);
      this.leg_front_right1a = new MowzieModelRenderer(this, 13, 21);
      this.leg_front_right1a.setRotationPoint(-1.0F, 1.0F, -3.0F);
      this.leg_front_right1a.addBox(-2.0F, 0.0F, 0.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_front_right1a, 0.0F, 0.4098033F, -0.5462881F);
      this.tail4 = new MowzieModelRenderer(this, 13, 17);
      this.tail4.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.tail4.addBox(-0.5F, 0.0F, 0.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.tail4, -0.13665928F, 0.0F, 0.0F);
      this.body_main = new MowzieModelRenderer(this, 0, 0);
      this.body_main.setRotationPoint(0.0F, 21.0F, 8.0F);
      this.body_main.addBox(-1.0F, 0.0F, -4.0F, 2, 2, 4, 0.0F);
      this.tail1 = new MowzieModelRenderer(this, 13, 0);
      this.tail1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.tail1.addBox(-0.5F, 0.0F, 0.0F, 1, 2, 3, 0.0F);
      this.setRotateAngle(this.tail1, -0.045553092F, 0.0F, 0.0F);
      this.leg_front_left1a = new MowzieModelRenderer(this, 13, 21);
      this.leg_front_left1a.setRotationPoint(1.0F, 1.0F, -3.0F);
      this.leg_front_left1a.addBox(0.0F, 0.0F, 0.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_front_left1a, 0.0F, -0.4098033F, 0.5462881F);
      this.gills_right1b = new MowzieModelRenderer(this, 25, 13);
      this.gills_right1b.setRotationPoint(0.0F, 0.0F, 1.0F);
      this.gills_right1b.addBox(0.0F, -2.0F, 0.0F, 0, 2, 1, 0.0F);
      this.setRotateAngle(this.gills_right1b, 0.0F, -0.13665928F, 0.0F);
      this.leg_back_left1b = new MowzieModelRenderer(this, 20, 24);
      this.leg_back_left1b.setRotationPoint(2.0F, 0.0F, 0.0F);
      this.leg_back_left1b.addBox(0.0F, 0.01F, -1.0F, 2, 1, 1, 0.0F);
      this.setRotateAngle(this.leg_back_left1b, 0.0F, 0.3642502F, 0.0F);
      this.head1 = new MowzieModelRenderer(this, 0, 28);
      this.head1.setRotationPoint(0.0F, 0.0F, -4.0F);
      this.head1.addBox(-1.5F, 0.0F, -2.0F, 3, 2, 2, 0.0F);
      this.setRotateAngle(this.head1, 0.18203785F, 0.0F, 0.0F);
      this.gills_right1a = new MowzieModelRenderer(this, 22, 13);
      this.gills_right1a.setRotationPoint(-1.5F, 2.0F, 0.0F);
      this.gills_right1a.addBox(0.0F, -2.0F, 0.0F, 0, 2, 1, 0.0F);
      this.setRotateAngle(this.gills_right1a, 0.22759093F, -0.18203785F, 0.0F);
      this.body_main.addChild(this.leg_back_right1a);
      this.head1.addChild(this.head2);
      this.tail2.addChild(this.tail2_fin);
      this.tail3.addChild(this.tail3_fin);
      this.leg_front_left1a.addChild(this.leg_front_left1b);
      this.tail2.addChild(this.tail3);
      this.head2.addChild(this.snout);
      this.tail1.addChild(this.tail2);
      this.tail4.addChild(this.tail4_fin);
      this.leg_back_right1a.addChild(this.leg_back_right1b);
      this.body_main.addChild(this.body2);
      this.body3.addChild(this.body4);
      this.head1.addChild(this.gills_left1a);
      this.body_main.addChild(this.leg_back_left1a);
      this.body2.addChild(this.body3);
      this.head2.addChild(this.gills_top);
      this.gills_left1a.addChild(this.gills_left1b);
      this.leg_front_right1a.addChild(this.leg_front_right1b);
      this.body4.addChild(this.leg_front_right1a);
      this.tail3.addChild(this.tail4);
      this.body_main.addChild(this.tail1);
      this.body4.addChild(this.leg_front_left1a);
      this.gills_right1a.addChild(this.gills_right1b);
      this.leg_back_left1a.addChild(this.leg_back_left1b);
      this.body4.addChild(this.head1);
      this.head1.addChild(this.gills_right1a);
      this.parts = new MowzieModelRenderer[]{this.body_main, this.body2, this.tail1, this.leg_back_left1a, this.leg_back_right1a, this.body3, this.body4, this.head1, this.leg_front_left1a, this.leg_front_right1a, this.head2, this.gills_left1a, this.gills_right1a, this.snout, this.gills_top, this.gills_left1b, this.gills_right1b, this.leg_front_left1b, this.leg_front_right1b, this.tail2, this.tail3, this.tail2_fin, this.tail4, this.tail3_fin, this.tail4_fin, this.leg_back_left1b, this.leg_back_right1b};
      this.setInitPose();
   }

   public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
      this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
      GL11.glPushMatrix();
      GL11.glEnable(GL11.GL_CULL_FACE);
      GL11.glCullFace(GL11.GL_FRONT);
      this.gills_left1a.showModel = false;
      this.gills_right1a.showModel = false;
      this.gills_top.showModel = false;
      this.gills_left1b.showModel = false;
      this.gills_right1b.showModel = false;
      this.body_main.render(scale);
      this.gills_left1a.showModel = true;
      this.gills_right1a.showModel = true;
      this.gills_top.showModel = true;
      this.gills_left1b.showModel = true;
      this.gills_right1b.showModel = true;
      GL11.glCullFace(GL11.GL_BACK);
      this.body_main.render(scale);
      GL11.glDisable(GL11.GL_CULL_FACE);
      GL11.glPopMatrix();
   }

   public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
      this.head1.rotateAngleX = (float)MathHelper.clamp_double(Math.toRadians((double)headPitch), -5.0D, 5.0D);
   }

   public void setLivingAnimations(EntityLivingBase entity, float swing, float speed, float partialRenderTicks) {
      EntityOlm olm = (EntityOlm)entity;
      float globalDegree = -0.5F;
      float rippleSpeed = -1.0F;
      float frame = (float)olm.ticksExisted + partialRenderTicks;
      this.setToInitPose();
      this.swing(this.gills_left1a, rippleSpeed * 0.125F, globalDegree * 0.5F, true, 0.0F, 0.0F, frame, 1.0F);
      this.swing(this.gills_right1a, rippleSpeed * 0.125F, globalDegree * 0.5F, false, 0.0F, 0.0F, frame, 1.0F);
      this.walk(this.gills_top, rippleSpeed * 0.125F, globalDegree * 0.5F, false, 0.0F, 0.0F, frame, 1.0F);
      this.chainSwing(this.parts, rippleSpeed * 0.5F, globalDegree, 1.5D, swing, speed);
      this.chainFlap(this.parts, rippleSpeed, -globalDegree * 0.25F, 1.5D, swing, speed);
      this.swing(this.leg_back_left1a, rippleSpeed, globalDegree * 3.0F, true, 1.0F, 0.0F, swing, speed);
      this.swing(this.leg_back_right1a, rippleSpeed, globalDegree * 3.0F, true, 1.0F, 0.0F, swing, speed);
      this.swing(this.leg_front_left1a, rippleSpeed, globalDegree * 3.0F, false, 1.0F, 0.0F, swing, speed);
      this.swing(this.leg_front_right1a, rippleSpeed, globalDegree * 3.0F, false, 1.0F, 0.0F, swing, speed);
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
