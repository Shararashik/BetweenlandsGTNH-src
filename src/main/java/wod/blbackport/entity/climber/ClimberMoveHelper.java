package wod.blbackport.entity.climber;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;
import wod.blbackport.util.V3;

/** Port of the 1.12 ClimberMoveHelper: turns towards the target projected onto the surface the climber walks on. */
public class ClimberMoveHelper extends EntityMoveHelper {

    private static final int[][] FACINGS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    protected final EntityClimberBase climber;
    protected double posX, posY, posZ, speed;
    protected boolean update;

    public ClimberMoveHelper(EntityClimberBase entity) {
        super(entity);
        this.climber = entity;
    }

    @Override
    public boolean isUpdating() { // isUpdating
        return this.update;
    }

    @Override
    public double getSpeed() { // getSpeed
        return this.speed;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) { // setMoveTo
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.speed = speed;
        this.update = true;
    }

    @Override
    public void onUpdateMoveHelper() { // onUpdateMoveHelper
        double speed = this.climber.getMovementSpeed() * this.speed;
        if (this.update) {
            this.update = false;
            Object[] walkingSide = this.climber.getWalkingSide();
            int[] f = FACINGS[(Integer) walkingSide[0]];
            V3 normal = new V3(f[0], f[1], f[2]);
            double dx = this.posX - this.climber.posX;
            double dy = this.posY + 0.5f - (this.climber.posY + this.climber.height / 2.0f);
            double dz = this.posZ - this.climber.posZ;
            V3 dir = new V3(dx, dy, dz);
            V3 targetDir = dir.sub(normal.scale(dir.dot(normal)));
            double targetDist = targetDir.length();
            targetDir = targetDir.normalize();
            if (targetDist < 0.0001D) {
                this.climber.setMoveForward(0); // setMoveForward
            } else {
                EntityClimberBase.Orientation orientation = this.climber.getOrientation(1);
                float rx = (float) orientation.forward.dot(targetDir);
                float ry = (float) orientation.right.dot(targetDir);
                this.climber.rotationYaw = limitAngle(this.climber.rotationYaw, 270.0f - (float) Math.toDegrees(Math.atan2(rx, ry)), 90.0f);
                this.climber.setAIMoveSpeed((float) speed); // setAIMoveSpeed (also sets moveForward)
            }
        } else {
            this.climber.setMoveForward(0);
        }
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
