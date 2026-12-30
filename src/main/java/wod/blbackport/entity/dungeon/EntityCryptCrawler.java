package wod.blbackport.entity.dungeon;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.shield.ShieldCharge;

/**
 * 1.12 EntityCryptCrawler (maze floor 6 and the crypt walkways). Three kinds, chosen at spawn: 2/3 crawl on four legs
 * (20 health, attack 1.75, speed 0.31, 5 experience; near the target, 3 blocks, it rears up on its hind legs), 2/9 walk
 * on two legs (30 health, attack 2.5, speed 0.29, 10 experience) with a weapon (Wight's Bane, weedwood or betweenstone
 * sword or axe; 1.12 bone tools are the betweenstone ones of 1.7.10) and 2 times in 3 a weedwood or bone shield, 1/9 are
 * chiefs (100 health, attack 4.25, speed 0.28, 20 experience, knockback resistance 0.75, 1.35 times bigger, lower voice)
 * with a valonite sword (1.12: octine; changed at the author request in 0.82) and a syrmorite shield. Shields are the Battlegear 2 shields of this mod: without Battlegear 2
 * crawlers carry none and do not block.
 * <p>
 * AI as 1.12: melee (reach squared 3 + target width, 1.2 times speed, a hit once a second, not while blocking and only a
 * target it sees; the held weapon's hitEntity is applied), shield block (with a shield and a target, after 4..8 ticks of
 * not being hurt or swinging: blocks for 40..79 ticks, in melee range at most 10..29 ticks, stops after blocking a hit; half
 * speed while blocking), and the chief's shield ram (every 80..169 ticks with a target: blocks and crouches 20 ticks, then
 * rams for the rest of 60 ticks, as the syrmorite shield ram of this mod: 0.35 forward a tick on the ground, 7 damage and
 * knockback to what is within 1 block and 45 degrees of its movement). A shield blocks hits coming from in front (1.12
 * canBlockDamageSource, after 5 ticks of blocking, not unblockable damage): no damage, a melee attacker is knocked back 0.5,
 * sound of the offhand mod's shields. Held items drop with the vanilla 8.5% chance. Loot (1.12 crypt_crawler.json, one roll): reed
 * rope 1..3 (35), syrmorite nugget (15), octine nugget (13), dragonfly wing, lurker skin, parchment (1.12 amate paper; 10
 * each), reed donut (5), tar drip (3), valonite shard (1.12 splinter; 1). The 1.12 ancient remnants and the event candy
 * are not ported.
 */
public class EntityCryptCrawler extends EntityMob implements IEntityBL {

    protected static final int MUTEX_BLOCKING = 8, MUTEX_ATTACKING = 16;
    private static final int W_STANDING = 20, W_BIPED = 21, W_CHIEF = 22, W_BLOCKING = 23, W_OFFHAND = 24;

    public float standingAngle, prevStandingAngle;
    protected boolean recentlyBlockedAttack;
    private int blockingTicks;

