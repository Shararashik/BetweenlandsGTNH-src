package wod.blbackport.entity.dungeon;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.world.gen.mud.SludgeDungeons;

/**
 * 1.12 EntityMovingWall (Sludge Worm Dungeon maze level 6): a 3 x 3 x 1 block wall of mud bricks that slides along a
 * corridor at 0.05 blocks a tick. On its first tick it picks the axis where dungeon blocks stand 2 blocks away on both
 * sides (it fills the corridor) and moves across it, else (or with a dungeon block inside its 3x3x3) it is gone; on its
 * second tick other moving walls up to 28 blocks ahead in the same corridor are removed. Rays from 9 points ahead: a
 * dungeon block (1.12 UNBREAKABLE_BLOCKS: mud bricks and their stairs, slabs and walls, carved and decayed bricks,
 * pillars, tiles, alcoves, spike traps, climbable bricks, rune doors and code hints) turns it back and holds it 20 ticks
 * (sound wall.slam); any other block in the way (but bedrock) is broken without drops. It pushes entities out of the way;
 * one squeezed against something takes 10 damage (in wall), the wall holds still and turns back. A wall of a dungeon is
 * gone once the dungeon is defeated or it is outside any dungeon. Solid like a boat, not pushed, immune to explosions.
 * Looping sound wall.slide while it moves. The 1.12 screen shake on impact is not ported.
 */
public class EntityMovingWall extends Entity {

    private static final int W_HOLD = 20;
    public static final Set<Block> UNBREAKABLE = new HashSet<Block>();

    public static void initUnbreakable() {
        UNBREAKABLE.add(BLBlockRegistry.mudBrick);
        UNBREAKABLE.add(BLBlockRegistry.mudBrickStairs);
        UNBREAKABLE.add(BLBlockRegistry.mudBrickWall);
        UNBREAKABLE.add(BLBlockRegistry.mudBrickSlab);
        UNBREAKABLE.add(BLBlockRegistry.mudBrickSlabDouble);
        for (Object o : Block.blockRegistry) { // blockRegistry: the dungeon blocks of this mod
            Block b = (Block) o;
            String n = Block.blockRegistry.getNameForObject(b);
            if (n == null || !n.startsWith(WoDBetweenlandsBackport.MODID + ":")) continue;
            String s = n.substring(WoDBetweenlandsBackport.MODID.length() + 1);
            if (s.startsWith("mudBrickShingle")) continue; // shingles are not dungeon walls in 1.12
            if (s.startsWith("mudBrick") || s.startsWith("mudTiles") || s.startsWith("mudBricks") || s.startsWith("wormDungeonPillar")
                    || s.startsWith("dungeonDoor") || s.equals("mudBrickAlcove")) UNBREAKABLE.add(b);
        }
    }

    public static boolean isUnbreakable(Block b) { return UNBREAKABLE.contains(b); }

    private int holdCount, impacts;
    private boolean newSpawn = true, isDungeonWall;
    private int heading = -1; // 2 N, 3 S, 4 W, 5 E (ForgeDirection)
    protected float speed = 0.05F;
    private Object slideSound;

    public EntityMovingWall(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.preventEntitySpawning = true; // preventEntitySpawning
    }

    public EntityMovingWall(World world, boolean isDungeonWall) {
        this(world);
        this.isDungeonWall = isDungeonWall;
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(W_HOLD, Byte.valueOf((byte) 0));
    }

    public boolean isHoldingStill() { return this.dataWatcher.getWatchableObjectByte(W_HOLD) != 0; }

    private void setHoldStill(boolean b) { this.dataWatcher.updateObject(W_HOLD, Byte.valueOf((byte) (b ? 1 : 0))); }

    public boolean isMoving() { return !this.isHoldingStill(); }

    /** Along z (N/S) the wall spans x, along x it spans z. */
    public boolean movesAlongZ() {
        int h = this.heading();
        return h == 2 || h == 3;
    }

    private int heading() {
        if (Math.abs(this.motionX) > 1.0E-6 || Math.abs(this.motionZ) > 1.0E-6) {
            if (Math.abs(this.motionX) > Math.abs(this.motionZ)) this.heading = this.motionX > 0 ? 5 : 4;
            else this.heading = this.motionZ > 0 ? 3 : 2;
        }
        return this.heading < 0 ? 2 : this.heading;
    }

    private void updateBox() {
        double x = this.posX, y = this.posY, z = this.posZ;
        if (this.movesAlongZ()) this.boundingBox.setBounds(x - 1.5D, y - 1.0D, z - 0.5D, x + 1.5D, y + 2.0D, z + 0.5D);
        else this.boundingBox.setBounds(x - 0.5D, y - 1.0D, z - 1.5D, x + 0.5D, y + 2.0D, z + 1.5D);
    }

    @Override
    public void setPosition(double x, double y, double z) { // setPosition
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.updateBox();
    }

