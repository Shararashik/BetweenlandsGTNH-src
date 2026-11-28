package wod.blbackport.entity;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * 0.112: replaced by EntityChiromawHatchling; an egg of an older nest turns into a hatchling on its first tick.
 * A chiromaw egg lying in a matriarch nest. In 1.12 it is an unhatched EntityChiromawHatchling (hatches when fed, grows
 * into a tame chiromaw); the hatchling and the tame chiromaw are deferred, so here it only decorates the nest (author's
 * decision): it does not hatch, cannot be picked up, breaks from any hit without drops. Falls with gravity, saved.
 */
public class EntityChiromawEgg extends Entity {

    public EntityChiromawEgg(World world) {
        super(world);
        this.setSize(0.75F, 1.0F);
        this.preventEntitySpawning = true; // preventEntitySpawning
    }

    @Override
    protected void entityInit() {
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote && !this.isDead) { // 0.112: decorative eggs of older nests become real (unhatched) hatchlings
            EntityChiromawHatchling h = new EntityChiromawHatchling(this.worldObj);
            h.setLocationAndAngles(this.posX, this.posY, this.posZ, 0F, 0F);
            this.worldObj.spawnEntityInWorld(h);
            this.setDead();
            return;
        }
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.motionY -= 0.04D;
        this.moveEntity(this.motionX, this.motionY, this.motionZ); // moveEntity
        this.motionX *= 0.5D;
        this.motionY *= 0.98D;
        this.motionZ *= 0.5D;
        if (this.onGround) this.motionY = 0;
    }

    @Override
    public boolean canBeCollidedWith() { // canBeCollidedWith
        return !this.isDead;
    }

    @Override
    public boolean canBePushed() { // canBePushed
        return false;
    }

    @Override
    public AxisAlignedBB getBoundingBox() { // getBoundingBox: solid like a boat
        return this.boundingBox;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.worldObj.isRemote || this.isDead || this.isEntityInvulnerable()) return false;
        this.worldObj.playSoundAtEntity(this, "dig.stone", 0.8F, 1.4F + this.rand.nextFloat() * 0.2F);
        this.worldObj.setEntityState(this, (byte) 3);
        this.setDead();
        return true;
    }

    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate: shell bits
        if (id == 3) {
            String p = "blockcrack_" + net.minecraft.block.Block.getIdFromBlock(net.minecraft.init.Blocks.clay) + "_0"; // clay
            for (int i = 0; i < 12; i++) {
                this.worldObj.spawnParticle(p, this.posX + (this.rand.nextDouble() - 0.5D) * 0.6D, this.posY + this.rand.nextDouble() * 0.8D,
                        this.posZ + (this.rand.nextDouble() - 0.5D) * 0.6D, 0, 0.1D, 0);
            }
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
    }
}
