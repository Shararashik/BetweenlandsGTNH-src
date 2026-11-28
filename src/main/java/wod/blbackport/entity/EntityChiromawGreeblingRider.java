package wod.blbackport.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIFlyingWander;
import wod.blbackport.entity.flying.EntityFlyingMobBL;

/**
 * Port of the 1.12 EntityChiromawGreeblingRider (with the 1.12 EntityChiromaw base it uses; the 1.7.10 Chiromaw keeps
 * its own class): a greebling flying a chiromaw in the sky, armed with a slingshot. It targets what 1.12 gives it:
 * whoever hurts it, Chiromaw Matriarchs (when they are ported) and Draeton pullers (not in 1.7.10), so it leaves the
 * player alone until attacked. Keeps 8..128 blocks from its target (flies towards it beyond 8, away within 8), reloads
 * (timer to 90, slingshot pull sound), shoots a betweenstone pebble (damage 2) at a target 6..24 blocks away, giggles
 * on a hit. 10 health, 2 attack. On death the greebling floats down on a volarpad leaf (EntityGreeblingVolarpadFloater).
 * Loot as 1.12 chiromaw.json: 0..1 chiromaw wing (+0..1 looting; the 1.7.10 item).
 */
public class EntityChiromawGreeblingRider extends EntityFlyingMobBL implements IEntityBL, ISpawnLogged {

    private static final int IS_SHOOTING = 20, RELOAD_TIMER = 21;
    public boolean playPullSound;

