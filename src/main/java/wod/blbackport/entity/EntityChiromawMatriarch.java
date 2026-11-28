package wod.blbackport.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.client.model.ControlledAnimation;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.flying.EntityFlyingMobBL;
import wod.blbackport.world.gen.ChiromawNests;

/**
 * Port of the 1.12 EntityChiromawMatriarch (nests on floating islands of Raised Isles): 200 health, attack 5, 500 XP,
 * never despawns, one per chunk. Every 240 ticks without a target she toggles between roaming around her nest (within
 * 16 blocks) and flying back to land on it (landing, nesting). Targets players, villagers and Chiromaw Greebling Riders
 * within 16 blocks (or whoever hurt her, at any distance), roars; attacks by grabbing the target (it hangs under her,
 * bitten every second, carried 16 blocks up and dropped, or dropped after 6 s or when she hits a ceiling; the player
 * cannot get off before) or by spinning and firing chiromaw barbs in two circles (target 6..10 blocks away). Drops on
 * players 16+ blocks below (droppings: blindness, decay). Moves to other nests within 180 blocks (players near a nest
 * draw her there); 1.12 also uses floating island locations, which 1.7.10 has none of. Loot as 1.12 chiromaw_matriarch:
 * the Chirobarb Erupter and 5..10 chiromaw barbs.
 */
public class EntityChiromawMatriarch extends EntityFlyingMobBL implements IEntityBL, ISpawnLogged {

    private static final int IS_NESTING = 20, RETURN_TO_NEST = 21, IS_LANDING = 22, IS_SPINNING = 23;
    public int broodCount;
    public double pickupHeight;
    public int droppingTimer;
    private int[] boundOrigin;
    public float previousSpinAngle, spinAngle;
    public float animTime, prevAnimTime;
    public float flapSpeed = 0.5f;
    public int flapTicks;
    public int landingAbortTime;
    private boolean returnFast;
    private Entity grabbed;

    public final ControlledAnimation landingTimer = new ControlledAnimation(10);
    public final ControlledAnimation nestingTimer = new ControlledAnimation(20);
    public final ControlledAnimation spinningTimer = new ControlledAnimation(10);

