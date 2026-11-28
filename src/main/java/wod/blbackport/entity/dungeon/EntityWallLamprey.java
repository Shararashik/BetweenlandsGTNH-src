package wod.blbackport.entity.dungeon;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.decay.DecayManager;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.spirit.EntityWallFace;

/**
 * 1.12 EntityWallLamprey (maze floor 3): lives in rock or wood walls (the block below it, relative to its up, too), moves
 * through them toward the nearest player (28 blocks) and hides in the wall while it has no target. 20 health, attack 4,
 * 7 experience. Bites when touching the target (a player with decay enabled takes a third of the damage and gains decay
 * exhaustion attack x 2, 1.12 decay acceleration). Facing a wall side or up, with the target seen within 6 blocks, every
 * 50..140 ticks it sucks for 30..49 ticks: everything (not Betweenlands creatures) within 6 blocks it can see is pulled
 * toward it (a blocking player much less), smoke streams into its mouth. Facing down (in a ceiling), with the target
 * within 42 degrees below, every 50..170 ticks it spits a sludge wall jet (2 damage). Loot 1.12: none.
 */
public class EntityWallLamprey extends EntityWallFace implements IMob {

    public static final byte EVENT_START_THE_SUCC = 80;
    private static final int W_HIDDEN = 26, W_LOOK_X = 27, W_LOOK_Y = 28, W_LOOK_Z = 29;

    private float prevHiddenPercent = 1.0F, hiddenPercent = 1.0F;
    private double[] prevHeadLook = {0, 0, 0}, headLook = {0, 0, 0};
    private int suckTimer = 0;

    public EntityWallLamprey(World world) {
        super(world);
        this.lookMoveSpeedMultiplier = 15.0F;
        this.experienceValue = 7;
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        this.tasks.addTask(0, new AITrackTarget(this, true, 28.0D) {
            @Override
            protected boolean canMove() {
                return !((EntityWallLamprey) this.entity).isSucking();
            }
        });
        this.tasks.addTask(1, new AIAttackMelee(this));
        this.tasks.addTask(2, new AISuck(this, 50, 140));
        this.tasks.addTask(3, new AISpit(this, 50, 170));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_HIDDEN, Byte.valueOf((byte) 1));
        this.dataWatcher.addObject(W_LOOK_X, Float.valueOf(0));
        this.dataWatcher.addObject(W_LOOK_Y, Float.valueOf(0));
        this.dataWatcher.addObject(W_LOOK_Z, Float.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.08D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(4.0D);
    }

    @Override
    protected boolean isTravelBlocked() {
        return super.isTravelBlocked() || this.isSucking();
    }

