package wod.blbackport.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.MathHelper;

/**
 * 1.12 travel() of the Betweenlands water creatures (Anadia, Olm, Cave Fish) in water: moveRelative(.., 0.1), move,
 * motion * 0.75, sink 0.003 a tick without an attack target. For 1.7.10 moveEntityWithHeading, with the limb swing
 * that EntityLivingBase would compute (the swim animations use it).
 */
final class SwimTravel {

    private SwimTravel() {
    }

    static void travel(EntityLiving e, float strafe, float forward) {
        e.moveFlying(strafe, forward, 0.1F); // moveFlying
        e.moveEntity(e.motionX, e.motionY, e.motionZ); // moveEntity
        e.motionX *= 0.75D;
        e.motionY *= 0.75D;
        e.motionZ *= 0.75D;
        if (e.getAttackTarget() == null) e.motionY -= 0.003D; // getAttackTarget
        e.prevLimbSwingAmount = e.limbSwingAmount; // prevLimbSwingAmount = limbSwingAmount
        double dx = e.posX - e.prevPosX, dz = e.posZ - e.prevPosZ;
        float f = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
        if (f > 1.0F) f = 1.0F;
        e.limbSwingAmount += (f - e.limbSwingAmount) * 0.4F;
        e.limbSwing += e.limbSwingAmount; // limbSwing
    }
}
