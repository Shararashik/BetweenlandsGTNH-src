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
import wod.blbackport.entity.EntityRockSnot;

/** Port of the 1.12 ModelRockSnot. */
@SideOnly(Side.CLIENT)
public class ModelRockSnot extends ModelBase {

   ModelRenderer shell_left_main1a;
   ModelRenderer shell_right_main1a;
   ModelRenderer connectingbit_front1a;
   ModelRenderer connectingbit_back1a;
   ModelRenderer shell_left_main1b;
   ModelRenderer shell_left_side_f1a;
   ModelRenderer shell_left_side_b1a;
   ModelRenderer shell_left_side_f1b;
   ModelRenderer shell_left_side_b1b;
   ModelRenderer thorn_left3a;
   ModelRenderer mantle_left_main1a;
   ModelRenderer thorn_left1a;
   ModelRenderer mantle_left_sidef1a;
   ModelRenderer thorn_left1b;
   ModelRenderer mantle_left_sidef1b;
   ModelRenderer mantle_left_sidef1c;
   ModelRenderer thorn_left2a;
   ModelRenderer mantle_left_sideb1a;
   ModelRenderer thorn_left2b;
   ModelRenderer mantle_left_sideb1b;
   ModelRenderer mantle_left_sideb1c;
   ModelRenderer thorn_left3b;
   ModelRenderer thorn_left3c;
   ModelRenderer mantle_left_main1b;
   ModelRenderer mantle_left_main1c;
   ModelRenderer shell_right_main1b;
   ModelRenderer shell_right_side_f1a;
   ModelRenderer shell_right_side_b1a;
   ModelRenderer shell_right_side_f1b;
   ModelRenderer shell_right_side_b1b;
   ModelRenderer thorn_right3a;
   ModelRenderer mantle_right_main1a;
   ModelRenderer thorn_right1a;
   ModelRenderer mantle_right_sidef1a;
   ModelRenderer thorn_right1b;
   ModelRenderer mantle_left_sidef1b_1;
   ModelRenderer mantle_right_sidef1c;
   ModelRenderer thorn_right2a;
   ModelRenderer mantle_right_sideb1a;
   ModelRenderer thorn_right2b;
   ModelRenderer mantle_right_sideb1b;
   ModelRenderer mantle_right_sideb1c;
   ModelRenderer thorn_right3b;
   ModelRenderer thorn_right3c;
   ModelRenderer mantle_right_main1b;
   ModelRenderer mantle_right_main1c;
   ModelRenderer connectingbit_front1b;
   ModelRenderer connectingbit_back1b;


