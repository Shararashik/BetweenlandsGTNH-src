package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.herblore.ItemGenericPlantDrop;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.content.TreatedWoods;

/**
 * 1.12 (3.9.6) EntityGreeblingCoracle: a greebling rowing a little boat on the water of Deep Waters. Floats at the
 * surface, wanders on the water (16 blocks) and flees from players (16 blocks). Cannot be hurt: a hit by a living, or
 * a player (not creative, not invisible) within 2.5 blocks, makes the greebling vanish (sinking ticks 1). The empty
 * boat can then be looted by right clicking for 10 seconds, one item per click (loot rolled once); when looted out, or
 * at sinking tick 200, it sinks with a spout and is gone at 400.
 * 1.7.10: no path finder on water (1.12 PathNavigateAboveWater), the AI steers straight to a water point; movement is
 * the vanilla air movement (the boat sits 0.06..0.12 deep, not "in water", as in 1.12): wander forward 0.25, flee 2.0.
 * Loot (1.12 greebling_coracle.json, items 1.7.10 has): anadia meat (also for the 1.12 anadia fish items) / remains;
 * angler tooth, lurker skin, swamp kelp, reed rope, algae, water weeds (1-3); half the time a net or weedwood bowl.
 */
public class EntityGreeblingCoracle extends EntityCreature implements IEntityBL, ISpawnLogged {

    protected static final byte EVENT_DISAPPEAR = 41, EVENT_SPOUT = 42;
    private static final int DW_SINKING = 16, DW_LOOT_CLICKS = 17;

    private boolean looted;
    private final List<ItemStack> loot = new ArrayList<ItemStack>();
    private int shutUpTime;
    public int rowTicks;
    public float rowSpeed = 0.5F;
    private double targetX, targetZ;
    private boolean hasTarget, fleeing;

    public EntityGreeblingCoracle(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.stepHeight = 0.0F; // stepHeight
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_SINKING, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_LOOT_CLICKS, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5D);
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    public int getSinkingTicks() {
        return this.dataWatcher.getWatchableObjectInt(DW_SINKING);
    }

    public void setSinkingTicks(int v) {
        this.dataWatcher.updateObject(DW_SINKING, Integer.valueOf(v));
    }

    public int getLootClicks() {
        return this.dataWatcher.getWatchableObjectInt(DW_LOOT_CLICKS);
    }

    public void setLootClicks(int v) {
        this.dataWatcher.updateObject(DW_LOOT_CLICKS, Integer.valueOf(v));
    }

