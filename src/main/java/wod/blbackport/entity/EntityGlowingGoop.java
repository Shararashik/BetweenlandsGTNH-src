package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockGlowingGoop;

/** 1.12 EntityGlowingGoop: thrown goop, full bright, sticks to the face it hits (or drops as an item), gone after 400 ticks. */
public class EntityGlowingGoop extends EntityThrowable {

    public EntityGlowingGoop(World world) {
        super(world);
    }

    public EntityGlowingGoop(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.ticksExisted > 400) this.setDead();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float partialTicks) { // getBrightnessForRender
        return 15728880;
    }

    @Override
    protected void onImpact(MovingObjectPosition mop) { // onImpact
        if (this.worldObj.isRemote) {
            for (int i = 0; i < 10; ++i) {
                this.worldObj.spawnParticle("slime", this.posX + this.rand.nextFloat() - 0.5D, this.posY,
                        this.posZ + this.rand.nextFloat() - 0.5D, 0, 0, 0);
            }
            return;
        }
        if (mop.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        int side = mop.sideHit; // sideHit
        ForgeDirection f = ForgeDirection.getOrientation(side);
        int x = mop.blockX + f.offsetX, y = mop.blockY + f.offsetY, z = mop.blockZ + f.offsetZ;
        Block block = this.worldObj.getBlock(x, y, z);
        Block goop = WoDBetweenlandsBackport.glowingGoopBlock;
        if (block.isReplaceable(this.worldObj, x, y, z) && BlockGlowingGoop.canStay(this.worldObj, x, y, z, side)) {
            this.worldObj.setBlock(x, y, z, goop, side, 3);
            this.worldObj.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "mob.slime.small", 1.0F, 1.0F);
        } else {
            this.worldObj.spawnEntityInWorld(new EntityItem(this.worldObj, this.posX, this.posY, this.posZ,
                    new ItemStack(goop)));
        }
        this.setDead();
    }
}