    @Override
    public void onUpdate() { // onUpdate
        this.prevPosX = this.lastTickPosX = this.posX;
        this.prevPosY = this.lastTickPosY = this.posY;
        this.prevPosZ = this.lastTickPosZ = this.posZ;
        this.ticksExisted++;
        World w = this.worldObj;
        if (!w.isRemote) {
            if (this.ticksExisted == 1 && this.newSpawn) this.checkSpawnArea();
            if (this.isDead) return;
            if (this.ticksExisted == 2) this.removeWallsAhead();
            if (this.isHoldingStill() && --this.holdCount <= 0) {
                this.setHoldStill(false);
                this.holdCount = 20;
            }
        }
        double x = this.posX, y = this.posY, z = this.posZ;
        this.collide(x, y + 0.5D, z);
        this.collide(x, y - 0.5D, z);
        this.collide(x, y + 1.5D, z);
        double ox = this.movesAlongZ() ? 1.0D : 0.0D, oz = this.movesAlongZ() ? 0.0D : 1.0D;
        for (int s = -1; s <= 1; s += 2) {
            this.collide(x + ox * s, y + 0.5D, z + oz * s);
            this.collide(x + ox * s, y - 0.5D, z + oz * s);
            this.collide(x + ox * s, y + 1.5D, z + oz * s);
        }
        if (!w.isRemote && this.impacts > 0 && this.impacts-- > 2) {
            this.setDead();
            return;
        }
        int h = this.heading();
        if (h == 2 || h == 3) this.posX = MathHelper.floor_double(this.posX) + 0.5D;
        else this.posZ = MathHelper.floor_double(this.posZ) + 0.5D;
        if (!this.isHoldingStill()) {
            this.motionY = 0;
            this.motionX = h == 5 ? this.speed : h == 4 ? -this.speed : 0;
            this.motionZ = h == 3 ? this.speed : h == 2 ? -this.speed : 0;
            this.posX += this.motionX;
            this.posZ += this.motionZ;
            this.updateBox();
            this.pushEntitiesAway();
        }
        this.rotationPitch = 0;
        this.rotationYaw = (float) (Math.atan2(-this.motionX, this.motionZ) * 180.0D / Math.PI);
        this.setPosition(this.posX, this.posY, this.posZ);
        if (w.isRemote) {
            wod.blbackport.client.render.RenderMovingWall.tickSound(this);
        } else if (this.isDungeonWall && this.ticksExisted % 20 == 0) {
            boolean inside = false;
            int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY), bz = MathHelper.floor_double(this.posZ);
            for (SludgeDungeons.Dungeon d : SludgeDungeons.get(w).dungeons) {
                if (d.bounds.contains(bx, by, bz)) {
                    inside = !d.defeated;
                    break;
                }
            }
            if (!inside) this.setDead();
        }
    }

    /** Client sound handle (RenderMovingWall). */
    public Object getSlideSound() { return this.slideSound; }

    public void setSlideSound(Object s) { this.slideSound = s; }

    private void pushEntitiesAway() {
        boolean collision = false;
        double maxReverseX = -1, maxReverseZ = -1;
        AxisAlignedBB box = this.boundingBox;
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, box); // getEntitiesWithinAABBExcludingEntity
        for (Object o : list) {
            Entity e = (Entity) o;
            if (!e.canBeCollidedWith() && !(e instanceof net.minecraft.entity.EntityLivingBase)) continue; // canBeCollidedWith (players are)
            if (!e.canBePushed() && !(e instanceof EntityMovingWall) && !(e instanceof net.minecraft.entity.player.EntityPlayer)) {
                collision = true;
                continue;
            }
            AxisAlignedBB eb = e.boundingBox;
            boolean squished = false;
            double dx = Math.max(box.minX - eb.maxX, eb.minX - box.maxX);
            double dz = Math.max(box.minZ - eb.maxZ, eb.minZ - box.maxZ);
            if (Math.abs(dz) < Math.abs(dx)) {
                e.moveEntity(0, 0, (dz - 0.005D) * Math.signum(this.posZ - e.posZ));
                eb = e.boundingBox;
                dz = Math.max(box.minZ - eb.maxZ, eb.minZ - box.maxZ);
                if (-dz > 0.025D) {
                    squished = true;
                    maxReverseZ = Math.max(-dz, maxReverseZ);
                }
            } else {
                e.moveEntity((dx - 0.005D) * Math.signum(this.posX - e.posX), 0, 0);
                eb = e.boundingBox;
                dx = Math.max(box.minX - eb.maxX, eb.minX - box.maxX);
                if (-dx > 0.025D) {
                    squished = true;
                    maxReverseX = Math.max(-dx, maxReverseX);
                }
            }
            e.moveEntity(0, -0.01D, 0);
            if (squished) {
                collision = true;
                if (!this.worldObj.isRemote) {
                    e.attackEntityFrom(DamageSource.inWall, 10F); // inWall
                    this.setHoldStill(true);
                    this.holdCount = 20;
                    this.slam();
                }
            }
        }
        if (collision) {
            if (maxReverseZ > 0) this.posZ -= (maxReverseZ + 0.05D) * Math.signum(this.motionZ);
            if (maxReverseX > 0) this.posX -= (maxReverseX + 0.05D) * Math.signum(this.motionX);
            if (!this.worldObj.isRemote) this.reverse();
        }
    }

    private void reverse() {
        this.motionX *= -1;
        this.motionZ *= -1;
        this.heading = this.heading ^ 1; // N<->S, W<->E
        this.velocityChanged = true; // velocityChanged
    }

    private void slam() {
        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":wall.slam", 0.5F, 0.75F);
    }

    private void checkSpawnArea() {
        World w = this.worldObj;
        int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY), z = MathHelper.floor_double(this.posZ);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) {
            if (isUnbreakable(w.getBlock(x + i, y + j, z + k))) {
                this.setDead();
                return;
            }
        }
        if (isUnbreakable(w.getBlock(x + 2, y, z)) && isUnbreakable(w.getBlock(x - 2, y, z))) {
            this.motionZ = this.speed;
            this.motionX = this.motionY = 0;
            this.heading = 3;
        } else if (isUnbreakable(w.getBlock(x, y, z + 2)) && isUnbreakable(w.getBlock(x, y, z - 2))) {
            this.motionX = this.speed;
            this.motionY = this.motionZ = 0;
            this.heading = 5;
        } else {
            this.setDead();
            return;
        }
        this.newSpawn = false;
        this.velocityChanged = true;
    }

    /** 1.12 doJankSafetyCheck: removes other moving walls in the corridor ahead (up to the first block, 28 at most). */
    private void removeWallsAhead() {
        int h = this.heading();
        int dx = h == 5 ? 1 : h == 4 ? -1 : 0, dz = h == 3 ? 1 : h == 2 ? -1 : 0;
        int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY), z = MathHelper.floor_double(this.posZ);
        Vec3 from = Vec3.createVectorHelper(x, y, z), to = Vec3.createVectorHelper(x + dx * 28, y, z + dz * 28);
        MovingObjectPosition hit = this.worldObj.rayTraceBlocks(from, to); // rayTraceBlocks
        if (hit == null) return;
        AxisAlignedBB ray = AxisAlignedBB.getBoundingBox(Math.min(x, hit.blockX), y, Math.min(z, hit.blockZ),
                Math.max(x, hit.blockX), y, Math.max(z, hit.blockZ));
        for (Object o : this.worldObj.getEntitiesWithinAABBExcludingEntity(this, ray)) {
            if (o instanceof EntityMovingWall) ((Entity) o).setDead();
        }
    }

    /** 1.12 calculateAllCollisions: the block ray 12 motions ahead (entity hits did nothing in 1.12). */
    private void collide(double x, double y, double z) {
        if (this.motionX == 0 && this.motionZ == 0) return;
        Vec3 from = Vec3.createVectorHelper(x, y, z), to = Vec3.createVectorHelper(x + this.motionX * 12D, y, z + this.motionZ * 12D);
        MovingObjectPosition hit = this.worldObj.rayTraceBlocks(from, to);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        World w = this.worldObj;
        Block b = w.getBlock(hit.blockX, hit.blockY, hit.blockZ);
        if (isUnbreakable(b)) {
            int side = hit.sideHit;
            if (side == 2 || side == 3 || side == 4 || side == 5) {
                this.motionX *= -1;
                this.motionZ *= -1;
                this.heading = this.heading() ^ 1;
                this.velocityChanged = true;
                if (!w.isRemote) {
                    this.setHoldStill(true);
                    this.holdCount = 20;
                    this.slam();
                }
            }
            this.impacts += 2;
        } else if (b != Blocks.bedrock && !w.isRemote) { // bedrock
            w.func_147480_a(hit.blockX, hit.blockY, hit.blockZ, false); // func_147480_a = destroyBlock(x, y, z, drop)
        }
    }

    @Override
    public void moveEntity(double x, double y, double z) { } // moveEntity: none

    @Override
    public AxisAlignedBB getBoundingBox() { return this.boundingBox; } // solid for other entities

    @Override
    public AxisAlignedBB getCollisionBox(Entity e) { return null; } // getCollisionBox(Entity): no pushing by boats etc.

    @Override
    public boolean canBeCollidedWith() { return true; } // canBeCollidedWith

    @Override
    public boolean canBePushed() { return false; } // canBePushed

    @Override
    public void addVelocity(double x, double y, double z) { // addVelocity
        if (this.isHoldingStill()) this.motionX = this.motionY = this.motionZ = 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) { return false; }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() { return true; }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        if (nbt.hasKey("new_spawn")) this.newSpawn = nbt.getBoolean("new_spawn");
        this.isDungeonWall = nbt.getBoolean("isDungeonWall");
        this.heading = nbt.hasKey("heading") ? nbt.getInteger("heading") : -1;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        nbt.setBoolean("new_spawn", this.newSpawn);
        nbt.setBoolean("isDungeonWall", this.isDungeonWall);
        nbt.setInteger("heading", this.heading);
    }
}
