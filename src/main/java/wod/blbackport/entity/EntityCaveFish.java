package wod.blbackport.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.SwimMoveHelper;

/**
 * 1.12 EntityCaveFish: schools of deep cave water. A naturally spawned fish becomes a leader (glowing, 0.6 x 0.4) and,
 * once a player is within 16 blocks, spawns 3..6 followers (half size, 0.3 x 0.2). Followers swim after the closest
 * leader within 16 blocks; leaders wander (chance 1/5, speed 0.5) and attack other leaders nearby (1 damage).
 * Every 10 seconds a fish without a leader within 10 blocks becomes one. All flee from other creatures within 10
 * blocks (players etc., speed 0.5/1.0). 3 health, no loot, only the leader can be hit. Flops and suffocates on land.
 * 1.7.10 has its own Blind Cave Fish (simple, drops itself as food); both stay, like the 1.7.10 and 1.12 worldgen.
 * Spawn check 1.12: y <= 15, here y <= CAVE_WATER_HEIGHT (20), in swamp water.
 */
public class EntityCaveFish extends EntityCreature implements IEntityBL, IAnimals, ISpawnLogged, SwimMoveHelper.Swimmer {

    private static final int DW_LEADER = 16;

    private final SwimMoveHelper swim = new SwimMoveHelper(this);
    private final EntityAIBase wanderAbout = new SwimMoveHelper.AIWander(this, this.swim, 0.5D, 5);
    private final EntityAIBase followLeader = new AIFollowLeader(this);
    private final EntityAIBase attackLeader = new AIAttackRival(this);
    private boolean spawnedChildren = false;
    private boolean leaderTasks = false;

    public EntityCaveFish(World world) {
        super(world);
        this.setSize(0.6F, 0.4F);
        this.setAir(80); // setAir
        this.tasks.addTask(2, new AIAvoidOthers(this));
        this.tasks.addTask(4, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(5, new EntityAILookIdle(this));
        this.tasks.addTask(0, this.followLeader);
    }

    @Override
    public SwimMoveHelper getSwimHelper() {
        return this.swim;
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_LEADER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.4D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(3.0D);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1.0D); // registerAttribute(attackDamage)
    }

    public boolean isLeader() {
        return this.dataWatcher.getWatchableObjectByte(DW_LEADER) != 0;
    }

    public void setIsLeader(boolean leader) {
        this.dataWatcher.updateObject(DW_LEADER, Byte.valueOf((byte) (leader ? 1 : 0)));
        if (!this.worldObj.isRemote && leader != this.leaderTasks) {
            if (leader) {
                this.tasks.removeTask(this.followLeader);
                this.tasks.addTask(0, this.wanderAbout);
                this.tasks.addTask(1, this.attackLeader);
            } else {
                this.tasks.removeTask(this.wanderAbout);
                this.tasks.removeTask(this.attackLeader);
                this.tasks.addTask(0, this.followLeader);
            }
            this.leaderTasks = leader;
        }
    }

    private void checkSpawnChildren() {
        if (this.worldObj.isRemote || this.spawnedChildren) return;
        this.setIsLeader(true);
        int n = 3 + this.worldObj.rand.nextInt(4);
        for (int i = 0; i < n; i++) {
            EntityCaveFish fish = new EntityCaveFish(this.worldObj);
            fish.setLocationAndAngles(this.posX, this.posY, this.posZ, this.worldObj.rand.nextFloat() * 360.0F, 0.0F); // setLocationAndAngles
            fish.setIsLeader(false);
            fish.spawnedChildren = true;
            fish.fromEgg = true; // not logged as natural spawns
            this.worldObj.spawnEntityInWorld(fish);
        }
        this.spawnedChildren = true;
    }

