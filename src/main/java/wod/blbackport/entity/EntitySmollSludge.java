package wod.blbackport.entity;

import cpw.mods.fml.relauncher.ReflectionHelper;
import java.util.List;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.client.model.ControlledAnimation;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.misc.ItemGeneric;

/**
 * Port of the 1.12 EntitySmollSludge (Sludge Plains) with the 1.12 EntitySludge behaviour it inherits (the 1.7.10
 * Sludge has the old slime AI): hides in ground, sand or grass (inactive: small, sunk into the ground, cannot move or be
 * hurt, a hit only wakes it), jumps out at a player within 7 blocks that it can see (or with a target, or 1 in 2200 per
 * tick), may hide again (1 in 350 per tick, on the ground, no target). Hops like a slime (every 10..29 ticks, a third of
 * that when chasing), hurts the player it touches (1, once a second). 14 health, 4 XP, fire immune, no sludge trail
 * (Smoll). Loot: 0..2 Sludge Balls (+0..1 looting each). Not ported: the spook pumpkin head and the seasonal loot.
 */
public class EntitySmollSludge extends EntityLiving implements IMob, IEntityBL, ISpawnLogged {

    private static final int IS_ACTIVE = 20;

    private float squishAmount, squishFactor, prevSquishFactor;
    private boolean wasOnGround;
    public final ControlledAnimation scale = new ControlledAnimation(5);
    protected int attackCooldown = 0;
    private final SludgeMoveHelper sludgeMove;