    public EntityChiromawMatriarch(World world) {
        super(world);
        this.setSize(1.75F, 2F);
        this.experienceValue = 500;
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AIPickUpAndDropAttack(this, 2.0D, true));
        this.tasks.addTask(2, new AIReturnToNest(this, 1.25D, 2.15D));
        this.tasks.addTask(3, new AIMoveRandom(this));
        this.tasks.addTask(4, new AIChangeNest(this));
        this.tasks.addTask(5, new AIPoop(this));
        this.targetTasks.addTask(1, new AIFindNearestTarget(this, 16D));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(IS_NESTING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(RETURN_TO_NEST, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(IS_LANDING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(IS_SPINNING, Byte.valueOf((byte) 0));
    }

    private boolean flag(int id) { return this.dataWatcher.getWatchableObjectByte(id) != 0; }

    private void setWatcherFlag(int id, boolean b) {
        if (this.flag(id) != b) this.dataWatcher.updateObject(id, Byte.valueOf((byte) (b ? 1 : 0)));
    }

    public boolean getReturnToNest() { return this.flag(RETURN_TO_NEST); }

    public void setReturnToNest(boolean b) { this.setWatcherFlag(RETURN_TO_NEST, b); }

    public boolean getIsLanding() { return this.flag(IS_LANDING); }

    public void setIsLanding(boolean b) { this.setWatcherFlag(IS_LANDING, b); }

    public boolean getIsNesting() { return this.flag(IS_NESTING); }

    public void setIsNesting(boolean b) { this.setWatcherFlag(IS_NESTING, b); }

    public boolean getIsSpinning() { return this.flag(IS_SPINNING); }

    public void setIsSpinning(boolean b) { this.setWatcherFlag(IS_SPINNING, b); }

    public int[] getBoundOrigin() { return this.boundOrigin; }

    public void setBoundOrigin(int[] p) { this.boundOrigin = p; }

    private int[] heightAt(int[] p) {
        return new int[]{p[0], this.worldObj.getHeightValue(p[0], p[2]), p[2]}; // world.getHeight(pos)
    }

    public AxisAlignedBB getNestBox() {
        if (this.boundOrigin == null) return null;
        return AxisAlignedBB.getBoundingBox(this.boundOrigin[0] - 0.0625D, this.boundOrigin[1], this.boundOrigin[2] - 0.0625D,
                this.boundOrigin[0] + 1.0625D, this.boundOrigin[1] + 5, this.boundOrigin[2] + 1.0625D);
    }

    private boolean homeIsOccupied() {
        AxisAlignedBB box = this.getNestBox();
        if (box == null) return false;
        for (Object o : this.worldObj.getEntitiesWithinAABBExcludingEntity(this, box)) if (o instanceof EntityChiromawMatriarch) return true;
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        World w = this.worldObj;
        if (!w.isRemote && this.getAttackTarget() == null) {
            if (w.difficultySetting == EnumDifficulty.PEACEFUL) this.setDead();
            if (this.broodCount <= 0) {
                this.setReturnToNest(!this.getReturnToNest());
                this.broodCount = 240;
            }
            if (this.broodCount > 0) this.broodCount--;
        }
        if (!w.isRemote && this.getAttackTarget() != null) {
            this.setIsNesting(false);
            this.setReturnToNest(false);
            if (this.broodCount < 240) this.broodCount = 240;
        }
        if (this.isJumping && this.isInWater()) this.getMoveHelper().setMoveTo(this.posX, this.posY + 1, this.posZ, 1.0D);
        if (!w.isRemote && this.ticksExisted % 20 == 0 && this.boundOrigin != null) this.boundOrigin = this.heightAt(this.boundOrigin);
        if (!w.isRemote && this.getIsLanding()) {
            if (this.landingAbortTime > 0) this.landingAbortTime--;
            if (this.landingAbortTime <= 0) {
                this.setIsLanding(false);
                this.setReturnToNest(false);
                if (this.broodCount < 240) this.broodCount = 240;
            }
        }
        AxisAlignedBB nest = this.getNestBox();
        if (this.broodCount > 0 && this.getAttackTarget() == null && this.getReturnToNest() && !this.getIsNesting() && nest != null && this.boundingBox.intersectsWith(nest)) {
            double d0 = this.boundOrigin[0] + 0.5D - this.posX, d1 = this.boundOrigin[1] - this.posY, d2 = this.boundOrigin[2] + 0.5D - this.posZ;
            this.motionX += (Math.signum(d0) - this.motionX) * 0.0000000003D;
            this.motionY += (Math.signum(d1) - this.motionY) * 0.03125D;
            this.motionZ += (Math.signum(d2) - this.motionZ) * 0.0000000003D;
            double speed = Math.sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
            if (this.boundingBox.minY > nest.minY + 0.0625D && speed < 0.1D && !w.isRemote && !this.getIsLanding()) {
                this.setIsLanding(true);
                this.landingAbortTime = 40;
            }
            if (this.boundingBox.minY <= nest.minY + 0.0625D && !w.isRemote) {
                if (this.getIsLanding()) {
                    this.setIsLanding(false);
                    this.sound("chiromawMatriarch.land", 0.5F);
                }
                this.setIsNesting(true);
                this.setPosition(this.boundOrigin[0] + 0.5D, this.boundOrigin[1], this.boundOrigin[2] + 0.5D);
            }
        }
        int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY) - 1, bz = MathHelper.floor_double(this.posZ);
        if (w.isSideSolid(bx, by, bz, ForgeDirection.UP) && !this.getIsLanding() && !this.getIsNesting()) {
            this.getMoveHelper().setMoveTo(this.posX, this.posY + 2, this.posZ, 1.0D);
        }
        if (this.getIsSpinning()) {
            if (w.isRemote) {
                this.previousSpinAngle = this.spinAngle;
                if (this.spinAngle <= 330F) this.spinAngle += 30F;
                if (this.spinAngle >= 360F) this.spinAngle = 0F;
            }
            this.motionY += 0.05F;
        }
        if (w.isRemote) {
            this.nestingTimer.updateTimer();
            this.landingTimer.updateTimer();
            this.spinningTimer.updateTimer();
            if (this.getIsNesting()) {
                this.nestingTimer.increaseTimer();
                this.landingTimer.decreaseTimer();
                this.spinningTimer.decreaseTimer();
            } else if (this.getIsLanding()) {
                this.landingTimer.increaseTimer();
                this.nestingTimer.decreaseTimer();
                this.spinningTimer.decreaseTimer();
            } else if (this.getIsSpinning()) {
                this.spinningTimer.increaseTimer();
                this.landingTimer.decreaseTimer();
                this.nestingTimer.decreaseTimer();
            } else {
                this.landingTimer.decreaseTimer();
                this.nestingTimer.decreaseTimer();
                this.spinningTimer.decreaseTimer();
            }
        }
        // the grabbed one cannot get off while she carries it (1.12 IEntityPreventUnmount)
        if (!w.isRemote && this.grabbed != null) {
            if (this.droppingTimer > 0 && this.grabbed.isEntityAlive() && this.grabbed.ridingEntity == null && this.riddenByEntity == null) {
                this.grabbed.mountEntity(this);
            } else if (this.droppingTimer <= 0 || !this.grabbed.isEntityAlive()) {
                this.grabbed = null;
            }
        }
    }

    private void sound(String name, float volume) {
        this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":" + name, volume, 1F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.8F);
    }

