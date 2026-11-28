package wod.blbackport.entity.dungeon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.spirit.EntityWallFace;

/**
 * 1.12 EntityWallLivingRoot (maze floor 5): lives in one rock or wood full block of the wall and moves through the wall
 * toward the nearest player (28 blocks, sound wallLivingRoot.emerge when it comes out). From the hole grows a root arm up
 * to 2.5 blocks long (8 segments, inverse kinematics as in 1.12): without a target it sways idly in front of the hole,
 * with one its tip reaches for the middle of the target (0.1 blocks a tick, faster while swinging or hurt). The tip
 * touching the target hits for 2.5, at most once a second. The tip and every segment are parts that can be hit (all
 * damage goes to the root); axes deal double damage. 7 experience, no loot (the 1.12 loot table is empty). Gone on
 * peaceful. Hurt and death sounds: wood, lower pitch (1.12 plays the wood break and hit sounds).
 */
public class EntityWallLivingRoot extends EntityWallFace implements IMob, IEntityMultiPart {

    public static final float MAX_ARM_LENGTH = 2.5F;
    private static final int W_TIP_X = 26, W_TIP_Y = 27, W_TIP_Z = 28;

    public static class ArmSegment {
        public double[] motion = {0, 0, 0};
        public double[] prevPos, pos;
        public final float[] offsetX, offsetY, offsetZ;
        private final float[][] crossSection;

        public ArmSegment(EntityWallLivingRoot root) {
            this.crossSection = root.getArmCrossSection();
            this.offsetX = new float[this.crossSection.length];
            this.offsetY = new float[this.crossSection.length];
            this.offsetZ = new float[this.crossSection.length];
        }

        public void updatePrev() {
            this.prevPos = this.pos == null ? new double[]{0, 0, 0} : this.pos;
        }

        public void update(double[] quadUp, double[] pos, double[] dir) {
            this.pos = pos;
            double[] right = norm(cross(dir, quadUp));
            double[] up = norm(cross(right, dir));
            int i = 0;
            for (float[] c : this.crossSection) {
                this.offsetX[i] = (float) (right[0] * c[0] + up[0] * c[1]);
                this.offsetY[i] = (float) (right[1] * c[0] + up[1] * c[1]);
                this.offsetZ[i] = (float) (right[2] * c[0] + up[2] * c[1]);
                i++;
            }
        }
    }

    public final EntityDragonPart rootTip;
    private final EntityDragonPart[] parts;
    private boolean rootTipPositionSet = false;
    private int segmentsFacing = NORTH;
    public List<ArmSegment> armSegments = new ArrayList<ArmSegment>();
    protected int armMovementTicks;

    public EntityWallLivingRoot(World world) {
        super(world);
        this.lookMoveSpeedMultiplier = 8.0F;
        this.experienceValue = 7;
        this.parts = new EntityDragonPart[this.getNumSegments() + 1];
        this.parts[0] = this.rootTip = new EntityDragonPart(this, "rootTip", this.getNodeSize(0), this.getNodeSize(0));
        for (int i = 0; i < this.getNumSegments(); i++) {
            float size = this.getNodeSize(this.getNumSegments() - i + 1);
            this.parts[i + 1] = new EntityDragonPart(this, "rootNode" + i, size, size);
        }
        this.initRootAI();
    }

    /** AI of the wall root; the Sludge Menace has its own. */
    protected void initRootAI() {
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        this.tasks.addTask(0, new AITrackTarget(this, true, 28.0D) {
            @Override
            protected boolean canMove() { return true; }
        });
        this.tasks.addTask(1, new AIArmAttack(this));
    }

    /** 1.12 getNodeSize: size of the hit box of arm node `node` (0 = tip). */
    protected float getNodeSize(int node) { return 0.3F; }

    /** 1.12 attribute MAX_ARM_LENGTH (2.5; the Sludge Menace 9). */
    protected float getMaxArmLength() { return MAX_ARM_LENGTH; }

    protected float getArmLengthSlack() { return 0.0F; }

    protected float getFullArmWidth() { return 0.2F; }

    protected float[][] getArmCrossSection() {
        float w = this.getFullArmWidth();
        return new float[][]{{-w, w}, {-w, -w}, {w, -w}, {w, w}};
    }

