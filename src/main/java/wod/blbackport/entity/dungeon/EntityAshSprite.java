package wod.blbackport.entity.dungeon;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityAshSprite: a flying spirit (like the vex) that comes out of the loot urns and alcove urns a Barrishee scream
 * breaks. Flies through blocks (no clip), stops clipping for 3 s after it is hurt; 14 health, attack 4, 3 experience,
 * fire does not hurt it, nor suffocation or drowning, full brightness. Every so often it charges at its target's eyes
 * (when more than 2 blocks away) and hits it on contact; otherwise it drifts to random air blocks within 7 blocks around
 * its bound origin (the urn). Targets: the player (no sight needed) and whatever hurt it. Loot 1.12: 1..2 cremains (+0..1
 * per looting level). Sounds ashSprite.living/hurt/death.
 */
public class EntityAshSprite extends EntityMob implements IEntityBL {

    private static final int W_FLAGS = 20;
    private static final byte EVENT_ENABLE_NO_CLIP = 80, EVENT_DISABLE_NO_CLIP = 81;

    private int[] boundOrigin;
    private boolean canNoClip = true;
    private int noClipTimeout = 0;

    // move control (1.12 AIMoveControl / EntityMoveHelper MOVE_TO)
    private boolean moving;
    private double moveX, moveY, moveZ, moveSpeed;

