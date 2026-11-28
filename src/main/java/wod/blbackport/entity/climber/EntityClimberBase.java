package wod.blbackport.entity.climber;

import cpw.mods.fml.relauncher.ReflectionHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.util.V3;

/**
 * Port of the 1.12 EntityClimberBase (Stalker, Swarm): walks on floors, walls and ceilings. The movement is the 1.12
 * one (travel: sticking force towards the closest surface, movement projected onto the surface, re-attaching around
 * edges; the model orientation from a smoothed closest surface point, BoxSmoothing). The 1.12 pathfinding
 * (ObstructionAwarePathNavigateClimber on the 1.12 node processors, which 1.7.10 does not have) is replaced by
 * ClimberNavigator: an A* over air blocks next to any solid face. Navigator and move helper are put into the private
 * fields of EntityLiving, so the vanilla AI tasks use them.
 */
public abstract class EntityClimberBase extends EntityCreature implements IEntityBL {

    public double prevStickingOffsetX, prevStickingOffsetY, prevStickingOffsetZ;
    public double stickingOffsetX, stickingOffsetY, stickingOffsetZ;

    public V3 orientationNormal = new V3(0, 1, 0);
    public V3 prevOrientationNormal = new V3(0, 1, 0);

    protected float collisionsInclusionRange = 2.0f;
    protected float collisionsSmoothingRange = 1.25f;

    protected V3 attachedSides = V3.ZERO;
    protected V3 prevAttachedSides = V3.ZERO;

    protected final ClimberNavigator climberNavigator;
    protected final ClimberMoveHelper climberMoveHelper;

