package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import thebetweenlands.client.model.MowzieModelBase;
import thebetweenlands.client.model.MowzieModelRenderer;

/**
 * MowzieModelBase of the 1.12 Betweenlands on top of the 1.7.10 one. The animation helpers (walk, swing, flap, bob,
 * chain*) and MowzieModelRenderer are byte-for-byte the same in both versions; only setInitPose/setToInitPose differ:
 * 1.7.10 iterates a `parts` array the model must fill, 1.12 iterates all MowzieModelRenderers of boxList.
 */
@SideOnly(Side.CLIENT)
public abstract class MowzieModelBaseBL extends MowzieModelBase {

    @Override
    protected void setInitPose() {
        for (Object o : this.boxList) { // boxList
            if (o instanceof MowzieModelRenderer) ((MowzieModelRenderer) o).setInitValuesToCurrentPose();
        }
    }

    @Override
    public void setToInitPose() {
        for (Object o : this.boxList) {
            if (o instanceof MowzieModelRenderer) ((MowzieModelRenderer) o).setCurrentPoseToInitValues();
        }
    }
}
