package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/**
 * Port of the 1.12 AnimationBlender: each state sets the part rotations (unset ones stay NaN and do not count), the
 * results are summed with the state weights.
 */
@SideOnly(Side.CLIENT)
public class AnimationBlender<T extends ModelBase> {

    public interface Animator<T> {
        void apply(T model);
    }

    public interface Weight {
        float get();
    }

    private final class State {
        private final Animator<T> animator;
        private final Weight weight;
        private float currentWeight;

        private State(Animator<T> animator, Weight weight) {
            this.animator = animator;
            this.weight = weight;
        }

        private void update(T model, boolean reset) {
            List<?> parts = model.boxList;
            if (reset) {
                for (Object o : parts) {
                    ModelRenderer p = (ModelRenderer) o;
                    p.rotateAngleX = p.rotateAngleY = p.rotateAngleZ = Float.NaN;
                }
            }
            this.animator.apply(model);
            for (int i = 0; i < parts.size(); i++) {
                ModelRenderer p = (ModelRenderer) parts.get(i);
                if (!Float.isNaN(p.rotateAngleX) && !Float.isInfinite(p.rotateAngleX)) rotX[i] += this.currentWeight * p.rotateAngleX;
                if (!Float.isNaN(p.rotateAngleY) && !Float.isInfinite(p.rotateAngleY)) rotY[i] += this.currentWeight * p.rotateAngleY;
                if (!Float.isNaN(p.rotateAngleZ) && !Float.isInfinite(p.rotateAngleZ)) rotZ[i] += this.currentWeight * p.rotateAngleZ;
            }
        }
    }

    private final T model;
    private final State baseState;
    private final List<State> states = new ArrayList<State>();
    private final float[] rotX, rotY, rotZ;

    public AnimationBlender(T model) {
        this.model = model;
        this.states.add(this.baseState = new State(new Animator<T>() {
            @Override
            public void apply(T m) {
            }
        }, new Weight() {
            @Override
            public float get() {
                return 1.0f;
            }
        }));
        int n = model.boxList.size();
        this.rotX = new float[n];
        this.rotY = new float[n];
        this.rotZ = new float[n];
    }

    public void addState(Animator<T> animator, Weight weight) {
        this.states.add(new State(animator, weight));
    }

    public void setAngles(boolean useExistingAngles) {
        List<?> parts = this.model.boxList;
        for (int i = 0; i < parts.size(); i++) this.rotX[i] = this.rotY[i] = this.rotZ[i] = 0;
        for (State s : this.states) {
            if (useExistingAngles || s != this.baseState) {
                s.currentWeight = s.weight.get();
                s.update(this.model, s != this.baseState);
            }
        }
        for (int i = 0; i < parts.size(); i++) {
            ModelRenderer p = (ModelRenderer) parts.get(i);
            p.rotateAngleX = this.rotX[i];
            p.rotateAngleY = this.rotY[i];
            p.rotateAngleZ = this.rotZ[i];
        }
    }
}
