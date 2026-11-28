package wod.blbackport.entity.spirit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;

/**
 * Port of the 1.12 EntityWallFace + EntityMovingWallFace (1.12-dev source): a face that lives inside blocks (anchor =
 * lowest corner of its blockWidth x blockHeight x blockWidth cube of blocks) and peeks out of one side (facing, plus
 * facingUp for faces pointing up or down). Moving = sinking into the block (progress 0..0.5) and emerging at the new
 * anchor/facing (0.5..1). Look and move targets of 1.12's LookHelper/MoveHelper are kept here directly (lookAt,
 * setLookDirection, setMoveTo): 1.7.10's look/move helpers are not replaceable, and a wall face never walks.
 * Facings are ForgeDirection ordinals (same order as 1.12 EnumFacing: down, up, north, south, west, east).
 * DataWatcher 12..25 (EntityCreature leaves 12..31 free).
 */
public abstract class EntityWallFace extends EntityCreature implements IEntityBL {

    public static final int DOWN = 0, UP = 1, NORTH = 2, SOUTH = 3, WEST = 4, EAST = 5;
    public static final int[][] DIR = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    public static final int[] HORIZONTALS = {SOUTH, WEST, NORTH, EAST}; // 1.12 EnumFacing.HORIZONTALS order
    private static final int W_FACING = 12, W_FACING_UP = 13, W_ANCHOR_X = 14, W_ANCHOR_Y = 15, W_ANCHOR_Z = 16, W_MOVING = 17, W_MOVE_SPEED = 18,
            W_MOVE_FACING = 19, W_MOVE_FACING_UP = 20, W_MOVE_X = 21, W_MOVE_Y = 22, W_MOVE_Z = 23, W_MOVE_REASON = 24, W_ANCHORED = 25;

    public static final IAttribute BLOCK_TRACKING_SEARCH_RANGE = new RangedAttribute("bl.blockTrackingSearchRange", 8.0D, 0.0D, 32.0D).setDescription("Block Tracking Search Range");
    public static final IAttribute BLOCK_FIX_SEARCH_RANGE = new RangedAttribute("bl.blockFixSearchRange", 8.0D, 0.0D, 32.0D).setDescription("Block Fix Search Range");

    public static final int MOVE_POSITION = 0, MOVE_LOOK = 1, MOVE_POSITION_AND_LOOK = 2;
    public static final int CHECK_ANCHOR_BLOCKS = 1, CHECK_FACE_BLOCKS = 2, CHECK_ENTITIES = 4, CHECK_BLOCKS = 3, CHECK_ALL = 7;

    private int targetFacingTimeout = 40, targetAnchorTimeout = 40;
    private int targetFacing = -1, targetFacingUp = -1;
    private int[] targetAnchor;
    private int lookingMode = 0;
    private double lookX, lookY, lookZ;

    protected float lookMoveSpeedMultiplier = 1.0F;
    private float lastMoveProgress = 0, moveProgress = 0;
    protected float peek = 0.25F;

    public EntityWallFace(World world) {
        super(world);
        this.setSize(0.9F, 0.9F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_FACING, Byte.valueOf((byte) NORTH));
        this.dataWatcher.addObject(W_FACING_UP, Byte.valueOf((byte) UP));
        this.dataWatcher.addObject(W_ANCHOR_X, Integer.valueOf(0));
        this.dataWatcher.addObject(W_ANCHOR_Y, Integer.valueOf(0));
        this.dataWatcher.addObject(W_ANCHOR_Z, Integer.valueOf(0));
        this.dataWatcher.addObject(W_MOVING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_MOVE_SPEED, Float.valueOf(1.0F));
        this.dataWatcher.addObject(W_MOVE_FACING, Byte.valueOf((byte) NORTH));
        this.dataWatcher.addObject(W_MOVE_FACING_UP, Byte.valueOf((byte) UP));
        this.dataWatcher.addObject(W_MOVE_X, Integer.valueOf(0));
        this.dataWatcher.addObject(W_MOVE_Y, Integer.valueOf(0));
        this.dataWatcher.addObject(W_MOVE_Z, Integer.valueOf(0));
        this.dataWatcher.addObject(W_MOVE_REASON, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_ANCHORED, Byte.valueOf((byte) 1));
    }

    // -------------------------------------------------------------------------------------------- data

    private void setByte(int id, int v) { this.dataWatcher.updateObject(id, Byte.valueOf((byte) v)); }

    private void setInt(int id, int v) { this.dataWatcher.updateObject(id, Integer.valueOf(v)); }

    public int getFacing() { return this.dataWatcher.getWatchableObjectByte(W_FACING); }

    public int getFacingUp() { return this.dataWatcher.getWatchableObjectByte(W_FACING_UP); }

