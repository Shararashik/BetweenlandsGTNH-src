package wod.blbackport.entity.dungeon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.DecayPitBlocks;
import wod.blbackport.entity.spirit.EntityRootGrabber;

/**
 * 1.12 EntityDecayPitTarget: the target hanging over the decay pit (5 x 5, starts 8 blocks above the control block).
 * Sixteen shields circle it at 2.825 blocks (odd ones one way, even ones the other way, bobbing up and down), inside them
 * four targets (north, east, south, west, 2 x 2 each). A hit on a target (melee or arrow) that does not pass through a
 * shield (ray from the attacker's eyes along its look, from an arrow along its motion, 3 blocks, against the 1.2 x 1.2
 * shield squares) turns it off (beam_activate); with all four off the target drops by one block (8 units of 1/128 a
 * tick, 16 ticks, plug_hit), and the targets come back on. A blocked hit raises it slowly (1/128 a tick) by one block,
 * and an indirect hit (arrow) also sends a root grabber under the shooter if it stands on something (1.12: a chain
 * variant of the grabber, here the roots of the spirit tree). Every 400 ticks without a recent hit it rises one block.
 * Its depth (progress 0..768, 128 = 1 block) sets the control's spawn type (0..5 every 128); at 640 (5 blocks down)
 * the chains break and the target is gone, the control then drops the plug (DecayPitBlocks). It moves the hanging
 * chain (length) and the four ground chains (links) with it. Explosions do nothing; it cannot be pushed.
 * Parts: EntityDragonPart subclasses (Part), solid for other entities; shields cannot be hit directly (canBeCollidedWith
 * false), the targets and the bottom can. The 1.12 dummy entities for the parts are not needed in 1.7.10 (WorldServer
 * registers the part ids, FML shifts them on the client).
 */
public class EntityDecayPitTarget extends Entity implements IEntityMultiPart {

    public static final byte EVENT_ATTACK_BLOCKED = 80, EVENT_ATTACK_DAMAGE = 81;
    public static final int MAX_PROGRESS = 768, MIN_PROGRESS = 0;
    public static final float MOVE_UNIT = 0.0078125F;
    private static final int W_ANIM = 16, W_RAISING = 17, W_MOVING = 18, W_SLOW = 19, W_PROGRESS = 20, W_TARGETS = 21;

    public float animationTicksPrev;
    public int animationTicksChain, animationTicksChainPrev;
    public final Part[] parts;
    public final Part[] shields = new Part[16];
    public final Part targetNorth, targetEast, targetSouth, targetWest, bottom;
    public int attackDamageTicks;
    public final int[] beamTransparencyTicks = new int[4]; // E, W, S, N as in 1.12

    public EntityDecayPitTarget(World world) {
        super(world);
        this.setSize(5.0F, 5.0F);
        this.ignoreFrustumCheck = true; // ignoreFrustumCheck
        List<Part> list = new ArrayList<Part>();
        for (int i = 0; i < 16; i++) list.add(this.shields[i] = new Part(this, "part" + (i + 1), 1.0F, 1.0F, true));
        list.add(this.targetNorth = new Part(this, "target_north", 2.0F, 2.0F, false));
        list.add(this.targetEast = new Part(this, "target_east", 2.0F, 2.0F, false));
        list.add(this.targetSouth = new Part(this, "target_south", 2.0F, 2.0F, false));
        list.add(this.targetWest = new Part(this, "target_west", 2.0F, 2.0F, false));
        list.add(this.bottom = new Part(this, "bottom", 3.0F, 1.0F, false));
        this.parts = list.toArray(new Part[list.size()]);
    }

    @Override
    protected void entityInit() { // entityInit
        this.dataWatcher.addObject(W_ANIM, Float.valueOf(0));
        this.dataWatcher.addObject(W_RAISING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_MOVING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_SLOW, Byte.valueOf((byte) 1));
        this.dataWatcher.addObject(W_PROGRESS, Integer.valueOf(0));
        this.dataWatcher.addObject(W_TARGETS, Byte.valueOf((byte) 15));
    }

    // ---------------------------------------------------------------- data

    private boolean flag(int id) { return this.dataWatcher.getWatchableObjectByte(id) != 0; }

