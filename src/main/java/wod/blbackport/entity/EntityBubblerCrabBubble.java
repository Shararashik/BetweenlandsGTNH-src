package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.entities.particles.EntityBLBubbleFX;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityBubblerCrabBubble: bubble spat by the Bubbler Crab. Flies with gravity and block collisions (1.12 moves
 * it with moveEntity after the throwable update), floats up in water. On a block it stays and swells; on an entity it
 * sticks to it (1.12 mounts it as a passenger; here it follows the entity with the same offsets, the 1.7.10 player
 * can have only one rider) and lets go after 100 ticks with the entity's motion + 0.075 up. At 120 ticks it bursts:
 * 2 block radius, damage 1.5x the crab's attack (or 2), knocks the hit entity up. A hit of more than 0.5 + 0..5
 * frees it from the entity, or bursts a free bubble with radius 2.75.
 * Particles: 1.12 FANCY_BUBBLE / FANCY_DRIP are the 1.7.10 Betweenlands bubble coloured as in 1.12 and vanilla splash.
 */
public class EntityBubblerCrabBubble extends EntityThrowable {

    private static final byte EVENT_IMPACT = 106, EVENT_EXPLODE = 107, EVENT_BIG_EXPLODE = 108;
    private static final int DW_STUCK_ID = 16, DW_OFF_X = 17, DW_OFF_Y = 18, DW_OFF_Z = 19;

    private boolean impacted = false;
    /** Stuck on a block (1.12 inGround). */
    private boolean landed = false;
    private boolean updating = false;
    public int swell = 0;

    public EntityBubblerCrabBubble(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
    }

    public EntityBubblerCrabBubble(World world, EntityLivingBase thrower) {
        super(world, thrower);
        this.setSize(0.5F, 0.5F);
    }

    @Override
    protected void entityInit() { // entityInit
        super.entityInit();
        this.dataWatcher.addObject(DW_STUCK_ID, Integer.valueOf(-1));
        this.dataWatcher.addObject(DW_OFF_X, Float.valueOf(0.0F));
        this.dataWatcher.addObject(DW_OFF_Y, Float.valueOf(0.0F));
        this.dataWatcher.addObject(DW_OFF_Z, Float.valueOf(0.0F));
    }

    private Entity getStuckEntity() {
        int id = this.dataWatcher.getWatchableObjectInt(DW_STUCK_ID);
        return id < 0 ? null : this.worldObj.getEntityByID(id); // getEntityByID
    }

    private boolean isStuck() {
        return this.dataWatcher.getWatchableObjectInt(DW_STUCK_ID) >= 0;
    }

    private void stickTo(Entity entity) {
        this.dataWatcher.updateObject(DW_OFF_X, Float.valueOf((float) (this.posX - entity.posX)));
        this.dataWatcher.updateObject(DW_OFF_Y, Float.valueOf((float) (this.posY - entity.posY)));
        this.dataWatcher.updateObject(DW_OFF_Z, Float.valueOf((float) (this.posZ - entity.posZ)));
        this.dataWatcher.updateObject(DW_STUCK_ID, Integer.valueOf(entity.getEntityId())); // getEntityId
    }

    private void unstick() {
        this.dataWatcher.updateObject(DW_STUCK_ID, Integer.valueOf(-1));
    }

    @Override
    public void moveEntity(double x, double y, double z) { // moveEntity
        if (this.ticksExisted >= 2) super.moveEntity(x, y, z);
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) { // setPositionAndRotation2
        if (!this.isStuck()) super.setPositionAndRotation2(x, y, z, yaw, pitch, increments);
    }

