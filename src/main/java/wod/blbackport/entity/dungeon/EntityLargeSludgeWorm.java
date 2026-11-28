package wod.blbackport.entity.dungeon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.World;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.entity.EntitySmollSludge;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;
import wod.blbackport.util.WormSpline;

/**
 * 1.12 EntityLargeSludgeWorm (comes out of the decay pit): a head and 5 body parts of 0.8 blocks (0.95 apart), 60 health,
 * attack 6, speed 0.19, follow range 20, 10 experience, fire immune, voice an octave lower. Targets as the small worm.
 * While it has a target it lays tiny worm egg sacs: the sac travels along its body from head to tail in 200 ticks (stops
 * for 50 ticks after it is hurt) and is left at the tail; not when 5 sacs or 8 tiny worms are within 16 blocks (checked
 * every 30..59 ticks). A hit from an entity above 0.5 damage lets out a Smol Sludge from a random part 1 time in 6. Loot
 * 1.12 large_sludge_worm, 1..3 rolls: sludge jello (2), 1..2 slimy bones (6), 1..3 sludge balls (8).
 * Client: a Catmull-Rom spline through the parts gives the hull segments (15) and spine bones (12 per block) that
 * RenderLargeSludgeWorm draws, and the egg sac position.
 */
public class EntityLargeSludgeWorm extends EntitySludgeWorm {

    private static final int W_EGG_SAC = 20;
    public static final float HULL_OUTER = 0.58F, HULL_INNER = 0.44F;
    public static final float[][] HULL_CROSS_SECTION = {
            {-HULL_OUTER, HULL_INNER}, {-HULL_OUTER, -HULL_INNER}, {-HULL_INNER, -HULL_INNER}, {-HULL_INNER, -HULL_OUTER},
            {HULL_INNER, -HULL_OUTER}, {HULL_INNER, -HULL_INNER}, {HULL_OUTER, -HULL_INNER}, {HULL_OUTER, HULL_INNER},
            {HULL_INNER, HULL_INNER}, {HULL_INNER, HULL_OUTER}, {-HULL_INNER, HULL_OUTER}, {-HULL_INNER, HULL_INNER}};

    protected int eggSacMovementCooldown;

    // client: spline data for the renderer
    public boolean segmentsAvailable;
    public WormSpline spline;
    public final HullSegment[] segments = new HullSegment[15];
    public final List<SpineBone> bones = new ArrayList<SpineBone>();
    public double[] prevEggSacPosition, eggSacPosition;

    public EntityLargeSludgeWorm(World world) {
        super(world, false);
        this.setSize(0.8F, 0.8F);
        this.experienceValue = 10; // experienceValue
        this.isImmuneToFire = true;
    }

    @Override
    protected EntityDragonPart[] createParts() {
        EntityDragonPart[] p = new EntityDragonPart[5];
        for (int i = 0; i < p.length; i++) p[i] = new EntityDragonPart(this, "part" + (i + 1), 0.8F, 0.8F);
        return p;
    }

