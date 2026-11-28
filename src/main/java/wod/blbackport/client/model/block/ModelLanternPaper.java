package wod.blbackport.client.model.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/** Rebuilt from the 3.9.6 bytecode of ModelLanternPaper (javap2model.py). */
@SideOnly(Side.CLIENT)
public class ModelLanternPaper extends ModelBase {
    public ModelRenderer lamp_base;
    public ModelRenderer top_mid;
    public ModelRenderer top_connection;
    public ModelRenderer top_left;
    public ModelRenderer top_back;

    public ModelLanternPaper() {
        this.textureWidth = 32;
        this.textureHeight = 32;
        this.lamp_base = new ModelRenderer(this, 0, 0);
        this.lamp_base.setRotationPoint(0.0F, 18.0F, 0.0F);
        this.lamp_base.addBox(-2.5F, 0.0F, -2.5F, 5, 6, 5, 0.0F);
        this.top_mid = new ModelRenderer(this, 0, 12);
        this.top_mid.setRotationPoint(0.0F, 0.0F, 0.0F);
        this.top_mid.addBox(-2.0F, -2.0F, -3.0F, 4, 2, 6, 0.0F);
        this.top_connection = new ModelRenderer(this, 19, 0);
        this.top_connection.setRotationPoint(0.0F, -2.0F, 0.0F);
        this.top_connection.addBox(-1.5F, -1.0F, -1.5F, 3, 1, 3, 0.0F);
        this.top_left = new ModelRenderer(this, 0, 21);
        this.top_left.setRotationPoint(2.0F, -2.0F, 0.0F);
        this.top_left.addBox(0.0F, 0.0F, -2.99F, 2, 2, 6, 0.0F);
        this.top_left.rotateAngleX = 0.0F; this.top_left.rotateAngleY = 0.0F; this.top_left.rotateAngleZ = 0.4553564F;
        this.top_back = new ModelRenderer(this, 16, 18);
        this.top_back.setRotationPoint(-2.0F, -2.0F, 0.0F);
        this.top_back.addBox(-2.0F, 0.0F, -2.99F, 2, 2, 6, 0.0F);
        this.top_back.rotateAngleX = 0.0F; this.top_back.rotateAngleY = 0.0F; this.top_back.rotateAngleZ = -0.4553564F;
        this.lamp_base.addChild(this.top_mid);
        this.top_mid.addChild(this.top_connection);
        this.top_mid.addChild(this.top_left);
        this.top_mid.addChild(this.top_back);
    }

    /** 1.12 Blockbench cube: ModelBox(renderer, u, v, x, y, z, w, h, d, inflate, mirror). */
    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d, float inflate, boolean mirror) {
        boolean m = r.mirror;
        r.mirror = mirror;
        r.cubeList.add(new net.minecraft.client.model.ModelBox(r, u, v, x, y, z, w, h, d, inflate));
        r.mirror = m;
    }
}