    public int[] getAnchor() {
        return new int[]{this.dataWatcher.getWatchableObjectInt(W_ANCHOR_X), this.dataWatcher.getWatchableObjectInt(W_ANCHOR_Y), this.dataWatcher.getWatchableObjectInt(W_ANCHOR_Z)};
    }

    private void setAnchorData(int[] a) {
        this.setInt(W_ANCHOR_X, a[0]);
        this.setInt(W_ANCHOR_Y, a[1]);
        this.setInt(W_ANCHOR_Z, a[2]);
    }

    public boolean isMoving() { return this.dataWatcher.getWatchableObjectByte(W_MOVING) != 0; }

    public boolean isAnchored() { return this.dataWatcher.getWatchableObjectByte(W_ANCHORED) != 0; }

    public void setAnchored(boolean b) { this.setByte(W_ANCHORED, b ? 1 : 0); }

    public int getMoveReason() { return this.dataWatcher.getWatchableObjectByte(W_MOVE_REASON); }

    @Override
    public void setAIMoveSpeed(float speed) { // setAIMoveSpeed
        this.dataWatcher.updateObject(W_MOVE_SPEED, Float.valueOf(speed));
    }

    @Override
    public float getAIMoveSpeed() { // getAIMoveSpeed
        float s = this.dataWatcher.getWatchableObjectFloat(W_MOVE_SPEED);
        if (this.isMoving() && this.getMoveReason() == MOVE_LOOK) return s * this.lookMoveSpeedMultiplier;
        return s;
    }

    // -------------------------------------------------------------------------------------------- facing helpers

    /** 1.12 EnumFacing.getHorizontalAngle: south 0, west 90, north 180, east 270. */
    public static float horizontalAngle(int f) {
        switch (f) {
            case SOUTH: return 0;
            case WEST: return 90;
            case NORTH: return 180;
            case EAST: return 270;
            default: return 0;
        }
    }

    public static int opposite(int f) { return f ^ 1; }

    /** 1.12 EnumFacing.getFacingFromVector. */
    public static int facingFromVector(double x, double y, double z) {
        int best = NORTH;
        double bestDot = -Double.MAX_VALUE;
        for (int f = 0; f < 6; f++) {
            double d = x * DIR[f][0] + y * DIR[f][1] + z * DIR[f][2];
            if (d > bestDot) {
                bestDot = d;
                best = f;
            }
        }
        return best;
    }

    public int[] getFacingForLookDir(double x, double y, double z) {
        int dir = facingFromVector(x, y, z);
        int up;
        if (dir == DOWN || dir == UP) {
            up = facingFromVector(x, 0, z);
            if (up == DOWN || up == UP) up = NORTH;
            if (dir == UP) up = opposite(up);
        } else {
            up = UP;
        }
        return new int[]{dir, up};
    }

    public int getBlockWidth() { return MathHelper.ceiling_float_int(this.width); }

    public int getBlockHeight() { return MathHelper.ceiling_float_int(this.height); }

    public float getPeek() { return this.peek; }

    public double[] getCenter() {
        int[] a = this.getAnchor();
        return new double[]{a[0] + this.getBlockWidth() / 2.0D, a[1] + this.getBlockHeight() / 2.0D, a[2] + this.getBlockWidth() / 2.0D};
    }

    private float halfProgress(float p) {
        return p < 0.5F ? (0.5F - p) / 0.5F : (p - 0.5F) / 0.5F;
    }

    public float getHalfMovementProgress(float pt) { return this.halfProgress(this.getMovementProgress(pt)); }

    public float getMovementProgress(float pt) {
        return MathHelper.clamp_float(this.lastMoveProgress + (this.moveProgress - this.lastMoveProgress) * pt, 0, 1);
    }

    public double[] getOffset(float movementProgress) {
        float len = this.halfProgress(movementProgress);
        int f = this.getFacing();
        boolean horizontal = f >= 2;
        double s = (this.getPeek() + (horizontal ? (this.getBlockWidth() - this.width) : (this.getBlockHeight() - this.height)) / 2.0D) * len;
        return new double[]{DIR[f][0] * s, DIR[f][1] * s, DIR[f][2] * s};
    }

    public double[] getFrontCenter() {
        int f = this.getFacing();
        double[] c = this.getCenter(), o = this.getOffset(this.getMovementProgress(1));
        return new double[]{c[0] + o[0] + DIR[f][0] * this.width / 2.0F, c[1] + o[1] + DIR[f][1] * this.height / 2.0F,
                c[2] + o[2] + DIR[f][2] * this.width / 2.0F};
    }