    @Override
    protected void initAI() {
        this.tasks.addTask(1, new EntityAIAttackMeleeBL(this, 1.0D, false, (0.8F * 2.0F) * (0.8F * 2.0F)));
        this.tasks.addTask(3, new EntityAIWander(this, 0.8D));
        this.tasks.addTask(4, new AILayEggSac(this));
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 10, true, false, new IEntitySelector() {
            @Override
            public boolean isEntityApplicable(Entity e) {
                return !(e instanceof IMob);
            }
        }));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_EGG_SAC, Float.valueOf(-1.0F));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(60.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.19D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6.0D);
    }

    @Override
    protected float getSoundPitch() { return super.getSoundPitch() * 0.5F; } // getSoundPitch

    @Override
    protected double getMaxPieceDistance() { return 0.95D; }

    public float getEggSacPercentage() { return this.dataWatcher.getWatchableObjectFloat(W_EGG_SAC); }

    public void setEggSacPercentage(float p) { this.dataWatcher.updateObject(W_EGG_SAC, Float.valueOf(p)); }

    public void startLayingEggSac() {
        if (this.getEggSacPercentage() < 0) this.setEggSacPercentage(0.00001F);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote) {
            if (this.isEntityAlive()) {
                if (this.eggSacMovementCooldown > 0) {
                    this.eggSacMovementCooldown--;
                } else if (this.getEggSacPercentage() >= 0) {
                    float p = Math.max(this.getEggSacPercentage(), 0) + 0.005F;
                    if (p >= 1.0F) {
                        EntityDragonPart tail = this.parts[this.parts.length - 1];
                        EntityTinyWormEggSac sac = new EntityTinyWormEggSac(this.worldObj);
                        sac.setLocationAndAngles(tail.posX, tail.posY, tail.posZ, 0, 0);
                        this.worldObj.spawnEntityInWorld(sac);
                        this.setEggSacPercentage(-1);
                    } else {
                        this.setEggSacPercentage(p);
                    }
                }
            }
        } else {
            this.updateSegments();
            float p = this.getEggSacPercentage();
            if (p >= 0 && this.spline != null) {
                this.prevEggSacPosition = this.eggSacPosition;
                this.eggSacPosition = this.spline.interpolate(p);
                if (this.prevEggSacPosition == null) this.prevEggSacPosition = this.eggSacPosition;
            } else {
                this.prevEggSacPosition = this.eggSacPosition = null;
            }
        }
    }

    @Override
    protected boolean damageWorm(DamageSource source, float amount) {
        this.eggSacMovementCooldown = 50;
        if (!this.worldObj.isRemote && source instanceof EntityDamageSource && this.rand.nextInt(6) == 0 && amount > 0.5F) {
            EntityDragonPart p = this.parts[this.rand.nextInt(this.parts.length)];
            EntitySmollSludge s = new EntitySmollSludge(this.worldObj);
            s.setLocationAndAngles(p.posX, p.posY, p.posZ, this.rand.nextFloat() * 360.0F, 0);
            this.worldObj.spawnEntityInWorld(s);
        }
        return super.damageWorm(source, amount);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) { // dropFewItems
        int rolls = 1 + this.rand.nextInt(3);
        for (int i = 0; i < rolls; i++) {
            int r = this.rand.nextInt(16);
            if (r < 2) this.entityDropItem(new ItemStack(BLItemRegistry.sludgeJello), 0.0F);
            else if (r < 8) this.entityDropItem(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SLIMY_BONE, 1 + this.rand.nextInt(2)), 0.0F);
            else this.entityDropItem(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SLUDGE_BALL, 1 + this.rand.nextInt(3)), 0.0F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setFloat("eggSacPercentage", this.getEggSacPercentage());
        n.setInteger("eggSacCooldown", this.eggSacMovementCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        if (n.hasKey("eggSacPercentage")) this.setEggSacPercentage(n.getFloat("eggSacPercentage"));
        this.eggSacMovementCooldown = n.getInteger("eggSacCooldown");
    }

    // ---------------------------------------------------------------- client spline (1.12 updateSegmentPositions)

    private void updateSegments() {
        this.segmentsAvailable = true;
        double ox = this.posX, oy = this.posY, oz = this.posZ;
        double[][] pts = new double[this.parts.length + 2][];
        double yaw = Math.toRadians(this.rotationYaw), pitch = Math.toRadians(this.rotationPitch);
        double lx = -Math.sin(yaw) * Math.cos(pitch), ly = -Math.sin(pitch), lz = Math.cos(yaw) * Math.cos(pitch);
        pts[0] = new double[] {this.parts[0].posX - ox + lx, this.parts[0].posY - oy + ly, this.parts[0].posZ - oz + lz};
        double[] dir = null;
        EntityDragonPart prev = null;
        for (int i = 0; i < this.parts.length; i++) {
            EntityDragonPart p = this.parts[i];
            boolean same = false;
            if (prev != null) {
                double dx = p.posX - prev.posX, dy = p.posY - prev.posY, dz = p.posZ - prev.posZ;
                double l2 = dx * dx + dy * dy + dz * dz;
                if (l2 > 0.01D) {
                    double l = Math.sqrt(l2);
                    dir = new double[] {dx / l, dy / l, dz / l};
                } else {
                    same = true;
                }
            }
            prev = p;
            double[] node = {p.posX - ox, p.posY - oy, p.posZ - oz};
            if (same && dir != null) {
                double s = 0.1D / this.parts.length * i;
                node[0] += dir[0] * s; node[1] += dir[1] * s; node[2] += dir[2] * s;
            }
            pts[i + 1] = node;
        }
        EntityDragonPart tail = this.parts[this.parts.length - 1];
        if (dir != null) pts[this.parts.length + 1] = new double[] {tail.posX - ox + dir[0], tail.posY - oy + dir[1], tail.posZ - oz + dir[2]};
        else pts[this.parts.length + 1] = new double[] {tail.posX - ox, tail.posY - oy - 0.0001D, tail.posZ - oz};

        this.spline = new WormSpline(pts, this.segments.length * 2 * 8);
        for (int i = 0; i < this.segments.length; i++) {
            if (this.segments[i] == null) this.segments[i] = new HullSegment();
            double u = i / (double) (this.segments.length - 1);
            this.segments[i].update(this.spline.interpolate(u), this.spline.derivative(u));
        }
        int n = (int) Math.ceil(this.spline.getArcLength() * 12);
        while (this.bones.size() < n) this.bones.add(new SpineBone());
        while (this.bones.size() > n) this.bones.remove(this.bones.size() - 1);
        for (int i = 0; i < this.bones.size(); i++) {
            double u = this.bones.size() > 1 ? i / (double) (this.bones.size() - 1) : 0;
            this.bones.get(i).update(this.spline.interpolate(u), this.spline.derivative(u));
        }
    }

    public static class HullSegment {
        public double[] prevPos, pos;
        public float prevYaw, yaw;
        public final float[] offsetX = new float[HULL_CROSS_SECTION.length], offsetY = new float[HULL_CROSS_SECTION.length], offsetZ = new float[HULL_CROSS_SECTION.length];

        void update(double[] p, double[] d) {
            this.prevPos = this.pos;
            this.pos = p;
            this.prevYaw = this.yaw;
            this.yaw = (float) Math.toDegrees(Math.atan2(d[2], d[0])) - 90;
            if (this.prevPos == null) {
                this.prevPos = this.pos;
                this.prevYaw = this.yaw;
            }
            while (this.yaw - this.prevYaw < -180.0F) this.prevYaw -= 360.0F;
            while (this.yaw - this.prevYaw >= 180.0F) this.prevYaw += 360.0F;
            double l = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
            if (l < 1.0E-9) l = 1;
            double dx = d[0] / l, dy = d[1] / l, dz = d[2] / l;
            // right = dir x up(0, 1, 0), up' = right x dir
            double rx = -dz, ry = 0, rz = dx;
            double rl = Math.sqrt(rx * rx + rz * rz);
            if (rl < 1.0E-9) { rx = 1; rz = 0; rl = 1; }
            rx /= rl; rz /= rl;
            double ux = ry * dz - rz * dy, uy = rz * dx - rx * dz, uz = rx * dy - ry * dx;
            double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
            if (ul < 1.0E-9) ul = 1;
            ux /= ul; uy /= ul; uz /= ul;
            for (int i = 0; i < HULL_CROSS_SECTION.length; i++) {
                float hx = HULL_CROSS_SECTION[i][0], hy = HULL_CROSS_SECTION[i][1];
                this.offsetX[i] = (float) (rx * hx + ux * hy);
                this.offsetY[i] = (float) (ry * hx + uy * hy);
                this.offsetZ[i] = (float) (rz * hx + uz * hy);
            }
        }
    }

    public static class SpineBone {
        public double[] prevPos, pos;
        public float prevYaw, yaw;

        void update(double[] p, double[] d) {
            this.prevPos = this.pos;
            this.pos = p;
            this.prevYaw = this.yaw;
            this.yaw = -(float) Math.toDegrees(Math.atan2(d[2], d[0])) + 90;
            if (this.prevPos == null) {
                this.prevPos = this.pos;
                this.prevYaw = this.yaw;
            }
            while (this.yaw - this.prevYaw < -180.0F) this.prevYaw -= 360.0F;
            while (this.yaw - this.prevYaw >= 180.0F) this.prevYaw += 360.0F;
        }
    }

    /** 1.12 AILayEggSac. */
    public static class AILayEggSac extends EntityAIBase {
        private final EntityLargeSludgeWorm worm;
        private int cooldown = 30;

        public AILayEggSac(EntityLargeSludgeWorm worm) {
            this.worm = worm;
            this.setMutexBits(0); // setMutexBits
        }

        @Override
        public boolean shouldExecute() { // shouldExecute
            if (!this.worm.isEntityAlive() || this.worm.getAttackTarget() == null || this.worm.getEggSacPercentage() >= 0) return false;
            if (this.cooldown-- > 0) return false;
            int sacs = this.worm.worldObj.getEntitiesWithinAABB(EntityTinyWormEggSac.class, this.worm.boundingBox.expand(16, 16, 16)).size();
            int tiny = this.worm.worldObj.getEntitiesWithinAABB(EntityTinySludgeWorm.class, this.worm.boundingBox.expand(16, 16, 16)).size();
            if (sacs < 5 && tiny < 8) {
                this.cooldown = 30 + this.worm.rand.nextInt(30);
                return true;
            }
            this.cooldown = 10 + this.worm.rand.nextInt(20);
            return false;
        }

        @Override
        public void startExecuting() { this.worm.startLayingEggSac(); } // startExecuting

        @Override
        public boolean continueExecuting() { return false; } // continueExecuting
    }
}