    @Override
    public boolean getCanSpawnHere() { // getCanSpawnHere: 1.12 floor y in (110, 121], the water surface; 1.7.10 layer 80
        int y = MathHelper.floor_double(this.boundingBox.minY);
        int layer = thebetweenlands.world.WorldProviderBetweenlands.LAYER_HEIGHT;
        return y <= layer + 1 && y > layer - 10 && this.worldObj.checkNoEntityCollision(this.boundingBox) // checkNoEntityCollision
                && this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox).isEmpty() // getCollidingBoundingBoxes
                && this.worldObj.isMaterialInBB(this.boundingBox.getOffsetBoundingBox(0.0D, -0.5D, 0.0D), Material.water); // isMaterialInBB
    }

    /**
     * 1.7.10 fix: the 1.12 surface check (isGreeblingAboveWater, a thin slice at the bottom of the box) is also true
     * deep under water, and 1.12 then holds the boat in place; natural spawns here come at y 71..78 inside the water
     * of Deep Waters and spawn eggs put it on the floor, so they stayed under water. True when the middle of the box is
     * in a liquid too: the boat then rises instead.
     */
    public boolean isSubmerged() {
        AxisAlignedBB b = this.boundingBox;
        return this.worldObj.isAnyLiquid(AxisAlignedBB.getBoundingBox(b.minX + 0.25D, b.minY + 0.4D, b.minZ + 0.25D,
                b.maxX - 0.25D, b.minY + 0.5D, b.maxZ - 0.25D));
    }

    public boolean isGreeblingAboveWater() {
        AxisAlignedBB b = this.boundingBox;
        return this.worldObj.isAnyLiquid(AxisAlignedBB.getBoundingBox(b.minX + 0.25D, b.minY + 0.0625D, b.minZ + 0.25D,
                b.maxX - 0.25D, b.minY + 0.12D, b.maxZ - 0.25D)); // isAnyLiquid (1.7.10 boxes are not normalized)
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote && this.getSinkingTicks() <= 0) {
            this.rowTicks++;
            if (this.posX != this.lastTickPosX && this.posZ != this.lastTickPosZ) {
                float c1 = MathHelper.cos(this.rowTicks * this.rowSpeed), c2 = MathHelper.cos((this.rowTicks + 1) * this.rowSpeed);
                if (c1 <= 0.8F && c2 > 0.8F) { // 1.12 boat paddle sound
                    this.worldObj.playSound(this.posX, this.posY, this.posZ, "game.neutral.swim", 0.2F,
                            0.8F + 0.4F * this.rand.nextFloat(), false);
                }
            }
        }
        if (this.shutUpTime > 0) {
            this.shutUpTime--;
            this.livingSoundTime = -this.getTalkInterval(); // livingSoundTime = -talkInterval
        }
        if (this.worldObj.isAnyLiquid(this.boundingBox) && this.getSinkingTicks() <= 200) this.motionY += 0.06D;
        if (this.getSinkingTicks() > 0) {
            this.motionX *= 0.975D;
            this.motionZ *= 0.975D;
        }
        if (this.getSinkingTicks() <= 200 && this.isSubmerged()) {
            this.motionY = Math.max(this.motionY, 0.12D); // rise to the surface
        } else if (this.isGreeblingAboveWater() && this.getSinkingTicks() <= 200) {
            if (this.motionY < 0.0D) {
                this.motionY = 0.0D;
                this.fallDistance = 0.0F; // fallDistance
            } else {
                this.motionY = -0.0075D;
            }
        }
        this.limbSwing += 0.5F; // limbSwing
        if (this.posX != this.lastTickPosX && this.posZ != this.lastTickPosZ) this.limbSwingAmount += 0.5F; // limbSwingAmount

        if (!this.worldObj.isRemote) {
            int sinking = this.getSinkingTicks();
            if (sinking == 200 && this.isGreeblingAboveWater()) {
                this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":coracle.sink", 1.0F, 1.0F);
            }
            if (sinking > 0 && sinking < 400) this.setSinkingTicks(++sinking);
            if (sinking == 5) this.worldObj.setEntityState(this, EVENT_DISAPPEAR);
            if (sinking >= 200 && sinking <= 400 && this.isGreeblingAboveWater()) this.worldObj.setEntityState(this, EVENT_SPOUT);
            if (sinking > 0) this.hasTarget = false;
            if (sinking >= 400) this.setDead();
            if (sinking == 0) {
                for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.expand(2.5D, 2.5D, 2.5D))) {
                    EntityPlayer p = (EntityPlayer) o;
                    if (p.capabilities.isCreativeMode || p.isInvisible()) continue;
                    this.startVanishing();
                    break;
                }
            }
        }
    }

    private void startVanishing() {
        this.setSinkingTicks(this.getSinkingTicks() + 1);
        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":greebling.vanish", 1.0F, 1.0F);
    }

    /** 1.12 AI (avoid player 16, water wander 16 every ~30 ticks, look idle), steered without a path finder. */
    @Override
    protected void updateAITasks() { // updateAITasks
        super.updateAITasks();
        if (this.getSinkingTicks() > 0) return;
        EntityPlayer threat = null;
        double best = 16.0D * 16.0D;
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.expand(16.0D, 3.0D, 16.0D))) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode || p.isInvisible()) continue;
            double d = this.getDistanceSqToEntity(p);
            if (d < best && this.canEntityBeSeen(p)) { // canEntityBeSeen
                best = d;
                threat = p;
            }
        }
        if (threat != null) {
            if (!this.fleeing || !this.hasTarget || this.rand.nextInt(10) == 0) {
                double dx = this.posX - threat.posX, dz = this.posZ - threat.posZ;
                double len = Math.max(0.01D, Math.sqrt(dx * dx + dz * dz));
                this.pickTarget(dx / len, dz / len, true);
            }
        } else if (this.fleeing) {
            this.fleeing = false;
            this.hasTarget = false;
        } else if (!this.hasTarget && this.rand.nextInt(30) == 0) {
            float a = this.rand.nextFloat() * (float) Math.PI * 2.0F;
            this.pickTarget(MathHelper.cos(a), MathHelper.sin(a), false);
        }
        if (this.hasTarget) {
            double dx = this.targetX - this.posX, dz = this.targetZ - this.posZ;
            if (dx * dx + dz * dz < 1.0D || this.isCollidedHorizontally) { // isCollidedHorizontally
                this.hasTarget = false;
                this.moveForward = 0.0F;
                return;
            }
            float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            this.rotationYaw = this.limitAngle(this.rotationYaw, yaw, 10.0F);
            this.renderYawOffset = this.rotationYaw;
            this.moveForward = this.fleeing ? 2.0F : 0.25F; // moveForward (1.12 speed x 0.5 attribute)
        } else {
            this.moveForward = 0.0F;
        }
    }

    /** A water point 4..16 blocks along the direction (or turned up to 60 degrees), on the surface the boat is on. */
    private void pickTarget(double dirX, double dirZ, boolean flee) {
        int y = MathHelper.floor_double(this.posY);
        for (int i = 0; i < 10; i++) {
            double turn = (this.rand.nextDouble() - 0.5D) * (i < 5 ? 1.0D : 2.1D);
            double cx = dirX * Math.cos(turn) - dirZ * Math.sin(turn), cz = dirX * Math.sin(turn) + dirZ * Math.cos(turn);
            double dist = 4.0D + this.rand.nextDouble() * 12.0D;
            int tx = MathHelper.floor_double(this.posX + cx * dist), tz = MathHelper.floor_double(this.posZ + cz * dist);
            if (!this.worldObj.blockExists(tx, y, tz)) continue;
            if (this.worldObj.getBlock(tx, y, tz).getMaterial().isLiquid() || this.worldObj.getBlock(tx, y - 1, tz).getMaterial().isLiquid()) {
                if (this.worldObj.getBlock(tx, y + 1, tz).getMaterial().isLiquid()) continue; // under water, not the surface
                this.targetX = tx + 0.5D;
                this.targetZ = tz + 0.5D;
                this.hasTarget = true;
                this.fleeing = flee;
                return;
            }
        }
        this.hasTarget = false;
    }

    private float limitAngle(float from, float to, float max) {
        float d = MathHelper.wrapAngleTo180_float(to - from); // wrapAngleTo180
        if (d > max) d = max;
        if (d < -max) d = -max;
        return from + d;
    }

    @Override
    public float getBlockPathWeight(int x, int y, int z) { // getBlockPathWeight: 1.12 water 10 + brightness - 0.5
        if (this.worldObj.getBlock(x, y, z).getMaterial() == Material.water) {
            return 10.0F + this.worldObj.getLightBrightness(x, y, z) - 0.5F;
        }
        return super.getBlockPathWeight(x, y, z);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.getEntity() instanceof EntityLivingBase && this.getSinkingTicks() == 0 && !this.worldObj.isRemote) {
            this.startVanishing();
        }
        return false;
    }

    @Override
    protected boolean interact(EntityPlayer player) { // interact
        int sinking = this.getSinkingTicks();
        if (sinking > 0 && sinking < 200) {
            player.swingItem(); // swingItem
            if (!this.worldObj.isRemote) {
                this.dropLoot();
                this.setLootClicks(this.getLootClicks() + 1);
                if (this.getLootClicks() >= this.loot.size()) {
                    this.setSinkingTicks(200);
                    this.worldObj.playSoundAtEntity(this, "dig.wood", 0.5F, 0.4F);
                }
            }
            return true;
        }
        return super.interact(player);
    }

    /** Rolls the loot once (three pools of 1.12 greebling_coracle.json), then gives one stack per click. */
    private void dropLoot() {
        if (!this.looted) {
            this.looted = true;
            this.loot.clear();
            java.util.Random r = this.rand;
            this.loot.add(r.nextInt(8) < 6 ? new ItemStack(WoDBetweenlandsBackport.anadiaMeatRaw) : new ItemStack(TreatedWoods.anadiaRemains));
            int n = 1 + r.nextInt(3);
            switch (r.nextInt(6)) {
                case 0: this.loot.add(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.ANGLER_TOOTH, 1)); break;
                case 1: this.loot.add(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.LURKER_SKIN, 1)); break;
                case 2: this.loot.add(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_KELP, n)); break;
                case 3: this.loot.add(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, n)); break;
                case 4: this.loot.add(ItemGenericPlantDrop.createStack(ItemGenericPlantDrop.EnumItemPlantDrop.ALGAE, n)); break;
                default: this.loot.add(ItemGenericPlantDrop.createStack(ItemGenericPlantDrop.EnumItemPlantDrop.WATER_WEEDS, n)); break;
            }
            if (r.nextBoolean()) { // 1.12 gear pool, 0..1 rolls, weights out of 17: net 4, weedwood bowl 4, the rest not in 1.7.10
                int w = r.nextInt(17);
                if (w < 4) this.loot.add(new ItemStack(BLItemRegistry.net));
                else if (w < 8) this.loot.add(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_BOWL, 1));
            }
        }
        int i = this.getLootClicks();
        if (i < this.loot.size() && this.loot.get(i) != null) {
            this.entityDropItem(this.loot.get(i), 0.0F); // entityDropItem
            this.loot.set(i, null);
        }
    }

    @Override
    protected String getLivingSound() { // getLivingSound
        if (this.getSinkingTicks() > 0) return null;
        if (this.rand.nextInt(4) == 0 && this.shutUpTime <= 0) {
            this.shutUpTime = 120;
            return WoDBetweenlandsBackport.MODID + ":greebling.hum";
        }
        return WoDBetweenlandsBackport.MODID + ":greebling.giggle";
    }

    @Override
    protected String getHurtSound() {
        return null;
    }

    @Override
    protected String getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() { // getSoundVolume
        return 0.75F;
    }

    @Override
    public int getMaxSpawnedInChunk() { // getMaxSpawnedInChunk
        return 1;
    }

    @Override
    public boolean canBreatheUnderwater() { // canBreatheUnderwater
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_DISAPPEAR) EntityGreebling.leafEffects(this, 0.75F);
        else if (id == EVENT_SPOUT) this.spoutEffects();
    }

    /** 1.12 doSpoutEffects: water drops (BL RAIN in the water colour) up to tick 240, then bubbles every 5 ticks. */
    @SideOnly(Side.CLIENT)
    private void spoutEffects() {
        int sinking = this.getSinkingTicks();
        if (sinking > 240 && sinking % 5 != 0) return;
        int count = sinking <= 240 ? 40 : 10;
        for (int i = 0; i < count; i++) {
            double mx = (this.rand.nextFloat() * 0.25F - 0.1255F) * 0.1F, mz = (this.rand.nextFloat() * 0.25F - 0.1255F) * 0.1F;
            double my = (this.rand.nextFloat() * 0.25F - 0.1255F) * 0.1F + (sinking <= 240 ? 0.15D : 0.05D);
            this.worldObj.spawnParticle(sinking <= 240 ? "splash" : "bubble", this.posX, this.posY + 0.25D, this.posZ, mx, my, mz);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("sinkingTicks", this.getSinkingTicks());
        nbt.setBoolean("Looted", this.looted);
        nbt.setInteger("LootClicks", this.getLootClicks());
        NBTTagList list = new NBTTagList();
        for (ItemStack s : this.loot) {
            NBTTagCompound t = new NBTTagCompound();
            if (s != null) s.writeToNBT(t); // writeToNBT
            list.appendTag(t);
        }
        nbt.setTag("Loot", list);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        this.setSinkingTicks(nbt.getInteger("sinkingTicks"));
        this.looted = nbt.getBoolean("Looted");
        this.setLootClicks(nbt.getInteger("LootClicks"));
        this.loot.clear();
        NBTTagList list = nbt.getTagList("Loot", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            this.loot.add(t.hasNoTags() ? null : ItemStack.loadItemStackFromNBT(t)); // hasNoTags, loadItemStackFromNBT
        }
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
