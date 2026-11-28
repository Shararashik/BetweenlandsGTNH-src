package wod.blbackport.client.model.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import org.lwjgl.opengl.GL11;

/** Port of the 1.12 ModelSpikeBlock (spikes of the spike traps), texture 64x64. */
@SideOnly(Side.CLIENT)
public class ModelSpikeBlock extends ModelBase {
    private final ModelRenderer[] shafts = new ModelRenderer[9];

    public ModelSpikeBlock() {
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.shafts[0] = shaft(27, 0, -4, 25, 3, -1F, -11, 11, -0.18203784098300857F, 0.091106186954104F, -0.18203784098300857F);
        this.shafts[1] = shaft(18, 0, -4, 25, -3, -1F, -13, 13, 0.18203784098300857F, 0.6373942428283291F, 0.0F);
        this.shafts[2] = shaft(45, 12, 0, 25, -5, -1F, -7, 7, 0.18203784098300857F, 0.4553564018453205F, 0.091106186954104F);
        this.shafts[3] = shaft(45, 0, 0, 25, 5, -1F, -9, 9, -0.27314402793711257F, -0.6373942428283291F, 0.18203784098300857F);
        this.shafts[4] = shaft(0, 0, 0, 24, 0, -1F, -15, 16, -0.091106186954104F, 0.6373942428283291F, 0.0F);
        this.shafts[5] = shaft(54, 0, 5, 25, 0, -1F, -9, 9, 0.0F, -0.40980330836826856F, 0.136659280431156F);
        this.shafts[6] = shaft(54, 12, -5, 25, 0, -1F, -7, 7, 0.0F, 0.7740535232594852F, -0.22759093446006054F);
        this.shafts[7] = shaft(36, 0, 4, 25, 4, -1F, -11, 11, -0.136659280431156F, 0.40980330836826856F, 0.045553093477052F);
        this.shafts[8] = shaft(9, 0, 4, 25, -4, -1.1F, -13, 13, 0.136659280431156F, 0.31869712141416456F, 0.136659280431156F);
    }

    private ModelRenderer shaft(int u, int v, float px, float py, float pz, float bx, float by, int h, float rx, float ry, float rz) {
        ModelRenderer r = new ModelRenderer(this, u, v);
        r.setRotationPoint(px, py, pz);
        r.addBox(bx, by, -1.0F, 2, h, 2, 0.0F);
        r.rotateAngleX = rx;
        r.rotateAngleY = ry;
        r.rotateAngleZ = rz;
        return r;
    }

    /** 1.12 renderSpikes: out over the first 5 animation ticks, then fully out. */
    public void renderSpikes(float animationTicks) {
        if (animationTicks <= 0) return;
        GL11.glTranslatef(0.0F, animationTicks <= 5 ? -animationTicks / 5.0F : -1.0F, 0.0F);
        for (ModelRenderer r : this.shafts) r.render(0.0625F);
    }
}
