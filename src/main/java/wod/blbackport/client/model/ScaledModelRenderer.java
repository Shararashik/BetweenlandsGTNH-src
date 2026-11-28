package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;
import thebetweenlands.client.model.MowzieModelRenderer;

/**
 * The part of the 1.12 AdvancedModelRenderer the Stalker eyelids use: a MowzieModelRenderer with scaleX/Y/Z applied
 * after the rotation (glScalef). Only for leaf parts (children are not rendered); boxes are drawn each frame.
 */
@SideOnly(Side.CLIENT)
public class ScaledModelRenderer extends MowzieModelRenderer {

    public float scaleX = 1, scaleY = 1, scaleZ = 1;

    public ScaledModelRenderer(ModelBase model) {
        super(model);
    }

    public void setScale(float s) {
        this.scaleX = this.scaleY = this.scaleZ = s;
    }

    @Override
    public void render(float scale) { // render
        if (this.isHidden || !this.showModel) return; // isHidden, showModel
        GL11.glPushMatrix();
        GL11.glTranslatef(this.rotationPointX * scale, this.rotationPointY * scale, this.rotationPointZ * scale);
        if (this.rotateAngleZ != 0.0F) GL11.glRotatef(this.rotateAngleZ * (180F / (float) Math.PI), 0.0F, 0.0F, 1.0F);
        if (this.rotateAngleY != 0.0F) GL11.glRotatef(this.rotateAngleY * (180F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        if (this.rotateAngleX != 0.0F) GL11.glRotatef(this.rotateAngleX * (180F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
        GL11.glScalef(this.scaleX, this.scaleY, this.scaleZ);
        for (Object o : this.cubeList) ((ModelBox) o).render(Tessellator.instance, scale);
        GL11.glPopMatrix();
    }
}
