package wod.blbackport.entity.dungeon;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityCCGroundSpawner, the Crypt Crawler pit (an EntityProximitySpawner, 3 x 0.5, invisible except the funnel drawn
 * into the pit). Every 60 ticks: for every survival player within 8 blocks around and 2 up or down that it sees (from 1
 * block above the pit), unless 4 crawlers are already that close, one Crypt Crawler (random kind, as natural ones) digs out
 * of the floor (sound cryptCrawler.dig, goop particles) and jumps up. A falling block landing in it (the beam hanging over
 * the pit, dropped by cutting its hangers) plugs it for good. A creative player's hit marks it for removal: it goes once
 * no crawler is in it.
 * Dungeon kind: at the bottom of the four spherical chambers of the Sludge Worm Dungeon, not used up.
 * World kind (0.139, 1.12 blood sky spawn, see world/BloodSkyPits): dug into the ground when spawned (the 3 x 3 ground
 * blocks, the plants on them and the 3 x 3 below are saved, the ground becomes a pit one block deep with compacted mud at the bottom; 1.12 puts
 * compacted mud slopes around, here our funnel is drawn into the pit), works only while the Blood Sky lasts, after 5
 * crawlers it goes; gone (Blood Sky over, used up, plugged, creative hit) it puts the saved blocks back (roof collapse
 * sound).
 */
public class EntityCCGroundSpawner extends Entity {

    private static final int MAX_USES = 5;

    private boolean canBeRemovedSafely;
    private boolean worldSpawned;
    private int spawnCount;
    /** World kind: the origin and the 27 saved blocks (3 x 3 of the plants above the ground, the ground and below), ids and metas. */
    private int[] origin;
    private int[] savedIds, savedMetas;

    public EntityCCGroundSpawner(World world) {
        super(world);
        this.setSize(3.0F, 0.5F);
        this.noClip = true;
    }

    @Override
    protected void entityInit() { }

    public boolean isWorldSpawned() { return this.worldSpawned; }

    // 0.141: hooks for the Heavy Rain worm pit (1.12 EntityWormGroundSpawner extends EntityCCGroundSpawner)
    /** The Betweenlands event the world kind works in. */
    protected String eventName() { return "bloodSky"; }
    protected int maxUses() { return MAX_USES; }
    /** No new mob if this many of this class are already within 8 blocks around and 2 up or down. */
    protected Class<? extends Entity> countedClass() { return EntityCryptCrawler.class; }
    /** A new mob digging out of the pit at (x, y, z) (the pit bottom), before it is spawned. */
    protected net.minecraft.entity.EntityLiving createSpawn(int x, int y, int z) {
        EntityCryptCrawler c = new EntityCryptCrawler(this.worldObj);
        c.setLocationAndAngles(x + 0.5D, y - 1.5D, z + 0.5D, this.rand.nextFloat() * 360F, 0.0F);
        return c;
    }
    protected String pitName() { return "Blood Sky crawler pit"; }

