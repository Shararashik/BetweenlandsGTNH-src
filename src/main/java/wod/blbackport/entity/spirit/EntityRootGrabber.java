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
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 EntityRootGrabber (the spirit tree boss's grab attack; the decay pit's chain variant is not
 * ported): a 2x2 ring of root spikes rising under the target; after `delay` ticks it snaps shut, the one living entity
 * inside (not creative) is pulled to its centre and held 12 s (1.12 elixir Root Bound, here Slowness XI and the
 * grabbed one is pulled back to the centre every tick while it stays inside); then (or after 1 s if it caught nothing) it
 * retracts. Hitting it damages it by 0.05 (20 hits break it; creative players break it at once).
 */
public class EntityRootGrabber extends Entity implements IEntityAdditionalSpawnData {

    private static final int DAMAGE = 16, RETRACT = 17, LOW = 18;
    public static final byte EVENT_BROKEN = 40, EVENT_HIT = 41;
    protected int[] origin;
    protected int delay;
    protected int maxAge = 12 * 20;
    protected int prevAttackTicks = 0, attackTicks = 0, prevRetractTicks = 0, retractTicks = 0;
    protected boolean emergeSound = true, retractSound = true;
    protected EntityLivingBase grabbedEntity;
    @SideOnly(Side.CLIENT)
    public Object modelParts; // client: built by RenderRootGrabber

