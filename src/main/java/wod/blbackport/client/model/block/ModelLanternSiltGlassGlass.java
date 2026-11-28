package wod.blbackport.client.model.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/** Rebuilt from the 3.9.6 bytecode of ModelLanternSiltGlassGlass (javap2model.py). */
@SideOnly(Side.CLIENT)
public class ModelLanternSiltGlassGlass extends ModelBase {
    public ModelRenderer lamp_base;

    public ModelLanternSiltGlassGlass() {
        this.textureWidth = 64;
        this.textureHeight = 32;
        this.lamp_base = new ModelRenderer(this, 0, 0);
        this.lamp_base.setRotationPoint(0.0F, 16.0F, 0.0F);
        this.lamp_base.addBox(-2.5F, 0.0F, -2.5F, 5, 6, 5, 0.0F);
    }

    /** 1.12 Blockbench cube: ModelBox(renderer, u, v, x, y, z, w, h, d, inflate, mirror). */
    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d, float inflate, boolean mirror) {
        boolean m = r.mirror;
        r.mirror = mirror;
        r.cubeList.add(new net.minecraft.client.model.ModelBox(r, u, v, x, y, z, w, h, d, inflate));
        r.mirror = m;
    }
}