    @Override
    public void addVelocity(double x, double y, double z) { // addVelocity
        if (this.getIsNesting()) {
            this.motionY += y;
            this.isAirBorne = false;
        } else {
            this.motionX += x;
            this.motionY += y;
            this.motionZ += z;
            this.isAirBorne = true;
        }
    }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        super.onLivingUpdate();
        if (this.worldObj.isRemote) {
            this.flapTicks++;
            if (!this.getIsNesting()) {
                float a1 = MathHelper.cos(this.flapTicks * this.flapSpeed), a2 = MathHelper.cos((this.flapTicks + 1) * this.flapSpeed);
                if (a1 <= 0.3f && a2 > 0.3f) {
                    this.worldObj.playSound(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":chiromawMatriarch.flap",
                            this.getIsLanding() ? 0.25F : 0.5F, this.getIsLanding() ? 1.5F + this.rand.nextFloat() * 0.3F : 0.8F + this.rand.nextFloat() * 0.3F, false);
                }
            }
            this.prevAnimTime = this.animTime;
            if (this.getIsLanding()) this.animTime += 0.079F * 2F;
            if (this.getIsNesting()) this.animTime = 0;
            else this.animTime += 0.079F;
        }
    }

    @Override
    protected void updateAITasks() { // updateAITasks
        super.updateAITasks();
        if (this.getIsNesting() && !this.worldObj.isRemote) {
            int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY - 1), z = MathHelper.floor_double(this.posZ);
            if (!this.worldObj.getBlock(x, y, z).isNormalCube() || this.getAttackTarget() != null) this.setIsNesting(false); // isNormalCube
        }
    }

    @Override
    public void updateRiderPosition() { // updateRiderPosition: the grabbed one hangs under her
        Entity e = this.riddenByEntity;
        if (e == null) return;
        double a = Math.toRadians(this.renderYawOffset);
        double offX = -Math.sin(a) * 0.6D, offZ = Math.cos(a) * 0.6D;
        double yOff = e instanceof EntityPlayer ? e.getYOffset() + 0.5D : e.getYOffset();
        e.setPosition(this.posX - offX, this.posY - e.height + MathHelper.sin(this.ticksExisted * 0.5F) * 0.3F + yOff, this.posZ - offZ);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":chiromawMatriarch.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":chiromawMatriarch.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":chiromawMatriarch.death"; }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(200.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(5.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.095D);
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        return e.attackEntityFrom(DamageSource.causeMobDamage(this), (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public boolean canAttackClass(Class c) { // canAttackClass
        return c != EntityChiromawMatriarch.class;
    }

    @Override
    public int getMaxSpawnedInChunk() { return 1; }

    @Override
    public float getBlockPathWeight(int x, int y, int z) { return 0.5F; }

    @Override
    protected boolean isValidLightLevel() { return true; }

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onInitialSpawn
        if (!this.worldObj.isRemote) {
            this.boundOrigin = new int[]{MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)};
        }
        return data;
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("BoundX")) this.boundOrigin = new int[]{nbt.getInteger("BoundX"), nbt.getInteger("BoundY"), nbt.getInteger("BoundZ")};
        this.broodCount = nbt.getInteger("BroodCount");
        this.loadedFromDisk = true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        if (this.boundOrigin != null) {
            nbt.setInteger("BoundX", this.boundOrigin[0]);
            nbt.setInteger("BoundY", this.boundOrigin[1]);
            nbt.setInteger("BoundZ", this.boundOrigin[2]);
        }
        nbt.setInteger("BroodCount", this.broodCount);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.inWall || source == DamageSource.drown) return false;
        Entity src = source.getEntity();
        if (source instanceof EntityDamageSourceIndirect) {
            if (src == this) return false;
            if (src instanceof EntityLivingBase) this.setRevengeTarget((EntityLivingBase) src); // setRevengeTarget
        }
        if (src instanceof EntityPlayer && this.riddenByEntity == src && !this.worldObj.isRemote) this.droppingTimer = 0;
        return super.attackEntityFrom(source, damage);
    }

    @Override
    public boolean isInRangeToRenderDist(double distSq) { // isInRangeToRenderDist
        return distSq < 16384 * this.renderDistanceWeight * this.renderDistanceWeight; // renderDistanceWeight
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // chiromaw_matriarch.json
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.chirobarbErupter), 0.0F);
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.chiromawBarb, 5 + this.rand.nextInt(6)), 0.0F);
    }

    @Override
    public String pageName() {
        return null;
    }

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

    private void dropGrabbed() {
        if (this.riddenByEntity != null) this.riddenByEntity.mountEntity(null);
        this.grabbed = null;
    }

    // ---------------------------------------------------------------------------------------------------------------

    /** 1.12 AIPoop: on players 16+ blocks below (1 in 10 per tick, not while nesting). */
    static class AIPoop extends EntityAIBase {
        private final EntityChiromawMatriarch m;

        AIPoop(EntityChiromawMatriarch m) {
            this.m = m;
            this.setMutexBits(0);
        }

        @Override
        public boolean shouldExecute() {
            return !this.m.getIsNesting() && this.m.rand.nextInt(10) == 0;
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }

        @Override
        public void startExecuting() {
            World w = this.m.worldObj;
            int dist = MathHelper.floor_double(this.m.posY) - w.getHeightValue(MathHelper.floor_double(this.m.posX), MathHelper.floor_double(this.m.posZ));
            if (dist < 16) return;
            AxisAlignedBB under = this.m.boundingBox.copy().expand(0.625D, dist, 0.625D).getOffsetBoundingBox(0, -dist / 2.0D, 0); // getOffsetBoundingBox
            List<?> players = w.getEntitiesWithinAABB(EntityPlayer.class, under);
            for (Object o : players) {
                EntityPlayer p = (EntityPlayer) o;
                if (!p.isEntityAlive()) continue;
                List<int[]> spots = new ArrayList<int[]>();
                int px = MathHelper.floor_double(p.posX), py = MathHelper.floor_double(p.posY), pz = MathHelper.floor_double(p.posZ);
                for (int x = px - 1; x <= px + 1; x++) for (int y = py; y <= py + 2; y++) for (int z = pz - 1; z <= pz + 1; z++) {
                    if (w.isAirBlock(x, y, z) && w.canBlockSeeTheSky(x, y, z)) spots.add(new int[]{x, z});
                }
                if (!spots.isEmpty()) {
                    Collections.shuffle(spots);
                    int[] s = spots.get(0);
                    w.spawnEntityInWorld(new EntityChiromawDroppings(w, this.m, s[0] + 0.5D, MathHelper.floor_double(this.m.posY), s[1] + 0.5D));
                    this.m.sound("chiromawMatriarch.poop", 0.5F);
                }
                break;
            }
        }
    }

    /** 1.12 AIFindNearestTarget for players, villagers and greebling riders (16 blocks, visible), revenge at any distance. */
    static class AIFindNearestTarget extends EntityAIBase {
        private final EntityChiromawMatriarch m;
        private final double baseRange;
        private EntityLivingBase target;

        AIFindNearestTarget(EntityChiromawMatriarch m, double range) {
            this.m = m;
            this.baseRange = range;
            this.setMutexBits(1);
        }

        private boolean valid(EntityLivingBase e) {
            return e != null && e.isEntityAlive() && !(e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase revenge = this.m.getAITarget(); // getAITarget (revenge target)
            double range = this.baseRange;
            if (this.valid(revenge)) {
                this.target = revenge;
                return true;
            }
            List<?> list = this.m.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.m.boundingBox.copy().expand(range, range, range));
            double best = Double.MAX_VALUE;
            this.target = null;
            for (Object o : list) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (!(e instanceof EntityPlayer || e instanceof EntityVillager || e instanceof EntityChiromawGreeblingRider) || !this.valid(e)) continue;
                double d = this.m.getDistanceSqToEntity(e);
                if (d < range * range && d < best && this.m.getEntitySenses().canSee(e)) {
                    best = d;
                    this.target = e;
                }
            }
            if (this.target != null && best <= 256.0D) {
                this.m.worldObj.playSoundAtEntity(this.m, WoDBetweenlandsBackport.MODID + ":chiromawMatriarch.roar", 2F, 1.5F);
            }
            return this.target != null;
        }

        @Override
        public void startExecuting() {
            this.m.setAttackTarget(this.target);
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase t = this.m.getAttackTarget();
            if (!this.valid(t)) return false;
            double r = Math.max(this.baseRange, this.m.getDistanceToEntity(t)) + 4;
            return this.m.getDistanceSqToEntity(t) <= 64 * 64 && (t == this.m.getAITarget() || this.m.getDistanceSqToEntity(t) <= r * r);
        }

        @Override
        public void resetTask() {
            this.m.setAttackTarget(null);
        }
    }

    /** 1.12 AIPickUpAndDropAttack: chase; grab (drop attack) or spin and fire barbs. */
    static class AIPickUpAndDropAttack extends EntityAIBase {
        private final EntityChiromawMatriarch m;
        private int attackTick, delayCounter;
        private final double speed;
        private final boolean longMemory;
        private double targetX, targetY, targetZ;
        private float rotation;

        AIPickUpAndDropAttack(EntityChiromawMatriarch m, double speed, boolean longMemory) {
            this.m = m;
            this.speed = speed;
            this.longMemory = longMemory;
            this.setMutexBits(1);
        }

        private double reachSq(EntityLivingBase t) {
            return this.m.width * 2.0F * this.m.width * 2.0F + t.width;
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.m.getAttackTarget();
            if (t == null || !t.isEntityAlive()) return false;
            PathEntity p = this.m.getNavigator().getPathToEntityLiving(t);
            return p != null || this.reachSq(t) >= this.m.getDistanceSq(t.posX, t.boundingBox.minY, t.posZ);
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase t = this.m.getAttackTarget();
            if (t == null || this.m.riddenByEntity != null || !t.isEntityAlive()) return false;
            if (!this.longMemory) return !this.m.getNavigator().noPath();
            return !(t instanceof EntityPlayer) || !((EntityPlayer) t).capabilities.isCreativeMode;
        }

        @Override
        public void startExecuting() {
            this.m.getNavigator().tryMoveToEntityLiving(this.m.getAttackTarget(), this.speed);
            this.delayCounter = 0;
        }

        @Override
        public void resetTask() {
            EntityLivingBase t = this.m.getAttackTarget();
            if (t instanceof EntityPlayer && ((EntityPlayer) t).capabilities.isCreativeMode) this.m.setAttackTarget(null);
            this.m.getNavigator().clearPathEntity();
            this.rotation = 0;
            this.m.setIsSpinning(false);
        }

        @Override
        public void updateTask() {
            EntityChiromawMatriarch m = this.m;
            EntityLivingBase t = m.getAttackTarget();
            if (t == null) return;
            if (!m.getIsSpinning()) m.getLookHelper().setLookPositionWithEntity(t, 30.0F, 30.0F);
            double distSq = m.getDistanceSq(t.posX, t.boundingBox.minY, t.posZ);
            --this.delayCounter;
            if (m.riddenByEntity == null) {
                if ((this.longMemory || m.getEntitySenses().canSee(t)) && this.delayCounter <= 0
                        && (this.targetX == 0 && this.targetY == 0 && this.targetZ == 0 || t.getDistanceSq(this.targetX, this.targetY, this.targetZ) >= 1.0D || m.rand.nextFloat() < 0.05F)) {
                    this.targetX = t.posX;
                    this.targetY = t.boundingBox.minY;
                    this.targetZ = t.posZ;
                    this.delayCounter = 4 + m.rand.nextInt(7);
                    if (distSq > 1024.0D) this.delayCounter += 10;
                    else if (distSq > 256.0D) this.delayCounter += 5;
                    if (!m.getNavigator().tryMoveToEntityLiving(t, this.speed)) this.delayCounter += 15;
                }
                if (m.rand.nextBoolean()) this.dropAttack(t, distSq);
                else this.spinAttack(distSq);
            }
            this.attackTick = Math.max(this.attackTick - 1, 0);
            if (m.riddenByEntity != null) {
                World w = m.worldObj;
                int bx = MathHelper.floor_double(m.posX), by = MathHelper.floor_double(m.posY), bz = MathHelper.floor_double(m.posZ);
                if (!w.isAirBlock(bx, by - 3, bz) || m.posY < m.pickupHeight + 16D) {
                    m.getNavigator().clearPathEntity();
                    int[] o = m.boundOrigin != null ? m.boundOrigin : new int[]{bx, by, bz};
                    Vec3 away = RandomPositionGenerator.findRandomTargetBlockAwayFrom(m, 16, 10, Vec3.createVectorHelper(o[0] + 0.5D, o[1] + 0.5D, o[2] + 0.5D));
                    if (away != null) m.getNavigator().tryMoveToXYZ(away.xCoord, away.yCoord, away.zCoord, 2D);
                    m.motionY += 0.05D;
                }
                if (!w.isRemote && (m.posY >= m.pickupHeight + 16D || m.droppingTimer <= 0
                        || w.isSideSolid(bx, MathHelper.floor_double(m.posY + 1D), bz, ForgeDirection.DOWN))) {
                    m.setReturnToNest(true);
                    m.dropGrabbed();
                    m.sound("chiromawMatriarch.release", 0.5F);
                }
                if (m.droppingTimer >= 0 && this.attackTick <= 0 && m.riddenByEntity != null) {
                    m.attackEntityAsMob(t);
                    this.attackTick = 20;
                }
                if (m.droppingTimer >= 0) m.droppingTimer--;
            }
            if (m.getIsSpinning()) {
                this.rotation += 30;
                // 0.51 (author): back to 1.12 — pitch feet to feet, circle from yaw 0, velocity 0.5 (damage ceil(0.5 x 2) = 1);
                // the 0.42/0.44 changes (velocity 1.2, aiming at the target) are reverted; only the effect stays (Slowness III + Weakness)
                double hx = m.posX - t.posX, hy = m.posY - t.posY, hz = m.posZ - t.posZ;
                double angle = Math.atan2(hy, Math.sqrt(hx * hx + hy * hy + hz * hz)) * (180D / Math.PI);
                EntityChiromawBarb barb = new EntityChiromawBarb(m.worldObj, m);
                barb.shoot(m, (float) angle, this.rotation - 30, 1.5F, 0.5F, 0.5F);
                m.sound("chiromawMatriarch.barbFire", 0.5F);
                m.worldObj.spawnEntityInWorld(barb);
                if (this.rotation >= 720) {
                    this.rotation = 0;
                    m.setIsSpinning(false);
                }
            }
        }

        private void spinAttack(double distSq) {
            if (distSq >= 36.0D && distSq <= 100.0D && this.attackTick <= 0) {
                this.m.sound("chiromawMatriarch.roar", 1F);
                this.attackTick = 40;
                this.m.setIsSpinning(true);
            }
        }

        private void dropAttack(EntityLivingBase enemy, double distSq) {
            if (distSq <= this.reachSq(enemy) && this.attackTick <= 0) {
                this.attackTick = 20;
                this.m.jump(); // jump
                this.m.attackEntityAsMob(enemy);
                this.m.sound("chiromawMatriarch.grab", 0.5F);
                if (enemy.ridingEntity != null) enemy.mountEntity(null);
                if (this.m.riddenByEntity == null) {
                    enemy.mountEntity(this.m);
                    this.m.grabbed = enemy;
                }
                this.m.pickupHeight = this.m.posY;
                this.m.droppingTimer = 120;
            }
        }
    }

    /** 1.12 AIMoveRandom: a random air point within 16/8 blocks of the nest (1 in 10 per tick). */
    static class AIMoveRandom extends EntityAIBase {
        private final EntityChiromawMatriarch m;

        AIMoveRandom(EntityChiromawMatriarch m) {
            this.m = m;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return !this.m.getReturnToNest() && !this.m.getMoveHelper().isUpdating() && this.m.rand.nextInt(10) == 0;
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }

        @Override
        public void startExecuting() {
            int[] o = this.m.boundOrigin != null ? this.m.boundOrigin
                    : new int[]{MathHelper.floor_double(this.m.posX), MathHelper.floor_double(this.m.posY), MathHelper.floor_double(this.m.posZ)};
            for (int i = 0; i < 3; i++) {
                int x = o[0] + this.m.rand.nextInt(33) - 16, y = o[1] + this.m.rand.nextInt(17) - 8, z = o[2] + this.m.rand.nextInt(33) - 16;
                if (this.m.worldObj.isAirBlock(x, y, z)) {
                    this.m.getMoveHelper().setMoveTo(x + 0.5D, y + 0.5D, z + 0.5D, 3D);
                    if (this.m.getAttackTarget() == null) this.m.getLookHelper().setLookPosition(x + 0.5D, y + 0.5D, z + 0.5D, 180.0F, 20.0F);
                    break;
                }
            }
        }
    }

    /** 1.12 AIChangeNest over the recorded nests (ChiromawNests) within 180 blocks; nests with players near come first. */
    static class AIChangeNest extends EntityAIBase {
        private final EntityChiromawMatriarch m;
        private int checkTimer = 0, idleChangeCounter = 0;

        AIChangeNest(EntityChiromawMatriarch m) {
            this.m = m;
            this.setMutexBits(0);
        }

        @Override
        public boolean shouldExecute() {
            if (this.m.getReturnToNest() || this.m.getAttackTarget() != null || this.checkTimer-- > 0) return false;
            this.checkTimer = 10;
            World w = this.m.worldObj;
            List<int[]> priority = new ArrayList<int[]>(), other = new ArrayList<int[]>();
            for (int[] n : ChiromawNests.get(w).nests()) {
                double dx = n[0] + 0.5 - this.m.posX, dy = n[1] - this.m.posY, dz = n[2] + 0.5 - this.m.posZ;
                if (dx * dx + dy * dy + dz * dz >= 180 * 180) continue;
                AxisAlignedBB box = AxisAlignedBB.getBoundingBox(n[0] - 8, n[1] - 7, n[2] - 8, n[0] + 9, n[1] + 3, n[2] + 9);
                if (this.m.rand.nextInt(15) != 0 && !w.getEntitiesWithinAABB(EntityChiromawMatriarch.class, box).isEmpty()) continue;
                EntityPlayer p = w.getClosestPlayer(n[0] + 0.5, n[1], n[2] + 0.5, 32); // getClosestPlayer
                if (p != null && !p.capabilities.isCreativeMode) priority.add(n);
                else other.add(n);
            }
            int[] nest = null;
            if (!priority.isEmpty()) {
                Collections.shuffle(priority);
                nest = priority.get(0);
                this.m.returnFast = true;
            } else if (!other.isEmpty() && this.idleChangeCounter++ >= 8) {
                this.idleChangeCounter = 0;
                Collections.shuffle(other);
                nest = other.get(0);
                this.m.returnFast = false;
            }
            if (nest != null) {
                int[] pos = this.m.heightAt(nest);
                int[] cur = this.m.boundOrigin;
                if (cur == null || cur[0] != pos[0] || cur[1] != pos[1] || cur[2] != pos[2]) {
                    this.m.boundOrigin = pos;
                    this.m.setIsNesting(false);
                    this.m.setReturnToNest(true);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }
    }

    /** 1.12 AIReturnToNest. */
    static class AIReturnToNest extends EntityAIBase {
        private final EntityChiromawMatriarch m;
        private double x, y, z;
        private final double speed, speedHigh;
        private int timeToRecalcPath;

        AIReturnToNest(EntityChiromawMatriarch m, double speed, double speedHigh) {
            this.m = m;
            this.speed = speed;
            this.speedHigh = speedHigh;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (this.m.getAttackTarget() != null || this.m.homeIsOccupied() || !this.m.getReturnToNest() || this.m.getIsNesting() || this.m.boundOrigin == null) return false;
            int[] home = this.m.heightAt(this.m.boundOrigin);
            this.x = home[0] + 0.5D;
            this.y = home[1];
            this.z = home[2] + 0.5D;
            return true;
        }

        @Override
        public void startExecuting() {
            this.moveTowardsNest();
        }

        @Override
        public boolean continueExecuting() {
            return this.m.getReturnToNest() && !this.m.getIsNesting() && this.m.getAttackTarget() == null && !this.m.homeIsOccupied();
        }

        @Override
        public void updateTask() {
            if (--this.timeToRecalcPath <= 0) this.timeToRecalcPath = this.moveTowardsNest() ? 3 : 40;
        }

        private boolean moveTowardsNest() {
            double sp = this.m.returnFast ? this.speedHigh : this.speed;
            if (this.m.getDistanceSq(this.x, this.y, this.z) < 6) {
                this.m.getMoveHelper().setMoveTo(this.x, this.y, this.z, this.speed * 0.25f);
                this.m.returnFast = false;
                return true;
            }
            if (!this.m.getNavigator().tryMoveToXYZ(this.x, this.y, this.z, sp)) {
                double ox = this.x - this.m.posX, oy = this.y - this.m.posY, oz = this.z - this.m.posZ;
                double len = Math.sqrt(ox * ox + oy * oy + oz * oz);
                double s = (8 + this.m.rand.nextFloat() * 6) / Math.max(len, 1.0E-4);
                ox *= s;
                oy *= s;
                oz *= s;
                // side = offset x up, up = side x offset (1.12)
                double sx = -oz, sz = ox, sl = Math.sqrt(sx * sx + sz * sz);
                if (sl > 0) {
                    sx /= sl;
                    sz /= sl;
                }
                double ux = sz * oy, uy = sx * oz - sz * ox, uz = -sx * oy, ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
                if (ul > 0) {
                    ux /= ul;
                    uy /= ul;
                    uz /= ul;
                }
                float r1 = (this.m.rand.nextFloat() - 0.5f) * 8, r2 = (this.m.rand.nextFloat() - 0.5f) * 8;
                double tx = this.m.posX + ox + sx * r1 + ux * r2, ty = this.m.posY + oy + uy * r2, tz = this.m.posZ + oz + sz * r1 + uz * r2;
                if (!this.m.getNavigator().tryMoveToXYZ(tx, ty, tz, sp)) this.m.getMoveHelper().setMoveTo(tx, ty, tz, sp);
                return false;
            }
            return true;
        }
    }
}
