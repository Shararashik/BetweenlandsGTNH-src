package wod.blbackport.client.model.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/** Rebuilt from the 3.9.6 bytecode of ModelLanternSiltGlass (javap2model.py). */
@SideOnly(Side.CLIENT)
public class ModelLanternSiltGlass extends ModelBase {
    public ModelRenderer top_right;
    public ModelRenderer bottom_left;
    public ModelRenderer bottom_right;
    public ModelRenderer handle;
    public ModelRenderer top_mid;
    public ModelRenderer top_left;
    public ModelRenderer bottom_mid;
    public ModelRenderer lamp_base;

    public ModelLanternSiltGlass() {
        this.textureWidth = 64;
        this.textureHeight = 32;
        this.top_right = new ModelRenderer(this, 46, 17);
        this.top_right.setRotationPoint(-2.0F, -2.0F, 0.0F);
        this.top_right.addBox(-2.0F, 0.0F, -2.99F, 2, 2, 6, 0.0F);
        this.top_right.rotateAngleX = 0.0F; this.top_right.rotateAngleY = 0.0F; this.top_right.rotateAngleZ = -0.31869712F;
        this.bottom_left = new ModelRenderer(this, 0, 21);
        this.bottom_left.setRotationPoint(2.0F, 2.0F, 0.0F);
        this.bottom_left.addBox(0.0F, -2.0F, -2.99F, 2, 2, 6, 0.0F);
        this.bottom_left.rotateAngleX = 0.0F; this.bottom_left.rotateAngleY = 0.0F; this.bottom_left.rotateAngleZ = -0.4553564F;
        this.bottom_right = new ModelRenderer(this, 17, 21);
        this.bottom_right.setRotationPoint(-2.0F, 2.0F, 0.0F);
        this.bottom_right.addBox(-2.0F, -2.0F, -2.99F, 2, 2, 6, 0.0F);
        this.bottom_right.rotateAngleX = 0.0F; this.bottom_right.rotateAngleY = 0.0F; this.bottom_right.rotateAngleZ = 0.4553564F;
        this.handle = new ModelRenderer(this, 17, 0);
        this.handle.setRotationPoint(0.0F, -2.0F, 0.0F);
        this.handle.addBox(-2.0F, -3.0F, 0.0F, 4, 3, 0, 0.0F);
        this.handle.rotateAngleX = 0.8196066F; this.handle.rotateAngleY = 0.0F; this.handle.rotateAngleZ = 0.0F;
        this.top_mid = new ModelRenderer(this, 21, 12);
        this.top_mid.setRotationPoint(0.0F, 0.0F, 0.0F);
        this.top_mid.addBox(-2.0F, -2.0F, -3.0F, 4, 2, 6, 0.0F);
        this.top_left = new ModelRenderer(this, 34, 21);
        this.top_left.setRotationPoint(2.0F, -2.0F, 0.0F);
        this.top_left.addBox(0.0F, 0.0F, -2.99F, 2, 2, 6, 0.0F);
        this.top_left.rotateAngleX = 0.0F; this.top_left.rotateAngleY = 0.0F; this.top_left.rotateAngleZ = 0.31869712F;
        this.bottom_mid = new ModelRenderer(this, 0, 12);
        this.bottom_mid.setRotationPoint(0.0F, 6.0F, 0.0F);
        this.bottom_mid.addBox(-2.0F, 0.0F, -3.0F, 4, 2, 6, 0.0F);
        this.lamp_base = new ModelRenderer(this, 0, 0);
        this.lamp_base.setRotationPoint(0.0F, 16.0F, 0.0F);
        this.lamp_base.addBox(-2.5F, 0.0F, -2.5F, 5, 6, 5, 0.0F);
        this.top_mid.addChild(this.top_right);
        this.bottom_mid.addChild(this.bottom_left);
        this.bottom_mid.addChild(this.bottom_right);
        this.top_mid.addChild(this.handle);
        this.lamp_base.addChild(this.top_mid);
        this.top_mid.addChild(this.top_left);
        this.lamp_base.addChild(this.bottom_mid);
    }

    /** 1.12 Blockbench cube: ModelBox(renderer, u, v, x, y, z, w, h, d, inflate, mirror). */
    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d, float inflate, boolean mirror) {
        boolean m = r.mirror;
        r.mirror = mirror;
        r.cubeList.add(new net.minecraft.client.model.ModelBox(r, u, v, x, y, z, w, h, d, inflate));
        r.mirror = m;
    }
}
