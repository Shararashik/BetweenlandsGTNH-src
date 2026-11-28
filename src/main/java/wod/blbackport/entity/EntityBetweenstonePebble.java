package wod.blbackport.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 3.9.6 EntityBetweenstonePebble (slingshot shot; not in the 1.12-dev sources, decompiled): an arrow-like
 * projectile, 0.05 gravity, 0.99 drag (0.6 in water), damage = ceil(speed x damage) (+ crit bonus), knockback, fire;
 * pebbles that do not hurt bounce back slowly, others vanish; slingshot hit sound; a greebling rider giggles on a hit.
 * Despawns after 60 s. Drawn as the betweenstone pebble item.
 */
public class EntityBetweenstonePebble extends Entity implements IProjectile {

    private static final int CRITICAL = 16;
    public Entity shootingEntity;
    private double damage = 0.5D;
    private int knockbackStrength, ticksInAir;

    public EntityBetweenstonePebble(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
    }

    public EntityBetweenstonePebble(World world, EntityLivingBase shooter) {
        this(world);
        this.setPosition(shooter.posX, shooter.posY + shooter.getEyeHeight() - 0.1D, shooter.posZ);
        this.shootingEntity = shooter;
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(CRITICAL, Byte.valueOf((byte) 0));
    }

    public void setDamage(double d) { this.damage = d; }

    public double getDamage() { return this.damage; }

    public void setKnockbackStrength(int k) { this.knockbackStrength = k; }

    public void setIsCritical(boolean c) { this.dataWatcher.updateObject(CRITICAL, Byte.valueOf((byte) (c ? 1 : 0))); }

    public boolean getIsCritical() { return this.dataWatcher.getWatchableObjectByte(CRITICAL) != 0; }

    @Override
    public void setThrowableHeading(double x, double y, double z, float velocity, float inaccuracy) { // setThrowableHeading (IProjectile)
        float f = MathHelper.sqrt_double(x * x + y * y + z * z);
        x /= f;
        y /= f;
        z /= f;
        x += this.rand.nextGaussian() * 0.0075D * inaccuracy;
        y += this.rand.nextGaussian() * 0.0075D * inaccuracy;
        z += this.rand.nextGaussian() * 0.0075D * inaccuracy;
        this.motionX = x * velocity;
        this.motionY = y * velocity;
        this.motionZ = z * velocity;
        float f1 = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.prevRotationYaw = this.rotationYaw = (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
        this.prevRotationPitch = this.rotationPitch = (float) (Math.atan2(this.motionY, f1) * 180.0D / Math.PI);
    }

    /** 3.9.6 shoot(shooter, pitch, yaw, 0, velocity, inaccuracy): along the look, plus the shooter's motion. */
    public void shoot(Entity shooter, float pitch, float yaw, float velocity, float inaccuracy) {
        float f = -MathHelper.sin(yaw * 0.017453292F) * MathHelper.cos(pitch * 0.017453292F);
        float f1 = -MathHelper.sin(pitch * 0.017453292F);
        float f2 = MathHelper.cos(yaw * 0.017453292F) * MathHelper.cos(pitch * 0.017453292F);
        this.setThrowableHeading(f, f1, f2, velocity, inaccuracy);
        this.motionX += shooter.motionX;
        this.motionZ += shooter.motionZ;
        if (!shooter.onGround) this.motionY += shooter.motionY;
    }

    @Override
    public void setVelocity(double x, double y, double z) { // setVelocity (client)
        this.motionX = x;
        this.motionY = y;
        this.motionZ = z;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote && this.ticksExisted >= 1200) this.setDead();
        this.ticksInAir++;
        Vec3 start = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
        Vec3 end = Vec3.createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        MovingObjectPosition hit = this.worldObj.func_147447_a(start, end, false, true, false);
        start = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
        end = hit != null ? Vec3.createVectorHelper(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord)
                : Vec3.createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        Entity entity = this.findEntityOnPath(start, end);
        if (entity != null) hit = new MovingObjectPosition(entity);
        if (hit != null && hit.entityHit instanceof EntityPlayer && this.shootingEntity instanceof EntityPlayer
                && !((EntityPlayer) this.shootingEntity).canAttackPlayer((EntityPlayer) hit.entityHit)) hit = null; // canAttackPlayer
        if (hit != null && !this.worldObj.isRemote) this.onHit(hit);
        if (this.getIsCritical()) {
            for (int i = 0; i < 4; i++) {
                this.worldObj.spawnParticle("crit", this.posX + this.motionX * i / 4.0D, this.posY + this.motionY * i / 4.0D,
                        this.posZ + this.motionZ * i / 4.0D, -this.motionX, -this.motionY + 0.2D, -this.motionZ);
            }
        }
        this.posX += this.motionX;
        this.posY += this.motionY;
        this.posZ += this.motionZ;
        float drag = 0.99F;
        if (this.isInWater()) {
            for (int i = 0; i < 4; i++) {
                this.worldObj.spawnParticle("bubble", this.posX - this.motionX * 0.25D, this.posY - this.motionY * 0.25D,
                        this.posZ - this.motionZ * 0.25D, this.motionX, this.motionY, this.motionZ);
            }
            drag = 0.6F;
        }
        if (this.isWet()) this.extinguish(); // isWet: extinguish
        this.motionX *= drag;
        this.motionY *= drag;
        this.motionZ *= drag;
        this.motionY -= 0.05D;
        this.setPosition(this.posX, this.posY, this.posZ);
        this.func_145775_I(); // doBlockCollisions
    }

