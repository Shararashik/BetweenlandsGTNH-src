package wod.blbackport.entity.draeton;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.GuiHandler;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.content.ChiromawPets;
import wod.blbackport.content.DraetonItems;
import wod.blbackport.network.BLBNetwork;

/**
 * 1.12 EntityDraeton (3.9.6), stage 8 item 7b: the carriage, the balloon on ropes, the burner, the pullers, leakages.
 * Differences from 1.12: the physics runs on the server only (1.12 lets the controlling client simulate and send the parts
 * to the server); the rider's input comes from the vanilla input packet (moveForward, moveStrafing, jumping) and our own
 * packet for "descend" (sprint key); the pullers are real entities the server puts on their physics parts every tick; the
 * clients get the carriage and the pullers from the entity tracker and only simulate the balloon. One seat (author).
 * The burner burns sulfur (BL and MineFantasy 2, author's decision; 1.12: Shallowbreath fluid). Upgrades (anchor,
 * furnace, pouch, crafting, item frame) come in 7c.
 */
public class EntityDraeton extends Entity implements IEntityMultiPart, IEntityAdditionalSpawnData {

    private static final int DW_HIT_TIME = 16, DW_DAMAGE = 17, DW_FUEL = 18, DW_ROLL = 19, DW_BURNING = 20;

    public static final int MAX_FUEL = 1000 * 6 * 4; // 1.12: 4 vials of 1000 mB, 6 fuel per mB
    public static final float CRASH_SPEED = 0.25F;
    private static Field isJumping;

    /** A puller's physics point (1.12 DraetonPhysicsPart, type PULLER); server only. */
    public static class PhysicsPart {
        public final int slot;
        public double x, y, z, prevX, prevY, prevZ, motionX, motionY, motionZ;
        public boolean grounded;
        public Entity entity;
        public float height = 0.5F, yOff = 0.0F;
        public boolean collide = true;

        PhysicsPart(int slot) { this.slot = slot; }

        AxisAlignedBB box() { return AxisAlignedBB.getBoundingBox(this.x - 0.25D, this.y + this.yOff, this.z - 0.25D, this.x + 0.25D, this.y + this.yOff + this.height, this.z + 0.25D); }

        void setToBox(AxisAlignedBB b) {
            this.x = b.minX + 0.25D;
            this.y = b.minY - this.yOff;
            this.z = b.minZ + 0.25D;
        }

        /** 1.12 DraetonPhysicsPart.move: collides with blocks. */
        @SuppressWarnings("unchecked")
        void move(EntityDraeton c, double dx, double dy, double dz) {
            if (!this.collide) {
                this.x += dx; this.y += dy; this.z += dz;
                this.grounded = false;
                return;
            }
            double ty = dy;
            List<AxisAlignedBB> boxes = c.worldObj.getCollidingBoundingBoxes(c, this.box().addCoord(dx, dy, dz)); // getCollidingBoundingBoxes
            if (dy != 0.0D) {
                for (AxisAlignedBB b : boxes) dy = b.calculateYOffset(this.box(), dy);
                this.setToBox(this.box().getOffsetBoundingBox(0.0D, dy, 0.0D));
            }
            if (dx != 0.0D) {
                for (AxisAlignedBB b : boxes) dx = b.calculateXOffset(this.box(), dx);
                if (dx != 0.0D) this.setToBox(this.box().getOffsetBoundingBox(dx, 0.0D, 0.0D));
            }
            if (dz != 0.0D) {
                for (AxisAlignedBB b : boxes) dz = b.calculateZOffset(this.box(), dz);
                if (dz != 0.0D) this.setToBox(this.box().getOffsetBoundingBox(0.0D, 0.0D, dz));
            }
            this.grounded = Math.abs(ty - dy) > 0.0001D;
        }

        IPuller puller() { return (IPuller) this.entity; }

        /** Puts the puller entity on this point, facing where it flies (1.12 EntityPullerChiromaw.onUpdate). */
        public void applyTo(Entity e) {
            e.setPosition(this.x, this.y, this.z);
            e.motionX = this.motionX;
            e.motionY = this.motionY;
            e.motionZ = this.motionZ;
            double h = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
            if (h > 0.01D) {
                float yaw = (float) Math.toDegrees(Math.atan2(this.motionZ, this.motionX)) - 90.0F;
                e.rotationYaw = yaw;
                if (e instanceof EntityLivingBase) ((EntityLivingBase) e).rotationYawHead = ((EntityLivingBase) e).renderYawOffset = yaw;
            }
            e.rotationPitch = (float) Math.toDegrees(-Math.atan2(this.motionY, h));
            e.onGround = false;
            e.fallDistance = 0;
        }
    }

    /** 1.12 DraetonLeakage: position and direction in balloon space. */
    public static class Leak {
        public final float px, py, pz, dx, dy, dz;
        public int age;

        public Leak(float px, float py, float pz, float dx, float dy, float dz, int age) {
            this.px = px; this.py = py; this.pz = pz; this.dx = dx; this.dy = dy; this.dz = dz; this.age = age;
        }
    }

    public final InventoryBasic pullers = new InventoryBasic("container.wodblbackport.draetonPullers", false, 6);
    public final InventoryBasic burnerInv = new InventoryBasic("container.wodblbackport.draetonBurner", false, 1);

    public final List<PhysicsPart> parts = new ArrayList<PhysicsPart>();
    private boolean pullersLoaded;
    private NBTTagList loadedPartPositions;

    public List<Leak> leaks = new ArrayList<Leak>();
    public volatile List<Leak> pendingLeaks;

    public float prevRotationRoll, rotationRoll;
    /** 0.124: upgrades (7c); the models read these four (1.12 names). */
    public final DraetonUpgrades up;
    public float upgradeCounterRoll, upgradeOpenTicks, prevPulleyRotation, pulleyRotation;
    public volatile boolean descend;
    public volatile boolean pendingPurge;
    /** Client: the newest server state (0.117), applied on the next tick. */
    public final java.util.concurrent.ConcurrentLinkedQueue<BLBNetwork.DraetonSync> pendingSync = new java.util.concurrent.ConcurrentLinkedQueue<BLBNetwork.DraetonSync>();
    private boolean synced;
    private double lerpRoll;
    private final double[][] pullerTarget = new double[6][];
    private final int[] pullerSteps = new int[6];
    private final int[] pullerExtra = new int[6];
    private double syncMX, syncMY, syncMZ;
    private int syncExtra;
    private int crashCooldown = 20;
    private double waterLevel;
    private boolean inWaterLevel;
    private boolean turnSoundRoll, turnSoundPitch;

