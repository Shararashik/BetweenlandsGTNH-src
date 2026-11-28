package wod.blbackport.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 EntityChiromawDroppings: dropped by the Chiromaw Matriarch on players far below. Falls (gravity 0.03,
 * drag 0.99, spinning), dripping; on hitting a block or an entity (not its thrower, not another dropping) it splats
 * (sound) into a cloud 4 x 0.5 blocks that shrinks by 0.01 a tick down to 0.5 and then vanishes; every 5 ticks players in
 * the cloud (not creative) get Blindness 3 s and Decay (BL 1.7.10 elixir) 2 s strength 1. The 1.12 "smelling bad"
 * capability does not exist in 1.7.10. Not saved.
 */
public class EntityChiromawDroppings extends Entity {

    private static final int HAS_EXPLODED = 16, AOE_SIZE_XZ = 17;
    public float prevRotationTicks = 0, rotationTicks = 0;
    protected EntityLivingBase thrower;
    public Entity ignoreEntity;
    private int ignoreTime;

    public EntityChiromawDroppings(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
    }

    public EntityChiromawDroppings(World world, EntityLivingBase thrower, double x, double y, double z) {
        this(world);
        this.setPosition(x, y, z);
        this.thrower = thrower;
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(HAS_EXPLODED, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(AOE_SIZE_XZ, Float.valueOf(4.0F));
    }

    public boolean getHasExploded() {
        return this.dataWatcher.getWatchableObjectByte(HAS_EXPLODED) != 0;
    }

    private void setHasExploded() {
        this.dataWatcher.updateObject(HAS_EXPLODED, Byte.valueOf((byte) 1));
    }

    public float getAOESizeXZ() {
        return this.dataWatcher.getWatchableObjectFloat(AOE_SIZE_XZ);
    }

    private void setAOESizeXZ(float f) {
        this.dataWatcher.updateObject(AOE_SIZE_XZ, Float.valueOf(f));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.prevRotationTicks = this.rotationTicks;
        this.rotationTicks += 15.0F;
        float wrap = MathHelper.wrapAngleTo180_float(this.rotationTicks) - this.rotationTicks;
        this.rotationTicks += wrap;
        this.prevRotationTicks += wrap;
        boolean exploded = this.getHasExploded();
        if (!this.worldObj.isRemote) {
            if (exploded) {
                if (this.worldObj.getTotalWorldTime() % 5L == 0L) this.checkAreaOfEffect();
                if (this.getAOESizeXZ() > 0.5F) this.setAOESizeXZ(this.getAOESizeXZ() - 0.01F);
                if (this.getAOESizeXZ() <= 0.5F) this.setDead();
            } else if (this.ticksExisted > 600) {
                this.setDead();
            }
        } else if (!exploded && this.ticksExisted % 4 == 0) {
            WoDBetweenlandsBackport.proxy.spawnDroppingsDrips(this);
        }
        if (this.worldObj.isRemote && exploded) WoDBetweenlandsBackport.proxy.spawnDroppingsCloud(this);
        if (exploded) {
            float s = this.getAOESizeXZ() * 0.5F;
            this.boundingBox.setBounds(this.posX - s, this.posY, this.posZ - s, this.posX + s, this.posY + 0.5D, this.posZ + s);
            return;
        }

        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;
        Vec3 start = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
        Vec3 end = Vec3.createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        MovingObjectPosition hit = this.worldObj.rayTraceBlocks(start, end); // rayTraceBlocks
        start = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
        end = hit != null ? Vec3.createVectorHelper(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord)
                : Vec3.createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        Entity collided = null;
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.boundingBox.addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0D, 1.0D, 1.0D));
        double best = 0.0D;
        boolean miss = false;
        for (Object o : list) {
            Entity e = (Entity) o;
            if (!e.canBeCollidedWith()) continue;
            if (e == this.ignoreEntity) {
                miss = true;
            } else if (this.thrower != null && this.ticksExisted < 2 && this.ignoreEntity == null) {
                this.ignoreEntity = e;
                miss = true;
            } else {
                miss = false;
                MovingObjectPosition r = e.boundingBox.copy().expand(0.3D, 0.3D, 0.3D).calculateIntercept(start, end);
                if (r != null) {
                    double d = start.squareDistanceTo(r.hitVec);
                    if (d < best || best == 0.0D) {
                        collided = e;
                        best = d;
                    }
                }
            }
        }
        if (this.ignoreEntity != null) {
            if (miss) this.ignoreTime = 2;
            else if (this.ignoreTime-- <= 0) this.ignoreEntity = null;
        }
        if (collided != null) hit = new MovingObjectPosition(collided);
        if (hit != null) this.onImpact(hit);

        this.posX += this.motionX;
        this.posY += this.motionY;
        this.posZ += this.motionZ;
        float drag = 0.99F;
        if (this.isInWater()) {
            for (int i = 0; i < 4; i++) {
                this.worldObj.spawnParticle("bubble", this.posX - this.motionX * 0.25D, this.posY - this.motionY * 0.25D,
                        this.posZ - this.motionZ * 0.25D, this.motionX, this.motionY, this.motionZ);
            }
            drag = 0.8F;
        }
        if (this.getHasExploded()) drag = 0.0F;
        this.motionX *= drag;
        this.motionY *= drag;
        this.motionZ *= drag;
        if (!this.getHasExploded()) this.motionY -= 0.03D;
        if (hit != null && this.getHasExploded() && hit.hitVec != null && this.posY < hit.hitVec.yCoord) this.posY = hit.hitVec.yCoord;
        this.setPosition(this.posX, this.posY, this.posZ);
    }

    protected void checkAreaOfEffect() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox);
        for (Object o : list) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode || wod.blbackport.item.ItemSilkMask.isWorn(p)) continue; // silk mask (stage 8): gas filter
            p.addPotionEffect(new PotionEffect(Potion.blindness.id, 60));
            p.addPotionEffect(ElixirEffectRegistry.EFFECT_DECAY.createEffect(40, 1));
        }
    }

    protected void onImpact(MovingObjectPosition result) {
        if (this.worldObj.isRemote || this.getHasExploded()) return;
        if (result.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                || result.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && !(result.entityHit instanceof EntityChiromawDroppings) && result.entityHit != this.thrower) {
            this.setHasExploded();
            this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":chiromawMatriarch.splat", 1.0F,
                    1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.8F);
        }
    }

    public float smoothedAngle(float pt) {
        return this.prevRotationTicks + (this.rotationTicks - this.prevRotationTicks) * pt;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.getHasExploded();
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderInPass(int pass) {
        return pass == 1;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) { // writeToNBTOptional: not saved
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
    }
}