    @Override
    public void onUpdate() { // onUpdate
        this.prevHeadLook = this.headLook;
        super.onUpdate();
        World w = this.worldObj;
        if (!w.isRemote) {
            EntityLivingBase t = this.getAttackTarget();
            this.dataWatcher.updateObject(W_HIDDEN, Byte.valueOf((byte) (t == null ? 1 : 0)));
            if (t != null) {
                this.setHeadLook(t.posX - this.posX, t.posY + t.getEyeHeight() - (this.posY + this.getEyeHeight()), t.posZ - this.posZ);
            } else {
                int f = this.getFacing();
                this.setHeadLook(DIR[f][0], DIR[f][1], DIR[f][2]);
            }
        } else {
            this.headLook = new double[]{this.dataWatcher.getWatchableObjectFloat(W_LOOK_X), this.dataWatcher.getWatchableObjectFloat(W_LOOK_Y), this.dataWatcher.getWatchableObjectFloat(W_LOOK_Z)};
            this.prevHiddenPercent = this.hiddenPercent;
            if (this.dataWatcher.getWatchableObjectByte(W_HIDDEN) != 0) this.hiddenPercent = Math.min(1.0F, this.hiddenPercent + 0.01F);
            else this.hiddenPercent = Math.max(0.0F, this.hiddenPercent - 0.04F);
        }
        if (this.isSucking()) {
            this.suckTimer--;
            if (!w.isRemote) {
                List<?> list = w.getEntitiesWithinAABB(Entity.class, this.boundingBox.expand(6.0D, 6.0D, 6.0D));
                for (Object o : list) {
                    Entity e = (Entity) o;
                    float dst = e.getDistanceToEntity(this);
                    if (e == this || dst > 6.0F || e instanceof IEntityBL || !this.canEntityBeSeen(e)) continue;
                    double vx = this.posX - e.posX, vy = this.posY - e.posY, vz = this.posZ - e.posZ;
                    double l = Math.sqrt(vx * vx + vy * vy + vz * vz);
                    if (l < 1.0E-4) continue;
                    vx /= l; vy /= l; vz /= l;
                    float mod = (float) Math.pow(1.0F - dst / 6.0F, 1.3D);
                    if (e instanceof EntityPlayer && ((EntityPlayer) e).isBlocking()) mod *= 0.18F; // isBlocking
                    e.motionX += vx * 0.1F * mod;
                    e.motionY += vy * 0.215F * mod;
                    e.motionZ += vz * 0.1F * mod;
                    e.velocityChanged = true; // velocityChanged
                }
            } else {
                double[] fwd = this.getHeadLook(1);
                int fu = this.getFacingUp();
                double[] up = {DIR[fu][0], DIR[fu][1], DIR[fu][2]};
                double[] right = {fwd[1] * up[2] - fwd[2] * up[1], fwd[2] * up[0] - fwd[0] * up[2], fwd[0] * up[1] - fwd[1] * up[0]};
                double[] fc = this.getFrontCenter();
                double[] front = {fc[0] + fwd[0] * 0.3 - up[0] * 0.3, fc[1] + fwd[1] * 0.3 - up[1] * 0.3, fc[2] + fwd[2] * 0.3 - up[2] * 0.3};
                Random r = w.rand;
                for (int i = 0; i < 3; i++) {
                    double a = r.nextFloat() * 5, b = (r.nextFloat() - 0.5F) * 1.2F, c = (r.nextFloat() - 0.5F) * 1.2F;
                    double vx = fwd[0] * a + up[0] * b + right[0] * c, vy = fwd[1] * a + up[1] * b + right[1] * c, vz = fwd[2] * a + up[2] * b + right[2] * c;
                    double l = Math.sqrt(vx * vx + vy * vy + vz * vz) + 1.0E-4;
                    w.spawnParticle("smoke", front[0] + vx, front[1] + vy, front[2] + vz, -vx / l * 0.5F, -vy / l * 0.5F, -vz / l * 0.5F);
                }
            }
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity e) { // attackEntityAsMob
        boolean hit;
        float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        if (e instanceof EntityPlayer && DecayManager.isDecayEnabled((EntityPlayer) e)) {
            hit = e.attackEntityFrom(DamageSource.causeMobDamage(this), dmg / 3.0F);
            if (hit) DecayManager.getDecayStats((EntityPlayer) e).addExhaustion(dmg * 2.0F);
        } else {
            hit = super.attackEntityAsMob(e);
        }
        if (hit) this.playSound(WoDBetweenlandsBackport.MODID + ":wallLamprey.attack", 1, 1);
        return hit;
    }

    @Override
    public boolean canResideInBlock(int x, int y, int z, int facing, int facingUp) {
        int[] d = DIR[facingUp ^ 1];
        World w = this.worldObj;
        return this.isValidBlockForMovement(x, y, z, w.getBlock(x, y, z))
                && this.isValidBlockForMovement(x + d[0], y + d[1], z + d[2], w.getBlock(x + d[0], y + d[1], z + d[2]));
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

    public float getHoleDepthPercent(float pt) {
        return this.getHalfMovementProgress(pt);
    }

    public float getLampreyHiddenPercent(float pt) {
        return 1 - (1 - easeInOut(this.prevHiddenPercent + (this.hiddenPercent - this.prevHiddenPercent) * pt)) * this.getHoleDepthPercent(pt);
    }

    private static float easeInOut(float p) {
        float sq = p * p;
        return sq / (2.0f * (sq - p) + 1.0f);
    }

    public void setHeadLook(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        if (l < 1.0E-6) return;
        x /= l; y /= l; z /= l;
        double[] c = this.headLook;
        if (Math.abs(c[0] - x) >= 0.01 || Math.abs(c[1] - y) >= 0.01 || Math.abs(c[2] - z) >= 0.01) {
            this.dataWatcher.updateObject(W_LOOK_X, Float.valueOf((float) x));
            this.dataWatcher.updateObject(W_LOOK_Y, Float.valueOf((float) y));
            this.dataWatcher.updateObject(W_LOOK_Z, Float.valueOf((float) z));
            this.headLook = new double[]{x, y, z};
        }
    }

    public double[] getHeadLook(float pt) {
        return new double[]{this.prevHeadLook[0] + (this.headLook[0] - this.prevHeadLook[0]) * pt,
                this.prevHeadLook[1] + (this.headLook[1] - this.prevHeadLook[1]) * pt,
                this.prevHeadLook[2] + (this.headLook[2] - this.prevHeadLook[2]) * pt};
    }

    /** Yaw and pitch of the head look relative to the facing (1.12 getRelativeHeadLookAngles). */
    public float[] getRelativeHeadLookAngles(float pt) {
        double[] h = this.getHeadLook(pt);
        int f = this.getFacing(), u = this.getFacingUp();
        double[] fa = {DIR[f][0], DIR[f][1], DIR[f][2]}, ua = {DIR[u][0], DIR[u][1], DIR[u][2]};
        double[] ra = {fa[1] * ua[2] - fa[2] * ua[1], fa[2] * ua[0] - fa[0] * ua[2], fa[0] * ua[1] - fa[1] * ua[0]};
        double fwd = fa[0] * h[0] + fa[1] * h[1] + fa[2] * h[2], up = ua[0] * h[0] + ua[1] * h[1] + ua[2] * h[2], right = ra[0] * h[0] + ra[1] * h[1] + ra[2] * h[2];
        return new float[]{(float) Math.toDegrees(Math.atan2(right, fwd)), (float) Math.toDegrees(Math.atan2(fwd, up)) * (float) Math.signum(fwd) - 90.0F};
    }

    @Override
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_START_THE_SUCC) this.startSucking();
    }

