package wod.blbackport.entity.dungeon;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityTriggeredSludgeWallJet ("sludge turret", maze floor 4; an EntityProximitySpawner): floats still one block
 * above where it spawned and turns 1 degree a tick, a shield on one side. Every 40 ticks a survival player within 5
 * blocks around and 1 up or down that it can see and that is not sneaking gets a sludge wall jet (2 damage), unless the
 * player stands in front of the shield (within 55 degrees). Hits only count from the open back (within 55 degrees of the
 * back): 5 damage, enough for its 5 health; hits on the shield only make a sound. Sludge swirl particles (1.12
 * SLUDGE_SWIRL, here brownish orange "reddust" circling it). Never despawns. Sounds sludgeTurret.living/hurt/death.
 */
public class EntityTriggeredSludgeWallJet extends EntityCreature implements IEntityBL, IMob {

    private static final int W_ANIM = 20;
    public int animationTicks = 0, animationTicksPrev = 0;

    public EntityTriggeredSludgeWallJet(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_ANIM, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.0D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5.0D);
    }

    @Override
    public String pageName() { return null; }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg: one block up
        this.setPosition(this.posX, this.posY + 1.0F, this.posZ);
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void onUpdate() { // onUpdate
        this.motionY = 0; // no gravity
        super.onUpdate();
        this.motionY = 0;
        World w = this.worldObj;
        if (!w.isRemote && this.ticksExisted % 40 == 0) this.checkArea();
        this.animationTicksPrev = this.animationTicks;
        this.animationTicks++;
        this.rotationYaw = this.renderYawOffset = MathHelper.wrapAngleTo180_float(this.animationTicks); // rotationYaw = renderYawOffset
        this.prevRotationYaw = this.prevRenderYawOffset = MathHelper.wrapAngleTo180_float(this.animationTicksPrev);
        if (!w.isRemote && this.ticksExisted % 20 == 0) this.dataWatcher.updateObject(W_ANIM, Integer.valueOf(this.animationTicks));
        if (w.isRemote && this.ticksExisted % 20 == 0) this.animationTicks = this.animationTicksPrev = this.dataWatcher.getWatchableObjectInt(W_ANIM);
        if (this.animationTicks >= 360) this.animationTicks = this.animationTicksPrev = 0;
        if (w.isRemote && this.rand.nextInt(4) == 0) {
            double a = this.rand.nextDouble() * Math.PI * 2, r = 0.3 + this.rand.nextDouble() * 0.6;
            w.spawnParticle("reddust", this.posX + Math.cos(a) * r, this.posY + this.rand.nextDouble() * 0.6, this.posZ + Math.sin(a) * r, 0.75D, 0.45D, 0.2D);
        }
    }

    /** Angle between the direction to (x, z) and the turret's front, 0..180. */
    private float angleTo(double x, double z) {
        float angle = (float) Math.toDegrees(Math.atan2(x - this.posX, z - this.posZ));
        return Math.abs(MathHelper.wrapAngleTo180_float(MathHelper.wrapAngleTo180_float(angle) - MathHelper.wrapAngleTo180_float(-this.rotationYaw)));
    }

    protected void checkArea() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY), bz = MathHelper.floor_double(this.posZ);
        net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 5, by - 1, bz - 5, bx + 6, by + 2, bz + 6);
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (!(o instanceof EntityPlayer)) continue;
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode) continue;
            if (p.isSneaking() || !this.canEntityBeSeen(p)) return;
            if (this.angleTo(p.posX, p.posZ) < 55) continue; // behind the shield
            EntitySludgeWallJet jet = new EntitySludgeWallJet(this.worldObj, this);
            jet.setPosition(this.posX, this.posY + this.height * 0.5D, this.posZ);
            jet.setThrowableHeading(p.posX - this.posX, p.posY + p.height - this.posY, p.posZ - this.posZ, 0.5F, 0F);
            this.worldObj.spawnEntityInWorld(jet);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source instanceof EntityDamageSource) {
            Entity im = source.getSourceOfDamage(); // getSourceOfDamage (immediate)
            if (im != null) {
                if (this.angleTo(im.posX, im.posZ) < 55) {
                    if (!this.worldObj.isRemote) this.damageEntity(source, 5.0F); // damageEntity
                    this.playSound(WoDBetweenlandsBackport.MODID + ":sludgeTurret.death", 1, 1);
                    return true;
                }
                this.playSound(WoDBetweenlandsBackport.MODID + ":sludgeTurret.hurt", 1, 1);
            }
        }
        return false;
    }

    @Override
    protected boolean isMovementBlocked() { return true; } // isMovementBlocked

    @Override
    public boolean canBePushed() { return false; } // canBePushed

    @Override
    public boolean canBeCollidedWith() { return true; } // canBeCollidedWith

    @Override
    public void addVelocity(double x, double y, double z) { } // addVelocity

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    @Override
    protected void fall(float distance) { } // fall

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":sludgeTurret.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":sludgeTurret.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":sludgeTurret.death"; }
}
