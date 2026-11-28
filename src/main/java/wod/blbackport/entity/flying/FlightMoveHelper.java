package wod.blbackport.entity.flying;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.util.MathHelper;

/**
 * Port of the 1.12 FlightMoveHelper: accelerates straight towards the target point (speed x movement speed attribute),
 * slowing near it, course changes every 2..6 ticks, turns up to 90 degrees. STRAFE is not used by the ported mobs.
 */
public class FlightMoveHelper extends EntityMoveHelper {

    protected final EntityLiving entity;
    protected double posX, posY, posZ, speed;
    protected boolean update;
    protected int courseChangeCooldown;
    protected boolean blocked = false;

    public FlightMoveHelper(EntityLiving entity) {
        super(entity);
        this.entity = entity;
    }

    @Override
    public boolean isUpdating() { return this.update; }

    @Override
    public double getSpeed() { return this.speed; }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.speed = speed;
        this.update = true;
    }

    @Override
    public void onUpdateMoveHelper() {
        IAttributeInstance attr = this.entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        double speed = this.speed * (attr != null ? attr.getAttributeValue() : 1.0D);
        if (!this.update) return;
        double dx = this.posX - this.entity.posX, dy = this.posY - this.entity.posY, dz = this.posZ - this.entity.posZ;
        double dist = dx * dx + dy * dy + dz * dz;
        if (this.courseChangeCooldown-- <= 0) {
            this.courseChangeCooldown += this.entity.getRNG().nextInt(5) + 2;
            dist = MathHelper.sqrt_double(dist);
            if (this.isNotColliding(dist)) {
                if (dist < this.entity.width + speed) speed *= dist / (this.entity.width + speed);
                if (dist < 0.01D) {
                    this.entity.setMoveForward(0);
                    this.update = false;
                } else {
                    this.entity.motionX += dx / dist * speed;
                    this.entity.motionY += dy / dist * speed;
                    this.entity.motionZ += dz / dist * speed;
                    float yaw = (float) (Math.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
                    this.entity.rotationYaw = limitAngle(this.entity.rotationYaw, yaw, 90.0F);
                    this.entity.setAIMoveSpeed((float) speed);
                }
                this.blocked = false;
            } else {
                this.blocked = true;
            }
            if (this.blocked) this.update = false;
        }
    }

    public boolean isBlocked() {
        return this.blocked;
    }

    /** 1.12: steps along the way and asks isBlocked(box) (false by default). */
    protected boolean isNotColliding(double step) {
        return true;
    }

    protected static float limitAngle(float from, float to, float max) {
        float f = MathHelper.wrapAngleTo180_float(to - from);
        if (f > max) f = max;
        if (f < -max) f = -max;
        float r = from + f;
        if (r < 0.0F) r += 360.0F;
        else if (r > 360.0F) r -= 360.0F;
        return r;
    }
}
