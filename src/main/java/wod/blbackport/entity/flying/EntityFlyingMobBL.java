package wod.blbackport.entity.flying;

import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Port of the 1.12 EntityFlyingMob: no gravity in the air (0.91 drag, like a ghast), water and lava drag, no fall
 * damage, no ladders. Navigator (FlyingNavigator) and move helper (FlightMoveHelper) go into the private fields of
 * EntityLiving, so vanilla AI tasks use them.
 */
public abstract class EntityFlyingMobBL extends EntityMob {

    protected final FlyingNavigator flyingNavigator;

    public EntityFlyingMobBL(World world) {
        super(world);
        this.flyingNavigator = new FlyingNavigator(this, world);
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, this.flyingNavigator, "field_70699_by", "navigator");
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, this.createMoveHelper(), "field_70765_h", "moveHelper");
    }

    protected FlightMoveHelper createMoveHelper() {
        return new FlightMoveHelper(this);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void fall(float distance) { // fall
    }

    @Override
    protected void updateFallState(double y, boolean onGround) { // updateFallState
    }

    @Override
    public boolean isOnLadder() { // isOnLadder
        return false;
    }

    /** 1.12 EntityFlyingMob.travel. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // moveEntityWithHeading
        if (this.isInWater()) {
            this.moveFlying(strafe, forward, 0.02F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.8D;
            this.motionY *= 0.8D;
            this.motionZ *= 0.8D;
        } else if (this.handleLavaMovement()) { // in lava
            this.moveFlying(strafe, forward, 0.02F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.5D;
            this.motionY *= 0.5D;
            this.motionZ *= 0.5D;
        } else {
            float f = 0.91F;
            if (this.onGround) f = this.slipperinessBelow() * 0.91F;
            float f1 = 0.16277136F / (f * f * f);
            this.moveFlying(strafe, forward, this.onGround ? 0.1F * f1 : 0.02F);
            f = 0.91F;
            if (this.onGround) f = this.slipperinessBelow() * 0.91F;
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= f;
            this.motionY *= f;
            this.motionZ *= f;
        }
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double d1 = this.posX - this.prevPosX, d0 = this.posZ - this.prevPosZ;
        float f2 = Math.min(MathHelper.sqrt_double(d1 * d1 + d0 * d0) * 4.0F, 1.0F);
        this.limbSwingAmount += (f2 - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    private float slipperinessBelow() {
        int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.boundingBox.minY) - 1, z = MathHelper.floor_double(this.posZ);
        return this.worldObj.getBlock(x, y, z).slipperiness;
    }
}