    // -------------------------------------------------------------------------------------------- vanilla overrides

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg
        int[] anchor = {MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)};
        int[] f = this.findRandomValidFacingAt(anchor);
        if (f == null) f = new int[]{NORTH, UP};
        this.setPositionToAnchor(anchor, f[0], f[1]);
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean getCanSpawnHere() { // getCanSpawnHere
        return this.findRandomValidFacingAt(new int[]{MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)}) != null;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage); // attackDamage
        this.getAttributeMap().registerAttribute(BLOCK_TRACKING_SEARCH_RANGE);
        this.getAttributeMap().registerAttribute(BLOCK_FIX_SEARCH_RANGE);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(48.0D); // followRange
    }

    @Override
    public String pageName() {
        return null;
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall) return false; // inWall
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) { // attackEntityAsMob
        return target.attackEntityFrom(DamageSource.causeMobDamage(this), (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public float getEyeHeight() { return this.height * 0.5F; }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        super.onLivingUpdate();
        if (!this.worldObj.isRemote && !this.isMovementBlocked()) this.updateLook();
    }

    @Override
    public void knockBack(Entity e, float strength, double x, double z) { // knockBack: none
    }

    @Override
    public boolean canBePushed() { return false; } // canBePushed

    @Override
    public AxisAlignedBB getBoundingBox() { return this.boundingBox; } // solid for others

    @Override
    protected boolean isMovementBlocked() { // isMovementBlocked
        return this.isMoving() || super.isMovementBlocked();
    }

    @Override
    public int getBrightnessForRender(float pt) { // getBrightnessForRender: light in front of the face
        if (!this.isAnchored()) return super.getBrightnessForRender(pt);
        int f = this.getFacing();
        int x = MathHelper.floor_double(this.posX) + DIR[f][0], z = MathHelper.floor_double(this.posZ) + DIR[f][2];
        int y = MathHelper.floor_double(this.posY + this.getEyeHeight()) + DIR[f][1];
        return this.worldObj.blockExists(x, y, z) ? this.worldObj.getLightBrightnessForSkyBlocks(x, y, z, 0) : 0;
    }

    @Override
    public EntityItem entityDropItem(ItemStack stack, float offsetY) { // entityDropItem: in front of the face
        if (stack == null || stack.stackSize == 0) return null;
        int f = this.getFacing();
        double[] fc = this.getFrontCenter();
        EntityItem item = new EntityItem(this.worldObj, fc[0] + DIR[f][0] * 0.25D, fc[1] + DIR[f][1] * 0.25D, fc[2] + DIR[f][2] * 0.25D, stack);
        item.delayBeforeCanPickup = 10; // delayBeforeCanPickup
        if (this.captureDrops) this.capturedDrops.add(item);
        else this.worldObj.spawnEntityInWorld(item);
        return item;
    }

    @Override
    public boolean canEntityBeSeen(Entity e) { // canEntityBeSeen: from the face front
        double[] fc = this.getFrontCenter();
        return this.worldObj.func_147447_a(Vec3.createVectorHelper(fc[0], fc[1], fc[2]), Vec3.createVectorHelper(e.posX, e.posY + e.getEyeHeight(), e.posZ), false, true, false) == null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("facing", this.getFacing());
        nbt.setInteger("facingUp", this.getFacingUp());
        nbt.setIntArray("anchor", this.getAnchor());
        nbt.setBoolean("anchored", this.isAnchored());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("facing")) this.setByte(W_FACING, nbt.getInteger("facing"));
        if (nbt.hasKey("facingUp")) this.setByte(W_FACING_UP, nbt.getInteger("facingUp"));
        int[] a = nbt.getIntArray("anchor");
        if (a.length == 3) this.setAnchorData(a);
        this.setAnchored(!nbt.hasKey("anchored") || nbt.getBoolean("anchored"));
    }

    @Override
    public void onUpdate() { // onUpdate
        boolean anchored = this.isAnchored();
        if (anchored) {
            this.fallDistance = 0;
            this.onGround = true;
            double px = this.posX, py = this.posY, pz = this.posZ;
            super.onUpdate();
            this.posX = this.prevPosX = this.lastTickPosX = px;
            this.posY = this.prevPosY = this.lastTickPosY = py;
            this.posZ = this.prevPosZ = this.lastTickPosZ = pz;
            this.motionX = this.motionY = this.motionZ = 0;
        } else {
            super.onUpdate();
        }
        this.updatePositioning(anchored);
        this.updateMovement();
        if (this.isMoving() && this.worldObj.isRemote && this.ticksExisted % 3 == 0) this.movementParticles();
    }

    private void movementParticles() {
        int f = this.getFacing();
        double px = this.posX + DIR[f][0] * this.width / 2, py = this.posY + this.height / 2 + DIR[f][1] * this.height / 2,
                pz = this.posZ + DIR[f][2] * this.width / 2;
        for (int i = 0; i < 24; i++) {
            double rx = (this.rand.nextDouble() - 0.5D) * this.width, ry = (this.rand.nextDouble() - 0.5D) * this.height,
                    rz = (this.rand.nextDouble() - 0.5D) * this.width;
            int bx = MathHelper.floor_double(px + rx), by = MathHelper.floor_double(py + ry), bz = MathHelper.floor_double(pz + rz);
            Block b = this.worldObj.getBlock(bx, by, bz);
            if (!b.isAir(this.worldObj, bx, by, bz)) {
                double mx = DIR[f][0] * 0.15F + (this.rand.nextDouble() - 0.5D) * 0.25F, my = DIR[f][1] * 0.15F + (this.rand.nextDouble() - 0.5D) * 0.25F,
                        mz = DIR[f][2] * 0.15F + (this.rand.nextDouble() - 0.5D) * 0.25F;
                this.worldObj.spawnParticle("blockdust_" + Block.getIdFromBlock(b) + "_" + this.worldObj.getBlockMetadata(bx, by, bz), px + rx, py + ry, pz + rz, mx, my, mz);
            }
        }
    }

    @Override
    public void moveEntity(double x, double y, double z) { // moveEntity
        if (this.isAnchored()) {
            this.isCollidedHorizontally = this.isCollidedVertically = this.isCollided = true; // isCollidedHorizontally/Vertically/isCollided
        } else {
            super.moveEntity(x, y, z);
        }
    }

    @Override
    public void moveFlying(float strafe, float forward, float friction) { // moveFlying
        if (!this.isAnchored()) super.moveFlying(strafe, forward, friction);
    }

    @Override
    protected boolean canTriggerWalking() { return false; } // canTriggerWalking

    @Override
    protected void fall(float distance) { } // fall

    @Override
    protected void updateFallState(double y, boolean onGround) { this.fallDistance = 0; } // updateFallState

    // -------------------------------------------------------------------------------------------- 1.12 positioning

    protected void updatePositioning(boolean anchored) {
        int facing = this.getFacing(), facingUp = this.getFacingUp();
        if (anchored) {
            if (facing == UP || facing == DOWN) {
                this.prevRotationPitch = this.rotationPitch = facing == UP ? -90.0F : 90.0F;
                this.prevRenderYawOffset = this.renderYawOffset = horizontalAngle(facingUp) + (facing == DOWN ? 0.0F : 180.0F);
            } else {
                this.prevRotationPitch = this.rotationPitch = 0;
                this.prevRenderYawOffset = this.renderYawOffset = horizontalAngle(facing);
            }
            this.rotationYaw = this.prevRotationYaw = this.rotationYawHead = this.prevRotationYawHead = this.renderYawOffset;
        } else if (this.onGround && Math.abs(this.rotationPitch + 90.0F) > 1) {
            if (this.rotationPitch > -90.0F) this.rotationPitch = Math.max(-90.0F, this.rotationPitch - 25.0F);
            else this.rotationPitch = Math.min(-90.0F, this.rotationPitch + 25.0F);
        }

        if (!this.worldObj.isRemote) {
            if (!this.isMoving()) {
                if (this.targetFacingTimeout > 0) this.targetFacingTimeout--;
                else this.targetFacing = this.targetFacingUp = -1;
                if (this.targetAnchorTimeout > 0) this.targetAnchorTimeout--;
                else this.targetAnchor = null;

                if (!this.isTravelBlocked() && (this.targetFacing >= 0 || this.targetAnchor != null)) {
                    int tf = this.targetFacing >= 0 ? this.targetFacing : facing;
                    int tfu = this.targetFacingUp >= 0 ? this.targetFacingUp : facingUp;
                    int[] ta = this.targetAnchor != null ? this.targetAnchor : this.getAnchor();
                    int[] a = this.getAnchor();
                    boolean lookDiff = facing != tf || facingUp != tfu;
                    boolean posDiff = a[0] != ta[0] || a[1] != ta[1] || a[2] != ta[2];
                    if ((lookDiff || posDiff) && this.checkAnchorAt(ta, tf, tfu, CHECK_ALL) == 0) {
                        this.setByte(W_MOVING, 1);
                        this.setByte(W_MOVE_FACING, tf);
                        this.setByte(W_MOVE_FACING_UP, tfu);
                        this.setInt(W_MOVE_X, ta[0]);
                        this.setInt(W_MOVE_Y, ta[1]);
                        this.setInt(W_MOVE_Z, ta[2]);
                        this.setByte(W_MOVE_REASON, posDiff && lookDiff ? MOVE_POSITION_AND_LOOK : posDiff ? MOVE_POSITION : MOVE_LOOK);
                        this.targetFacing = this.targetFacingUp = -1;
                        this.targetAnchor = null;
                    }
                }
            }
            int violated = this.checkAnchorAt(this.getAnchor(), this.getFacing(), this.getFacingUp(), CHECK_ALL);
            if (violated != 0) this.fixUnsuitablePosition(violated);
        }

        if (!this.isMoving() && anchored) {
            double[] c = this.getCenter(), o = this.getOffset(1);
            this.setPosition(c[0] + o[0], c[1] + o[1] - this.height / 2.0D, c[2] + o[2]);
        }
    }

    protected boolean isTravelBlocked() {
        return this.isMovementBlocked();
    }

    protected void updateMovement() {
        this.lastMoveProgress = this.moveProgress;
        if (this.isMoving()) {
            float p = this.getMovementProgress(1);
            if (p < 0.5F) {
                double[] c = this.getCenter(), o = this.getOffset(p);
                this.setPosition(c[0] + o[0], c[1] + o[1] - this.height / 2.0D, c[2] + o[2]);
            } else {
                this.setAnchorData(new int[]{this.dataWatcher.getWatchableObjectInt(W_MOVE_X), this.dataWatcher.getWatchableObjectInt(W_MOVE_Y), this.dataWatcher.getWatchableObjectInt(W_MOVE_Z)});
                this.setByte(W_FACING, this.dataWatcher.getWatchableObjectByte(W_MOVE_FACING));
                this.setByte(W_FACING_UP, this.dataWatcher.getWatchableObjectByte(W_MOVE_FACING_UP));
                this.setAnchored(true);
                double[] c = this.getCenter(), o = this.getOffset(p);
                double px = this.posX, py = this.posY, pz = this.posZ;
                this.setPosition(c[0] + o[0], c[1] + o[1] - this.height / 2.0D, c[2] + o[2]);
                double d = (this.posX - px) * (this.posX - px) + (this.posY - py) * (this.posY - py) + (this.posZ - pz) * (this.posZ - pz);
                if (d >= 1.0D) {
                    this.prevPosX = this.lastTickPosX = this.posX;
                    this.prevPosY = this.lastTickPosY = this.posY;
                    this.prevPosZ = this.lastTickPosZ = this.posZ;
                }
            }
            if (this.moveProgress >= 1.0F) {
                if (!this.worldObj.isRemote) this.setByte(W_MOVING, 0);
                this.lastMoveProgress = this.moveProgress = 0;
            } else {
                this.moveProgress += 0.05F * (this.getAIMoveSpeed() + 0.05F);
            }
        } else {
            this.moveProgress = this.lastMoveProgress = 0;
        }
    }

    public void stopMovement() {
        this.setByte(W_MOVING, 0);
        this.lastMoveProgress = this.moveProgress = 0;
    }

    public void setPositionToAnchor(int[] anchor, int facing, int facingUp) {
        this.setAnchorData(anchor);
        this.setByte(W_FACING, facing);
        this.setByte(W_FACING_UP, facingUp);
        this.setAnchored(true);
        this.stopMovement();
        this.updatePositioning(true);
        this.prevPosX = this.lastTickPosX = this.posX;
        this.prevPosY = this.lastTickPosY = this.posY;
        this.prevPosZ = this.lastTickPosZ = this.posZ;
    }

    // -------------------------------------------------------------------------------------------- look / move targets

    /** 1.12 LookHelper.setLookPosition(WithEntity): turn the face towards a point. */
    public void lookAt(double x, double y, double z) {
        this.lookX = x;
        this.lookY = y;
        this.lookZ = z;
        this.lookingMode = 1;
    }

    public void lookAt(Entity e) {
        this.lookAt(e.posX, e instanceof EntityLivingBase ? e.posY + e.getEyeHeight() : (e.boundingBox.minY + e.boundingBox.maxY) / 2, e.posZ);
    }

    public void setLookDirection(double x, double y, double z) {
        this.lookX = x;
        this.lookY = y;
        this.lookZ = z;
        this.lookingMode = 2;
    }

    private void updateLook() {
        if (this.lookingMode == 1 || this.lookingMode == 2) {
            double[] c = this.getCenter();
            int[] f = this.lookingMode == 1 ? this.getFacingForLookDir(this.lookX - c[0], this.lookY - c[1], this.lookZ - c[2])
                    : this.getFacingForLookDir(this.lookX, this.lookY, this.lookZ);
            this.targetFacingTimeout = 30 + this.rand.nextInt(30);
            this.targetFacing = f[0];
            this.targetFacingUp = f[1];
            if (!this.isMoving() && this.targetAnchor == null) {
                this.setAIMoveSpeed((float) this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()); // movementSpeed
            }
        }
        this.lookingMode = 0;
    }

    /** 1.12 MoveHelper MOVE_TO: move the anchor so the face's centre is at (x, y, z). */
    public void setMoveTo(double x, double y, double z, double speed) {
        this.targetAnchorTimeout = 30 + this.rand.nextInt(30);
        this.targetAnchor = new int[]{MathHelper.floor_double(x - this.getBlockWidth() / 2.0D), MathHelper.floor_double(y - this.getBlockHeight() / 2.0D),
                MathHelper.floor_double(z - this.getBlockWidth() / 2.0D)};
        this.setAIMoveSpeed((float) (speed * this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()));
    }

    // -------------------------------------------------------------------------------------------- anchor checks

    public int[] findRandomValidFacingAt(int[] anchor) {
        List<Integer> forward = new ArrayList<Integer>(Arrays.asList(0, 1, 2, 3, 4, 5));
        Collections.shuffle(forward, this.rand);
        List<Integer> horizontal = new ArrayList<Integer>(Arrays.asList(SOUTH, WEST, NORTH, EAST));
        Collections.shuffle(horizontal, this.rand);
        for (int f : forward) {
            if (f < 2) {
                for (int h : horizontal) if (this.checkAnchorAt(anchor, f, h, CHECK_ALL) == 0) return new int[]{f, h};
            } else if (this.checkAnchorAt(anchor, f, UP, CHECK_ALL) == 0) {
                return new int[]{f, UP};
            }
        }
        return null;
    }

    public int checkAnchorAt(double[] pos, double[] lookDir, int checks) {
        int[] f = this.getFacingForLookDir(lookDir[0], lookDir[1], lookDir[2]);
        int[] anchor = {MathHelper.floor_double(pos[0] - this.getBlockWidth() / 2), MathHelper.floor_double(pos[1] - this.getBlockHeight() / 2),
                MathHelper.floor_double(pos[2] - this.getBlockWidth() / 2)};
        return this.checkAnchorAt(anchor, f[0], f[1], checks);
    }

    public int checkAnchorAt(int[] anchor, int facing, int facingUp, int checks) {
        int violations = 0;
        int bw = this.getBlockWidth(), bh = this.getBlockHeight();
        if ((checks & CHECK_ENTITIES) != 0) {
            int[] cur = this.getAnchor();
            double ox = anchor[0] - cur[0], oy = anchor[1] - cur[1], oz = anchor[2] - cur[2];
            AxisAlignedBB box = this.boundingBox.getOffsetBoundingBox(ox, oy, oz); // getOffsetBoundingBox (copy)
            double px = DIR[facing][0] * this.getPeek(), py = DIR[facing][1] * this.getPeek(), pz = DIR[facing][2] * this.getPeek();
            box = box.addCoord(px, py, pz); // addCoord (copy)
            for (Object o : this.worldObj.getEntitiesWithinAABB(EntityWallFace.class, box)) {
                if (o != this) {
                    violations |= CHECK_ENTITIES;
                    break;
                }
            }
        }
        if ((checks & CHECK_ANCHOR_BLOCKS) != 0) {
            outer:
            for (int xo = 0; xo < bw; xo++) for (int yo = 0; yo < bh; yo++) for (int zo = 0; zo < bw; zo++) {
                if (!this.canResideInBlock(anchor[0] + xo, anchor[1] + yo, anchor[2] + zo, facing, facingUp)) {
                    violations |= CHECK_ANCHOR_BLOCKS;
                    break outer;
                }
            }
        }
        if ((checks & CHECK_FACE_BLOCKS) != 0) {
            int peekBlocks = MathHelper.ceiling_float_int(this.getPeek());
            outer:
            for (int a = 0; a < bw; a++) for (int b = 0; b < (facing < 2 ? bw : bh); b++) for (int c = 0; c < peekBlocks; c++) {
                int x, y, z;
                if (facing == UP || facing == DOWN) {
                    x = anchor[0] + a;
                    z = anchor[2] + b;
                    y = anchor[1] + (facing == UP ? bh : -1) + DIR[facing][1] * c;
                } else if (facing == NORTH || facing == SOUTH) {
                    x = anchor[0] + a;
                    y = anchor[1] + b;
                    z = anchor[2] + (facing == NORTH ? -1 : bw) + DIR[facing][2] * c;
                } else {
                    z = anchor[2] + a;
                    y = anchor[1] + b;
                    x = anchor[0] + (facing == WEST ? -1 : bw) + DIR[facing][0] * c;
                }
                if (!this.canMoveFaceInto(x, y, z, facing, facingUp)) {
                    violations |= CHECK_FACE_BLOCKS;
                    break outer;
                }
            }
        }
        return violations;
    }

    public abstract boolean canResideInBlock(int x, int y, int z, int facing, int facingUp);

    /** 1.12 EntityMovingWallFace.canMoveFaceInto: air, liquid or blocks without collision boxes (not leaves). */
    public boolean canMoveFaceInto(int x, int y, int z, int facing, int facingUp) {
        Block b = this.worldObj.getBlock(x, y, z);
        if (b.getMaterial().isLiquid() || b.isAir(this.worldObj, x, y, z)) return true;
        if (b.isLeaves(this.worldObj, x, y, z)) return false;
        List<AxisAlignedBB> boxes = new ArrayList<AxisAlignedBB>();
        b.addCollisionBoxesToList(this.worldObj, x, y, z, AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1), boxes, this); // addCollisionBoxesToList
        return boxes.isEmpty();
    }

    /** 1.12 EntityMovingWallFace.fixUnsuitablePosition: every 3 ticks try 50 random spots in the fix range. */
    protected void fixUnsuitablePosition(int violated) {
        if (this.ticksExisted % 3 != 0) return;
        int r = Math.max(1, MathHelper.ceiling_double_int(this.getEntityAttribute(BLOCK_FIX_SEARCH_RANGE).getAttributeValue()));
        for (int i = 0; i < 50; i++) {
            float rx = this.rand.nextFloat() * 2 - 1, ry = this.rand.nextFloat() * 2 - 1, rz = this.rand.nextFloat() * 2 - 1;
            int x = MathHelper.floor_double(this.posX) + this.rand.nextInt(r * 2) - r;
            int y = MathHelper.floor_double(this.posY + this.height / 2) + this.rand.nextInt(r * 2) - r;
            int z = MathHelper.floor_double(this.posZ) + this.rand.nextInt(r * 2) - r;
            if (!this.worldObj.blockExists(x, y, z)) continue;
            double[] p = {x + 0.5D, y + 0.5D, z + 0.5D};
            if (this.checkAnchorAt(p, new double[]{rx, ry, rz}, CHECK_ALL) == 0) {
                this.setLookDirection(rx, ry, rz);
                this.setMoveTo(p[0], p[1], p[2], 1);
                break;
            }
        }
    }

    protected abstract boolean isValidBlockForMovement(int x, int y, int z, Block block);

    public List<int[]> findNearbyBlocksForMovement() {
        int r = MathHelper.ceiling_double_int(this.getEntityAttribute(BLOCK_TRACKING_SEARCH_RANGE).getAttributeValue());
        int cx = MathHelper.floor_double(this.posX), cy = MathHelper.floor_double(this.posY), cz = MathHelper.floor_double(this.posZ);
        List<int[]> blocks = new ArrayList<int[]>();
        for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
            Block b = this.worldObj.getBlock(cx + dx, cy + dy, cz + dz);
            if (this.isValidBlockForMovement(cx + dx, cy + dy, cz + dz, b)) blocks.add(new int[]{cx + dx, cy + dy, cz + dz});
        }
        return blocks;
    }

    // -------------------------------------------------------------------------------------------- AI

    /** 1.12 EntityMovingWallFace.AITrackTarget: move to a log block from which the (unseen or far) target can be seen. */
    public static class AITrackTarget extends EntityAIBase {
        protected final EntityWallFace entity;
        protected int findBlocksCooldown = 0, checkCooldown = 0;
        protected List<int[]> trackingBlocks;
        protected final boolean stayInRange;
        protected final double maxRangeSq;

        public AITrackTarget(EntityWallFace entity, boolean stayInRange, double maxRange) {
            this.entity = entity;
            this.stayInRange = stayInRange;
            this.maxRangeSq = maxRange * maxRange;
            this.setMutexBits(3);
        }

        protected boolean canMove() {
            if (this.entity instanceof EntitySpiritTreeFace) {
                EntitySpiritTreeFace f = (EntitySpiritTreeFace) this.entity;
                return f.isActive() && !f.isAttacking();
            }
            return true;
        }

        protected boolean visibleAndInRange() {
            EntityLivingBase t = this.entity.getAttackTarget();
            return this.entity.getEntitySenses().canSee(t) && (!this.stayInRange || t.getDistanceSqToEntity(this.entity) <= this.maxRangeSq);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.entity.getAttackTarget();
            return this.entity.isEntityAlive() && this.canMove() && !this.entity.isMoving() && t != null && t.isEntityAlive() && !this.visibleAndInRange();
        }

        @Override
        public void startExecuting() {
            this.checkCooldown = 0;
            this.findBlocksCooldown = 20 + this.entity.getRNG().nextInt(30);
            this.trackingBlocks = null;
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = this.entity.getAttackTarget();
            if (target == null || !this.canMove()) return;
            java.util.Random rand = this.entity.getRNG();
            if (this.findBlocksCooldown <= 0 && (this.trackingBlocks == null || this.trackingBlocks.isEmpty())) {
                this.findBlocksCooldown = 20 + rand.nextInt(40);
                this.trackingBlocks = this.entity.findNearbyBlocksForMovement();
            }
            if (this.trackingBlocks != null && !this.trackingBlocks.isEmpty() && this.checkCooldown <= 0) {
                this.checkCooldown = 5 + rand.nextInt(15);
                for (int i = 0; i < 16 && !this.trackingBlocks.isEmpty(); i++) {
                    int[] pos = this.trackingBlocks.remove(rand.nextInt(this.trackingBlocks.size()));
                    double dcx = pos[0] + 0.5D - target.posX, dcy = pos[1] + 0.5D - target.posY, dcz = pos[2] + 0.5D - target.posZ;
                    if (this.stayInRange && dcx * dcx + dcy * dcy + dcz * dcz > this.maxRangeSq) continue;
                    double[] center = {pos[0] + this.entity.getBlockWidth() / 2.0D, pos[1] + this.entity.getBlockHeight() / 2.0D, pos[2] + this.entity.getBlockWidth() / 2.0D};
                    double[] look = {target.posX - center[0], target.posY + target.getEyeHeight() - center[1], target.posZ - center[2]};
                    int facing = facingFromVector(look[0], look[1], look[2]);
                    if (this.canSeeFrom(pos, facing, target) && this.entity.checkAnchorAt(center, look, CHECK_ALL) == 0) {
                        this.entity.setMoveTo(center[0], center[1], center[2], 1);
                        this.entity.setLookDirection(DIR[facing][0], DIR[facing][1], DIR[facing][2]);
                        break;
                    }
                    boolean found = false;
                    for (int other : HORIZONTALS) {
                        if (other == facing) continue;
                        double[] dir = {DIR[other][0], 0, DIR[other][2]};
                        if (this.canSeeFrom(pos, other, target) && this.entity.checkAnchorAt(center, dir, CHECK_ALL) == 0) {
                            this.entity.setMoveTo(center[0], center[1], center[2], 1);
                            this.entity.setLookDirection(DIR[other][0], DIR[other][1], DIR[other][2]);
                            found = true;
                            break;
                        }
                    }
                    if (found) break;
                }
            }
            this.checkCooldown--;
            this.findBlocksCooldown--;
        }

        protected boolean canSeeFrom(int[] pos, int facing, Entity e) {
            EntityWallFace f = this.entity;
            Vec3 from = Vec3.createVectorHelper(pos[0] + f.getBlockWidth() / 2.0D + DIR[facing][0] * (f.width / 2 + f.getPeek()),
                    pos[1] + f.getBlockHeight() / 2.0D + DIR[facing][1] * (f.height / 2 + f.getPeek()),
                    pos[2] + f.getBlockWidth() / 2.0D + DIR[facing][2] * (f.width / 2 + f.getPeek()));
            return f.worldObj.func_147447_a(from, Vec3.createVectorHelper(e.posX, e.posY + e.getEyeHeight(), e.posZ), false, true, false) == null;
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase t = this.entity.getAttackTarget();
            return !this.entity.isMoving() && t != null && t.isEntityAlive() && !this.visibleAndInRange();
        }
    }

    /** 1.12 EntityMovingWallFace.AIAttackMelee: look at the target, bite when the boxes are within 0.25 blocks (every 20 ticks). */
    public static class AIAttackMelee extends EntityAIBase {
        protected final EntityWallFace entity;
        private int attackTick;

        public AIAttackMelee(EntityWallFace entity) {
            this.entity = entity;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.entity.getAttackTarget();
            boolean active = !(this.entity instanceof EntitySpiritTreeFace) || ((EntitySpiritTreeFace) this.entity).isActive();
            return t != null && t.isEntityAlive() && active && boxDistance(this.entity.boundingBox, t.boundingBox) <= 0.25D;
        }

        @Override
        public boolean continueExecuting() {
            return this.shouldExecute();
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.entity.getAttackTarget();
            if (t == null) return;
            this.entity.lookAt(t);
            this.attackTick = Math.max(this.attackTick - 1, 0);
            if (this.attackTick <= 0) {
                this.attackTick = 20;
                this.entity.swingItem(); // swingItem
                this.entity.attackEntityAsMob(t);
            }
        }
    }

    /** 1.12 RingOfDispersionEntityCapability.calculateAABBDistance. */
    public static double boxDistance(AxisAlignedBB a, AxisAlignedBB b) {
        double dx = Math.max(0, Math.max(a.minX - b.maxX, b.minX - a.maxX));
        double dy = Math.max(0, Math.max(a.minY - b.maxY, b.minY - a.maxY));
        double dz = Math.max(0, Math.max(a.minZ - b.maxZ, b.minZ - a.maxZ));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
