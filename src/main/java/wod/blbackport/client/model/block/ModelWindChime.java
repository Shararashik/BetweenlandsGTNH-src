package wod.blbackport.client.model.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.MathHelper;

/** Rebuilt from the 3.9.6 bytecode of ModelWindChime (javap2model.py). */
@SideOnly(Side.CLIENT)
public class ModelWindChime extends ModelBase {
    public ModelRenderer string4;
    public ModelRenderer string1;
    public ModelRenderer string3;
    public ModelRenderer midstring;
    public ModelRenderer rod5;
    public ModelRenderer rod3;
    public ModelRenderer edge_right;
    public ModelRenderer rod4;
    public ModelRenderer string5;
    public ModelRenderer edge_left;
    public ModelRenderer string6;
    public ModelRenderer toprope;
    public ModelRenderer rod6;
    public ModelRenderer top;
    public ModelRenderer main_rotationpoint;
    public ModelRenderer string2;
    public ModelRenderer rod1;
    public ModelRenderer rod2;
    public ModelRenderer base;
    public ModelRenderer thingy;

    public ModelWindChime() {
        this.textureWidth = 32;
        this.textureHeight = 32;
        this.string4 = new ModelRenderer(this, 22, 0);
        this.string4.setRotationPoint(2.0F, 1.0F, 0.0F);
        this.string4.addBox(0.0F, 0.0F, -0.5F, 0, 4, 1, 0.0F);
        this.string1 = new ModelRenderer(this, 13, 0);
        this.string1.setRotationPoint(-2.0F, 1.0F, 0.0F);
        this.string1.addBox(0.0F, 0.0F, -0.5F, 0, 4, 1, 0.0F);
        this.string3 = new ModelRenderer(this, 19, 0);
        this.string3.setRotationPoint(1.5F, 1.0F, -1.5F);
        this.string3.addBox(0.0F, 0.0F, -0.5F, 0, 5, 1, 0.0F);
        this.string3.rotateAngleX = 0.0F; this.string3.rotateAngleY = 0.7853982F; this.string3.rotateAngleZ = 0.0F;
        this.midstring = new ModelRenderer(this, 0, 23);
        this.midstring.setRotationPoint(0.0F, 1.0F, 0.0F);
        this.midstring.addBox(-0.5F, 0.0F, 0.0F, 1, 5, 0, 0.0F);
        this.midstring.rotateAngleX = 0.0F; this.midstring.rotateAngleY = 0.27314404F; this.midstring.rotateAngleZ = 0.0F;
        this.rod5 = new ModelRenderer(this, 20, 16);
        this.rod5.setRotationPoint(0.0F, 3.0F, 0.0F);
        this.rod5.addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1, 0.0F);
        this.rod3 = new ModelRenderer(this, 10, 16);
        this.rod3.setRotationPoint(0.0F, 5.0F, 0.0F);
        this.rod3.addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1, 0.0F);
        this.edge_right = new ModelRenderer(this, 20, 6);
        this.edge_right.setRotationPoint(-2.0F, 1.0F, 0.0F);
        this.edge_right.addBox(-1.0F, -1.0F, -2.0F, 1, 1, 4, 0.0F);
        this.edge_right.rotateAngleX = 0.0F; this.edge_right.rotateAngleY = 0.0F; this.edge_right.rotateAngleZ = 0.13665928F;
        this.rod4 = new ModelRenderer(this, 15, 16);
        this.rod4.setRotationPoint(0.0F, 4.0F, 0.0F);
        this.rod4.addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1, 0.0F);
        this.string5 = new ModelRenderer(this, 25, 0);
        this.string5.setRotationPoint(1.5F, 1.0F, 1.5F);
        this.string5.addBox(0.0F, 0.0F, -0.5F, 0, 3, 1, 0.0F);
        this.string5.rotateAngleX = 0.0F; this.string5.rotateAngleY = -0.7853982F; this.string5.rotateAngleZ = 0.0F;
        this.edge_left = new ModelRenderer(this, 13, 8);
        this.edge_left.setRotationPoint(2.0F, 1.0F, 0.0F);
        this.edge_left.addBox(0.0F, -1.0F, -2.0F, 1, 1, 4, 0.0F);
        this.edge_left.rotateAngleX = 0.0F; this.edge_left.rotateAngleY = 0.0F; this.edge_left.rotateAngleZ = -0.13665928F;
        this.string6 = new ModelRenderer(this, 28, 0);
        this.string6.setRotationPoint(-1.5F, 1.0F, 1.5F);
        this.string6.addBox(0.0F, 0.0F, -0.5F, 0, 3, 1, 0.0F);
        this.string6.rotateAngleX = 0.0F; this.string6.rotateAngleY = 0.7853982F; this.string6.rotateAngleZ = 0.0F;
        this.toprope = new ModelRenderer(this, 0, 12);
        this.toprope.setRotationPoint(0.0F, 8.0F, 0.0F);
        this.toprope.addBox(-0.5F, 0.0F, -0.5F, 1, 2, 1, 0.0F);
        this.rod6 = new ModelRenderer(this, 25, 16);
        this.rod6.setRotationPoint(0.0F, 3.0F, 0.0F);
        this.rod6.addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1, 0.0F);
        this.top = new ModelRenderer(this, 0, 0);
        this.top.setRotationPoint(0.0F, 2.0F, 0.0F);
        this.top.addBox(-1.5F, 0.0F, -1.5F, 3, 1, 3, 0.0F);
        this.main_rotationpoint = new ModelRenderer(this, 0, 0);
        this.main_rotationpoint.setRotationPoint(0.0F, 1.0F, 0.0F);
        this.main_rotationpoint.addBox(0.0F, 0.0F, 0.0F, 0, 0, 0, 0.0F);
        this.string2 = new ModelRenderer(this, 16, 0);
        this.string2.setRotationPoint(-1.5F, 1.0F, -1.5F);
        this.string2.addBox(0.0F, 0.0F, -0.5F, 0, 5, 1, 0.0F);
        this.string2.rotateAngleX = 0.0F; this.string2.rotateAngleY = -0.7853982F; this.string2.rotateAngleZ = 0.0F;
        this.rod1 = new ModelRenderer(this, 0, 16);
        this.rod1.setRotationPoint(0.0F, 4.0F, 0.0F);
        this.rod1.addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1, 0.0F);
        this.rod2 = new ModelRenderer(this, 5, 16);
        this.rod2.setRotationPoint(0.0F, 5.0F, 0.0F);
        this.rod2.addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1, 0.0F);
        this.base = new ModelRenderer(this, 0, 5);
        this.base.setRotationPoint(0.0F, 1.0F, 0.0F);
        this.base.addBox(-2.0F, 0.0F, -2.0F, 4, 2, 4, 0.0F);
        this.thingy = new ModelRenderer(this, 3, 23);
        this.thingy.setRotationPoint(0.0F, 5.0F, 0.0F);
        this.thingy.addBox(-1.0F, 0.0F, -1.0F, 2, 1, 2, 0.0F);
        this.main_rotationpoint.addChild(this.string4);
        this.main_rotationpoint.addChild(this.string1);
        this.main_rotationpoint.addChild(this.string3);
        this.main_rotationpoint.addChild(this.midstring);
        this.string5.addChild(this.rod5);
        this.string3.addChild(this.rod3);
        this.base.addChild(this.edge_right);
        this.string4.addChild(this.rod4);
        this.main_rotationpoint.addChild(this.string5);
        this.base.addChild(this.edge_left);
        this.main_rotationpoint.addChild(this.string6);
        this.string6.addChild(this.rod6);
        this.toprope.addChild(this.top);
        this.base.addChild(this.main_rotationpoint);
        this.main_rotationpoint.addChild(this.string2);
        this.string1.addChild(this.rod1);
        this.string2.addChild(this.rod2);
        this.top.addChild(this.base);
        this.midstring.addChild(this.thingy);
    }

    /** 1.12 Blockbench cube: ModelBox(renderer, u, v, x, y, z, w, h, d, inflate, mirror). */
    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d, float inflate, boolean mirror) {
        boolean m = r.mirror;
        r.mirror = mirror;
        r.cubeList.add(new net.minecraft.client.model.ModelBox(r, u, v, x, y, z, w, h, d, inflate));
        r.mirror = m;
    }

    /** 1.12 ModelWindChime.render(ticks, strength): idle sway, plus a stronger swing while chiming (strength > 0). */
    public void render(float ticks, float strength) {
        for (ModelRenderer r : new ModelRenderer[]{this.string1, this.string2, this.string3, this.string4, this.string5, this.string6, this.midstring}) {
            r.rotateAngleX = 0.0F;
            r.rotateAngleZ = 0.0F;
        }
        for (ModelRenderer r : new ModelRenderer[]{this.rod1, this.rod2, this.rod3, this.rod4, this.rod5, this.rod6, this.thingy}) r.rotateAngleZ = 0.0F;
        {
        float v3 = ticks * 0.1F;
        float v4 = MathHelper.cos(v3) * 2.0F * 0.15F;
        float v5 = MathHelper.cos(v3 - 0.1F) * 2.0F * v4 * 0.15F;
        float v6 = MathHelper.sin(v3 * 0.5F + 0.1F) * 1.5F * 0.15F;
        float v7 = MathHelper.cos(v3 * 0.94F + 0.5F) * 2.0F * 0.15F;
        float v8 = MathHelper.cos(v3 * 0.94F + 0.5F - 0.1F) * 2.0F * v7 * 0.15F;
        float v9 = MathHelper.sin(v3 * 0.94F * 0.5F + 0.5F + 0.1F) * 2.0F * 0.15F;
        this.string1.rotateAngleX += -v6 * 0.1F; this.string1.rotateAngleZ += v4 * 0.1F; this.rod1.rotateAngleZ += v5 * 0.1F;
        this.string2.rotateAngleX += -v9 * 0.1F; this.string2.rotateAngleZ += -v7 * 0.1F; this.rod2.rotateAngleZ += v8 * 0.1F;
        this.string3.rotateAngleX += v6 * 0.1F; this.string3.rotateAngleZ += v4 * 0.1F; this.rod3.rotateAngleZ += v5 * 0.1F;
        this.string4.rotateAngleX += -v9 * 0.1F; this.string4.rotateAngleZ += v7 * 0.1F; this.rod4.rotateAngleZ += v8 * 0.1F;
        this.string5.rotateAngleX += -v9 * 0.1F; this.string5.rotateAngleZ += -v7 * 0.1F; this.rod5.rotateAngleZ += -v8 * 0.1F;
        this.string6.rotateAngleX += v6 * 0.1F; this.string6.rotateAngleZ += v4 * 0.1F; this.rod6.rotateAngleZ += -v5 * 0.1F;
        this.midstring.rotateAngleX += -v6 * 0.1F; this.midstring.rotateAngleZ += -v7 * 0.1F; this.thingy.rotateAngleZ += -v5 * 0.1F;
        }
        if (strength > 0) {
        float v3 = ticks * 0.8F;
        float v4 = MathHelper.cos(v3) * 2.0F * strength;
        float v5 = MathHelper.cos(v3 - 0.1F) * 2.0F * v4 * strength;
        float v6 = MathHelper.sin(v3 * 0.5F + 0.1F) * 1.5F * strength;
        float v7 = MathHelper.cos(v3 * 0.94F + 0.5F) * 2.0F * strength;
        float v8 = MathHelper.cos(v3 * 0.94F + 0.5F - 0.1F) * 2.0F * v7 * strength;
        float v9 = MathHelper.sin(v3 * 0.94F * 0.5F + 0.5F + 0.1F) * 2.0F * strength;
        this.string1.rotateAngleX += -v6 * 0.1F; this.string1.rotateAngleZ += v4 * 0.1F; this.rod1.rotateAngleZ += v5 * 0.1F;
        this.string2.rotateAngleX += -v9 * 0.1F; this.string2.rotateAngleZ += -v7 * 0.1F; this.rod2.rotateAngleZ += v8 * 0.1F;
        this.string3.rotateAngleX += v6 * 0.1F; this.string3.rotateAngleZ += v4 * 0.1F; this.rod3.rotateAngleZ += v5 * 0.1F;
        this.string4.rotateAngleX += -v9 * 0.1F; this.string4.rotateAngleZ += v7 * 0.1F; this.rod4.rotateAngleZ += v8 * 0.1F;
        this.string5.rotateAngleX += -v9 * 0.1F; this.string5.rotateAngleZ += -v7 * 0.1F; this.rod5.rotateAngleZ += -v8 * 0.1F;
        this.string6.rotateAngleX += v6 * 0.1F; this.string6.rotateAngleZ += v4 * 0.1F; this.rod6.rotateAngleZ += -v5 * 0.1F;
        this.midstring.rotateAngleX += -v6 * 0.1F; this.midstring.rotateAngleZ += -v7 * 0.1F; this.thingy.rotateAngleZ += -v5 * 0.1F;
        }
        this.toprope.render(0.0625F);
    }
}
