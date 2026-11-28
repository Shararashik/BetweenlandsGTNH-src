package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.entities.particles.EntityWeedWoodRustleFX;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityGreebling: sits on the edge of a ledge (facing the drop) and plays music: type 0 a lute, type 1 a cup
 * and a stick; a group gets both. Never moves, cannot be pushed. When a player (not creative, not invisible) comes
 * within 4.5 blocks around and 5 up/down, it spins up and vanishes in a puff of weedwood leaves (8 ticks).
 * Music: GreebmingMusic on the client (1.12 EntityMusic layers GREEBLING_1/2, range 40, volume 0.75).
 */
public class EntityGreebling extends EntityCreature implements IEntityBL, ISpawnLogged {

    protected static final byte EVENT_START_DISAPPEARING = 40, EVENT_DISAPPEAR = 41;
    private static final int DW_TYPE = 16, DW_FACING = 17;
    /** 1.12 EnumFacing horizontal index (S, W, N, E) -> yaw 0, 90, 180, 270. */

    public int disappearTimer = 0;
    /** Set by GreeblingSpawnEntry before the spawner calls onSpawnWithEgg(null): facing toward the drop, type of the group. */
    public int presetFacing = -1, presetType = -1;

    public EntityGreebling(World world) {
        super(world);
        this.setSize(1.0F, 0.75F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_TYPE, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_FACING, Byte.valueOf((byte) 2));
    }

    /** 1.12 GreeblingGroup: the second and later greeblings of a spawn group take the type the group still lacks. */
    public static final class GreeblingGroup implements IEntityLivingData {
        public boolean hasType1, hasType2;
        public int count;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg
        data = super.onSpawnWithEgg(data);
        if (this.presetType >= 0) { // natural spawn: the BL 1.7.10 spawner passes no shared group data
            this.setType(this.presetType);
            this.setFacing(this.presetFacing >= 0 ? this.presetFacing : this.rand.nextInt(4));
            return data;
        }
        if (data == null) data = new GreeblingGroup();
        if (data instanceof GreeblingGroup) {
            GreeblingGroup group = (GreeblingGroup) data;
            if (group.count > 0 && (!group.hasType1 || !group.hasType2)) {
                this.setType(group.hasType1 ? 1 : 0);
            } else {
                this.setType(this.rand.nextInt(2));
            }
            if (this.getType() == 0) group.hasType1 = true;
            else group.hasType2 = true;
            group.count++;
        } else {
            this.setType(this.rand.nextInt(2));
        }
        this.setFacing(this.rand.nextInt(4));
        return data;
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled: the task AI (none); the old 1.7.10 EntityCreature AI would wander off
        return true;
    }

    public void setType(int type) {
        this.dataWatcher.updateObject(DW_TYPE, Byte.valueOf((byte) type));
    }

    public int getType() {
        return this.dataWatcher.getWatchableObjectByte(DW_TYPE);
    }

    /** Horizontal index as 1.12 EnumFacing: 0 south, 1 west, 2 north, 3 east. */
    public void setFacing(int facing) {
        this.dataWatcher.updateObject(DW_FACING, Byte.valueOf((byte) (facing & 3)));
    }

    public int getFacing() {
        return this.dataWatcher.getWatchableObjectByte(DW_FACING) & 3;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float yaw = this.getFacing() * 90.0F;
        this.prevRotationPitch = this.rotationPitch = 0.0F;
        this.prevRotationYaw = this.rotationYaw = yaw;
        this.prevRenderYawOffset = this.renderYawOffset = yaw; // prevRenderYawOffset, renderYawOffset
        this.prevRotationYawHead = this.rotationYawHead = yaw; // prevRotationYawHead, rotationYawHead

        if (this.disappearTimer > 0 && this.disappearTimer < 8) this.disappearTimer++;

        if (!this.worldObj.isRemote) {
            if (this.disappearTimer == 5) this.worldObj.setEntityState(this, EVENT_DISAPPEAR); // setEntityState
            if (this.disappearTimer >= 8) this.setDead();
            if (this.disappearTimer == 0) {
                List<?> players = this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.expand(4.5D, 5.0D, 4.5D));
                for (Object o : players) {
                    EntityPlayer p = (EntityPlayer) o;
                    if (p.capabilities.isCreativeMode || p.isInvisible()) continue; // creative, invisible
                    this.disappearTimer++;
                    this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ,
                            WoDBetweenlandsBackport.MODID + ":greebling.vanish", 1.0F, 1.0F);
                    this.worldObj.setEntityState(this, EVENT_START_DISAPPEARING);
                    break;
                }
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        if (id == EVENT_START_DISAPPEARING) this.disappearTimer = 1;
        else if (id == EVENT_DISAPPEAR) leafEffects(this, 1.3F);
    }

    /** 1.12 doLeafEffects: 40 weedwood leaves (1.7.10 EntityWeedWoodRustleFX) bursting from the creature. */
    @SideOnly(Side.CLIENT)
    public static void leafEffects(Entity e, float yOffset) {
        java.util.Random r = e.worldObj.rand;
        for (int i = 0; i < 40; i++) {
            float dx = r.nextFloat() - 0.5F, dy = r.nextFloat() - 0.1F, dz = r.nextFloat() - 0.5F;
            float mag = 0.08F + r.nextFloat() * 0.07F;
            EntityWeedWoodRustleFX fx = new EntityWeedWoodRustleFX(e.worldObj, e.posX, e.posY + yOffset, e.posZ);
            fx.motionX = dx * mag;
            fx.motionY = dy * mag;
            fx.motionZ = dz * mag;
            Minecraft.getMinecraft().effectRenderer.addEffect(fx); // effectRenderer.addEffect
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("type", this.getType());
        nbt.setInteger("facing", this.getFacing());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        this.setType(nbt.getInteger("type"));
        this.setFacing(nbt.getInteger("facing"));
    }

    @Override
    public void knockBack(Entity e, float strength, double x, double z) { // knockBack: none
    }

    @Override
    public boolean canBePushed() { // canBePushed
        return false;
    }

    @Override
    public boolean canBeCollidedWith() { // canBeCollidedWith
        return true;
    }

    @Override
    protected void collideWithNearbyEntities() { // collideWithNearbyEntities: none
    }

    @Override
    public void applyEntityCollision(Entity e) { // applyEntityCollision: none
    }

    @Override
    protected boolean canDespawn() { // canDespawn: they vanish when found anyway
        return true;
    }

    @Override
    public String pageName() {
        return null;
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
}