    public EntityChiromawGreeblingRider(World world) {
        super(world);
        this.setSize(0.7F, 0.9F);
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AISlingshotAttack(this));
        this.tasks.addTask(2, new AIMoveTowardsTargetWithDistance(this, 1.5D, 8, 128));
        this.tasks.addTask(3, new EntityAIFlyingWander(this, 0.75D, 5));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(3, new AIFindMatriarch(this));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(IS_SHOOTING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(RELOAD_TIMER, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(30.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.095D);
    }

    public boolean getIsShooting() { return this.dataWatcher.getWatchableObjectByte(IS_SHOOTING) != 0; }

    public void setIsShooting(boolean b) { this.dataWatcher.updateObject(IS_SHOOTING, Byte.valueOf((byte) (b ? 1 : 0))); }

    public int getReloadTimer() { return this.dataWatcher.getWatchableObjectInt(RELOAD_TIMER); }

    public void setReloadTimer(int t) { this.dataWatcher.updateObject(RELOAD_TIMER, Integer.valueOf(t)); }

    public boolean isPulling() {
        int t = this.getReloadTimer();
        return t > 0 && t < 90;
    }

    /** The 1.12 EntityChiromaw hanging state (always false for the rider). */
    public boolean getIsHanging() {
        return false;
    }

    @Override
    public boolean getCanSpawnHere() {
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        // 1.12 EntityChiromaw.onUpdate
        if (!this.worldObj.isRemote && this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) this.setDead();
        if (this.isJumping && this.isInWater()) this.getMoveHelper().setMoveTo(this.posX, this.posY + 1, this.posZ, 1.0D); // isJumping: out of water
        if (this.motionY < 0.0D && this.getAttackTarget() == null) this.motionY *= 0.25D;
        int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY) - 1, bz = MathHelper.floor_double(this.posZ);
        if (this.worldObj.isSideSolid(bx, by, bz, net.minecraftforge.common.util.ForgeDirection.UP)) {
            this.getMoveHelper().setMoveTo(this.posX, this.posY + 1, this.posZ, 1.0D);
        }
        // rider
        if (!this.worldObj.isRemote) {
            int t = this.getReloadTimer();
            if (this.getAttackTarget() != null) {
                if (t < 90 && !this.getIsShooting()) this.setReloadTimer(Math.min(90, t + 2));
                if (t >= 90 && this.getIsShooting() && t < 100) this.setReloadTimer(Math.min(102, t + 4));
            } else if (t > 0 && !this.getIsShooting()) {
                this.setReloadTimer(Math.max(0, t - 2));
            }
            if (this.getReloadTimer() <= 0) this.playPullSound = true;
            if (this.isPulling() && this.playPullSound) {
                this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":slingshot.charge", 1.0F, 1.0F);
                this.playPullSound = false;
            }
        }
    }

    @Override
    protected void onDeathUpdate() { // onDeathUpdate
        super.onDeathUpdate();
        if (!this.worldObj.isRemote && this.isDead) {
            this.worldObj.spawnEntityInWorld(new EntityGreeblingVolarpadFloater(this.worldObj, this.posX, this.posY, this.posZ));
        }
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":chiromawRider.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":flyingFiend.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":flyingFiend.death"; }

    @Override
    public boolean attackEntityAsMob(Entity e) { // useStandardAttack
        return e.attackEntityFrom(DamageSource.causeMobDamage(this), (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 3;
    }

    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return 0.5F;
    }

    @Override
    protected boolean isValidLightLevel() { // isValidLightLevel
        return true;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // chiromaw.json
        int n = this.rand.nextInt(2) + Math.round(looting * this.rand.nextFloat());
        if (n > 0) this.entityDropItem(new ItemStack(BLItemRegistry.chiromawWing, n), 0.0F);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onInitialSpawn: the slingshot in the off hand (drawn by the renderer)
        return data;
    }

    @Override
    public String pageName() {
        return null;
    }

    // natural spawn log
    private boolean loadedFromDisk, fromEgg, spawnLogged;

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
    }

    @Override
    public boolean takeNaturalSpawnLog() {
        if (this.loadedFromDisk || this.fromEgg || this.spawnLogged) return false;
        this.spawnLogged = true;
        return true;
    }

    @Override
    public void markFromEgg() {
        this.fromEgg = true;
    }

    /** 1.12 EntityAIFindNearestTarget for Chiromaw Matriarchs (none until the matriarch is ported; draeton pullers do not exist in 1.7.10). */
    static class AIFindMatriarch extends EntityAIBase {
        private final EntityChiromawGreeblingRider rider;
        private EntityLivingBase target;

        AIFindMatriarch(EntityChiromawGreeblingRider r) {
            this.rider = r;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (this.rider.rand.nextInt(10) != 0 || MATRIARCH == null) return false;
            List<?> list = this.rider.worldObj.getEntitiesWithinAABB(MATRIARCH, this.rider.boundingBox.copy().expand(90, 90, 90));
            double best = Double.MAX_VALUE;
            this.target = null;
            for (Object o : list) {
                EntityLivingBase e = (EntityLivingBase) o;
                double d = this.rider.getDistanceSqToEntity(e);
                if (e.isEntityAlive() && this.rider.canEntityBeSeen(e) && d < best) {
                    best = d;
                    this.target = e;
                }
            }
            if (this.target == null) return false;
            if (best <= 576.0D) this.rider.worldObj.playSoundAtEntity(this.rider, WoDBetweenlandsBackport.MODID + ":greebling.hey", 0.5F, 1.0F);
            return true;
        }

        @Override
        public void startExecuting() {
            this.rider.setAttackTarget(this.target);
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase t = this.rider.getAttackTarget();
            return t != null && t.isEntityAlive() && this.rider.getDistanceSqToEntity(t) < 90 * 90;
        }
    }

    /** Set when the Chiromaw Matriarch is ported. */
    public static Class<? extends EntityLivingBase> MATRIARCH = null;

    /** 1.12 EntityAISlingshotAttack. */
    static class AISlingshotAttack extends EntityAIBase {
        private final EntityChiromawGreeblingRider rider;
        private EntityLivingBase target;

        AISlingshotAttack(EntityChiromawGreeblingRider r) {
            this.rider = r;
            this.setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() {
            this.target = this.rider.getAttackTarget();
            if (this.target == null) return false;
            double d = this.rider.getDistanceSqToEntity(this.target);
            return d >= 36.0D && d <= 576.0D && this.rider.getReloadTimer() >= 90;
        }

        @Override
        public boolean continueExecuting() {
            return this.target != null && this.rider.recentlyHit <= 40 && this.rider.getReloadTimer() >= 90;
        }

        @Override
        public void updateTask() {
            if (!this.rider.getIsShooting()) this.rider.setIsShooting(true);
            if (this.target != null) {
                this.rider.faceEntity(this.target, 30F, 30F);
                this.rider.getLookHelper().setLookPositionWithEntity(this.target, 30.0F, 30.0F);
                if (this.rider.getReloadTimer() == 90) {
                    double tx = this.target.posX - this.rider.posX;
                    double ty = this.target.boundingBox.minY + this.target.height / 2.0F - (this.rider.posY + this.rider.height / 2.0F);
                    double tz = this.target.posZ - this.rider.posZ;
                    double dist = MathHelper.sqrt_double(tx * tx + tz * tz);
                    EntityBetweenstonePebble pebble = new EntityBetweenstonePebble(this.rider.worldObj, this.rider);
                    pebble.setDamage(2D);
                    pebble.setThrowableHeading(tx, ty + dist * 0.1D, tz, 1.6F, 0F);
                    this.rider.worldObj.spawnEntityInWorld(pebble);
                    this.rider.worldObj.playSoundAtEntity(this.rider, WoDBetweenlandsBackport.MODID + ":slingshot.shoot", 1F,
                            1F + (this.rider.rand.nextFloat() - this.rider.rand.nextFloat()) * 0.8F);
                    this.rider.playPullSound = true;
                }
            }
            if (this.rider.getReloadTimer() == 102 && this.rider.getIsShooting()) {
                this.rider.setIsShooting(false);
                this.rider.setReloadTimer(0);
                this.rider.playPullSound = true;
                this.target = null;
            }
        }

        @Override
        public void resetTask() {
            this.target = null;
        }
    }

    /** 1.12 EntityAIMoveTowardsTargetWithDistance: towards a target farther than min, away from one closer than min. */
    static class AIMoveTowardsTargetWithDistance extends EntityAIBase {
        private final EntityChiromawGreeblingRider rider;
        private EntityLivingBase target;
        private double mx, my, mz;
        private final double speed;
        private final float min, max;

        AIMoveTowardsTargetWithDistance(EntityChiromawGreeblingRider r, double speed, float min, float max) {
            this.rider = r;
            this.speed = speed;
            this.min = min;
            this.max = max;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            this.target = this.rider.getAttackTarget();
            if (this.target == null) return false;
            double d = this.rider.getDistanceSqToEntity(this.target);
            if (d > this.max * this.max) return false;
            Vec3 t = Vec3.createVectorHelper(this.target.posX, this.target.posY, this.target.posZ);
            Vec3 p = d > this.min * this.min ? RandomPositionGenerator.findRandomTargetBlockTowards(this.rider, 8, 3, t) : RandomPositionGenerator.findRandomTargetBlockAwayFrom(this.rider, 16, 2, t);
            if (p == null) return false;
            boolean towards = d > this.min * this.min;
            double dy = Math.abs(p.yCoord - this.rider.posY);
            boolean down = towards ? t.yCoord < this.rider.posY : t.yCoord > this.rider.posY;
            this.mx = p.xCoord;
            this.my = down ? this.rider.posY - dy : this.rider.posY + dy;
            this.mz = p.zCoord;
            return true;
        }

        @Override
        public boolean continueExecuting() {
            return !this.rider.getNavigator().noPath() && this.target.isEntityAlive() && this.target.getDistanceSqToEntity(this.rider) <= this.max * this.max;
        }

        @Override
        public void resetTask() {
            this.target = null;
        }

        @Override
        public void startExecuting() {
            this.rider.getNavigator().tryMoveToXYZ(this.mx, this.my, this.mz, this.speed);
        }
    }
}