    // client
    public double balloonX, balloonY, balloonZ, prevBalloonX, prevBalloonY, prevBalloonZ;
    private double balloonMX, balloonMY, balloonMZ;
    /** Rest height of the balloon centre above the carriage (where 1.12's 2-block ropes hold it). */
    private static final double BALLOON_REST_Y = 3.2D;
    private double relX, relY = BALLOON_REST_Y, relZ, lastVX, lastVY, lastVZ;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw, lerpPitch;
    public final Entity[] clientPullers = new Entity[6];
    private final int[] clientPullerTicks = new int[6];
    private boolean wasBurning, playingLeak;
    private int prevLeakCount;

    private final DraetonPart[] allParts;
    public final DraetonPart guiPart, burnerPart, balloonFront, balloonMiddle, balloonBack;
    public final DraetonPart[] leakParts = new DraetonPart[16];

    public EntityDraeton(World world) {
        super(world);
        this.setSize(1.5F, 1.5F); // setSize
        this.isImmuneToFire = true; // isImmuneToFire
        this.preventEntitySpawning = true; // preventEntitySpawning
        this.ignoreFrustumCheck = true; // ignoreFrustumCheck: the balloon is far above the box
        // the parts must be created right here: FML moves their ids by the carriage's id on the client
        this.guiPart = new DraetonPart(this, "gui", 0.5F, 0.5F, false);
        this.burnerPart = new DraetonPart(this, "burner", 0.75F, 0.2F, false);
        this.balloonFront = new DraetonPart(this, "balloon_front", 1.5F, 1.0F, true);
        this.balloonMiddle = new DraetonPart(this, "balloon_middle", 1.5F, 1.0F, true);
        this.balloonBack = new DraetonPart(this, "balloon_back", 1.5F, 1.0F, true);
        for (int i = 0; i < 16; i++) this.leakParts[i] = new DraetonPart(this, "leakage_" + i, 0.5F, 0.5F, false);
        this.up = new DraetonUpgrades(this);
        this.allParts = new DraetonPart[5 + 16 + 5];
        this.allParts[0] = this.guiPart;
        this.allParts[1] = this.burnerPart;
        this.allParts[2] = this.balloonFront;
        this.allParts[3] = this.balloonMiddle;
        this.allParts[4] = this.balloonBack;
        System.arraycopy(this.leakParts, 0, this.allParts, 5, 16);
        System.arraycopy(this.up.upgradeParts, 0, this.allParts, 21, 4);
        this.allParts[25] = this.up.anchorPart;
    }

    @Override
    protected void entityInit() { // entityInit
        this.dataWatcher.addObject(DW_HIT_TIME, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_DAMAGE, Float.valueOf(0.0F));
        this.dataWatcher.addObject(DW_FUEL, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_ROLL, Float.valueOf(0.0F));
        this.dataWatcher.addObject(DW_BURNING, Byte.valueOf((byte) 0));
        DraetonUpgrades.registerData(this);
    }

    // ------------------------------------------------------------------------------------------- data

    public int getTimeSinceHit() { return this.dataWatcher.getWatchableObjectInt(DW_HIT_TIME); }

    public void setTimeSinceHit(int t) { this.dataWatcher.updateObject(DW_HIT_TIME, Integer.valueOf(t)); }

    public float getDamageTaken() { return this.dataWatcher.getWatchableObjectFloat(DW_DAMAGE); }

    public void setDamageTaken(float d) { this.dataWatcher.updateObject(DW_DAMAGE, Float.valueOf(d)); }

    public int getBurnerFuel() { return this.dataWatcher.getWatchableObjectInt(DW_FUEL); }

    public void setBurnerFuel(int f) { this.dataWatcher.updateObject(DW_FUEL, Integer.valueOf(f)); }

    public boolean isBurnerRunning() { return this.dataWatcher.getWatchableObjectByte(DW_BURNING) != 0; }

    public boolean isLeaking() { return this.isBurnerRunning() && !this.leaks.isEmpty(); }

    public EntityPlayer getController() {
        return this.riddenByEntity instanceof EntityPlayer ? (EntityPlayer) this.riddenByEntity : null;
    }

    private static boolean isJumping(EntityLivingBase e) {
        try {
            if (isJumping == null) isJumping = ReflectionHelper.findField(EntityLivingBase.class, "field_70703_bu", "isJumping");
            return isJumping.getBoolean(e);
        } catch (Exception ex) {
            return false;
        }
    }

    /** Server: 1.12 isBurnerRunning. */
    /** 0.122 (author): the Draeton flies only in the Betweenlands (config general "Draeton Betweenlands Only", default on). */
    public static boolean betweenlandsOnly = true;

    public boolean canFlyHere() {
        return !betweenlandsOnly || this.worldObj.provider instanceof thebetweenlands.world.WorldProviderBetweenlands;
    }

    private boolean warnedNoFlight;

    private boolean computeBurnerRunning() {
        if (!this.canFlyHere()) return false;
        EntityPlayer c = this.getController();
        return this.getBurnerFuel() > 0 && ((!this.onGround && !this.inWaterLevel) || (c != null && isJumping(c)));
    }

    public PhysicsPart getPullerPart(int slot) {
        for (PhysicsPart p : this.parts) if (p.slot == slot) return p;
        return null;
    }

    // ------------------------------------------------------------------------------------------- geometry

    /** 1.12 getRotatedCarriagePoint: around (0, 1.5, 0), yaw, pitch, roll. */
    public double[] carriagePoint(double x, double y, double z, float pt) {
        double[] v = this.rotate(x, y - 1.5D, z, pt);
        v[1] += 1.5D;
        return v;
    }

    /** 1.12 getRotatedBalloonPoint. */
    public double[] balloonPoint(double x, double y, double z, float pt) {
        return this.rotate(x, y, z, pt);
    }

    private double[] rotate(double x, double y, double z, float pt) {
        double yaw = Math.toRadians(-(this.prevRotationYaw + MathHelper.wrapAngleTo180_float(this.rotationYaw - this.prevRotationYaw) * pt));
        double pitch = Math.toRadians(-(this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * pt));
        double roll = Math.toRadians(this.prevRotationRoll + (this.rotationRoll - this.prevRotationRoll) * pt);
        double c = Math.cos(roll), s = Math.sin(roll);
        double x1 = x * c - y * s, y1 = x * s + y * c, z1 = z;
        c = Math.cos(pitch); s = Math.sin(pitch);
        double y2 = y1 * c - z1 * s, z2 = y1 * s + z1 * c, x2 = x1;
        c = Math.cos(yaw); s = Math.sin(yaw);
        return new double[]{x2 * c + z2 * s, y2, -x2 * s + z2 * c};
    }

    public double[] getBalloonPos(float pt) {
        return new double[]{this.prevBalloonX + (this.balloonX - this.prevBalloonX) * pt, this.prevBalloonY + (this.balloonY - this.prevBalloonY) * pt, this.prevBalloonZ + (this.balloonZ - this.prevBalloonZ) * pt};
    }

