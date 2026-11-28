package wod.blbackport.entity;

import java.util.List;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * Port of thebetweenlands.common.entity.mobs.EntityEmberlingShaman (Betweenlands 3.9.6).
 * In 1.12 it is spawned only by TileEntityBeamOrigin (beam puzzle of the Sludge Worm dungeon); here by egg or /summon.
 * 1.12 -> 1.7.10: DataParameter -> DataWatcher 16, MultiPartEntityPart -> EntityDragonPart, initEntityAI -> constructor
 * with isAIEnabled, EntityAIAttackMelee -> EntityAIAttackMeleeBL, SoundEvent -> sound names, loot table -> dropFewItems.
 * IEntityBL (1.7.10 Betweenlands): damage from non-Betweenlands weapons is cut to 30% (AttackDamageHandler), as in 1.12.
 */
public class EntityEmberlingShaman extends EntityMob implements IEntityMultiPart, IEntityBL, ISpawnLogged {

    private static final int IS_CASTING_SPELL = 16;

    public static final String SOUND_LIVING = WoDBetweenlandsBackport.MODID + ":emberling.living";
    public static final String SOUND_HURT = WoDBetweenlandsBackport.MODID + ":emberling.hurt";
    public static final String SOUND_DEATH = WoDBetweenlandsBackport.MODID + ":emberling.death";
    public static final String SOUND_FLAMES = WoDBetweenlandsBackport.MODID + ":emberling.flames";
    public static final String SOUND_JUMP = WoDBetweenlandsBackport.MODID + ":emberling.jump";

    public EntityDragonPart[] tailPart;
    /** For the natural spawn log (BLSpawns.SpawnLog): not saved. */
    public boolean loadedFromDisk, fromEgg, spawnLogged;
    public float animationTicks;
    public float prevAnimationTicks;