    private void flag(int id, boolean v) { this.dataWatcher.updateObject(id, Byte.valueOf((byte) (v ? 1 : 0))); }

    public boolean isRaising() { return this.flag(W_RAISING); }
    public void setRaising(boolean v) { this.flag(W_RAISING, v); }
    public boolean isMoving() { return this.flag(W_MOVING); }
    public void setMoving(boolean v) { this.flag(W_MOVING, v); }
    public boolean isSlow() { return this.flag(W_SLOW); }
    public void setSlow(boolean v) { this.flag(W_SLOW, v); }
    public int getProgress() { return this.dataWatcher.getWatchableObjectInt(W_PROGRESS); }
    public void setProgress(int p) { this.dataWatcher.updateObject(W_PROGRESS, Integer.valueOf(p)); }
    public float getAnimationTicks() { return this.dataWatcher.getWatchableObjectFloat(W_ANIM); }

    /** Target bits: 1 north, 2 east, 4 south, 8 west. */
    public boolean isTargetActive(int bit) { return (this.dataWatcher.getWatchableObjectByte(W_TARGETS) & bit) != 0; }

    private void setTargetActive(int bit, boolean on) {
        int t = this.dataWatcher.getWatchableObjectByte(W_TARGETS);
        this.dataWatcher.updateObject(W_TARGETS, Byte.valueOf((byte) (on ? t | bit : t & ~bit)));
    }

    private boolean allTargetsHit() { return this.dataWatcher.getWatchableObjectByte(W_TARGETS) == 0; }

    // ---------------------------------------------------------------- update

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        if (this.attackDamageTicks > 0) this.attackDamageTicks--;

        boolean movingDown = this.isMoving() && !this.isSlow();
        int[] bits = {2, 8, 4, 1}; // 1.12 beam order: E, W, S, N
        for (int i = 0; i < 4; i++) {
            if (this.isTargetActive(bits[i]) && !movingDown) this.beamTransparencyTicks[i] = Math.min(15, this.beamTransparencyTicks[i] + 1);
            else this.beamTransparencyTicks[i] = Math.max(0, this.beamTransparencyTicks[i] - 1);
        }

        float anim = this.getAnimationTicks();
        this.animationTicksPrev = anim;
        this.animationTicksChainPrev = this.animationTicksChain;
        if (!this.worldObj.isRemote) this.dataWatcher.updateObject(W_ANIM, Float.valueOf(anim + 1 >= 360.0F ? 0.0F : anim + 1));
        while (anim - this.animationTicksPrev < -180.0F) this.animationTicksPrev -= 360.0F;
        while (anim - this.animationTicksPrev >= 180.0F) this.animationTicksPrev += 360.0F;

        for (Part p : this.parts) p.onUpdate(); // prev positions and rotations

        this.placeParts(anim);

