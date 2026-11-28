package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

/**
 * Port of the 1.12 ModelBodyAttachment: a biped with all its own boxes removed, so only the parts attached to it
 * (children of the head etc.) are drawn and follow its animation. Used for armour that is a model, not a skin layer.
 */
@SideOnly(Side.CLIENT)
public class ModelMaskAttachment extends ModelBiped {

    public ModelMaskAttachment() {
        super(0.0F);
        for (ModelRenderer r : new ModelRenderer[]{this.bipedHead, this.bipedHeadwear, this.bipedBody, this.bipedRightArm,
                this.bipedLeftArm, this.bipedRightLeg, this.bipedLeftLeg, this.bipedEars, this.bipedCloak}) {
            r.cubeList.clear(); // cubeList
        }
    }
}
