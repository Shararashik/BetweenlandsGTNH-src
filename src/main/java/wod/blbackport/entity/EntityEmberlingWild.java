package wod.blbackport.entity;

import cpw.mods.fml.relauncher.ReflectionHelper;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * Port of the 1.12 EntityEmberlingWild (Patchy Islands, on Hearthgrove logs): hostile amphibious lizard, 30 health,
 * attack 2, fire immune, does not drown. At a target 2..5 blocks away it may breathe fire (1 in 8 per tick on the
 * ground): flame particles, and the target is set on fire for 5 s if it stands in the flame line (up to 4 blocks).
 * Swims: in water it moves like 1.12 EmberlingMoveHelper (wobbling, towards the next path point or its target) with the
 * 1.12 water travel (0.1 thrust, 0.9 drag, slow bob without a target); 1.7.10 has no swimming navigator, so in water
 * it follows the ground navigator (which may path through water) or heads straight for its target. The 1.12 tail part
 * (MultiPartEntityPart, not damageable) only places the tail flame particles here. Loot as 1.12 emberling.json: 1
 * octine nugget (+1..3 per looting level), if killed by a player 1..2 times 0..1 Undying Ember (+0..1 looting).
 * Taming with an Undying Ember: EntityEmberlingTame (0.137). Not ported: seasonal loot.
 */
public class EntityEmberlingWild extends EntityMob implements IEntityBL, ISpawnLogged, IEmberling {

    private static final int IS_FLAME_ATTACKING = 20;
    public float animationTicks, prevAnimationTicks;
    private final MoveHelper move;

