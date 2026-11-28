package wod.blbackport.client.model.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/** Moth house (3.9.6 ModelMothHouse, Blockbench; render() draws it, origin 24 px below the block top as ModelBase models). Rebuilt from the 3.9.6 bytecode of ModelMothHouse (javap2model.py). */
@SideOnly(Side.CLIENT)
public class ModelMothHouse extends ModelBase {
    public ModelRenderer base;
    public ModelRenderer screen;
    public ModelRenderer screen_r1;
    public ModelRenderer base_l;
    public ModelRenderer base_r;
    public ModelRenderer base_f;
    public ModelRenderer mid_l;
    public ModelRenderer mid_r;
    public ModelRenderer mid_b;
    public ModelRenderer roof_base;
    public ModelRenderer silk1;
    public ModelRenderer silk1_r1;
    public ModelRenderer roof_f1;
    public ModelRenderer roof_f2;
    public ModelRenderer roof_b1;
    public ModelRenderer roof_b2;

    public ModelMothHouse() {
        this.textureWidth = 128;
        this.textureHeight = 128;
        this.base = new ModelRenderer(this);
        this.base.setRotationPoint(0.0F, 24.0F, 0.0F);
        box(this.base, 0, 0, -6.0F, -2.0F, -4.0F, 12, 2, 8, 0.0F, false);
        this.screen = new ModelRenderer(this);
        this.screen.setRotationPoint(0.0F, -13.0F, -1.0F);
        this.base.addChild(this.screen);
        this.screen_r1 = new ModelRenderer(this);
        this.screen_r1.setRotationPoint(0.0F, 0.0F, 0.0F);
        this.screen.addChild(this.screen_r1);
        this.screen_r1.rotateAngleX = 0.0436F; this.screen_r1.rotateAngleY = 0.0F; this.screen_r1.rotateAngleZ = 0.0F;
        box(this.screen_r1, 15, 34, -4.0F, 0.0F, 0.0F, 8, 9, 0, 0.0F, false);
        this.base_l = new ModelRenderer(this);
        this.base_l.setRotationPoint(4.0F, -2.0F, -1.0F);
        this.base.addChild(this.base_l);
        box(this.base_l, 0, 51, 0.0F, -1.0F, -3.0F, 2, 1, 3, 0.0F, false);
        this.base_r = new ModelRenderer(this);
        this.base_r.setRotationPoint(-4.0F, -2.0F, -1.0F);
        this.base.addChild(this.base_r);
        box(this.base_r, 36, 34, -2.0F, -1.0F, -3.0F, 2, 1, 3, 0.0F, false);
        this.base_f = new ModelRenderer(this);
        this.base_f.setRotationPoint(0.0F, -2.0F, -4.0F);
        this.base.addChild(this.base_f);
        box(this.base_f, 15, 44, -4.0F, -1.0F, 0.0F, 8, 1, 2, 0.0F, false);
        this.mid_l = new ModelRenderer(this);
        this.mid_l.setRotationPoint(5.0F, -2.0F, -1.0F);
        this.base.addChild(this.mid_l);
        box(this.mid_l, 0, 34, -1.0F, -11.0F, 0.0F, 2, 11, 5, 0.0F, false);
        this.mid_r = new ModelRenderer(this);
        this.mid_r.setRotationPoint(-5.0F, -2.0F, -1.0F);
        this.base.addChild(this.mid_r);
        box(this.mid_r, 56, 17, -1.0F, -11.0F, 0.0F, 2, 11, 5, 0.0F, false);
        this.mid_b = new ModelRenderer(this);
        this.mid_b.setRotationPoint(0.0F, -2.0F, 4.0F);
        this.base.addChild(this.mid_b);
        box(this.mid_b, 33, 17, -4.0F, -11.0F, -3.0F, 8, 11, 3, 0.0F, false);
        this.roof_base = new ModelRenderer(this);
        this.roof_base.setRotationPoint(0.0F, -11.0F, -3.0F);
        this.mid_b.addChild(this.roof_base);
        box(this.roof_base, 41, 0, -6.0F, -3.0F, -3.0F, 12, 3, 6, 0.0F, false);
        this.silk1 = new ModelRenderer(this);
        this.silk1.setRotationPoint(0.0F, 0.0F, -1.0F);
        this.roof_base.addChild(this.silk1);
        this.silk1.rotateAngleX = 0.0229F; this.silk1.rotateAngleY = 0.1289F; this.silk1.rotateAngleZ = 0.176F;
        this.silk1_r1 = new ModelRenderer(this);
        this.silk1_r1.setRotationPoint(0.0F, 0.0F, 0.0F);
        this.silk1.addChild(this.silk1_r1);
        this.silk1_r1.rotateAngleX = -0.0437F; this.silk1_r1.rotateAngleY = -0.0436F; this.silk1_r1.rotateAngleZ = 0.0019F;
        box(this.silk1_r1, 56, 34, -4.0F, -1.0F, 0.0F, 9, 12, 0, 0.0F, false);
        this.roof_f1 = new ModelRenderer(this);
        this.roof_f1.setRotationPoint(0.0F, -4.0F, 0.0F);
        this.roof_base.addChild(this.roof_f1);
        this.roof_f1.rotateAngleX = 0.3927F; this.roof_f1.rotateAngleY = 0.0F; this.roof_f1.rotateAngleZ = 0.0F;
        box(this.roof_f1, 0, 17, -6.5F, 0.0F, -3.0F, 13, 2, 3, 0.0F, false);
        this.roof_f2 = new ModelRenderer(this);
        this.roof_f2.setRotationPoint(0.0F, 0.0F, -3.0F);
        this.roof_f1.addChild(this.roof_f2);
        this.roof_f2.rotateAngleX = 0.3927F; this.roof_f2.rotateAngleY = 0.0F; this.roof_f2.rotateAngleZ = 0.0F;
        box(this.roof_f2, 66, 11, -6.5F, 0.0F, -3.0F, 13, 2, 3, 0.001F, false);
        this.roof_b1 = new ModelRenderer(this);
        this.roof_b1.setRotationPoint(0.0F, -4.0F, 0.0F);
        this.roof_base.addChild(this.roof_b1);
        this.roof_b1.rotateAngleX = -0.3927F; this.roof_b1.rotateAngleY = 0.0F; this.roof_b1.rotateAngleZ = 0.0F;
        box(this.roof_b1, 33, 11, -6.495F, 0.0F, 0.0F, 13, 2, 3, 0.0F, false);
        this.roof_b2 = new ModelRenderer(this);
        this.roof_b2.setRotationPoint(0.0F, 0.0F, 3.0F);
        this.roof_b1.addChild(this.roof_b2);
        this.roof_b2.rotateAngleX = -0.3927F; this.roof_b2.rotateAngleY = 0.0F; this.roof_b2.rotateAngleZ = 0.0F;
        box(this.roof_b2, 0, 11, -6.495F, 0.0F, 0.0F, 13, 2, 3, 0.001F, false);
    }

    public void render() {
        this.base.render(0.0625F);
    }

    /** 1.12 Blockbench cube: ModelBox(renderer, u, v, x, y, z, w, h, d, inflate, mirror). */
    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d, float inflate, boolean mirror) {
        boolean m = r.mirror;
        r.mirror = mirror;
        r.cubeList.add(new net.minecraft.client.model.ModelBox(r, u, v, x, y, z, w, h, d, inflate));
        r.mirror = m;
    }
}
