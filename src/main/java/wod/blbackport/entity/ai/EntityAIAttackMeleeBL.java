package wod.blbackport.entity.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.pathfinding.PathEntity;

/**
 * Port of the 1.12 EntityAIAttackMelee. The 1.7.10 EntityAIAttackOnCollide has a fixed reach (2 * width squared plus
 * target width) and attack timing; 1.12 mobs override getAttackReachSqr. Here the reach is
 * reachBase + target width (squared distance), which is what the Betweenlands 1.12 mobs return.
 * Override getAttackReachSqr for other formulas.
 */
public class EntityAIAttackMeleeBL extends EntityAIBase {

    protected final EntityCreature attacker;
    protected int attackTick;
    private final double speedTowardsTarget;
    private final boolean longMemory;
    private final double reachBase;
    private PathEntity path;
    private int delayCounter;
    private double targetX;
    private double targetY;
    private double targetZ;

    public EntityAIAttackMeleeBL(EntityCreature creature, double speed, boolean useLongMemory, double reachBase) {
        this.attacker = creature;
        this.speedTowardsTarget = speed;
        this.longMemory = useLongMemory;
        this.reachBase = reachBase;
        this.setMutexBits(3);
    }

    protected double getAttackReachSqr(EntityLivingBase target) {
        return this.reachBase + target.width;
    }

    private static boolean isCreative(EntityLivingBase e) {
        return e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isCreativeMode; // isCreativeMode (1.7.10 has no spectator)
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase target = this.attacker.getAttackTarget();
        if (target == null || !target.isEntityAlive()) return false;
        this.path = this.attacker.getNavigator().getPathToEntityLiving(target); // getPathToEntityLiving
        if (this.path != null) return true;
        return this.getAttackReachSqr(target) >= this.attacker.getDistanceSq(target.posX, target.boundingBox.minY, target.posZ);
    }

    @Override
    public boolean continueExecuting() {
        EntityLivingBase target = this.attacker.getAttackTarget();
        if (target == null || !target.isEntityAlive()) return false;
        if (!this.longMemory) return !this.attacker.getNavigator().noPath(); // noPath
        if (!this.attacker.isWithinHomeDistance(net.minecraft.util.MathHelper.floor_double(target.posX),
                net.minecraft.util.MathHelper.floor_double(target.posY),
                net.minecraft.util.MathHelper.floor_double(target.posZ))) return false; // isWithinHomeDistance
        return !isCreative(target);
    }

    @Override
    public void startExecuting() {
        this.attacker.getNavigator().setPath(this.path, this.speedTowardsTarget); // setPath
        this.delayCounter = 0;
    }

    @Override
    public void resetTask() { // resetTask
        EntityLivingBase target = this.attacker.getAttackTarget();
        if (target != null && isCreative(target)) this.attacker.setAttackTarget(null); // setAttackTarget
        this.attacker.getNavigator().clearPathEntity(); // clearPathEntity
    }

    @Override
    public void updateTask() {
        EntityLivingBase target = this.attacker.getAttackTarget();
        if (target == null) return;
        this.attacker.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        double d0 = this.attacker.getDistanceSq(target.posX, target.boundingBox.minY, target.posZ);
        --this.delayCounter;
        if ((this.longMemory || this.attacker.getEntitySenses().canSee(target)) && this.delayCounter <= 0
                && (this.targetX == 0.0D && this.targetY == 0.0D && this.targetZ == 0.0D
                    || target.getDistanceSq(this.targetX, this.targetY, this.targetZ) >= 1.0D
                    || this.attacker.getRNG().nextFloat() < 0.05F)) {
            this.targetX = target.posX;
            this.targetY = target.boundingBox.minY;
            this.targetZ = target.posZ;
            this.delayCounter = 4 + this.attacker.getRNG().nextInt(7);
            if (d0 > 1024.0D) this.delayCounter += 10;
            else if (d0 > 256.0D) this.delayCounter += 5;
            if (!this.attacker.getNavigator().tryMoveToEntityLiving(target, this.speedTowardsTarget)) this.delayCounter += 15;
        }
        this.attackTick = Math.max(this.attackTick - 1, 0);
        this.checkAndPerformAttack(target, d0);
    }

    protected void checkAndPerformAttack(EntityLivingBase target, double distSq) {
        if (distSq <= this.getAttackReachSqr(target) && this.attackTick <= 0) {
            this.attackTick = 20;
            this.attacker.swingItem(); // swingItem
            this.attacker.attackEntityAsMob(target); // attackEntityAsMob
        }
    }
}
