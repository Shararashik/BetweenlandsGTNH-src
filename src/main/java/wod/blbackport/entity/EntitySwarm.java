package wod.blbackport.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;
import wod.blbackport.entity.climber.EntityClimberBase;

/**
 * Port of the 1.12 EntitySwarm ("Infestation", caves of all biomes): a climbing swarm of bugs. It does not bite; players
 * within 3.25 blocks that it can see get "swarmed" (SwarmedState: crawlers on the screen, damage that bypasses armor).
 * Size 0..1 (DataWatcher): hits over 2 damage may split it into four (each 1/4 of the size), small swarms (under 0.9)
 * merge again; fire and water shrink it (to 0.1), fire spreads to swarms around and does double damage. 30 health,
 * attack 2 (the swarmed damage), 5 XP, no loot, no hurt and death sounds. The body is drawn as 1..4 small bugs
 * (RenderSwarm); the bugs crawling on the walls and flying around are client particles (client/particle/SwarmParticles).
 */
public class EntitySwarm extends EntityClimberBase implements IMob, ISpawnLogged {

    private static final int SWARM_SIZE = 20;

    public EntitySwarm(World world) {
        this(world, 1);
    }

    public EntitySwarm(World world, float swarmSize) {
        super(world);
        this.setSwarmSize(swarmSize);
        this.experienceValue = 5;
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AIMerge(this, 50, 1.0D));
        this.tasks.addTask(2, new EntityAIAttackMeleeBL(this, 1.0D, false, (this.width * 2.0F) * (this.width * 2.0F)));
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 1, false, false));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(SWARM_SIZE, Float.valueOf(1.0f));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.2D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(24.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
    }

    public float getSwarmSize() {
        return this.dataWatcher.getWatchableObjectFloat(SWARM_SIZE); // getWatchableObjectFloat
    }

    public void setSwarmSize(float size) {
        this.dataWatcher.updateObject(SWARM_SIZE, Float.valueOf(size));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.setSwarmSize(nbt.getFloat("SwarmSize"));
        this.loadedFromDisk = true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setFloat("SwarmSize", this.getSwarmSize());
    }

    @Override
    public boolean attackEntityAsMob(Entity target) { // attackEntityAsMob: the damage comes from the swarmed state
        return false;
    }

    @Override
    public boolean getCanSpawnHere() {
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL && super.getCanSpawnHere();
    }

    @Override
    public boolean canBePushed() { // canBePushed
        return false;
    }

    @Override
    protected void collideWithEntity(Entity e) { // collideWithEntity
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote) {
            if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) this.setDead();
            if (this.isBurning() || this.isInWater()) { // isBurning, isInWater
                if (this.getSwarmSize() > 0.1f) this.setSwarmSize(Math.max(0.1f, this.getSwarmSize() - 0.005f));
                if (this.isBurning() && this.rand.nextInt(10) == 0) {
                    List<?> swarms = this.worldObj.getEntitiesWithinAABB(EntitySwarm.class, this.boundingBox.copy().expand(1, 1, 1)); // copy: 1.7.10 expand changes the box itself
                    for (Object o : swarms) {
                        EntitySwarm s = (EntitySwarm) o;
                        if (!s.isBurning()) s.setFire(2); // setFire
                    }
                }
            }
        }
        // swarmed state: the server for all players, the client for the local player (no network channel)
        float range = 3.25f;
        List<?> players = this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.copy().expand(range, range, range));
        for (Object o : players) {
            EntityPlayer player = (EntityPlayer) o;
            if (this.worldObj.isRemote && !WoDBetweenlandsBackport.proxy.isLocalPlayer(player)) continue;
            double dst = player.getDistanceToEntity(this);
            if (dst < range && this.canEntityBeSeen(player)) {
                SwarmedState cap = SwarmedState.get(player);
                cap.setStrength(cap.strength + (1.0f - (float) dst / range) * 0.025f * MathHelper.clamp_float(this.getSwarmSize() * 1.75f, 0, 1));
                cap.damage = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
            }
        }
        if (this.worldObj.isRemote) WoDBetweenlandsBackport.proxy.updateSwarmClient(this);
    }

    @Override
    protected String getHurtSound() { return null; }

    @Override
    protected String getDeathSound() { return null; }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.isFireDamage()) amount *= 2; // isFireDamage
        boolean attacked = super.attackEntityFrom(source, amount);
        if (this.isEntityAlive() && attacked && amount > 2 && (this.rand.nextFloat() * 16 < amount || this.getHealth() < this.getMaxHealth() * 0.25f)) {
            this.split();
        }
        return attacked;
    }

    protected boolean split() {
        float swarmSize = this.getSwarmSize();
        if (swarmSize <= 0.3f) return false;
        float initial = swarmSize;
        float fraction = initial * 0.25f + initial * (this.rand.nextFloat() - 0.5f) * 0.05f;
        this.setSwarmSize(fraction);
        swarmSize -= fraction;
        for (int i = 0; i < 3; i++) {
            fraction = i == 2 ? swarmSize : (initial * 0.25f + initial * (this.rand.nextFloat() - 0.5f) * 0.05f);
            EntitySwarm swarm = new EntitySwarm(this.worldObj, fraction);
            swarmSize -= fraction;
            swarm.setHealth(this.getHealth() * 0.66f); // setHealth
            swarm.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
            if (this.isBurning()) swarm.setFire(40);
            float mx = this.rand.nextFloat() - 0.5f, mz = this.rand.nextFloat() - 0.5f;
            float len = MathHelper.sqrt_float(mx * mx + mz * mz);
            swarm.motionX = mx / len * 0.5f;
            swarm.motionY = 0.3f;
            swarm.motionZ = mz / len * 0.5f;
            swarm.markFromEgg(); // not a natural spawn
            this.worldObj.spawnEntityInWorld(swarm);
        }
        this.setHealth(this.getHealth() * 0.5f);
        return true;
    }

    protected void mergeInto(EntitySwarm swarm) {
        swarm.setSwarmSize(swarm.getSwarmSize() + this.getSwarmSize());
        if (this.getHealth() < swarm.getHealth()) swarm.setHealth((this.getHealth() / 0.66f + swarm.getHealth()) * 0.5f);
        if (this.isBurning()) swarm.setFire(2);
        this.setDead();
    }

    @Override
    public boolean canRenderOnFire() { // canRenderOnFire
        return false;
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

    /** 1.12 AIMerge: a swarm under 0.9 walks to the swarm with the lowest entity id within 8 blocks and merges into it. */
    public static class AIMerge extends EntityAIBase {
        private final EntitySwarm entity;
        private int delay;
        private final double speed;
        private EntitySwarm leader;
        private int delayCounter;

        public AIMerge(EntitySwarm entity, int delay, double speed) {
            this.entity = entity;
            this.delay = delay;
            this.speed = speed;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (this.entity.getSwarmSize() < 0.9f && this.delay-- <= 0) {
                EntitySwarm leader = this.findLeader();
                if (leader != null && leader != this.entity) {
                    this.leader = leader;
                    return true;
                }
            }
            return false;
        }

        private EntitySwarm findLeader() {
            List<?> swarms = this.entity.worldObj.getEntitiesWithinAABB(EntitySwarm.class, this.entity.boundingBox.copy().expand(8, 8, 8));
            int minId = Integer.MAX_VALUE;
            EntitySwarm leader = null;
            for (Object o : swarms) {
                EntitySwarm s = (EntitySwarm) o;
                if (s.getEntityId() < minId && s.getSwarmSize() + this.entity.getSwarmSize() <= 1) { // getEntityId
                    minId = s.getEntityId();
                    leader = s;
                }
            }
            return leader;
        }

        @Override
        public boolean continueExecuting() {
            return this.leader != null && this.leader.isEntityAlive() && this.leader.getSwarmSize() + this.entity.getSwarmSize() <= 1;
        }

        @Override
        public void resetTask() {
            this.leader = null;
            this.delayCounter = 0;
        }

        @Override
        public void updateTask() {
            if (this.leader == null) return;
            if (this.leader.getDistanceToEntity(this.entity) < 1) {
                this.entity.mergeInto(this.leader);
            } else if (--this.delayCounter <= 0) {
                this.delayCounter = 4 + this.entity.rand.nextInt(7);
                double dstSq = this.entity.getDistanceSq(this.leader.posX, this.leader.boundingBox.minY, this.leader.posZ);
                if (dstSq > 1024.0D) this.delayCounter += 10;
                else if (dstSq > 256.0D) this.delayCounter += 5;
                if (!this.entity.getNavigator().tryMoveToEntityLiving(this.leader, this.speed)) this.delayCounter += 15;
            }
        }
    }
}
