package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** 1.12 ModelChiromawEgg (decompiled 3.9.6), without the hatching wobble. */
@SideOnly(Side.CLIENT)
public class ModelChiromawEgg extends ModelBase {

    ModelRenderer egg_base, egg1, egg2, egg3;

    public ModelChiromawEgg() {
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.egg1 = new ModelRenderer(this, 0, 13);
        this.egg1.setRotationPoint(0.0F, -2.0F, 0.0F);
        this.egg1.addBox(-6.0F, -8.0F, -6.0F, 12, 8, 12, 0.0F);
        this.egg_base = new ModelRenderer(this, 0, 0);
        this.egg_base.setRotationPoint(0.0F, 24.0F, 0.0F);
        this.egg_base.addBox(-5.0F, -2.0F, -5.0F, 10, 2, 10, 0.0F);
        this.egg3 = new ModelRenderer(this, 0, 49);
        this.egg3.setRotationPoint(0.0F, -4.0F, 0.0F);
        this.egg3.addBox(-3.0F, -2.0F, -3.0F, 6, 2, 6, 0.0F);
        this.egg2 = new ModelRenderer(this, 0, 34);
        this.egg2.setRotationPoint(0.0F, -8.0F, 0.0F);
        this.egg2.addBox(-5.0F, -4.0F, -5.0F, 10, 4, 10, 0.0F);
        this.egg_base.addChild(this.egg1);
        this.egg2.addChild(this.egg3);
        this.egg1.addChild(this.egg2);
    }

    @Override
    public void render(Entity entity, float a, float b, float c, float d, float e, float scale) {
        this.egg_base.render(scale);
    }
}