    public EntityEmberlingShaman(World world) {
        super(world);
        this.experienceValue = 7; // experienceValue
        this.setSize(0.9F, 1.0F); // setSize
        this.stepHeight = 1.0F; // stepHeight
        this.isImmuneToFire = true; // isImmuneToFire
        this.tailPart = new EntityDragonPart[] { new EntityDragonPart(this, "tail", 0.5F, 0.5F) };

        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIHoverSpinAttack(this, 0.6F));
        this.tasks.addTask(3, new EntityAIFireballColumn(this));
        this.tasks.addTask(4, new EntityAIAttackMeleeBL(this, 0.4D, false, 4.0D));
        this.tasks.addTask(5, new EntityAIWander(this, 0.4D));
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, false, true, null));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
    }

    @Override
    protected void entityInit() { // entityInit
        super.entityInit();
        this.dataWatcher.addObject(IS_CASTING_SPELL, Byte.valueOf((byte) 0));
    }

    public void setIsCastingSpell(boolean casting) {
        this.dataWatcher.updateObject(IS_CASTING_SPELL, Byte.valueOf((byte) (casting ? 1 : 0)));
    }

    public boolean getIsCastingSpell() {
        return this.dataWatcher.getWatchableObjectByte(IS_CASTING_SPELL) != 0;
    }

    @Override
    public void readEntityFromNBT(net.minecraft.nbt.NBTTagCompound nbt) { // readEntityFromNBT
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

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    @Override
    protected void applyEntityAttributes() { // applyEntityAttributes
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5D); // movementSpeed
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30.0D); // maxHealth
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D); // attackDamage
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D); // followRange
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.25D); // knockbackResistance
    }

    @Override
    protected String getLivingSound() { return SOUND_LIVING; }

    @Override
    protected String getHurtSound() { return SOUND_HURT; }

    @Override
    protected String getDeathSound() { return SOUND_DEATH; }

    /**
     * 1.12 loot table emberling_shaman: 1-2 rolls of 1-2 Undying Embers, looting_enchant 0..1 per level
     * (count += round(looting * random)). The Spook and Winter event pools (candy, mince pie) have no 1.7.10 items.
     */
    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems
        int rolls = 1 + this.rand.nextInt(2);
        for (int i = 0; i < rolls; i++) {
            int count = 1 + this.rand.nextInt(2) + Math.round(looting * this.rand.nextFloat());
            this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.undyingEmber, count), 0.0F); // entityDropItem
        }
    }

    @Override
    public boolean canAttackClass(Class entity) { // canAttackClass
        return EntityEmberlingShaman.class != entity;
    }

    @Override
    public int getMaxSpawnedInChunk() { // getMaxSpawnedInChunk
        return 3;
    }

    public float smoothedAngle(float partialTicks) {
        return this.prevAnimationTicks + (this.animationTicks - this.prevAnimationTicks) * partialTicks;
    }

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        this.renderYawOffset = this.rotationYaw; // renderYawOffset = rotationYaw

        double a = Math.toRadians(this.rotationYaw);
        double offSetX = -Math.sin(a) * 1.5D;
        double offSetZ = Math.cos(a) * 1.5D;
        this.tailPart[0].setLocationAndAngles(this.posX - offSetX, this.posY, this.posZ - offSetZ, 0.0F, 0.0F);

        World world = this.worldObj;
        if (world.getTotalWorldTime() % 5L == 0L && world.isRemote) {
            this.flameParticles(world, this.tailPart[0].posX, this.tailPart[0].posY + 0.25D, this.tailPart[0].posZ, this.rand);
        }

        this.checkCollision();

        if (world.isRemote) {
            if (this.getIsCastingSpell()) {
                this.prevAnimationTicks = this.animationTicks;
                if (this.animationTicks <= 1.0F) this.animationTicks += 0.1F;
            }
            if (!this.getIsCastingSpell()) {
                this.prevAnimationTicks = this.animationTicks;
                if (this.animationTicks >= 0.1F) this.animationTicks -= 0.1F;
                if (this.animationTicks < 0.0F) this.animationTicks = 0.0F;
            }
        }

        if (!world.isRemote && this.recentlyHit > 40 && this.getIsCastingSpell()) { // recentlyHit
            this.setIsCastingSpell(false);
        }

        if (world.isRemote && this.rand.nextInt(4) == 0) {
            WoDBetweenlandsBackport.proxy.spawnEmberSwirl(this, 0.75F + this.rand.nextFloat() * 0.75F);
        }
    }

    /** Hits the attack target that touches the tail. The knockback uses the tail yaw, which is always 0, as in 1.12. */
    protected Entity checkCollision() {
        List list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.tailPart[0].boundingBox);
        for (int i = 0; i < list.size(); ++i) {
            Entity entity = (Entity) list.get(i);
            if (entity != null && entity == this.getAttackTarget() && !(entity instanceof IEntityMultiPart)
                    && !(entity instanceof EntityDragonPart) && entity instanceof EntityLivingBase) {
                this.attackEntityAsMob(entity); // attackEntityAsMob
                float yaw = this.tailPart[0].rotationYaw;
                entity.addVelocity(-MathHelper.sin(yaw * 3.141593F / 180.0F) * 0.5D, 0.3D,
                        MathHelper.cos(yaw * 3.141593F / 180.0F) * 0.5D);
                entity.setFire(5); // setFire
            }
        }
        return null;
    }

    public void flameParticles(World world, double x, double y, double z, Random rand) {
        for (int count = 0; count < 3; ++count) {
            int motionX = rand.nextBoolean() ? 1 : -1;
            int motionZ = rand.nextBoolean() ? 1 : -1;
            double velY = rand.nextFloat() * 0.05D;
            double velZ = rand.nextFloat() * 0.025D * motionZ;
            double velX = rand.nextFloat() * 0.025D * motionX;
            world.spawnParticle("flame", x, y, z, velX, velY, velZ);
        }
    }

    void setRotationPublic(float yaw, float pitch) {
        this.setRotation(yaw, pitch);
    }

    @Override
    public World func_82194_d() { // getWorld
        return this.worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float damage) { // attackEntityFromPart
        return false;
    }

    @Override
    public Entity[] getParts() { // getParts
        return this.tailPart;
    }

    @Override
    public String pageName() {
        return null; // no Betweenlands 1.7.10 manual page; null is ignored by ManualManager
    }

    /** 1.12 inner class AIEmberlingAttack is EntityAIAttackMeleeBL with reach 4 + target width. */

    static class EntityAIFireballColumn extends EntityAIBase {
        EntityEmberlingShaman emberling;
        EntityLivingBase target;
        int missileCount;
        int shootCount;

        EntityAIFireballColumn(EntityEmberlingShaman emberling) {
            this.emberling = emberling;
            this.setMutexBits(5); // setMutexBits
        }

        @Override
        public boolean shouldExecute() { // shouldExecute
            this.target = this.emberling.getAttackTarget();
            if (this.target == null) return false;
            double distance = this.emberling.getDistanceSqToEntity(this.target);
            if (distance >= 36.0D && distance <= 144.0D) {
                return this.emberling.onGround && this.emberling.getRNG().nextInt(8) == 0;
            }
            return false;
        }

        @Override
        public boolean continueExecuting() { // continueExecuting
            return this.shootCount != -1 && this.missileCount != -1 && this.emberling.recentlyHit <= 40;
        }

        @Override
        public void startExecuting() { // startExecuting
            this.missileCount = 0;
            this.shootCount = 0;
            this.emberling.worldObj.playSoundAtEntity(this.emberling, SOUND_FLAMES, 1.0F, 1.0F);
        }

        @Override
        public void updateTask() { // updateTask
            if (!this.emberling.getIsCastingSpell()) this.emberling.setIsCastingSpell(true);
            this.emberling.getLookHelper().setLookPositionWithEntity(this.target, 30.0F, 30.0F);
            float f = (float) Math.atan2(this.target.posZ - this.emberling.posZ, this.target.posX - this.emberling.posX);
            int distance = MathHelper.floor_float(this.emberling.getDistanceToEntity(this.target));
            ++this.missileCount;
            if (this.missileCount % 5 == 0) {
                ++this.shootCount;
                double d2 = 1.0D * this.shootCount;
                World world = this.emberling.worldObj;
                EntityFlameJet jet = new EntityFlameJet(world, this.emberling);
                jet.setPosition(this.emberling.posX + MathHelper.cos(f) * d2, this.emberling.posY,
                        this.emberling.posZ + MathHelper.sin(f) * d2);
                world.spawnEntityInWorld(jet);
                // 1.12 SoundEvents.ITEM_FIRECHARGE_USE = mob/ghast/fireball4, in 1.7.10 mob.ghast.fireball
                world.playSoundAtEntity(this.emberling, "mob.ghast.fireball", 0.5F,
                        1.0F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.8F);
            }
            if (this.shootCount >= distance || this.shootCount >= 12) {
                this.shootCount = -1;
                this.missileCount = -1;
                if (this.emberling.getIsCastingSpell()) this.emberling.setIsCastingSpell(false);
            }
        }
    }

    static class EntityAIHoverSpinAttack extends EntityAIBase {
        EntityEmberlingShaman emberling;
        EntityLivingBase target;
        float motionY;
        float rotation;

        EntityAIHoverSpinAttack(EntityEmberlingShaman emberling, float motionYIn) {
            this.emberling = emberling;
            this.motionY = motionYIn;
            this.setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            this.target = this.emberling.getAttackTarget();
            this.rotation = 0.0F;
            if (this.target == null) return false;
            double distance = this.emberling.getDistanceSqToEntity(this.target);
            if (distance >= 4.0D && distance <= 36.0D) {
                return this.emberling.onGround && this.emberling.getRNG().nextInt(5) == 0;
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return !this.emberling.onGround;
        }

        @Override
        public void startExecuting() {
            if (this.emberling.getIsCastingSpell()) this.emberling.setIsCastingSpell(false);
            this.emberling.worldObj.playSoundAtEntity(this.emberling, SOUND_JUMP, 1.0F, 1.0F);
            double d0 = this.target.posX - this.emberling.posX;
            double d1 = this.target.posZ - this.emberling.posZ;
            float f = MathHelper.sqrt_double(d0 * d0 + d1 * d1);
            if (f >= 1.0E-4D) {
                this.emberling.motionX += d0 / f * 0.5D * 0.800000011920929D + this.emberling.motionX * 0.20000000298023224D;
                this.emberling.motionZ += d1 / f * 0.5D * 0.800000011920929D + this.emberling.motionZ * 0.20000000298023224D;
            }
            this.emberling.motionY = this.motionY;
        }

        @Override
        public void updateTask() {
            this.rotation += 30.0F;
            this.emberling.setRotationPublic(this.rotation, 0.0F);
            if (this.emberling.motionY < 0.0D) this.emberling.motionY *= 0.5D;
        }
    }
}
