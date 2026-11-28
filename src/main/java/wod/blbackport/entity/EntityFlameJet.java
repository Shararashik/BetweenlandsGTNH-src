package wod.blbackport.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.world.World;

/**
 * Port of thebetweenlands.common.entity.mobs.EntityFlameJet: an invisible 1x2.5 column of fire that lives 20 ticks.
 * Whatever living thing touches it on the server takes 5 fire damage and burns for 5 s (fire-immune ones take
 * 2 indirect damage), then the jet disappears. Client draws the flame column once, on tick 1.
 */
public class EntityFlameJet extends EntityLiving {

    public EntityLivingBase shootingEntity;

    public EntityFlameJet(World world) {
        super(world);
        this.setSize(1.0F, 2.5F);
    }

    public EntityFlameJet(World world, EntityLivingBase shooter) {
        this(world);
        this.shootingEntity = shooter;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote) {
            if (this.ticksExisted > 20) this.setDead();
        } else if (this.ticksExisted == 1) {
            this.spawnFlameJetParticles();
        }
    }

    private void spawnFlameJetParticles() {
        World w = this.worldObj;
        for (double yy = this.posY; yy < this.posY + 2.0D; yy += 0.5D) {
            double d0 = this.posX - 0.07500000298023224D;
            double d2 = this.posZ - 0.07500000298023224D;
            double d3 = this.posX + 0.07500000298023224D;
            double d4 = this.posZ + 0.07500000298023224D;
            w.spawnParticle("flame", d0, yy, d2, 0.0D, 0.01D, 0.0D);
            w.spawnParticle("flame", d0, yy, d4, 0.0D, 0.01D, 0.0D);
            w.spawnParticle("flame", d3, yy, d2, 0.0D, 0.01D, 0.0D);
            w.spawnParticle("flame", d3, yy, d4, 0.0D, 0.01D, 0.0D);
            w.spawnParticle("flame", this.posX, yy + 0.25D, this.posZ, 0.0D, 0.01D, 0.0D);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) { // attackEntityFrom
        return false;
    }

    @Override
    protected boolean canDespawn() { // canDespawn: dies on its own after 20 ticks
        return false;
    }

    @Override
    protected void collideWithEntity(Entity entity) { // collideWithEntity
        if (!this.worldObj.isRemote) {
            AABBcheck:
            {
                AxisAlignedBB o = entity.boundingBox;
                AxisAlignedBB b = this.boundingBox;
                if (!(o.maxY >= b.minY && o.minY <= b.maxY && o.maxX >= b.minX
                        && o.minX <= b.maxX && o.maxZ >= b.minZ && o.minZ <= b.maxZ
                        && entity instanceof EntityLivingBase && !(entity instanceof EntityFlameJet))) break AABBcheck;
                if (!entity.isImmuneToFire()) { // isImmuneToFire
                    if (entity.attackEntityFrom(causeFlameJetDamage(this, this.shootingEntity), 5.0F)) entity.setFire(5);
                } else if (entity != this.shootingEntity) {
                    entity.attackEntityFrom(new EntityDamageSourceIndirect("mob", this, this.shootingEntity).setProjectile(), 2.0F);
                }
            }
            this.setDead();
        }
    }

    public static DamageSource causeFlameJetDamage(EntityFlameJet jet, Entity indirect) {
        return indirect == null ? new FireSource("onFire", jet, jet) : new FireSource("flamejet", jet, indirect);
    }

    /** setFireDamage is protected in 1.7.10. */
    private static class FireSource extends EntityDamageSourceIndirect {
        FireSource(String type, Entity source, Entity indirect) {
            super(type, source, indirect);
            this.setFireDamage(); // setFireDamage
            this.setProjectile(); // setProjectile
        }
    }
}