    private static final int[][] FACINGS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}}; // D U N S W E

    public EntityClimberBase(World world) {
        super(world);
        this.setSize(0.85F, 0.85F);
        this.climberNavigator = new ClimberNavigator(this, world);
        this.climberMoveHelper = new ClimberMoveHelper(this);
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, this.climberNavigator, "field_70699_by", "navigator");
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, this.climberMoveHelper, "field_70765_h", "moveHelper");
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    public ClimberNavigator getClimberNavigator() {
        return this.climberNavigator;
    }

    // --- pathing hooks (1.12 IPathObstructionAwareEntity / getPathingMalus / isPathNodeAllowed) ---

    /** Extra cost of a path node; negative = not allowed. */
    public float getPathingMalus(int x, int y, int z) {
        return 0.0f;
    }

    public boolean isPathNodeAllowed(int x, int y, int z) {
        return true;
    }

    /** Block a path to this entity goes to (1.12 getPathToEntityLiving override point). */
    public int[] getPathTargetFor(net.minecraft.entity.Entity target) {
        return new int[]{MathHelper.floor_double(target.posX), MathHelper.floor_double(target.boundingBox.minY + 0.1D),
                MathHelper.floor_double(target.posZ)};
    }

    public float getMovementSpeed() {
        IAttributeInstance attribute = this.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        return attribute != null ? (float) attribute.getAttributeValue() : 1.0f;
    }

    // --- 1.12 getWalkingSide ---

    /** @return {facing index (0 D, 1 U, 2 N, 3 S, 4 W, 5 E), weighting vector} */
    public Object[] getWalkingSide() {
        int avoidFacing = -1;
        PathEntity path = this.climberNavigator.getPath();
        if (path != null) {
            int index = path.getCurrentPathIndex();
            if (index < path.getCurrentPathLength()) {
                PathPoint point = path.getPathPointFromIndex(index);
                double maxDist = 0;
                for (int f = 0; f < 6; f++) {
                    int[] o = FACINGS[f];
                    double posEntity = Math.abs(o[0]) * this.posX + Math.abs(o[1]) * this.posY + Math.abs(o[2]) * this.posZ;
                    double posPath = Math.abs(o[0]) * point.xCoord + Math.abs(o[1]) * point.yCoord + Math.abs(o[2]) * point.zCoord;
                    double distSigned = posPath + 0.5f - posEntity;
                    if (distSigned * (o[0] + o[1] + o[2]) > 0) {
                        double dist = Math.abs(distSigned) - (o[1] == 0 ? this.width / 2 : (f == 0 ? 0 : this.height));
                        if (dist > maxDist) {
                            maxDist = dist;
                            avoidFacing = dist < 1.732f ? (f ^ 1) : -1; // opposite facing
                        }
                    }
                }
            }
        }
        AxisAlignedBB entityBox = this.boundingBox;
        double closestFacingDst = Double.MAX_VALUE;
        int closestFacing = -1;
        V3 weighting = V3.ZERO;
        float stickingDistance = this.moveForward != 0 ? 1.5f : 0.1f; // moveForward
        for (int f = 0; f < 6; f++) {
            if (avoidFacing == f) continue;
            int[] o = FACINGS[f];
            AxisAlignedBB probe = entityBox.copy().expand(0.2D, 0.2D, 0.2D)
                    .addCoord(o[0] * stickingDistance, o[1] * stickingDistance, o[2] * stickingDistance);
            List<AxisAlignedBB> boxes = this.collisionBoxes(probe);
            double closestDst = Double.MAX_VALUE;
            for (AxisAlignedBB box : boxes) {
                if (o[0] != 0) closestDst = Math.min(closestDst, Math.abs(box.calculateXOffset(entityBox, o[0] * stickingDistance)));
                else if (o[1] != 0) closestDst = Math.min(closestDst, Math.abs(box.calculateYOffset(entityBox, o[1] * stickingDistance)));
                else closestDst = Math.min(closestDst, Math.abs(box.calculateZOffset(entityBox, o[2] * stickingDistance)));
            }
            if (closestDst < closestFacingDst) {
                closestFacingDst = closestDst;
                closestFacing = f;
            }
            if (closestDst < Double.MAX_VALUE) {
                weighting = weighting.add(new V3(o[0], o[1], o[2]).scale(1 - Math.min(closestDst, stickingDistance) / stickingDistance));
            }
        }
        if (closestFacing < 0) return new Object[]{0, new V3(0, -1, 0)};
        return new Object[]{closestFacing, weighting.normalize().add(0, -0.001f, 0).normalize()};
    }

    /**
     * Collision boxes of blocks only (1.7.10 getCollidingBoundingBoxes also returns entity boxes and reuses its list).
     * 1.12 getCollisionBoxes includes entity collision boxes (boats, shulkers), almost always none.
     */
    protected List<AxisAlignedBB> collisionBoxes(AxisAlignedBB area) {
        List<AxisAlignedBB> out = new ArrayList<AxisAlignedBB>();
        int x0 = MathHelper.floor_double(area.minX), x1 = MathHelper.floor_double(area.maxX + 1.0D);
        int y0 = MathHelper.floor_double(area.minY), y1 = MathHelper.floor_double(area.maxY + 1.0D);
        int z0 = MathHelper.floor_double(area.minZ), z1 = MathHelper.floor_double(area.maxZ + 1.0D);
        for (int x = x0; x < x1; x++) {
            for (int z = z0; z < z1; z++) {
                if (!this.worldObj.blockExists(x, 64, z)) continue; // blockExists
                for (int y = y0 - 1; y < y1; y++) {
                    Block b = this.worldObj.getBlock(x, y, z);
                    b.addCollisionBoxesToList(this.worldObj, x, y, z, area, out, this); // addCollisionBoxesToList
                }
            }
        }
        return out;
    }

    // --- 1.12 Orientation ---

    public static class Orientation {
        public final V3 normal, forward, up, right;
        public final float forwardComponent, upComponent, rightComponent, yaw, pitch;

        Orientation(V3 normal, V3 forward, V3 up, V3 right, float fc, float uc, float rc, float yaw, float pitch) {
            this.normal = normal;
            this.forward = forward;
            this.up = up;
            this.right = right;
            this.forwardComponent = fc;
            this.upComponent = uc;
            this.rightComponent = rc;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public V3 getForward(float yaw, float pitch) {
            float cosYaw = MathHelper.cos(yaw * 0.017453292F), sinYaw = MathHelper.sin(yaw * 0.017453292F);
            float cosPitch = -MathHelper.cos(-pitch * 0.017453292F), sinPitch = MathHelper.sin(-pitch * 0.017453292F);
            return this.right.scale(sinYaw * cosPitch).add(this.up.scale(sinPitch)).add(this.forward.scale(cosYaw * cosPitch));
        }
    }

    public Orientation getOrientation(float pt) {
        V3 n = this.prevOrientationNormal.add(this.orientationNormal.sub(this.prevOrientationNormal).scale(pt));
        float fwd = (float) n.z, up = (float) n.y, right = (float) n.x;
        float yaw = (float) Math.toDegrees(Math.atan2(right, fwd));
        V3 fwdAxis = new V3(Math.sin(Math.toRadians(yaw)), 0, Math.cos(Math.toRadians(yaw)));
        V3 rightAxis = new V3(Math.sin(Math.toRadians(yaw - 90)), 0, Math.cos(Math.toRadians(yaw - 90)));
        fwd = (float) fwdAxis.dot(n);
        up = (float) n.y;
        right = (float) rightAxis.dot(n);
        float pitch = (float) Math.toDegrees(Math.atan2(fwd, up)) * Math.signum(fwd);
        double[] m = Mat3.identity();
        m = Mat3.mul(m, Mat3.rot(Math.toRadians(yaw), 0, 1, 0));
        m = Mat3.mul(m, Mat3.rot(Math.toRadians(pitch), 1, 0, 0));
        m = Mat3.mul(m, Mat3.rot(Math.toRadians(Math.signum(0.1f - up) * yaw), 0, 1, 0));
        return new Orientation(n, Mat3.apply(m, new V3(0, 0, -1)), Mat3.apply(m, new V3(0, 1, 0)), Mat3.apply(m, new V3(1, 0, 0)), fwd, up, right, yaw, pitch);
    }

    /** 3x3 rotation matrices (thebetweenlands.util.Matrix with rotations only). */
    static final class Mat3 {
        static double[] identity() { return new double[]{1, 0, 0, 0, 1, 0, 0, 0, 1}; }

        static double[] rot(double a, double x, double y, double z) {
            double c = Math.cos(a), s = Math.sin(a), t = 1 - c;
            return new double[]{t * x * x + c, t * x * y - s * z, t * x * z + s * y,
                    t * x * y + s * z, t * y * y + c, t * y * z - s * x,
                    t * x * z - s * y, t * y * z + s * x, t * z * z + c};
        }

        static double[] mul(double[] a, double[] b) {
            double[] r = new double[9];
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
            return r;
        }

        static V3 apply(double[] m, V3 v) {
            return new V3(m[0] * v.x + m[1] * v.y + m[2] * v.z, m[3] * v.x + m[4] * v.y + m[5] * v.z, m[6] * v.x + m[7] * v.y + m[8] * v.z);
        }
    }

    protected boolean canAttachToWalls() {
        return !this.isInWater(); // isInWater
    }

    protected void updateOffsetsAndOrientation() {
        V3 p = V3.pos(this);
        V3 s = p.add(0, this.height / 2, 0);
        float r = this.collisionsInclusionRange;
        List<AxisAlignedBB> boxes = this.collisionBoxes(AxisAlignedBB.getBoundingBox(s.x - r, s.y - r, s.z - r, s.x + r, s.y + r, s.z + r));
        this.prevOrientationNormal = this.orientationNormal;
        this.prevStickingOffsetX = this.stickingOffsetX;
        this.prevStickingOffsetY = this.stickingOffsetY;
        this.prevStickingOffsetZ = this.stickingOffsetZ;
        V3[] closest = null;
        if (this.canAttachToWalls()) closest = BoxSmoothing.findClosestSmoothPoint(boxes, this.collisionsSmoothingRange, 1.0f, 0.005f, 20, 0.05f, s);
        if (closest != null) {
            this.stickingOffsetX = MathHelper.clamp_double(closest[0].x - p.x, -this.width / 2, this.width / 2);
            this.stickingOffsetY = MathHelper.clamp_double(closest[0].y - p.y, 0, this.height);
            this.stickingOffsetZ = MathHelper.clamp_double(closest[0].z - p.z, -this.width / 2, this.width / 2);
            this.orientationNormal = closest[1];
        } else {
            this.stickingOffsetX *= 0.6f;
            this.stickingOffsetY = this.stickingOffsetY + (0.4f - this.stickingOffsetY) * 0.6f;
            this.stickingOffsetZ *= 0.6f;
            this.orientationNormal = new V3(this.orientationNormal.x * 0.6f, this.orientationNormal.y + (1.0f - this.orientationNormal.y) * 0.4f,
                    this.orientationNormal.z * 0.6f).normalize();
        }
    }

    public V3 getStickingForce(Object[] walkingSide) {
        return ((V3) walkingSide[1]).scale(0.08f);
    }

    private double[] saveState() {
        AxisAlignedBB b = this.boundingBox;
        return new double[]{this.posX, this.posY, this.posZ, this.motionX, this.motionY, this.motionZ,
                b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ};
    }

    private void restoreState(double[] st) {
        this.boundingBox.setBounds(st[6], st[7], st[8], st[9], st[10], st[11]); // setBounds
        this.posX = st[0];
        this.posY = st[1];
        this.posZ = st[2];
        this.motionX = st[3];
        this.motionY = st[4];
        this.motionZ = st[5];
    }

    /** 1.12 travel(strafe, vertical, forward). */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // moveEntityWithHeading
        Orientation orientation = this.getOrientation(1);
        V3 forwardVector = orientation.getForward(this.rotationYaw, 0);
        V3 upVector = orientation.getForward(this.rotationYaw, -90);
        if (this.isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
        } else if (!this.worldObj.isRemote) {
            Object[] walkingSide = this.getWalkingSide();
            V3 stickingForce = this.getStickingForce(walkingSide);
            if (forward != 0) {
                float slipperiness = 0.91f;
                if (this.onGround) slipperiness = this.slipperinessAt((Integer) walkingSide[0]) * 0.91f;
                float friction = forward * 0.16277136F / (slipperiness * slipperiness * slipperiness);
                float f = forward * forward;
                if (f >= 1.0E-4F) {
                    f = Math.max(MathHelper.sqrt_float(f), 1.0f);
                    f = friction / f;
                    V3 forwardOffset = forwardVector.scale(forward * f);
                    double px = this.posX, py = this.posY, pz = this.posZ;
                    double[] st = this.saveState();
                    this.moveEntity(forwardOffset.x, forwardOffset.y, forwardOffset.z); // probe movement
                    V3 movementDir = new V3(this.posX - px, this.posY - py, this.posZ - pz).normalize();
                    this.restoreState(st);
                    V3 probe = new V3(Math.abs(movementDir.x) < 0.001D ? -Math.signum(upVector.x) : 0, Math.abs(movementDir.y) < 0.001D ? -Math.signum(upVector.y) : 0,
                            Math.abs(movementDir.z) < 0.001D ? -Math.signum(upVector.z) : 0).normalize().scale(0.0001D);
                    this.moveEntity(probe.x, probe.y, probe.z); // probe collision normal
                    V3 collisionNormal = new V3(Math.abs(this.posX - px - probe.x) > 0.000001D ? Math.signum(-probe.x) : 0,
                            Math.abs(this.posY - py - probe.y) > 0.000001D ? Math.signum(-probe.y) : 0,
                            Math.abs(this.posZ - pz - probe.z) > 0.000001D ? Math.signum(-probe.z) : 0).normalize();
                    this.restoreState(st);
                    V3 surfaceMovementDir = movementDir.sub(collisionNormal.scale(collisionNormal.dot(movementDir))).normalize();
                    boolean isInnerCorner = Math.abs(collisionNormal.x) + Math.abs(collisionNormal.y) + Math.abs(collisionNormal.z) > 1.0001f;
                    if (!isInnerCorner) movementDir = surfaceMovementDir;
                    stickingForce = stickingForce.sub(surfaceMovementDir.scale(surfaceMovementDir.normalize().dot(stickingForce)));
                    float moveSpeed = forward * f;
                    this.motionX += movementDir.x * moveSpeed;
                    this.motionY += movementDir.y * moveSpeed;
                    this.motionZ += movementDir.z * moveSpeed;
                }
            }
            this.motionX += stickingForce.x;
            this.motionY += stickingForce.y;
            this.motionZ += stickingForce.z;
            double px = this.posX, py = this.posY, pz = this.posZ;
            double mx = this.motionX, my = this.motionY, mz = this.motionZ;
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.prevAttachedSides = this.attachedSides;
            this.attachedSides = new V3(this.posX == px ? -Math.signum(mx) : 0, this.posY == py ? -Math.signum(my) : 0,
                    this.posZ == pz ? -Math.signum(mz) : 0);
            boolean detachedX = this.attachedSides.x != this.prevAttachedSides.x;
            boolean detachedY = this.attachedSides.y != this.prevAttachedSides.y;
            boolean detachedZ = this.attachedSides.z != this.prevAttachedSides.z;
            if (detachedX || detachedY || detachedZ) {
                this.moveEntity(detachedX ? -this.prevAttachedSides.x * 0.25f : 0, detachedY ? -this.prevAttachedSides.y * 0.25f : 0,
                        detachedZ ? -this.prevAttachedSides.z * 0.25f : 0);
                V3 axis = this.prevAttachedSides.normalize();
                V3 attachVector = upVector.scale(-1);
                attachVector = attachVector.sub(axis.scale(axis.dot(attachVector))).normalize();
                double attachDst = MathHelper.sqrt_double(mx * mx + my * my + mz * mz) + 0.1f;
                double[] st = this.saveState();
                for (int i = 0; i < 10 && !this.onGround; i++) {
                    this.moveEntity(attachVector.x * attachDst, attachVector.y * attachDst, attachVector.z * attachDst);
                }
                if (!this.onGround) this.restoreState(st);
                this.motionX = this.motionY = this.motionZ = 0;
            }
            float slipperiness = 0.91f;
            if (this.onGround) {
                this.fallDistance = 0; // fallDistance
                slipperiness = this.slipperinessAt((Integer) walkingSide[0]) * 0.91F;
            }
            V3 motion = new V3(this.motionX, this.motionY, this.motionZ);
            V3 orthogonal = upVector.scale(upVector.dot(motion));
            V3 tangential = motion.sub(orthogonal);
            this.motionX = tangential.x * slipperiness + orthogonal.x * 0.98f;
            this.motionY = tangential.y * slipperiness + orthogonal.y * 0.98f;
            this.motionZ = tangential.z * slipperiness + orthogonal.z * 0.98f;
        }
        this.updateOffsetsAndOrientation();
        orientation = this.getOrientation(1);
        float rx = (float) orientation.forward.dot(forwardVector);
        float ry = (float) orientation.right.dot(forwardVector);
        this.rotationYaw = MathHelper.wrapAngleTo180_float(270.0f - (float) Math.toDegrees(Math.atan2(rx, ry))); // wrapAngleTo180
        this.prevLimbSwingAmount = this.limbSwingAmount; // prevLimbSwingAmount = limbSwingAmount
        double tx = this.posX - this.prevPosX, ty = this.posY - this.prevPosY, tz = this.posZ - this.prevPosZ;
        float traveled = Math.min(MathHelper.sqrt_double(tx * tx + ty * ty + tz * tz) * 4.0f, 1.0f);
        this.limbSwingAmount += (traveled - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    private float slipperinessAt(int facing) {
        int[] o = FACINGS[facing];
        int x = MathHelper.floor_double(this.posX) + o[0], y = MathHelper.floor_double(this.posY) + o[1], z = MathHelper.floor_double(this.posZ) + o[2];
        return this.worldObj.getBlock(x, y, z).slipperiness;
    }

    /** 1.12 move override: stop vertical motion when blocked, onGround = any collision. */
    @Override
    public void moveEntity(double x, double y, double z) { // moveEntity
        double py = this.posY;
        super.moveEntity(x, y, z);
        if (Math.abs(this.posY - py - y) > 0.000001D) this.motionY = 0.0D;
        this.onGround = this.isCollided; // onGround = isCollided
    }

    @Override
    protected void fall(float distance) { // fall: climbers take no fall damage (getMaxFallHeight 0 in 1.12, Stalker overrides fall)
    }

    @Override
    public boolean isOnLadder() { // isOnLadder: no vanilla ladder handling
        return false;
    }
}
