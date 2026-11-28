package wod.blbackport.entity.dungeon;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import wod.blbackport.entity.spirit.EntityWallFace;

/**
 * 1.12 EntityMovingSpawnerHole (Sludge Worm Dungeon, maze floor 1): a hole that moves through the stone walls (any opaque
 * full rock block with hardness, not facing up), tracks the nearest player (28 blocks), and while the player is closer
 * than 6 blocks and seen, and fewer than 5 sludge worms are within 8 blocks, every 7..17 ticks lets a Sludge Worm out
 * (2..4 worms in all, then it closes). 5 experience. Loot 1.12: 1/3 a sludge worm egg sac.
 */
public class EntityMovingSpawnerHole extends EntityWallFace implements IMob {

    protected int spawnCount = 3;
    protected int spawnCooldown = 0;
    protected double maxTargetRange = 6;
    protected double countCheckRange = 8;
    protected int maxCount = 5;

    public EntityMovingSpawnerHole(World world) {
        super(world);
        this.lookMoveSpeedMultiplier = 4.0F;
        this.experienceValue = 5; // experienceValue
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        this.tasks.addTask(0, new AITrackTarget(this, true, 28.0D));
        this.tasks.addTask(1, new AISpawnMob(this, 7, 18));
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg
        this.spawnCount = 2 + this.rand.nextInt(3);
        return super.onSpawnWithEgg(data);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.08D); // movementSpeed
    }

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        if (!this.worldObj.isRemote) {
            if (this.spawnCooldown > 0) this.spawnCooldown--;
            if (!this.isSpawningMob() && this.spawnCount <= 0) this.setDead(); // setDead
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("spawnCount", this.spawnCount);
        nbt.setInteger("spawnCooldown", this.spawnCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("spawnCount")) this.spawnCount = nbt.getInteger("spawnCount");
        if (nbt.hasKey("spawnCooldown")) this.spawnCooldown = nbt.getInteger("spawnCooldown");
    }

    @Override
    public boolean canResideInBlock(int x, int y, int z, int facing, int facingUp) {
        return this.isValidBlockForMovement(x, y, z, this.worldObj.getBlock(x, y, z)) && facing != UP;
    }

    @Override
    protected boolean isValidBlockForMovement(int x, int y, int z, Block block) {
        return block.isOpaqueCube() && block.isNormalCube() && block.renderAsNormalBlock() // opaque, normal, full cube
                && block.getBlockHardness(this.worldObj, x, y, z) > 0 && block.getMaterial() == Material.rock;
    }

    @Override
    public double[] getOffset(float movementProgress) {
        return super.getOffset(1.0F);
    }

    public float getHoleDepthPercent(float pt) {
        return this.getHalfMovementProgress(pt);
    }

    protected Entity createEntity(double x, double y, double z, int facing) {
        EntitySludgeWorm worm = new EntitySludgeWorm(this.worldObj);
        worm.setLocationAndAngles(x, y, z, horizontalAngle(facing), 0); // setLocationAndAngles
        worm.moveEntity(DIR[facing][0] * 0.35D, facing == UP ? 1 : 0, DIR[facing][2] * 0.35D); // moveEntity
        return worm;
    }

    public void startSpawningMob() {
        int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY), bz = MathHelper.floor_double(this.posZ);
        Entity entity = this.createEntity(bx + 0.5D, by + 0.1D, bz + 0.5D, this.getFacing());
        if (entity != null) {
            if (entity instanceof EntityLiving) ((EntityLiving) entity).onSpawnWithEgg(null);
            this.worldObj.spawnEntityInWorld(entity); // spawnEntityInWorld
            this.worldObj.playAuxSFX(2004, bx, by, bz, 0); // playAuxSFX: mob spawner smoke
            this.worldObj.playSoundAtEntity(entity, wod.blbackport.WoDBetweenlandsBackport.MODID + ":worm.emerge", 1.0F, 1.0F);
        }
        this.spawnCount--;
        this.spawnCooldown = 40;
    }

    public boolean isSpawningMob() {
        return this.spawnCooldown > 0;
    }

    public boolean canSpawnMobs() {
        EntityLivingBase target = this.getAttackTarget();
        if (target != null && !this.isSpawningMob() && this.getDistanceToEntity(target) < this.maxTargetRange && this.canEntityBeSeen(target)) {
            int others = this.worldObj.getEntitiesWithinAABB(EntitySludgeWorm.class, this.boundingBox.expand(this.countCheckRange, this.countCheckRange, this.countCheckRange)).size();
            return others < this.maxCount;
        }
        return false;
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) { // dropFewItems: 1.12 moving_spawner_hole
        if (this.rand.nextInt(3) == 0) this.dropItem(wod.blbackport.WoDBetweenlandsBackport.sludgeWormEggSac, 1); // dropItem
    }

    @Override
    protected String getLivingSound() { return null; } // getLivingSound

    @Override
    protected String getHurtSound() { return "dig.stone"; } // getHurtSound

    @Override
    protected String getDeathSound() { return "dig.stone"; } // getDeathSound

    /** 1.12 AISpawnMob. */
    protected static class AISpawnMob extends EntityAIBase {
        protected final EntityMovingSpawnerHole entity;
        protected final int minSpawnCooldown, maxSpawnCooldown;
        protected int spawnCooldown;

        public AISpawnMob(EntityMovingSpawnerHole entity, int min, int max) {
            this.entity = entity;
            this.minSpawnCooldown = min;
            this.maxSpawnCooldown = max;
            this.spawnCooldown = min + entity.getRNG().nextInt(max - min);
        }

        @Override
        public boolean shouldExecute() {
            if (--this.spawnCooldown <= 0) {
                this.spawnCooldown = this.minSpawnCooldown + this.entity.getRNG().nextInt(this.maxSpawnCooldown - this.minSpawnCooldown);
                return this.entity.isEntityAlive() && !this.entity.isMoving() && this.entity.isAnchored() && this.entity.canSpawnMobs();
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.entity.startSpawningMob();
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }
    }
}