    public EntitySmollSludge(World world) {
        super(world);
        this.sludgeMove = new SludgeMoveHelper(this);
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, this.sludgeMove, "field_70765_h", "moveHelper");
        this.isImmuneToFire = true; // isImmuneToFire
        this.setSize(0.7F, 0.7F);
        this.experienceValue = 4;
        this.getNavigator().setCanSwim(true); // setCanSwim
        this.tasks.addTask(0, new AIFloat(this));
        this.tasks.addTask(1, new AIAttack(this));
        this.tasks.addTask(2, new AIFaceRandom(this));
        this.tasks.addTask(3, new AIHop(this));
        this.targetTasks.addTask(0, new AIFindNearestPlayer(this));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(IS_ACTIVE, Byte.valueOf((byte) 1));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1.0D); // attackDamage (Smoll)
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.6D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(14.0D); // Smoll
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onInitialSpawn
        int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY), z = MathHelper.floor_double(this.posZ);
        this.setActive(this.worldObj.rand.nextInt(5) == 0 || !this.canHideIn(this.worldObj.getBlock(x, y - 1, z).getMaterial()));
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("wasOnGround", this.wasOnGround);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("wasOnGround")) this.wasOnGround = nbt.getBoolean("wasOnGround");
        this.loadedFromDisk = true;
    }

    public void setActive(boolean b) {
        this.dataWatcher.updateObject(IS_ACTIVE, Byte.valueOf((byte) (b ? 1 : 0)));
    }

    public boolean isActive() {
        return this.dataWatcher.getWatchableObjectByte(IS_ACTIVE) != 0;
    }

    @Override
    public void onUpdate() { // onUpdate
        if (!this.worldObj.isRemote && this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) this.isDead = true;
        if (this.attackCooldown > 0) this.attackCooldown--;
        this.prevSquishFactor = this.squishFactor;
        this.squishFactor += (this.squishAmount - this.squishFactor) * 0.5F;
        if (!this.worldObj.isRemote) {
            if (this.isPlayerNearby(7, 3, 7, 7) || this.getAttackTarget() != null || this.worldObj.rand.nextInt(2200) == 0) {
                if (!this.isActive()) {
                    this.setActive(true);
                    this.motionY += 0.6;
                }
            }
            if (this.isActive()) {
                int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY), z = MathHelper.floor_double(this.posZ);
                if (this.getAttackTarget() == null && this.onGround && this.worldObj.rand.nextInt(350) == 0 && !this.isInWater()
                        && this.canHideIn(this.worldObj.getBlock(x, y - 1, z).getMaterial())) {
                    this.setActive(false);
                }
            } else if (this.isInWater() || !this.onGround) {
                this.setActive(true);
            } else {
                this.motionX = 0;
                this.motionY -= 0.1;
                this.motionZ = 0;
            }
        }
        super.onUpdate();
        this.setSize(this.isActive() ? 0.7F : 0.5F, this.isActive() ? 0.7F : 0.6F); // setNormalSize (Smoll) / setSmallSize
        if (this.onGround && !this.wasOnGround) this.squishAmount = -0.5F;
        else if (!this.onGround && this.wasOnGround) this.squishAmount = 1.0F;
        this.wasOnGround = this.onGround;
        this.squishAmount *= 0.8F;
        if (this.worldObj.isRemote) {
            this.scale.updateTimer();
            if (this.isActive()) this.scale.increaseTimer();
            else this.scale.decreaseTimer();
        }
    }

    protected boolean canHideIn(Material m) {
        return m == Material.ground || m == Material.sand || m == Material.grass; // ground, sand, grass
    }

    public float getSquishFactor(float pt) {
        return this.prevSquishFactor + (this.squishFactor - this.prevSquishFactor) * pt;
    }

    protected int getJumpDelay() {
        return this.rand.nextInt(20) + 10;
    }

    @Override
    protected boolean isMovementBlocked() { // isMovementBlocked
        return super.isMovementBlocked() || !this.isActive();
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) { // onCollideWithPlayer
        if (this.attackCooldown <= 0) {
            this.attackCooldown = 20;
            if (this.isActive() && this.canEntityBeSeen(player) && this.getDistanceSqToEntity(player) < 2.5D
                    && player.attackEntityFrom(DamageSource.causeMobDamage(this), (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue())) {
                this.playSound("mob.attack", 1.0F, (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F);
            }
        }
    }

    @Override
    public int getVerticalFaceSpeed() { // getVerticalFaceSpeed
        return 0;
    }

    @Override
    protected void jump() { // jump
        this.motionY = 0.42D;
        this.isAirBorne = true; // isAirBorne
    }

    @Override
    protected float getSoundPitch() { // getSoundPitch (Smoll)
        return (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.5F;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // sludge.json: 0..2 rolls of a sludge ball, +0..1 looting each
        int rolls = this.rand.nextInt(3);
        for (int i = 0; i < rolls; i++) {
            int n = 1 + Math.round(looting * this.rand.nextFloat());
            this.entityDropItem(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SLUDGE_BALL, n), 0.0F);
        }
    }

    protected boolean isPlayerNearby(double dx, double dy, double dz, double radius) {
        List<?> entities = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.boundingBox.copy().expand(dx, dy, dz)); // getEntitiesWithinAABBExcludingEntity
        for (Object o : entities) {
            if (o instanceof EntityPlayer) {
                EntityPlayer p = (EntityPlayer) o;
                if (this.getDistanceToEntity(p) <= radius && !p.capabilities.isCreativeMode && this.getEntitySenses().canSee(p)) return true;
            }
        }
        return false;
    }

    @Override
    public void knockBack(Entity e, float strength, double xRatio, double zRatio) { // knockBack
        if (this.isActive()) super.knockBack(e, strength, xRatio, zRatio);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean creative = source.getEntity() instanceof EntityPlayer && ((EntityPlayer) source.getEntity()).capabilities.isCreativeMode;
        if (!this.isActive() && !creative) {
            if (!this.worldObj.isRemote) this.setActive(true);
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean getCanSpawnHere() { // getCanSpawnHere
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL && super.getCanSpawnHere();
    }

    @Override
    public String pageName() {
        return null;
    }

    // natural spawn log
    private boolean loadedFromDisk, fromEgg, spawnLogged;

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

    // --- 1.12 EntitySludge AI ---

    /** 1.12 EntityAIFindEntityNearestPlayer (the 1.7.10 target tasks need an EntityCreature). */
    static class AIFindNearestPlayer extends EntityAIBase {
        private final EntitySmollSludge sludge;

        AIFindNearestPlayer(EntitySmollSludge s) {
            this.sludge = s;
            this.setMutexBits(1);
        }

        private double range() {
            return this.sludge.getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue();
        }

        private boolean valid(EntityLivingBase t) {
            return t instanceof EntityPlayer && t.isEntityAlive() && !((EntityPlayer) t).capabilities.disableDamage
                    && this.sludge.getDistanceToEntity(t) <= this.range() && !t.isInvisible(); // disableDamage, isInvisible
        }

        @Override
        public boolean shouldExecute() {
            EntityPlayer p = this.sludge.worldObj.getClosestPlayerToEntity(this.sludge, this.range()); // getClosestVulnerablePlayerToEntity
            if (this.valid(p)) {
                this.sludge.setAttackTarget(p); // setAttackTarget
                return true;
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return this.valid(this.sludge.getAttackTarget());
        }

        @Override
        public void resetTask() {
            this.sludge.setAttackTarget(null);
        }
    }

    static class AIAttack extends EntityAIBase {
        private final EntitySmollSludge sludge;
        private int growTieredTimer;

        AIAttack(EntitySmollSludge s) {
            this.sludge = s;
            this.setMutexBits(2);
        }

        private boolean valid(EntityLivingBase t) {
            return t != null && t.isEntityAlive() && !(t instanceof EntityPlayer && ((EntityPlayer) t).capabilities.disableDamage); // disableDamage
        }

        @Override
        public boolean shouldExecute() { return this.valid(this.sludge.getAttackTarget()); }

        @Override
        public void startExecuting() { this.growTieredTimer = 300; }

        @Override
        public boolean continueExecuting() { return this.valid(this.sludge.getAttackTarget()) && --this.growTieredTimer > 0; }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.sludge.getAttackTarget();
            if (t != null) {
                this.sludge.faceEntity(t, 10.0F, 10.0F); // faceEntity
                this.sludge.sludgeMove.setDirection(this.sludge.rotationYaw, true);
            }
        }
    }

    static class AIFaceRandom extends EntityAIBase {
        private final EntitySmollSludge sludge;
        private float chosenDegrees;
        private int nextRandomizeTime;

        AIFaceRandom(EntitySmollSludge s) {
            this.sludge = s;
            this.setMutexBits(2);
        }

        @Override
        public boolean shouldExecute() {
            return this.sludge.getAttackTarget() == null && (this.sludge.onGround || this.sludge.isInWater() || this.sludge.handleLavaMovement()); // handleLavaMovement
        }

        @Override
        public void updateTask() {
            if (--this.nextRandomizeTime <= 0) {
                this.nextRandomizeTime = 40 + this.sludge.rand.nextInt(60);
                this.chosenDegrees = this.sludge.rand.nextInt(360);
            }
            this.sludge.sludgeMove.setDirection(this.chosenDegrees, false);
        }
    }

    static class AIFloat extends EntityAIBase {
        private final EntitySmollSludge sludge;

        AIFloat(EntitySmollSludge s) {
            this.sludge = s;
            this.setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() { return this.sludge.isInWater() || this.sludge.handleLavaMovement(); }

        @Override
        public void updateTask() {
            if (this.sludge.rand.nextFloat() < 0.8F) {
                this.sludge.getJumpHelper().setJumping(); // getJumpHelper().setJumping()
                this.sludge.motionY += 0.01D;
            }
            this.sludge.sludgeMove.setSpeed(1.2D);
        }
    }

    static class AIHop extends EntityAIBase {
        private final EntitySmollSludge sludge;

        AIHop(EntitySmollSludge s) {
            this.sludge = s;
            this.setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() { return true; }

        @Override
        public void updateTask() { this.sludge.sludgeMove.setSpeed(1.0D); }
    }

    /** 1.12 EntitySludge.SludgeMoveHelper (slime hops in the chosen direction). */
    static class SludgeMoveHelper extends EntityMoveHelper {
        private float yRot;
        private int jumpDelay;
        private final EntitySmollSludge sludge;
        private boolean isAggressive, moveTo;
        private double speed;

        SludgeMoveHelper(EntitySmollSludge s) {
            super(s);
            this.sludge = s;
            this.yRot = 180.0F * s.rotationYaw / (float) Math.PI;
        }

        void setDirection(float yaw, boolean aggressive) {
            this.yRot = yaw;
            this.isAggressive = aggressive;
        }

        void setSpeed(double speed) {
            this.speed = speed;
            this.moveTo = true;
        }

        @Override
        public boolean isUpdating() { return this.moveTo; }

        @Override
        public double getSpeed() { return this.speed; }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            this.setSpeed(speed);
        }

        private static float limitAngle(float from, float to, float max) {
            float f = MathHelper.wrapAngleTo180_float(to - from);
            if (f > max) f = max;
            if (f < -max) f = -max;
            return from + f;
        }

        @Override
        public void onUpdateMoveHelper() { // onUpdateMoveHelper
            if (!this.sludge.isActive()) {
                this.moveTo = false;
                return;
            }
            this.sludge.rotationYaw = limitAngle(this.sludge.rotationYaw, this.yRot, 90.0F);
            this.sludge.rotationYawHead = this.sludge.rotationYaw; // rotationYawHead
            this.sludge.renderYawOffset = this.sludge.rotationYaw; // renderYawOffset
            if (!this.moveTo) {
                this.sludge.setMoveForward(0.0F); // setMoveForward
                return;
            }
            this.moveTo = false;
            float move = (float) (this.speed * this.sludge.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
            if (this.sludge.onGround) {
                this.sludge.setAIMoveSpeed(move); // setAIMoveSpeed
                if (this.jumpDelay-- <= 0) {
                    this.jumpDelay = this.sludge.getJumpDelay();
                    if (this.isAggressive) this.jumpDelay /= 3;
                    this.sludge.getJumpHelper().setJumping();
                    this.sludge.playSound("mob.slime.small", this.sludge.getSoundVolume(),
                            ((this.sludge.rand.nextFloat() - this.sludge.rand.nextFloat()) * 0.2F + 1.0F) * 0.8F); // 1.12 ENTITY_SLIME_JUMP
                } else {
                    this.sludge.moveStrafing = 0.0F; // moveStrafing
                    this.sludge.moveForward = 0.0F; // moveForward
                    this.sludge.setAIMoveSpeed(0.0F);
                }
            } else {
                this.sludge.setAIMoveSpeed(move);
            }
        }
    }
}
