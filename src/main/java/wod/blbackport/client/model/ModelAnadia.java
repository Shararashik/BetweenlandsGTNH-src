package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import thebetweenlands.client.model.MowzieModelRenderer;
import wod.blbackport.entity.EntityAnadia;

/**
 * Port of the 1.12 ModelAnadia: three head, body and tail sets in one model, the renderer draws one set of each with
 * its own texture (renderHead/renderBody/renderTail). Animations in setLivingAnimations, as in 1.12.
 */
@SideOnly(Side.CLIENT)
public class ModelAnadia extends MowzieModelBaseBL {

   MowzieModelRenderer set1_body_main;
   MowzieModelRenderer set1_head_main;
   MowzieModelRenderer set1_tail_main;
   MowzieModelRenderer set1_body_bass;
   MowzieModelRenderer set1_connectionfix;
   MowzieModelRenderer set1_body_back;
   MowzieModelRenderer set1_dorsalfin1;
   MowzieModelRenderer set1_pectoralfin_left1a;
   MowzieModelRenderer set1_pectoralfin_right1a;
   MowzieModelRenderer set1_pelvicfin_left1;
   MowzieModelRenderer set1_pelvicfin_right1;
   MowzieModelRenderer set1_pectoralfin_left1b;
   MowzieModelRenderer set1_pectoralfin_right1b;
   MowzieModelRenderer set1_head_bass;
   MowzieModelRenderer set1_head_2;
   MowzieModelRenderer set1_jaw;
   MowzieModelRenderer set1_sensorything_left1a;
   MowzieModelRenderer set1_sensorything_left2;
   MowzieModelRenderer set1_sensorything_right1a;
   MowzieModelRenderer set1_sensorything_right2;
   MowzieModelRenderer set1_sensorything_left1b;
   MowzieModelRenderer set1_sensorything_right1b;
   MowzieModelRenderer set1_tail_bass;
   MowzieModelRenderer set1_tail_back;
   MowzieModelRenderer set1_analfin1;
   MowzieModelRenderer set1_caudalfin1;
   MowzieModelRenderer set2_body_main;
   MowzieModelRenderer set2_head_main;
   MowzieModelRenderer set2_tail_main;
   MowzieModelRenderer set2_body_bass;
   MowzieModelRenderer set2_body_back;
   MowzieModelRenderer set2_connectionfix;
   MowzieModelRenderer set2_dorsalfin1;
   MowzieModelRenderer set2_pectoralfin_left1a;
   MowzieModelRenderer set2_pectoralfin_right1a;
   MowzieModelRenderer set2_pelvicfin_left1;
   MowzieModelRenderer set2_pelvicfin_right1;
   MowzieModelRenderer set2_pectoralfin_left1b;
   MowzieModelRenderer set2_pectoralfin_right1b;
   MowzieModelRenderer set2_head_bass;
   MowzieModelRenderer set2_head_2;
   MowzieModelRenderer set2_head_jaw;
   MowzieModelRenderer set2_head_crestleft;
   MowzieModelRenderer set2_head_crestright;
   MowzieModelRenderer set2_sensorything_left2a;
   MowzieModelRenderer set2_sensorything_right2a;
   MowzieModelRenderer set2_sensorything_left1a;
   MowzieModelRenderer set2_sensorything_right1a;
   MowzieModelRenderer set_sensorything_left1b;
   MowzieModelRenderer set2_sensorything_right1b;
   MowzieModelRenderer set2_tail_bass;
   MowzieModelRenderer set2_tail_back;
   MowzieModelRenderer set2_analfin1;
   MowzieModelRenderer set2_caudalfin1;
   MowzieModelRenderer set3_body_main;
   MowzieModelRenderer set3_head_main;
   MowzieModelRenderer set3_tail_main;
   MowzieModelRenderer set3_body_bass;
   MowzieModelRenderer set3_body_mid;
   MowzieModelRenderer set3_connectionfix;
   MowzieModelRenderer set3_dorsalfin1;
   MowzieModelRenderer set3_pectoralfin_left1a;
   MowzieModelRenderer set3_pectoralfin_right1a;
   MowzieModelRenderer set3_body_back;
   MowzieModelRenderer set3_pelvicfin_left1;
   MowzieModelRenderer set3_pelvicfin_right1;
   MowzieModelRenderer set3_pectoralfin_left1b;
   MowzieModelRenderer set3_pectoralfin_right1b;
   MowzieModelRenderer set3_head_bass;
   MowzieModelRenderer set3_head_2;
   MowzieModelRenderer set3_head_side_left;
   MowzieModelRenderer set3_head_side_right;
   MowzieModelRenderer set3_head_3;
   MowzieModelRenderer set3_head_jaw;
   MowzieModelRenderer set3_sensorything_left1a;
   MowzieModelRenderer set3_sensorything_right1a;
   MowzieModelRenderer set3_sensorything_left1b;
   MowzieModelRenderer set3_sensorything_right1b;
   MowzieModelRenderer set3_tail_bass;
   MowzieModelRenderer set3_tail_mid;
   MowzieModelRenderer set3_analfin1;
   MowzieModelRenderer set3_tail_back;
   MowzieModelRenderer set3_caudalfin1;
   private MowzieModelRenderer[] parts;


