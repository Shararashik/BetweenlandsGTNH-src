package wod.blbackport.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 EntityGreeblingVolarpadFloater: the greebling of a killed chiromaw rider floats down under a volarpad
 * leaf, turning (5 degrees a tick), falling slowly (gravity 0.09, downward motion halved every tick). When it lands, a
 * player comes within 4.5 blocks or after 80 ticks it vanishes like a greebling (sound, 8 ticks, leaves on the 5th).
 * Invulnerable. Falling sound greebling.fall on the client while it floats.
 */
public class EntityGreeblingVolarpadFloater extends EntityThrowable {

    protected static final byte EVENT_START_DISAPPEARING = 40, EVENT_DISAPPEAR = 41;
    public int disappearTimer = 0;
    protected float prevFloatingRotationTicks = 0, floatingRotationTicks = 0;

    public EntityGreeblingVolarpadFloater(World world) {
        super(world);
        this.setSize(1F, 1F);
    }

    public EntityGreeblingVolarpadFloater(World world, double x, double y, double z) {
        super(world);
        this.setSize(1F, 1F);
        this.setPosition(x, y, z);
        this.motionX = 0.25D - world.rand.nextDouble() * 0.5D;
        this.motionY = 0;
        this.motionZ = 0.25D - world.rand.nextDouble() * 0.5D;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.ticksExisted == 1 && this.worldObj.isRemote) WoDBetweenlandsBackport.proxy.playGreeblingFall(this);
        if (this.motionY < 0.0D) this.motionY *= 0.5D;
        this.prevFloatingRotationTicks = this.floatingRotationTicks;
        this.floatingRotationTicks += 5;
        float wrap = MathHelper.wrapAngleTo180_float(this.floatingRotationTicks) - this.floatingRotationTicks;
        this.floatingRotationTicks += wrap;
        this.prevFloatingRotationTicks += wrap;
        if (this.disappearTimer > 0 && this.disappearTimer < 8) this.disappearTimer++;
        if (!this.worldObj.isRemote) {
            if (this.disappearTimer == 5) this.worldObj.setEntityState(this, EVENT_DISAPPEAR); // setEntityState
            if (this.disappearTimer >= 8) this.setDead();
            List<?> players = this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.copy().expand(4.5, 5, 4.5));
            if (this.disappearTimer == 0 && (!players.isEmpty() || this.ticksExisted > 80)) this.startVanishEvent();
        }
    }

    public boolean isFloating() {
        return this.motionY < 0D;
    }

    public void startVanishEvent() {
        this.disappearTimer++;
        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":greebling.vanish", 1, 1);
        this.worldObj.setEntityState(this, EVENT_START_DISAPPEARING);
    }

    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate (entity state)
        super.handleHealthUpdate(id);
        if (id == EVENT_START_DISAPPEARING) {
            this.disappearTimer = 1;
        } else if (id == EVENT_DISAPPEAR && this.worldObj.isRemote) {
            EntityGreebling.leafEffects(this, 0.5F); // 1.12 doLeafEffects
        }
    }

    public float smoothedAngle(float pt) {
        return this.prevFloatingRotationTicks + (this.floatingRotationTicks - this.prevFloatingRotationTicks) * pt;
    }

    @Override
    protected float getGravityVelocity() { // getGravityVelocity
        return 0.09F;
    }

    @Override
    public boolean canBeCollidedWith() { // canBeCollidedWith
        return true;
    }

    @Override
    public boolean isEntityInvulnerable() { // isEntityInvulnerable
        return true;
    }

    @Override
    public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void onImpact(MovingObjectPosition result) { // onImpact
        if (result.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            // 1.7.10 EntityThrowable does not stop at blocks by itself
            this.motionX = this.motionY = this.motionZ = 0;
            this.setPosition(result.hitVec.xCoord, result.hitVec.yCoord, result.hitVec.zCoord);
            if (!this.worldObj.isRemote && this.disappearTimer == 0) this.startVanishEvent();
        }
    }
}