    private void checkIfCanBeLeader() {
        if (this.worldObj.isRemote) return;
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityCaveFish.class, this.boundingBox.copy().expand(10.0D, 10.0D, 10.0D));
        for (Object o : list) {
            if (o != this && ((EntityCaveFish) o).isLeader()) return;
        }
        this.setIsLeader(true);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) { // attackEntityAsMob
        return target.attackEntityFrom(DamageSource.causeMobDamage(this), (int) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    protected String getHurtSound() {
        return WoDBetweenlandsBackport.MODID + ":fish.hurt";
    }

    @Override
    protected String getDeathSound() {
        return WoDBetweenlandsBackport.MODID + ":fish.death";
    }

    @Override
    protected String getSwimSound() {
        return "game.hostile.swim";
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public boolean getCanSpawnHere() {
        int y = MathHelper.floor_double(this.posY);
        return y <= WorldProviderBetweenlands.CAVE_WATER_HEIGHT && this.worldObj.getBlock(MathHelper.floor_double(this.posX), y,
                MathHelper.floor_double(this.posZ)) == BLBlockRegistry.swampWater;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() { // canBeCollidedWith
        return this.isLeader();
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        this.swim.update();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!this.worldObj.isRemote && this.isInWater()) {
            SwimTravel.travel(this, strafe, forward);
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.worldObj.isRemote) {
            this.setSize(this.isLeader() ? 0.6F : 0.3F, this.isLeader() ? 0.4F : 0.2F);
            if (this.isLeader() && this.worldObj.getTotalWorldTime() % 5L + this.worldObj.rand.nextInt(5) == 0L && this.isInWater()) {
                for (int i = 0; i < 2; ++i) {
                    double a = Math.toRadians(this.rotationYaw);
                    this.worldObj.spawnParticle("bubble", this.posX - Math.sin(a) * this.width * 0.5D,
                            this.posY + this.height * 0.5D + this.rand.nextDouble() * 0.5D,
                            this.posZ + Math.cos(a) * this.width * 0.5D, 0.0D, 0.4D, 0.0D);
                }
            }
        } else {
            this.setSize(this.isLeader() ? 0.6F : 0.3F, this.isLeader() ? 0.4F : 0.2F);
            if (this.worldObj.getTotalWorldTime() % 200L == 0L) this.checkIfCanBeLeader();
            if (!this.spawnedChildren && this.ticksExisted % 20 == 0 && this.isLeader()
                    && this.worldObj.getClosestPlayer(this.posX, this.posY, this.posZ, 16.0D) != null) { // getClosestPlayer
                this.checkSpawnChildren();
            }
        }
        if (this.inWater) { // inWater
            this.setAir(300);
        } else if (this.onGround) {
            this.motionY += 0.25D;
            this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.075F;
            this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.075F;
            this.rotationYaw = this.rand.nextFloat() * 360.0F;
            this.onGround = false;
            this.isAirBorne = true;
            if (this.worldObj.getTotalWorldTime() % 5L == 0L) this.playSound("random.splash", 0.3F, 1.8F);
            if (!this.worldObj.isRemote) this.damageEntity(DamageSource.drown, 0.5F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("isLeader", this.isLeader());
        nbt.setBoolean("spawnedChildren", this.spawnedChildren);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        this.setIsLeader(nbt.getBoolean("isLeader"));
        this.spawnedChildren = nbt.getBoolean("spawnedChildren");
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

    private EntityCaveFish closestLeader(double range) {
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityCaveFish.class, this.boundingBox.copy().expand(range, range, range));
        EntityCaveFish best = null;
        double bestDist = range * range;
        for (Object o : list) {
            EntityCaveFish f = (EntityCaveFish) o;
            if (f == this || !f.isLeader() || !f.isEntityAlive()) continue;
            double d = this.getDistanceSqToEntity(f);
            if (d < bestDist) {
                bestDist = d;
                best = f;
            }
        }
        return best;
    }

    /** 1.12 EntityAIFollowTarget(FollowClosest(leader, 16), speed 14, min 1, max 16): followers swim after the leader. */
    static final class AIFollowLeader extends EntityAIBase {
        private final EntityCaveFish fish;
        private EntityCaveFish leader;
        private int recalc;

        AIFollowLeader(EntityCaveFish fish) {
            this.fish = fish;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.fish.isInWater()) return false;
            this.leader = this.fish.closestLeader(16.0D);
            return this.leader != null && this.fish.getDistanceSqToEntity(this.leader) > 1.0D;
        }

        @Override
        public boolean continueExecuting() {
            return this.leader != null && this.leader.isEntityAlive() && this.fish.isInWater()
                    && this.fish.getDistanceSqToEntity(this.leader) > 1.0D && this.fish.getDistanceSqToEntity(this.leader) < 256.0D;
        }

        @Override
        public void startExecuting() {
            this.recalc = 0;
        }

        @Override
        public void resetTask() {
            this.leader = null;
            this.fish.swim.stop();
        }

        @Override
        public void updateTask() {
            if (--this.recalc <= 0) {
                this.recalc = 5;
                this.fish.swim.moveTo(this.leader.posX, this.leader.posY + this.leader.height * 0.5D, this.leader.posZ, 14.0D);
            }
        }
    }

    /**
     * 1.12 EntityAINearestAttackableTarget(rival leader, no sight check, nearby only) + AICaveFishMeleeAttack
     * (speed 0.65, reach 0.75): a leader chases the closest other leader within its follow range and bites it.
     */
    static final class AIAttackRival extends EntityAIBase {
        private final EntityCaveFish fish;
        private EntityCaveFish rival;
        private int attackTick, recalc;

        AIAttackRival(EntityCaveFish fish) {
            this.fish = fish;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.fish.isInWater() || this.fish.getRNG().nextInt(10) != 0) return false;
            this.rival = this.fish.closestLeader(this.fish.getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue());
            return this.rival != null;
        }

        @Override
        public boolean continueExecuting() {
            return this.rival != null && this.rival.isEntityAlive() && this.rival.isLeader() && this.fish.isLeader()
                    && this.fish.getDistanceSqToEntity(this.rival) < 1024.0D;
        }

        @Override
        public void resetTask() {
            this.rival = null;
            this.fish.swim.stop();
            this.fish.setAttackTarget(null); // setAttackTarget
        }

        @Override
        public void updateTask() {
            this.fish.setAttackTarget(this.rival);
            this.fish.getLookHelper().setLookPositionWithEntity(this.rival, 30.0F, 30.0F);
            if (--this.recalc <= 0) {
                this.recalc = 4 + this.fish.getRNG().nextInt(7);
                this.fish.swim.moveTo(this.rival.posX, this.rival.posY, this.rival.posZ, 0.65D);
            }
            this.attackTick = Math.max(this.attackTick - 1, 0);
            double reach = 0.75D + this.rival.width; // 1.12 getAttackReachSqr 0.75, compared with the squared distance
            if (this.attackTick <= 0 && this.fish.getDistanceSq(this.rival.posX, this.rival.boundingBox.minY, this.rival.posZ) <= reach) {
                this.attackTick = 20;
                this.fish.swingItem(); // swingItem
                this.fish.attackEntityAsMob(this.rival);
            }
        }
    }

    /** 1.12 EntityAIAvoidEntity(any living that is not a cave fish, 10 blocks, speed 0.5 / 1.0 when close). */
    static final class AIAvoidOthers extends EntityAIBase {
        private final EntityCaveFish fish;

        AIAvoidOthers(EntityCaveFish fish) {
            this.fish = fish;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.fish.isInWater()) return false;
            List<?> list = this.fish.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.fish.boundingBox.copy().expand(10.0D, 3.0D, 10.0D));
            EntityLivingBase threat = null;
            double best = 100.0D;
            for (Object o : list) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (e instanceof EntityCaveFish || !e.isEntityAlive()) continue;
                if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage) continue; // disableDamage (creative)
                double d = this.fish.getDistanceSqToEntity(e);
                if (d < best) {
                    best = d;
                    threat = e;
                }
            }
            if (threat == null) return false;
            double dx = this.fish.posX - threat.posX, dz = this.fish.posZ - threat.posZ;
            double len = Math.max(0.01D, Math.sqrt(dx * dx + dz * dz));
            for (int i = 0; i < 6; i++) {
                double dist = 8.0D - i;
                int x = MathHelper.floor_double(this.fish.posX + dx / len * dist);
                int y = MathHelper.floor_double(this.fish.posY);
                int z = MathHelper.floor_double(this.fish.posZ + dz / len * dist);
                if (SwimMoveHelper.isSwimmable(this.fish.worldObj, x, y, z)) {
                    this.fish.swim.moveTo(x + 0.5D, y + 0.5D, z + 0.5D, best < 49.0D ? 1.0D : 0.5D);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return this.fish.swim.isActive();
        }
    }
}