        if (this.isMoving()) {
            this.animationTicksChain += this.isSlow() ? 1 : 8;
            DecayPitBlocks.TileHangingChain hanging = this.getHangingChain();
            if (hanging != null) hanging.progress = this.getProgress();
            List<DecayPitBlocks.TileGroundChain> grounds = this.getGroundChains();
            if (!this.isRaising() && this.getProgress() < MAX_PROGRESS) {
                this.setPosition(this.posX, this.posY - MOVE_UNIT * 8, this.posZ);
                this.setProgress(this.getProgress() + 8);
                if (hanging != null) { hanging.moving = true; hanging.slow = false; }
                for (DecayPitBlocks.TileGroundChain c : grounds) { c.raising = true; c.moving = true; c.slow = false; }
            }
            if (this.isRaising() && this.getProgress() > MIN_PROGRESS) {
                this.setPosition(this.posX, this.posY + MOVE_UNIT, this.posZ);
                this.setProgress(this.getProgress() - 1);
                if (hanging != null) { hanging.moving = true; hanging.slow = true; }
                for (DecayPitBlocks.TileGroundChain c : grounds) { c.raising = false; c.moving = true; c.slow = true; }
            }
        }
        if (this.animationTicksChainPrev >= 128) {
            this.animationTicksChain = this.animationTicksChainPrev = 0;
            if (!this.worldObj.isRemote) this.setMoving(false);
        }
        if (!this.worldObj.isRemote) {
            if (this.getProgress() > MAX_PROGRESS) this.setProgress(MAX_PROGRESS);
            if (this.getProgress() < MIN_PROGRESS) this.setProgress(MIN_PROGRESS);
            if (this.getProgress() > MIN_PROGRESS && this.worldObj.getTotalWorldTime() % 400 == 0 && this.attackDamageTicks == 0) this.moveUp();

            DecayPitBlocks.TileControl control = this.getControl();
            if (control != null && this.worldObj.getTotalWorldTime() % 10 == 0) {
                int type = Math.min(5, this.getProgress() / 128);
                if (control.spawnType != type) {
                    control.spawnType = type;
                    control.markDirty(); // markDirty
                }
            }
            if (control != null && control.spawnType == 5) {
                DecayPitBlocks.TileHangingChain hanging = this.getHangingChain();
                if (hanging != null) {
                    hanging.broken = true;
                    hanging.moving = true;
                    hanging.slow = false;
                    hanging.updateBlock();
                }
                for (DecayPitBlocks.TileGroundChain c : this.getGroundChains()) {
                    c.broken = true;
                    c.raising = false;
                    c.moving = true;
                    c.slow = false;
                    c.updateBlock();
                }
                this.setDead();
            }
        }
    }

    private void placeParts(float anim) {
        for (int i = 0; i < 16; i++) {
            float a = (i & 1) == 0 ? anim + 22.5F * i : -anim + 22.5F * i;
            if (i == 7) a = -anim + 157.0F; // 1.12 uses 157 for the eighth shield
            this.placeShield(a, this.shields[i], (i & 1) == 0);
        }
        this.targetNorth.setPosition(this.posX, this.posY + 3, this.posZ - 0.75D);
        this.targetEast.setPosition(this.posX + 0.75D, this.posY + 3, this.posZ);
        this.targetSouth.setPosition(this.posX, this.posY + 3, this.posZ + 0.75D);
        this.targetWest.setPosition(this.posX - 0.75D, this.posY + 3, this.posZ);
        this.bottom.setPosition(this.posX, this.posY, this.posZ);
    }

    private void placeShield(float angle, Part shield, boolean odd) {
        double a = Math.toRadians(angle);
        double ox = -Math.sin(a) * 2.825D, oz = Math.cos(a) * 2.825D;
        float wobble = MathHelper.sin(angle * 0.14F) * 1.2F;
        if (!odd) wobble = -wobble;
        if (wobble < 0) wobble = 0;
        shield.setPosition(this.posX + ox, this.posY + 3 + this.targetNorth.height / 2.0D - shield.height + wobble, this.posZ + oz);
        shield.rotationYaw = angle + 180.0F;
        while (shield.rotationYaw - shield.prevRotationYaw < -180.0F) shield.prevRotationYaw -= 360.0F;
        while (shield.rotationYaw - shield.prevRotationYaw >= 180.0F) shield.prevRotationYaw += 360.0F;
    }

    // ---------------------------------------------------------------- damage

    @Override
    public boolean attackEntityFrom(DamageSource s, float d) { return false; }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float damage) { // attackEntityFromPart
        if (source.isExplosion()) return false; // isExplosion
        boolean blocked = false;
        if (source instanceof EntityDamageSource) {
            Entity direct = source.getSourceOfDamage(), owner = source.getEntity(); // getSourceOfDamage, getEntity
            Entity attacker = direct != null ? direct : owner;
            if (attacker == null) {
                blocked = true;
            } else {
                double ex = attacker.posX, ey = attacker.posY + attacker.getEyeHeight(), ez = attacker.posZ;
                double rx, ry, rz;
                if (attacker instanceof EntityLivingBase) {
                    Vec3 look = attacker.getLookVec();
                    rx = look.xCoord; ry = look.yCoord; rz = look.zCoord;
                } else {
                    double l = Math.sqrt(attacker.motionX * attacker.motionX + attacker.motionY * attacker.motionY + attacker.motionZ * attacker.motionZ);
                    if (l < 1.0E-6) l = 1;
                    rx = attacker.motionX / l; ry = attacker.motionY / l; rz = attacker.motionZ / l;
                    // an arrow hits from its position before this tick's move, as in 1.12
                }
                blocked = this.rayTraceShields(ex, ey, ez, rx, ry, rz) != null;
            }
        }
        int bit = part == this.targetNorth ? 1 : part == this.targetEast ? 2 : part == this.targetSouth ? 4 : part == this.targetWest ? 8 : 0;
        if (!this.worldObj.isRemote) {
            String name = bit == 1 ? "north" : bit == 2 ? "east" : bit == 4 ? "south" : bit == 8 ? "west" : part == this.bottom ? "bottom" : "shield";
            Entity src = source.getSourceOfDamage();
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Decay pit target hit: %s %s by %s, targets on before the hit: %s, depth %d/%d",
                    name, blocked ? "BLOCKED by a shield" : "ok", src == null ? source.getDamageType() : src.getCommandSenderName(),
                    Integer.toBinaryString(this.dataWatcher.getWatchableObjectByte(W_TARGETS)), this.getProgress(), MAX_PROGRESS);
        }
        if (bit != 0 && !blocked) {
            if (!this.worldObj.isRemote) {
                if (this.isTargetActive(bit)) {
                    this.setTargetActive(bit, false);
                    this.worldObj.playSoundAtEntity(part, WoDBetweenlandsBackport.MODID + ":beam.activate", 0.5F, 1.0F); // playSoundAtEntity
                }
                if (this.allTargetsHit()) this.moveDown();
                this.attackDamageTicks = 40;
                this.worldObj.setEntityState(this, EVENT_ATTACK_DAMAGE);
            }
            return true;
        }
        if (blocked) {
            if (!this.worldObj.isRemote) {
                if (source instanceof EntityDamageSourceIndirect) {
                    Entity shooter = source.getEntity();
                    if (shooter != null) {
                        int x = MathHelper.floor_double(shooter.posX), y = MathHelper.floor_double(shooter.boundingBox.minY) - 1, z = MathHelper.floor_double(shooter.posZ);
                        if (!this.worldObj.isAirBlock(x, y, z)) {
                            EntityRootGrabber g = new EntityRootGrabber(this.worldObj);
                            g.setPosition(new int[] {x, y, z}, 40);
                            g.setLow(true); // 0.86 (author): the roots close round the legs, not over the head
                            this.worldObj.spawnEntityInWorld(g);
                        }
                    }
                }
                this.moveUp();
                this.worldObj.playSoundAtEntity(part, "random.anvil_land", 0.4F, 1.8F); // not in 1.12: a clang on a blocked hit
                this.worldObj.setEntityState(this, EVENT_ATTACK_BLOCKED);
            }
            return false;
        }
        return false;
    }

    /** The shield the ray (from p along dir, 3 blocks) passes through, or null. */
    public Part rayTraceShields(double px, double py, double pz, double dx, double dy, double dz) {
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1.0E-6) return null;
        dx = dx / l * 3; dy = dy / l * 3; dz = dz / l * 3;
        float size = 0.6F;
        for (Part s : this.shields) {
            double cx = s.posX, cy = s.posY + s.height / 2, cz = s.posZ;
            double yaw = Math.toRadians(s.rotationYaw);
            double nx = -Math.sin(yaw), nz = Math.cos(yaw); // shield normal (its look direction)
            double tx = Math.cos(yaw), tz = Math.sin(yaw);   // across the shield
            double rx = px - cx, ry = py - cy, rz = pz - cz;
            double pn = rx * nx + rz * nz, dn = dx * nx + dz * nz;
            if (Math.abs(dn) < 1.0E-6) continue;
            double t = -pn / dn;
            if (t < 0 || t > 1) continue;
            double hx = rx + dx * t, hy = ry + dy * t, hz = rz + dz * t;
            double u = hx * tx + hz * tz;
            if (Math.abs(u) <= size && Math.abs(hy) <= size) return s;
        }
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        if (id == EVENT_ATTACK_DAMAGE) this.attackDamageTicks = 40;
    }

    private void moveUp() {
        if (this.getProgress() > MIN_PROGRESS) {
            this.setRaising(true);
            this.setMoving(true);
            this.setSlow(true);
        }
    }

    private void moveDown() {
        if (this.getProgress() < MAX_PROGRESS) {
            this.setRaising(false);
            this.setMoving(true);
            this.setSlow(false);
            this.dataWatcher.updateObject(W_TARGETS, Byte.valueOf((byte) 15));
        }
        this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":decayPit.plugHit", 1.0F, 1.0F);
    }

    // ---------------------------------------------------------------- pit blocks

    private int bx() { return MathHelper.floor_double(this.posX); }
    private int by() { return MathHelper.floor_double(this.posY); }
    private int bz() { return MathHelper.floor_double(this.posZ); }

    public DecayPitBlocks.TileHangingChain getHangingChain() {
        DecayPitBlocks.TileHangingChain tile = null;
        for (int x = -1; x < 1; x++)
            for (int y = 0; y < 15; y++)
                for (int z = -1; z < 1; z++) {
                    TileEntity te = this.worldObj.getTileEntity(this.bx() + x, this.by() + y, this.bz() + z);
                    if (te instanceof DecayPitBlocks.TileHangingChain) tile = (DecayPitBlocks.TileHangingChain) te;
                }
        return tile;
    }

    public DecayPitBlocks.TileControl getControl() {
        DecayPitBlocks.TileControl tile = null;
        for (int x = -1; x < 1; x++)
            for (int y = -15; y < 0; y++)
                for (int z = -1; z < 1; z++) {
                    TileEntity te = this.worldObj.getTileEntity(this.bx() + x, this.by() + y, this.bz() + z);
                    if (te instanceof DecayPitBlocks.TileControl) tile = (DecayPitBlocks.TileControl) te;
                }
        return tile;
    }

    public List<DecayPitBlocks.TileGroundChain> getGroundChains() {
        List<DecayPitBlocks.TileGroundChain> list = new ArrayList<DecayPitBlocks.TileGroundChain>();
        for (int x = -12; x <= 12; x++)
            for (int y = 2; y <= 9; y++) // 1.12 searches 3..9 and misses the chains (2 above the target) on the first drop
                for (int z = -12; z <= 12; z++) {
                    if (x != 0 && z != 0) continue; // they stand on the axes (the 1.12 box search finds only those)
                    TileEntity te = this.worldObj.getTileEntity(this.bx() + x, this.by() + y, this.bz() + z);
                    if (te instanceof DecayPitBlocks.TileGroundChain) list.add((DecayPitBlocks.TileGroundChain) te);
                }
        return list;
    }

    // ---------------------------------------------------------------- misc

    @Override public World func_82194_d() { return this.worldObj; } // getWorld
    @Override public Entity[] getParts() { return this.parts; } // getParts
    @Override public boolean canBePushed() { return false; } // canBePushed
    @Override public boolean canBeCollidedWith() { return false; } // canBeCollidedWith
    @Override public void addVelocity(double x, double y, double z) {} // addVelocity
    @Override public float getBrightness(float pt) { return 1.0F; } // getBrightness

    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float pt) { return 15728880; } // getBrightnessForRender

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distSq) { return distSq < 128 * 128; } // isInRangeToRenderDist

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) { // readEntityFromNBT
        this.setProgress(n.getInteger("progress"));
        int t = 0;
        if (n.getBoolean("target_north")) t |= 1;
        if (n.getBoolean("target_east")) t |= 2;
        if (n.getBoolean("target_south")) t |= 4;
        if (n.getBoolean("target_west")) t |= 8;
        this.dataWatcher.updateObject(W_TARGETS, Byte.valueOf((byte) t));
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) { // writeEntityToNBT
        n.setInteger("progress", this.getProgress());
        n.setBoolean("target_north", this.isTargetActive(1));
        n.setBoolean("target_east", this.isTargetActive(2));
        n.setBoolean("target_south", this.isTargetActive(4));
        n.setBoolean("target_west", this.isTargetActive(8));
    }

    /** 1.12 EntityDecayPitTargetPart. */
    public static class Part extends EntityDragonPart {
        public final boolean isShield;

        public Part(IEntityMultiPart parent, String name, float w, float h, boolean isShield) {
            super(parent, name, w, h);
            this.isShield = isShield;
        }

        @Override public boolean canBeCollidedWith() { return !this.isShield; } // canBeCollidedWith
        @Override public boolean canBePushed() { return true; } // canBePushed
        @Override public void addVelocity(double x, double y, double z) {}
        @Override public AxisAlignedBB getBoundingBox() { return this.boundingBox; } // solid for other entities
        @Override public AxisAlignedBB getCollisionBox(Entity e) { return this.boundingBox; }
    }
}