   public ModelRockSnot() {
      this.textureWidth = 64;
      this.textureHeight = 64;
      this.thorn_right1b = new ModelRenderer(this, 39, 25);
      this.thorn_right1b.setRotationPoint(1.0F, 1.0F, -1.0F);
      this.thorn_right1b.addBox(-1.0F, 0.0F, -2.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_right1b, -0.091106184F, 0.0F, 0.0F);
      this.shell_left_side_b1b = new ModelRenderer(this, 28, 6);
      this.shell_left_side_b1b.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.shell_left_side_b1b.addBox(-2.0F, -4.0F, 0.0F, 2, 4, 3, 0.0F);
      this.setRotateAngle(this.shell_left_side_b1b, 0.0F, -0.27314404F, 0.0F);
      this.thorn_left3c = new ModelRenderer(this, 49, 9);
      this.thorn_left3c.setRotationPoint(-1.0F, 1.0F, 1.0F);
      this.thorn_left3c.addBox(0.0F, 0.0F, 0.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_left3c, 0.091106184F, 0.0F, 0.0F);
      this.shell_right_side_f1b = new ModelRenderer(this, 17, 26);
      this.shell_right_side_f1b.setRotationPoint(0.0F, 0.0F, -3.0F);
      this.shell_right_side_f1b.addBox(0.0F, -4.0F, -3.0F, 2, 4, 3, 0.0F);
      this.setRotateAngle(this.shell_right_side_f1b, 0.0F, -0.27314404F, 0.0F);
      this.mantle_right_main1c = new ModelRenderer(this, 0, 47);
      this.mantle_right_main1c.setRotationPoint(-1.0F, 0.0F, 0.0F);
      this.mantle_right_main1c.addBox(-2.0F, 0.0F, -3.0F, 2, 0, 6, 0.0F);
      this.setRotateAngle(this.mantle_right_main1c, 0.0F, 0.0F, -1.0471976F);
      this.mantle_right_sideb1b = new ModelRenderer(this, 22, 47);
      this.mantle_right_sideb1b.setRotationPoint(-1.0F, 0.0F, 0.0F);
      this.mantle_right_sideb1b.addBox(-1.0F, 0.0F, 0.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_right_sideb1b, 0.0F, 0.0F, -0.4098033F);
      this.mantle_left_main1a = new ModelRenderer(this, -6, 40);
      this.mantle_left_main1a.setRotationPoint(-2.0F, -4.0F, 0.0F);
      this.mantle_left_main1a.addBox(0.0F, 0.0F, -3.0F, 1, 0, 6, 0.0F);
      this.setRotateAngle(this.mantle_left_main1a, 0.0F, 0.0F, -0.31869712F);
      this.shell_left_side_f1a = new ModelRenderer(this, 17, 0);
      this.shell_left_side_f1a.setRotationPoint(2.0F, 0.0F, -3.0F);
      this.shell_left_side_f1a.addBox(-2.0F, -2.0F, -3.0F, 2, 2, 3, 0.0F);
      this.setRotateAngle(this.shell_left_side_f1a, 0.0F, 0.27314404F, 0.0F);
      this.thorn_left3b = new ModelRenderer(this, 42, 9);
      this.thorn_left3b.setRotationPoint(-1.0F, 1.0F, -1.0F);
      this.thorn_left3b.addBox(0.0F, 0.0F, -2.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_left3b, -0.091106184F, 0.0F, 0.0F);
      this.connectingbit_back1a = new ModelRenderer(this, 0, 59);
      this.connectingbit_back1a.setRotationPoint(0.0F, 24.0F, 4.5F);
      this.connectingbit_back1a.addBox(-1.5F, -2.0F, 0.0F, 3, 2, 2, 0.0F);
      this.setRotateAngle(this.connectingbit_back1a, -0.22759093F, 0.0F, 0.0F);
      this.connectingbit_front1b = new ModelRenderer(this, 11, 54);
      this.connectingbit_front1b.setRotationPoint(0.0F, -2.0F, -2.0F);
      this.connectingbit_front1b.addBox(-1.5F, 0.0F, -2.0F, 3, 2, 2, 0.0F);
      this.setRotateAngle(this.connectingbit_front1b, 0.31869712F, 0.0F, 0.0F);
      this.thorn_right3a = new ModelRenderer(this, 33, 29);
      this.thorn_right3a.setRotationPoint(0.0F, -3.0F, 0.0F);
      this.thorn_right3a.addBox(0.0F, 0.0F, -3.0F, 1, 1, 6, 0.0F);
      this.setRotateAngle(this.thorn_right3a, 0.0F, 0.0F, 0.3642502F);
      this.mantle_left_sidef1b_1 = new ModelRenderer(this, 11, 47);
      this.mantle_left_sidef1b_1.setRotationPoint(-1.0F, 0.0F, 0.0F);
      this.mantle_left_sidef1b_1.addBox(-1.0F, 0.0F, -3.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_left_sidef1b_1, 0.0F, 0.0F, -0.4098033F);
      this.thorn_left3a = new ModelRenderer(this, 33, 9);
      this.thorn_left3a.setRotationPoint(0.0F, -3.0F, 0.0F);
      this.thorn_left3a.addBox(-1.0F, 0.0F, -3.0F, 1, 1, 6, 0.0F);
      this.setRotateAngle(this.thorn_left3a, 0.0F, 0.0F, -0.3642502F);
      this.thorn_right1a = new ModelRenderer(this, 39, 20);
      this.thorn_right1a.setRotationPoint(0.0F, -1.0F, 0.0F);
      this.thorn_right1a.addBox(0.0F, 0.0F, -3.0F, 1, 1, 3, 0.0F);
      this.setRotateAngle(this.thorn_right1a, 0.0F, 0.0F, 0.3642502F);
      this.mantle_left_sideb1a = new ModelRenderer(this, 19, 40);
      this.mantle_left_sideb1a.setRotationPoint(-2.0F, -4.0F, 0.0F);
      this.mantle_left_sideb1a.addBox(0.0F, 0.0F, 0.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_left_sideb1a, 0.0F, 0.0F, -0.31869712F);
      this.shell_left_main1b = new ModelRenderer(this, 0, 9);
      this.shell_left_main1b.setRotationPoint(2.0F, -2.0F, 0.0F);
      this.shell_left_main1b.addBox(-2.0F, -4.0F, -3.0F, 2, 4, 6, 0.0F);
      this.setRotateAngle(this.shell_left_main1b, 0.0F, 0.0F, -0.27314404F);
      this.mantle_left_sidef1c = new ModelRenderer(this, 14, 40);
      this.mantle_left_sidef1c.setRotationPoint(1.0F, 0.0F, 0.0F);
      this.mantle_left_sidef1c.addBox(0.0F, 0.0F, -3.0F, 2, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_left_sidef1c, 0.0F, 0.0F, 1.0471976F);
      this.shell_right_main1b = new ModelRenderer(this, 0, 29);
      this.shell_right_main1b.setRotationPoint(-2.0F, -2.0F, 0.0F);
      this.shell_right_main1b.addBox(0.0F, -4.0F, -3.0F, 2, 4, 6, 0.0F);
      this.setRotateAngle(this.shell_right_main1b, 0.0F, 0.0F, 0.27314404F);
      this.mantle_right_sidef1a = new ModelRenderer(this, 8, 47);
      this.mantle_right_sidef1a.setRotationPoint(2.0F, -4.0F, 0.0F);
      this.mantle_right_sidef1a.addBox(-1.0F, 0.0F, -3.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_right_sidef1a, 0.0F, 0.0F, 0.31869712F);
      this.connectingbit_front1a = new ModelRenderer(this, 0, 54);
      this.connectingbit_front1a.setRotationPoint(0.0F, 24.0F, -4.5F);
      this.connectingbit_front1a.addBox(-1.5F, -2.0F, -2.0F, 3, 2, 2, 0.0F);
      this.setRotateAngle(this.connectingbit_front1a, 0.22759093F, 0.0F, 0.0F);
      this.thorn_right3b = new ModelRenderer(this, 42, 29);
      this.thorn_right3b.setRotationPoint(1.0F, 1.0F, -1.0F);
      this.thorn_right3b.addBox(-1.0F, 0.0F, -2.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_right3b, -0.091106184F, 0.0F, 0.0F);
      this.mantle_left_sidef1b = new ModelRenderer(this, 11, 40);
      this.mantle_left_sidef1b.setRotationPoint(1.0F, 0.0F, 0.0F);
      this.mantle_left_sidef1b.addBox(0.0F, 0.0F, -3.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_left_sidef1b, 0.0F, 0.0F, 0.4098033F);
      this.thorn_left2a = new ModelRenderer(this, 48, 0);
      this.thorn_left2a.setRotationPoint(0.0F, -1.0F, 0.0F);
      this.thorn_left2a.addBox(-1.0F, 0.0F, 0.0F, 1, 1, 3, 0.0F);
      this.setRotateAngle(this.thorn_left2a, 0.0F, 0.0F, -0.3642502F);
      this.mantle_left_main1b = new ModelRenderer(this, -3, 40);
      this.mantle_left_main1b.setRotationPoint(1.0F, 0.0F, 0.0F);
      this.mantle_left_main1b.addBox(0.0F, 0.0F, -3.0F, 1, 0, 6, 0.0F);
      this.setRotateAngle(this.mantle_left_main1b, 0.0F, 0.0F, 0.4098033F);
      this.mantle_right_sideb1c = new ModelRenderer(this, 25, 47);
      this.mantle_right_sideb1c.setRotationPoint(-1.0F, 0.0F, 0.0F);
      this.mantle_right_sideb1c.addBox(-2.0F, 0.0F, 0.0F, 2, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_right_sideb1c, 0.0F, 0.0F, -1.0471976F);
      this.mantle_left_main1c = new ModelRenderer(this, 0, 40);
      this.mantle_left_main1c.setRotationPoint(1.0F, 0.0F, 0.0F);
      this.mantle_left_main1c.addBox(0.0F, 0.0F, -3.0F, 2, 0, 6, 0.0F);
      this.setRotateAngle(this.mantle_left_main1c, 0.0F, 0.0F, 1.0471976F);
      this.shell_left_main1a = new ModelRenderer(this, 0, 0);
      this.shell_left_main1a.setRotationPoint(0.5F, 24.0F, 0.0F);
      this.shell_left_main1a.addBox(0.0F, -2.0F, -3.0F, 2, 2, 6, 0.0F);
      this.setRotateAngle(this.shell_left_main1a, 0.0F, 0.0F, 0.13665928F);
      this.connectingbit_back1b = new ModelRenderer(this, 11, 59);
      this.connectingbit_back1b.setRotationPoint(0.0F, -2.0F, 2.0F);
      this.connectingbit_back1b.addBox(-1.5F, 0.0F, 0.0F, 3, 2, 2, 0.0F);
      this.setRotateAngle(this.connectingbit_back1b, -0.31869712F, 0.0F, 0.0F);
      this.thorn_right2b = new ModelRenderer(this, 48, 25);
      this.thorn_right2b.setRotationPoint(1.0F, 1.0F, 1.0F);
      this.thorn_right2b.addBox(-1.0F, 0.0F, 0.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_right2b, 0.091106184F, 0.0F, 0.0F);
      this.thorn_left2b = new ModelRenderer(this, 48, 5);
      this.thorn_left2b.setRotationPoint(-1.0F, 1.0F, 1.0F);
      this.thorn_left2b.addBox(0.0F, 0.0F, 0.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_left2b, 0.091106184F, 0.0F, 0.0F);
      this.mantle_left_sidef1a = new ModelRenderer(this, 8, 40);
      this.mantle_left_sidef1a.setRotationPoint(-2.0F, -4.0F, 0.0F);
      this.mantle_left_sidef1a.addBox(0.0F, 0.0F, -3.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_left_sidef1a, 0.0F, 0.0F, -0.31869712F);
      this.shell_left_side_f1b = new ModelRenderer(this, 17, 6);
      this.shell_left_side_f1b.setRotationPoint(0.0F, 0.0F, -3.0F);
      this.shell_left_side_f1b.addBox(-2.0F, -4.0F, -3.0F, 2, 4, 3, 0.0F);
      this.setRotateAngle(this.shell_left_side_f1b, 0.0F, 0.27314404F, 0.0F);
      this.shell_right_side_b1a = new ModelRenderer(this, 28, 20);
      this.shell_right_side_b1a.setRotationPoint(-2.0F, 0.0F, 3.0F);
      this.shell_right_side_b1a.addBox(0.0F, -2.0F, 0.0F, 2, 2, 3, 0.0F);
      this.setRotateAngle(this.shell_right_side_b1a, 0.0F, 0.27314404F, 0.0F);
      this.thorn_left1a = new ModelRenderer(this, 39, 0);
      this.thorn_left1a.setRotationPoint(0.0F, -1.0F, 0.0F);
      this.thorn_left1a.addBox(-1.0F, 0.0F, -3.0F, 1, 1, 3, 0.0F);
      this.setRotateAngle(this.thorn_left1a, 0.0F, 0.0F, -0.3642502F);
      this.thorn_right2a = new ModelRenderer(this, 48, 20);
      this.thorn_right2a.setRotationPoint(0.0F, -1.0F, 0.0F);
      this.thorn_right2a.addBox(0.0F, 0.0F, 0.0F, 1, 1, 3, 0.0F);
      this.setRotateAngle(this.thorn_right2a, 0.0F, 0.0F, 0.3642502F);
      this.thorn_left1b = new ModelRenderer(this, 39, 5);
      this.thorn_left1b.setRotationPoint(-1.0F, 1.0F, -1.0F);
      this.thorn_left1b.addBox(0.0F, 0.0F, -2.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_left1b, -0.091106184F, 0.0F, 0.0F);
      this.thorn_right3c = new ModelRenderer(this, 49, 29);
      this.thorn_right3c.setRotationPoint(1.0F, 1.0F, 1.0F);
      this.thorn_right3c.addBox(-1.0F, 0.0F, 0.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.thorn_right3c, 0.091106184F, 0.0F, 0.0F);
      this.mantle_right_sidef1c = new ModelRenderer(this, 14, 47);
      this.mantle_right_sidef1c.setRotationPoint(-1.0F, 0.0F, 0.0F);
      this.mantle_right_sidef1c.addBox(-2.0F, 0.0F, -3.0F, 2, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_right_sidef1c, 0.0F, 0.0F, -1.0471976F);
      this.shell_right_side_b1b = new ModelRenderer(this, 28, 26);
      this.shell_right_side_b1b.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.shell_right_side_b1b.addBox(0.0F, -4.0F, 0.0F, 2, 4, 3, 0.0F);
      this.setRotateAngle(this.shell_right_side_b1b, 0.0F, 0.27314404F, 0.0F);
      this.mantle_right_main1a = new ModelRenderer(this, -6, 47);
      this.mantle_right_main1a.setRotationPoint(2.0F, -4.0F, 0.0F);
      this.mantle_right_main1a.addBox(-1.0F, 0.0F, -3.0F, 1, 0, 6, 0.0F);
      this.setRotateAngle(this.mantle_right_main1a, 0.0F, 0.0F, 0.31869712F);
      this.mantle_left_sideb1c = new ModelRenderer(this, 25, 40);
      this.mantle_left_sideb1c.setRotationPoint(1.0F, 0.0F, 0.0F);
      this.mantle_left_sideb1c.addBox(0.0F, 0.0F, 0.0F, 2, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_left_sideb1c, 0.0F, 0.0F, 1.0471976F);
      this.mantle_right_sideb1a = new ModelRenderer(this, 19, 47);
      this.mantle_right_sideb1a.setRotationPoint(2.0F, -4.0F, 0.0F);
      this.mantle_right_sideb1a.addBox(-1.0F, 0.0F, 0.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_right_sideb1a, 0.0F, 0.0F, 0.31869712F);
      this.mantle_left_sideb1b = new ModelRenderer(this, 22, 40);
      this.mantle_left_sideb1b.setRotationPoint(1.0F, 0.0F, 0.0F);
      this.mantle_left_sideb1b.addBox(0.0F, 0.0F, 0.0F, 1, 0, 3, 0.0F);
      this.setRotateAngle(this.mantle_left_sideb1b, 0.0F, 0.0F, 0.4098033F);
      this.shell_right_side_f1a = new ModelRenderer(this, 17, 20);
      this.shell_right_side_f1a.setRotationPoint(-2.0F, 0.0F, -3.0F);
      this.shell_right_side_f1a.addBox(0.0F, -2.0F, -3.0F, 2, 2, 3, 0.0F);
      this.setRotateAngle(this.shell_right_side_f1a, 0.0F, -0.27314404F, 0.0F);
      this.shell_right_main1a = new ModelRenderer(this, 0, 20);
      this.shell_right_main1a.setRotationPoint(-0.5F, 24.0F, 0.0F);
      this.shell_right_main1a.addBox(-2.0F, -2.0F, -3.0F, 2, 2, 6, 0.0F);
      this.setRotateAngle(this.shell_right_main1a, 0.0F, 0.0F, -0.13665928F);
      this.shell_left_side_b1a = new ModelRenderer(this, 28, 0);
      this.shell_left_side_b1a.setRotationPoint(2.0F, 0.0F, 3.0F);
      this.shell_left_side_b1a.addBox(-2.0F, -2.0F, 0.0F, 2, 2, 3, 0.0F);
      this.setRotateAngle(this.shell_left_side_b1a, 0.0F, -0.27314404F, 0.0F);
      this.mantle_right_main1b = new ModelRenderer(this, -3, 47);
      this.mantle_right_main1b.setRotationPoint(-1.0F, 0.0F, 0.0F);
      this.mantle_right_main1b.addBox(-1.0F, 0.0F, -3.0F, 1, 0, 6, 0.0F);
      this.setRotateAngle(this.mantle_right_main1b, 0.0F, 0.0F, -0.4098033F);
      this.thorn_right1a.addChild(this.thorn_right1b);
      this.shell_left_main1b.addChild(this.shell_left_side_b1b);
      this.thorn_left3a.addChild(this.thorn_left3c);
      this.shell_right_main1b.addChild(this.shell_right_side_f1b);
      this.mantle_right_main1b.addChild(this.mantle_right_main1c);
      this.mantle_right_sideb1a.addChild(this.mantle_right_sideb1b);
      this.shell_left_main1b.addChild(this.mantle_left_main1a);
      this.shell_left_main1a.addChild(this.shell_left_side_f1a);
      this.thorn_left3a.addChild(this.thorn_left3b);
      this.connectingbit_front1a.addChild(this.connectingbit_front1b);
      this.shell_right_main1b.addChild(this.thorn_right3a);
      this.mantle_right_sidef1a.addChild(this.mantle_left_sidef1b_1);
      this.shell_left_main1b.addChild(this.thorn_left3a);
      this.shell_right_side_f1b.addChild(this.thorn_right1a);
      this.shell_left_side_b1b.addChild(this.mantle_left_sideb1a);
      this.shell_left_main1a.addChild(this.shell_left_main1b);
      this.mantle_left_sidef1b.addChild(this.mantle_left_sidef1c);
      this.shell_right_main1a.addChild(this.shell_right_main1b);
      this.shell_right_side_f1b.addChild(this.mantle_right_sidef1a);
      this.thorn_right3a.addChild(this.thorn_right3b);
      this.mantle_left_sidef1a.addChild(this.mantle_left_sidef1b);
      this.shell_left_side_b1b.addChild(this.thorn_left2a);
      this.mantle_left_main1a.addChild(this.mantle_left_main1b);
      this.mantle_right_sideb1b.addChild(this.mantle_right_sideb1c);
      this.mantle_left_main1b.addChild(this.mantle_left_main1c);
      this.connectingbit_back1a.addChild(this.connectingbit_back1b);
      this.thorn_right2a.addChild(this.thorn_right2b);
      this.thorn_left2a.addChild(this.thorn_left2b);
      this.shell_left_side_f1b.addChild(this.mantle_left_sidef1a);
      this.shell_left_main1b.addChild(this.shell_left_side_f1b);
      this.shell_right_main1a.addChild(this.shell_right_side_b1a);
      this.shell_left_side_f1b.addChild(this.thorn_left1a);
      this.shell_right_side_b1b.addChild(this.thorn_right2a);
      this.thorn_left1a.addChild(this.thorn_left1b);
      this.thorn_right3a.addChild(this.thorn_right3c);
      this.mantle_left_sidef1b_1.addChild(this.mantle_right_sidef1c);
      this.shell_right_main1b.addChild(this.shell_right_side_b1b);
      this.shell_right_main1b.addChild(this.mantle_right_main1a);
      this.mantle_left_sideb1b.addChild(this.mantle_left_sideb1c);
      this.shell_right_side_b1b.addChild(this.mantle_right_sideb1a);
      this.mantle_left_sideb1a.addChild(this.mantle_left_sideb1b);
      this.shell_right_main1a.addChild(this.shell_right_side_f1a);
      this.shell_left_main1a.addChild(this.shell_left_side_b1a);
      this.mantle_right_main1a.addChild(this.mantle_right_main1b);
   }