    public EntityCryptCrawler(World world) {
        super(world);
        this.setSize(0.5F, 1.0F);
        this.stepHeight = 1.0F; // stepHeight
        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(2, new AIShieldCharge(this));
        this.tasks.addTask(3, new AIShieldBlock(this));
        this.tasks.addTask(4, new AICryptCrawlerAttack(this));
        this.tasks.addTask(5, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 3, true));
        this.targetTasks.addTask(3, new EntityAIHurtByTarget(this, true));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_STANDING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_BIPED, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_CHIEF, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_BLOCKING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObjectByDataType(W_OFFHAND, 5); // ItemStack
    }

    @Override
    public boolean isAIEnabled() { return true; } // isAIEnabled

    @Override
    public String pageName() { return null; }

    private boolean flag(int id) { return this.dataWatcher.getWatchableObjectByte(id) != 0; }

    private void setWatcherFlag(int id, boolean b) { this.dataWatcher.updateObject(id, Byte.valueOf((byte) (b ? 1 : 0))); }

    public boolean isStanding() { return this.flag(W_STANDING); }
    public boolean isBiped() { return this.flag(W_BIPED); }
    public void setIsBiped(boolean b) { this.setWatcherFlag(W_BIPED, b); }
    public boolean isChief() { return this.flag(W_CHIEF); }
    public void setIsChief(boolean b) { this.setWatcherFlag(W_CHIEF, b); }
    public boolean isBlocking() { return this.flag(W_BLOCKING); }

    private void setIsBlocking(boolean b) {
        if (b != this.isBlocking()) this.setWatcherFlag(W_BLOCKING, b);
    }

    /** The 1.12 off-hand item: the shield, held in the left front leg. */
    public ItemStack getOffhand() { return this.dataWatcher.getWatchableObjectItemStack(W_OFFHAND); }

    public void setOffhand(ItemStack s) { this.dataWatcher.updateObject(W_OFFHAND, s); }

    public boolean hasShield() { return this.getOffhand() != null; }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.updateAttributes();
    }

    protected void updateAttributes() {
        if (this.worldObj == null || this.worldObj.isRemote) return;
        if (this.isChief()) {
            this.setSize(0.98F, 1.9F);
            this.experienceValue = 20;
            this.set(0.28D, 100D, 4.25D, 0.75D);
        } else if (this.isBiped()) {
            this.setSize(0.75F, 1.5F);
            this.experienceValue = 10;
            this.set(0.29D, 30D, 2.5D, 0.5D);
        } else {
            this.setSize(0.95F, 1F);
            this.experienceValue = 5;
            this.set(0.31D, 20D, 1.75D, 0.25D);
        }
    }

    private void set(double speed, double health, double attack, double knockback) {
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(speed);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(health);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(attack);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(knockback);
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":cryptCrawler.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":cryptCrawler.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":cryptCrawler.death"; }

    @Override
    protected float getSoundPitch() { // getSoundPitch
        return this.isChief() ? super.getSoundPitch() * 0.5F : super.getSoundPitch();
    }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        World w = this.worldObj;
        this.blockingTicks = this.isBlocking() && this.hasShield() ? this.blockingTicks + 1 : 0;
        if (w.isRemote) {
            if (this.isChief()) this.setSize(1.2F, 1.9F);
            else if (this.isBiped()) this.setSize(0.75F, 1.5F);
            else this.setSize(0.95F - this.standingAngle * 0.2F, 1F + this.standingAngle * 0.75F);
        }
        if (!w.isRemote && !this.isBiped()) {
            EntityLivingBase t = this.getAttackTarget();
            boolean standing = false;
            if (t != null) {
                double dx = t.posX - this.posX, dy = t.boundingBox.minY - this.posY, dz = t.posZ - this.posZ;
                standing = Math.sqrt(dx * dx + dy * dy + dz * dz) <= 3.0D;
            }
            if (standing != this.isStanding()) this.setWatcherFlag(W_STANDING, standing);
        }
        if (w.isRemote && !this.isBiped()) {
            this.prevStandingAngle = this.standingAngle;
            if (this.standingAngle > 0 && !this.isStanding()) this.standingAngle -= 0.1F;
            if (this.isStanding() && this.standingAngle <= 1F) this.standingAngle += 0.1F;
            this.standingAngle = MathHelper.clamp_float(this.standingAngle, 0, 1);
        }
        super.onLivingUpdate();
        this.updateArmSwingProgress(); // updateArmSwingProgress (EntityMob does it too; keeps the swing going on the client)
    }

    public float smoothedStandingAngle(float pt) {
        return this.prevStandingAngle + (this.standingAngle - this.prevStandingAngle) * pt;
    }

    @Override
    public boolean canAttackClass(Class c) { return c != EntityCryptCrawler.class; } // canAttackClass

    @Override
    public int getMaxSpawnedInChunk() { return 3; } // getMaxSpawnedInChunk

    @Override
    public boolean attackEntityAsMob(Entity entity) { // attackEntityAsMob
        if (this.isBlocking() || !this.canEntityBeSeen(entity)) return false;
        boolean hit = entity.attackEntityFrom(DamageSource.causeMobDamage(this), (float) (int) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        if (hit) {
            ItemStack held = this.getHeldItem();
            if (held != null && entity instanceof EntityLivingBase) held.getItem().hitEntity(held, (EntityLivingBase) entity, this); // hitEntity
            this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":cryptCrawler.living", 1F, 0.5F);
        }
        return hit;
    }

    /** 1.12 canBlockDamageSource: blocking for 5+ ticks, the damage not unblockable and coming from in front. */
    private boolean canBlock(DamageSource source) {
        if (!this.isBlocking() || !this.hasShield() || this.blockingTicks < 5 || source.isUnblockable()) return false; // isUnblockable
        Entity src = source.getSourceOfDamage();
        if (src == null) return false;
        double dx = this.posX - src.posX, dz = this.posZ - src.posZ;
        double l = Math.sqrt(dx * dx + dz * dz);
        if (l < 1.0E-4) return false;
        float yaw = this.rotationYawHead * (float) Math.PI / 180.0F; // look direction: head yaw
        double lx = -MathHelper.sin(yaw), lz = MathHelper.cos(yaw);
        return (dx / l) * lx + (dz / l) * lz < 0.0D;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.ticksExisted < 40 && source == DamageSource.inWall) return false;
        if (amount > 0 && !this.worldObj.isRemote && this.canBlock(source)) {
            Entity im = source.getSourceOfDamage();
            if (im instanceof EntityLivingBase && !(im instanceof EntityArrow) && !(im instanceof EntityThrowable)) {
                ((EntityLivingBase) im).knockBack(this, 0.5F, this.posX - im.posX, this.posZ - im.posZ);
            }
            ItemStack shield = this.getOffhand(), hit = shield;
            if (shield != null && amount >= 3.0F) {
                shield.damageItem(1 + MathHelper.floor_float(amount), this); // damageItem
                if (shield.stackSize <= 0) shield = null;
                this.setOffhand(shield == null ? null : shield.copy());
            }
            this.recentlyBlockedAttack = true;
            if (hit != null) wod.blbackport.shield.BLShields.playBlockSound(this, hit, 0.8F + this.rand.nextFloat() * 0.4F);
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg
        data = super.onSpawnWithEgg(data);
        if (this.rand.nextInt(3) == 0) {
            this.setIsBiped(true);
            if (this.rand.nextInt(3) == 0) this.setIsChief(true);
        }
        if (this.isBiped()) this.setRandomEquipment();
        this.updateAttributes();
        this.setHealth(this.getMaxHealth()); // setHealth(getMaxHealth)
        return data;
    }

    protected void setRandomEquipment() {
        boolean shields = wod.blbackport.shield.BLShields.available();
        if (!this.isChief()) {
            Item[] weapons = {BLItemRegistry.wightsBane, BLItemRegistry.weedwoodSword, BLItemRegistry.betweenstoneSword, BLItemRegistry.betweenstoneAxe, BLItemRegistry.weedwoodAxe};
            Item weapon = weapons[this.rand.nextInt(5)];
            int shield = this.rand.nextInt(3);
            if (weapon != null) {
                this.setCurrentItemOrArmor(0, new ItemStack(weapon)); // setCurrentItemOrArmor
                if (shields && shield > 0) this.setOffhand(Shields.get(shield == 1 ? 0 : 1));
            }
        } else {
            this.setCurrentItemOrArmor(0, new ItemStack(BLItemRegistry.valoniteSword));
            if (shields) this.setOffhand(Shields.get(2));
        }
    }

    /** The shield items: null without a mod that gives an offhand (BLShields.available). */
    private static final class Shields {
        static ItemStack get(int kind) {
            Item i = kind == 0 ? wod.blbackport.shield.BLShields.weedwood : kind == 1 ? wod.blbackport.shield.BLShields.bone : wod.blbackport.shield.BLShields.syrmorite;
            return i == null ? null : new ItemStack(i);
        }

        static boolean isSyrmorite(ItemStack s) {
            return s != null && s.getItem() == wod.blbackport.shield.BLShields.syrmorite;
        }
    }

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) { // dropEquipment
        super.dropEquipment(recentlyHit, looting);
        ItemStack off = this.getOffhand();
        if (off != null && recentlyHit && this.rand.nextFloat() - looting * 0.01F < 0.085F) {
            ItemStack drop = off.copy();
            if (drop.isItemStackDamageable()) { // isItemStackDamageable
                int max = Math.max(drop.getMaxDamage() - 25, 1);
                drop.setItemDamage(drop.getMaxDamage() - this.rand.nextInt(this.rand.nextInt(max) + 1));
            }
            this.entityDropItem(drop, 0.0F);
        }
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems: one roll of 1.12 misc_drops
        int r = this.rand.nextInt(102);
        ItemStack s;
        if ((r -= 35) < 0) s = ItemGeneric.createStack(EnumItemGeneric.SWAMP_REED_ROPE, 1 + this.rand.nextInt(3));
        else if ((r -= 15) < 0) s = new ItemStack(WoDBetweenlandsBackport.syrmoriteNugget);
        else if ((r -= 13) < 0) s = new ItemStack(WoDBetweenlandsBackport.octineNugget);
        else if ((r -= 10) < 0) s = ItemGeneric.createStack(EnumItemGeneric.DRAGONFLY_WING, 1);
        else if ((r -= 10) < 0) s = ItemGeneric.createStack(EnumItemGeneric.LURKER_SKIN, 1);
        else if ((r -= 10) < 0) s = ItemGeneric.createStack(EnumItemGeneric.PARCHMENT, 1);
        else if ((r -= 5) < 0) s = new ItemStack(BLItemRegistry.reedDonut);
        else if ((r -= 3) < 0) s = ItemGeneric.createStack(EnumItemGeneric.TAR_DRIP, 1);
        else s = ItemGeneric.createStack(EnumItemGeneric.VALONITE_SHARD, 1);
        this.entityDropItem(s, 0.0F);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("is_biped", this.isBiped());
        nbt.setBoolean("is_chief", this.isChief());
        ItemStack off = this.getOffhand();
        if (off != null) nbt.setTag("Offhand", off.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.setIsBiped(nbt.getBoolean("is_biped"));
        this.setIsChief(nbt.getBoolean("is_chief"));
        if (nbt.hasKey("Offhand")) this.setOffhand(ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("Offhand")));
        // sizes and experience by kind (the attributes themselves are saved)
        if (this.isChief()) { this.setSize(0.98F, 1.9F); this.experienceValue = 20; }
        else if (this.isBiped()) { this.setSize(0.75F, 1.5F); this.experienceValue = 10; }
        else { this.setSize(0.95F, 1F); this.experienceValue = 5; }
    }

    @Override
    public float getAIMoveSpeed() { // getAIMoveSpeed: half while blocking
        return (this.isBlocking() ? 0.5F : 1.0F) * super.getAIMoveSpeed();
    }

    // ------------------------------------------------------------------------------------------------------------- AI

    /** 1.12 EntityAIAttackMelee with reach squared 3 + target width (1.7.10 EntityAIAttackOnCollide has a fixed reach). */
    static class AICryptCrawlerAttack extends EntityAIBase {
        private final EntityCryptCrawler c;
        private int attackTick, delay;
        private PathEntity path;

        AICryptCrawlerAttack(EntityCryptCrawler c) {
            this.c = c;
            this.setMutexBits(3 | MUTEX_ATTACKING);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.c.getAttackTarget();
            if (t == null || !t.isEntityAlive()) return false;
            this.path = this.c.getNavigator().getPathToEntityLiving(t); // getPathToEntityLiving
            return this.path != null || this.reach(t) >= this.c.getDistanceSqToEntity(t);
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase t = this.c.getAttackTarget();
            return t != null && t.isEntityAlive() && !this.c.getNavigator().noPath() || (t != null && t.isEntityAlive() && this.reach(t) >= this.c.getDistanceSqToEntity(t));
        }

        @Override
        public void startExecuting() {
            this.c.getNavigator().setPath(this.path, 1.2D);
            this.delay = 0;
        }

        @Override
        public void resetTask() {
            this.c.getNavigator().clearPathEntity();
        }

        private double reach(EntityLivingBase t) { return 3.0D + t.width; }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.c.getAttackTarget();
            if (t == null) return;
            this.c.getLookHelper().setLookPositionWithEntity(t, 30.0F, 30.0F);
            if (--this.delay <= 0) {
                this.delay = 4 + this.c.getRNG().nextInt(7);
                this.c.getNavigator().tryMoveToEntityLiving(t, 1.2D); // tryMoveToEntityLiving
            }
            this.attackTick = Math.max(this.attackTick - 1, 0);
            if (this.c.getDistanceSqToEntity(t) <= this.reach(t) && this.attackTick <= 0) {
                this.attackTick = 20;
                this.c.swingItem(); // swingItem
                this.c.attackEntityAsMob(t);
            }
        }
    }

    /** 1.12 AIShieldCharge (chief only) with the ram of the syrmorite shield. */
    static class AIShieldCharge extends EntityAIBase {
        private final EntityCryptCrawler c;
        private int cooldown, cooldownMax = -1, timer, running;
        private double lastX, lastZ;

        AIShieldCharge(EntityCryptCrawler c) {
            this.c = c;
            this.setMutexBits(3 | MUTEX_BLOCKING | MUTEX_ATTACKING);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.c.isChief() || !this.c.hasShield() || this.c.getAttackTarget() == null) return false;
            if (this.cooldownMax < 0) this.cooldownMax = 80 + this.c.getRNG().nextInt(90);
            return ++this.cooldown > this.cooldownMax;
        }

        @Override
        public void startExecuting() {
            this.cooldown = 0;
            this.cooldownMax = -1;
            this.running = 0;
            this.lastX = this.c.posX;
            this.lastZ = this.c.posZ;
            this.c.getNavigator().clearPathEntity(); // clearPathEntity
        }

        @Override
        public boolean continueExecuting() { return this.c.hasShield() && this.timer < 60; }

        @Override
        public void resetTask() {
            this.c.setIsBlocking(false);
            this.c.setSneaking(false); // setSneaking
            this.timer = 0;
            this.running = 0;
        }

        @Override
        public void updateTask() {
            this.timer++;
            this.c.setIsBlocking(true);
            this.c.setSneaking(this.timer < 20);
            EntityLivingBase t = this.c.getAttackTarget();
            if (t != null) this.c.faceEntity(t, 15, 15); // faceEntity
            double moveX = this.c.posX - this.lastX, moveZ = this.c.posZ - this.lastZ;
            this.lastX = this.c.posX;
            this.lastZ = this.c.posZ;
            if (this.timer == 20) this.running = ShieldCharge.chargeTime(20);
            if (this.running <= 0 || !Shields.isSyrmorite(this.c.getOffhand())) return;
            this.running--;
            float yaw = this.c.rotationYaw * (float) Math.PI / 180.0F;
            if (this.c.onGround) {
                this.c.motionX += -MathHelper.sin(yaw) * 0.35D;
                this.c.motionZ += MathHelper.cos(yaw) * 0.35D;
            }
            double speed = Math.sqrt(moveX * moveX + moveZ * moveZ);
            if (speed <= 0.2D) return;
            double mx = moveX / speed, mz = moveZ / speed;
            List<?> list = this.c.worldObj.getEntitiesWithinAABBExcludingEntity(this.c, this.c.boundingBox.expand(1.0D, 1.0D, 1.0D));
            for (Object o : list) {
                if (!(o instanceof EntityLivingBase) || o instanceof EntityCryptCrawler) continue;
                EntityLivingBase e = (EntityLivingBase) o;
                if (!e.canBeCollidedWith()) continue;
                double tx = e.posX - this.c.posX, tz = e.posZ - this.c.posZ;
                double tl = Math.sqrt(tx * tx + tz * tz);
                if (tl < 1.0E-4D || Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, (tx * mx + tz * mz) / tl)))) >= 45.0D) continue;
                if (e.attackEntityFrom(DamageSource.causeMobDamage(this.c), ShieldCharge.RAM_DAMAGE)) e.knockBack(this.c, 2.0F, -mx, -mz);
            }
        }
    }

    /** 1.12 AIShieldBlock. */
    static class AIShieldBlock extends EntityAIBase {
        private final EntityCryptCrawler c;
        private EntityLivingBase target;
        private int count, countMax, meleeCounter, meleeCounterMax, cooldown, cooldownMax = -1;

        AIShieldBlock(EntityCryptCrawler c) {
            this.c = c;
            this.setMutexBits(MUTEX_BLOCKING);
        }

        private boolean notRecentlyHurt() {
            return this.c.hurtResistantTime <= Math.max(0, this.c.maxHurtResistantTime - 5); // hurtResistantTime, maxHurtResistantTime
        }

        @Override
        public boolean shouldExecute() {
            if (!this.c.hasShield()) return false;
            this.target = this.c.getAttackTarget();
            if (this.target != null && !this.c.isSwingInProgress && this.notRecentlyHurt()) {
                this.cooldown++;
                if (this.cooldownMax < 0) this.cooldownMax = 4 + this.c.getRNG().nextInt(5);
                return this.cooldown > this.cooldownMax;
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return this.c.hasShield() && !this.c.recentlyBlockedAttack && this.count != -1 && this.notRecentlyHurt() && !this.c.isSwingInProgress
                    && !(this.count > this.countMax || (this.meleeCounterMax >= 0 && this.meleeCounter > this.meleeCounterMax));
        }

        @Override
        public void startExecuting() {
            this.count = 0;
            this.countMax = 40 + this.c.getRNG().nextInt(40);
            this.meleeCounterMax = -1;
            this.meleeCounter = 0;
            this.c.recentlyBlockedAttack = false;
            this.cooldown = 0;
            this.cooldownMax = -1;
        }

        @Override
        public void resetTask() {
            this.c.setIsBlocking(false);
            this.count = -1;
            this.meleeCounterMax = -1;
            this.meleeCounter = 0;
        }

        @Override
        public void updateTask() {
            this.c.setIsBlocking(true);
            this.count++;
            if (this.target != null && this.c.getDistanceSqToEntity(this.target) < 9.0D) {
                if (this.meleeCounterMax < 0) this.meleeCounterMax = 10 + this.c.getRNG().nextInt(20);
                this.meleeCounter++;
            } else {
                this.meleeCounterMax = -1;
                this.meleeCounter = 0;
            }
        }
    }
}
