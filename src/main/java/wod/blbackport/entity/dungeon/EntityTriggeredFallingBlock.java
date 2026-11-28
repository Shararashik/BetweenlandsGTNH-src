package wod.blbackport.entity.dungeon;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityTriggeredFallingBlock (an EntityProximitySpawner), invisible, sits in a block of the dungeon (ceiling beams of
 * maze levels 5 and 6, the beam over a Crypt Crawler pit). Every 5 ticks: a survival player in the box one block around
 * and 1..3 below the block who is not sneaking makes the block fall (sound roof.collapse; the falling block hurts as an
 * anvil-like falling block: 2 per block fallen, at most 40, and drops nothing), then this entity is gone. Hanging (the
 * pit beam): falls as soon as the block above it is air (the hangers holding it cut). The walkway kind of 1.12 (floor
 * that falls under the player) is not placed by the generator. While the block below is open, dust falls from it. Only a
 * creative player's hit removes it.
 */
public class EntityTriggeredFallingBlock extends Entity {

    private boolean walkway, hanging;

    public EntityTriggeredFallingBlock(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
        this.noClip = true; // noClip
    }

    @Override
    protected void entityInit() { }

    public void setHanging(boolean b) { this.hanging = b; }

    public boolean isHanging() { return this.hanging; }

    public boolean isWalkway() { return this.walkway; }

    private int bx() { return MathHelper.floor_double(this.posX); }
    private int by() { return MathHelper.floor_double(this.posY); }
    private int bz() { return MathHelper.floor_double(this.posZ); }

    @Override
    public void onUpdate() { // onUpdate: no movement
        this.ticksExisted++;
        World w = this.worldObj;
        if (!w.isRemote && w.getTotalWorldTime() % 5 == 0) {
            if (!this.hanging) this.checkArea();
            else if (w.isAirBlock(this.bx(), this.by() + 1, this.bz())) this.fall(); // isAirBlock
        }
        if (w.isRemote && this.rand.nextInt(16) == 0) this.dust();
    }

    private void checkArea() {
        int x = this.bx(), y = this.by(), z = this.bz();
        AxisAlignedBB box = this.walkway
                ? AxisAlignedBB.getBoundingBox(x, y + 1, z, x + 1, y + 2, z + 1).expand(0.0625D, 1.0D, 0.0625D)
                : AxisAlignedBB.getBoundingBox(x - 1, y - 3, z - 1, x + 2, y, z + 2);
        boolean trigger = false;
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, box)) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode) continue; // creative
            if (p.isSneaking()) return; // sneaking players pass
            trigger = true;
        }
        if (trigger) {
            this.worldObj.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, WoDBetweenlandsBackport.MODID + ":roof.collapse", 0.5F, 1.0F);
            this.fall();
        }
    }

    private void fall() {
        World w = this.worldObj;
        int x = this.bx(), y = this.by(), z = this.bz();
        Block b = w.getBlock(x, y, z);
        if (b.getMaterial() != Material.air) {
            EntityFallingBlock f = new EntityFallingBlock(w, x + 0.5D, y + 0.5D, z + 0.5D, b, w.getBlockMetadata(x, y, z));
            f.field_145812_b = 1; // fallTime: 1.7.10 removes the falling block on its first tick if the block is still there
            f.field_145813_c = false; // shouldDropItem
            f.func_145806_a(true); // hurt entities
            w.setBlockToAir(x, y, z); // setBlockToAir
            w.spawnEntityInWorld(f);
        }
        this.setDead();
    }

    private void dust() {
        World w = this.worldObj;
        int x = this.bx(), y = this.by(), z = this.bz();
        Block below = w.getBlock(x, y - 1, z);
        Material m = below.getMaterial();
        if (!(below == Blocks.fire || m == Material.air || m == Material.water || m == Material.lava)) return;
        Block b = w.getBlock(x, y, z);
        if (b.getMaterial() == Material.air) return;
        String particle = "blockdust_" + Block.getIdFromBlock(b) + "_" + w.getBlockMetadata(x, y, z);
        double px = x + this.rand.nextFloat(), pz = z + this.rand.nextFloat();
        if (!this.walkway) {
            w.spawnParticle(particle, px, y - 0.05D, pz, 0, 0, 0);
        } else {
            w.spawnParticle(particle, px, y + 1.0D, pz, this.rand.nextDouble() * 0.1F - 0.05F, this.rand.nextDouble() * 0.025F + 0.025F,
                    this.rand.nextDouble() * 0.1F - 0.05F);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source instanceof EntityDamageSource && source.getEntity() instanceof EntityPlayer
                && ((EntityPlayer) source.getEntity()).capabilities.isCreativeMode) this.setDead();
        return false;
    }

    @Override
    public boolean canBeCollidedWith() { return false; } // canBeCollidedWith

    @Override
    public boolean canBePushed() { return false; } // canBePushed

    @Override
    public void addVelocity(double x, double y, double z) { }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() { return true; } // doesEntityNotTriggerPressurePlate

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        this.walkway = nbt.getBoolean("walk_way");
        this.hanging = nbt.getBoolean("hanging");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        nbt.setBoolean("walk_way", this.walkway);
        nbt.setBoolean("hanging", this.hanging);
    }
}
