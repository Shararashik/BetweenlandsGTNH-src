package wod.blbackport.entity;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.SwimMoveHelper;

/**
 * 1.12 EntityOlm: blind cave salamander of deep cave water. Swims (wander chance 1/20, speed 0.4), suffocates slowly on
 * land (0.5 damage a second), 8 health, no loot. Fed with Snot (right click) it lays a raw Olm egg, then not again for
 * a Minecraft day (24000 ticks of world time). Snot comes from the Rock Snot of stage 2D.
 * Spawn check 1.12: y <= 15 (cave water level of 1.12), here y <= CAVE_WATER_HEIGHT of 1.7.10 (20), in swamp water.
 */
public class EntityOlm extends EntityCreature implements IEntityBL, IAnimals, ISpawnLogged, SwimMoveHelper.Swimmer {

    private final SwimMoveHelper swim = new SwimMoveHelper(this);
    public long eggCooldown;

    public EntityOlm(World world) {
        super(world);
        this.setSize(0.95F, 0.25F);
        this.tasks.addTask(0, new SwimMoveHelper.AIWander(this, this.swim, 0.4D, 20));
        this.tasks.addTask(2, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(3, new EntityAILookIdle(this));
    }

    @Override
    public SwimMoveHelper getSwimHelper() {
        return this.swim;
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.4D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8.0D);
    }

    @Override
    protected String getHurtSound() {
        return WoDBetweenlandsBackport.MODID + ":olm.hurt";
    }

    @Override
    protected String getDeathSound() {
        return WoDBetweenlandsBackport.MODID + ":olm.death";
    }

    @Override
    protected String getSwimSound() {
        return "game.hostile.swim";
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public boolean getCanSpawnHere() {
        int y = MathHelper.floor_double(this.posY);
        return y <= WorldProviderBetweenlands.CAVE_WATER_HEIGHT && this.worldObj.getBlock(MathHelper.floor_double(this.posX), y,
                MathHelper.floor_double(this.posZ)) == BLBlockRegistry.swampWater;
    }

    @Override
    public boolean canBreatheUnderwater() { // canBreatheUnderwater
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    protected void updateAITasks() { // updateAITasks
        super.updateAITasks();
        this.swim.update();
    }

    @Override
    public void onLivingUpdate() {
        if (this.isInWater()) {
            this.setAir(300);
        } else if (this.onGround && this.worldObj.getTotalWorldTime() % 20L == 0L && !this.worldObj.isRemote) {
            this.damageEntity(DamageSource.drown, 0.5F);
        }
        super.onLivingUpdate();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!this.worldObj.isRemote && this.isInWater()) {
            SwimTravel.travel(this, strafe, forward);
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public boolean interact(EntityPlayer player) { // interact
        ItemStack stack = player.getCurrentEquippedItem(); // getCurrentEquippedItem
        player.swingItem(); // swingItem
        if (!this.worldObj.isRemote && stack != null && stack.getItem() == WoDBetweenlandsBackport.snot
                && this.worldObj.getTotalWorldTime() >= this.eggCooldown) {
            if (!player.capabilities.isCreativeMode) { // creative
                if (--stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            this.eggCooldown = this.worldObj.getTotalWorldTime() + 24000L;
            this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.olmEggRaw), 0.0F);
            return true;
        }
        return super.interact(player);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setLong("egg_cooldown", this.eggCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        this.eggCooldown = nbt.getLong("egg_cooldown");
    }

    @Override
    public String pageName() {
        return null;
    }

    private boolean loadedFromDisk, fromEgg, spawnLogged;

    @Override
    public boolean takeNaturalSpawnLog() {
        if (this.loadedFromDisk || this.fromEgg || this.spawnLogged) return false;
        this.spawnLogged = true;
        return true;
    }

    @Override
    public void markFromEgg() {
        this.fromEgg = true;
    }
}
