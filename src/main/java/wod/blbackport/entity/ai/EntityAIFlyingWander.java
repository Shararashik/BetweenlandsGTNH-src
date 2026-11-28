package wod.blbackport.entity.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Port of the 1.12 EntityAIFlyingWander: a random point within 15/4 blocks (1 in chance per tick); if it is 8+ blocks
 * above the ground (FlightMoveHelper.getGroundHeight: the top block under open sky, else the first non-air block
 * within 8 below) it is lowered by 6.
 */
public class EntityAIFlyingWander extends EntityAIBase {

    protected final EntityCreature entity;
    protected double x, y, z;
    protected final double speed;
    protected final int executionChance;
    protected boolean mustUpdate;

    public EntityAIFlyingWander(EntityCreature entity, double speed, int chance) {
        this.entity = entity;
        this.speed = speed;
        this.executionChance = chance;
        this.setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (!this.mustUpdate && this.entity.getRNG().nextInt(this.executionChance) != 0) return false;
        Vec3 p = RandomPositionGenerator.findRandomTarget(this.entity, 15, 4); // findRandomTarget
        if (p == null) return false;
        int ground = groundHeight(this.entity.worldObj, MathHelper.floor_double(p.xCoord), MathHelper.floor_double(p.yCoord), MathHelper.floor_double(p.zCoord), 8, 0);
        double py = p.yCoord;
        if (py - ground >= 8) py -= 6;
        this.x = p.xCoord;
        this.y = py;
        this.z = p.zCoord;
        this.mustUpdate = false;
        return true;
    }

    /** 1.12 FlightMoveHelper.getGroundHeight. */
    public static int groundHeight(World world, int x, int y, int z, int maxIter, int fallback) {
        if (world.canBlockSeeTheSky(x, y, z)) return world.getHeightValue(x, z); // canBlockSeeTheSky, getHeightValue
        for (int i = 0; i < maxIter; i++) {
            if (!world.isAirBlock(x, y - i, z)) return y - i;
        }
        return fallback;
    }

    @Override
    public boolean continueExecuting() {
        return !this.entity.getNavigator().noPath() && !this.entity.getMoveHelper().isUpdating();
    }

    @Override
    public void startExecuting() {
        if (!this.entity.getMoveHelper().isUpdating()) this.entity.getNavigator().tryMoveToXYZ(this.x, this.y, this.z, this.speed);
    }

    public void makeUpdate() {
        this.mustUpdate = true;
    }
}
