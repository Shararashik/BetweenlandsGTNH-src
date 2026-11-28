package wod.blbackport.client.model.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Port of the 3.9.6 ModelWeedwoodShield (decompiled; same SRG names as 1.7.10). */
@SideOnly(Side.CLIENT)
public class ModelWeedwoodShield extends ModelBase {

   public ModelRenderer handle;
   public ModelRenderer shield_main;
   public ModelRenderer shieldpiece1;
   public ModelRenderer shieldpiece5;
   public ModelRenderer leaf1;
   public ModelRenderer shieldpiece2;
   public ModelRenderer shieldpiece3;
   public ModelRenderer shieldpiece4;
   public ModelRenderer shieldpiece6;
   public ModelRenderer shieldpiece7;
   public ModelRenderer leaf2;
   public ModelRenderer leaf3;
   public ModelRenderer leaf4;
   public ModelRenderer leaf5;


   public ModelWeedwoodShield() {
      this.textureWidth = 64; // the 1.12 texture size (ModelFromModelBase divides UVs by it; 1.7.10 by these fields)
      this.textureHeight = 64;
      this.shieldpiece2 = new ModelRenderer(this, 29, 0);
      this.shieldpiece2.setRotationPoint(0.0F, -6.0F, 0.0F);
      this.shieldpiece2.addBox(-5.0F, -2.0F, 0.0F, 10, 2, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece2, -0.091106184F, 0.0F, 0.0F);
      this.shieldpiece5 = new ModelRenderer(this, 29, 13);
      this.shieldpiece5.setRotationPoint(-6.0F, 4.0F, -2.0F);
      this.shieldpiece5.addBox(0.0F, 0.0F, 0.0F, 3, 3, 2, 0.0F);
      this.shieldpiece1 = new ModelRenderer(this, 0, 24);
      this.shieldpiece1.setRotationPoint(0.0F, -4.0F, -2.0F);
      this.shieldpiece1.addBox(-6.0F, -6.0F, 0.0F, 12, 6, 2, 0.0F);
      this.setRotateAngle(this.shieldpiece1, -0.091106184F, 0.0F, 0.0F);
      this.leaf1 = new ModelRenderer(this, 42, 9);
      this.leaf1.setRotationPoint(0.0F, -4.0F, -2.0F);
      this.leaf1.addBox(-2.0F, 0.0F, 0.0F, 4, 2, 0, 0.0F);
      this.setRotateAngle(this.leaf1, -0.3642502F, 0.0F, 0.0F);
      this.shieldpiece7 = new ModelRenderer(this, 29, 26);
      this.shieldpiece7.setRotationPoint(3.0F, 0.0F, 0.0F);
      this.shieldpiece7.addBox(0.0F, 0.0F, 0.0F, 3, 2, 2, 0.0F);
      this.leaf5 = new ModelRenderer(this, 42, 23);
      this.leaf5.setRotationPoint(0.0F, 2.0F, 0.0F);
      this.leaf5.addBox(-2.0F, 0.0F, 0.0F, 4, 2, 0, 0.0F);
      this.setRotateAngle(this.leaf5, -0.8651597F, 0.0F, 0.0F);
      this.shieldpiece4 = new ModelRenderer(this, 29, 9);
      this.shieldpiece4.setRotationPoint(0.0F, -3.0F, 0.0F);
      this.shieldpiece4.addBox(-2.0F, -1.0F, 0.0F, 4, 1, 2, 0.0F);
      this.shieldpiece6 = new ModelRenderer(this, 29, 19);
      this.shieldpiece6.setRotationPoint(6.0F, 0.0F, 0.0F);
      this.shieldpiece6.addBox(0.0F, 0.0F, 0.0F, 4, 4, 2, 0.0F);
      this.leaf3 = new ModelRenderer(this, 42, 16);
      this.leaf3.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.leaf3.addBox(-3.0F, 0.0F, 0.0F, 6, 3, 0, 0.0F);
      this.setRotateAngle(this.leaf3, 0.27314404F, 0.0F, 0.0F);
      this.handle = new ModelRenderer(this, 0, 0);
      this.handle.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.handle.addBox(-1.0F, -3.0F, -1.0F, 2, 6, 6, 0.0F);
      this.leaf4 = new ModelRenderer(this, 42, 20);
      this.leaf4.setRotationPoint(0.0F, 3.0F, 0.0F);
      this.leaf4.addBox(-3.0F, 0.0F, 0.0F, 6, 2, 0, 0.0F);
      this.setRotateAngle(this.leaf4, -0.5009095F, 0.0F, 0.0F);
      this.shieldpiece3 = new ModelRenderer(this, 29, 5);
      this.shieldpiece3.setRotationPoint(0.0F, -2.0F, 0.0F);
      this.shieldpiece3.addBox(-4.0F, -1.0F, 0.0F, 8, 1, 2, 0.0F);
      this.shield_main = new ModelRenderer(this, 0, 13);
      this.shield_main.setRotationPoint(0.0F, 2.0F, -1.0F);
      this.shield_main.addBox(-6.0F, -4.0F, -2.0F, 12, 8, 2, 0.0F);
      this.leaf2 = new ModelRenderer(this, 42, 12);
      this.leaf2.setRotationPoint(0.0F, 2.0F, 0.0F);
      this.leaf2.addBox(-3.0F, 0.0F, 0.0F, 6, 3, 0, 0.0F);
      this.setRotateAngle(this.leaf2, 0.27314404F, 0.0F, 0.0F);
      this.shieldpiece1.addChild(this.shieldpiece2);
      this.shield_main.addChild(this.shieldpiece5);
      this.shield_main.addChild(this.shieldpiece1);
      this.shield_main.addChild(this.leaf1);
      this.shieldpiece5.addChild(this.shieldpiece7);
      this.leaf4.addChild(this.leaf5);
      this.shieldpiece2.addChild(this.shieldpiece4);
      this.shieldpiece5.addChild(this.shieldpiece6);
      this.leaf2.addChild(this.leaf3);
      this.leaf3.addChild(this.leaf4);
      this.shieldpiece2.addChild(this.shieldpiece3);
      this.handle.addChild(this.shield_main);
      this.leaf1.addChild(this.leaf2);
   }

   public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.handle.render(f5);
   }

   public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
   }
}
