package wod.blbackport.entity;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * Port of thebetweenlands.common.entity.mobs.EntityBoulderSprite (Betweenlands 3.9.6).
 * A living boulder: hides inside betweenstone/pitstone/limestone/ore walls (AIFindRandomHideout, AIMoveToHideout,
 * AIHide), rolls out of its hideout at the target (AIRollTowardsTargetFromHideout) or rolls at it in the open
 * (AIRollTowardsTarget): the attack damage grows with roll speed (up to +10), every touched entity is hit and knocked
 * back, a roll into a wall breaks soft blocks (hardness <= 2.5, mobGriefing) and bounces the sprite. Takes 3x damage
 * from pickaxes, no knockback, no suffocation. Stalactites on its back (0 or 2..6, seeded) are drawn only.
 * 1.12 -> 1.7.10:
 * - IEntityCustomBlockCollisions (1.12 BL collision hook): while hidden, moveEntity uses its own collision list without
 *   hideout blocks above the floor (moveHidden); otherwise the vanilla moveEntity.
 * - BlockPos/EnumFacing -> int coordinates and Facing below; PathNodeType OPEN/WALKABLE -> no collision box, no liquid.
 * - PathNavigate in 1.12 returns the current path for the same target (cache), 1.7.10 always builds a new one; the
 *   hideout AI keeps the current path to behave the same.
 * - Sounds: block.stone.hit -> step.stone, block.gravel.break -> dig.gravel. Advancement "bouldery_bois" dropped.
 * - Loot table without the stalactite pools (author's request): 50% Angry Pebble, 1-2 of betweenstone / ores.
 * - Pickaxe check also accepts tools with the "pickaxe" tool class (MineFantasy and other modded picks).
 */
public class EntityBoulderSprite extends EntityMob implements IEntityAdditionalSpawnData, IEntityBL, ISpawnLogged {

    public static final byte EVENT_STEP = 40;
    protected static final UUID ROLLING_ATTACK_MODIFIER_ATTRIBUTE_UUID = UUID.fromString("6c403225-c522-4d69-aa2c-e7c67463a8c7");
    private static final int ROLL_SPEED = 16;

    public static final String SOUND_LIVING = WoDBetweenlandsBackport.MODID + ":boulder_sprite.living";
    public static final String SOUND_HURT = WoDBetweenlandsBackport.MODID + ":boulder_sprite.hurt";
    public static final String SOUND_DEATH = WoDBetweenlandsBackport.MODID + ":boulder_sprite.death";
    public static final String SOUND_ROLL = WoDBetweenlandsBackport.MODID + ":boulder_sprite.roll";

    /** 1.12 EnumFacing.HORIZONTALS order. */
    public enum Facing {
        SOUTH(0, 1), WEST(-1, 0), NORTH(0, -1), EAST(1, 0);

        public final int x, z;

        Facing(int x, int z) {
            this.x = x;
            this.z = z;
        }

        public Facing opposite() {
            return values()[(ordinal() + 2) % 4];
        }

        public static Facing byName(String name) {
            for (Facing f : values()) if (f.name().equalsIgnoreCase(name)) return f;
            return null;
        }

        /** EnumFacing.getFacingFromVector for a horizontal vector. */
        public static Facing fromVector(double x, double z) {
            if (Math.abs(x) > Math.abs(z)) return x > 0 ? EAST : WEST;
            return z > 0 ? SOUTH : NORTH;
        }
    }

    /** Integer block position (1.12 BlockPos). */
    public static final class Pos {
        public final int x, y, z;

        public Pos(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Pos offset(Facing f) {
            return new Pos(x + f.x, y, z + f.z);
        }

        public double distanceSq(double px, double py, double pz) {
            double dx = x - px, dy = y - py, dz = z - pz;
            return dx * dx + dy * dy + dz * dz;
        }

        public double distanceSqToCenter(double px, double py, double pz) {
            double dx = x + 0.5D - px, dy = y + 0.5D - py, dz = z + 0.5D - pz;
            return dx * dx + dy * dy + dz * dz;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Pos && ((Pos) o).x == x && ((Pos) o).y == y && ((Pos) o).z == z;
        }

        @Override
        public int hashCode() {
            return (x * 31 + y) * 31 + z;
        }
    }

    protected Facing hideoutEntrance = null;
    protected Pos hideout = null;
    protected boolean isAiHiding = false;
    private float prevRollAnimationInAirWeight = 0.0F;
    private float prevRollAnimation = 0.0F;
    private float prevRollAnimationWeight = 0.0F;
    private float rollAnimationInAirWeight = 0.0F;
    private float rollAnimationSpeed = 0.0F;
    private float rollAnimation = 0.0F;
    private float rollAnimationWeight = 0.0F;
    protected boolean rollSoundPlayed = false;
    protected double rollingSpeed = 0.0D;
    protected int rollingTicks = 0;
    protected int rollingAccelerationTime = 0;
    protected int rollingDecelerationTime = 0;
    protected int rollingDuration = 0;
    protected double[] rollingDir = null;
    protected long stalactitesSeed = 0L;
    protected int numStalactites = 0;
    protected int[] stalactiteHeights;
    /** Client: built stalactite meshes (wod.blbackport.client.model.SpikeRenderer), created by the model. */
    public List<Object> stalactites;

    public EntityBoulderSprite(World world) {
        super(world);
        this.experienceValue = 10; // experienceValue
        this.setSize(0.9F, 1.2F);
        this.setStalactitesSeed(world.rand.nextLong());

        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, false) {
            @Override
            protected double getTargetDistance() { // getTargetDistance
                return 12.0D;
            }
        });
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true) {
            @Override
            public void startExecuting() {
                if (EntityBoulderSprite.this.getAttackTarget() != EntityBoulderSprite.this.getAITarget()) { // attack != revenge target
                    EntityBoulderSprite.this.setHideout(null);
                }
                super.startExecuting();
            }
        });
        this.tasks.addTask(0, new AIRollTowardsTargetFromHideout(this, 8, 1.2D));
        this.tasks.addTask(1, new AIMoveToHideout(this, 1.5D));
        this.tasks.addTask(2, new AIHide(this, 0.8D));
        this.tasks.addTask(3, new AIFindRandomHideoutFlee(this, 8));
        this.tasks.addTask(4, new AIRollTowardsTarget(this));
        // 1.12 EntityAIAttackMelee(this, 1.0, true): default reach = (width * 2)^2 + target width
        this.tasks.addTask(5, new EntityAIAttackMeleeBL(this, 1.0D, true, 0.9D * 2.0D * 0.9D * 2.0D) {
            @Override
            public boolean shouldExecute() {
                return !EntityBoulderSprite.this.isHiddenOrInWall() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return !EntityBoulderSprite.this.isHiddenOrInWall() && super.continueExecuting();
            }
        });
        this.tasks.addTask(6, new EntityAIWander(this, 0.9D));
        this.tasks.addTask(7, new AIFindRandomHideout(this, 8, 10));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(ROLL_SPEED, Float.valueOf(0.0F));
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.2D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(28.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(4.0D);
    }

    protected void setStalactitesSeed(long seed) {
        this.stalactitesSeed = seed;
        Random rng = new Random();
        rng.setSeed(seed);
        this.numStalactites = rng.nextInt(2) == 0 ? 2 + rng.nextInt(5) : 0;
        this.stalactiteHeights = new int[this.numStalactites];
        for (int i = 0; i < this.numStalactites; ++i) this.stalactiteHeights[i] = 1 + rng.nextInt(3);
        this.stalactites = null;
    }

    public long getStalactitesSeed() {
        return this.stalactitesSeed;
    }

    public int getNumStalactites() {
        return this.numStalactites;
    }

    public int[] getStalactiteHeights() {
        return this.stalactiteHeights;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(this.stalactitesSeed);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        this.setStalactitesSeed(buffer.readLong());
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        if (this.hideout != null) {
            nbt.setInteger("hideoutX", this.hideout.x);
            nbt.setInteger("hideoutY", this.hideout.y);
            nbt.setInteger("hideoutZ", this.hideout.z);
        }
        if (this.hideoutEntrance != null) nbt.setString("hideoutEntrance", this.hideoutEntrance.name().toLowerCase());
        nbt.setDouble("rollingSpeed", this.rollingSpeed);
        nbt.setInteger("rollingTicks", this.rollingTicks);
        nbt.setInteger("rollingAccelerationTime", this.rollingAccelerationTime);
        nbt.setInteger("rollingDecelerationTime", this.rollingDecelerationTime);
        nbt.setInteger("rollingDuration", this.rollingDuration);
        if (this.rollingDir != null) {
            nbt.setDouble("rollingDirX", this.rollingDir[0]);
            nbt.setDouble("rollingDirY", this.rollingDir[1]);
            nbt.setDouble("rollingDirZ", this.rollingDir[2]);
        }
        nbt.setLong("stalactitesSeed", this.stalactitesSeed);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        if (nbt.hasKey("hideoutX", 3)) {
            this.hideout = new Pos(nbt.getInteger("hideoutX"), nbt.getInteger("hideoutY"), nbt.getInteger("hideoutZ"));
        }
        if (nbt.hasKey("hideoutEntrance", 8)) this.hideoutEntrance = Facing.byName(nbt.getString("hideoutEntrance"));
        this.rollingSpeed = nbt.getDouble("rollingSpeed");
        this.rollingTicks = nbt.getInteger("rollingTicks");
        this.rollingAccelerationTime = nbt.getInteger("rollingAccelerationTime");
        this.rollingDecelerationTime = nbt.getInteger("rollingDecelerationTime");
        this.rollingDuration = nbt.getInteger("rollingDuration");
        if (nbt.hasKey("rollingDirX", 6) && nbt.hasKey("rollingDirY", 6) && nbt.hasKey("rollingDirZ", 6)) {
            this.rollingDir = new double[] {nbt.getDouble("rollingDirX"), nbt.getDouble("rollingDirY"), nbt.getDouble("rollingDirZ")};
        }
        this.setStalactitesSeed(nbt.getLong("stalactitesSeed"));
    }

    @Override
    protected String getLivingSound() {
        return !this.isHiddenOrInWall() ? SOUND_LIVING : null;
    }

    @Override
    protected String getHurtSound() {
        return SOUND_HURT;
    }

    @Override
    protected String getDeathSound() {
        return SOUND_DEATH;
    }

    protected void playRollSound() {
        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, SOUND_ROLL,
                this.getSoundVolume(), this.getSoundPitch()); // playSoundEffect, getSoundVolume, getSoundPitch
    }

    /** 1.12 playStepSound: stone steps, quieter and with gravel while rolling; slower steps when hidden. */
    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        float distanceWalked;
        if (!this.isRolling()) {
            distanceWalked = this.distanceWalkedOnStepModified + (this.isHiddenOrInWall() ? 0.9F : 0.5F);
            this.playSound("step.stone", 0.6F, 1.0F); // block.stone.hit
        } else {
            distanceWalked = this.distanceWalkedOnStepModified + 0.7F;
            this.playSound("step.stone", 0.35F, 1.0F);
            this.playSound("dig.gravel", 0.08F, 1.0F); // block.gravel.break
        }
        this.distanceWalkedOnStepModified = distanceWalked; // distanceWalkedOnStepModified
        this.worldObj.setEntityState(this, EVENT_STEP); // setEntityState
    }

    private int blockX() { return MathHelper.floor_double(this.posX); }

    private int blockY() { return MathHelper.floor_double(this.posY + 0.5D); } // 1.12 Entity.getPosition

    private int blockZ() { return MathHelper.floor_double(this.posZ); }

    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        if (id == EVENT_STEP && this.isHiddenOrInWall()) {
            int x = blockX(), y = blockY(), z = blockZ();
            Block block = this.worldObj.getBlock(x, y, z);
            if (!block.isAir(this.worldObj, x, y, z)) {
                String particle = "blockdust_" + Block.getIdFromBlock(block) + "_" + this.worldObj.getBlockMetadata(x, y, z);
                for (int i = 0; i < 24; ++i) {
                    double dx = this.rand.nextDouble() - 0.5D;
                    double dy = this.rand.nextDouble();
                    double dz = this.rand.nextDouble() - 0.5D;
                    this.worldObj.spawnParticle(particle, this.posX + this.motionX + dx, this.posY + this.motionY + dy,
                            this.posZ + this.motionZ + dz, dx * 0.2D, dy * 0.2D, dz * 0.2D);
                }
            }
        }
    }

    /** 1.12 loot table boulder_sprite without the stalactite pools. */
    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems
        if (this.rand.nextInt(2) == 0) this.entityDropItem(new ItemStack(BLItemRegistry.angryPebble), 0.0F);
        Block[] ores = {BLBlockRegistry.betweenstone, BLBlockRegistry.sulfurOre, BLBlockRegistry.boneOre, BLBlockRegistry.syrmoriteOre,
                BLBlockRegistry.octineOre, BLBlockRegistry.scabystOre, BLBlockRegistry.valoniteOre};
        int[] weights = {14, 12, 12, 10, 7, 4, 2};
        int total = 0;
        for (int w : weights) total += w;
        int rolls = 1 + this.rand.nextInt(2);
        for (int r = 0; r < rolls; r++) {
            int pick = this.rand.nextInt(total);
            for (int i = 0; i < ores.length; i++) {
                pick -= weights[i];
                if (pick < 0) {
                    this.entityDropItem(new ItemStack(Item.getItemFromBlock(ores[i])), 0.0F); // getItemFromBlock
                    break;
                }
            }
        }
    }

    @Override
    public void knockBack(Entity entity, float strength, double xRatio, double zRatio) { // knockBack: immune
    }

    /** 1.12 getBrightnessForRender: inside a wall the brightest light around the visible part is used. */
    @SideOnly(Side.CLIENT)
    @Override
    public int getBrightnessForRender(float partialTicks) {
        if (this.isEntityInsideOpaqueBlock()) { // isEntityInsideOpaqueBlock
            AxisAlignedBB bb = this.boundingBox.expand(0.1D, 0.1D, 0.1D);
            int x0 = MathHelper.floor_double(bb.minX), x1 = MathHelper.floor_double(bb.maxX);
            int y0 = MathHelper.floor_double(this.posY + this.getEyeHeight()), y1 = MathHelper.floor_double(bb.maxY);
            int z0 = MathHelper.floor_double(bb.minZ), z1 = MathHelper.floor_double(bb.maxZ);
            int brightestBlock = 0, brightestSky = 0;
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
                int b = this.worldObj.blockExists(x, y, z) ? this.worldObj.getLightBrightnessForSkyBlocks(x, y, z, 0) : 0;
                brightestBlock = Math.max(brightestBlock, b >> 4 & 255);
                brightestSky = Math.max(brightestSky, b >> 20 & 255);
            }
            return brightestSky << 20 | brightestBlock << 4;
        }
        return super.getBrightnessForRender(partialTicks);
    }

    @Override
    public AxisAlignedBB getBoundingBox() { // getBoundingBox: others can stand on it unless it rolls or hides
        return !this.isRolling() && !this.isHiddenOrInWall() ? this.boundingBox : null;
    }

    @Override
    public AxisAlignedBB getCollisionBox(Entity entity) { // getCollisionBox
        return !this.isRolling() && !this.isHiddenOrInWall() ? this.boundingBox : null;
    }

    /**
     * 1.12 getCustomCollisionBoxes predicate: while hidden, hideout blocks at or above floor (floor of the queried
     * box + 1) do not collide; the block under the sprite and other blocks do.
     */
    protected boolean isBlockColliding(AxisAlignedBB query, int x, int y, int z) {
        int floor = MathHelper.floor_double(query.minY) + 1;
        return !this.isHiddenOrInWall() || y < floor || !this.isValidHideoutBlock(x, y, z);
    }

    @Override
    public void moveEntity(double dx, double dy, double dz) { // moveEntity
        if (this.isHiddenOrInWall() && !this.noClip) {
            this.moveHidden(dx, dy, dz);
        } else {
            super.moveEntity(dx, dy, dz);
        }
    }

    /** moveEntity with the 1.12 collision predicate (no step-up, no sneaking edge check: the sprite is in a wall). */
    protected void moveHidden(double dx, double dy, double dz) {
        double ox = dx, oy = dy, oz = dz;
        AxisAlignedBB bb = this.boundingBox;
        List<AxisAlignedBB> boxes = this.getCollisionBoxes(bb.addCoord(dx, dy, dz)); // addCoord
        for (AxisAlignedBB b : boxes) dy = b.calculateYOffset(bb, dy); // calculateYOffset
        bb.offset(0.0D, dy, 0.0D); // offset
        for (AxisAlignedBB b : boxes) dx = b.calculateXOffset(bb, dx);
        bb.offset(dx, 0.0D, 0.0D);
        for (AxisAlignedBB b : boxes) dz = b.calculateZOffset(bb, dz);
        bb.offset(0.0D, 0.0D, dz);
        this.posX = (bb.minX + bb.maxX) / 2.0D;
        this.posY = bb.minY + this.yOffset - this.ySize; // + yOffset - ySize
        this.posZ = (bb.minZ + bb.maxZ) / 2.0D;
        this.isCollidedHorizontally = ox != dx || oz != dz; // isCollidedHorizontally
        this.isCollidedVertically = oy != dy; // isCollidedVertically
        this.onGround = oy != dy && oy < 0.0D; // onGround
        this.isCollided = this.isCollidedHorizontally || this.isCollidedVertically; // isCollided
        this.updateFallState(dy, this.onGround); // updateFallState
        if (ox != dx) this.motionX = 0.0D;
        if (oy != dy) this.motionY = 0.0D;
        if (oz != dz) this.motionZ = 0.0D;
        double moved = Math.sqrt((this.posX - this.prevPosX) * (this.posX - this.prevPosX)
                + (this.posZ - this.prevPosZ) * (this.posZ - this.prevPosZ));
        this.distanceWalkedOnStepModified += (float) moved * 0.6F;
        if (this.distanceWalkedOnStepModified > this.nextStepDistanceHidden) {
            this.nextStepDistanceHidden = (int) this.distanceWalkedOnStepModified + 1;
            int x = blockX(), y = MathHelper.floor_double(this.posY - 0.2D), z = blockZ();
            this.func_145780_a(x, y, z, this.worldObj.getBlock(x, y, z));
        }
    }

    private int nextStepDistanceHidden = 1;

    /** World.getCollidingBoundingBoxes with isBlockColliding applied to blocks. */
    protected List<AxisAlignedBB> getCollisionBoxes(AxisAlignedBB query) {
        List<AxisAlignedBB> list = new ArrayList<AxisAlignedBB>();
        World w = this.worldObj;
        int x0 = MathHelper.floor_double(query.minX), x1 = MathHelper.floor_double(query.maxX + 1.0D);
        int y0 = MathHelper.floor_double(query.minY), y1 = MathHelper.floor_double(query.maxY + 1.0D);
        int z0 = MathHelper.floor_double(query.minZ), z1 = MathHelper.floor_double(query.maxZ + 1.0D);
        for (int x = x0; x < x1; ++x) {
            for (int z = z0; z < z1; ++z) {
                if (!w.blockExists(x, 64, z)) continue; // blockExists
                for (int y = y0 - 1; y < y1; ++y) {
                    if (!this.isBlockColliding(query, x, y, z)) continue;
                    w.getBlock(x, y, z).addCollisionBoxesToList(w, x, y, z, query, list, this); // addCollisionBoxesToList
                }
            }
        }
        List others = w.getEntitiesWithinAABBExcludingEntity(this, query.expand(0.25D, 0.25D, 0.25D));
        for (Object o : others) {
            Entity e = (Entity) o;
            AxisAlignedBB b = e.getBoundingBox();
            if (b != null && b.intersectsWith(query)) list.add(b);
            b = this.getCollisionBox(e);
            if (b != null && b.intersectsWith(query)) list.add(b);
        }
        return list;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) { // attackEntityFrom
        if (source == DamageSource.inWall) return false; // inWall: 1.12 isEntityInvulnerable
        Entity attacker = source.getSourceOfDamage();
        if (attacker instanceof EntityLivingBase) {
            ItemStack item = ((EntityLivingBase) attacker).getHeldItem(); // getHeldItem
            if (item != null && (item.getItem() instanceof ItemPickaxe || item.getItem().getToolClasses(item).contains("pickaxe"))) {
                amount *= 3.0F;
            }
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityAsMob(Entity entity) { // attackEntityAsMob
        return !this.isHiddenOrInWall() && super.attackEntityAsMob(entity);
    }

    @Override
    public void onUpdate() { // onUpdate
        double prevMotionX = this.motionX;
        double prevMotionZ = this.motionZ;
        this.setSize(this.width, this.isEntityInsideOpaqueBlock() ? 0.95F : 1.2F);
        this.stepHeight = this.isRolling() ? 1.1F : 0.6F;
        super.onUpdate();

        if (!this.worldObj.isRemote) {
            if (this.getHideout() != null && !this.isValidHideoutBlock(this.getHideout())) this.setHideout(null);

            if (this.getAIMoveSpeed() > 0.3F && this.moveForward != 0.0F) { // getAIMoveSpeed, moveForward
                this.dataWatcher.updateObject(ROLL_SPEED, Float.valueOf(0.05F + (this.getAIMoveSpeed() - 0.3F) / 3.0F));
                if (!this.rollSoundPlayed) this.playRollSound();
                this.rollSoundPlayed = true;
            } else {
                this.dataWatcher.updateObject(ROLL_SPEED, Float.valueOf(0.0F));
                this.rollSoundPlayed = false;
            }

            IAttributeInstance attack = this.getEntityAttribute(SharedMonsterAttributes.attackDamage);
            AttributeModifier old = attack.getModifier(ROLLING_ATTACK_MODIFIER_ATTRIBUTE_UUID);
            if (old != null) attack.removeModifier(old);
            if (this.isRolling()) {
                if (this.isCollidedHorizontally) {
                    boolean onGround = this.onGround;
                    double mx = this.motionX, my = this.motionY, mz = this.motionZ;
                    double px = this.posX, py = this.posY, pz = this.posZ;
                    double cmx = MathHelper.clamp_double(prevMotionX, -4.0D, 4.0D);
                    double cmz = MathHelper.clamp_double(prevMotionZ, -4.0D, 4.0D);
                    this.moveEntity(cmx, 0.0D, 0.0D);
                    boolean cx = Math.abs(this.posX - px) < Math.abs(cmx) / 2.0D;
                    this.onGround = onGround;
                    this.motionX = mx;
                    this.motionY = my;
                    this.motionZ = mz;
                    this.setPosition(px, py, pz); // setPosition
                    this.moveEntity(0.0D, 0.0D, cmz);
                    boolean cz = Math.abs(this.posZ - pz) < Math.abs(cmz) / 2.0D;
                    this.onGround = onGround;
                    this.motionX = mx;
                    this.motionY = my;
                    this.motionZ = mz;
                    this.setPosition(px, py, pz);
                    this.onRollIntoWall(cx, cz, cmx, cmz);
                }

                double speed = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
                attack.applyModifier(new AttributeModifier(ROLLING_ATTACK_MODIFIER_ATTRIBUTE_UUID, "Rolling attack modifier", Math.min(speed * 20.0D, 10.0D), 0));
                double dirX = 0, dirZ = 0;
                if (speed > 1.0E-4D) {
                    dirX = this.motionX / speed;
                    dirZ = this.motionZ / speed;
                }
                List list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.boundingBox.expand(0.35D, 0.0D, 0.35D));
                for (Object o : list) {
                    Entity e = (Entity) o;
                    if (!e.canBePushed() || e.hurtResistantTime > 0) continue; // canBePushed (1.12 team collision predicate), hurtResistantTime
                    double dot = dirX * (e.posX - this.posX) + dirZ * (e.posZ - this.posZ);
                    if (dot >= -0.5D && dot <= Math.sqrt(this.width * this.width) * 0.5D && this.attackEntityAsMob(e)
                            && e instanceof EntityLivingBase) {
                        ((EntityLivingBase) e).knockBack(this, (float) speed * 3.0F, -this.motionX, -this.motionZ);
                    }
                }
            }

            if (this.rollingTicks > 0 && this.rollingDir != null) {
                double moveSpeed;
                if (this.rollingDuration - this.rollingTicks < this.rollingAccelerationTime) {
                    moveSpeed = 0.5D + (this.rollingSpeed - 0.5D) / this.rollingAccelerationTime * (this.rollingDuration - this.rollingTicks);
                } else if (this.rollingTicks < this.rollingDecelerationTime) {
                    moveSpeed = 0.5D + (this.rollingSpeed - 0.5D) / this.rollingDecelerationTime * this.rollingTicks;
                } else {
                    moveSpeed = this.rollingSpeed;
                }
                this.getMoveHelper().setMoveTo(this.posX + this.rollingDir[0], this.posY, this.posZ + this.rollingDir[2], moveSpeed);
                --this.rollingTicks;
            }
        } else {
            if (this.isEntityAlive() && this.isRolling()) this.setRollSpeed(this.dataWatcher.getWatchableObjectFloat(ROLL_SPEED));
            this.updateRollAnimationState();
            if (this.onGround) {
                double threshold = 0.75D;
                if (this.prevRollAnimation % 1.0F < threshold && this.rollAnimation % 1.0F >= threshold) {
                    int x = blockX(), y = blockY() - 1, z = blockZ();
                    Block below = this.worldObj.getBlock(x, y, z);
                    if (!below.isAir(this.worldObj, x, y, z)) {
                        String belowParticle = "blockdust_" + Block.getIdFromBlock(below) + "_" + this.worldObj.getBlockMetadata(x, y, z);
                        String stoneParticle = "blockdust_" + Block.getIdFromBlock(BLBlockRegistry.betweenstone) + "_0";
                        for (int i = 0; i < 28; ++i) {
                            double dx = this.rand.nextDouble() - 0.5D, dz = this.rand.nextDouble() - 0.5D;
                            this.worldObj.spawnParticle(belowParticle, this.posX + this.motionX + dx, this.posY - 0.2D,
                                    this.posZ + this.motionZ + dz, dx * 0.3D, 0.3D, dz * 0.3D);
                        }
                        for (int i = 0; i < 12; ++i) {
                            double dx = this.rand.nextDouble() - 0.5D, dz = this.rand.nextDouble() - 0.5D;
                            this.worldObj.spawnParticle(stoneParticle, this.posX + this.motionX + dx, this.posY - 0.2D,
                                    this.posZ + this.motionZ + dz, dx * 0.3D, 0.3D, dz * 0.3D);
                        }
                    }
                }
            }
        }
    }

    protected void onRollIntoWall(boolean cx, boolean cz, double mx, double mz) {
        if (this.onGround) {
            if (this.motionY <= 3.0D) {
                this.motionY += Math.min(Math.sqrt(mx * mx + mz * mz) * 3.0D, 0.699999988079071D);
                this.velocityChanged = true; // velocityChanged
            }
            if (cx && Math.abs(this.motionX) <= 3.0D) {
                this.motionX -= mx * 4.0D;
                this.velocityChanged = true;
            }
            if (cz && Math.abs(this.motionZ) <= 3.0D) {
                this.motionZ -= mz * 4.0D;
                this.velocityChanged = true;
            }
            if (cx) this.bumpWall(Facing.fromVector(mx, 0.0D));
            if (cz) this.bumpWall(Facing.fromVector(0.0D, mz));
        }
        this.stopRolling();
    }

    /** Breaks soft blocks (hardness 0..2.5) in a 3x2 area in front, randomly, if mobGriefing is on. */
    protected void bumpWall(Facing dir) {
        World w = this.worldObj;
        if (!w.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        int bx = blockX() + dir.x, by = blockY(), bz = blockZ() + dir.z;
        for (int so = -1; so <= 1; ++so) {
            for (int yo = 0; yo <= 1; ++yo) {
                int x = bx + (dir.x == 0 ? so : 0), y = by + yo, z = bz + (dir.z == 0 ? so : 0);
                if (!w.isAirBlock(x - dir.x, y, z - dir.z)) continue; // isAirBlock behind
                Block block = w.getBlock(x, y, z);
                float hardness = block.getBlockHardness(w, x, y, z); // getBlockHardness
                if (!block.isAir(w, x, y, z) && hardness >= 0.0F && hardness <= 2.5F && this.rand.nextInt(yo + so + 2) == 0
                        && block.canEntityDestroy(w, x, y, z, this)) {
                    w.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(block) + (w.getBlockMetadata(x, y, z) << 12)); // playAuxSFX
                    w.setBlockToAir(x, y, z); // setBlockToAir
                }
            }
        }
    }

    public void startRolling(int duration, int accelerationTime, int decelerationTime, double[] dir, double speed) {
        this.rollingTicks = duration;
        this.rollingAccelerationTime = accelerationTime;
        this.rollingDecelerationTime = decelerationTime;
        this.rollingDuration = duration;
        this.rollingDir = dir;
        this.rollingSpeed = speed + 1.5D;
    }

    public int getRollingTicks() {
        return this.rollingTicks;
    }

    public void stopRolling() {
        this.rollingTicks = Math.min(this.rollingDecelerationTime, this.rollingTicks);
    }

    public boolean isRolling() {
        return this.dataWatcher.getWatchableObjectFloat(ROLL_SPEED) > 0.04F;
    }

    public void setRollSpeed(float speed) {
        this.rollAnimationSpeed = speed;
    }

    protected void updateRollAnimationState() {
        this.prevRollAnimationInAirWeight = this.rollAnimationInAirWeight;
        this.prevRollAnimation = this.rollAnimation;
        this.prevRollAnimationWeight = this.rollAnimationWeight;
        if (this.rollAnimationSpeed > 0.0F) {
            if (!this.onGround) {
                this.rollAnimationInAirWeight = Math.min(1.0F, this.rollAnimationInAirWeight + 0.2F);
            } else {
                this.rollAnimationInAirWeight = Math.max(0.0F, this.rollAnimationInAirWeight - 0.2F);
            }
            if (this.rollAnimationSpeed < 0.04F) {
                double p = this.rollAnimation % 1.0F;
                double incr = Math.pow((1.0F - this.rollAnimation % 1.0F) * this.rollAnimationSpeed, 0.65D);
                this.rollAnimation = (float) (this.rollAnimation + incr);
                this.rollAnimationWeight = (float) Math.max(0.0D, this.rollAnimationWeight - incr / (1.0F - this.rollAnimation % 1.0F) / 4.0D);
                if (this.rollAnimation % 1.0F < p) {
                    this.prevRollAnimation = this.rollAnimation = 0.0F;
                    this.prevRollAnimationWeight = this.rollAnimationWeight = 0.0F;
                    this.rollAnimationSpeed = 0.0F;
                    this.rollAnimationInAirWeight = 0.0F;
                }
            } else {
                this.rollAnimation += this.rollAnimationSpeed;
                this.rollAnimationWeight = Math.min(1.0F, this.rollAnimationWeight + 0.1F);
                this.rollAnimationSpeed *= 0.5F;
            }
        }
    }

    public float getRollAnimation(float partialTicks) {
        return this.prevRollAnimation + (this.rollAnimation - this.prevRollAnimation) * partialTicks;
    }

    public float getRollAnimationWeight(float partialTicks) {
        return this.prevRollAnimationWeight + (this.rollAnimationWeight - this.prevRollAnimationWeight) * partialTicks;
    }

    public float getRollAnimationInAirWeight(float partialTicks) {
        return this.prevRollAnimationInAirWeight + (this.rollAnimationInAirWeight - this.prevRollAnimationInAirWeight) * partialTicks;
    }

    public boolean isHiddenOrInWall() {
        return this.isAiHiding || this.isEntityInsideOpaqueBlock();
    }

    public void setHideout(Pos pos) {
        this.hideout = pos;
    }

    public Pos getHideout() {
        return this.hideout;
    }

    public void setHideoutEntrance(Facing entrance) {
        this.hideoutEntrance = entrance;
    }

    protected Facing getHideoutEntrance() {
        return this.hideoutEntrance;
    }

    protected boolean isValidHideoutBlock(Pos pos) {
        return this.isValidHideoutBlock(pos.x, pos.y, pos.z);
    }

    /** 1.12 SurfaceType.UNDERGROUND: betweenstone, pitstone, limestone and the Betweenlands ores. */
    protected boolean isValidHideoutBlock(int x, int y, int z) {
        Block b = this.worldObj.getBlock(x, y, z);
        return b == BLBlockRegistry.betweenstone || b == BLBlockRegistry.pitstone || b == BLBlockRegistry.limestone
                || b == BLBlockRegistry.octineOre || b == BLBlockRegistry.scabystOre || b == BLBlockRegistry.boneOre
                || b == BLBlockRegistry.sulfurOre || b == BLBlockRegistry.syrmoriteOre || b == BLBlockRegistry.valoniteOre;
    }

    /** 1.12 PathNodeType OPEN or WALKABLE: no collision box, no liquid. */
    protected boolean isOpenNode(int x, int y, int z) {
        Block b = this.worldObj.getBlock(x, y, z);
        return b.getCollisionBoundingBoxFromPool(this.worldObj, x, y, z) == null && !b.getMaterial().isLiquid(); // getCollisionBoundingBoxFromPool, isLiquid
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

    @Override
    public String pageName() {
        return null;
    }

    // ---- AI ----

    public static class AIFindRandomHideout extends EntityAIBase {
        protected final EntityBoulderSprite entity;
        protected int chance;
        protected int range;

        public AIFindRandomHideout(EntityBoulderSprite entity, int range, int chance) {
            this.entity = entity;
            this.range = range;
            this.chance = chance;
            this.setMutexBits(19);
        }

        @Override
        public boolean shouldExecute() {
            return this.entity.isEntityAlive() && this.entity.onGround && this.entity.getRNG().nextInt(this.chance) == 0;
        }

        @Override
        public void startExecuting() {
            Random rand = this.entity.getRNG();
            World w = this.entity.worldObj;
            for (int i = 0; i < 32; ++i) {
                int x = MathHelper.floor_double(this.entity.posX + rand.nextInt(this.range * 2) - this.range);
                int y = MathHelper.floor_double(this.entity.posY);
                int z = MathHelper.floor_double(this.entity.posZ + rand.nextInt(this.range * 2) - this.range);
                if (this.entity.isValidHideoutBlock(x, y, z) && (!w.isAirBlock(x, y + 1, z) || rand.nextInt(10) == 0)) {
                    boolean hasPotentialEntrance = false;
                    for (Facing f : Facing.values()) {
                        if (w.isAirBlock(x + f.x, y, z + f.z)) {
                            hasPotentialEntrance = true;
                            break;
                        }
                    }
                    if (hasPotentialEntrance) {
                        this.entity.setHideout(new Pos(x, y, z));
                        this.entity.setHideoutEntrance(null);
                        break;
                    }
                }
            }
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }
    }

    public static class AIFindRandomHideoutFlee extends AIFindRandomHideout {
        public AIFindRandomHideoutFlee(EntityBoulderSprite entity, int range) {
            super(entity, range, 2);
            this.setMutexBits(16);
        }

        @Override
        public boolean shouldExecute() {
            return this.entity.isEntityAlive() && this.entity.getHealth() <= this.entity.getMaxHealth() / 3.0F
                    && this.entity.getRNG().nextInt(this.chance) == 0;
        }
    }

    public static class AIHide extends EntityAIBase {
        protected final EntityBoulderSprite entity;
        protected double speed;
        protected Pos hideout;
        protected Facing entrance;

        public AIHide(EntityBoulderSprite entity, double speed) {
            this.entity = entity;
            this.speed = speed;
            this.setMutexBits(19);
        }

        @Override
        public boolean shouldExecute() {
            EntityBoulderSprite e = this.entity;
            if (e.isEntityAlive() && e.getHideout() != null && e.getHideoutEntrance() != null && e.isValidHideoutBlock(e.getHideout())) {
                Pos entrancePos = e.getHideout().offset(e.getHideoutEntrance());
                if (entrancePos.distanceSqToCenter(e.posX, e.posY, e.posZ) <= 0.33D) {
                    this.hideout = e.getHideout();
                    this.entrance = e.getHideoutEntrance();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void updateTask() {
            this.entity.isAiHiding = true;
            Pos hideoutPos = this.hideout.offset(this.entrance.opposite());
            double dstSq = hideoutPos.distanceSqToCenter(this.entity.posX, this.entity.posY, this.entity.posZ);
            if (dstSq >= 0.5D) {
                this.entity.getMoveHelper().setMoveTo(hideoutPos.x + 0.5D, hideoutPos.y, hideoutPos.z + 0.5D, this.speed);
            }
        }

        @Override
        public void resetTask() {
            this.entity.isAiHiding = false;
            this.entity.setHideout(null);
        }

        @Override
        public boolean continueExecuting() {
            return this.entity.isEntityAlive() && this.entity.getHideout() == this.hideout
                    && this.hideout.y >= MathHelper.floor_double(this.entity.posY) && this.entity.isValidHideoutBlock(this.hideout);
        }
    }

    /** Decoded from bytecode (fernflower could not decompile it). */
    public static class AIMoveToHideout extends EntityAIBase {
        protected final EntityBoulderSprite entity;
        protected double speed;
        protected List<Facing> potentialEntrances = new ArrayList<Facing>();
        protected Pos targetHideout;
        protected Facing targetEntrance;
        protected Pos target;
        protected PathEntity path;
        protected int delayCounter;
        protected int pathingFails;
        protected double approachSpeedFar;
        protected double approachSpeedNear;
        protected double lastFinalPositionDistSq;
        protected int stuckCounter;
        protected boolean finished;

        public AIMoveToHideout(EntityBoulderSprite entity, double speed) {
            this.entity = entity;
            this.speed = this.approachSpeedFar = this.approachSpeedNear = speed;
            this.setMutexBits(19);
        }

        /**
         * 1.12 PathNavigate.getPathToPos returns the current path when the target is the same, and the 1.12 PathFinder
         * returns null when the sprite already stands on the target (start node = end node). The 1.7.10 PathFinder
         * returns a one-point path there; then this task restarted forever at the entrance (it has a higher priority
         * than AIHide with the same mutex) and the sprite only stood and turned, never hiding.
         */
        private PathEntity pathTo(Pos p) {
            PathEntity current = this.entity.getNavigator().getPath(); // getPath
            if (current != null && !current.isFinished() && this.target != null && this.target.equals(p)) return current;
            PathEntity path = this.entity.getNavigator().getPathToXYZ(p.x, p.y, p.z); // getPathToXYZ
            if (path != null && path.getCurrentPathLength() <= 1) return null; // getCurrentPathLength: start == end
            return path;
        }

        @Override
        public boolean shouldExecute() {
            final EntityBoulderSprite e = this.entity;
            if (!e.isEntityAlive() || e.getHideout() == null || e.isHiddenOrInWall()) return false;
            Facing entrance;
            if (e.getHideoutEntrance() == null) {
                if (this.potentialEntrances.isEmpty()) {
                    for (Facing f : Facing.values()) {
                        Pos p = e.getHideout().offset(f);
                        if (e.isOpenNode(p.x, p.y, p.z)) this.potentialEntrances.add(f);
                    }
                    if (this.potentialEntrances.isEmpty()) return false;
                    final Pos h = e.getHideout();
                    Collections.sort(this.potentialEntrances, new Comparator<Facing>() {
                        @Override
                        public int compare(Facing a, Facing b) {
                            return Double.compare(h.offset(b).distanceSq(e.posX, e.posY, e.posZ),
                                    h.offset(a).distanceSq(e.posX, e.posY, e.posZ));
                        }
                    });
                }
                entrance = this.potentialEntrances.remove(this.potentialEntrances.size() - 1);
            } else {
                entrance = e.getHideoutEntrance();
            }
            Pos t = e.getHideout().offset(entrance);
            this.path = this.pathTo(t);
            if (this.path != null) {
                PathPoint end = this.path.getFinalPathPoint(); // getFinalPathPoint
                if (end != null && end.xCoord == t.x && end.yCoord == t.y && end.zCoord == t.z) {
                    e.setHideoutEntrance(entrance);
                    this.target = t;
                    this.targetEntrance = entrance;
                    this.targetHideout = e.getHideout();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.entity.getNavigator().setPath(this.path, this.speed); // setPath
            this.approachSpeedFar = this.approachSpeedNear = this.entity.getAIMoveSpeed();
        }

        @Override
        public void updateTask() {
            EntityBoulderSprite e = this.entity;
            double moveSpeedAttr = e.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
            if (this.delayCounter-- <= 0) {
                double d = e.getDistanceSq(this.target.x + 0.5D, this.target.y + 0.5D, this.target.z + 0.5D);
                this.delayCounter = 4 + e.getRNG().nextInt(7);
                if (d > 1024.0D) this.delayCounter += 10;
                else if (d > 256.0D) this.delayCounter += 5;
                // 1.12 tryMoveToXYZ: the cached current path is kept (same object), otherwise a new one is set
                PathEntity p = this.pathTo(this.target);
                boolean ok = p != null && (p == e.getNavigator().getPath() || e.getNavigator().setPath(p, this.speed));
                if (ok && p == this.path) e.getNavigator().setSpeed(this.speed); // tryMoveTo also resets the speed
                if (!ok) {
                    this.delayCounter += 15;
                    ++this.pathingFails;
                }
            }
            double distSq = e.getDistanceSq(this.target.x + 0.5D, this.target.y, this.target.z + 0.5D);
            if (e.getNavigator().noPath()) { // noPath
                if (this.path.isFinished()) { // isFinished
                    e.getMoveHelper().setMoveTo(this.target.x + 0.5D, this.target.y, this.target.z + 0.5D, this.approachSpeedNear / moveSpeedAttr);
                    e.getLookHelper().setLookPosition(this.target.x - this.targetEntrance.x + 0.5D, this.target.y + e.getEyeHeight(),
                            this.target.z - this.targetEntrance.z + 0.5D, 30.0F, 30.0F);
                    this.approachSpeedNear = this.approachSpeedNear * 0.9D + Math.min((distSq + 0.2D) / 4.0D, 0.1D) * 0.1D;
                    if (this.lastFinalPositionDistSq == 0.0D) {
                        this.lastFinalPositionDistSq = distSq;
                    } else if (distSq > this.lastFinalPositionDistSq - 0.05D) {
                        this.stuckCounter += e.getRNG().nextInt(3) + 1;
                    } else {
                        this.lastFinalPositionDistSq = distSq;
                    }
                    if (this.stuckCounter >= 80) this.finished = true;
                    if (e.getDistanceSq(this.target.x + 0.5D, this.target.y, this.target.z + 0.5D) < 0.015D && e.getAIMoveSpeed() <= 0.1D) {
                        this.finished = true;
                    }
                } else {
                    this.finished = true;
                }
            } else {
                float near = e.getAIMoveSpeed() * 5.0F * 5.0F;
                if (distSq <= near) {
                    double f = (near - distSq) / near * 0.33D;
                    this.approachSpeedNear = this.approachSpeedFar = this.approachSpeedFar * (1.0D - f) + Math.min(0.15D, this.speed / 4.0D) * f;
                    e.getNavigator().setSpeed(this.approachSpeedFar / moveSpeedAttr); // setSpeed
                } else {
                    this.approachSpeedNear = this.approachSpeedFar = e.getAIMoveSpeed();
                }
                if (e.getNavigator().getPath() != this.path) this.finished = true;
            }
        }

        @Override
        public void resetTask() {
            this.potentialEntrances.clear();
            this.path = null;
            this.entity.getNavigator().clearPathEntity();
            this.pathingFails = 0;
            this.finished = false;
            this.lastFinalPositionDistSq = 0.0D;
            this.target = null;
            this.targetEntrance = null;
            this.stuckCounter = 0;
        }

        @Override
        public boolean continueExecuting() {
            return this.entity.isEntityAlive() && this.entity.getHideout() != null && this.targetHideout != null
                    && this.targetHideout.equals(this.entity.getHideout()) && this.pathingFails < 3 && !this.finished;
        }
    }

    public static class AIRollTowardsTarget extends EntityAIBase {
        protected final EntityBoulderSprite entity;
        protected int cooldown = 18;
        protected double[] rollDir;

        public AIRollTowardsTarget(EntityBoulderSprite entity) {
            this.entity = entity;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (this.cooldown-- > 0) return false;
            EntityLivingBase t = this.entity.getAttackTarget();
            return this.entity.isEntityAlive() && t != null && this.entity.getRollingTicks() <= 0 && this.entity.onGround
                    && t.isEntityAlive() && this.entity.getEntitySenses().canSee(t); // getEntitySenses().canSee
        }

        @Override
        public void startExecuting() {
            EntityLivingBase t = this.entity.getAttackTarget();
            if (t != null) {
                this.rollDir = horizontalDir(this.entity, t);
                this.entity.startRolling(160, 35, 15, this.rollDir, 1.8D);
            }
        }

        @Override
        public void resetTask() {
            this.cooldown = 20 + this.entity.getRNG().nextInt(26);
        }

        @Override
        public boolean continueExecuting() {
            if (this.entity.getRollingTicks() > 0) {
                EntityLivingBase t = this.entity.getAttackTarget();
                if (t != null && overshoot(this.rollDir, this.entity, t) >= 2.0D) this.entity.stopRolling();
                return true;
            }
            return false;
        }
    }

    public static class AIRollTowardsTargetFromHideout extends EntityAIBase {
        protected final EntityBoulderSprite entity;
        protected double rollSpeed;
        protected int chance;
        protected double[] rollDir;
        protected boolean finished = false;

        public AIRollTowardsTargetFromHideout(EntityBoulderSprite entity, int chance, double rollSpeed) {
            this.entity = entity;
            this.rollSpeed = rollSpeed;
            this.chance = chance;
            this.setMutexBits(19);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.entity.getAttackTarget();
            return this.entity.isHiddenOrInWall() && this.entity.isEntityAlive() && t != null && t.isEntityAlive()
                    && Math.abs(this.entity.posY - t.posY) <= 3.0D && this.entity.getRNG().nextInt(this.chance) == 0;
        }

        @Override
        public void startExecuting() {
            this.finished = false;
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.entity.getAttackTarget();
            if (t != null) {
                if (this.entity.getRollingTicks() <= 0) {
                    if (!this.shouldExecute()) {
                        this.finished = true;
                    } else {
                        this.rollDir = horizontalDir(this.entity, t);
                        this.entity.startRolling(80, 10, 10, this.rollDir, this.rollSpeed);
                        this.entity.isAiHiding = false;
                        this.entity.setHideout(null);
                    }
                } else if (this.rollDir != null) {
                    if (overshoot(this.rollDir, this.entity, t) >= 2.0D) this.entity.stopRolling();
                } else {
                    this.entity.stopRolling();
                }
            } else {
                this.entity.stopRolling();
            }
        }

        @Override
        public boolean continueExecuting() {
            return !this.finished;
        }
    }

    static double[] horizontalDir(Entity from, Entity to) {
        double dx = to.posX - from.posX, dz = to.posZ - from.posZ;
        double len = Math.sqrt(dx * dx + dz * dz);
        return len < 1.0E-4D ? new double[] {0, 0, 0} : new double[] {dx / len, 0, dz / len};
    }

    /** rollDir . (entity - target): how far the sprite has rolled past the target. */
    static double overshoot(double[] dir, Entity e, Entity t) {
        return dir[0] * (e.posX - t.posX) + dir[2] * (e.posZ - t.posZ);
    }
}