    public EntityAshSprite(World world) {
        super(world);
        this.isImmuneToFire = true; // isImmuneToFire
        this.setSize(0.4F, 0.8F);
        this.experienceValue = 3;
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(4, new AIChargeAttack(this));
        this.tasks.addTask(8, new AIMoveRandom(this));
        this.tasks.addTask(9, new EntityAIWatchClosest(this, EntityPlayer.class, 3.0F, 1.0F));
        this.tasks.addTask(10, new EntityAIWatchClosest(this, EntityLiving.class, 8.0F));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, false));
    }

    @Override
    public boolean isAIEnabled() { return true; }

    @Override
    public String pageName() { return null; }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_FLAGS, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(14.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(4.0D);
    }

    public boolean isCharging() { return (this.dataWatcher.getWatchableObjectByte(W_FLAGS) & 1) != 0; }

    public void setCharging(boolean b) { this.dataWatcher.updateObject(W_FLAGS, Byte.valueOf((byte) (b ? 1 : 0))); }

    public void setBoundOrigin(int x, int y, int z) { this.boundOrigin = new int[]{x, y, z}; }

    public void setMoveTo(double x, double y, double z, double speed) {
        this.moveX = x;
        this.moveY = y;
        this.moveZ = z;
        this.moveSpeed = speed;
        this.moving = true;
    }

    public boolean isMoveUpdating() { return this.moving; }

    @Override
    public void onUpdate() { // onUpdate
        World w = this.worldObj;
        if (!w.isRemote) {
            if (this.noClipTimeout > 0) {
                if (this.canNoClip) {
                    this.canNoClip = false;
                    w.setEntityState(this, EVENT_DISABLE_NO_CLIP);
                }
                this.noClipTimeout--;
            } else if (!this.canNoClip) {
                this.canNoClip = true;
                w.setEntityState(this, EVENT_ENABLE_NO_CLIP);
            }
        }
        this.noClip = this.canNoClip || !w.getCollidingBoundingBoxes(this, this.boundingBox).isEmpty(); // noClip if stuck in blocks
        super.onUpdate();
        this.noClip = false;
        if (w.isRemote) {
            int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY), bz = MathHelper.floor_double(this.posZ);
            for (int i = 0; i < 4; i++) {
                w.spawnParticle("depthsuspend", bx + 0.5D + (this.rand.nextBoolean() ? -0.5F : 0.5F) * this.rand.nextFloat(),
                        by + 0.5D + this.rand.nextFloat() - 0.5F, bz + 0.5D + (this.rand.nextBoolean() ? -0.5F : 0.5F) * this.rand.nextFloat(), 0, 0.2D, 0);
            }
        }
    }

    @Override
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_ENABLE_NO_CLIP) this.canNoClip = true;
        else if (id == EVENT_DISABLE_NO_CLIP) this.canNoClip = false;
    }

    @Override
    protected void updateAITasks() { // updateAITasks: then the move control
        super.updateAITasks();
        if (!this.moving) return;
        double dx = this.moveX - this.posX, dy = this.moveY - this.posY, dz = this.moveZ - this.posZ;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double edge = (this.boundingBox.maxX - this.boundingBox.minX + this.boundingBox.maxY - this.boundingBox.minY
                + this.boundingBox.maxZ - this.boundingBox.minZ) / 3.0D;
        if (d < edge) {
            this.moving = false;
            this.motionX *= 0.5D;
            this.motionY *= 0.5D;
            this.motionZ *= 0.5D;
        } else {
            this.motionX += dx / d * 0.05D * this.moveSpeed;
            this.motionY += dy / d * 0.05D * this.moveSpeed;
            this.motionZ += dz / d * 0.05D * this.moveSpeed;
            EntityLivingBase t = this.getAttackTarget();
            if (t == null) {
                this.rotationYaw = -((float) Math.atan2(this.motionX, this.motionZ)) * (180F / (float) Math.PI);
            } else {
                this.rotationYaw = -((float) Math.atan2(t.posX - this.posX, t.posZ - this.posZ)) * (180F / (float) Math.PI);
            }
            this.renderYawOffset = this.rotationYaw;
        }
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // moveEntityWithHeading: flying, no gravity (1.12 setNoGravity)
        this.moveFlying(strafe, forward, 0.02F); // moveFlying
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.91D;
        this.motionY *= 0.91D;
        this.motionZ *= 0.91D;
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double mx = this.posX - this.prevPosX, mz = this.posZ - this.prevPosZ;
        float f = MathHelper.sqrt_double(mx * mx + mz * mz) * 4.0F;
        if (f > 1.0F) f = 1.0F;
        this.limbSwingAmount += (f - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Override
    protected void fall(float distance) { } // fall

    @Override
    public boolean isOnLadder() { return false; } // isOnLadder

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.inWall || source == DamageSource.drown) return false; // inWall, drown
        if (super.attackEntityFrom(source, damage)) {
            this.noClipTimeout = 60;
            return true;
        }
        return false;
    }

    @Override
    public int getBrightnessForRender(float pt) { return 15728880; } // getBrightnessForRender

    @Override
    public float getBrightness(float pt) { return 1.0F; } // getBrightness

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems: 1.12 ash_sprite.json
        int n = 1 + this.rand.nextInt(2) + this.rand.nextInt(looting + 1);
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.cremains, n), 0.0F);
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":ashSprite.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":ashSprite.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":ashSprite.death"; }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("BoundX")) this.boundOrigin = new int[]{nbt.getInteger("BoundX"), nbt.getInteger("BoundY"), nbt.getInteger("BoundZ")};
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        if (this.boundOrigin != null) {
            nbt.setInteger("BoundX", this.boundOrigin[0]);
            nbt.setInteger("BoundY", this.boundOrigin[1]);
            nbt.setInteger("BoundZ", this.boundOrigin[2]);
        }
    }

    static class AIChargeAttack extends EntityAIBase {
        private final EntityAshSprite s;

        AIChargeAttack(EntityAshSprite s) {
            this.s = s;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.s.getAttackTarget();
            return t != null && !this.s.isMoveUpdating() && this.s.rand.nextInt(7) == 0 && this.s.getDistanceSqToEntity(t) > 4.0D;
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase t = this.s.getAttackTarget();
            return this.s.isMoveUpdating() && this.s.isCharging() && t != null && t.isEntityAlive();
        }

        @Override
        public void startExecuting() {
            EntityLivingBase t = this.s.getAttackTarget();
            if (t != null) {
                this.s.setMoveTo(t.posX, t.boundingBox.minY + t.getEyeHeight(), t.posZ, 1.0D);
                this.s.setCharging(true);
            }
        }

        @Override
        public void resetTask() { this.s.setCharging(false); }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.s.getAttackTarget();
            if (t == null) return;
            if (this.s.boundingBox.intersectsWith(t.boundingBox)) {
                this.s.attackEntityAsMob(t);
                this.s.setCharging(false);
            } else if (this.s.getDistanceSqToEntity(t) < 9.0D) {
                this.s.setMoveTo(t.posX, t.boundingBox.minY + t.getEyeHeight(), t.posZ, 1.0D);
            }
        }
    }

    static class AIMoveRandom extends EntityAIBase {
        private final EntityAshSprite s;

        AIMoveRandom(EntityAshSprite s) {
            this.s = s;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() { return !this.s.isMoveUpdating() && this.s.rand.nextInt(7) == 0; }

        @Override
        public boolean continueExecuting() { return false; }

        @Override
        public void startExecuting() {
            int[] o = this.s.boundOrigin;
            if (o == null) o = new int[]{MathHelper.floor_double(this.s.posX), MathHelper.floor_double(this.s.posY), MathHelper.floor_double(this.s.posZ)};
            for (int i = 0; i < 3; i++) {
                int x = o[0] + this.s.rand.nextInt(15) - 7, y = o[1] + this.s.rand.nextInt(11) - 5, z = o[2] + this.s.rand.nextInt(15) - 7;
                if (this.s.worldObj.isAirBlock(x, y, z)) {
                    this.s.setMoveTo(x + 0.5D, y + 0.5D, z + 0.5D, 0.25D);
                    if (this.s.getAttackTarget() == null) this.s.getLookHelper().setLookPosition(x + 0.5D, y + 0.5D, z + 0.5D, 180.0F, 20.0F);
                    break;
                }
            }
        }
    }
}
