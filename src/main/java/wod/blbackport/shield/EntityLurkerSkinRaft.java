package wod.blbackport.shield;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * 1.12 EntityLurkerSkinRaft: the Lurker Skin Shield used on water becomes a raft (a boat, 1.25 x 0.25, 40% of the boat
 * speed, no fall breaking). Whatever the 1.7.10 boat drops when it breaks (the boat item on a hit, planks and sticks
 * on a crash) becomes the shield itself, once. When the rider gets off, the shield goes back to him (or drops) and the
 * raft is gone, as in 1.12.
 */
public class EntityLurkerSkinRaft extends EntityBoat {

    private ItemStack shield;
    private boolean updating, dropped;
    private Entity lastRider;

    public EntityLurkerSkinRaft(World world) {
        super(world);
        this.setSize(1.25F, 0.25F);
    }

    public EntityLurkerSkinRaft(World world, double x, double y, double z, ItemStack shield) {
        super(world, x, y, z);
        this.setSize(1.25F, 0.25F);
        this.shield = shield.copy(); // copy
        this.shield.stackSize = 1;
    }

    /** Lurker skin shield right click: on water within 5 blocks place the raft and mount it (not when sneaking). */
    public static ItemStack tryPlace(ItemStack stack, World world, EntityPlayer player) {
        float pitch = player.rotationPitch, yaw = player.rotationYaw;
        Vec3 from = Vec3.createVectorHelper(player.posX, player.boundingBox.minY + player.getEyeHeight(), player.posZ);
        float yc = (float) Math.cos(-yaw * 0.017453292F - Math.PI), ys = (float) Math.sin(-yaw * 0.017453292F - Math.PI);
        float pc = (float) -Math.cos(-pitch * 0.017453292F), ps = (float) Math.sin(-pitch * 0.017453292F);
        Vec3 to = from.addVector(ys * pc * 5.0D, ps * 5.0D, yc * pc * 5.0D); // addVector
        MovingObjectPosition hit = world.rayTraceBlocks(from, to, true); // rayTraceBlocks with liquids
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        if (world.getBlock(hit.blockX, hit.blockY, hit.blockZ).getMaterial() != Material.water) return stack;
        EntityLurkerSkinRaft raft = new EntityLurkerSkinRaft(world, hit.hitVec.xCoord, hit.hitVec.yCoord - 0.12D,
                hit.hitVec.zCoord, stack);
        raft.rotationYaw = player.rotationYaw;
        if (!world.getCollidingBoundingBoxes(raft, raft.boundingBox.expand(-0.1D, -0.1D, -0.1D)).isEmpty()) return stack; // getCollidingBoundingBoxes
        if (!world.isRemote) {
            world.spawnEntityInWorld(raft);
            if (!player.isSneaking()) player.mountEntity(raft); // mountEntity
        }
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize--;
            if (stack.stackSize <= 0) removeUsed(player, stack);
        }
        return stack;
    }

    /** The used stack out of the inventory: hotbar, or the Battlegear 2 offhand, which does not take back a returned stack. */
    private static void removeUsed(EntityPlayer player, ItemStack stack) {
        net.minecraft.entity.player.InventoryPlayer inv = player.inventory;
        if (inv.getCurrentItem() == stack) { // getCurrentItem
            inv.setInventorySlotContents(inv.currentItem, null); // setInventorySlotContents(currentItem)
        } else if (inv instanceof mods.battlegear2.api.core.IInventoryPlayerBattle
                && ((mods.battlegear2.api.core.IInventoryPlayerBattle) inv).battlegear2$getCurrentOffhandWeapon() == stack) {
            ((mods.battlegear2.api.core.IInventoryPlayerBattle) inv).battlegear2$setInventorySlotContents(
                    inv.currentItem + mods.battlegear2.api.core.IInventoryPlayerBattle.WEAPON_SETS, null, true);
        }
    }

    @Override
    public double getMountedYOffset() { // getMountedYOffset: the boat's -0.3 sinks the rider into a 0.25 high raft
        return -0.075D;
    }

    private ItemStack drop() {
        return this.shield != null ? this.shield.copy() : null;
    }

    @Override
    public EntityItem entityDropItem(ItemStack stack, float offsetY) { // entityDropItem: boat item, planks, sticks -> the shield, once
        if (this.dropped) return null;
        this.dropped = true;
        ItemStack d = this.drop();
        return d == null ? null : super.entityDropItem(d, offsetY);
    }

    @Override
    protected void updateFallState(double y, boolean onGround) { // updateFallState: the boat breaks after a fall, the raft does not
        this.fallDistance = 0.0F;
        super.updateFallState(y, onGround);
    }

    @Override
    public void onUpdate() {
        this.updating = true;
        super.onUpdate();
        this.updating = false;
        if (this.worldObj.isRemote) return;
        if (this.riddenByEntity != null) {
            this.lastRider = this.riddenByEntity;
        } else if (this.lastRider != null) {
            Entity rider = this.lastRider;
            this.lastRider = null;
            if (!this.isDead && !this.dropped && rider instanceof EntityPlayer && !rider.isDead) {
                ItemStack d = this.drop();
                this.dropped = true;
                if (d != null && !((EntityPlayer) rider).inventory.addItemStackToInventory(d)) { // addItemStackToInventory
                    rider.entityDropItem(d, 0.0F);
                }
                this.setDead();
            }
        }
    }

    @Override
    public void moveEntity(double x, double y, double z) { // moveEntity: 40% of the boat speed
        if (this.updating) {
            x *= 0.4D;
            z *= 0.4D;
        }
        super.moveEntity(x, y, z);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        if (this.shield != null) nbt.setTag("shield", this.shield.writeToNBT(new NBTTagCompound()));
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.shield = nbt.hasKey("shield") ? ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("shield")) : null;
    }
}