    @Override
    public void onUpdate() {
        Entity stuckOn = this.getStuckEntity();
        if (this.isStuck() || this.landed) {
            // 1.12: riding / inGround, no throwable movement
            this.onEntityUpdate(); // onEntityUpdate (ticksExisted++)
            this.motionX = this.motionY = this.motionZ = 0;
            if (stuckOn != null) {
                this.setPosition(stuckOn.posX + this.dataWatcher.getWatchableObjectFloat(DW_OFF_X),
                        stuckOn.posY + this.dataWatcher.getWatchableObjectFloat(DW_OFF_Y),
                        stuckOn.posZ + this.dataWatcher.getWatchableObjectFloat(DW_OFF_Z));
                if (!stuckOn.isEntityAlive() && !this.worldObj.isRemote) this.unstick();
            }
        } else {
            double prevX = this.posX, prevY = this.posY, prevZ = this.posZ;
            this.updating = true;
            super.onUpdate();
            this.updating = false;
            if (this.isInWater()) {
                this.motionX *= 0.97D;
                this.motionY *= 0.97D;
                this.motionZ *= 0.97D;
            }
            if (!this.isStuck() && !this.isDead) { // also on the landing tick: collide instead of entering the block
                double newX = this.posX, newY = this.posY, newZ = this.posZ;
                this.setPosition(prevX, prevY, prevZ);
                this.moveEntity(newX - prevX, newY - prevY, newZ - prevZ);
                this.lastTickPosX = this.prevPosX = prevX; // lastTickPosX, prevPosX
                this.lastTickPosY = this.prevPosY = prevY;
                this.lastTickPosZ = this.prevPosZ = prevZ;
            }
            if (this.isInWater()) this.motionY += 0.033D;
        }

        if (!this.worldObj.isRemote) {
            if (this.ticksExisted >= 120) {
                this.explode(2.0D);
                this.worldObj.setEntityState(this, EVENT_EXPLODE);
                this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":bubbler.pop", 1.0F, 1.0F);
                this.setDead();
            } else if (this.isStuck() && this.ticksExisted >= 100) {
                this.unstick();
                if (stuckOn != null) {
                    this.motionX = stuckOn.motionX;
                    this.motionY = stuckOn.motionY;
                    this.motionZ = stuckOn.motionZ;
                    this.addVelocity(0.0D, 0.075D, 0.0D); // addVelocity
                }
                this.landed = false;
            }
        } else if (this.impacted) {
            this.spawnSwellingParticles();
            ++this.swell;
            this.motionX = this.motionY = this.motionZ = 0;
        } else {
            this.spawnTrailParticles();
        }
    }

    @Override
    public boolean isInWater() { // isInWater
        return !this.updating && super.isInWater();
    }

    private void explode(double radius) {
        AxisAlignedBB aoe = this.boundingBox.copy().expand(radius, radius, radius);
        if (this.worldObj.isRemote || this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return; // difficultySetting
        EntityLivingBase thrower = this.getThrower(); // getThrower
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, aoe);
        for (Object o : list) {
            EntityLivingBase entity = (EntityLivingBase) o;
            if (entity instanceof EntityBubblerCrab || entity.hurtResistantTime > 0 || entity.getDistanceToEntity(this) > radius) continue; // hurtResistantTime
            float damage = 2.0F;
            if (thrower != null) {
                IAttributeInstance attr = thrower.getEntityAttribute(SharedMonsterAttributes.attackDamage);
                if (attr != null) damage = (float) attr.getAttributeValue() * 1.5F;
            }
            if (entity.attackEntityFrom(new EntityDamageSourceIndirect("generic", thrower != null ? thrower : this, this), damage)) {
                entity.motionX *= 0.25D;
                entity.motionZ *= 0.25D;
                entity.addVelocity(0.0D, 0.1D, 0.0D);
            }
        }
    }

    private float getBubbleRadius() {
        return 0.15F + Math.min(this.swell, 120) * 0.0065F;
    }

    @Override
    protected void onImpact(MovingObjectPosition mop) { // onImpact
        if (this.worldObj.isRemote) return;
        if (mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            this.landed = true;
            this.onGround = true;
        }
        Entity hit = mop.entityHit;
        if (hit != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && hit != this.getThrower()
                && !(hit instanceof EntityBubblerCrab)) {
            this.onGround = true;
            if (!this.impacted && !this.isStuck()) {
                if (mop.hitVec != null) this.setPosition(mop.hitVec.xCoord, mop.hitVec.yCoord, mop.hitVec.zCoord);
                this.stickTo(hit);
            }
        }
        if (!this.landed && !this.isStuck()) return; // hit the thrower or another crab: fly on
        if (!this.impacted) {
            this.worldObj.setEntityState(this, EVENT_IMPACT);
            this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":bubbler.land", 0.5F, 1.0F);
            this.impacted = true;
        }
    }

    @Override
    public AxisAlignedBB getCollisionBox(Entity entity) { // getCollisionBox
        return entity.boundingBox;
    }

    @Override
    public AxisAlignedBB getBoundingBox() { // getBoundingBox
        return null;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!this.worldObj.isRemote && amount > 0.5F + this.worldObj.rand.nextFloat() * 5.0F) {
            if (this.isStuck()) {
                this.unstick();
            } else {
                this.explode(2.75D);
                this.worldObj.setEntityState(this, EVENT_BIG_EXPLODE);
                this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":bubbler.pop", 1.0F, 0.5F);
                this.setDead();
            }
        }
        return true;
    }

    @Override
    public boolean canBeCollidedWith() { // canBeCollidedWith
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("impacted", this.impacted);
        nbt.setBoolean("landed", this.landed);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.impacted = nbt.getBoolean("impacted");
        this.landed = nbt.getBoolean("landed");
    }

    // particles

    @SideOnly(Side.CLIENT)
    private void bubble(double x, double y, double z, double vx, double vy, double vz, float alpha, float scale) {
        EntityFX fx = new EntityBLBubbleFX(this.worldObj, x, y, z, vx, vy, vz);
        fx.setRBGColorF(0.44F, 0.46F, 0.42F); // setRBGColorF
        fx.setAlphaF(alpha); // setAlphaF
        fx.multipleParticleScaleBy(scale); // multipleParticleScaleBy
        Minecraft.getMinecraft().effectRenderer.addEffect(fx);
    }

    @SideOnly(Side.CLIENT)
    private void drip(double x, double y, double z, double vx, double vy, double vz) {
        this.worldObj.spawnParticle("splash", x, y, z, vx, vy, vz); // spawnParticle
    }

    @SideOnly(Side.CLIENT)
    private float rnd() {
        return this.worldObj.rand.nextFloat() - 0.5F;
    }

    @SideOnly(Side.CLIENT)
    private void spawnTrailParticles() {
        float r = this.getBubbleRadius();
        this.bubble(this.posX + rnd() * r, this.posY + rnd() * r, this.posZ + rnd() * r, 0, 0, 0,
                0.95F, 0.5F + this.worldObj.rand.nextFloat() * 0.5F);
    }

    @SideOnly(Side.CLIENT)
    private void spawnSwellingParticles() {
        float r = this.getBubbleRadius();
        if (this.worldObj.rand.nextInt(3) == 0) {
            double ox = (this.rand.nextFloat() - 0.5F) * r * 0.5F, oy = (this.rand.nextFloat() - 0.5F) * r * 0.5F,
                    oz = (this.rand.nextFloat() - 0.5F) * r * 0.5F;
            this.drip(this.posX + ox, this.posY + r * 0.25F + oy, this.posZ + oz,
                    ox * this.rand.nextFloat() * 0.25D, -0.1D, oz * this.rand.nextFloat() * 0.25D);
        }
        if (this.worldObj.rand.nextInt(10) == 0) {
            this.bubble(this.posX + rnd() * r, this.posY + r * 0.5F + rnd() * r * 0.5F, this.posZ + rnd() * r,
                    rnd() * 0.01F, 0.05D, rnd() * 0.01F, 0.8F,
                    0.25F + Math.max(0.0F, r - 0.2F) * 1.5F + this.worldObj.rand.nextFloat() * 0.5F);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        float r = this.getBubbleRadius();
        if (id == EVENT_IMPACT) {
            for (int j = 0; j < 8; ++j) {
                this.bubble(this.posX + rnd() * r, this.posY + rnd() * r, this.posZ + rnd() * r, 0, 0, 0, 0.8F, 1.0F);
            }
            this.impacted = true;
        }
        if (id == EVENT_EXPLODE) {
            for (int j = 0; j < 8; ++j) {
                this.bubble(this.posX + rnd() * r, this.posY + rnd() * r, this.posZ + rnd() * r, 0, 0, 0,
                        0.9F, 1.0F + this.worldObj.rand.nextFloat());
            }
            for (int j = 0; j < 25; ++j) {
                double ox = (this.rand.nextFloat() - 0.5F) * r * 0.5F, oy = (this.rand.nextFloat() - 0.5F) * r * 0.5F,
                        oz = (this.rand.nextFloat() - 0.5F) * r * 0.5F;
                this.drip(this.posX + ox, this.posY + r * 0.25F + oy, this.posZ + oz,
                        ox * this.rand.nextFloat(), 0.1F + this.rand.nextFloat() * 0.5F, oz * this.rand.nextFloat());
            }
        }
        if (id == EVENT_BIG_EXPLODE) {
            for (int j = 0; j < 25; ++j) {
                float ox = rnd() * r, oy = rnd() * r, oz = rnd() * r;
                this.bubble(this.posX + ox, this.posY + oy, this.posZ + oz, ox * 1.5F, oy * 1.5F + 0.1F, oz * 1.5F,
                        0.9F, 1.0F + this.worldObj.rand.nextFloat());
            }
            for (int j = 0; j < 40; ++j) {
                double ox = (this.rand.nextFloat() - 0.5F) * r * 0.5F, oy = (this.rand.nextFloat() - 0.5F) * r * 0.5F,
                        oz = (this.rand.nextFloat() - 0.5F) * r * 0.5F;
                this.drip(this.posX + ox, this.posY + r * 0.25F + oy, this.posZ + oz,
                        ox * this.rand.nextFloat() * 3.5D, 0.1F + this.rand.nextFloat() * 0.45F, oz * this.rand.nextFloat() * 3.5D);
            }
        }
    }
}
