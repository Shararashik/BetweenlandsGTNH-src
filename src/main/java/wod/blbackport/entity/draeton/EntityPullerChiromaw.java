package wod.blbackport.entity.draeton;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import wod.blbackport.content.ChiromawPets;
import wod.blbackport.entity.EntityChiromawTame;

/**
 * 1.12 EntityPullerChiromaw: a tame chiromaw pulling a Draeton. While attached its AI and own movement are off, the
 * server puts it on its physics part every tick (the tracker sends it to the clients), it is not saved with the chunk
 * (the carriage keeps it in its puller slot item), it can't be mounted or caught with the net.
 */
public class EntityPullerChiromaw extends EntityChiromawTame implements IPuller, IEntityAdditionalSpawnData {

    private int carriageId = -1, slot;
    private int orphanTicks;

    public EntityPullerChiromaw(World world) {
        super(world);
    }

    @Override
    public void setPuller(EntityDraeton carriage, int slot) {
        this.carriageId = carriage.getEntityId();
        this.slot = slot;
        this.setSitting(false); // setSitting
    }

    @Override
    public int getCarriageId() { return this.carriageId; }

    @Override
    public int getSlot() { return this.slot; }

    @Override
    public float getPull(float pull) { return pull; }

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
        EntityChiromawTame e = new EntityChiromawTame(this.worldObj);
        NBTTagCompound n = new NBTTagCompound();
        this.writeToNBT(n); // writeToNBT
        UUID u = UUID.randomUUID(); // a new entity
        n.setLong("UUIDMost", u.getMostSignificantBits());
        n.setLong("UUIDLeast", u.getLeastSignificantBits());
        e.readFromNBT(n); // readFromNBT
        e.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, 0.0F);
        return e;
    }

    @Override
    public ItemStack toItem() {
        Entity released = this.createReleasedEntity();
        NBTTagCompound n = new NBTTagCompound();
        if (!released.writeMountToNBT(n)) return null; // with the entity id
        ItemStack s = new ItemStack(this.getElectricBoogaloo() ? ChiromawPets.chiromawTameLightning : ChiromawPets.chiromawTame);
        s.setTagCompound(new NBTTagCompound());
        s.getTagCompound().setTag("Entity", n);
        if (this.hasCustomNameTag()) s.setStackDisplayName(this.getCustomNameTag()); // custom name
        return s;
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
            if (++this.orphanTicks > 2 && this.isEntityAlive()) this.setDead(); // the carriage is gone or let go of it
            return;
        }
        this.orphanTicks = 0;
        part.applyTo(this);
    }

    @Override
    protected void updateAITasks() {} // updateAITasks: off while pulling

    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // moveEntityWithHeading: the carriage moves it
        this.prevLimbSwingAmount = this.limbSwingAmount;
        this.limbSwingAmount += (0.3F - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Override
    public boolean interact(EntityPlayer player) { return false; } // interact: no mounting, no feeding

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.inWall) return false; // inWall
        return super.attackEntityFrom(source, damage);
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) { return false; } // writeToNBTOptional: saved by the carriage

    @Override
    public boolean writeMountToNBT(NBTTagCompound nbt) { return false; } // writeMountToNBT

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