    protected void onHit(MovingObjectPosition result) {
        Entity entity = result.entityHit;
        if (entity != null) {
            float f = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
            int i = MathHelper.ceiling_double_int(f * this.damage);
            if (this.getIsCritical()) i += this.rand.nextInt(i / 2 + 2);
            DamageSource source = DamageSource.causeThrownDamage(this, this.shootingEntity == null ? this : this.shootingEntity); // causeThrownDamage
            if (this.isBurning() && !(entity instanceof EntityEnderman)) entity.setFire(5);
            if (entity.attackEntityFrom(source, i)) {
                if (entity instanceof EntityLivingBase) {
                    EntityLivingBase living = (EntityLivingBase) entity;
                    if (this.knockbackStrength > 0) {
                        float f1 = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
                        if (f1 > 0.0F) living.addVelocity(this.motionX * this.knockbackStrength * 0.6D / f1, 0.1D, this.motionZ * this.knockbackStrength * 0.6D / f1);
                    }
                    if (this.shootingEntity instanceof EntityChiromawGreeblingRider) {
                        this.worldObj.playSoundAtEntity(this.shootingEntity, WoDBetweenlandsBackport.MODID + ":greebling.giggle", 1.0F, 1.0F);
                    }
                    if (this.shootingEntity != null && living != this.shootingEntity && living instanceof EntityPlayer && this.shootingEntity instanceof EntityPlayerMP) {
                        ((EntityPlayerMP) this.shootingEntity).playerNetServerHandler.sendPacket(new S2BPacketChangeGameState(6, 0.0F)); // arrow hit ding
                    }
                }
                if (!(entity instanceof EntityEnderman)) this.setDead();
            } else {
                this.motionX *= -0.1D;
                this.motionY *= -0.1D;
                this.motionZ *= -0.1D;
                this.ticksInAir = 0;
                if (this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ < 0.001D) this.setDead();
            }
        } else {
            this.setDead();
        }
        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":slingshot.hit", 1.0F,
                1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.8F);
    }

    private Entity findEntityOnPath(Vec3 start, Vec3 end) {
        Entity found = null;
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.boundingBox.addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0D, 1.0D, 1.0D));
        double best = 0.0D;
        for (Object o : list) {
            Entity e = (Entity) o;
            if (!e.canBeCollidedWith() || (e == this.shootingEntity && this.ticksInAir < 5)) continue; // canBeCollidedWith
            if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage) continue; // disableDamage (spectator-like)
            AxisAlignedBB box = e.boundingBox.copy().expand(0.3D, 0.3D, 0.3D); // copy: 1.7.10 expand changes the box itself
            MovingObjectPosition r = box.calculateIntercept(start, end); // calculateIntercept
            if (r != null) {
                double d = start.squareDistanceTo(r.hitVec); // squareDistanceTo
                if (d < best || best == 0.0D) {
                    found = e;
                    best = d;
                }
            }
        }
        return found;
    }

    @Override
    protected boolean canTriggerWalking() { // canTriggerWalking
        return false;
    }

    @Override
    public boolean canAttackWithItem() { // canAttackWithItem
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        if (nbt.hasKey("damage", 99)) this.damage = nbt.getDouble("damage");
        this.setIsCritical(nbt.getBoolean("crit"));
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        nbt.setDouble("damage", this.damage);
        nbt.setBoolean("crit", this.getIsCritical());
    }
}
