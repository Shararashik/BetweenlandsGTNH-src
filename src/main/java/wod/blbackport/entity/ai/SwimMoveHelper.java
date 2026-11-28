package wod.blbackport.entity.ai;

import java.util.Random;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * The 1.12 move helpers of the Betweenlands water creatures (AnadiaMoveHelper, OlmMoveHelper, CaveFishMoveHelper; the
 * last two are identical): turn toward the target by up to 90 degrees a tick, ease the AI speed in by 1/8, wiggle
 * sideways and up and down, move up or down toward the target, look ahead.
 * 1.7.10 pathfinding cannot swim and EntityLiving.moveHelper is private, so the creature calls update() from
 * updateAITasks and its AI picks water spots and steers straight to them (moveTo). Only the wiggle differs:
 * Anadia amplitude size * 0.05 and angle yaw * size * 0.01, Olm and Cave Fish height * 0.05 and the yaw in radians.
 */
public class SwimMoveHelper {

    /** Implemented by creatures that use it. */
    public interface Swimmer {
        SwimMoveHelper getSwimHelper();
    }

    protected final EntityCreature entity;
    private double tx, ty, tz, speed;
    private boolean active;
    private int timeout;

    public SwimMoveHelper(EntityCreature entity) {
        this.entity = entity;
    }

    /** Side wiggle amplitude (1.12: height * 0.05 for Olm and Cave Fish). */
    protected double wiggleAmplitude() {
        return this.entity.height * 0.05D;
    }

    /** Angle of the side wiggle (1.12: yaw in radians for Olm and Cave Fish). */
    protected double wiggleAngle() {
        return this.entity.rotationYaw * 0.017453292F;
    }

    public void moveTo(double x, double y, double z, double speed) {
        this.tx = x;
        this.ty = y;
        this.tz = z;
        this.speed = speed;
        this.active = true;
        this.timeout = 200;
    }

    public void stop() {
        this.active = false;
    }

    public boolean isActive() {
        return this.active;
    }

    public void update() {
        EntityCreature a = this.entity;
        if (!this.active || !a.isInWater() || --this.timeout <= 0) {
            this.active = false;
            a.setAIMoveSpeed(0.0F); // setAIMoveSpeed
            return;
        }
        double dx = this.tx - a.posX, dy = this.ty - a.posY, dz = this.tz - a.posZ;
        double dist = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
        if (dist < 1.0D) {
            this.active = false;
            a.setAIMoveSpeed(0.0F);
            return;
        }
        dy /= dist;
        float targetAngle = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        a.rotationYaw = limitAngle(a.rotationYaw, targetAngle, 90.0F);
        a.renderYawOffset = a.rotationYaw; // renderYawOffset
        float travelSpeed = (float) (this.speed * a.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
        a.setAIMoveSpeed(a.getAIMoveSpeed() + (travelSpeed - a.getAIMoveSpeed()) * 0.125F); // getAIMoveSpeed
        double wiggle = Math.sin((a.ticksExisted + a.getEntityId()) * 0.5D) * this.wiggleAmplitude();
        double angle = this.wiggleAngle();
        double wx = Math.cos(angle), wz = Math.sin(angle);
        a.motionX += wiggle * wx;
        a.motionZ += wiggle * wz;
        wiggle = Math.sin((a.ticksExisted + a.getEntityId()) * 0.75D) * 0.05D;
        a.motionY += wiggle * (wz + wx) * 0.25D;
        a.motionY += a.getAIMoveSpeed() * dy * 0.1D;
        a.getLookHelper().setLookPosition(a.posX + dx / dist * 2.0D, a.getEyeHeight() + a.posY + dy, a.posZ + dz / dist * 2.0D, 10.0F, 40.0F); // setLookPosition
    }

    private static float limitAngle(float from, float to, float max) {
        float d = MathHelper.wrapAngleTo180_float(to - from); // wrapAngleTo180_float
        if (d > max) d = max;
        if (d < -max) d = -max;
        return from + d;
    }

    /** Water a swimmer can move in (not lava). */
    public static boolean isSwimmable(World world, int x, int y, int z) {
        return world.getBlock(x, y, z).getMaterial().isLiquid() && world.getBlock(x, y, z) != Blocks.lava
                && world.getBlock(x, y, z) != Blocks.flowing_lava;
    }

    /** Steers the swimmer to a random water spot. @return false if none of 10 tries is water */
    public static boolean wanderTo(EntityCreature c, SwimMoveHelper helper, int h, int v, double speed) {
        Random r = c.getRNG();
        for (int i = 0; i < 10; i++) {
            int x = MathHelper.floor_double(c.posX) + r.nextInt(2 * h + 1) - h;
            int y = MathHelper.floor_double(c.posY) + r.nextInt(2 * v + 1) - v;
            int z = MathHelper.floor_double(c.posZ) + r.nextInt(2 * h + 1) - h;
            if (isSwimmable(c.worldObj, x, y, z)) {
                helper.moveTo(x + 0.5D, y + 0.5D, z + 0.5D, speed);
                return true;
            }
        }
        return false;
    }

    /** 1.12 EntityAIWander(speed, chance) for a swimmer: a random water spot within +-10 / +-7. */
    public static class AIWander extends EntityAIBase {
        private final EntityCreature entity;
        private final SwimMoveHelper helper;
        private final double speed;
        private final int chance;

        public AIWander(EntityCreature entity, SwimMoveHelper helper, double speed, int chance) {
            this.entity = entity;
            this.helper = helper;
            this.speed = speed;
            this.chance = chance;
            this.setMutexBits(1); // setMutexBits
        }

        @Override
        public boolean shouldExecute() {
            if (!this.entity.isInWater() || this.helper.isActive() || this.entity.getRNG().nextInt(this.chance) != 0) return false;
            return wanderTo(this.entity, this.helper, 10, 7, this.speed);
        }

        @Override
        public boolean continueExecuting() {
            return this.helper.isActive();
        }
    }
}
