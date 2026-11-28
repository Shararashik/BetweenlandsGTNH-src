package wod.blbackport.entity.spirit;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 EntitySpikeWave: a group of root spikes shooting out of the ground at the given block positions
 * (after `delay` ticks: +0.25 up, then falling back with 0.05 gravity; dead when back at the origin height); while it
 * rises faster than 0.1, every living entity standing on one of the blocks takes `attackDamage` (bl.spikewave).
 * Positions are sent to the client with the spawn packet; the client builds the spike meshes (RenderSpikeWave).
 */
public class EntitySpikeWave extends Entity implements IEntityAdditionalSpawnData {

    public final List<int[]> positions = new ArrayList<int[]>();
    public int[] origin;
    public int delay;
    protected float attackDamage = 10.0F;
    @SideOnly(Side.CLIENT)
    public Object modelParts; // client: Map<int[], List<SpikeRenderer>>, built by RenderSpikeWave

    public EntitySpikeWave(World world) {
        super(world);
        this.setSize(1, 1);
        this.noClip = true; // noClip
        this.renderDistanceWeight = 10.0D; // renderDistanceWeight
    }

    public void setAttackDamage(float damage) {
        this.attackDamage = damage;
    }

    public void addPosition(int[] pos) {
        if (this.origin == null) {
            this.origin = pos;
            this.setPosition(pos[0] + 0.5D, pos[1], pos[2] + 0.5D);
            this.lastTickPosX = this.prevPosX = this.posX;
            this.lastTickPosY = this.prevPosY = this.posY;
            this.lastTickPosZ = this.prevPosZ = this.posZ;
        }
        this.positions.add(pos);
    }

    @Override
    public int getBrightnessForRender(float pt) { // getBrightnessForRender
        int x = MathHelper.floor_double(this.posX), z = MathHelper.floor_double(this.posZ), y = MathHelper.floor_double(this.posY) + 1;
        return this.worldObj.blockExists(x, y, z) ? this.worldObj.getLightBrightnessForSkyBlocks(x, y, z, 0) : 0;
    }

    @Override
    public void onUpdate() {
        // 1.7.10 counts ticksExisted in Entity.onEntityUpdate, which this onUpdate does not call (1.12 counts it in
        // World.updateEntity): without this the wave never got past its delay, never rose and never hurt (0.43)
        this.ticksExisted++;
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;
        this.motionX = this.motionZ = 0;
        if (this.origin == null) {
            if (!this.worldObj.isRemote) this.setDead();
            return;
        }
        if (!this.worldObj.isRemote && this.ticksExisted > this.delay + 100) this.setDead(); // safety
        if (this.ticksExisted >= this.delay) {
            if (this.worldObj.isRemote && this.ticksExisted == this.delay) {
                this.spawnEmergeParticles();
                this.worldObj.playSound(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":spiritTree.spikes", 0.7F,
                        0.9F + this.rand.nextFloat() * 0.2F, false);
            }
            if (this.ticksExisted == this.delay && this.motionY <= 0.0D) {
                this.motionY += 0.25D;
            } else {
                this.motionY -= 0.05D;
                if (!this.worldObj.isRemote && this.posY <= this.origin[1]) this.setDead();
            }
        } else {
            this.motionY = 0.0D;
        }
        if (this.posY + this.motionY <= this.origin[1]) {
            this.motionY = 0.0D;
            this.setPosition(this.posX, this.origin[1], this.posZ);
        } else {
            this.setPosition(this.posX, this.posY + this.motionY, this.posZ);
        }
        if (this.motionY > 0.1D && !this.worldObj.isRemote) {
            EntityDamageSource src = new EntityDamageSource("bl.spikewave", this);
            double oy = this.posY - this.origin[1];
            for (int[] p : this.positions) {
                AxisAlignedBB box = AxisAlignedBB.getBoundingBox(p[0] + 0.1D, p[1] + oy + 0.3D, p[2] + 0.1D, p[0] + 0.9D, p[1] + oy + 1.1D, p[2] + 0.9D);
                for (Object o : this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                    ((EntityLivingBase) o).attackEntityFrom(src, this.attackDamage);
                }
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private void spawnEmergeParticles() {
        if (this.positions.isEmpty()) return;
        int n = 8 + this.rand.nextInt(8);
        for (int i = 0; i < n; i++) {
            int[] p = this.positions.get(this.rand.nextInt(this.positions.size()));
            wod.blbackport.client.particle.RootSpikeFX.spawn(this.worldObj, p[0] + this.rand.nextDouble(), p[1] + 1, p[2] + this.rand.nextDouble(),
                    (this.rand.nextDouble() - 0.5D) * 0.8F, 0.1D + this.rand.nextDouble() * 0.4F, (this.rand.nextDouble() - 0.5D) * 0.8F, 0.5F,
                    this.rand.nextInt(40) == 0); // scale 0.5: 1.12 default
        }
        for (int[] p : this.positions) {
            Block b = this.worldObj.getBlock(p[0], p[1], p[2]);
            if (b.isAir(this.worldObj, p[0], p[1], p[2])) continue;
            int dust = 1 + this.rand.nextInt(3);
            for (int i = 0; i < dust; i++) {
                this.worldObj.spawnParticle("blockdust_" + Block.getIdFromBlock(b) + "_" + this.worldObj.getBlockMetadata(p[0], p[1], p[2]),
                        p[0] + this.rand.nextDouble(), p[1] + 1, p[2] + this.rand.nextDouble(),
                        (this.rand.nextDouble() - 0.5D) * 0.3F, 0.1D + this.rand.nextDouble() * 0.2F, (this.rand.nextDouble() - 0.5D) * 0.3F);
            }
        }
    }

    @Override
    public boolean handleWaterMovement() { return false; } // handleWaterMovement

    @Override
    protected boolean canTriggerWalking() { return false; }

    @Override
    public boolean canBePushed() { return false; }

    @Override
    public boolean isInRangeToRenderDist(double distSq) { return distSq < 64 * 64; } // isInRangeToRenderDist

    @Override
    public void writeSpawnData(ByteBuf data) {
        data.writeInt(this.positions.size());
        for (int[] p : this.positions) {
            data.writeInt(p[0]);
            data.writeInt(p[1]);
            data.writeInt(p[2]);
        }
        data.writeInt(this.delay);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        this.positions.clear();
        this.origin = null;
        int n = data.readInt();
        for (int i = 0; i < n; i++) this.addPosition(new int[]{data.readInt(), data.readInt(), data.readInt()});
        this.delay = data.readInt();
    }

    @Override
    protected void entityInit() {
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        this.delay = nbt.getInteger("delay");
        this.positions.clear();
        this.origin = null;
        NBTTagList list = nbt.getTagList("positions", 11);
        for (int i = 0; i < list.tagCount(); i++) {
            int[] a = list.func_150306_c(i);
            if (a.length == 3) this.addPosition(a);
        }
        this.attackDamage = nbt.getFloat("attackDamage");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        nbt.setInteger("delay", this.delay);
        NBTTagList list = new NBTTagList();
        for (int[] p : this.positions) list.appendTag(new NBTTagIntArray(p));
        nbt.setTag("positions", list);
        nbt.setFloat("attackDamage", this.attackDamage);
    }
}
