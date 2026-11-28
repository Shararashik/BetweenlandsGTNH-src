package wod.blbackport.entity.spirit;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/** Port of the 1.12 EntitySapSpit: a ball of sap spat by spirit tree faces; hurts what it hits (not faces, not root grabbers). */
public class EntitySapSpit extends EntityThrowable {

    protected float damage;

    public EntitySapSpit(World world) {
        super(world);
    }

    public EntitySapSpit(World world, EntityLivingBase thrower, float damage) {
        super(world, thrower);
        this.damage = damage;
    }

    private String particle() {
        return "iconcrack_" + Item.getIdFromItem(WoDBetweenlandsBackport.sapSpit); // getIdFromItem
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote) this.worldObj.spawnParticle(this.particle(), this.posX, this.posY, this.posZ, 0, 0, 0);
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id == 3) {
            for (int i = 0; i < 16; i++) this.worldObj.spawnParticle(this.particle(), this.posX, this.posY, this.posZ, 0, 0, 0);
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition result) { // onImpact
        if (this.worldObj.isRemote) return;
        if (result.entityHit == this.getThrower() || result.entityHit instanceof EntitySpiritTreeFace || result.entityHit instanceof EntityRootGrabber) return;
        if (result.entityHit != null) result.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, this.getThrower()), this.damage); // causeThrownDamage
        this.worldObj.setEntityState(this, (byte) 3);
        this.setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setFloat("damage", this.damage);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.damage = nbt.getFloat("damage");
    }
}