   public ModelAnadia() {
      this.textureWidth = 64;
      this.textureHeight = 64;
      this.set1_body_main = new MowzieModelRenderer(this, 0, 0);
      this.set1_body_main.setRotationPoint(0.0F, 15.0F, -3.0F);
      this.set1_body_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set1_tail_main = new MowzieModelRenderer(this, 0, 0);
      this.set1_tail_main.setRotationPoint(0.0F, 15.0F, 7.0F);
      this.set1_tail_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set1_pectoralfin_right1a = new MowzieModelRenderer(this, 7, 33);
      this.set1_pectoralfin_right1a.setRotationPoint(-2.0F, 4.0F, 1.0F);
      this.set1_pectoralfin_right1a.addBox(0.0F, 0.0F, 0.0F, 0, 2, 3, 0.0F);
      this.setRotateAngle(this.set1_pectoralfin_right1a, -0.5009095F, -0.63739425F, 0.0F);
      this.set1_connectionfix = new MowzieModelRenderer(this, 0, 13);
      this.set1_connectionfix.setRotationPoint(0.0F, 5.0F, 0.0F);
      this.set1_connectionfix.addBox(-2.0F, 0.0F, -2.0F, 4, 1, 2, 0.0F);
      this.set1_sensorything_right1a = new MowzieModelRenderer(this, 27, 21);
      this.set1_sensorything_right1a.setRotationPoint(-2.5F, 0.0F, -2.0F);
      this.set1_sensorything_right1a.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_sensorything_right1a, 0.0F, 0.22759093F, 0.0F);
      this.set1_sensorything_left1b = new MowzieModelRenderer(this, 22, 24);
      this.set1_sensorything_left1b.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.set1_sensorything_left1b.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_sensorything_left1b, 0.0F, -0.22759093F, 0.0F);
      this.set1_body_bass = new MowzieModelRenderer(this, 0, 0);
      this.set1_body_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set1_body_bass.addBox(-2.0F, 0.0F, 0.0F, 4, 6, 6, 0.0F);
      this.set1_sensorything_left1a = new MowzieModelRenderer(this, 22, 21);
      this.set1_sensorything_left1a.setRotationPoint(2.5F, 0.0F, -2.0F);
      this.set1_sensorything_left1a.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_sensorything_left1a, 0.0F, -0.22759093F, 0.0F);
      this.set1_analfin1 = new MowzieModelRenderer(this, 53, 13);
      this.set1_analfin1.setRotationPoint(0.0F, 4.0F, 2.0F);
      this.set1_analfin1.addBox(0.0F, -1.0F, 0.0F, 0, 3, 4, 0.0F);
      this.setRotateAngle(this.set1_analfin1, -0.22759093F, 0.0F, 0.0F);
      this.set1_body_back = new MowzieModelRenderer(this, 0, 17);
      this.set1_body_back.setRotationPoint(0.0F, 0.0F, 6.0F);
      this.set1_body_back.addBox(-2.0F, 0.0F, 0.0F, 4, 5, 4, 0.0F);
      this.set1_pectoralfin_right1b = new MowzieModelRenderer(this, 7, 37);
      this.set1_pectoralfin_right1b.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.set1_pectoralfin_right1b.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_pectoralfin_right1b, 0.0F, -0.4553564F, 0.0F);
      this.set1_pelvicfin_right1 = new MowzieModelRenderer(this, 5, 27);
      this.set1_pelvicfin_right1.setRotationPoint(-2.0F, 5.0F, 1.0F);
      this.set1_pelvicfin_right1.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_pelvicfin_right1, 0.31869712F, 0.0F, 0.27314404F);
      this.set1_pectoralfin_left1b = new MowzieModelRenderer(this, 0, 37);
      this.set1_pectoralfin_left1b.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.set1_pectoralfin_left1b.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_pectoralfin_left1b, 0.0F, 0.4553564F, 0.0F);
      this.set1_head_2 = new MowzieModelRenderer(this, 22, 10);
      this.set1_head_2.setRotationPoint(0.0F, 0.0F, -4.0F);
      this.set1_head_2.addBox(-2.51F, 0.0F, -2.0F, 5, 4, 2, 0.0F);
      this.setRotateAngle(this.set1_head_2, 0.5009095F, 0.0F, 0.0F);
      this.set1_sensorything_left2 = new MowzieModelRenderer(this, 22, 27);
      this.set1_sensorything_left2.setRotationPoint(2.5F, 2.0F, -2.0F);
      this.set1_sensorything_left2.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_sensorything_left2, 0.0F, -0.4098033F, 0.0F);
      this.set1_tail_bass = new MowzieModelRenderer(this, 42, 0);
      this.set1_tail_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set1_tail_bass.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 4, 0.0F);
      this.setRotateAngle(this.set1_tail_bass, -0.13665928F, 0.0F, 0.0F);
      this.set1_pelvicfin_left1 = new MowzieModelRenderer(this, 0, 27);
      this.set1_pelvicfin_left1.setRotationPoint(2.0F, 5.0F, 1.0F);
      this.set1_pelvicfin_left1.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_pelvicfin_left1, 0.31869712F, 0.0F, -0.27314404F);
      this.set1_caudalfin1 = new MowzieModelRenderer(this, 42, 12);
      this.set1_caudalfin1.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.set1_caudalfin1.addBox(0.0F, -1.0F, 0.0F, 0, 5, 5, 0.0F);
      this.set1_dorsalfin1 = new MowzieModelRenderer(this, 0, 24);
      this.set1_dorsalfin1.setRotationPoint(0.0F, 0.0F, 2.0F);
      this.set1_dorsalfin1.addBox(0.0F, -3.0F, 0.0F, 0, 3, 8, 0.0F);
      this.setRotateAngle(this.set1_dorsalfin1, -0.13665928F, 0.0F, 0.0F);
      this.set1_sensorything_right1b = new MowzieModelRenderer(this, 27, 24);
      this.set1_sensorything_right1b.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.set1_sensorything_right1b.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_sensorything_right1b, 0.0F, 0.22759093F, 0.0F);
      this.set1_pectoralfin_left1a = new MowzieModelRenderer(this, 0, 33);
      this.set1_pectoralfin_left1a.setRotationPoint(2.0F, 4.0F, 1.0F);
      this.set1_pectoralfin_left1a.addBox(0.0F, 0.0F, 0.0F, 0, 2, 3, 0.0F);
      this.setRotateAngle(this.set1_pectoralfin_left1a, -0.5009095F, 0.63739425F, 0.0F);
      this.set1_head_bass = new MowzieModelRenderer(this, 22, 0);
      this.set1_head_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set1_head_bass.addBox(-2.5F, 0.0F, -4.0F, 5, 5, 4, 0.0F);
      this.setRotateAngle(this.set1_head_bass, 0.3642502F, 0.0F, 0.0F);
      this.set1_jaw = new MowzieModelRenderer(this, 22, 17);
      this.set1_jaw.setRotationPoint(0.0F, 5.0F, -4.0F);
      this.set1_jaw.addBox(-2.0F, -1.0F, -4.0F, 4, 1, 4, 0.0F);
      this.setRotateAngle(this.set1_jaw, -0.63739425F, 0.0F, 0.0F);
      this.set1_sensorything_right2 = new MowzieModelRenderer(this, 27, 27);
      this.set1_sensorything_right2.setRotationPoint(-2.5F, 2.0F, -2.0F);
      this.set1_sensorything_right2.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set1_sensorything_right2, 0.0F, 0.4098033F, 0.0F);
      this.set1_tail_back = new MowzieModelRenderer(this, 42, 9);
      this.set1_tail_back.setRotationPoint(0.0F, 0.0F, 4.0F);
      this.set1_tail_back.addBox(-1.0F, 0.0F, -1.0F, 2, 3, 4, 0.0F);
      this.setRotateAngle(this.set1_tail_back, 0.091106184F, 0.0F, 0.0F);
      this.set1_head_main = new MowzieModelRenderer(this, 0, 0);
      this.set1_head_main.setRotationPoint(0.0F, 15.0F, -3.0F);
      this.set1_head_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set1_body_bass.addChild(this.set1_pectoralfin_right1a);
      this.set1_body_bass.addChild(this.set1_connectionfix);
      this.set1_head_2.addChild(this.set1_sensorything_right1a);
      this.set1_sensorything_left1a.addChild(this.set1_sensorything_left1b);
      this.set1_body_main.addChild(this.set1_body_bass);
      this.set1_head_2.addChild(this.set1_sensorything_left1a);
      this.set1_tail_bass.addChild(this.set1_analfin1);
      this.set1_body_bass.addChild(this.set1_body_back);
      this.set1_pectoralfin_right1a.addChild(this.set1_pectoralfin_right1b);
      this.set1_body_back.addChild(this.set1_pelvicfin_right1);
      this.set1_pectoralfin_left1a.addChild(this.set1_pectoralfin_left1b);
      this.set1_head_bass.addChild(this.set1_head_2);
      this.set1_head_2.addChild(this.set1_sensorything_left2);
      this.set1_tail_main.addChild(this.set1_tail_bass);
      this.set1_body_back.addChild(this.set1_pelvicfin_left1);
      this.set1_tail_back.addChild(this.set1_caudalfin1);
      this.set1_body_bass.addChild(this.set1_dorsalfin1);
      this.set1_sensorything_right1a.addChild(this.set1_sensorything_right1b);
      this.set1_body_bass.addChild(this.set1_pectoralfin_left1a);
      this.set1_head_main.addChild(this.set1_head_bass);
      this.set1_head_bass.addChild(this.set1_jaw);
      this.set1_head_2.addChild(this.set1_sensorything_right2);
      this.set1_tail_bass.addChild(this.set1_tail_back);
      this.set2_tail_back = new MowzieModelRenderer(this, 48, 8);
      this.set2_tail_back.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.set2_tail_back.addBox(-1.0F, 0.0F, -1.0F, 2, 3, 3, 0.0F);
      this.setRotateAngle(this.set2_tail_back, 0.13665928F, 0.0F, 0.0F);
      this.set2_pelvicfin_left1 = new MowzieModelRenderer(this, 0, 21);
      this.set2_pelvicfin_left1.setRotationPoint(2.0F, 5.0F, 0.0F);
      this.set2_pelvicfin_left1.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set2_pelvicfin_left1, 0.3642502F, 0.0F, -0.4098033F);
      this.set2_sensorything_right2a = new MowzieModelRenderer(this, 31, 16);
      this.set2_sensorything_right2a.setRotationPoint(-2.5F, 0.0F, -2.0F);
      this.set2_sensorything_right2a.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set2_sensorything_right2a, 0.0F, 0.18203785F, 0.0F);
      this.set2_analfin1 = new MowzieModelRenderer(this, 48, 19);
      this.set2_analfin1.setRotationPoint(0.0F, 4.0F, 1.0F);
      this.set2_analfin1.addBox(0.0F, -1.0F, 0.0F, 0, 2, 3, 0.0F);
      this.setRotateAngle(this.set2_analfin1, -0.27314404F, 0.0F, 0.0F);
      this.set2_pectoralfin_left1b = new MowzieModelRenderer(this, 0, 29);
      this.set2_pectoralfin_left1b.setRotationPoint(0.0F, 2.0F, 0.0F);
      this.set2_pectoralfin_left1b.addBox(0.0F, 0.0F, 0.0F, 0, 2, 3, 0.0F);
      this.setRotateAngle(this.set2_pectoralfin_left1b, 0.0F, 0.0F, -0.4098033F);
      this.set2_body_back = new MowzieModelRenderer(this, 0, 15);
      this.set2_body_back.setRotationPoint(0.0F, 0.0F, 8.0F);
      this.set2_body_back.addBox(-2.0F, 0.0F, 0.0F, 4, 5, 2, 0.0F);
      this.set2_pelvicfin_right1 = new MowzieModelRenderer(this, 5, 21);
      this.set2_pelvicfin_right1.setRotationPoint(-2.0F, 5.0F, 0.0F);
      this.set2_pelvicfin_right1.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set2_pelvicfin_right1, 0.3642502F, 0.0F, 0.4098033F);
      this.set2_head_crestright = new MowzieModelRenderer(this, 33, 33);
      this.set2_head_crestright.setRotationPoint(-2.5F, 0.0F, -1.0F);
      this.set2_head_crestright.addBox(-1.0F, 0.0F, -2.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.set2_head_crestright, 0.0F, 0.0F, -0.18203785F);
      this.set2_pectoralfin_right1b = new MowzieModelRenderer(this, 7, 29);
      this.set2_pectoralfin_right1b.setRotationPoint(0.0F, 2.0F, 0.0F);
      this.set2_pectoralfin_right1b.addBox(0.0F, 0.0F, 0.0F, 0, 2, 3, 0.0F);
      this.setRotateAngle(this.set2_pectoralfin_right1b, 0.0F, 0.0F, 0.4098033F);
      this.set2_tail_main = new MowzieModelRenderer(this, 0, 0);
      this.set2_tail_main.setRotationPoint(0.0F, 15.0F, 7.0F);
      this.set2_tail_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set2_head_bass = new MowzieModelRenderer(this, 26, 0);
      this.set2_head_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set2_head_bass.addBox(-2.5F, 0.0F, -5.0F, 5, 5, 5, 0.0F);
      this.setRotateAngle(this.set2_head_bass, 0.3642502F, 0.0F, 0.0F);
      this.set2_head_jaw = new MowzieModelRenderer(this, 26, 21);
      this.set2_head_jaw.setRotationPoint(0.0F, 5.0F, -5.0F);
      this.set2_head_jaw.addBox(-2.0F, -4.0F, 0.0F, 4, 4, 1, 0.0F);
      this.setRotateAngle(this.set2_head_jaw, 0.8196066F, 0.0F, 0.0F);
      this.set2_pectoralfin_right1a = new MowzieModelRenderer(this, 7, 27);
      this.set2_pectoralfin_right1a.setRotationPoint(-2.0F, 5.0F, 1.0F);
      this.set2_pectoralfin_right1a.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set2_pectoralfin_right1a, 0.22759093F, 0.13665928F, 0.91053826F);
      this.set2_connectionfix = new MowzieModelRenderer(this, 13, 15);
      this.set2_connectionfix.setRotationPoint(0.0F, 5.0F, 0.0F);
      this.set2_connectionfix.addBox(-2.0F, 0.0F, -2.0F, 4, 1, 2, 0.0F);
      this.set2_body_bass = new MowzieModelRenderer(this, 0, 0);
      this.set2_body_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set2_body_bass.addBox(-2.0F, 0.0F, 0.0F, 4, 6, 8, 0.0F);
      this.set2_tail_bass = new MowzieModelRenderer(this, 48, 0);
      this.set2_tail_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set2_tail_bass.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 3, 0.0F);
      this.setRotateAngle(this.set2_tail_bass, -0.13665928F, 0.0F, 0.0F);
      this.set2_sensorything_right1b = new MowzieModelRenderer(this, 30, 30);
      this.set2_sensorything_right1b.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.set2_sensorything_right1b.addBox(-3.0F, 0.0F, -2.0F, 3, 0, 2, 0.0F);
      this.setRotateAngle(this.set2_sensorything_right1b, -0.22759093F, 0.0F, 0.0F);
      this.set2_body_main = new MowzieModelRenderer(this, 0, 0);
      this.set2_body_main.setRotationPoint(0.0F, 15.0F, -3.0F);
      this.set2_body_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set2_head_2 = new MowzieModelRenderer(this, 26, 11);
      this.set2_head_2.setRotationPoint(0.0F, 0.0F, -5.0F);
      this.set2_head_2.addBox(-2.51F, 0.0F, -2.0F, 5, 4, 2, 0.0F);
      this.setRotateAngle(this.set2_head_2, 0.5009095F, 0.0F, 0.0F);
      this.set2_sensorything_left1a = new MowzieModelRenderer(this, 25, 27);
      this.set2_sensorything_left1a.setRotationPoint(0.0F, -4.0F, 0.0F);
      this.set2_sensorything_left1a.addBox(0.0F, 0.0F, -2.0F, 2, 0, 2, 0.0F);
      this.setRotateAngle(this.set2_sensorything_left1a, 0.63739425F, 0.0F, 0.0F);
      this.set2_pectoralfin_left1a = new MowzieModelRenderer(this, 0, 27);
      this.set2_pectoralfin_left1a.setRotationPoint(2.0F, 5.0F, 1.0F);
      this.set2_pectoralfin_left1a.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set2_pectoralfin_left1a, 0.22759093F, -0.13665928F, -0.91053826F);
      this.set2_head_crestleft = new MowzieModelRenderer(this, 26, 33);
      this.set2_head_crestleft.setRotationPoint(2.5F, 0.0F, -1.0F);
      this.set2_head_crestleft.addBox(0.0F, 0.0F, -2.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.set2_head_crestleft, 0.0F, 0.0F, 0.18203785F);
      this.set_sensorything_left1b = new MowzieModelRenderer(this, 30, 27);
      this.set_sensorything_left1b.setRotationPoint(0.0F, 0.0F, -2.0F);
      this.set_sensorything_left1b.addBox(0.0F, 0.0F, -2.0F, 3, 0, 2, 0.0F);
      this.setRotateAngle(this.set_sensorything_left1b, -0.31869712F, 0.0F, 0.0F);
      this.set2_head_main = new MowzieModelRenderer(this, 0, 0);
      this.set2_head_main.setRotationPoint(0.0F, 15.0F, -3.0F);
      this.set2_head_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set2_sensorything_right1a = new MowzieModelRenderer(this, 25, 30);
      this.set2_sensorything_right1a.setRotationPoint(0.0F, -4.0F, 0.0F);
      this.set2_sensorything_right1a.addBox(-2.0F, 0.0F, -2.0F, 2, 0, 2, 0.0F);
      this.setRotateAngle(this.set2_sensorything_right1a, 0.5462881F, 0.0F, 0.0F);
      this.set2_sensorything_left2a = new MowzieModelRenderer(this, 26, 16);
      this.set2_sensorything_left2a.setRotationPoint(2.5F, 0.0F, -2.0F);
      this.set2_sensorything_left2a.addBox(0.0F, 0.0F, -2.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set2_sensorything_left2a, 0.0F, -0.18203785F, 0.0F);
      this.set2_caudalfin1 = new MowzieModelRenderer(this, 48, 9);
      this.set2_caudalfin1.setRotationPoint(0.0F, 0.0F, 2.0F);
      this.set2_caudalfin1.addBox(0.0F, -1.0F, 0.0F, 0, 6, 6, 0.0F);
      this.setRotateAngle(this.set2_caudalfin1, -0.091106184F, 0.0F, 0.0F);
      this.set2_dorsalfin1 = new MowzieModelRenderer(this, 0, 21);
      this.set2_dorsalfin1.setRotationPoint(0.0F, 0.0F, 5.0F);
      this.set2_dorsalfin1.addBox(0.0F, -2.0F, 0.0F, 0, 2, 5, 0.0F);
      this.setRotateAngle(this.set2_dorsalfin1, -0.13665928F, 0.0F, 0.0F);
      this.set2_tail_bass.addChild(this.set2_tail_back);
      this.set2_body_back.addChild(this.set2_pelvicfin_left1);
      this.set2_head_2.addChild(this.set2_sensorything_right2a);
      this.set2_tail_bass.addChild(this.set2_analfin1);
      this.set2_pectoralfin_left1a.addChild(this.set2_pectoralfin_left1b);
      this.set2_body_bass.addChild(this.set2_body_back);
      this.set2_body_back.addChild(this.set2_pelvicfin_right1);
      this.set2_head_bass.addChild(this.set2_head_crestright);
      this.set2_pectoralfin_right1a.addChild(this.set2_pectoralfin_right1b);
      this.set2_head_main.addChild(this.set2_head_bass);
      this.set2_head_bass.addChild(this.set2_head_jaw);
      this.set2_body_bass.addChild(this.set2_pectoralfin_right1a);
      this.set2_body_bass.addChild(this.set2_connectionfix);
      this.set2_body_main.addChild(this.set2_body_bass);
      this.set2_tail_main.addChild(this.set2_tail_bass);
      this.set2_sensorything_right1a.addChild(this.set2_sensorything_right1b);
      this.set2_head_bass.addChild(this.set2_head_2);
      this.set2_head_jaw.addChild(this.set2_sensorything_left1a);
      this.set2_body_bass.addChild(this.set2_pectoralfin_left1a);
      this.set2_head_bass.addChild(this.set2_head_crestleft);
      this.set2_sensorything_left1a.addChild(this.set_sensorything_left1b);
      this.set2_head_jaw.addChild(this.set2_sensorything_right1a);
      this.set2_head_2.addChild(this.set2_sensorything_left2a);
      this.set2_tail_back.addChild(this.set2_caudalfin1);
      this.set2_body_bass.addChild(this.set2_dorsalfin1);
      this.set3_head_3 = new MowzieModelRenderer(this, 22, 20);
      this.set3_head_3.setRotationPoint(0.0F, -5.0F, -3.0F);
      this.set3_head_3.addBox(-2.01F, 0.0F, -2.0F, 4, 4, 2, 0.0F);
      this.setRotateAngle(this.set3_head_3, 0.5009095F, 0.0F, 0.0F);
      this.set3_sensorything_left1b = new MowzieModelRenderer(this, 22, 27);
      this.set3_sensorything_left1b.setRotationPoint(0.0F, 1.0F, 0.0F);
      this.set3_sensorything_left1b.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set3_sensorything_left1b, 0.0F, 0.0F, 0.5462881F);
      this.set3_body_back = new MowzieModelRenderer(this, 0, 19);
      this.set3_body_back.setRotationPoint(0.0F, 0.0F, 4.0F);
      this.set3_body_back.addBox(-2.0F, 0.0F, 0.0F, 4, 4, 4, 0.0F);
      this.set3_sensorything_left1a = new MowzieModelRenderer(this, 22, 26);
      this.set3_sensorything_left1a.setRotationPoint(2.0F, 0.0F, -2.0F);
      this.set3_sensorything_left1a.addBox(0.0F, 0.0F, 0.0F, 0, 1, 1, 0.0F);
      this.setRotateAngle(this.set3_sensorything_left1a, 0.0F, 0.0F, -0.8651597F);
      this.set3_body_mid = new MowzieModelRenderer(this, 0, 9);
      this.set3_body_mid.setRotationPoint(0.0F, 0.0F, 2.0F);
      this.set3_body_mid.addBox(-2.0F, 0.0F, 0.0F, 4, 5, 4, 0.0F);
      this.set3_pectoralfin_left1a = new MowzieModelRenderer(this, 0, 40);
      this.set3_pectoralfin_left1a.setRotationPoint(2.0F, 5.0F, 1.0F);
      this.set3_pectoralfin_left1a.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set3_pectoralfin_left1a, 0.4553564F, 0.0F, -0.4098033F);
      this.set3_connectionfix = new MowzieModelRenderer(this, 0, 28);
      this.set3_connectionfix.setRotationPoint(0.0F, 5.0F, 0.0F);
      this.set3_connectionfix.addBox(-2.0F, 0.0F, -2.0F, 4, 1, 2, 0.0F);
      this.set3_pectoralfin_right1b = new MowzieModelRenderer(this, 5, 44);
      this.set3_pectoralfin_right1b.setRotationPoint(0.0F, 2.0F, 0.0F);
      this.set3_pectoralfin_right1b.addBox(0.0F, 0.0F, 0.0F, 0, 3, 2, 0.0F);
      this.setRotateAngle(this.set3_pectoralfin_right1b, 0.0F, 0.0F, 0.3642502F);
      this.set3_analfin1 = new MowzieModelRenderer(this, 0, 30);
      this.set3_analfin1.setRotationPoint(0.0F, 3.0F, 1.0F);
      this.set3_analfin1.addBox(0.0F, 0.0F, 0.0F, 0, 3, 5, 0.0F);
      this.setRotateAngle(this.set3_analfin1, -0.13665928F, 0.0F, 0.0F);
      this.set3_pelvicfin_right1 = new MowzieModelRenderer(this, 5, 30);
      this.set3_pelvicfin_right1.setRotationPoint(-2.0F, 4.0F, 0.0F);
      this.set3_pelvicfin_right1.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set3_pelvicfin_right1, 0.5009095F, 0.0F, 0.3642502F);
      this.set3_pectoralfin_left1b = new MowzieModelRenderer(this, 5, 40);
      this.set3_pectoralfin_left1b.setRotationPoint(0.0F, 2.0F, 0.0F);
      this.set3_pectoralfin_left1b.addBox(0.0F, 0.0F, 0.0F, 0, 3, 2, 0.0F);
      this.setRotateAngle(this.set3_pectoralfin_left1b, 0.0F, 0.0F, -0.3642502F);
      this.set3_tail_main = new MowzieModelRenderer(this, 0, 0);
      this.set3_tail_main.setRotationPoint(0.0F, 15.0F, 7.0F);
      this.set3_tail_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set3_sensorything_right1a = new MowzieModelRenderer(this, 27, 26);
      this.set3_sensorything_right1a.setRotationPoint(-2.0F, 0.0F, -2.0F);
      this.set3_sensorything_right1a.addBox(0.0F, 0.0F, 0.0F, 0, 1, 1, 0.0F);
      this.setRotateAngle(this.set3_sensorything_right1a, 0.0F, 0.0F, 0.8651597F);
      this.set3_dorsalfin1 = new MowzieModelRenderer(this, 0, 29);
      this.set3_dorsalfin1.setRotationPoint(0.0F, 0.0F, 10.0F);
      this.set3_dorsalfin1.addBox(0.0F, -2.0F, -10.0F, 0, 2, 10, 0.0F);
      this.setRotateAngle(this.set3_dorsalfin1, 0.091106184F, 0.0F, 0.0F);
      this.set3_tail_mid = new MowzieModelRenderer(this, 42, 9);
      this.set3_tail_mid.setRotationPoint(0.0F, 0.0F, 4.0F);
      this.set3_tail_mid.addBox(-1.0F, 0.0F, 0.0F, 2, 3, 4, 0.0F);
      this.setRotateAngle(this.set3_tail_mid, -0.13665928F, 0.0F, 0.0F);
      this.set3_head_main = new MowzieModelRenderer(this, 0, 0);
      this.set3_head_main.setRotationPoint(0.0F, 15.0F, -3.0F);
      this.set3_head_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set3_head_jaw = new MowzieModelRenderer(this, 22, 32);
      this.set3_head_jaw.setRotationPoint(0.0F, 0.0F, -3.0F);
      this.set3_head_jaw.addBox(-2.0F, -1.0F, -4.0F, 4, 1, 4, 0.0F);
      this.setRotateAngle(this.set3_head_jaw, -0.68294734F, 0.0F, 0.0F);
      this.set3_head_side_right = new MowzieModelRenderer(this, 29, 38);
      this.set3_head_side_right.setRotationPoint(-2.5F, 5.0F, -4.0F);
      this.set3_head_side_right.addBox(0.0F, 0.0F, 0.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.set3_head_side_right, 0.0F, 0.0F, -0.18203785F);
      this.set3_head_2 = new MowzieModelRenderer(this, 22, 10);
      this.set3_head_2.setRotationPoint(0.0F, 5.0F, -4.0F);
      this.set3_head_2.addBox(-2.0F, -5.0F, -3.0F, 4, 5, 4, 0.0F);
      this.setRotateAngle(this.set3_head_2, -0.18203785F, 0.0F, 0.0F);
      this.set3_tail_back = new MowzieModelRenderer(this, 42, 17);
      this.set3_tail_back.setRotationPoint(0.0F, 3.0F, 4.0F);
      this.set3_tail_back.addBox(-0.5F, -3.0F, 0.0F, 1, 3, 3, 0.0F);
      this.setRotateAngle(this.set3_tail_back, 0.13665928F, 0.0F, 0.0F);
      this.set3_head_bass = new MowzieModelRenderer(this, 22, 0);
      this.set3_head_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set3_head_bass.addBox(-2.5F, 0.0F, -4.0F, 5, 5, 4, 0.0F);
      this.setRotateAngle(this.set3_head_bass, 0.3642502F, 0.0F, 0.0F);
      this.set3_sensorything_right1b = new MowzieModelRenderer(this, 27, 27);
      this.set3_sensorything_right1b.setRotationPoint(0.0F, 1.0F, 0.0F);
      this.set3_sensorything_right1b.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set3_sensorything_right1b, 0.0F, 0.0F, -0.5462881F);
      this.set3_pelvicfin_left1 = new MowzieModelRenderer(this, 0, 30);
      this.set3_pelvicfin_left1.setRotationPoint(2.0F, 4.0F, 0.0F);
      this.set3_pelvicfin_left1.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set3_pelvicfin_left1, 0.5009095F, 0.0F, -0.3642502F);
      this.set3_pectoralfin_right1a = new MowzieModelRenderer(this, 0, 44);
      this.set3_pectoralfin_right1a.setRotationPoint(-2.0F, 5.0F, 1.0F);
      this.set3_pectoralfin_right1a.addBox(0.0F, 0.0F, 0.0F, 0, 2, 2, 0.0F);
      this.setRotateAngle(this.set3_pectoralfin_right1a, 0.4553564F, 0.0F, 0.4098033F);
      this.set3_tail_bass = new MowzieModelRenderer(this, 42, 0);
      this.set3_tail_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set3_tail_bass.addBox(-1.5F, 0.0F, 0.0F, 3, 4, 4, 0.0F);
      this.setRotateAngle(this.set3_tail_bass, -0.13665928F, 0.0F, 0.0F);
      this.set3_body_bass = new MowzieModelRenderer(this, 0, 0);
      this.set3_body_bass.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.set3_body_bass.addBox(-2.0F, 0.0F, 0.0F, 4, 6, 2, 0.0F);
      this.set3_body_main = new MowzieModelRenderer(this, 0, 0);
      this.set3_body_main.setRotationPoint(0.0F, 15.0F, -3.0F);
      this.set3_body_main.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
      this.set3_head_side_left = new MowzieModelRenderer(this, 22, 38);
      this.set3_head_side_left.setRotationPoint(2.5F, 5.0F, -4.0F);
      this.set3_head_side_left.addBox(-1.0F, 0.0F, 0.0F, 1, 1, 2, 0.0F);
      this.setRotateAngle(this.set3_head_side_left, 0.0F, 0.0F, 0.18203785F);
      this.set3_caudalfin1 = new MowzieModelRenderer(this, 42, 17);
      this.set3_caudalfin1.setRotationPoint(0.0F, 0.0F, 3.0F);
      this.set3_caudalfin1.addBox(0.0F, -4.0F, 0.0F, 0, 5, 7, 0.0F);
      this.setRotateAngle(this.set3_caudalfin1, 0.13665928F, 0.0F, 0.0F);
      this.set3_head_2.addChild(this.set3_head_3);
      this.set3_sensorything_left1a.addChild(this.set3_sensorything_left1b);
      this.set3_body_mid.addChild(this.set3_body_back);
      this.set3_head_3.addChild(this.set3_sensorything_left1a);
      this.set3_body_bass.addChild(this.set3_body_mid);
      this.set3_body_bass.addChild(this.set3_pectoralfin_left1a);
      this.set3_body_bass.addChild(this.set3_connectionfix);
      this.set3_pectoralfin_right1a.addChild(this.set3_pectoralfin_right1b);
      this.set3_tail_bass.addChild(this.set3_analfin1);
      this.set3_body_back.addChild(this.set3_pelvicfin_right1);
      this.set3_pectoralfin_left1a.addChild(this.set3_pectoralfin_left1b);
      this.set3_head_3.addChild(this.set3_sensorything_right1a);
      this.set3_body_bass.addChild(this.set3_dorsalfin1);
      this.set3_tail_bass.addChild(this.set3_tail_mid);
      this.set3_head_2.addChild(this.set3_head_jaw);
      this.set3_head_bass.addChild(this.set3_head_side_right);
      this.set3_head_bass.addChild(this.set3_head_2);
      this.set3_tail_mid.addChild(this.set3_tail_back);
      this.set3_head_main.addChild(this.set3_head_bass);
      this.set3_sensorything_right1a.addChild(this.set3_sensorything_right1b);
      this.set3_body_back.addChild(this.set3_pelvicfin_left1);
      this.set3_body_bass.addChild(this.set3_pectoralfin_right1a);
      this.set3_tail_main.addChild(this.set3_tail_bass);
      this.set3_body_main.addChild(this.set3_body_bass);
      this.set3_head_bass.addChild(this.set3_head_side_left);
      this.set3_tail_back.addChild(this.set3_caudalfin1);
      this.parts = new MowzieModelRenderer[]{this.set1_body_main, this.set1_head_main, this.set1_tail_main, this.set1_body_bass, this.set1_connectionfix, this.set1_body_back, this.set1_dorsalfin1, this.set1_pectoralfin_left1a, this.set1_pectoralfin_right1a, this.set1_pelvicfin_left1, this.set1_pelvicfin_right1, this.set1_pectoralfin_left1b, this.set1_pectoralfin_right1b, this.set1_head_bass, this.set1_head_2, this.set1_jaw, this.set1_sensorything_left1a, this.set1_sensorything_left2, this.set1_sensorything_right1a, this.set1_sensorything_right2, this.set1_sensorything_left1b, this.set1_sensorything_right1b, this.set1_tail_bass, this.set1_tail_back, this.set1_analfin1, this.set1_caudalfin1, this.set2_body_main, this.set2_head_main, this.set2_tail_main, this.set2_body_bass, this.set2_body_back, this.set2_connectionfix, this.set2_dorsalfin1, this.set2_pectoralfin_left1a, this.set2_pectoralfin_right1a, this.set2_pelvicfin_left1, this.set2_pelvicfin_right1, this.set2_pectoralfin_left1b, this.set2_pectoralfin_right1b, this.set2_head_bass, this.set2_head_2, this.set2_head_jaw, this.set2_head_crestleft, this.set2_head_crestright, this.set2_sensorything_left2a, this.set2_sensorything_right2a, this.set2_sensorything_left1a, this.set2_sensorything_right1a, this.set_sensorything_left1b, this.set2_sensorything_right1b, this.set2_tail_bass, this.set2_tail_back, this.set2_analfin1, this.set2_caudalfin1, this.set3_body_main, this.set3_head_main, this.set3_tail_main, this.set3_body_bass, this.set3_body_mid, this.set3_connectionfix, this.set3_dorsalfin1, this.set3_pectoralfin_left1a, this.set3_pectoralfin_right1a, this.set3_body_back, this.set3_pelvicfin_left1, this.set3_pelvicfin_right1, this.set3_pectoralfin_left1b, this.set3_pectoralfin_right1b, this.set3_head_bass, this.set3_head_2, this.set3_head_side_left, this.set3_head_side_right, this.set3_head_3, this.set3_head_jaw, this.set3_sensorything_left1a, this.set3_sensorything_right1a, this.set3_sensorything_left1b, this.set3_sensorything_right1b, this.set3_tail_bass, this.set3_tail_mid, this.set3_analfin1, this.set3_tail_back, this.set3_caudalfin1};
      this.setInitPose();
   }

   public void setLivingAnimations(EntityLivingBase entity, float swing, float speed, float partialRenderTicks) {
      EntityAnadia anadia = (EntityAnadia)entity;
      this.setToInitPose();
      float frame = (float)anadia.ticksExisted + partialRenderTicks;
      if(false) { // 1.12 isAIDisabled
         swing = 0.0F;
         speed = 0.0F;
         frame = 0.0F;
      }

      switch(anadia.getHeadType().ordinal()) {
      case 0:
      default:
         this.walk(this.set1_jaw, (1.5F - anadia.getFishSize()) * 0.25F, 0.35F, false, 0.0F, 0.0F, frame, 1.0F - speed);
         break;
      case 1:
         this.walk(this.set2_head_jaw, (1.5F - anadia.getFishSize()) * 0.25F, 0.35F, false, 0.0F, 0.0F, frame, 1.0F - speed);
         break;
      case 2:
         this.walk(this.set3_head_jaw, (1.5F - anadia.getFishSize()) * 0.25F, 0.35F, false, 0.0F, 0.0F, frame, 1.0F - speed);
      }

      switch(anadia.getTailType().ordinal()) {
      case 0:
      default:
         this.swing(this.set1_tail_bass, 0.5F, 0.5F, false, 0.0F, 0.0F, frame, 0.0625F + speed);
         this.swing(this.set1_tail_back, 0.5F, 0.5F, false, 1.0F, 0.0F, frame, 0.0625F + speed);
         this.swing(this.set1_caudalfin1, 0.5F, 0.5F, false, 2.0F, 0.0F, frame, 0.0625F + speed);
         break;
      case 1:
         this.swing(this.set2_tail_bass, 0.75F, 0.35F, false, 0.0F, 0.0F, frame, 0.0625F + speed);
         this.swing(this.set2_tail_back, 0.75F, 0.35F, false, 1.0F, 0.0F, frame, 0.0625F + speed);
         this.swing(this.set2_caudalfin1, 0.75F, 0.35F, false, 2.0F, 0.0F, frame, 0.0625F + speed);
         break;
      case 2:
         this.swing(this.set3_tail_bass, 1.0F, 0.25F, false, 0.0F, 0.0F, frame, 0.0625F + speed);
         this.swing(this.set3_tail_back, 1.0F, 0.25F, false, 1.0F, 0.0F, frame, 0.0625F + speed);
         this.swing(this.set3_caudalfin1, 1.0F, 0.25F, false, 2.0F, 0.0F, frame, 0.0625F + speed);
      }

      switch(anadia.getBodyType().ordinal()) {
      case 0:
      default:
         this.swing(this.set1_pelvicfin_left1, 0.25F, 0.5F, false, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set1_pelvicfin_right1, 0.25F, 0.5F, true, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set1_pectoralfin_left1a, 0.25F, 0.5F, true, 1.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set1_pectoralfin_left1b, 0.25F, 0.5F, true, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set1_pectoralfin_right1a, 0.25F, 0.5F, false, 1.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set1_pectoralfin_right1b, 0.25F, 0.5F, false, 2.0F, 0.0F, frame, 0.125F + speed);
         this.walk(this.set1_pectoralfin_left1a, 0.25F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.walk(this.set1_pectoralfin_right1a, 0.25F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.flap(this.set1_pectoralfin_left1a, 0.25F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.flap(this.set1_pectoralfin_right1a, 0.25F, 0.5F, true, 0.0F, 0.0F, frame, 0.125F + speed);
         break;
      case 1:
         this.swing(this.set2_pelvicfin_left1, 0.5F, 0.5F, false, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set2_pelvicfin_right1, 0.5F, 0.5F, true, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set2_pectoralfin_left1a, 0.5F, 0.5F, true, 1.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set2_pectoralfin_left1b, 0.5F, 0.5F, true, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set2_pectoralfin_right1a, 0.5F, 0.5F, false, 1.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set2_pectoralfin_right1b, 0.5F, 0.5F, false, 2.0F, 0.0F, frame, 0.125F + speed);
         this.walk(this.set2_pectoralfin_left1a, 0.5F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.walk(this.set2_pectoralfin_right1a, 0.5F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.flap(this.set2_pectoralfin_left1a, 0.5F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.flap(this.set2_pectoralfin_right1a, 0.5F, 0.5F, true, 0.0F, 0.0F, frame, 0.125F + speed);
         break;
      case 2:
         this.swing(this.set3_pelvicfin_left1, 0.5F, 0.5F, false, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set3_pelvicfin_right1, 0.5F, 0.5F, true, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set3_pectoralfin_left1a, 0.5F, 0.5F, true, 1.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set3_pectoralfin_left1b, 0.5F, 0.5F, true, 2.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set3_pectoralfin_right1a, 0.5F, 0.5F, false, 1.0F, 0.0F, frame, 0.125F + speed);
         this.swing(this.set3_pectoralfin_right1b, 0.5F, 0.5F, false, 2.0F, 0.0F, frame, 0.125F + speed);
         this.walk(this.set3_pectoralfin_left1a, 0.5F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.walk(this.set3_pectoralfin_right1a, 0.5F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.flap(this.set3_pectoralfin_left1a, 0.5F, 0.5F, false, 0.0F, 0.0F, frame, 0.125F + speed);
         this.flap(this.set3_pectoralfin_right1a, 0.5F, 0.5F, true, 0.0F, 0.0F, frame, 0.125F + speed);
      }

   }

   public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {}

   public void renderHead(EntityAnadia.HeadPart headType, float scale) {
      switch(headType.ordinal()) {
      case 0:
      default:
         this.set1_head_main.render(scale);
         break;
      case 1:
         this.set2_head_main.render(scale);
         break;
      case 2:
         this.set3_head_main.render(scale);
      }

   }

   public void renderBody(EntityAnadia.BodyPart bodyType, float scale) {
      switch(bodyType.ordinal()) {
      case 0:
      default:
         this.set1_body_main.render(scale);
         break;
      case 1:
         this.set2_body_main.render(scale);
         break;
      case 2:
         this.set3_body_main.render(scale);
      }

   }

   public void renderTail(EntityAnadia.TailPart tailType, float scale) {
      switch(tailType.ordinal()) {
      case 0:
      default:
         this.set1_tail_main.render(scale);
         break;
      case 1:
         this.set2_tail_main.render(scale);
         break;
      case 2:
         this.set3_tail_main.render(scale);
      }

   }

   public void setRotateAngle(MowzieModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
