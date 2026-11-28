package wod.blbackport.entity.dungeon;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityTinyWormEggSac (EntityProximitySpawner, maze floor 3; also placed from the Sludge Worm Egg Sac item): a still,
 * invulnerable clutch of eggs (a creative player's hit removes it). Every 5 ticks: a survival player within 3 blocks
 * around and 1 up or down that it can see, and that is not sneaking, makes it burst into 4 Tiny Sludge Worms (goop
 * particles, squish) and disappear. Not on peaceful. Never despawns. Sounds worm_egg_sac_living / worm_egg_sac_squish.
 */
public class EntityTinyWormEggSac extends EntityCreature implements IEntityBL {

    public static final byte EVENT_GOOP_PARTICLES = 100;

    public EntityTinyWormEggSac(World world) {
        super(world);
        this.setSize(1.0F, 0.5F);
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
    public void onUpdate() { // onUpdate
        super.onUpdate();
        if (!this.worldObj.isRemote && this.worldObj.getTotalWorldTime() % 5 == 0) this.checkArea();
    }

    @Override
    protected boolean isMovementBlocked() { return true; } // isMovementBlocked

    @Override
    public boolean canBePushed() { return false; } // canBePushed

    @Override
    public void addVelocity(double x, double y, double z) { // addVelocity
        this.motionX = 0;
        this.motionY += y;
        this.motionZ = 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source instanceof EntityDamageSource) {
            Entity e = source.getEntity();
            if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isCreativeMode) this.setDead();
        }
        return false;
    }

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    protected void checkArea() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.boundingBox.expand(3.0D, 1.0D, 3.0D))) {
            if (!(o instanceof EntityPlayer)) continue;
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode) continue;
            if (p.isSneaking() || !this.canEntityBeSeen(p)) return; // sneaking past / not seen (1.12 stops at the first player)
            for (int i = 0; i < 4; i++) {
                EntityTinySludgeWorm worm = new EntityTinySludgeWorm(this.worldObj);
                worm.setPosition(Math.floor(this.posX) + 0.5D, Math.floor(this.posY), Math.floor(this.posZ) + 0.5D);
                this.worldObj.spawnEntityInWorld(worm);
            }
            this.worldObj.setEntityState(this, EVENT_GOOP_PARTICLES);
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":wormEggSac.squish", 0.5F, 1.0F);
            this.setDead();
            return;
        }
    }

    @Override
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_GOOP_PARTICLES) {
            for (int i = 0; i <= 200; i++) {
                this.worldObj.spawnParticle("snowballpoof", this.posX + (this.rand.nextDouble() - 0.5D),
                        this.posY + 0.25F + this.rand.nextDouble(), this.posZ + (this.rand.nextDouble() - 0.5D), 0, 0, 0);
            }
        }
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":wormEggSac.living"; }

    @Override
    protected String getHurtSound() { return null; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":wormEggSac.squish"; }
}