    public EntityRootGrabber(World world) {
        super(world);
        this.setSize(2, 2);
        this.noClip = true;
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(DAMAGE, Float.valueOf(0));
        this.dataWatcher.addObject(RETRACT, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(LOW, Byte.valueOf((byte) 0));
    }

    public float getDamage() { return this.dataWatcher.getWatchableObjectFloat(DAMAGE); }

    public void setDamage(float damage) {
        this.dataWatcher.updateObject(DAMAGE, Float.valueOf(damage));
        if (damage >= 1.0F && !this.worldObj.isRemote) {
            this.worldObj.setEntityState(this, EVENT_BROKEN);
            this.setDead();
        }
    }

    private boolean retracting() { return this.dataWatcher.getWatchableObjectByte(RETRACT) != 0; }

    public void setPosition(int[] pos, int delay) {
        this.origin = pos;
        this.setPosition(pos[0] + 0.5D, pos[1], pos[2] + 0.5D);
        this.lastTickPosX = this.prevPosX = this.posX;
        this.lastTickPosY = this.prevPosY = this.posY;
        this.lastTickPosZ = this.prevPosZ = this.posZ;
        this.delay = delay;
    }

    @Override
    public int getBrightnessForRender(float pt) {
        int x = MathHelper.floor_double(this.posX), z = MathHelper.floor_double(this.posZ), y = MathHelper.floor_double(this.posY + this.getEyeHeight());
        return this.worldObj.blockExists(x, y, z) ? this.worldObj.getLightBrightnessForSkyBlocks(x, y, z, 0) : 0;
    }

    /** Decay pit variant (0.86): the spikes stand 1.75 blocks lower, round the legs of the one grabbed. */
    public void setLow(boolean low) { this.dataWatcher.updateObject(LOW, Byte.valueOf((byte) (low ? 1 : 0))); }

    public boolean isLow() { return this.dataWatcher.getWatchableObjectByte(LOW) != 0; }

    /** Height of the spikes for drawing: getRootYOffset, lower for the decay pit variant. */
    public float getRenderYOffset(float pt) { return this.getRootYOffset(pt) - (this.isLow() ? 1.75F : 0.0F); }

    public float getRootYOffset(float pt) {
        float at = this.prevAttackTicks + (this.attackTicks - this.prevAttackTicks) * pt;
        float rt = this.prevRetractTicks + (this.retractTicks - this.prevRetractTicks) * pt;
        float y;
        if (at < 5) y = -2.5F + at / 5.0F;
        else if (at >= this.delay) y = -1.5F + Math.min(1.25F, (at - this.delay) / 0.5F);
        else y = -1.5F;
        return Math.max(-2.5F, y - rt / 5.0F * 2.5F);
    }

    private static boolean grabbable(EntityLivingBase e) {
        if (e.isEntityInvulnerable() || e instanceof EntitySpiritTreeFace) return false;
        return !(e instanceof EntityPlayer) || !((EntityPlayer) e).capabilities.isCreativeMode;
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
        this.prevAttackTicks = this.attackTicks;
        this.prevRetractTicks = this.retractTicks;
        World w = this.worldObj;
        if (this.attackTicks >= this.delay) {
            if (this.attackTicks == this.delay) {
                if (!w.isRemote) {
                    List<EntityLivingBase> targets = new ArrayList<EntityLivingBase>();
                    for (Object o : w.getEntitiesWithinAABB(EntityLivingBase.class, this.boundingBox)) if (grabbable((EntityLivingBase) o)) targets.add((EntityLivingBase) o);
                    if (!targets.isEmpty()) {
                        this.grabbedEntity = targets.get(this.rand.nextInt(targets.size()));
                        EntityLivingBase g = this.grabbedEntity;
                        g.setLocationAndAngles(this.posX, this.posY + 1, this.posZ, g.rotationYaw, g.rotationPitch); // setLocationAndAngles
                        g.motionX = g.motionZ = 0;
                        g.velocityChanged = true; // velocityChanged
                        if (g instanceof EntityPlayerMP) ((EntityPlayerMP) g).playerNetServerHandler.setPlayerLocation(g.posX, g.posY, g.posZ, g.rotationYaw, g.rotationPitch); // setPlayerLocation
                    }
                } else {
                    this.spawnExtendParticles();
                    w.playSound(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":spiritTree.spikeTrap", 1, 0.9F + this.rand.nextFloat() * 0.2F, false);
                }
            }
            if (!w.isRemote && this.grabbedEntity != null && !this.retracting()) {
                if (this.boundingBox.intersectsWith(this.grabbedEntity.boundingBox)) {
                    // 1.12 Root Bound: no movement, no jumping
                    this.grabbedEntity.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 5, 10, true)); // moveSlowdown XI
                    // 0.46: no jump potion (0.44 used amplifier 200 as a "negative jump": in 1.7.10 that is +20 blocks/tick,
                    // the author was thrown to y 435); instead the grabbed one is held at the centre
                    EntityLivingBase g = this.grabbedEntity;
                    g.motionX = g.motionZ = 0;
                    if (g.motionY > 0) g.motionY = 0;
                    double dx = g.posX - this.posX, dz = g.posZ - this.posZ, dy = g.posY - (this.posY + 1);
                    if (dx * dx + dz * dz > 0.09D || dy > 0.3D) {
                        if (g instanceof EntityPlayerMP) ((EntityPlayerMP) g).playerNetServerHandler.setPlayerLocation(this.posX, this.posY + 1, this.posZ, g.rotationYaw, g.rotationPitch);
                        else g.setPosition(this.posX, this.posY + 1, this.posZ);
                    }
                } else {
                    this.grabbedEntity = null;
                }
            }
            if (!w.isRemote) {
                if (this.grabbedEntity != null ? this.attackTicks >= this.delay + this.maxAge : this.attackTicks >= this.delay + 20) {
                    this.dataWatcher.updateObject(RETRACT, Byte.valueOf((byte) 1));
                }
            }
            if (this.retracting()) {
                this.retractTicks++;
                if (!w.isRemote && this.getRootYOffset(1) <= -2.4F) this.setDead();
            }
        }
        boolean retracting = this.retracting();
        if (w.isRemote && (this.attackTicks <= 5 || retracting)) {
            this.spawnBlockDust();
            if (this.emergeSound && !retracting) {
                this.emergeSound = false;
                w.playSound(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":spiritTree.spikeTrapEmerge", 1, 0.9F + this.rand.nextFloat() * 0.2F, false);
            }
            if (this.retractSound && retracting) {
                this.retractSound = false;
                w.playSound(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":spiritTree.spikeTrapEmerge", 1, 0.9F + this.rand.nextFloat() * 0.2F, false);
            }
        }
        this.attackTicks++;
    }

    private String dust(String kind, int x, int y, int z) {
        Block b = this.worldObj.getBlock(x, y, z);
        if (b.isAir(this.worldObj, x, y, z)) return null;
        return kind + "_" + Block.getIdFromBlock(b) + "_" + this.worldObj.getBlockMetadata(x, y, z);
    }

    @SideOnly(Side.CLIENT)
    protected void spawnExtendParticles() {
        for (int i = 0; i < 64; i++) {
            double dx = (this.rand.nextDouble() * 2 - 1) * this.width / 2, dy = this.height / 2.0D - 0.5D, dz = (this.rand.nextDouble() * 2 - 1) * this.width / 2;
            int by = MathHelper.floor_double(this.posY + dy);
            String p = this.dust("blockdust", MathHelper.floor_double(this.posX + dx), by, MathHelper.floor_double(this.posZ + dz));
            if (p != null) this.worldObj.spawnParticle(p, this.posX + dx, by + 1 + this.rand.nextDouble() * 0.5D, this.posZ + dz,
                    (this.rand.nextDouble() - 0.5D) * 0.15D, (this.rand.nextDouble() - 0.5D) * 0.15D + 0.3D, (this.rand.nextDouble() - 0.5D) * 0.15D);
        }
        for (int i = 0; i < 8; i++) {
            double dx = (this.rand.nextDouble() * 2 - 1) * this.width / 2, dy = this.height / 2.0D - 0.5D, dz = (this.rand.nextDouble() * 2 - 1) * this.width / 2;
            wod.blbackport.client.particle.RootSpikeFX.spawn(this.worldObj, this.posX + dx, this.posY + dy, this.posZ + dz,
                    (this.rand.nextDouble() - 0.5D) * 0.2D, (this.rand.nextDouble() - 0.5D) * 0.2D + 0.4D, (this.rand.nextDouble() - 0.5D) * 0.2D, 0.4F,
                    this.rand.nextInt(3) == 0);
        }
    }

    @SideOnly(Side.CLIENT)
    protected void spawnBlockDust() {
        for (int i = 0; i < 8; i++) {
            double dx = (this.rand.nextDouble() * 2 - 1) * this.width / 2, dy = this.height / 2.0D - 0.5D, dz = (this.rand.nextDouble() * 2 - 1) * this.width / 2;
            int by = MathHelper.floor_double(this.posY + dy);
            String p = this.dust("blockcrack", MathHelper.floor_double(this.posX + dx), by, MathHelper.floor_double(this.posZ + dz));
            if (p != null) this.worldObj.spawnParticle(p, this.posX + dx, by + 1, this.posZ + dz,
                    (this.rand.nextDouble() - 0.5D) * 0.15D, (this.rand.nextDouble() - 0.5D) * 0.15D, (this.rand.nextDouble() - 0.5D) * 0.15D);
        }
    }

    @Override
    public boolean handleWaterMovement() { return false; }

    @Override
    protected boolean canTriggerWalking() { return false; }

    @Override
    public boolean canBePushed() { return false; }

    @Override
    public boolean canBeCollidedWith() { return true; } // canBeCollidedWith

    @Override
    public boolean hitByEntity(Entity e) { // hitByEntity
        if (!this.worldObj.isRemote) {
            if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isCreativeMode) this.setDamage(1.0F);
            else this.setDamage(this.getDamage() + 0.05F);
            this.worldObj.setEntityState(this, EVENT_HIT);
        }
        return true;
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id == EVENT_BROKEN || id == EVENT_HIT) {
            int logId = Block.getIdFromBlock(WoDBetweenlandsBackport.spiritTreeLog);
            int n = id == EVENT_BROKEN ? 128 : 8;
            for (int i = 0; i < n; i++) {
                double dx = (this.rand.nextDouble() * 2 - 1) * this.width / (id == EVENT_BROKEN ? 2.2F : 4), dy = (this.rand.nextDouble() * 2 - 1) * this.height / 2 + this.height / 2,
                        dz = (this.rand.nextDouble() * 2 - 1) * this.width / (id == EVENT_BROKEN ? 2.2F : 4);
                this.worldObj.spawnParticle((id == EVENT_BROKEN ? "blockdust_" : "blockcrack_") + logId + "_0", this.posX + dx, this.posY + dy, this.posZ + dz,
                        (this.rand.nextDouble() - 0.5D) * 0.15D, (this.rand.nextDouble() - 0.5D) * 0.15D, (this.rand.nextDouble() - 0.5D) * 0.15D);
            }
            this.worldObj.playSound(this.posX, this.posY, this.posZ, id == EVENT_BROKEN ? "dig.wood" : "step.wood", id == EVENT_BROKEN ? 1.0F : 0.25F, id == EVENT_BROKEN ? 0.8F : 0.5F, false);
        } else {
            super.handleHealthUpdate(id);
        }
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        data.writeInt(this.origin == null ? 0 : this.origin[0]);
        data.writeInt(this.origin == null ? 0 : this.origin[1]);
        data.writeInt(this.origin == null ? 0 : this.origin[2]);
        data.writeInt(this.delay);
        data.writeInt(this.attackTicks);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        this.origin = new int[]{data.readInt(), data.readInt(), data.readInt()};
        this.delay = data.readInt();
        this.attackTicks = data.readInt();
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        this.delay = nbt.getInteger("delay");
        int[] o = nbt.getIntArray("origin");
        this.origin = o.length == 3 ? o : new int[]{MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)};
        this.attackTicks = nbt.getInteger("attackTicks");
        this.dataWatcher.updateObject(DAMAGE, Float.valueOf(nbt.getFloat("damage")));
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        nbt.setInteger("delay", this.delay);
        if (this.origin != null) nbt.setIntArray("origin", this.origin);
        nbt.setInteger("attackTicks", this.attackTicks);
        nbt.setFloat("damage", this.getDamage());
    }
}
