package wod.blbackport.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.EntityBloodSnail;
import thebetweenlands.entities.mobs.EntityChiromaw;
import thebetweenlands.entities.mobs.EntityDragonFly;
import thebetweenlands.entities.mobs.EntityFrog;
import thebetweenlands.entities.mobs.EntityMireSnail;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * 1.12 EntityShambler (Swamplands and Patchy Islands): hostile, 20 health, 2 damage. At a seen target 1..5 blocks
 * away it opens its jaws and shoots its tongue (length 0..9 ticks, the tip up to 4.5 blocks along its look); if the
 * tip touches its attack target, the target is caught (rides the shambler at the tongue tip) and the retracting tongue
 * pulls it to the mouth, where the shambler bites. A player gets free by sneaking, as from any mount.
 * In 1.12 the tongue is 16 MultiPartEntityParts (hittable, the damage goes to the shambler); here the tip box is
 * computed every tick and the tongue is drawn from the synced length, so the tongue itself cannot be hit.
 * Loot: 0..1 Shambler Tongue (+0..1 looting); in 1.12 it is used for the grappling hook and fishing spear, which
 * 1.7.10 has not.
 */
public class EntityShambler extends EntityMob implements IEntityBL, ISpawnLogged {

    private static final int JAWS_OPEN = 20, TONGUE_EXTEND = 21, JAW_ANGLE = 22, TONGUE_LENGTH = 23;

    private int prevJawAngle, prevTongueLength;
    /** Tongue tip (1.12 tongue_end: 0.5 x 0.5 part placed with setPosition, bottom centre at tipX/Y/Z). */
    public double tipX, tipY, tipZ;

