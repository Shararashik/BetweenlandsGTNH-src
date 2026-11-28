package wod.blbackport.entity;

/** 0.137: what ModelEmberlingWild reads from the wild and the tame emberling (1.12 ModelEmberlingWild / ModelEmberling). */
public interface IEmberling {
    float animationTicks();

    float smoothedAngle(float partialTicks);

    boolean getIsFlameAttacking();

    /** The tame emberling sits (sleeps): the 1.12 ModelEmberling sitting pose. */
    boolean isEmberlingSitting();
}
