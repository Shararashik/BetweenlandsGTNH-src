package wod.blbackport.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * 1.12 EntityBubblerCrab (with its base EntitySiltCrab of 3.9.6, which differs from the 1.7.10 Silt Crab): Swamplands
 * crab on silt. Starts aggressive (melee + bubble spit at players within 5 blocks every 80 ticks); touching it or
 * being hit by its bubble resets aggroCooldown, it then runs from players (10 blocks) for 200 ticks and turns
 * aggressive again. Immune to drowning, does not despawn, spawns at any light level.
 * Loot: the 1.12 bubbler crab uses the silt_crab table, 1-2 Silt Crab Claws (+0..1 looting), here the 1.7.10 claw.
 * Not ported: the "trim" items (crab pot + fish trimming table of 1.12, not in this mod), seasonal candy/mince pie.
 */
public class EntityBubblerCrab extends EntityMob implements IEntityBL, ISpawnLogged {

    protected EntityAIAttackMeleeBL aiAttack;
    protected EntityAIAvoidEntity aiRunAway;
    protected EntityAINearestAttackableTarget aiTarget;
    protected int aggroCooldown = 200;
    protected boolean canAttack = false;

    public EntityBubblerCrab(World world) {
        super(world);
        this.setSize(0.7F, 0.5F);
        this.stepHeight = 2.0F; // stepHeight
        this.aiAttack = new EntityAIAttackMeleeBL(this, 1.0D, true, (this.width * 2.0F) * (this.width * 2.0F));
        this.aiRunAway = new EntityAIAvoidEntity(this, EntityPlayer.class, 10.0F, 0.7D, 0.7D);
        this.aiTarget = new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true);
        this.tasks.addTask(0, this.aiAttack);
        this.tasks.addTask(1, this.aiRunAway);
        this.tasks.addTask(2, new AIBubbleAttack(this));
        this.tasks.addTask(3, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(4, new EntityAILookIdle(this));
        this.tasks.addTask(5, new AIAttackOnCollide(this));
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(1, this.aiTarget);
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.35D); // movementSpeed
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8.0D); // maxHealth
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3.0D); // attackDamage
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D); // followRange
    }

    @Override
    protected String getLivingSound() { // no living sound in 1.12
        return null;
    }

    @Override
    protected String getHurtSound() {
        return WoDBetweenlandsBackport.MODID + ":crunch";
    }

    @Override
    protected String getDeathSound() {
        return WoDBetweenlandsBackport.MODID + ":crunch";
    }

    @Override
    public int getMaxSpawnedInChunk() { // getMaxSpawnedInChunk
        return 5;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) { // playStepSound; 1.12 ENTITY_SPIDER_STEP 0.15
        this.playSound("mob.spider.step", 0.15F, 1.0F);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote) {
            if (this.aggroCooldown == 200 && !this.canAttack) {
                this.tasks.removeTask(this.aiRunAway); // removeTask
                this.tasks.addTask(0, this.aiAttack);
                this.targetTasks.addTask(1, this.aiTarget);
                this.canAttack = true;
            }
            if (this.aggroCooldown == 0 && this.canAttack) {
                this.tasks.removeTask(this.aiAttack);
                this.targetTasks.removeTask(this.aiTarget);
                this.tasks.addTask(1, this.aiRunAway);
                this.canAttack = false;
            }
            if (this.aggroCooldown < 201) this.aggroCooldown++;
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        return !source.equals(DamageSource.drown) && super.attackEntityFrom(source, damage); // drown
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) { // onCollideWithPlayer
        if (!this.worldObj.isRemote && this.getDistanceToEntity(player) <= 1.5F && this.canAttack) {
            this.aggroCooldown = 0;
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) { // attackEntityAsMob
        boolean attacked = super.attackEntityAsMob(target);
        if (attacked) this.playSound(WoDBetweenlandsBackport.MODID + ":crab.snip", 1.0F, 1.0F);
        return attacked;
    }

    @Override
    protected boolean canDespawn() { // canDespawn
        return false;
    }

    @Override
    public float getBlockPathWeight(int x, int y, int z) { // getBlockPathWeight
        return 0.5F;
    }

    @Override
    protected boolean isValidLightLevel() { // isValidLightLevel
        return true;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // silt_crab loot table
        int n = 1 + this.rand.nextInt(2) + Math.round(looting * this.rand.nextFloat());
        this.entityDropItem(new ItemStack(BLItemRegistry.siltCrabClaw, n), 0.0F);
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

    /** 1.12 EntityBubblerCrab.AIBubbleAttack: a bubble at targets within 5 blocks every 80 ticks. */
    static final class AIBubbleAttack extends EntityAIBase {
        private final EntityBubblerCrab crab;
        private int attackStep, attackTime;

        AIBubbleAttack(EntityBubblerCrab crab) {
            this.crab = crab;
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.crab.getAttackTarget(); // getAttackTarget
            return target != null && target.isEntityAlive();
        }

        @Override
        public void startExecuting() {
            this.attackStep = 0;
        }

        @Override
        public void updateTask() {
            --this.attackTime;
            EntityLivingBase target = this.crab.getAttackTarget();
            if (target != null && target.isEntityAlive()) {
                double distSq = this.crab.getDistanceSqToEntity(target);
                if (distSq < 25.0D) {
                    double dx = target.posX - this.crab.posX;
                    double dy = target.posY - this.crab.posY;
                    double dz = target.posZ - this.crab.posZ;
                    if (this.attackTime <= 0) {
                        ++this.attackStep;
                        this.attackTime = 40;
                        if (this.attackStep != 1) this.attackStep = 0;
                        if (this.attackStep == 1) {
                            EntityBubblerCrabBubble bubble = new EntityBubblerCrabBubble(this.crab.worldObj, this.crab);
                            bubble.setPosition(this.crab.posX, this.crab.posY + this.crab.height + 0.5D, this.crab.posZ);
                            bubble.setThrowableHeading(dx, dy, dz, 0.5F, 0.0F); // setThrowableHeading
                            this.crab.worldObj.spawnEntityInWorld(bubble); // spawnEntityInWorld
                            this.crab.worldObj.playSoundAtEntity(this.crab, WoDBetweenlandsBackport.MODID + ":bubbler.spit", 1.0F, 1.0F);
                            this.crab.aggroCooldown = 0;
                        }
                    }
                }
            }
        }
    }

    /** 1.12 thebetweenlands EntityAIAttackOnCollide: hits the target when within (width*2)^2 + target width, every 20 ticks. */
    static final class AIAttackOnCollide extends EntityAIBase {
        private final EntityLiving attacker;
        private int attackTick;

        AIAttackOnCollide(EntityLiving attacker) {
            this.attacker = attacker;
        }

        @Override
        public boolean shouldExecute() {
            return this.attacker.getAttackTarget() != null && this.attacker.getAttackTarget().isEntityAlive();
        }

        @Override
        public boolean continueExecuting() {
            return this.shouldExecute();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = this.attacker.getAttackTarget();
            if (target == null) return;
            this.attacker.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
            double distSq = this.attacker.getDistanceSq(target.posX, target.boundingBox.minY, target.posZ);
            this.attackTick = Math.max(this.attackTick - 1, 0);
            double reach = this.attacker.width * 2.0F * this.attacker.width * 2.0F + target.width;
            if (distSq <= reach && this.attackTick <= 0) {
                this.attackTick = 20;
                this.attacker.swingItem(); // swingItem
                this.attacker.attackEntityAsMob(target);
            }
        }
    }
}
