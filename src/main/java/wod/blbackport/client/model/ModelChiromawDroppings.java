package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import org.lwjgl.opengl.GL11;
import wod.blbackport.entity.EntityChiromawDroppings;

/** 1.12 ModelChiromawDroppings (decompiled 3.9.6): a spinning 8 px cube. */
@SideOnly(Side.CLIENT)
public class ModelChiromawDroppings extends ModelBase {

    public ModelRenderer poop;

    public ModelChiromawDroppings() {
        this.textureWidth = 32;
        this.textureHeight = 16;
        this.poop = new ModelRenderer(this, 0, 0);
        this.poop.setRotationPoint(0.0F, 0.0F, 0.0F);
        this.poop.addBox(-4.0F, -4.0F, -4.0F, 8, 8, 8, 0.0F);
    }

    public void render(EntityChiromawDroppings entity, float pt) {
        GL11.glPushMatrix();
        GL11.glRotatef(entity.smoothedAngle(pt), 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(entity.prevRotationTicks, 1.0F, 0.0F, 0.0F); // as 1.12 (prev + (cur - cur) * pt)
        this.poop.render(0.0625F);
        GL11.glPopMatrix();
    }
}
