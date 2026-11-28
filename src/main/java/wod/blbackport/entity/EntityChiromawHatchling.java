package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.EntityChiromaw;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 3.9.6 chiromaw hatchling (EntityChiromawHatchling, 1.12-dev source; 1.12 EntityProximitySpawner). Stage 1, the egg:
 * every 10 s on an octine block it counts one tick, after 60 (10 minutes) it hatches (shell bits, sound) and is hungry.
 * Stage 2: a player in 5 blocks around and 1 up (seen, not sneaking) makes it rise out of the shell; hungry, it shows
 * the food it craves above its head and calls; the owner's right click with that food feeds it (wrong food: "no"
 * sound), then it chews for 3 s and is not hungry for 2.5 minutes (3000 ticks); after 8 meals it floats up for 3 s
 * and turns into a tame chiromaw of its owner (with its name and lightning variant). Struck by lightning as an
 * unhatched egg: lightning variant. Wild ones (half the hatchlings of the matriarch nests, 1.12) are hatched and fed at
 * once: they rise as a player comes near and turn into an ordinary (hostile) chiromaw of BL 1.7.10.
 * Food (1.12 loot table chiromaw_hatchling, equal weights, with what exists in 1.7.10): raw anadia meat, silt crab
 * claw, dragonfly wing (in 1.12 a netted dragonfly or the wing), lurker skin, firefly (BL item), raw frog legs, gecko
 * (BL item), mire snail egg, raw snail flesh. Particles: vanilla stand-ins for the 1.12 swirl and lightning arcs.
 * It is picked up as an egg with the BL net (ChiromawCapture).
 */
public class EntityChiromawHatchling extends EntityCreature implements IEntityBL {

    public static final int MAX_EATING_COOLDOWN = 3000, MIN_EATING_COOLDOWN = 0, MAX_RISE = 40, MIN_RISE = 0, MAX_FOOD_NEEDED = 8;
    private static final byte EVENT_HATCH_PARTICLES = 100, EVENT_FLOAT_UP_PARTICLES = 101, EVENT_NEW_SPAWN = 102;
    private static final int DW_OWNER = 16, DW_HATCHED = 17, DW_RISING = 18, DW_HUNGRY = 19, DW_COOLDOWN = 20, DW_FOOD_COUNT = 21,
            DW_CHEWING = 22, DW_TRANSFORM = 23, DW_TRANSFORM_COUNT = 24, DW_HATCH_COUNT = 25, DW_FOOD = 26, DW_ELECTRIC = 27, DW_WILD = 28;

    public float feederRotation, prevFeederRotation, headPitch, prevHeadPitch;
    public int prevHatchAnimation, hatchAnimation, riseCount, prevRise, prevTransformTick, flapArmsCount, blinkCount;
    public boolean flapArms = false;
    private int facing; // 0 S, 1 W, 2 N, 3 E

