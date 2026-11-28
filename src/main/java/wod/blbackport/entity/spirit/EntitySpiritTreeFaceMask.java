package wod.blbackport.entity.spirit;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 EntitySpiritTreeFaceMask: a spirit tree face mask hung on a wall like a painting (large 32x32 px,
 * small 16x16 px). Broken: wood break sound and the mask item (not in creative, only with doEntityDrops). The type and
 * the hanging block / direction go to the client in the spawn data (1.7.10 paintings use their own spawn packet).
 * 1.7.10 hanging entities store the wall block itself (1.12: the block in front of it); direction 0..3 = S, W, N, E,
 * yaw = direction * 90 as in 1.12.
 */
public class EntitySpiritTreeFaceMask extends EntityHanging implements IEntityAdditionalSpawnData {

    private boolean large;

    public EntitySpiritTreeFaceMask(World world) {
        super(world);
    }

    public EntitySpiritTreeFaceMask(World world, int x, int y, int z, int direction, boolean large) {
        super(world);
        this.field_146063_b = x;
        this.field_146064_c = y;
        this.field_146062_d = z;
        this.large = large;
        this.setDirection(direction); // setDirection
    }

    public boolean isLarge() { return this.large; }

    @Override
    public int getWidthPixels() { return this.large ? 32 : 16; } // getWidthPixels

    @Override
    public int getHeightPixels() { return this.large ? 32 : 16; } // getHeightPixels

    @Override
    public void onBroken(Entity breaker) { // onBroken
        // 1.7.10 has no doEntityDrops game rule (unknown rules read as false); paintings always drop
        this.playSound("dig.wood", 1.0F, 1.0F);
        if (breaker instanceof EntityPlayer && ((EntityPlayer) breaker).capabilities.isCreativeMode) return;
        net.minecraft.item.Item item = this.large ? WoDBetweenlandsBackport.spiritTreeFaceLargeMask : WoDBetweenlandsBackport.spiritTreeFaceSmallMask;
        if (item != null) this.entityDropItem(new ItemStack(item), 0.0F);
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) { // setPositionAndRotation2: keep the wall position
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("type", this.large ? 0 : 1); // 1.12 Type ordinal: LARGE 0, SMALL 1
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        this.large = nbt.getInteger("type") == 0; // before super: it calls setDirection, which needs the size
        super.readEntityFromNBT(nbt);
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeBoolean(this.large);
        buf.writeInt(this.field_146063_b);
        buf.writeInt(this.field_146064_c);
        buf.writeInt(this.field_146062_d);
        buf.writeByte(this.hangingDirection);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        this.large = buf.readBoolean();
        this.field_146063_b = buf.readInt();
        this.field_146064_c = buf.readInt();
        this.field_146062_d = buf.readInt();
        this.setDirection(buf.readByte());
    }
}
