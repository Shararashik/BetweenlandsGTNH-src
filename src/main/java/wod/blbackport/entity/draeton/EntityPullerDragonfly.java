package wod.blbackport.entity.draeton;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.EntityDragonFly;


/**
 * 1.12 EntityPullerDragonfly on the BL 1.7.10 dragonfly (0.120, item caught with the BL net): pulls with 0.4 of the chiromaw's strength.
 * Its own flying is off while attached; the server puts it on its physics part.
 */
public class EntityPullerDragonfly extends EntityDragonFly implements IPuller, IEntityAdditionalSpawnData {

    private int carriageId = -1, slot;
    private int orphanTicks;

    public EntityPullerDragonfly(World world) {
        super(world);
    }

    @Override
    public void setPuller(EntityDraeton carriage, int slot) {
        this.carriageId = carriage.getEntityId();
        this.slot = slot;
    }

    @Override
    public int getCarriageId() { return this.carriageId; }

    @Override
    public int getSlot() { return this.slot; }

    @Override
    public float getPull(float pull) { return pull * 0.4F; }

    @Override
    public float getCarriageDrag(float drag) { return drag; }

    @Override
    public float getDrag(float drag) { return drag; }

    public EntityDraeton getCarriage() {
        Entity e = this.worldObj.getEntityByID(this.carriageId);
        return e instanceof EntityDraeton && !e.isDead ? (EntityDraeton) e : null;
    }

    @Override
    public Entity createReleasedEntity() {
        EntityDragonFly e = new EntityDragonFly(this.worldObj);
        e.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, 0.0F);
        e.setHealth(this.getHealth()); // setHealth
        return e;
    }

    @Override
    public ItemStack toItem() {
        return new ItemStack(wod.blbackport.content.DraetonItems.dragonfly);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        EntityDraeton c = this.getCarriage();
        if (this.worldObj.isRemote) {
            if (c != null) {
                c.registerClientPuller(this);
                c.stepClientPuller(this);
            }
            return;
        }
        EntityDraeton.PhysicsPart part = c != null ? c.getPullerPart(this.slot) : null;
        if (part == null || part.entity != this) {
            if (++this.orphanTicks > 2 && this.isEntityAlive()) this.setDead();
            return;
        }
        this.orphanTicks = 0;
        part.applyTo(this);
    }

    @Override
    protected void updateAITasks() {} // updateAITasks

    @Override
    public void flyAbout() {}

    @Override
    public void flyToTarget() {}

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {} // moveEntityWithHeading

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.inWall) return false;
        return super.attackEntityFrom(source, damage);
    }

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) { return false; }

    @Override
    public boolean writeMountToNBT(NBTTagCompound nbt) { return false; }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int inc) { // setPositionAndRotation2
        if (this.carriageId < 0) super.setPositionAndRotation2(x, y, z, yaw, pitch, inc); // attached: the carriage's sync moves it (0.117)
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeInt(this.carriageId);
        buf.writeByte(this.slot);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        this.carriageId = buf.readInt();
        this.slot = buf.readByte();
    }
}