    public EntityEmberlingWild(World world) {
        super(world);
        this.setSize(0.9F, 0.85F);
        this.stepHeight = 1.0F; // stepHeight
        this.isImmuneToFire = true; // isImmuneToFire
        this.move = new MoveHelper(this);
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, this.move, "field_70765_h", "moveHelper");
        this.getNavigator().setCanSwim(true); // setCanSwim
        this.getNavigator().setAvoidsWater(true); // setAvoidsWater (1.12 PathNodeType.WATER priority 100)
        this.tasks.addTask(0, new AIFlameBreath(this));
        this.tasks.addTask(1, new EntityAIAttackMeleeBL(this, 0.65D, false, 4.0D)); // 1.12 AIEmberlingAttack: reach 4 + target width
        this.tasks.addTask(2, new EntityAIWander(this, 0.6D));
        this.tasks.addTask(3, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(4, new EntityAILookIdle(this));
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, false, true));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(IS_FLAME_ATTACKING, Byte.valueOf((byte) 0));
    }

    public void setIsFlameAttacking(boolean b) {
        this.dataWatcher.updateObject(IS_FLAME_ATTACKING, Byte.valueOf((byte) (b ? 1 : 0)));
    }

    @Override
    public boolean getIsFlameAttacking() {
        return this.dataWatcher.getWatchableObjectByte(IS_FLAME_ATTACKING) != 0;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.25D);
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":emberling.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":emberling.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":emberling.death"; }

    @Override
    public boolean attackEntityAsMob(Entity e) { // attackEntityAsMob: plain mob damage (int of the attribute), no knockback
        return e.attackEntityFrom(DamageSource.causeMobDamage(this), (int) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public boolean getCanSpawnHere() { // getCanSpawnHere (1.12: block below allows spawning, not peaceful)
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL && this.worldObj.checkNoEntityCollision(this.boundingBox)
                && this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox).isEmpty();
    }

    @Override
    public boolean isPushedByWater() { // isPushedByWater
        return false;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 3;
    }

    @Override
    public float animationTicks() { return this.animationTicks; }

    @Override
    public boolean isEmberlingSitting() { return false; }

    @Override
    public float smoothedAngle(float pt) {
        return this.prevAnimationTicks + (this.animationTicks - this.prevAnimationTicks) * pt;
    }

    /** 1.12 tail part position (1.85 behind the body, 0.2 up). */
    private double[] tailPos() {
        double a = Math.toRadians(this.renderYawOffset); // renderYawOffset
        return new double[]{this.posX + Math.sin(a) * 1.85D, this.posY + 0.2D, this.posZ - Math.cos(a) * 1.85D};
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote) {
            if (!this.getIsFlameAttacking() && this.ticksExisted % 5 == 0) {
                double[] t = this.tailPos();
                this.flameParticles(t[0], t[1] + 0.25D, t[2], this.rand);
            }
            if (this.getIsFlameAttacking()) this.flameBreathParticles();
        }
    }

    private void flameParticles(double x, double y, double z, Random r) {
        for (int i = 0; i < 3; i++) {
            int mx = r.nextBoolean() ? 1 : -1, mz = r.nextBoolean() ? 1 : -1;
            double vy = r.nextFloat() * 0.05D, vz = r.nextFloat() * 0.025D * mz, vx = r.nextFloat() * 0.025D * mx;
            if (this.isInWater()) {
                this.worldObj.spawnParticle("bubble", x, y, z, vx, vy, vz);
                this.worldObj.spawnParticle("smoke", x, y, z, vx, vy, vz);
            } else {
                this.worldObj.spawnParticle("flame", x, y, z, vx, vy, vz);
            }
        }
    }

    private void flameBreathParticles() {
        Vec3 look = this.getLook(1.0F).normalize(); // getLook().normalize()
        double a = Math.toRadians(this.renderYawOffset);
        double ox = -Math.sin(a), oz = Math.cos(a);
        float speed = 0.15F;
        for (int i = 0; i < 5; i++) {
            int mx = this.rand.nextBoolean() ? 1 : -1, my = this.rand.nextBoolean() ? 1 : -1, mz = this.rand.nextBoolean() ? 1 : -1;
            double vx = this.rand.nextFloat() * 0.1D * mx, vy = this.rand.nextFloat() * 0.1D * my, vz = this.rand.nextFloat() * 0.1D * mz;
            this.worldObj.spawnParticle("flame", this.posX + ox + vx, this.posY + this.getEyeHeight() * 0.75D + vy, this.posZ + oz + vz,
                    look.xCoord * speed, look.yCoord * speed, look.zCoord * speed);
        }
    }

    /** 1.12 travel: in water (server) 0.1 thrust, 0.9 drag, a slow bob without a target. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // moveEntityWithHeading
        if (!this.worldObj.isRemote && this.isInWater()) {
            this.moveFlying(strafe, forward, 0.1F); // moveFlying (moveRelative)
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY *= 0.9D;
            this.motionZ *= 0.9D;
            if (this.getAttackTarget() == null) this.motionY += Math.sin(this.ticksExisted * 0.05D) * 0.0035D - 0.0002D;
            this.prevLimbSwingAmount = this.limbSwingAmount;
            double dx = this.posX - this.prevPosX, dz = this.posZ - this.prevPosZ;
            float f = Math.min(MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F, 1.0F);
            this.limbSwingAmount += (f - this.limbSwingAmount) * 0.4F;
            this.limbSwing += this.limbSwingAmount;
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.inWall || source == DamageSource.drown) return false; // inWall, drown
        return super.attackEntityFrom(source, damage);
    }

    @Override
    public float getBlockPathWeight(int x, int y, int z) { // getBlockPathWeight
        return 0.5F;
    }

    @Override
    protected boolean isValidLightLevel() { // isValidLightLevel: 1.12 getCanSpawnHere has no light check
        return true;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // emberling.json
        int nuggets = 1;
        for (int i = 0; i < looting; i++) nuggets += 1 + this.rand.nextInt(3);
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.octineNugget, nuggets), 0.0F);
        if (recentlyHit) {
            int rolls = 1 + this.rand.nextInt(2);
            for (int i = 0; i < rolls; i++) {
                int n = this.rand.nextInt(2) + Math.round(looting * this.rand.nextFloat());
                if (n > 0) this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.undyingEmber, n), 0.0F);
            }
        }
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

    /** 1.12 EntityAIFlameBreath. */
    static class AIFlameBreath extends EntityAIBase {
        private final EntityEmberlingWild emberling;
        private EntityLivingBase target;
        private int missileCount, shootCount;

        AIFlameBreath(EntityEmberlingWild e) {
            this.emberling = e;
            this.setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() {
            this.target = this.emberling.getAttackTarget();
            if (this.target == null || this.emberling.isInWater()) return false;
            double distance = this.emberling.getDistanceSqToEntity(this.target);
            return distance >= 4.0D && distance <= 25.0D && this.emberling.onGround && this.emberling.rand.nextInt(8) == 0;
        }

        @Override
        public boolean continueExecuting() {
            return this.shootCount != -1 && this.missileCount != -1 && this.emberling.recentlyHit <= 40; // recentlyHit
        }

        @Override
        public void startExecuting() {
            this.missileCount = 0;
            this.shootCount = 0;
            this.emberling.worldObj.playSoundAtEntity(this.emberling, WoDBetweenlandsBackport.MODID + ":emberling.flames", 1.0F, 1.0F);
        }

        @Override
        public void resetTask() {
            this.shootCount = -1;
            this.missileCount = -1;
            if (this.emberling.getIsFlameAttacking()) this.emberling.setIsFlameAttacking(false);
        }

        @Override
        public void updateTask() {
            if (this.target == null) return;
            if (!this.emberling.getIsFlameAttacking()) this.emberling.setIsFlameAttacking(true);
            this.emberling.getLookHelper().setLookPositionWithEntity(this.target, 30.0F, 30.0F);
            float f = (float) Math.atan2(this.target.posZ - this.emberling.posZ, this.target.posX - this.emberling.posX);
            int distance = MathHelper.floor_float(this.emberling.getDistanceToEntity(this.target));
            this.missileCount++;
            if (this.missileCount % 5 == 0) {
                this.shootCount++;
                double d2 = this.shootCount;
                int bx = MathHelper.floor_double(this.emberling.posX + MathHelper.cos(f) * d2), by = MathHelper.floor_double(this.emberling.posY),
                        bz = MathHelper.floor_double(this.emberling.posZ + MathHelper.sin(f) * d2);
                List<?> list = this.emberling.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(bx, by, bz, bx + 1, by + 1, bz + 1));
                for (Object o : list) {
                    EntityLivingBase e = (EntityLivingBase) o;
                    if (e == this.target && !e.isBurning()) e.setFire(5);
                }
            }
            if (this.shootCount >= distance || this.shootCount >= 4) this.resetTask();
        }
    }

    /** Vanilla move helper on land, 1.12 EmberlingMoveHelper in water. */
    static class MoveHelper extends EntityMoveHelper {
        private final EntityEmberlingWild emberling;
        private double tx, ty, tz, speed;
        private boolean update;

        MoveHelper(EntityEmberlingWild e) {
            super(e);
            this.emberling = e;
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            super.setMoveTo(x, y, z, speed);
            this.tx = x;
            this.ty = y;
            this.tz = z;
            this.speed = speed;
            this.update = true;
        }

        @Override
        public void onUpdateMoveHelper() {
            EntityEmberlingWild e = this.emberling;
            if (!e.isInWater()) {
                this.update = false;
                super.onUpdateMoveHelper();
                return;
            }
            EntityLivingBase target = e.getAttackTarget();
            PathEntity path = e.getNavigator().getPath();
            boolean go = this.update && path != null && !path.isFinished();
            if (!go && target != null) { // no swimming navigator in 1.7.10: head for the target
                this.tx = target.posX;
                this.ty = target.posY;
                this.tz = target.posZ;
                this.speed = 1.0D;
                go = true;
            }
            this.update = false;
            if (!go) {
                e.setAIMoveSpeed(0.0F);
                e.setMoveForward(0.0F);
                return;
            }
            double d0 = this.tx - e.posX, d1 = this.ty - e.posY, d2 = this.tz - e.posZ;
            double d3 = MathHelper.sqrt_double(d0 * d0 + d1 * d1 + d2 * d2);
            if (d3 < 1.0E-4D) return;
            d1 = d1 / d3;
            float f = (float) (Math.atan2(d2, d0) * (180D / Math.PI)) - 90.0F;
            e.rotationYaw = limitAngle(e.rotationYaw, f, 90.0F);
            e.renderYawOffset = e.rotationYaw;
            float f1 = (float) (this.speed * e.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
            e.setAIMoveSpeed(e.getAIMoveSpeed() + (f1 - e.getAIMoveSpeed()) * 0.125F); // setAIMoveSpeed(getAIMoveSpeed + ...)
            double d4 = Math.sin((e.ticksExisted + e.getEntityId()) * 0.5D) * 0.05D;
            double d5 = Math.cos(e.rotationYaw * 0.017453292F), d6 = Math.sin(e.rotationYaw * 0.017453292F);
            e.motionX += d4 * d5;
            e.motionZ += d4 * d6;
            d4 = Math.sin((e.ticksExisted + e.getEntityId()) * 0.75D) * 0.05D;
            e.motionY += d4 * (d6 + d5) * 0.25D;
            if (Math.abs(e.motionY) < 0.35) {
                e.motionY += e.getAIMoveSpeed() * d1 * 0.1D * (2 + (d1 > 0 ? 0.4 : 0) + (e.isCollidedHorizontally ? 20 : 0)); // isCollidedHorizontally
            }
            e.getLookHelper().setLookPosition(e.posX + d0 / d3 * 2.0D, e.getEyeHeight() + e.posY + d1 / d3, e.posZ + d2 / d3 * 2.0D, 10.0F, 40.0F);
        }

        private static float limitAngle(float from, float to, float max) {
            float f = MathHelper.wrapAngleTo180_float(to - from);
            if (f > max) f = max;
            if (f < -max) f = -max;
            float r = from + f;
            if (r < 0.0F) r += 360.0F;
            else if (r > 360.0F) r -= 360.0F;
            return r;
        }
    }
}