    /**
     * World kind: saves the ground at (x, y, z) (the ground block, center of 3 x 3) and the layer below, digs the pit
     * (the ground layer becomes air, the layer below compacted mud) and puts the spawner at its bottom.
     */
    public void digInto(int x, int y, int z) {
        World w = this.worldObj;
        this.worldSpawned = true;
        this.origin = new int[]{x, y, z};
        this.savedIds = new int[27];
        this.savedMetas = new int[27];
        int i = 0;
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) for (int oy = -1; oy <= 1; oy++) {
            this.savedIds[i] = Block.getIdFromBlock(w.getBlock(x + ox, y - oy, z + oz)); // getIdFromBlock
            this.savedMetas[i++] = w.getBlockMetadata(x + ox, y - oy, z + oz);
        }
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            w.setBlock(x + ox, y + 1, z + oz, net.minecraft.init.Blocks.air, 0, 2); // plants on the ground
            w.setBlock(x + ox, y, z + oz, net.minecraft.init.Blocks.air, 0, 3);
            w.setBlock(x + ox, y - 1, z + oz, WoDBetweenlandsBackport.compactedMud, 0, 3);
        }
        this.setPosition(x + 0.5D, y, z + 0.5D);
    }

    private void restore() {
        if (this.origin == null || this.savedIds == null) return;
        World w = this.worldObj;
        int x = this.origin[0], y = this.origin[1], z = this.origin[2];
        for (int oy = 1; oy >= -1; oy--) for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) { // bottom up: plants last
            int i = ((ox + 1) * 3 + (oz + 1)) * 3 + (oy + 1);
            Block b = Block.getBlockById(this.savedIds[i]); // getBlockById
            w.setBlock(x + ox, y - oy, z + oz, b, this.savedMetas[i], 3);
        }
        w.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, WoDBetweenlandsBackport.MODID + ":roof.collapse", 1.0F, 1.0F);
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] %s at %d %d %d closed (%d mobs)", this.pitName(), x, y, z, this.spawnCount);
        this.origin = null;
    }

    @Override
    public void setDead() { // setDead
        if (!this.worldObj.isRemote && this.worldSpawned) this.restore();
        super.setDead();
    }

    @Override
    public void onUpdate() { // onUpdate
        this.ticksExisted++;
        World w = this.worldObj;
        int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY), z = MathHelper.floor_double(this.posZ);
        if (!w.isRemote) {
            if (this.worldSpawned && !wod.blbackport.block.Simulacrum.eventActive(w, this.eventName())) {
                this.setDead();
                return;
            }
            if (w.getTotalWorldTime() % 60 == 0) this.checkArea(x, y, z);
            if (this.isDead) return;
            if (!w.getEntitiesWithinAABB(EntityFallingBlock.class, this.boundingBox).isEmpty()) { // plugged
                if (!this.worldSpawned) w.setBlockToAir(x, y, z);
                this.setDead();
                return;
            }
        }
        this.setPosition(x + 0.5D, y, z + 0.5D);
        this.prevPosX = this.lastTickPosX = this.posX;
        this.prevPosY = this.lastTickPosY = this.posY;
        this.prevPosZ = this.lastTickPosZ = this.posZ;
    }

    private void checkArea(int x, int y, int z) {
        World w = this.worldObj;
        if (this.canBeRemovedSafely && this.canBeRemovedNow()) {
            this.setDead();
            return;
        }
        if (w.difficultySetting == EnumDifficulty.PEACEFUL) return;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 8, y - 2, z - 8, x + 9, y + 3, z + 9);
        if (w.getEntitiesWithinAABB(this.countedClass(), box).size() >= 4) return;
        for (Object o : w.getEntitiesWithinAABB(EntityPlayer.class, box)) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode) continue;
            if (!this.canSee(p) || this.canBeRemovedSafely) return;
            if (this.worldSpawned) this.spawnCount++;
            net.minecraft.entity.EntityLiving c = this.createSpawn(x, y, z);
            c.onSpawnWithEgg(null); // onSpawnWithEgg: kind and equipment
            w.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, WoDBetweenlandsBackport.MODID + ":cryptCrawler.dig", 0.5F, 1.0F);
            w.spawnEntityInWorld(c);
            w.setEntityState(this, (byte) 100);
            c.motionY += 0.5D;
            if (this.worldSpawned && this.spawnCount >= this.maxUses()) this.canBeRemovedSafely = true;
        }
    }

    /** As canEntityBeSeen from 1 block above the pit (1.12 eye height = height + 0.5). */
    private boolean canSee(Entity e) {
        Vec3 from = Vec3.createVectorHelper(this.posX, this.posY + 1.0D, this.posZ);
        Vec3 to = Vec3.createVectorHelper(e.posX, e.posY + e.getEyeHeight(), e.posZ);
        return this.worldObj.rayTraceBlocks(from, to) == null; // rayTraceBlocks
    }

    private boolean canBeRemovedNow() {
        AxisAlignedBB dead = this.boundingBox.expand(0.0D, 1.0D, 0.0D).getOffsetBoundingBox(0.0D, -0.5D, 0.0D); // expand, getOffsetBoundingBox
        return this.worldObj.getEntitiesWithinAABB(this.countedClass(), dead).isEmpty();
    }

    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        if (id == 100) {
            for (int i = 0; i <= 200; i++) {
                this.worldObj.spawnParticle("snowballpoof", this.posX + (this.rand.nextDouble() - 0.5D),
                        this.posY + this.rand.nextDouble() + 0.25F, this.posZ + (this.rand.nextDouble() - 0.5D), 0, 0, 0);
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source instanceof EntityDamageSource && source.getEntity() instanceof EntityPlayer
                && ((EntityPlayer) source.getEntity()).capabilities.isCreativeMode) this.canBeRemovedSafely = true;
        return false;
    }

    @Override
    public boolean canBeCollidedWith() { return true; } // canBeCollidedWith (can be hit)

    @Override
    public boolean canBePushed() { return false; }

    @Override
    public void addVelocity(double x, double y, double z) { }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() { return true; }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        this.canBeRemovedSafely = nbt.getBoolean("remove_safely");
        this.worldSpawned = nbt.getBoolean("world_spawned");
        this.spawnCount = nbt.getInteger("spawn_count");
        if (nbt.hasKey("originPos")) {
            this.origin = nbt.getIntArray("originPos");
            this.savedIds = nbt.getIntArray("tempBlockIds");
            this.savedMetas = nbt.getIntArray("tempBlockMetas");
            if (this.origin.length != 3 || this.savedIds.length != 27 || this.savedMetas.length != 27) this.origin = null;
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        nbt.setBoolean("remove_safely", this.canBeRemovedSafely);
        nbt.setBoolean("world_spawned", this.worldSpawned);
        nbt.setInteger("spawn_count", this.spawnCount);
        if (this.origin != null) {
            nbt.setIntArray("originPos", this.origin);
            nbt.setIntArray("tempBlockIds", this.savedIds);
            nbt.setIntArray("tempBlockMetas", this.savedMetas);
        }
    }
}