    /** 1.12 getCarriageRopeConnection (relative to the entity position). */
    public double[] carriageRope(int i, float pt) {
        switch (i % 4) {
            default:
            case 0: return this.carriagePoint(0.6D, 1.05D, 0.61D, pt);
            case 1: return this.carriagePoint(-0.6D, 1.05D, 0.61D, pt);
            case 2: return this.carriagePoint(0.6D, 1.05D, -0.63D, pt);
            case 3: return this.carriagePoint(-0.6D, 1.05D, -0.63D, pt);
        }
    }

    private static final double[][] BALLOON_ROPE = {{1.0D, -0.425D, 1.5D}, {-1.0D, -0.425D, 1.5D}, {1.0D, -0.425D, -1.5D}, {-1.0D, -0.425D, -1.5D},
            {1.0D, -0.35D, 0.7D}, {-1.0D, -0.35D, 0.7D}, {1.0D, -0.35D, -0.7D}, {-1.0D, -0.35D, -0.7D}};

    /** 1.12 getBalloonRopeConnection (absolute). */
    public double[] balloonRope(int i, float pt) {
        double[] b = this.getBalloonPos(pt);
        double[] o = this.balloonPoint(BALLOON_ROPE[i][0], BALLOON_ROPE[i][1], BALLOON_ROPE[i][2], pt);
        return new double[]{b[0] + o[0], b[1] + o[1], b[2] + o[2]};
    }

    /** 1.12 getPullPoint (relative to the entity position). */
    public double[] pullPoint(int slot, float pt) {
        switch (slot % 3) {
            default:
            case 1: return this.carriagePoint(0.0D, 0.875D, 1.75D, pt);
            case 0: return this.carriagePoint(0.6D, 0.75D, 1.55D, pt);
            case 2: return this.carriagePoint(-0.6D, 0.75D, 1.55D, pt);
        }
    }

    // ------------------------------------------------------------------------------------------- update

    @Override
    public void onUpdate() { // onUpdate
        this.extinguish(); // extinguish
        this.prevRotationRoll = this.rotationRoll;
        this.prevBalloonX = this.balloonX;
        this.prevBalloonY = this.balloonY;
        this.prevBalloonZ = this.balloonZ;
        if (this.riddenByEntity == null) this.descend = false;

        boolean server = !this.worldObj.isRemote;
        if (server) {
            if (this.getTimeSinceHit() > 0) this.setTimeSinceHit(this.getTimeSinceHit() - 1);
            if (this.getDamageTaken() > 0.0F) this.setDamageTaken(Math.max(0.0F, this.getDamageTaken() - 1.0F));
        }

        super.onUpdate(); // Entity.onEntityUpdate: prev positions, water, fire

        if (server) {
            this.serverTick();
        } else {
            this.clientTick();
        }
        this.updatePartPositions();
    }

    private void serverTick() {
        if (!this.pullersLoaded) {
            this.pullersLoaded = true;
            for (int i = 0; i < 6; i++) this.spawnPuller(i, this.loadedPartPositions);
            this.loadedPartPositions = null;
        }

        // dead pullers
        Iterator<PhysicsPart> it = this.parts.iterator();
        while (it.hasNext()) {
            PhysicsPart p = it.next();
            if (p.entity == null || p.entity.isDead) {
                it.remove();
                this.pullers.setInventorySlotContents(p.slot, null);
            }
        }

        // leakages expire after 6000 ticks
        boolean leaksChanged = false;
        Iterator<Leak> li = this.leaks.iterator();
        while (li.hasNext()) {
            if (li.next().age++ > 6000) {
                li.remove();
                leaksChanged = true;
            }
        }
        if (leaksChanged) this.syncLeaks();

        for (PhysicsPart p : this.parts) {
            p.prevX = p.x;
            p.prevY = p.y;
            p.prevZ = p.z;
        }

        float drag = 0.98F;
        for (PhysicsPart p : this.parts) drag = p.puller().getCarriageDrag(drag);
        this.checkWaterLevel();
        if (this.onGround || this.inWaterLevel) drag *= 0.8F;
        this.motionX *= drag;
        this.motionY *= drag;
        this.motionZ *= drag;
        double speed = Math.sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);

        if (this.waterLevel - this.posY > 0.2D) {
            if (this.motionY < 0) this.motionY *= 0.75D;
            this.motionY += 0.01D;
        }

        double sx = this.posX, sy = this.posY, sz = this.posZ;
        this.moveEntity(this.motionX, this.motionY - 0.0000001D, this.motionZ); // moveEntity
        this.func_145771_j(this.posX, this.posY, this.posZ); // pushOutOfBlocks
        for (PhysicsPart p : this.parts) { // the pullers are dragged along a bit
            float d = p.puller().getDrag(0.25F);
            p.move(this, (this.posX - sx) * d, (this.posY - sy) * d, (this.posZ - sz) * d);
        }

        double newSpeed = Math.sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
        if (this.crashCooldown > 0) {
            if (!this.isCollided || this.onGround) this.crashCooldown--;
        } else if (this.getController() != null && (this.isCollided || this.onGround) && speed > CRASH_SPEED && speed - newSpeed > CRASH_SPEED * 0.5F) {
            float chance = Math.min((float) (speed - CRASH_SPEED) * 3.0F, 0.5F) + 0.25F;
            if (this.rand.nextFloat() < chance) {
                this.motionX = this.motionY = this.motionZ = 0;
                this.crashCooldown = 20;
                if (this.leaks.size() < 16) this.addLeak(this.randomLeak());
            }
        }

        EntityPlayer controller = this.getController();
        if (controller != null) {
            controller.fallDistance = 0;
            if (this.canFlyHere()) {
                this.handleControllerMovement(controller);
            } else if (!this.warnedNoFlight && (controller.moveForward != 0 || controller.moveStrafing != 0)) {
                this.warnedNoFlight = true;
                controller.addChatMessage(new net.minecraft.util.ChatComponentTranslation("chat.wodblbackport.draeton.betweenlandsOnly"));
            }
        }
        this.updateCarriage();
        this.up.serverTick(); // 0.124: furnaces, anchor

        boolean burning = this.computeBurnerRunning();
        this.dataWatcher.updateObject(DW_BURNING, Byte.valueOf((byte) (burning ? 1 : 0)));
        if (!this.inWaterLevel) {
            if (this.riddenByEntity == null || this.parts.isEmpty()) this.motionY -= 0.005D;
            if (!burning) this.motionY -= 0.06D;
        }

        // burner
        if (this.pendingPurge) {
            this.pendingPurge = false;
            this.setBurnerFuel(0);
        }
        if (burning) this.setBurnerFuel(Math.max(0, this.getBurnerFuel() - 1 - this.leaks.size()));
        ItemStack fuel = this.burnerInv.getStackInSlot(0);
        if (fuel != null && DraetonItems.isSulfur(fuel) && this.getBurnerFuel() + DraetonItems.sulfurFuel <= MAX_FUEL) {
            this.setBurnerFuel(this.getBurnerFuel() + DraetonItems.sulfurFuel);
            this.burnerInv.decrStackSize(0, 1); // decrStackSize
        }