   public void render(Entity entity, float limbSwing, float limbSwingAngle, float entityTickTime, float rotationYaw, float rotationPitch, float scale) {
      this.connectingbit_back1a.render(scale);
      this.connectingbit_front1a.render(scale);
      this.shell_left_main1a.render(scale);
      this.shell_right_main1a.render(scale);
   }

   public void setRotationAngles(float limbSwing, float limbSwingAngle, float entityTickTime, float rotationYaw, float rotationPitch, float scale, Entity entity) {
      super.setRotationAngles(limbSwing, limbSwingAngle, entityTickTime, rotationYaw, rotationPitch, scale, entity);
   }

   public void setLivingAnimations(EntityLivingBase entity, float swing, float speed, float partialRenderTicks) {
      EntityRockSnot snot = (EntityRockSnot)entity;
      float chomp = MathHelper.sin(((float)snot.ticksExisted + partialRenderTicks) * 0.5F) * 0.8F;
      float chomp2 = MathHelper.sin(((float)snot.ticksExisted + partialRenderTicks) * 0.25F) * 0.6F;
      this.shell_right_main1a.rotateAngleX = 0.0F;
      this.shell_left_main1a.rotateAngleX = 0.0F;
      this.shell_right_main1a.rotateAngleZ = -0.13665928F - this.convertDegtoRad((float)snot.getJawAngle());
      this.shell_left_main1a.rotateAngleZ = 0.13665928F + this.convertDegtoRad((float)snot.getJawAngle());
      this.shell_right_main1a.rotationPointY = 24.0F;
      this.shell_left_main1a.rotationPointY = 24.0F;
      this.shell_right_main1a.rotationPointX = -0.5F;
      this.shell_left_main1a.rotationPointX = 0.5F;
      this.shell_right_main1a.rotationPointZ = 0.0F;
      this.shell_left_main1a.rotationPointZ = 0.0F;
      if(snot.isBeingEaten() && snot.getJawAngle() == 16) {
         this.shell_right_main1a.rotateAngleX = 0.0F - chomp2 * 0.125F;
         this.shell_left_main1a.rotateAngleX = 0.0F + chomp2 * 0.125F;
         this.shell_right_main1a.rotationPointY = 24.0F + chomp2 * 1.5F;
         this.shell_left_main1a.rotationPointY = 24.0F + chomp2 * 1.5F;
         this.shell_right_main1a.rotateAngleZ = -0.13665928F - this.convertDegtoRad((float)snot.getJawAngle()) + chomp * 0.125F;
         this.shell_left_main1a.rotateAngleZ = 0.13665928F + this.convertDegtoRad((float)snot.getJawAngle()) - chomp * 0.125F;
      }

      if(snot.getPearlTimer() > 30 && snot.worldObj.getTotalWorldTime() % 2L == 0L) {
         this.shell_right_main1a.rotationPointX = -0.5F + snot.worldObj.rand.nextFloat() * (float)(120 - snot.getPearlTimer()) * 0.01F;
         this.shell_left_main1a.rotationPointX = 0.5F + snot.worldObj.rand.nextFloat() * (float)(120 - snot.getPearlTimer()) * 0.01F;
         this.shell_right_main1a.rotationPointZ = 0.0F + snot.worldObj.rand.nextFloat() * (float)(120 - snot.getPearlTimer()) * 0.01F;
         this.shell_left_main1a.rotationPointZ = 0.0F + snot.worldObj.rand.nextFloat() * (float)(120 - snot.getPearlTimer()) * 0.01F;
         this.shell_right_main1a.rotationPointY = 24.0F + snot.worldObj.rand.nextFloat() * (float)(120 - snot.getPearlTimer()) * 0.015F;
         this.shell_left_main1a.rotationPointY = 24.0F + snot.worldObj.rand.nextFloat() * (float)(120 - snot.getPearlTimer()) * 0.015F;
      }

      if(snot.getPearlTimer() <= 30 && snot.getPearlTimer() > 10) {
         this.shell_right_main1a.rotateAngleZ = -0.13665928F - this.convertDegtoRad((float)(30 - snot.getPearlTimer()));
         this.shell_left_main1a.rotateAngleZ = 0.13665928F + this.convertDegtoRad((float)(30 - snot.getPearlTimer()));
         this.shell_right_main1a.rotationPointY = 24.0F + (float)(30 - snot.getPearlTimer()) * 0.1F;
         this.shell_left_main1a.rotationPointY = 24.0F + (float)(30 - snot.getPearlTimer()) * 0.1F;
      }

      if(snot.getPearlTimer() <= 10 && snot.getPearlTimer() >= 1) {
         this.shell_right_main1a.rotateAngleZ = -0.13665928F - this.convertDegtoRad(10.0F) - this.convertDegtoRad((float)snot.getPearlTimer());
         this.shell_left_main1a.rotateAngleZ = 0.13665928F + this.convertDegtoRad(10.0F) + this.convertDegtoRad((float)snot.getPearlTimer());
         this.shell_right_main1a.rotationPointY = 25.0F + (float)snot.getPearlTimer() * 0.1F;
         this.shell_left_main1a.rotationPointY = 25.0F + (float)snot.getPearlTimer() * 0.1F;
      }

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
