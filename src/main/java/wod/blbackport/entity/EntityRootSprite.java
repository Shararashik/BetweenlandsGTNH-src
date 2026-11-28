package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.EntitySporeling;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.entities.particles.EntityWeedWoodRustleFX;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.herblore.ItemGenericPlantDrop;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityRootSprite: small passive creature of Coarse Islands (and 1.12 Raised Isles, a biome 1.7.10 has not),
 * runs from players (5 blocks) and panics when hit, follows the closest Sporeling within 10 blocks and hops
 * (0.2 jump) when one is next to it, drops weedwood leaf particles when walking.
 * Loot as 1.12 root_sprite.json: 1 root pod + 1 more with 1/3, and with 14/33 a random plant drop of the 1.7.10
 * herblore list (1.12 picks one of its 48), 4/33 Middle Fruit Bush seeds, 1/33 Aspectrus seeds.
 * Leaf particles: 1.12 WEEDWOOD_LEAF is the 1.7.10 weedwood rustle leaf (EntityWeedWoodRustleFX).
 */
public class EntityRootSprite extends EntityCreature implements IEntityBL, IAnimals, ISpawnLogged {

    private static final byte EVENT_STEP = 40;

    private float jumpHeightOverride = -1;

    public EntityRootSprite(World world) {
        super(world);
        this.experienceValue = 1; // experienceValue
        this.setSize(0.3F, 0.55F);
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 1.0D));
        this.tasks.addTask(2, new EntityAIAvoidEntity(this, EntityPlayer.class, 5.0F, 0.5D, 1.0D));
        this.tasks.addTask(3, new AIFollowSporeling(this, 0.65D, 0.5F, 10.0F));
        this.tasks.addTask(4, new AIHopNearSporeling(this, 10));
        this.tasks.addTask(5, new EntityAIWander(this, 0.6D));
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntitySporeling.class, 8.0F));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    @Override
    protected void applyEntityAttributes() { // applyEntityAttributes
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5.0D); // maxHealth
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5D); // movementSpeed
    }

    @Override
    protected String getLivingSound() { // getLivingSound
        return WoDBetweenlandsBackport.MODID + ":rootSprite.living";
    }

    @Override
    protected String getHurtSound() { // getHurtSound
        return WoDBetweenlandsBackport.MODID + ":rootSprite.hurt";
    }

    @Override
    protected String getDeathSound() { // getDeathSound
        return WoDBetweenlandsBackport.MODID + ":rootSprite.death";
    }

    @Override
    protected float getSoundVolume() { // getSoundVolume
        return 0.5F;
    }

    @Override
    public int getTalkInterval() { // getTalkInterval
        return 5 * 20;
    }

    public void setJumpHeightOverride(float jumpHeightOverride) {
        this.jumpHeightOverride = jumpHeightOverride;
    }

    @Override
    protected void jump() { // jump; 1.12 getJumpUpwardsMotion
        super.jump();
        if (this.jumpHeightOverride > 0) {
            this.motionY = this.jumpHeightOverride;
            this.jumpHeightOverride = -1;
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote && this.rand.nextInt(20) == 0) {
            this.spawnLeafParticles();
        }
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems, 1.12 loot table root_sprite
        Block pod = WoDBetweenlandsBackport.rootPod;
        this.entityDropItem(new ItemStack(pod, 1), 0.0F);
        if (this.rand.nextInt(3) == 0) this.entityDropItem(new ItemStack(pod, 1), 0.0F);
        int r = this.rand.nextInt(33);
        if (r < 14) {
            // empty
        } else if (r < 28) {
            ItemGenericPlantDrop.EnumItemPlantDrop[] drops = ItemGenericPlantDrop.EnumItemPlantDrop.values();
            this.entityDropItem(ItemGenericPlantDrop.createStack(drops[this.rand.nextInt(drops.length)]), 0.0F);
        } else if (r < 32) {
            this.entityDropItem(new ItemStack(BLItemRegistry.middleFruitSeeds), 0.0F);
        } else {
            this.entityDropItem(new ItemStack(BLItemRegistry.aspectrusCropSeed), 0.0F);
        }
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) { // playStepSound
        super.func_145780_a(x, y, z, block);
        this.distanceWalkedOnStepModified += 0.7F; // distanceWalkedOnStepModified
        this.worldObj.setEntityState(this, EVENT_STEP); // setEntityState
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        if (id == EVENT_STEP) this.spawnLeafParticles();
    }

    @SideOnly(Side.CLIENT)
    private void spawnLeafParticles() {
        for (int i = 0; i < 1 + this.rand.nextInt(3); i++) {
            EntityWeedWoodRustleFX fx = new EntityWeedWoodRustleFX(this.worldObj, this.posX + this.motionX,
                    this.posY + 0.1F + this.rand.nextFloat() * 0.3F, this.posZ + this.motionZ);
            fx.motionX = this.motionX * 0.5F + this.rand.nextFloat() * 0.1F - 0.05F;
            fx.motionY = 0.05F;
            fx.motionZ = this.motionZ * 0.5F + this.rand.nextFloat() * 0.1F - 0.05F;
            fx.multipleParticleScaleBy(0.5F); // multipleParticleScaleBy
            Minecraft.getMinecraft().effectRenderer.addEffect(fx); // effectRenderer.addEffect
        }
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

    /** 1.12 EntityAIFollowTarget(FollowClosest(Sporeling, 10), speed 0.65, min 0.5, max 10, no teleport). */
    static final class AIFollowSporeling extends EntityAIBase {
        private final EntityCreature entity;
        private final double speed;
        private final float minDist, maxDist;
        private EntitySporeling target;
        private int timeToRecalcPath;

        AIFollowSporeling(EntityCreature entity, double speed, float minDist, float maxDist) {
            this.entity = entity;
            this.speed = speed;
            this.minDist = minDist;
            this.maxDist = maxDist;
            this.setMutexBits(3); // setMutexBits: move + look
        }

        private EntitySporeling findClosest() {
            // copy first: expand (expand) changes the box itself in 1.7.10
            List<?> list = this.entity.worldObj.getEntitiesWithinAABB(EntitySporeling.class, this.entity.boundingBox.copy().expand(10, 10, 10));
            EntitySporeling best = null;
            double bestDist = Double.MAX_VALUE;
            for (Object o : list) {
                EntitySporeling s = (EntitySporeling) o;
                double d = this.entity.getDistanceSqToEntity(s);
                if (s.isEntityAlive() && d < bestDist) {
                    best = s;
                    bestDist = d;
                }
            }
            return best;
        }

        @Override
        public boolean shouldExecute() { // shouldExecute
            EntitySporeling s = this.findClosest();
            if (s == null || this.entity.getDistanceSqToEntity(s) < this.minDist * this.minDist) return false;
            this.target = s;
            return true;
        }

        @Override
        public boolean continueExecuting() { // continueExecuting
            return this.target != null && this.target.isEntityAlive() && !this.entity.getNavigator().noPath()
                    && this.entity.getDistanceSqToEntity(this.target) > this.minDist * this.minDist
                    && this.entity.getDistanceSqToEntity(this.target) < this.maxDist * this.maxDist;
        }

        @Override
        public void startExecuting() { // startExecuting
            this.timeToRecalcPath = 0;
        }

        @Override
        public void resetTask() { // resetTask
            this.target = null;
            this.entity.getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() { // updateTask
            this.entity.getLookHelper().setLookPositionWithEntity(this.target, 10.0F, this.entity.getVerticalFaceSpeed()); // getVerticalFaceSpeed
            if (--this.timeToRecalcPath <= 0) {
                this.timeToRecalcPath = 10;
                this.entity.getNavigator().tryMoveToEntityLiving(this.target, this.speed); // tryMoveToEntityLiving
            }
        }
    }

    /** 1.12 EntityAIJumpRandomly(chance 10, sporeling within 1 block): small 0.2 hops. */
    static final class AIHopNearSporeling extends EntityAIBase {
        private final EntityRootSprite entity;
        private final int chance;

        AIHopNearSporeling(EntityRootSprite entity, int chance) {
            this.entity = entity;
            this.chance = chance;
            this.setMutexBits(5); // move + jump
        }

        @Override
        public boolean shouldExecute() {
            if (!this.entity.onGround || this.entity.getRNG().nextInt(this.chance) != 0) return false; // onGround, getRNG
            return !this.entity.worldObj.getEntitiesWithinAABB(EntitySporeling.class, this.entity.boundingBox.copy().expand(1, 1, 1)).isEmpty();
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }

        @Override
        public void startExecuting() {
            this.entity.setJumpHeightOverride(0.2F);
            this.entity.getJumpHelper().setJumping(); // getJumpHelper().setJumping()
        }
    }
}