        if (this.ticksExisted % 20 == 0) this.refreshPullerItems();

        this.updateRotation();
        if (this.worldObj instanceof WorldServer) { // 0.117: exact state to the clients every tick
            ((WorldServer) this.worldObj).getEntityTracker().func_151247_a(this, BLBNetwork.channel.getPacketFrom(new BLBNetwork.DraetonSync(this)));
        }
    }

    /** Server: 1.12 rotation from the motion (yaw follows the flight, pitch up to 30, roll up to 20) and the turn sounds. */
    private void updateRotation() {
        double dx = this.motionX, dy = this.motionY, dz = this.motionZ;
        float speed = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float targetYaw, targetPitch, targetRoll, adjust = 0.1F;
        if (speed > 0.1F) {
            targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
            float horizontal = (float) Math.sqrt(dx * dx + dz * dz);
            targetPitch = MathHelper.clamp_float(((float) -Math.toDegrees(Math.atan2(horizontal, dy)) + 90.0F) * MathHelper.clamp_float(horizontal * 2.0F, 0.0F, 1.0F), -30.0F, 30.0F);
            targetRoll = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(targetYaw - this.rotationYaw) * 10.0F, -20.0F, 20.0F);
            adjust = MathHelper.clamp_float(speed * 0.5F, 0.05F, 0.5F);
        } else {
            targetYaw = this.rotationYaw;
            targetPitch = 0.0F;
            targetRoll = 0.0F;
        }
        float yawOff = MathHelper.wrapAngleTo180_float(targetYaw - this.rotationYaw);
        this.rotationYaw += yawOff * adjust;
        float pitchOff = MathHelper.wrapAngleTo180_float(targetPitch - this.rotationPitch);
        this.rotationPitch += pitchOff * adjust * 0.5F;
        float rollOff = MathHelper.wrapAngleTo180_float(targetRoll - this.rotationRoll);
        this.rotationRoll += rollOff * adjust * 0.5F;
        this.dataWatcher.updateObject(DW_ROLL, Float.valueOf(this.rotationRoll));

        if (Math.abs(this.rotationRoll) + Math.abs(rollOff) > 14.0F && !this.turnSoundRoll) {
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "wodblbackport:draeton.turn", 1.0F, 1.0F - Math.min(Math.abs(rollOff), 15.0F) / 15.0F * 0.2F);
            this.turnSoundRoll = true;
        } else if (Math.abs(this.rotationRoll) < 3.0F) {
            this.turnSoundRoll = false;
        }
        if (Math.abs(this.rotationPitch) + Math.abs(pitchOff) > 6.0F && !this.turnSoundPitch) {
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "wodblbackport:draeton.turn", 1.0F, 1.0F);
            this.turnSoundPitch = true;
        } else if (Math.abs(this.rotationPitch) < 1.5F) {
            this.turnSoundPitch = false;
        }
    }

    /** 1.12 handleControllerMovement, on the server from the rider's input packet. */
    private void handleControllerMovement(EntityPlayer c) {
        double dx = 0, dz = 0;
        boolean input = false;
        float yaw = c.rotationYaw;
        if (c.moveForward > 0) { dx += Math.cos(Math.toRadians(yaw + 90)); dz += Math.sin(Math.toRadians(yaw + 90)); input = true; }
        if (c.moveForward < 0) { dx += Math.cos(Math.toRadians(yaw - 90)); dz += Math.sin(Math.toRadians(yaw - 90)); input = true; }
        if (c.moveStrafing > 0) { dx += Math.cos(Math.toRadians(yaw)); dz += Math.sin(Math.toRadians(yaw)); input = true; }
        if (c.moveStrafing < 0) { dx += Math.cos(Math.toRadians(yaw + 180)); dz += Math.sin(Math.toRadians(yaw + 180)); input = true; }
        if (!input) return;
        double dy = Math.sin(Math.toRadians(MathHelper.clamp_float((isJumping(c) ? 45 : 0) + (this.descend ? -45 : 0), -90, 90)));
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4D) return;
        dx /= len; dy /= len; dz /= len;
        double str = 0.1D;
        for (PhysicsPart p : this.parts) {
            p.motionX += dx * str * (this.rand.nextFloat() * 0.6F + 0.7F);
            p.motionZ += dz * str * (this.rand.nextFloat() * 0.6F + 0.7F);
            p.motionY += dy * str * (this.rand.nextFloat() * 0.6F + 0.7F);
        }
    }

    /** 1.12 updateCarriage: leak thrust, puller physics, tethers. */
    private void updateCarriage() {
        if (this.computeBurnerRunning()) {
            for (Leak l : this.leaks) {
                float str = 0.005F + this.rand.nextFloat() * 0.0075F;
                double[] d = this.balloonPoint(l.dx, l.dy, l.dz * 0.1F, 1);
                this.motionX -= d[0] * str;
                this.motionY -= d[1] * str * 0.5F;
                this.motionZ -= d[2] * str;
            }
        }
        for (PhysicsPart p : this.parts) {
            float pd = p.puller().getDrag(0.9F);
            p.motionX *= pd;
            p.motionY *= pd;
            p.motionZ *= pd;
            double sp = Math.sqrt(p.motionX * p.motionX + p.motionY * p.motionY + p.motionZ * p.motionZ);
            if (sp > 3.0D) {
                p.motionX *= 3.0D / sp;
                p.motionY *= 3.0D / sp;
                p.motionZ *= 3.0D / sp;
            }
            p.move(this, p.motionX, p.motionY, p.motionZ);

            for (PhysicsPart o : this.parts) { // pullers keep 1.5 apart
                double ddx = p.x - o.x, ddy = p.y - o.y, ddz = p.z - o.z;
                double dist = Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz);
                if (dist < 1.5D) {
                    p.motionX += ddx * (1.5D - dist) / 1.5D * 0.75D;
                    p.motionY += ddy * (1.5D - dist) / 1.5D * 0.75D;
                    p.motionZ += ddz * (1.5D - dist) / 1.5D * 0.75D;
                }
            }

            double[] pp = this.pullPoint(p.slot, 1);
            double px = this.posX + pp[0], py = this.posY + pp[1], pz = this.posZ + pp[2];
            double dx = p.x - px, dy = p.y - py, dz = p.z - pz;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float tether = 6.0F;
            if (dist > tether + 6) { // too far away somehow
                p.x = this.posX;
                p.y = this.posY;
                p.z = this.posZ;
                dist = 0;
            }
            if (dist > tether) {
                double nx = dx / dist, ny = dy / dist, nz = dz / dist;
                float pull = p.puller().getPull(0.01F);
                this.motionX += nx * (dist - tether) * pull;
                this.motionY += ny * (dist - tether) * pull;
                this.motionZ += nz * (dist - tether) * pull;
                p.move(this, px + nx * tether - p.x, py + ny * tether - p.y, pz + nz * tether - p.z);
                p.motionX -= nx * (dist - tether) * 0.01D;
                p.motionY -= ny * (dist - tether) * 0.01D;
                p.motionZ -= nz * (dist - tether) * 0.01D;
            }
        }
    }

    private void checkWaterLevel() {
        AxisAlignedBB bb = this.boundingBox;
        int x0 = MathHelper.floor_double(bb.minX), x1 = MathHelper.ceiling_double_int(bb.maxX);
        int y0 = MathHelper.floor_double(bb.minY - 1), y1 = MathHelper.ceiling_double_int(bb.minY + 1);
        int z0 = MathHelper.floor_double(bb.minZ), z1 = MathHelper.ceiling_double_int(bb.maxZ);
        this.waterLevel = -Double.MAX_VALUE;
        for (int x = x0; x < x1; x++) for (int y = y0; y < y1; y++) for (int z = z0; z < z1; z++) {
            Block b = this.worldObj.getBlock(x, y, z);
            if (b.getMaterial() == Material.water) { // water
                double level = y + 1 - BlockLiquid.getLiquidHeightPercent(this.worldObj.getBlockMetadata(x, y, z)); // getLiquidHeightPercent
                this.waterLevel = Math.max(level, this.waterLevel);
            }
        }
        this.inWaterLevel = this.inWater || this.waterLevel - this.posY > 0.1D;
    }

    // ------------------------------------------------------------------------------------------- pullers

    /** Server: spawns the puller of a slot from its item (1.12 onPullerSlotChanged), at a saved point if given. */
    private void spawnPuller(int slot, NBTTagList positions) {
        ItemStack s = this.pullers.getStackInSlot(slot);
        if (s == null) return;
        Entity e = DraetonItems.createPuller(s, this.worldObj);
        if (e == null) {
            this.pullers.setInventorySlotContents(slot, null);
            return;
        }
        PhysicsPart p = new PhysicsPart(slot);
        double[] pp = this.pullPoint(slot, 1);
        p.x = this.posX + pp[0];
        p.y = this.posY + pp[1];
        p.z = this.posZ + pp[2];
        if (positions != null) for (int i = 0; i < positions.tagCount(); i++) {
            NBTTagCompound t = positions.getCompoundTagAt(i);
            if (t.getInteger("Slot") != slot) continue;
            double x = t.getDouble("x"), y = t.getDouble("y"), z = t.getDouble("z");
            double dx = x - p.x, dy = y - p.y, dz = z - p.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > 6.0D) { x = p.x + dx / d * 6; y = p.y + dy / d * 6; z = p.z + dz / d * 6; }
            p.x = x; p.y = y; p.z = z;
        }
        p.prevX = p.x; p.prevY = p.y; p.prevZ = p.z;
        ((IPuller) e).setPuller(this, slot);
        e.setLocationAndAngles(p.x, p.y, p.z, this.rotationYaw, 0.0F);
        p.entity = e;
        this.parts.add(p);
        this.worldObj.spawnEntityInWorld(e);
    }

    /** Server, from the puller slot: the slot content changed (1.12 onPullerSlotChanged). */
    public void onPullerSlotChanged(int slot) {
        if (this.worldObj.isRemote) return;
        PhysicsPart old = this.getPullerPart(slot);
        if (old != null) {
            this.parts.remove(old);
            if (old.entity != null) old.entity.setDead(); // gone into the item, not released
        }
        this.spawnPuller(slot, null);
    }

    /** Server: the slot items follow their pullers (health, name). */
    public void refreshPullerItems() {
        for (PhysicsPart p : this.parts) {
            if (p.entity == null || p.entity.isDead) continue;
            ItemStack s = p.puller().toItem();
            if (s != null) this.pullers.setInventorySlotContents(p.slot, s);
        }
    }

    /** Client: a puller of this carriage ticked. */
    public void registerClientPuller(Entity e) {
        int slot = ((IPuller) e).getSlot();
        if (slot < 0 || slot >= 6) return;
        this.clientPullers[slot] = e;
        this.clientPullerTicks[slot] = this.ticksExisted;
    }

    /** Client, from the puller's own tick (so its render interpolation stays right): towards the synced point. */
    public boolean stepClientPuller(Entity e) {
        int slot = ((IPuller) e).getSlot();
        if (slot < 0 || slot >= 6 || this.pullerTarget[slot] == null) return false;
        double[] t = this.pullerTarget[slot];
        if (this.pullerSteps[slot] == 0 && this.pullerExtra[slot] < 3) { // 0.119: no packet this tick, the target flies on
            t[0] += t[5]; t[1] += t[6]; t[2] += t[7];
            this.pullerExtra[slot]++;
        }
        this.pullerSteps[slot] = 0;
        int n = 2;
        double x = e.posX + (t[0] - e.posX) / n;
        double y = e.posY + (t[1] - e.posY) / n;
        double z = e.posZ + (t[2] - e.posZ) / n;
        e.rotationYaw += MathHelper.wrapAngleTo180_float((float) (t[3] - e.rotationYaw)) / n;
        e.rotationPitch += (float) (t[4] - e.rotationPitch) / n;
        if (e instanceof EntityLivingBase) ((EntityLivingBase) e).rotationYawHead = ((EntityLivingBase) e).renderYawOffset = e.rotationYaw;
        e.setPosition(x, y, z);
        return true;
    }

    @SideOnly(Side.CLIENT)
    public Entity getClientPuller(int slot) {
        Entity e = this.clientPullers[slot];
        if (e == null || e.isDead || this.ticksExisted - this.clientPullerTicks[slot] > 5) return null;
        return e;
    }

    // ------------------------------------------------------------------------------------------- leakages

    public void addLeak(Leak l) {
        this.leaks.add(l);
        this.syncLeaks();
    }

    public void removeLeak(Leak l) {
        this.leaks.remove(l);
        this.syncLeaks();
    }

    private void syncLeaks() {
        if (this.worldObj instanceof WorldServer) {
            ((WorldServer) this.worldObj).getEntityTracker().func_151247_a(this, BLBNetwork.channel.getPacketFrom(new BLBNetwork.DraetonLeaks(this)));
        }
    }

    /** 1.12 generateRandomLeakage. */
    private Leak randomLeak() {
        java.util.Random r = this.rand;
        float radius = 9.5F, y;
        double px, py, pz, dx, dy, dz;
        switch (r.nextInt(6)) {
            default:
            case 0: px = 1.185F; py = r.nextFloat() * 0.5F + 0.1F; pz = (r.nextFloat() - 0.5F) * 3; dx = 1; dy = 0; dz = 0; break;
            case 1: px = -1.185F; py = r.nextFloat() * 0.5F + 0.1F; pz = (r.nextFloat() - 0.5F) * 3; dx = -1; dy = 0; dz = 0; break;
            case 2: {
                double ax = (r.nextFloat() - 0.5F) * 1.5F, ay = radius, az = (r.nextFloat() - 0.5F) * 4, l = Math.sqrt(ax * ax + ay * ay + az * az);
                dx = ax / l; dy = ay / l; dz = az / l;
                px = dx * radius; py = dy * radius + 1.06F - radius; pz = dz * radius;
                break;
            }
            case 3: {
                double ax = (r.nextFloat() - 0.5F) * 1.5F, ay = radius, az = (r.nextFloat() - 0.5F) * 2.5F, l = Math.sqrt(ax * ax + ay * ay + az * az);
                dx = ax / l; dy = ay / l; dz = az / l;
                px = dx * radius; py = dy * radius - 0.05F - radius; pz = dz * radius;
                dx = -dx; dy = -dy; dz = -dz;
                break;
            }
            case 4: {
                y = r.nextFloat() * 0.6F - 0.1F;
                px = (r.nextFloat() - 0.5F) * 0.95F; py = y; pz = 2.25F + y * 0.35F;
                double l = Math.sqrt(0.35D * 0.35D + 1); dx = 0; dy = -0.35D / l; dz = 1 / l;
                break;
            }
            case 5: {
                y = r.nextFloat() * 0.6F - 0.1F;
                px = (r.nextFloat() - 0.5F) * 0.95F; py = y; pz = -2.25F - y * 0.35F;
                double l = Math.sqrt(0.35D * 0.35D + 1); dx = 0; dy = -0.35D / l; dz = -1 / l;
                break;
            }
        }
        return new Leak((float) px, (float) py, (float) pz, (float) dx, (float) dy, (float) dz, 0);
    }

    // ------------------------------------------------------------------------------------------- client

    @SideOnly(Side.CLIENT)
    private void clientTick() {
        this.up.clientTick();
        List<Leak> pl = this.pendingLeaks;
        if (pl != null) {
            this.pendingLeaks = null;
            this.leaks = pl;
        }
        BLBNetwork.DraetonSync sync, last = null;
        while ((sync = this.pendingSync.poll()) != null) last = sync;
        if (last != null) {
            this.synced = true;
            this.lerpX = last.state[0];
            this.lerpY = last.state[1];
            this.lerpZ = last.state[2];
            this.lerpYaw = last.state[3];
            this.lerpPitch = last.state[4];
            this.lerpRoll = last.state[5];
            if (last.anchor != null) this.up.setAnchorTarget(last.anchor[0], last.anchor[1], last.anchor[2]);
            this.syncMX = last.state[6];
            this.syncMY = last.state[7];
            this.syncMZ = last.state[8];
            this.syncExtra = 0;
            this.lerpSteps = 2;
            for (int i = 0; i < 6; i++) {
                this.pullerTarget[i] = last.pullers[i];
                if (last.pullers[i] != null) { this.pullerSteps[i] = 1; this.pullerExtra[i] = 0; }
            }
        } else if (this.synced && this.syncExtra < 3) {
            // 0.119: no packet arrived this tick (they come unevenly): the target keeps flying with the server's motion
            this.lerpX += this.syncMX;
            this.lerpY += this.syncMY;
            this.lerpZ += this.syncMZ;
            this.syncExtra++;
            this.lerpSteps = 2;
        }
        if (this.synced) this.lerpSteps = Math.max(this.lerpSteps, 2); // a steady pull towards the target, no stops
        if (this.lerpSteps > 0) {
            this.rotationRoll += (this.lerpRoll - this.rotationRoll) / this.lerpSteps;
            double x = this.posX + (this.lerpX - this.posX) / this.lerpSteps;
            double y = this.posY + (this.lerpY - this.posY) / this.lerpSteps;
            double z = this.posZ + (this.lerpZ - this.posZ) / this.lerpSteps;
            this.rotationYaw += MathHelper.wrapAngleTo180_float((float) (this.lerpYaw - this.rotationYaw)) / this.lerpSteps;
            this.rotationPitch += (this.lerpPitch - this.rotationPitch) / this.lerpSteps;
            --this.lerpSteps;
            this.setPosition(x, y, z);
        }
        if (!this.synced) this.rotationRoll += (this.dataWatcher.getWatchableObjectFloat(DW_ROLL) - this.rotationRoll) * 0.5F;

        // 0.123: the balloon is a damped spring in the carriage's frame (as 0.121). 1.12 simulates a free body that 8 ropes
        // correct one after another: the corrections overshoot (jitter) and at speed it lags until a rope is longer than 6
        // and it is snapped back. Here it only reacts to the carriage's acceleration (sways back when speeding up, forward
        // when braking, outwards in turns) and swings back to its rest point. 0.121 was taken back in 0.122 for the FPS,
        // but the cost was the burner light, which followed the bobbing balloon across a block border every tick; the
        // light was removed in 0.125.
        double vx = this.posX - this.prevPosX, vy = this.posY - this.prevPosY, vz = this.posZ - this.prevPosZ;
        double ax = vx - this.lastVX, ay = vy - this.lastVY, az = vz - this.lastVZ;
        this.lastVX = vx; this.lastVY = vy; this.lastVZ = vz;
        if (this.ticksExisted <= 1 || ax * ax + ay * ay + az * az > 4.0D) { // spawn or teleport
            ax = ay = az = 0;
            this.relX = 0; this.relY = BALLOON_REST_Y; this.relZ = 0;
            this.balloonMX = this.balloonMY = this.balloonMZ = 0;
        }
        this.balloonMX = (this.balloonMX - ax * 0.8D + (0 - this.relX) * 0.06D) * 0.88D;
        this.balloonMY = (this.balloonMY - ay * 0.4D + (BALLOON_REST_Y - this.relY) * 0.08D) * 0.85D;
        this.balloonMZ = (this.balloonMZ - az * 0.8D + (0 - this.relZ) * 0.06D) * 0.88D;
        this.relX += this.balloonMX;
        this.relY += this.balloonMY;
        this.relZ += this.balloonMZ;
        double h = Math.sqrt(this.relX * this.relX + this.relZ * this.relZ);
        if (h > 1.4D) { // the ropes: it can't swing further out
            this.relX *= 1.4D / h;
            this.relZ *= 1.4D / h;
            this.balloonMX *= 0.5D;
            this.balloonMZ *= 0.5D;
        }
        if (this.relY > BALLOON_REST_Y + 0.15D) { this.relY = BALLOON_REST_Y + 0.15D; if (this.balloonMY > 0) this.balloonMY = 0; }
        if (this.relY < BALLOON_REST_Y - 0.8D) { this.relY = BALLOON_REST_Y - 0.8D; if (this.balloonMY < 0) this.balloonMY = 0; }
        double bob = Math.sin(this.ticksExisted * 0.1D) * 0.03D;
        this.balloonX = this.posX + this.relX;
        this.balloonY = this.posY + this.relY + bob;
        this.balloonZ = this.posZ + this.relZ;
        if (this.ticksExisted <= 1) {
            this.prevBalloonX = this.balloonX;
            this.prevBalloonY = this.balloonY;
            this.prevBalloonZ = this.balloonZ;
        }

        boolean burning = this.isBurnerRunning();
        if (burning && !this.wasBurning) wod.blbackport.client.DraetonClient.playBurner(this);
        this.wasBurning = burning;
        if (burning) wod.blbackport.client.DraetonClient.spawnFlame(this);

        if (this.prevLeakCount < this.leaks.size()) {
            double[] b = this.getBalloonPos(1);
            this.worldObj.playSound(b[0], b[1], b[2], "wodblbackport:draeton.leakStart", 1.0F, 0.85F + this.rand.nextFloat() * 0.35F, false);
        }
        this.prevLeakCount = this.leaks.size();
        if (this.isLeaking() && !this.playingLeak) {
            wod.blbackport.client.DraetonClient.playLeak(this);
            this.playingLeak = true;
        } else if (!this.isLeaking()) {
            this.playingLeak = false;
        }
        if (this.isLeaking()) {
            double[] b = this.getBalloonPos(1);
            for (Leak l : this.leaks) {
                double[] p = this.balloonPoint(l.px, l.py, l.pz, 1);
                double[] d = this.balloonPoint(l.dx, l.dy, l.dz, 1);
                this.worldObj.spawnParticle("smoke", b[0] + p[0], b[1] + p[1], b[2] + p[2], d[0] * 0.1D, d[1] * 0.1D, d[2] * 0.1D);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int inc) { // setPositionAndRotation2
        if (this.synced) return; // 0.117: our own sync packet instead of the coarse tracker
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYaw = yaw;
        this.lerpPitch = pitch;
        this.lerpSteps = 3;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setVelocity(double x, double y, double z) {} // setVelocity: the client doesn't move it

    /** The clickable parts follow the carriage and the balloon. */
    private void updatePartPositions() {
        if (!this.worldObj.isRemote) {
            this.balloonX = this.prevBalloonX = this.posX;
            this.balloonY = this.prevBalloonY = this.posY + 2.5D;
            this.balloonZ = this.prevBalloonZ = this.posZ;
        }
        double[] b = this.getBalloonPos(1);
        for (int i = 0; i < 16; i++) {
            DraetonPart part = this.leakParts[i];
            part.enabled = i < this.leaks.size();
            if (part.enabled) {
                Leak l = this.leaks.get(i);
                double[] p = this.balloonPoint(l.px, l.py, l.pz, 1);
                part.place(b[0] + p[0], b[1] + p[1] - part.height / 2.0F, b[2] + p[2]);
            } else {
                part.place(b[0], b[1], b[2]);
            }
        }
        double[] g = this.carriagePoint(0, 0.05D, 0.25D, 1);
        this.guiPart.place(this.posX + g[0], this.posY + g[1], this.posZ + g[2]);
        double[] bu = this.balloonPoint(0, -0.5D, 0, 1);
        this.burnerPart.place(b[0] + bu[0], b[1] + bu[1] - this.burnerPart.height / 2, b[2] + bu[2]);
        double yaw = Math.toRadians(-this.rotationYaw), s = Math.sin(yaw), c = Math.cos(yaw);
        this.balloonFront.place(this.posX + 1.5D * s, this.posY + 3.15D, this.posZ + 1.5D * c);
        this.balloonMiddle.place(this.posX, this.posY + 3.15D, this.posZ);
        this.balloonBack.place(this.posX - 1.5D * s, this.posY + 3.15D, this.posZ - 1.5D * c);
        this.up.placeParts();
    }

    // ------------------------------------------------------------------------------------------- riding

    @Override
    public double getMountedYOffset() { return 0.3D; } // getMountedYOffset

    @Override
    public void updateRiderPosition() { // updateRiderPosition
        Entity r = this.riddenByEntity;
        if (r == null) return;
        double[] o = this.carriagePoint(0, 0.5D, 0.25D, 1);
        r.setPosition(this.posX + o[0], this.posY + o[1] - 0.5D + this.getMountedYOffset() + r.getYOffset(), this.posZ + o[2]);
        r.fallDistance = 0;
    }

    @Override
    public boolean shouldRiderSit() { return true; }

    @Override
    public boolean canBeCollidedWith() { return !this.isDead; } // canBeCollidedWith

    @Override
    public boolean canBePushed() { return true; } // canBePushed

    @Override
    public void applyEntityCollision(Entity e) { // applyEntityCollision: not pushed by its pullers
        if (!(e instanceof IPuller)) super.applyEntityCollision(e);
    }

    @Override
    protected void fall(float distance) {} // fall

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double d) { return d < 128.0D * 128.0D; } // isInRangeToRenderDist

    @Override
    public boolean interactFirst(EntityPlayer player) { // interactFirst
        if (this.worldObj.isRemote) return true;
        if (player.isSneaking()) {
            this.openGui(player, GuiHandler.DRAETON);
        } else if (this.riddenByEntity == null && player.ridingEntity != this) {
            player.mountEntity(this); // mountEntity
        }
        return true;
    }

    private void openGui(EntityPlayer p, int id) {
        if (id == GuiHandler.DRAETON) this.refreshPullerItems();
        p.openGui(WoDBetweenlandsBackport.instance, id, this.worldObj, this.getEntityId(), 0, 0);
    }

    /** 1.12 interactFromMultipart (no upgrades yet: 7c). */
    public boolean interactFromPart(DraetonPart part, EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held != null && held.getItem() == DraetonItems.lurkerSkinPatch) {
            for (int i = 0; i < Math.min(this.leaks.size(), 16); i++) {
                if (this.leakParts[i] != part) continue;
                player.swingItem(); // swingItem
                if (!this.worldObj.isRemote) {
                    if (!player.capabilities.isCreativeMode) --held.stackSize;
                    if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                    this.worldObj.playSoundEffect(part.posX, part.posY, part.posZ, "wodblbackport:draeton.plug", 1.2F, 1.0F);
                    this.removeLeak(this.leaks.get(i));
                }
                return true;
            }
        }
        if (part == this.guiPart) {
            player.swingItem();
            if (!this.worldObj.isRemote) this.openGui(player, GuiHandler.DRAETON);
            return true;
        }
        if (part == this.burnerPart) {
            player.swingItem();
            if (this.worldObj.isRemote) return true;
            if (held != null && DraetonItems.isSulfur(held)) {
                int n = 0;
                while (held.stackSize > 0 && this.getBurnerFuel() + DraetonItems.sulfurFuel <= MAX_FUEL) {
                    this.setBurnerFuel(this.getBurnerFuel() + DraetonItems.sulfurFuel);
                    if (!player.capabilities.isCreativeMode) --held.stackSize;
                    n++;
                    if (player.capabilities.isCreativeMode && n >= 64) break;
                }
                if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                if (n > 0) this.worldObj.playSoundEffect(part.posX, part.posY, part.posZ, "fire.ignite", 1.0F, 1.0F);
            } else {
                this.openGui(player, GuiHandler.DRAETON_BURNER);
            }
            return true;
        }
        return this.up.interact(part, player);
    }

    // ------------------------------------------------------------------------------------------- damage

    @Override
    public net.minecraft.world.World func_82194_d() { return this.worldObj; } // getWorld (IEntityMultiPart)

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float damage) { // attackEntityFromPart
        if (part == this.up.anchorPart && source.getEntity() != null && source.getEntity() == this.riddenByEntity) { // the rider reels the anchor in
            if (!this.worldObj.isRemote) this.up.retract();
            return false;
        }
        return this.attackEntityFrom(source, damage);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) { // attackEntityFrom
        if (this.isEntityInvulnerable() || this.isDead) return false; // isEntityInvulnerable
        Entity attacker = source.getEntity(), direct = source.getSourceOfDamage();
        if ((attacker != null && attacker == this.riddenByEntity) || (direct != null && direct == this.riddenByEntity)) return false;
        if (this.worldObj.isRemote) return true;
        boolean playerHit = direct instanceof EntityPlayer;
        if (playerHit) {
            this.setDamageTaken(this.getDamageTaken() + amount * 10.0F);
            boolean creative = attacker instanceof EntityPlayer && ((EntityPlayer) attacker).capabilities.isCreativeMode;
            if (creative || this.getDamageTaken() > 40.0F) {
                if (!creative) this.entityDropItem(new ItemStack(DraetonItems.draeton), 0.0F); // entityDropItem
                this.setDead();
            }
        } else {
            this.setDamageTaken(Math.min(this.getDamageTaken() + amount * 10.0F, 25.0F));
            if (this.getTimeSinceHit() < 5 && this.leaks.size() < 16 && this.rand.nextInt(3) == 0) this.addLeak(this.randomLeak());
        }
        if (this.getTimeSinceHit() < 5) this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "wodblbackport:draeton.damage", 1.0F, 1.0F);
        this.setTimeSinceHit(10);
        return true;
    }

    private boolean changingDimension;

    @Override
    public void travelToDimension(int dim) { // travelToDimension: the copy keeps pullers and burner content
        this.changingDimension = true;
        super.travelToDimension(dim);
        this.changingDimension = false;
    }

    @Override
    public void setDead() { // setDead: release the pullers, drop the burner content
        super.setDead();
        if (this.worldObj.isRemote) {
            return;
        }
        if (this.changingDimension) {
            for (PhysicsPart p : this.parts) if (p.entity != null) p.entity.setDead();
            this.parts.clear();
            return;
        }
        for (PhysicsPart p : this.parts) {
            if (p.entity != null && !p.entity.isDead) {
                Entity released = p.puller().createReleasedEntity();
                p.entity.setDead();
                if (released != null) this.worldObj.spawnEntityInWorld(released);
            }
        }
        this.parts.clear();
        for (int i = 0; i < 6; i++) this.pullers.setInventorySlotContents(i, null);
        ItemStack s = this.burnerInv.getStackInSlot(0);
        if (s != null) {
            this.burnerInv.setInventorySlotContents(0, null);
            EntityItem item = new EntityItem(this.worldObj, this.posX, this.posY + 0.5D, this.posZ, s);
            this.worldObj.spawnEntityInWorld(item);
        }
        this.up.dropAll();
    }

    // ------------------------------------------------------------------------------------------- save, spawn data

    @Override
    public Entity[] getParts() { return this.allParts; } // getParts

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) { // writeEntityToNBT
        if (!this.worldObj.isRemote) this.refreshPullerItems();
        nbt.setTag("Pullers", saveInv(this.pullers));
        nbt.setTag("Burner", saveInv(this.burnerInv));
        nbt.setInteger("BurnerFuel", this.getBurnerFuel());
        nbt.setFloat("Roll", this.rotationRoll);
        NBTTagList pos = new NBTTagList();
        for (PhysicsPart p : this.parts) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("Slot", p.slot);
            t.setDouble("x", p.x);
            t.setDouble("y", p.y);
            t.setDouble("z", p.z);
            pos.appendTag(t);
        }
        nbt.setTag("PhysicsParts", pos);
        NBTTagList leaks = new NBTTagList();
        for (Leak l : this.leaks) {
            NBTTagCompound t = new NBTTagCompound();
            t.setFloat("px", l.px); t.setFloat("py", l.py); t.setFloat("pz", l.pz);
            t.setFloat("dx", l.dx); t.setFloat("dy", l.dy); t.setFloat("dz", l.dz);
            t.setInteger("age", l.age);
            leaks.appendTag(t);
        }
        nbt.setTag("Leakages", leaks);
        this.up.write(nbt);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) { // readEntityFromNBT
        loadInv(this.pullers, nbt.getTagList("Pullers", 10));
        loadInv(this.burnerInv, nbt.getTagList("Burner", 10));
        this.setBurnerFuel(nbt.getInteger("BurnerFuel"));
        this.rotationRoll = this.prevRotationRoll = nbt.getFloat("Roll");
        this.loadedPartPositions = nbt.getTagList("PhysicsParts", 10);
        this.pullersLoaded = false;
        this.leaks.clear();
        NBTTagList leaks = nbt.getTagList("Leakages", 10);
        for (int i = 0; i < leaks.tagCount(); i++) {
            NBTTagCompound t = leaks.getCompoundTagAt(i);
            this.leaks.add(new Leak(t.getFloat("px"), t.getFloat("py"), t.getFloat("pz"), t.getFloat("dx"), t.getFloat("dy"), t.getFloat("dz"), t.getInteger("age")));
        }
        this.up.read(nbt);
    }

    private static NBTTagList saveInv(InventoryBasic inv) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s == null) continue;
            NBTTagCompound t = new NBTTagCompound();
            t.setByte("Slot", (byte) i);
            s.writeToNBT(t);
            l.appendTag(t);
        }
        return l;
    }

    private static void loadInv(InventoryBasic inv, NBTTagList l) {
        for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int slot = t.getByte("Slot") & 255;
            if (slot < inv.getSizeInventory()) inv.setInventorySlotContents(slot, ItemStack.loadItemStackFromNBT(t));
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        BLBNetwork.DraetonLeaks.write(buf, this.leaks);
        buf.writeFloat(this.rotationRoll);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        this.leaks = BLBNetwork.DraetonLeaks.read(buf);
        this.rotationRoll = this.prevRotationRoll = buf.readFloat();
    }
}
