package wod.blbackport.entity;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.EntityLurker;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityRockSnotTendril: flies from the Rock Snot toward its target (0.3 a tick); the first living it touches
 * (not a snot, not a Lurker, not a boss, not a player if the snot was placed) gets attached (rides it) and the tendril
 * pulls back (0.25 a tick). Without a catch it turns back after 20 ticks or when it hits a block. Back at the shell it
 * hands the catch over to the snot (if the snot holds nothing) and disappears. Not saved.
 */
public class EntityRockSnotTendril extends Entity implements IEntityAdditionalSpawnData {

    private static final int DW_EXTENDING = 16, DW_HOLDING = 17;
    public EntityRockSnot parent;

    public EntityRockSnotTendril(World world) {
        super(world);
        this.setSize(0.25F, 0.25F);
    }

    public EntityRockSnotTendril(EntityRockSnot parent) {
        super(parent.worldObj);
        this.setSize(0.25F, 0.25F);
        this.parent = parent;
        this.ignoreFrustumCheck = true; // ignoreFrustumCheck
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(DW_EXTENDING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_HOLDING, Byte.valueOf((byte) 0));
    }

    /** Back in the shell with a catch: stays there and keeps it (the shell itself cannot, see EntityRockSnot.holder). */
    public boolean isHolding() {
        return this.dataWatcher.getWatchableObjectByte(DW_HOLDING) != 0;
    }

    public boolean getExtending() {
        return this.dataWatcher.getWatchableObjectByte(DW_EXTENDING) != 0;
    }

    public void setExtending(boolean extending) {
        this.dataWatcher.updateObject(DW_EXTENDING, Byte.valueOf((byte) (extending ? 1 : 0)));
    }

    public EntityRockSnot getParentEntity() {
        return this.parent;
    }

    @Override
    public void onUpdate() {
        if (!this.worldObj.isRemote && (this.parent == null || this.parent.isDead)) {
            this.setDead();
            return;
        }
        if (this.isHolding()) {
            if (this.parent != null) {
                this.setPosition(this.parent.posX, this.parent.posY + this.parent.height * 0.5D, this.parent.posZ);
            }
            this.motionX = this.motionY = this.motionZ = 0.0D;
            if (!this.worldObj.isRemote && (this.riddenByEntity == null || this.riddenByEntity.isDead)) {
                this.setDead(); // eaten, killed or got out (a player sneaks)
                this.parent.setTendrilCount(Math.max(0, this.parent.getTendrilCount() - 1));
                if (this.parent.holder == this) this.parent.holder = null;
            }
            super.onUpdate();
            return;
        }
        this.checkCollision();
        if (this.parent != null && !this.getExtending()) {
            this.returnToParent();
            double ddx = this.parent.posX - this.posX, ddz = this.parent.posZ - this.posZ;
            double ddy = this.parent.posY + this.parent.height * 0.5D - this.posY;
            // 1.12: boxes intersect; also within 0.75 of the shell centre, or pulling for over 5 s (stuck on a block)
            if (this.boundingBox.intersectsWith(this.parent.boundingBox) || ddx * ddx + ddy * ddy + ddz * ddz < 0.5625D || this.ticksExisted > 100) {
                if (this.posX != this.parent.posX || this.posZ != this.parent.posZ) {
                    this.setPosition(this.parent.posX, this.parent.posY + this.parent.height * 0.5D, this.parent.posZ);
                }
                this.motionX = this.motionY = this.motionZ = 0.0D;
                if (!this.worldObj.isRemote) {
                    Entity caught = this.riddenByEntity;
                    if (caught != null && this.parent.getHeld() == null) {
                        // keep the catch: in 1.7.10 it cannot ride the shell under water (see EntityRockSnot.holder)
                        this.dataWatcher.updateObject(DW_HOLDING, Byte.valueOf((byte) 1));
                        this.parent.holder = this;
                        this.parent.setAttackTarget(null); // setAttackTarget: no more tendrils while eating
                    } else {
                        if (caught != null) caught.mountEntity(null); // mountEntity(null): the shell is already full
                        this.setDead();
                        this.parent.setTendrilCount(Math.max(0, this.parent.getTendrilCount() - 1));
                    }
                }
            }
        }
        if (this.parent != null && !this.worldObj.isRemote && this.getExtending()
                && (this.riddenByEntity == null && this.ticksExisted > 20 || this.isCollidedVertically)) { // isCollided
            this.setExtending(false);
        }
        if (this.worldObj.isRemote && this.worldObj.getTotalWorldTime() % 5L == 0L) {
            this.worldObj.spawnParticle("dripWater", this.posX + this.rand.nextFloat() * 0.25D, this.posY,
                    this.posZ + this.rand.nextFloat() * 0.25D, 0, 0, 0);
        }
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        super.onUpdate();
    }

    public void moveToTarget(double tx, double ty, double tz, float velocity) {
        float dist = MathHelper.sqrt_double(tx * tx + ty * ty + tz * tz);
        if (dist < 1.0E-4F) dist = 1.0E-4F;
        tx = tx / dist * velocity;
        ty = ty / dist * velocity;
        tz = tz / dist * velocity;
        this.motionX = tx;
        this.motionY = ty;
        this.motionZ = tz;
        float h = MathHelper.sqrt_double(tx * tx + tz * tz);
        this.rotationYaw = (float) (Math.atan2(tx, tz) * 180.0D / Math.PI);
        this.rotationPitch = (float) (Math.atan2(ty, h) * 180.0D / Math.PI);
        this.prevRotationYaw = this.rotationYaw;
        this.prevRotationPitch = this.rotationPitch;
    }

    private void checkCollision() {
        if (this.parent == null) return;
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.boundingBox);
        for (Object o : list) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (!EntityRockSnot.isCatchable(e)) continue;
            if (e instanceof EntityPlayer && (this.parent.placedByPlayer || ((EntityPlayer) e).capabilities.isCreativeMode) || this.parent.getHeld() != null) return;
            if (this.riddenByEntity == null && e.ridingEntity == null) { // nothing caught, the creature rides nothing
                if (!this.worldObj.isRemote) {
                    e.mountEntity(this); // mountEntity
                    this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":rockSnot.attach", 1.0F, 1.0F);
                    if (this.getExtending()) this.setExtending(false);
                }
                this.returnToParent();
            }
        }
    }

    public void returnToParent() {
        double tx = this.parent.posX - this.posX;
        double ty = this.parent.posY + this.parent.height * 0.5D - this.posY + this.height * 0.5D;
        double tz = this.parent.posZ - this.posZ;
        this.moveToTarget(tx, ty, tz, 0.25F);
    }

    @Override
    public void updateRiderPosition() { // updateRiderPosition
        if (this.riddenByEntity != null) {
            Entity e = this.riddenByEntity;
            e.fallDistance = 0.0F; // fallDistance
            if (this.isHolding() && this.parent != null) {
                this.parent.positionHeld(e);
                return;
            }
            e.setPosition(this.posX, this.posY + this.height + e.yOffset, this.posZ);
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) { // writeToNBTOptional: never saved
        return false;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt(this.parent != null ? this.parent.getEntityId() : -1);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        int id = buffer.readInt();
        Entity e = id < 0 ? null : this.worldObj.getEntityByID(id);
        if (e instanceof EntityRockSnot) this.parent = (EntityRockSnot) e;
    }
}