    public EntityChiromawHatchling(World world) {
        super(world);
        this.setSize(0.75F, 1F);
        this.facing = world.rand.nextInt(4);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_OWNER, "");
        this.dataWatcher.addObject(DW_HATCHED, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_RISING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_HUNGRY, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_COOLDOWN, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_FOOD_COUNT, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_CHEWING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_TRANSFORM, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_TRANSFORM_COUNT, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_HATCH_COUNT, Integer.valueOf(0));
        this.dataWatcher.addObjectByDataType(DW_FOOD, 5); // ItemStack, null at first
        this.dataWatcher.addObject(DW_ELECTRIC, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_WILD, Byte.valueOf((byte) 0));
    }

    @Override
    public String pageName() { return null; }

    /** /wodchiromaw hatch: hatch now and be hungry (0.113, for testing). */
    public void forceHatch() {
        if (!this.getHasHatched()) {
            this.setHatchTick(60);
            this.worldObj.setEntityState(this, EVENT_HATCH_PARTICLES);
            this.setHasHatched(true);
            this.worldObj.playSoundAtEntity(this, "wodblbackport:chiromawHatchling.hatch", 1F, 1F);
        }
        this.setEatingCooldown(0);
        this.setIsChewing(false);
        this.setIsHungry(this.getAmountEaten() < MAX_FOOD_NEEDED);
        if (this.getFoodCraved() == null || this.getIsHungry()) this.setFoodCraved(this.chooseNewFood());
    }

    /** /wodchiromaw grow: fully fed ones skip the last 2.5 minutes of digesting and transform as soon as a player is near. */
    public void forceGrow() {
        this.forceHatch();
        this.setAmountEaten(MAX_FOOD_NEEDED);
        this.setIsHungry(false);
        this.setEatingCooldown(0);
    }

    /** /wodchiromaw feed: one meal left; the next feeding turns it into a tame chiromaw. */
    public void forceAlmostGrown() {
        this.forceHatch();
        this.setAmountEaten(MAX_FOOD_NEEDED - 1);
        this.setIsHungry(true);
    }

    @Override
    public boolean isAIEnabled() { return true; } // isAIEnabled (no tasks: stays put)

    // ------------------------------------------------------------------------------------------- data

    private boolean flag(int id) { return this.dataWatcher.getWatchableObjectByte(id) != 0; }

    private void flag(int id, boolean b) { this.dataWatcher.updateObject(id, Byte.valueOf((byte) (b ? 1 : 0))); }

    private int num(int id) { return this.dataWatcher.getWatchableObjectInt(id); }

    private void num(int id, int v) { this.dataWatcher.updateObject(id, Integer.valueOf(v)); }

    public String getOwnerId() { return this.dataWatcher.getWatchableObjectString(DW_OWNER); }

    public void setOwnerId(String id) { this.dataWatcher.updateObject(DW_OWNER, id == null ? "" : id); }

    public EntityPlayer getOwner() {
        try {
            String id = this.getOwnerId();
            return id.isEmpty() ? null : this.worldObj.func_152378_a(UUID.fromString(id)); // getPlayerEntityByUUID
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean getElectricBoogaloo() { return this.flag(DW_ELECTRIC); }
    public void setElectricBoogaloo(boolean b) { this.flag(DW_ELECTRIC, b); }
    public boolean getHasHatched() { return this.flag(DW_HATCHED); }
    private void setHasHatched(boolean b) { this.flag(DW_HATCHED, b); }
    public boolean getRising() { return this.flag(DW_RISING); }
    private void setRising(boolean b) { this.flag(DW_RISING, b); }
    public int getRiseCount() { return this.riseCount; }
    private void setRiseCount(int v) { this.riseCount = v; }
    private int getAmountEaten() { return this.num(DW_FOOD_COUNT); }
    private void setAmountEaten(int v) { this.num(DW_FOOD_COUNT, v); }
    public int getEatingCooldown() { return this.num(DW_COOLDOWN); }
    private void setEatingCooldown(int v) { this.num(DW_COOLDOWN, v); }
    public boolean getIsHungry() { return this.flag(DW_HUNGRY); }
    private void setIsHungry(boolean b) { this.flag(DW_HUNGRY, b); }
    public boolean getIsChewing() { return this.flag(DW_CHEWING); }
    private void setIsChewing(boolean b) { this.flag(DW_CHEWING, b); }
    public boolean getIsTransforming() { return this.flag(DW_TRANSFORM); }
    private void setIsTransforming(boolean b) { this.flag(DW_TRANSFORM, b); }
    public int getTransformCount() { return this.num(DW_TRANSFORM_COUNT); }
    private void setTransformCount(int v) { this.num(DW_TRANSFORM_COUNT, v); }
    public int getHatchTick() { return this.num(DW_HATCH_COUNT); }
    private void setHatchTick(int v) { this.num(DW_HATCH_COUNT, v); }
    public ItemStack getFoodCraved() { return this.dataWatcher.getWatchableObjectItemStack(DW_FOOD); }

    public void setFoodCraved(ItemStack s) {
        this.dataWatcher.updateObject(DW_FOOD, s);
        this.dataWatcher.setObjectWatched(DW_FOOD); // setObjectWatched: ItemStacks are mutable
    }

    public boolean getIsWild() { return this.flag(DW_WILD); }
    public void setIsWild(boolean b) { this.flag(DW_WILD, b); }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setString("Owner", this.getOwnerId());
        n.setBoolean("Hatched", this.getHasHatched());
        n.setBoolean("Rising", this.getRising());
        n.setBoolean("Hungry", this.getIsHungry());
        n.setInteger("EatingCooldown", this.getEatingCooldown());
        n.setInteger("FoodCount", this.getAmountEaten());
        n.setBoolean("Chewing", this.getIsChewing());
        n.setBoolean("Transform", this.getIsTransforming());
        n.setInteger("TransformCount", this.getTransformCount());
        n.setInteger("HatchCount", this.getHatchTick());
        if (this.getFoodCraved() != null) n.setTag("FoodCraved", this.getFoodCraved().writeToNBT(new NBTTagCompound()));
        n.setBoolean("Electric", this.getElectricBoogaloo());
        n.setBoolean("Wild", this.getIsWild());
        n.setInteger("Facing", this.facing);
        n.setInteger("RiseCount", this.riseCount);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        this.setOwnerId(n.getString("Owner"));
        this.setHasHatched(n.getBoolean("Hatched"));
        this.setRising(n.getBoolean("Rising"));
        this.setIsHungry(n.getBoolean("Hungry"));
        this.setEatingCooldown(n.getInteger("EatingCooldown"));
        this.setAmountEaten(n.getInteger("FoodCount"));
        this.setIsChewing(n.getBoolean("Chewing"));
        this.setIsTransforming(n.getBoolean("Transform"));
        this.setTransformCount(n.getInteger("TransformCount"));
        this.setHatchTick(n.getInteger("HatchCount"));
        if (n.hasKey("FoodCraved")) this.setFoodCraved(ItemStack.loadItemStackFromNBT(n.getCompoundTag("FoodCraved")));
        this.setElectricBoogaloo(n.getBoolean("Electric"));
        this.setIsWild(n.getBoolean("Wild"));
        this.facing = n.getInteger("Facing") & 3;
        this.riseCount = n.getInteger("RiseCount");
    }

    // ------------------------------------------------------------------------------------------- update (1.12 line by line)

    @Override
    public void onUpdate() {
        super.onUpdate();
        World w = this.worldObj;
        // wild eggs
        if (!w.isRemote && this.getIsWild()) {
            this.setHasHatched(true);
            this.setEatingCooldown(0);
            this.setAmountEaten(MAX_FOOD_NEEDED);
        }
        int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY), bz = MathHelper.floor_double(this.posZ);
        // STAGE 1
        if (!this.getHasHatched()) {
            if (!w.isRemote) {
                if (this.ticksExisted % 200 == 0 && w.getBlock(bx, by - 1, bz) == BLBlockRegistry.octineBlock) {
                    this.setHatchTick(this.getHatchTick() + 1); // whilst on an octine block
                }
                if (this.getHatchTick() >= 60) { // 10 minutes
                    w.setEntityState(this, EVENT_HATCH_PARTICLES);
                    this.setIsHungry(true);
                    this.setHasHatched(true);
                    if (this.getFoodCraved() == null) this.setFoodCraved(this.chooseNewFood());
                    w.playSoundAtEntity(this, "wodblbackport:chiromawHatchling.hatch", 1F, 1F);
                }
            } else {
                if (this.getHatchTick() >= 1) {
                    this.prevHatchAnimation = this.hatchAnimation;
                    this.hatchAnimation++;
                }
                if (this.getElectricBoogaloo()) this.spawnLightningArcs();
            }
        }
        // STAGE 2
        if (this.getHasHatched()) {
            this.prevFeederRotation = this.feederRotation;
            this.prevHeadPitch = this.headPitch;
            this.prevTransformTick = this.getTransformCount();
            if (w.isRemote) {
                if (!this.getIsTransforming()) this.checkFeeder();
                else if (this.getOwner() != null) this.lookAtFeeder(this.getOwner(), 30F);
                if (this.getRising() && this.getRiseCount() >= MAX_RISE) {
                    if (!this.getIsHungry() && this.headPitch < 40) this.headPitch += 8;
                    if (this.getIsHungry() && this.headPitch > 0) this.headPitch -= 8;
                }
                if (!this.getRising() && this.getRiseCount() < MAX_RISE) this.headPitch = this.getRiseCount();
                if (this.getElectricBoogaloo()) this.spawnLightningArcs();
                if (this.getIsChewing() && this.getTransformCount() < 60) this.spawnEatingParticles();
                if (!this.getIsHungry() && this.getRiseCount() >= MAX_RISE && !this.getIsChewing()) {
                    if (!this.flapArms && this.flapArmsCount <= 0 && this.rand.nextInt(200) == 0) {
                        this.flapArms = true;
                        this.flapArmsCount = 30;
                    }
                    if (this.blinkCount <= 0 && this.rand.nextInt(200) == 0) this.blinkCount = this.rand.nextBoolean() ? 10 : 5;
                }
                if (this.flapArmsCount >= 0) this.flapArmsCount--;
                if (this.flapArms && this.flapArmsCount <= 0) this.flapArms = false;
                if (this.blinkCount >= 0) this.blinkCount--;
            }
            this.prevRise = this.getRiseCount();
            if (!this.getRising() && this.getRiseCount() > MIN_RISE) this.setRiseCount(this.getRiseCount() - 4);
            else if (this.getRising() && this.getRiseCount() < MAX_RISE) this.setRiseCount(this.getRiseCount() + 4);

            if (!w.isRemote) {
                this.checkArea();
                if (!this.getIsHungry()) {
                    this.setEatingCooldown(this.getEatingCooldown() - 1);
                    if (this.getEatingCooldown() <= MAX_EATING_COOLDOWN && this.getEatingCooldown() > MAX_EATING_COOLDOWN - 60 && !this.getIsChewing()) this.setIsChewing(true);
                    if (this.getEatingCooldown() < MAX_EATING_COOLDOWN - 60 && this.getIsChewing()) this.setIsChewing(false);
                    if (this.getEatingCooldown() <= MIN_EATING_COOLDOWN && this.getAmountEaten() < MAX_FOOD_NEEDED) {
                        this.setIsHungry(true);
                        this.setFoodCraved(this.chooseNewFood());
                    }
                }
                if (this.getIsTransforming()) {
                    if (this.getTransformCount() == 1) w.playSoundAtEntity(this, "wodblbackport:chiromawHatchling.transform", 1F, 1F);
                    if (this.getTransformCount() <= 60) {
                        this.setTransformCount(this.getTransformCount() + 1);
                        w.setEntityState(this, EVENT_FLOAT_UP_PARTICLES);
                    }
                }
                if (!this.isDead && this.getRiseCount() >= MAX_RISE) {
                    if (this.getIsHungry() && this.ticksExisted % 20 == 0) {
                        w.playSoundAtEntity(this, "wodblbackport:chiromawHatchling.hungryLong", 1F, 1F + this.rand.nextFloat() * 0.125F - this.rand.nextFloat() * 0.125F);
                    }
                    if (this.getAmountEaten() >= MAX_FOOD_NEEDED && this.getEatingCooldown() <= 0) {
                        if (!this.getIsTransforming()) this.setIsTransforming(true);
                        if (!this.isDead && this.getTransformCount() >= 60) {
                            Entity spawn = this.getEntitySpawned();
                            if (spawn != null) {
                                w.setEntityState(this, EVENT_NEW_SPAWN);
                                w.playSoundAtEntity(this, "wodblbackport:chiromawMatriarch.barbFire", 1F, 1F + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8F);
                                w.spawnEntityInWorld(spawn);
                                cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Chiromaw hatchling at %d %d %d grew into %s", bx, by, bz, spawn.getCommandSenderName());
                                this.setDead();
                            }
                        }
                    }
                }
            }
        }
        this.rotationYaw = this.rotationYawHead = this.renderYawOffset = this.facing * 90.0F; // 1.12 facing.getHorizontalAngle
    }

    @Override
    protected String getLivingSound() { // living sound
        if (this.getIsHungry() && this.getRiseCount() < MAX_RISE) return "wodblbackport:chiromawHatchling.hungryShort";
        if (!this.getHasHatched()) return "wodblbackport:chiromawHatchling.insideEgg";
        return "wodblbackport:chiromawHatchling.living";
    }

    @Override
    protected String getHurtSound() { return null; }

    @Override
    protected String getDeathSound() { return null; }

    @SideOnly(Side.CLIENT)
    @Override
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        World w = this.worldObj;
        if (id == EVENT_HATCH_PARTICLES) {
            String p = "iconcrack_" + Item.getIdFromItem(wod.blbackport.content.ChiromawPets.chiromawEgg);
            for (int i = 0; i <= 100; ++i) {
                w.spawnParticle(p, this.posX + (this.rand.nextDouble() - 0.5D), this.posY + 0.2D + this.rand.nextDouble(), this.posZ + (this.rand.nextDouble() - 0.5D), 0, 0.1D, 0);
            }
        } else if (id == EVENT_FLOAT_UP_PARTICLES) { // 1.12 swirl around the rising chiromaw
            double a = this.ticksExisted * 0.4D;
            double r = 0.6D;
            double c = this.getElectricBoogaloo() ? 0.565D : 0.317D;
            w.spawnParticle("mobSpell", this.posX + Math.cos(a) * r, this.posY + 1.3D + this.rand.nextDouble() * 1.3D, this.posZ + Math.sin(a) * r,
                    this.getElectricBoogaloo() ? 0.420D : 0.227D, c, this.getElectricBoogaloo() ? 0.553D : 0.294D);
        } else if (id == EVENT_NEW_SPAWN) {
            for (int i = 0; i < 40; i++) {
                float dx = this.rand.nextFloat() - 0.5F, dy = this.rand.nextFloat() - 0.1F, dz = this.rand.nextFloat() - 0.5F;
                float mag = 0.08F + this.rand.nextFloat() * 0.07F;
                w.spawnParticle(this.getElectricBoogaloo() ? "fireworksSpark" : "largesmoke", this.posX, this.posY + 1.1D, this.posZ, dx * mag * 4, dy * mag * 4, dz * mag * 4);
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private void spawnEatingParticles() {
        ItemStack food = this.getFoodCraved();
        if (food == null) return;
        double angle = Math.toRadians(this.feederRotation + this.rotationYaw);
        String p = "iconcrack_" + Item.getIdFromItem(food.getItem()) + "_" + food.getItemDamage();
        this.worldObj.spawnParticle(p, this.posX - Math.sin(angle) * 0.35D + (this.rand.nextDouble() * 0.25D - 0.125D), this.posY + 0.75D,
                this.posZ + Math.cos(angle) * 0.35D + (this.rand.nextDouble() * 0.25D - 0.125D), 0, 0.05D, 0);
    }

    /** 1.12 lightning arcs: here blue sparks. */
    @SideOnly(Side.CLIENT)
    private void spawnLightningArcs() {
        if (this.rand.nextInt(2) != 0) return;
        this.worldObj.spawnParticle("reddust", this.posX + (this.rand.nextFloat() - 0.5F), this.posY + 0.5D + this.getTransformCount() * 0.02D + (this.rand.nextFloat() - 0.5F),
                this.posZ + (this.rand.nextFloat() - 0.5F), 0.3D - 1.0D, 0.5D, 1.0D); // reddust colour: r - 1 for 0
    }

    // ------------------------------------------------------------------------------------------- feeder

    private AxisAlignedBB proximityBox() {
        int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY), z = MathHelper.floor_double(this.posZ);
        return AxisAlignedBB.getBoundingBox(x - 5, y - 1, z - 5, x + 6, y + 2, z + 6);
    }

    @SideOnly(Side.CLIENT)
    private void checkFeeder() {
        Entity entity = null;
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.proximityBox())) {
            entity = (Entity) o;
            if (!this.isDead && this.getRiseCount() >= MAX_RISE) this.lookAtFeeder(entity, 30F);
        }
        if (entity == null && this.getRiseCount() > MIN_RISE) this.feederRotation = updateFeederRotation(this.feederRotation, 0F, 30F);
    }

    private void checkArea() {
        Entity entity = null;
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.proximityBox())) {
            entity = (Entity) o;
            if (entity.isSneaking()) return; // can sneak past
            if (!this.canEntityBeSeen(entity)) return; // check sight
            if (!this.getRising()) this.setRising(true);
        }
        if (entity == null && this.getRiseCount() > MIN_RISE && !this.getIsTransforming() && this.getRising()) this.setRising(false);
    }

    public void lookAtFeeder(Entity entity, float maxYawIncrease) {
        double dx = entity.posX - this.posX, dz = entity.posZ - this.posZ;
        float angle = (float) (Math.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
        this.feederRotation = updateFeederRotation(this.feederRotation, angle - this.rotationYaw, maxYawIncrease);
    }

    private static float updateFeederRotation(float angle, float target, float maxIncrease) {
        float f = MathHelper.wrapAngleTo180_float(target - angle); // wrapAngleTo180
        if (f > maxIncrease) f = maxIncrease;
        if (f < -maxIncrease) f = -maxIncrease;
        return angle + f;
    }

    @Override
    public boolean interact(EntityPlayer player) { // interact
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack != null && stack.getItem() == BLItemRegistry.net) return false; // ChiromawCapture
        player.swingItem(); // swingItem
        if (!this.getIsTransforming() && this.getHasHatched() && stack != null) {
            if (!this.foodEqual(stack, this.getFoodCraved())) {
                this.worldObj.playSoundAtEntity(this, "wodblbackport:chiromawHatchling.no", 1F, 1F);
                return false;
            }
            if (this.getIsHungry() && !this.worldObj.isRemote) {
                if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                this.setEatingCooldown(MAX_EATING_COOLDOWN);
                this.setAmountEaten(this.getAmountEaten() + 1);
                this.worldObj.playSoundAtEntity(this, "wodblbackport:chiromawHatchling.eat", 1F, 1F);
                this.setIsHungry(false);
                return true;
            }
        }
        return super.interact(player);
    }

    private boolean foodEqual(ItemStack stack, ItemStack craved) {
        return craved != null && stack.getItem() == craved.getItem() && stack.getItemDamage() == craved.getItemDamage();
    }

    /** 1.12 loot table chiromaw_hatchling with 1.7.10 items, equal weights. */
    public ItemStack chooseNewFood() {
        switch (this.rand.nextInt(10)) {
            case 0: return new ItemStack(WoDBetweenlandsBackport.anadiaMeatRaw);
            case 1: return new ItemStack(BLItemRegistry.siltCrabClaw);
            case 2: case 3: return ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.DRAGONFLY_WING, 1);
            case 4: return ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.LURKER_SKIN, 1);
            case 5: return new ItemStack(BLItemRegistry.fireFly);
            case 6: return new ItemStack(BLItemRegistry.frogLegsRaw);
            case 7: return new ItemStack(BLItemRegistry.gecko);
            case 8: return new ItemStack(wod.blbackport.content.BLFoods.mireSnailEgg);
            default: return new ItemStack(BLItemRegistry.snailFleshRaw);
        }
    }

    @Override
    public String getCommandSenderName() {
        if (!this.hasCustomNameTag() && this.getElectricBoogaloo()) return StatCollector.translateToLocal("entity.wodblbackport.chiromawHatchlingLightning.name");
        return super.getCommandSenderName();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg
        if (!this.worldObj.isRemote) this.setLocationAndAngles(this.posX, this.posY, this.posZ, 0F, 0F);
        return data;
    }

    @Override
    public void onStruckByLightning(EntityLightningBolt bolt) { // onStruckByLightning
        if (!this.getHasHatched() && this.getHatchTick() < 1) this.setElectricBoogaloo(true);
        else super.onStruckByLightning(bolt);
    }

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    @Override
    protected boolean isMovementBlocked() { return true; } // isMovementBlocked

    @Override
    public boolean canBePushed() { return true; } // canBePushed

    @Override
    public boolean canBeCollidedWith() { return !this.getIsTransforming() && !this.isDead; } // canBeCollidedWith

    /** The tame chiromaw of the owner, or a wild chiromaw. */
    private Entity getEntitySpawned() {
        EntityLiving entity;
        if (this.getIsWild()) {
            entity = new EntityChiromaw(this.worldObj);
        } else {
            EntityChiromawTame tame = new EntityChiromawTame(this.worldObj);
            tame.setOwnerId(this.getOwnerId());
            if (this.hasCustomNameTag()) tame.setCustomNameTag(this.getCustomNameTag()); // custom name
            if (this.getElectricBoogaloo()) tame.setElectricBoogaloo(true);
            entity = tame;
        }
        entity.setLocationAndAngles(this.posX, this.posY + 1F, this.posZ, this.feederRotation + this.rotationYaw, 0.0F);
        entity.rotationYawHead = entity.renderYawOffset = entity.rotationYaw;
        entity.setMoveForward(0.1F);
        return entity;
    }
}
