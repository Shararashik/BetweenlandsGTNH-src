package wod.blbackport.entity;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 0.143: 1.12 EntityBLLightningBolt, the lightning of the Thunderstorm. Not saved. It charges for `delay` ticks (400, or
 * 50 when aimed at a flying player): crackling arcs around the target, more often near the end (client, within 100 blocks,
 * zap sound within 16). At delay 6 thunder and the strike: a beam from a point 80 blocks above (±20 sideways) to the
 * target (and on down to the ground when the target was in the air). For delay 4..1: sky flash; on the server everything
 * within 5 blocks of the beam is struck (Forge EntityStruckByLightningEvent, Entity.onStruckByLightning: fire damage 5 and
 * 8 s of fire, creepers charge, pigs turn, chiromaw eggs hatch as thunder chiromaws), dropped items excepted (1.12 turns
 * arrows into shock arrows there, which 1.7.10 has not). Fire as from a vanilla bolt: a vanilla EntityLightningBolt is made
 * at the target at delay 4 (its constructor sets the fire as 1.12 does: target and 4 blocks around, doFireTick, normal
 * and hard) and passed to onStruckByLightning; it is never spawned.
 */
public class EntityBLLightningBolt extends Entity implements IEntityAdditionalSpawnData {

    public int delay = 60;
    public int startX, startY, startZ;
    public boolean floatingTarget, effectOnly;
    private EntityLightningBolt bolt;

    public EntityBLLightningBolt(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.isImmuneToFire = true; // isImmuneToFire
        this.ignoreFrustumCheck = true; // ignoreFrustumCheck
    }

    public EntityBLLightningBolt(World world, double x, double y, double z, int delay, boolean floatingTarget, boolean effectOnly) {
        this(world);
        this.setPosition(x, y, z);
        this.delay = Math.max(8, delay);
        this.startX = MathHelper.floor_double(x) + world.rand.nextInt(40) - 20;
        this.startY = MathHelper.floor_double(y) + 80;
        this.startZ = MathHelper.floor_double(z) + world.rand.nextInt(40) - 20;
        this.floatingTarget = floatingTarget;
        this.effectOnly = effectOnly;
    }

    @Override
    protected void entityInit() { }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) { return false; } // writeToNBTOptional: not saved

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) { }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) { }

    @Override
    public boolean isInRangeToRenderDist(double distSq) { return distSq < 256.0D * 256.0D; } // isInRangeToRenderDist

    @Override
    public void onUpdate() { // onUpdate
        World w = this.worldObj;
        this.ticksExisted++;
        this.delay = Math.max(this.delay - 1, 0);
        if (this.delay == 6) {
            if (!w.isRemote) {
                w.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":thunder", 10000.0F, 0.8F + this.rand.nextFloat() * 0.2F);
                w.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":lightning", 2.0F, 0.5F + this.rand.nextFloat() * 0.2F);
            } else {
                wod.blbackport.client.LightningArcs.strike(this);
            }
        } else if (this.delay > 0 && this.delay <= 4) {
            if (w.isRemote) {
                w.lastLightningBolt = 2; // lastLightningBolt: sky flash
            } else if (!this.effectOnly) {
                if (this.delay == 4) this.bolt = new EntityLightningBolt(w, this.posX, this.posY, this.posZ); // sets the fire
                this.strikeAlongBeam();
            }
        } else if (this.delay == 0 && !w.isRemote) {
            this.setDead();
        }
        if (w.isRemote) wod.blbackport.client.LightningArcs.charge(this);
    }

    private void strikeAlongBeam() {
        double sx = this.startX + 0.5D, sy = this.startY, sz = this.startZ + 0.5D;
        double dx = this.posX - sx, dy = this.posY - sy, dz = this.posZ - sz;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.001D) return;
        double nx = dx / length, ny = dy / length, nz = dz / length;
        double range = 5.0D;
        int steps = MathHelper.ceiling_double_int(length / range / 2); // ceiling_double_int
        for (int i = 0; i < steps; i++) {
            double f = (i + 1) / (double) steps;
            double cx = sx + dx * f, cy = sy + dy * f, cz = sz + dz * f;
            List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, AxisAlignedBB.getBoundingBox(cx - range, cy - range, cz - range, cx + range, cy + range, cz + range)); // getEntitiesWithinAABBExcludingEntity
            for (Object o : list) {
                Entity e = (Entity) o;
                if (e instanceof EntityLightningBolt || e instanceof EntityBLLightningBolt || e instanceof EntityItem) continue;
                double ex = e.posX - sx, ey = e.posY - sy, ez = e.posZ - sz;
                double t = ex * nx + ey * ny + ez * nz;
                double px = sx + nx * t - e.posX, py = sy + ny * t - e.posY, pz = sz + nz * t - e.posZ;
                if (Math.sqrt(px * px + py * py + pz * pz) >= range) continue;
                try {
                    if (!MinecraftForge.EVENT_BUS.post(new EntityStruckByLightningEvent(e, this.bolt))) e.onStruckByLightning(this.bolt); // onStruckByLightning
                } catch (Exception ex2) {
                    cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Lightning strike on %s failed: %s", e, ex2);
                }
            }
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeBoolean(this.floatingTarget);
        buf.writeInt(this.delay);
        buf.writeInt(this.startX);
        buf.writeInt(this.startY);
        buf.writeInt(this.startZ);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        this.floatingTarget = buf.readBoolean();
        this.delay = buf.readInt();
        this.startX = buf.readInt();
        this.startY = buf.readInt();
        this.startZ = buf.readInt();
    }
}