    public void startSucking() {
        if (!this.worldObj.isRemote) {
            this.worldObj.setEntityState(this, EVENT_START_THE_SUCC);
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":wallLamprey.suck",
                    0.8F, this.worldObj.rand.nextFloat() * 0.3F + 0.8F);
        }
        this.suckTimer = 30 + this.worldObj.rand.nextInt(20);
    }

    public boolean isSucking() { return this.suckTimer > 0; }

    public void startSpit() {
        EntityLivingBase target = this.getAttackTarget();
        if (target == null) return;
        int f = this.getFacing();
        EntitySludgeWallJet jet = new EntitySludgeWallJet(this.worldObj, this);
        jet.setPosition(this.posX + DIR[f][0] * (this.width / 2 + 0.1F), this.posY + this.height / 2.0F + DIR[f][1] * (this.height / 2 + 0.1F),
                this.posZ + DIR[f][2] * (this.width / 2 + 0.1F));
        double dx = target.posX - jet.posX, dy = target.boundingBox.minY + target.height / 3.0F - jet.posY, dz = target.posZ - jet.posZ;
        double dist = MathHelper.sqrt_double(dx * dx + dz * dz);
        jet.setThrowableHeading(dx, dy + dist * 0.2D, dz, 1.0F, 1.0F); // setThrowableHeading
        this.worldObj.spawnEntityInWorld(jet);
    }

    @Override
    protected String getLivingSound() { return null; }

    @Override
    protected String getHurtSound() { return "dig.stone"; }

    @Override
    protected String getDeathSound() { return "dig.stone"; }

    protected static class AISuck extends EntityAIBase {
        protected final EntityWallLamprey e;
        protected final int min, max;
        protected int cooldown;

        AISuck(EntityWallLamprey e, int min, int max) {
            this.e = e;
            this.min = min;
            this.max = max;
            this.setMutexBits(0);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.e.getAttackTarget();
            return this.e.getFacing() != DOWN && !this.e.isSucking() && !this.e.isMoving() && t != null && t.isEntityAlive()
                    && this.e.getEntitySenses().canSee(t) && this.e.getDistanceToEntity(t) < 6.0F;
        }

        @Override
        public void startExecuting() { this.cooldown = 20 + this.e.getRNG().nextInt(40); }

        @Override
        public void updateTask() {
            if (!this.e.isSucking()) {
                if (this.cooldown <= 0) {
                    this.cooldown = this.min + this.e.getRNG().nextInt(this.max - this.min + 1);
                    this.e.startSucking();
                }
                this.cooldown--;
            }
        }

        @Override
        public boolean continueExecuting() { return this.shouldExecute(); }
    }

    protected static class AISpit extends EntityAIBase {
        protected final EntityWallLamprey e;
        protected final int min, max;
        protected int cooldown;

        AISpit(EntityWallLamprey e, int min, int max) {
            this.e = e;
            this.min = min;
            this.max = max;
            this.setMutexBits(0);
        }

        protected boolean isInRange(EntityLivingBase t) {
            double dx = t.posX - this.e.posX, dy = t.posY - this.e.posY, dz = t.posZ - this.e.posZ;
            double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            return l > 1.0E-4 && Math.acos(-dy / l) < 0.733D; // ~42 degrees from straight down
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.e.getAttackTarget();
            return this.e.getFacing() == DOWN && !this.e.isSucking() && !this.e.isMoving() && t != null && t.isEntityAlive()
                    && this.e.getEntitySenses().canSee(t) && this.isInRange(t);
        }

        @Override
        public void startExecuting() { this.cooldown = 20 + this.e.getRNG().nextInt(40); }

        @Override
        public void updateTask() {
            if (!this.e.isSucking()) {
                if (this.cooldown <= 0) {
                    this.cooldown = this.min + this.e.getRNG().nextInt(this.max - this.min + 1);
                    this.e.startSpit();
                }
                this.cooldown--;
            }
        }

        @Override
        public boolean continueExecuting() { return this.shouldExecute(); }
    }
}
