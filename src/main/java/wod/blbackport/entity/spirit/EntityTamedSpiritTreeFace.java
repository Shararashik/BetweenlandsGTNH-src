package wod.blbackport.entity.spirit;

import java.util.List;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 EntityTamedSpiritTreeFace: the friendly small face of a small spirit tree grown from a Spirit Tree
 * Sapling. Same models as the small faces (random variant). Attacks visible hostile mobs (not other tamed faces) in
 * 16 blocks: moves on its tree to see them, bites, spits sap (damage = its attack, 5; every 30..70 ticks). Wanders over
 * its logs within 8 blocks (1 in 200 per tick, speed 0.33), watches players in 8 blocks. 50 health; only a player's
 * direct hit can hurt it. Right click with Compost: heals 4 (hearts) and with a 1/2 chance spits out 1..3 Sap Spit;
 * the compost is used up. Never despawns, active in peaceful. If the log under it is broken it falls out of the tree
 * (unanchored, like 1.12). No loot of its own (1.12: the small face base has no loot table).
 */
public class EntityTamedSpiritTreeFace extends EntitySpiritTreeFaceSmallBase {

    public EntityTamedSpiritTreeFace(World world) {
        super(world);
    }

    @Override
    protected void initAI() {
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 10, true, false, new IEntitySelector() {
            @Override
            public boolean isEntityApplicable(Entity e) { // isEntityApplicable
                return e instanceof IMob && !(e instanceof EntityTamedSpiritTreeFace);
            }
        }));
        this.tasks.addTask(0, new AITrackTarget(this, true, 16.0D));
        this.tasks.addTask(1, new AIAttackMelee(this));
        this.tasks.addTask(2, new AISpit(this, 5.0F, 30, 70) {
            @Override
            protected float getSpitDamage() {
                return (float) EntityTamedSpiritTreeFace.this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
            }
        });
        this.tasks.addTask(3, new AIWander(this, 8, 0.33D, 200));
        this.tasks.addTask(4, new AIWatchPlayer(this, 8.0D));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D); // followRange
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50.0D); // maxHealth
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(5.0D); // attackDamage
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    protected void fixUnsuitablePosition(int violated) {
        if (this.isAnchored() && (violated & CHECK_BLOCKS) != 0) this.setAnchored(false);
        super.fixUnsuitablePosition(violated);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.getSourceOfDamage() instanceof EntityPlayer) return super.attackEntityFrom(source, amount); // getSourceOfDamage
        return false;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
    }

    @Override
    public boolean interact(EntityPlayer player) { // interact
        ItemStack stack = player.getCurrentEquippedItem(); // getCurrentEquippedItem
        if (stack == null || stack.getItem() != BLItemRegistry.itemsGeneric || stack.getItemDamage() != ItemGeneric.EnumItemGeneric.COMPOST.id) return false;
        if (this.getHealth() < this.getMaxHealth()) {
            if (!this.worldObj.isRemote) {
                this.heal(4); // heal
            } else {
                for (int i = 0; i < 7; ++i) this.particle("heart");
            }
        }
        if (!this.worldObj.isRemote) {
            if (this.rand.nextBoolean()) {
                this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.sapSpit, 1 + this.rand.nextInt(3)), this.height / 2);
                this.playSpitSound();
            }
            if (!player.capabilities.isCreativeMode) {
                stack.stackSize--;
                if (stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
        } else {
            for (int i = 0; i < 4; ++i) this.particle("smoke");
        }
        return true;
    }

    private void particle(String type) {
        double d0 = this.rand.nextGaussian() * 0.02D, d1 = this.rand.nextGaussian() * 0.02D, d2 = this.rand.nextGaussian() * 0.02D;
        this.worldObj.spawnParticle(type, this.posX + this.rand.nextFloat() * this.width * 2.0F - this.width,
                this.posY + 0.5D + this.rand.nextFloat() * this.height,
                this.posZ + this.rand.nextFloat() * this.width * 2.0F - this.width, d0, d1, d2);
    }

    /**
     * 1.12 EntityMovingWallFace.AIWander: now and then (1 in chance per tick) move to a random log block within range
     * that has room for the face, facing a random free side.
     */
    public static class AIWander extends EntityAIBase {
        protected final EntitySpiritTreeFace entity;
        protected final double range, speed;
        protected final int chance;

        public AIWander(EntitySpiritTreeFace entity, double range, double speed, int chance) {
            this.entity = entity;
            this.range = range;
            this.speed = speed;
            this.chance = chance;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return this.entity.isActive() && !this.entity.isAttacking() && !this.entity.isMoving() && this.entity.getAttackTarget() == null
                    && this.entity.getRNG().nextInt(this.chance) == 0;
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }

        @Override
        public void startExecuting() {
            List<int[]> blocks = this.entity.findNearbyBlocksForMovement();
            java.util.Random rand = this.entity.getRNG();
            for (int i = 0; i < 16 && !blocks.isEmpty(); i++) {
                int[] pos = blocks.remove(rand.nextInt(blocks.size()));
                double dx = pos[0] + 0.5D - this.entity.posX, dy = pos[1] + 0.5D - this.entity.posY, dz = pos[2] + 0.5D - this.entity.posZ;
                if (dx * dx + dy * dy + dz * dz > this.range * this.range) continue;
                int[] f = this.entity.findRandomValidFacingAt(pos);
                if (f == null) continue;
                double[] center = {pos[0] + this.entity.getBlockWidth() / 2.0D, pos[1] + this.entity.getBlockHeight() / 2.0D, pos[2] + this.entity.getBlockWidth() / 2.0D};
                this.entity.setMoveTo(center[0], center[1], center[2], this.speed);
                this.entity.setLookDirection(DIR[f[0]][0], DIR[f[0]][1], DIR[f[0]][2]);
                return;
            }
        }
    }

    /** 1.12 EntityAIWatchClosest(EntityPlayer, 8) + EntityAILookIdle for a wall face: turn towards a near player now and then. */
    public static class AIWatchPlayer extends EntityAIBase {
        protected final EntitySpiritTreeFace entity;
        protected final double range;
        private EntityPlayer watched;
        private int time;

        public AIWatchPlayer(EntitySpiritTreeFace entity, double range) {
            this.entity = entity;
            this.range = range;
            this.setMutexBits(2);
        }

        @Override
        public boolean shouldExecute() {
            if (this.entity.getRNG().nextFloat() >= 0.02F || this.entity.getAttackTarget() != null || this.entity.isMoving()) return false;
            this.watched = this.entity.worldObj.getClosestPlayerToEntity(this.entity, this.range); // getClosestPlayerToEntity
            return this.watched != null;
        }

        @Override
        public void startExecuting() {
            this.time = 40 + this.entity.getRNG().nextInt(40);
        }

        @Override
        public boolean continueExecuting() {
            return this.watched != null && this.watched.isEntityAlive() && this.entity.getAttackTarget() == null
                    && this.entity.getDistanceSqToEntity(this.watched) <= this.range * this.range && this.time > 0;
        }

        @Override
        public void updateTask() {
            if (this.time % 10 == 0) this.entity.lookAt(this.watched);
            this.time--;
        }

        @Override
        public void resetTask() {
            this.watched = null;
        }
    }
}