    public EntityShambler(World world) {
        super(world);
        this.setSize(0.95F, 1.25F);
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIAttackMeleeBL(this, 0.8D, true, (this.width * 2.0F) * (this.width * 2.0F)));
        this.tasks.addTask(2, new EntityAIMoveTowardsRestriction(this, 1.0D));
        this.tasks.addTask(3, new EntityAIWander(this, 0.75D));
        this.tasks.addTask(4, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(5, new EntityAILookIdle(this));
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, true));
        Class<?>[] prey = {EntityPlayer.class, EntityFrog.class, EntityChiromaw.class, EntityMireSnail.class, EntityBloodSnail.class, EntityDragonFly.class};
        for (int i = 0; i < prey.length; i++) {
            this.targetTasks.addTask(i + 1, new EntityAINearestAttackableTarget(this, prey[i], 3, true, true));
        }
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    @Override
    protected void entityInit() { // entityInit
        super.entityInit();
        this.dataWatcher.addObject(JAWS_OPEN, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(TONGUE_EXTEND, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(JAW_ANGLE, Integer.valueOf(0));
        this.dataWatcher.addObject(TONGUE_LENGTH, Integer.valueOf(0));
    }

    public boolean jawsAreOpen() { return this.dataWatcher.getWatchableObjectByte(JAWS_OPEN) != 0; }

    private void setOpenJaws(boolean b) { this.dataWatcher.updateObject(JAWS_OPEN, Byte.valueOf((byte) (b ? 1 : 0))); }

    public boolean isExtendingTongue() { return this.dataWatcher.getWatchableObjectByte(TONGUE_EXTEND) != 0; }

    private void setExtendingTongue(boolean b) { this.dataWatcher.updateObject(TONGUE_EXTEND, Byte.valueOf((byte) (b ? 1 : 0))); }

    public int getJawAngle() { return this.dataWatcher.getWatchableObjectInt(JAW_ANGLE); }

    private void setJawAngle(int v) { this.dataWatcher.updateObject(JAW_ANGLE, Integer.valueOf(v)); }

    public int getTongueLength() { return this.dataWatcher.getWatchableObjectInt(TONGUE_LENGTH); }

    private void setTongueLength(int v) { this.dataWatcher.updateObject(TONGUE_LENGTH, Integer.valueOf(v)); }

    public int getTongueLengthPrev() { return this.prevTongueLength; }

    public float smoothedAngle(float partialTicks) {
        return this.prevJawAngle + (this.getJawAngle() - this.prevJawAngle) * partialTicks;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D); // movementSpeed
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20.0D); // maxHealth
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D); // attackDamage
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D); // followRange
    }

    @Override
    public int getMaxSpawnedInChunk() { // getMaxSpawnedInChunk
        return 3;
    }

    @Override
    protected float getSoundPitch() { // getSoundPitch
        return super.getSoundPitch() * 1.5F;
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":shambler.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":shambler.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":shambler.death"; }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        this.prevJawAngle = this.getJawAngle();
        this.prevTongueLength = this.getTongueLength();
        if (!this.worldObj.isRemote) {
            EntityLivingBase target = this.getAttackTarget(); // getAttackTarget
            if (target != null && this.canEntityBeSeen(target)) { // canEntityBeSeen
                this.faceEntity(target, 10.0F, 20.0F); // faceEntity
                double distance = this.getDistance(target.posX, target.boundingBox.minY, target.posZ);
                if (distance > 5.0D && this.jawsAreOpen()) {
                    this.setOpenJaws(false);
                    if (this.isExtendingTongue()) this.setExtendingTongue(false);
                }
                if (distance <= 5.0D && distance >= 1 && !this.jawsAreOpen()) {
                    this.setOpenJaws(true);
                    if (!this.isExtendingTongue()) {
                        this.setExtendingTongue(true);
                        this.playSound(WoDBetweenlandsBackport.MODID + ":shambler.lick", 1.0F, 1.0F + this.rand.nextFloat() * 0.3F);
                    }
                }
            }
            if (target == null) {
                if (this.jawsAreOpen()) this.setOpenJaws(false);
                if (this.isExtendingTongue()) this.setExtendingTongue(false);
            }
            int jaw = this.getJawAngle(), tongue = this.getTongueLength();
            if (jaw > 0 && !this.jawsAreOpen()) jaw--;
            if (this.jawsAreOpen() && jaw <= 10) jaw++;
            if (jaw < 0 && !this.jawsAreOpen()) jaw = 0;
            if (this.jawsAreOpen() && jaw > 10) jaw = 10;
            if (tongue > 0 && !this.isExtendingTongue()) tongue--;
            if (this.isExtendingTongue() && tongue <= 9) tongue++;
            if (tongue < 0 && !this.isExtendingTongue()) tongue = 0;
            if (this.isExtendingTongue() && tongue > 9) {
                tongue = 9;
                this.setExtendingTongue(false);
            }
            if (jaw != this.getJawAngle()) this.setJawAngle(jaw);
            if (tongue != this.getTongueLength()) this.setTongueLength(tongue);
        }
        super.onLivingUpdate();
    }

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        double[] tip = this.tonguePoint(1.0F, 16);
        this.tipX = tip[0];
        this.tipY = tip[1];
        this.tipZ = tip[2];
        if (!this.worldObj.isRemote) this.checkCollision();
    }

    /**
     * 1.12 onUpdate: part i (1..16) of the tongue sits at pos + look * (-0.25) + look * length * i / 32, at eye height
     * - 0.32. With partialTicks the position, look and length are interpolated (for rendering).
     */
    public double[] tonguePoint(float pt, int part) {
        float yaw = this.prevRotationYawHead + (this.rotationYawHead - this.prevRotationYawHead) * pt; // rotationYawHead
        float pitch = this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * pt;
        float c = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI), s = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float pc = -MathHelper.cos(-pitch * 0.017453292F), ps = MathHelper.sin(-pitch * 0.017453292F);
        double lx = s * pc, ly = ps, lz = c * pc;
        double len = (pt >= 1.0F ? this.getTongueLength() : this.prevTongueLength + (this.getTongueLength() - this.prevTongueLength) * pt) * part / 32.0D;
        double x = pt >= 1.0F ? this.posX : this.lastTickPosX + (this.posX - this.lastTickPosX) * pt;
        double y = pt >= 1.0F ? this.posY : this.lastTickPosY + (this.posY - this.lastTickPosY) * pt;
        double z = pt >= 1.0F ? this.posZ : this.lastTickPosZ + (this.posZ - this.lastTickPosZ) * pt;
        return new double[]{x - lx * 0.25D + lx * len, y + this.getEyeHeight() - 0.32D - ly * 0.25D + ly * len, z - lz * 0.25D + lz * len};
    }

    /** 1.12 checkCollision: the attack target touching the tongue tip is caught (rides the shambler). */
    private void checkCollision() {
        EntityLivingBase target = this.getAttackTarget();
        if (target == null || this.riddenByEntity != null || target instanceof IEntityMultiPart) return; // riddenByEntity
        AxisAlignedBB tip = AxisAlignedBB.getBoundingBox(this.tipX - 0.25D, this.tipY, this.tipZ - 0.25D, this.tipX + 0.25D, this.tipY + 0.5D, this.tipZ + 0.25D);
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, tip); // getEntitiesWithinAABB
        if (list.contains(target) && target.ridingEntity == null) {
            target.mountEntity(this); // mountEntity
            if (this.isExtendingTongue()) this.setExtendingTongue(false);
        }
    }

    /** 1.12 updatePassenger: the caught entity hangs at the tongue tip. */
    @Override
    public void updateRiderPosition() { // updateRiderPosition
        Entity rider = this.riddenByEntity;
        if (rider == null) return;
        double a = Math.toRadians(this.rotationYaw);
        double offX = Math.sin(a) * this.getTongueLength() > 0 ? -0.125D : -0.35D;
        double offZ = -Math.cos(a) * this.getTongueLength() > 0 ? -0.125D : -0.35D;
        double[] tip = this.tonguePoint(1.0F, 16);
        // 1.12 setPosition(tip - 0.3 height); 1.7.10 positions riders with getYOffset (players: yOffset - 0.5 for sitting,
        // the 1.12 shambler does not let the rider sit, hence + 0.5)
        double yOff = rider.getYOffset() + (rider instanceof EntityPlayer ? 0.5D : 0.0D);
        rider.setPosition(tip[0] + offX, tip[1] - rider.height * 0.3D + yOff, tip[2] + offZ);
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) { // attackEntityAsMob
        return this.canEntityBeSeen(target) && super.attackEntityAsMob(target);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // shambler.json: 0..1 tongue, looting +0..1 each level
        int n = this.rand.nextInt(2);
        for (int i = 0; i < looting; i++) n += this.rand.nextInt(2);
        if (n > 0) this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.shamblerTongue, n), 0.0F);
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
}