    protected int getNumSegments() { return 8; }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg
        this.armMovementTicks = this.worldObj.rand.nextInt(10000);
        return super.onSpawnWithEgg(data);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_TIP_X, Integer.valueOf(0));
        this.dataWatcher.addObject(W_TIP_Y, Integer.valueOf(0));
        this.dataWatcher.addObject(W_TIP_Z, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.08D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.5D);
    }

    public double[] getTipPos() {
        return new double[]{this.posX + this.dataWatcher.getWatchableObjectInt(W_TIP_X) / 512.0F, this.posY + this.dataWatcher.getWatchableObjectInt(W_TIP_Y) / 512.0F,
                this.posZ + this.dataWatcher.getWatchableObjectInt(W_TIP_Z) / 512.0F};
    }

    public void setTipPos(double[] p) {
        this.dataWatcher.updateObject(W_TIP_X, Integer.valueOf((int) ((p[0] - this.posX) * 512)));
        this.dataWatcher.updateObject(W_TIP_Y, Integer.valueOf((int) ((p[1] - this.posY) * 512)));
        this.dataWatcher.updateObject(W_TIP_Z, Integer.valueOf((int) ((p[2] - this.posZ) * 512)));
    }

    private double[] tipPartPos() {
        return new double[]{this.rootTip.posX, this.rootTip.posY, this.rootTip.posZ};
    }

    protected double[] updateTargetTipPos(double[] armStartWorld, float maxArmLength, double[] fwd, double[] up) {
        float flailing = this.isSwingInProgress ? (1 - this.swingProgress) : this.hurtTime > 0 ? (this.hurtTime / (float) this.maxHurtTime) * 0.5F : 0.0F;
        this.armMovementTicks += 1 + (int) (flailing * 10);
        float idleX = MathHelper.cos(this.armMovementTicks / 9.0F) * 0.75F;
        float idleY = MathHelper.sin(this.armMovementTicks / 7.0F) * 0.75F;
        float idleZ = (MathHelper.cos(this.armMovementTicks / 15.0F) + 1) * 0.25F;
        double[] target = add(armStartWorld, scale(fwd, maxArmLength));
        EntityLivingBase t = this.getAttackTarget();
        if (t != null) target = new double[]{t.posX, t.boundingBox.minY + t.height / 2, t.posZ};
        float forwardPos = (float) dot(fwd, sub(target, armStartWorld));
        float offsetZ = forwardPos < 1.0F ? 1.0F - forwardPos : 0.0F;
        target = add(add(add(target, scale(up, idleY)), scale(cross(fwd, up), idleX)), scale(fwd, offsetZ - idleZ));
        double[] tip = this.tipPartPos();
        double[] diff = sub(target, tip);
        return add(tip, scale(norm(diff), Math.min(len(diff), 0.1D + flailing * 0.9D)));
    }

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        World w = this.worldObj;
        if (!w.isRemote && w.difficultySetting == EnumDifficulty.PEACEFUL) this.setDead();

        float maxArmLength = this.getMaxArmLength() * this.getArmSize(1);
        float segmentLength = maxArmLength / (float) (this.getNumSegments() - 2);
        int f = this.getFacing(), u = this.getFacingUp();
        double[] fwd = {DIR[f][0], DIR[f][1], DIR[f][2]}, up = {DIR[u][0], DIR[u][1], DIR[u][2]};
        double hw = this.width / 2 - 0.1F, hh = this.height / 2 - 0.1F;
        double[] armStart = {-fwd[0] * hw, this.height / 2 - fwd[1] * hh, -fwd[2] * hw};
        double[] ikArmStart = add(new double[]{0, this.height / 2, 0}, scale(fwd, 0.1F));
        double[] pos = {this.posX, this.posY, this.posZ};

        for (EntityDragonPart p : this.parts) p.onUpdate();

        if (!this.rootTipPositionSet) {
            double[] tip = add(pos, add(add(armStart, scale(fwd, maxArmLength)), new double[]{0, -this.rootTip.height / 2, 0}));
            this.setTipPos(tip);
            this.rootTip.setPosition(tip[0], tip[1], tip[2]);
            this.rootTipPositionSet = true;
        }

        double[] armEnd = sub(add(this.tipPartPos(), new double[]{0, this.rootTip.height / 2, 0}), pos);

        if (!w.isRemote) {
            double[] armStartWorld = add(pos, ikArmStart);
            double[] tip = this.updateTargetTipPos(armStartWorld, maxArmLength, fwd, up);
            double[] d = sub(tip, armStartWorld);
            tip = add(armStartWorld, scale(norm(d), Math.min(len(d), maxArmLength + this.getArmLengthSlack())));
            this.setTipPos(tip);
            this.rootTip.setPosition(tip[0], tip[1], tip[2]);
        } else {
            double[] tip = this.getTipPos();
            this.rootTip.setPosition(tip[0], tip[1], tip[2]);
        }

        int n = this.getNumSegments();
        if (this.armSegments.size() != n || f != this.segmentsFacing) {
            this.armSegments.clear();
            for (int i = 0; i < n; i++) {
                ArmSegment s = new ArmSegment(this);
                float dist = maxArmLength / (float) (n - 1) * i;
                s.update(up, add(ikArmStart, scale(fwd, dist)), fwd);
                this.armSegments.add(s);
            }
            this.segmentsFacing = f;
        }
        for (ArmSegment s : this.armSegments) {
            s.updatePrev();
            s.pos = add(s.pos, s.motion);
        }
        for (int i = n - 2; i >= 2; i--) {
            ArmSegment s = this.armSegments.get(i);
            double[] target = i == n - 2 ? armEnd : this.armSegments.get(i + 1).pos;
            double[] dir = norm(sub(s.pos, target));
            s.update(up, add(target, scale(dir, segmentLength)), scale(dir, -1));
        }
        for (int i = 2; i < n; i++) {
            ArmSegment s = this.armSegments.get(i);
            double[] target = this.armSegments.get(i - 1).pos;
            double[] dir = norm(sub(s.pos, target));
            s.update(up, add(target, scale(dir, segmentLength)), scale(dir, -1));
        }
        this.armSegments.get(0).update(up, armStart, scale(fwd, -1));
        this.armSegments.get(1).update(up, ikArmStart, scale(fwd, -1));
        ArmSegment end = this.armSegments.get(n - 1);
        end.update(up, armEnd, norm(sub(this.armSegments.get(n - 2).pos, armEnd)));

        for (int i = 0; i < n; i++) {
            double[] p = this.armSegments.get(i).pos;
            EntityDragonPart part = this.parts[i + 1];
            part.setPosition(this.posX + p[0], this.posY + p[1] - part.height / 2.0F, this.posZ + p[2]);
        }
    }

    @Override
    protected void updateMovement() {
        if (!this.worldObj.isRemote && this.isMoving() && this.getMoveReason() != MOVE_LOOK) {
            boolean firstHalf = this.getMovementProgress(1) < 0.5F;
            super.updateMovement();
            if (this.getMovementProgress(1) >= 0.5F && firstHalf) {
                this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":wallLivingRoot.emerge", 1, 1);
            }
        } else {
            super.updateMovement();
        }
    }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        super.onLivingUpdate();
        this.updateArmSwingProgress(); // updateArmSwingProgress
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.armMovementTicks = nbt.getInteger("armMovementTicks");
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("armMovementTicks", this.armMovementTicks);
    }

    @Override
    protected String getLivingSound() { return null; }

    @Override
    protected String getHurtSound() { return "dig.wood"; }

    @Override
    protected String getDeathSound() { return "dig.wood"; }

    @Override
    protected float getSoundPitch() { return 0.8F * super.getSoundPitch(); } // getSoundPitch

    @Override
    public boolean canResideInBlock(int x, int y, int z, int facing, int facingUp) {
        return this.isValidBlockForMovement(x, y, z, this.worldObj.getBlock(x, y, z));
    }

    @Override
    protected boolean isValidBlockForMovement(int x, int y, int z, Block b) {
        Material m = b.getMaterial();
        return b.isOpaqueCube() && b.isNormalCube() && b.renderAsNormalBlock() && b.getBlockHardness(this.worldObj, x, y, z) > 0
                && (m == Material.rock || m == Material.wood);
    }

    @Override
    public double[] getOffset(float movementProgress) {
        return super.getOffset(1.0F);
    }

    public float getArmSize(float pt) { return this.getHalfMovementProgress(pt); }

    public float getHoleDepthPercent(float pt) { return this.getHalfMovementProgress(pt); }

    @Override
    public World func_82194_d() { return this.worldObj; } // getWorld

    @Override
    public Entity[] getParts() { return this.parts; } // getParts

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity im = source.getSourceOfDamage();
        if (im instanceof EntityLivingBase) {
            ItemStack item = ((EntityLivingBase) im).getHeldItem(); // getHeldItem
            if (item != null && item.getItem().getToolClasses(item).contains("axe")) amount *= 2.0F;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float damage) { // attackEntityFromPart
        return this.attackEntityFrom(source, damage);
    }

    protected static class AIArmAttack extends EntityAIBase {
        protected final EntityWallLivingRoot entity;
        protected int attackTicks;

        public AIArmAttack(EntityWallLivingRoot entity) { this.entity = entity; }

        @Override
        public boolean shouldExecute() { return this.entity.getAttackTarget() != null; }

        @Override
        public void updateTask() {
            Entity target = this.entity.getAttackTarget();
            if (this.attackTicks > 0) {
                this.attackTicks--;
            } else if (target != null && target.boundingBox.intersectsWith(this.entity.rootTip.boundingBox)) {
                this.entity.attackEntityAsMob(target);
                this.entity.swingItem(); // swingItem
                this.attackTicks = 20;
            }
        }
    }

    // --------------------------------------------------------------------------------------------- vector helpers

    static double[] add(double[] a, double[] b) { return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]}; }

    static double[] sub(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }

    static double[] scale(double[] a, double s) { return new double[]{a[0] * s, a[1] * s, a[2] * s}; }

    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    static double len(double[] a) { return Math.sqrt(dot(a, a)); }

    static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    /** As 1.12 Vec3d.normalize: zero for a vector shorter than 1.0E-4. */
    static double[] norm(double[] a) {
        double l = len(a);
        return l < 1.0E-4 ? new double[]{0, 0, 0} : new double[]{a[0] / l, a[1] / l, a[2] / l};
    }
}
