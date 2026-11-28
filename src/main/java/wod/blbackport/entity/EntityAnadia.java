package wod.blbackport.entity;

import java.util.List;
import java.util.Random;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.EntityLurker;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.world.biomes.BiomeCoarseIslands;
import thebetweenlands.world.biomes.BiomeDeepWaters;
import thebetweenlands.world.biomes.BiomePatchyIslands;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityAnadia without the 1.12 fishing (BL fishing rod, hook stamina mini game, treasure fish, nets, crab pots
 * and the trimming table are not in this mod): a fish of random head, body and tail (3 types each, they set speed and
 * health), size 0.125..1 in 1/16 steps, colour by biome (Deep Waters silver, Patchy Islands green, Coarse Islands
 * purple, else base). Swims with the 1.12 move helper (turn toward the target, speed eased in, side wiggle), sinks
 * slowly when idle, flops and suffocates on land, flees from Lurkers.
 * 1.7.10 pathfinding cannot swim, so wandering and fleeing pick a water spot and steer straight to it.
 * Loot as 1.12 anadia.json: 1 raw Anadia meat when killed by a player, cooked if it burned.
 */
public class EntityAnadia extends EntityCreature implements IEntityBL, IAnimals, ISpawnLogged {

    public enum HeadPart {
        HEAD_1(0.125F, 1, 1, 1), HEAD_2(0.25F, 2, 2, 2), HEAD_3(0.5F, 3, 3, 3), UNKNOWN(0.25F, 1, 1, 1);
        final float speed, health, strength, stamina;

        HeadPart(float speed, float health, float strength, float stamina) {
            this.speed = speed;
            this.health = health;
            this.strength = strength;
            this.stamina = stamina;
        }

        static HeadPart get(int id) {
            return id >= 0 && id < values().length ? values()[id] : UNKNOWN;
        }
    }

    public enum BodyPart {
        BODY_1(0.125F, 1, 1, 1), BODY_2(0.25F, 2, 2, 2), BODY_3(0.5F, 3, 3, 3), UNKNOWN(0.25F, 1, 1, 1);
        final float speed, health, strength, stamina;

        BodyPart(float speed, float health, float strength, float stamina) {
            this.speed = speed;
            this.health = health;
            this.strength = strength;
            this.stamina = stamina;
        }

        static BodyPart get(int id) {
            return id >= 0 && id < values().length ? values()[id] : UNKNOWN;
        }
    }

    public enum TailPart {
        TAIL_1(0.125F, 1, 1, 1), TAIL_2(0.25F, 2, 2, 2), TAIL_3(0.5F, 3, 3, 3), UNKNOWN(0.25F, 1, 1, 1);
        final float speed, health, strength, stamina;

        TailPart(float speed, float health, float strength, float stamina) {
            this.speed = speed;
            this.health = health;
            this.strength = strength;
            this.stamina = stamina;
        }

        static TailPart get(int id) {
            return id >= 0 && id < values().length ? values()[id] : UNKNOWN;
        }
    }

    /** 1.12 EnumAnadiaColor; the renderer picks the texture by ordinal (smoked, rotten, base, silver, purple, green). */
    public enum Colour {
        SMOKED, ROTTEN, BASE, SILVER, PURPLE, GREEN, UNKNOWN;

        static Colour get(int id) {
            return id >= 0 && id < values().length ? values()[id] : UNKNOWN;
        }
    }

    private static final int DW_SIZE = 16, DW_HEAD = 17, DW_BODY = 18, DW_TAIL = 19, DW_COLOUR = 20;

    private final wod.blbackport.entity.ai.SwimMoveHelper swim = new wod.blbackport.entity.ai.SwimMoveHelper(this) {
        @Override
        protected double wiggleAmplitude() { // 1.12 AnadiaMoveHelper
            return EntityAnadia.this.getFishSize() * 0.05D;
        }

        @Override
        protected double wiggleAngle() {
            return EntityAnadia.this.rotationYaw * EntityAnadia.this.getFishSize() * 0.01F;
        }
    };

    public EntityAnadia(World world) {
        super(world);
        this.setSize(0.8F, 0.8F);
        this.experienceValue = 3; // experienceValue
        this.tasks.addTask(1, new AIFleeLurker(this));
        this.tasks.addTask(3, new wod.blbackport.entity.ai.SwimMoveHelper.AIWander(this, this.swim, 0.5D, 20));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(9, new EntityAILookIdle(this));
    }

    @Override
    public boolean isAIEnabled() { // isAIEnabled
        return true;
    }

    @Override
    protected void entityInit() { // entityInit
        super.entityInit();
        this.dataWatcher.addObject(DW_SIZE, Float.valueOf(0.5F));
        this.dataWatcher.addObject(DW_HEAD, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_BODY, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_TAIL, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_COLOUR, Byte.valueOf((byte) Colour.BASE.ordinal()));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(12.0D); // followRange
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg (1.12 onInitialSpawn)
        if (!this.worldObj.isRemote) this.randomizeAnadiaProperties();
        return super.onSpawnWithEgg(data);
    }

    public void randomizeAnadiaProperties() {
        Random r = this.rand;
        this.setHeadType(HeadPart.values()[r.nextInt(3)]);
        this.setBodyType(BodyPart.values()[r.nextInt(3)]);
        this.setTailType(TailPart.values()[r.nextInt(3)]);
        this.setFishSize(Math.round(Math.max(0.125F, r.nextFloat()) * 16.0F) / 16.0F);
        BiomeGenBase biome = this.worldObj.getBiomeGenForCoords(MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posZ));
        if (biome instanceof BiomeDeepWaters) this.setFishColour(Colour.SILVER);
        else if (biome instanceof BiomePatchyIslands) this.setFishColour(Colour.GREEN);
        else if (biome instanceof BiomeCoarseIslands) this.setFishColour(Colour.PURPLE);
        else this.setFishColour(Colour.BASE);
    }

    public float getFishSize() {
        return this.dataWatcher.getWatchableObjectFloat(DW_SIZE);
    }

    public void setFishSize(float size) {
        this.dataWatcher.updateObject(DW_SIZE, Float.valueOf(size));
        this.setSize(size, size * 0.75F);
        this.setPosition(this.posX, this.posY, this.posZ);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.2D + this.getSpeedMods());
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5.0D + this.getHealthMods());
        this.setHealth(this.getMaxHealth()); // setHealth(getMaxHealth)
    }

    public HeadPart getHeadType() {
        return HeadPart.get(this.dataWatcher.getWatchableObjectByte(DW_HEAD));
    }

    public void setHeadType(HeadPart t) {
        this.dataWatcher.updateObject(DW_HEAD, Byte.valueOf((byte) t.ordinal()));
    }

    public BodyPart getBodyType() {
        return BodyPart.get(this.dataWatcher.getWatchableObjectByte(DW_BODY));
    }

    public void setBodyType(BodyPart t) {
        this.dataWatcher.updateObject(DW_BODY, Byte.valueOf((byte) t.ordinal()));
    }

    public TailPart getTailType() {
        return TailPart.get(this.dataWatcher.getWatchableObjectByte(DW_TAIL));
    }

    public void setTailType(TailPart t) {
        this.dataWatcher.updateObject(DW_TAIL, Byte.valueOf((byte) t.ordinal()));
    }

    public Colour getFishColour() {
        return Colour.get(this.dataWatcher.getWatchableObjectByte(DW_COLOUR));
    }

    public void setFishColour(Colour c) {
        this.dataWatcher.updateObject(DW_COLOUR, Byte.valueOf((byte) c.ordinal()));
    }

    /** 1.12 formulas, operator precedence kept as in 1.12. */
    public float getSpeedMods() {
        return Math.round(this.getFishSize() * 0.5F * this.getHeadType().speed + this.getBodyType().speed + this.getTailType().speed * 16.0F) / 16.0F;
    }

    public float getHealthMods() {
        return Math.round(this.getFishSize() * this.getHeadType().health + this.getBodyType().health + this.getTailType().health * 2.0F) / 2.0F;
    }

    @Override
    public String getCommandSenderName() { // getCommandSenderName: 1.12 "<body> <tail> <head>"
        if (this.hasCustomNameTag()) return this.getCustomNameTag(); // custom name
        String p = "entity." + WoDBetweenlandsBackport.MODID + ".anadia.";
        return StatCollector.translateToLocal(p + "body" + this.getBodyType().ordinal()) + " "
                + StatCollector.translateToLocal(p + "tail" + this.getTailType().ordinal()) + " "
                + StatCollector.translateToLocal(p + "head" + this.getHeadType().ordinal());
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setByte("headType", (byte) this.getHeadType().ordinal());
        nbt.setByte("bodyType", (byte) this.getBodyType().ordinal());
        nbt.setByte("tailType", (byte) this.getTailType().ordinal());
        nbt.setFloat("fishSize", this.getFishSize());
        nbt.setByte("fishColour", (byte) this.getFishColour().ordinal());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        this.setHeadType(HeadPart.get(nbt.getByte("headType")));
        this.setBodyType(BodyPart.get(nbt.getByte("bodyType")));
        this.setTailType(TailPart.get(nbt.getByte("tailType")));
        this.setFishSize(nbt.hasKey("fishSize") ? nbt.getFloat("fishSize") : 0.5F);
        this.setFishColour(Colour.get(nbt.getByte("fishColour")));
    }

    @Override
    protected String getHurtSound() {
        return WoDBetweenlandsBackport.MODID + ":fish.hurt";
    }

    @Override
    protected String getDeathSound() {
        return WoDBetweenlandsBackport.MODID + ":fish.death";
    }

    @Override
    protected String getSwimSound() { // getSwimSound; 1.12 ENTITY_HOSTILE_SWIM
        return "game.hostile.swim";
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // 1.12 anadia.json: only killed by a player
        if (!recentlyHit) return;
        this.entityDropItem(new ItemStack(this.isBurning() ? WoDBetweenlandsBackport.anadiaMeatCooked : WoDBetweenlandsBackport.anadiaMeatRaw), 0.0F); // isBurning
    }

    @Override
    public boolean getCanSpawnHere() { // getCanSpawnHere
        int y = MathHelper.floor_double(this.posY);
        return this.worldObj.getBlock(MathHelper.floor_double(this.posX), y, MathHelper.floor_double(this.posZ)) == BLBlockRegistry.swampWater
                && y <= 120;
    }

    @Override
    public boolean canBreatheUnderwater() { // canBreatheUnderwater
        return true;
    }

    @Override
    public boolean isPushedByWater() { // isPushedByWater
        return false;
    }

    @Override
    protected void updateAITasks() { // updateAITasks: the vanilla move helper is private in 1.7.10, ours runs after it
        super.updateAITasks();
        this.swim.update();
    }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        if (this.worldObj.isRemote && this.worldObj.getTotalWorldTime() % 5L + this.worldObj.rand.nextInt(5) == 0L && this.isInWater()) {
            for (int i = 0; i < 2; ++i) {
                double a = Math.toRadians(this.rotationYaw);
                double ox = -Math.sin(a) * this.width * 0.5D, oz = Math.cos(a) * this.width * 0.5D;
                this.worldObj.spawnParticle("bubble", this.posX + ox, this.posY + this.height * 0.5D
                        + this.rand.nextDouble() * 0.5D, this.posZ + oz, 0.0D, 0.4D, 0.0D);
            }
        }
        if (this.isInWater()) {
            this.setAir(300); // setAir
        } else if (this.onGround) { // onGround: flop
            this.motionY += 0.5D;
            this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.4F;
            this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.4F;
            this.rotationYaw = this.rand.nextFloat() * 360.0F;
            this.onGround = false;
            this.isAirBorne = true; // isAirBorne
            if (this.worldObj.getTotalWorldTime() % 5L == 0L) this.playSound("random.splash", 0.3F, 1.6F); // 1.12 FISH_FLOP (guardian flop, not in 1.7.10)
            if (!this.worldObj.isRemote) this.damageEntity(DamageSource.drown, 0.5F); // damageEntity, drown
        }
        super.onLivingUpdate();
    }

    @Override
    public void onUpdate() {
        if (this.worldObj.isRemote) this.setSize(this.getFishSize(), this.getFishSize() * 0.75F);
        super.onUpdate();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // moveEntityWithHeading, 1.12 travel
        if (!this.worldObj.isRemote && this.isInWater()) {
            this.moveFlying(strafe, forward, 0.1F); // moveFlying
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.75D;
            this.motionY *= 0.75D;
            this.motionZ *= 0.75D;
            this.motionY -= 0.003D; // 1.12: no attack target
            // limb swing as EntityLivingBase does, for the tail animation
            this.prevLimbSwingAmount = this.limbSwingAmount; // prevLimbSwingAmount = limbSwingAmount
            double dx = this.posX - this.prevPosX, dz = this.posZ - this.prevPosZ;
            float f = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
            if (f > 1.0F) f = 1.0F;
            this.limbSwingAmount += (f - this.limbSwingAmount) * 0.4F;
            this.limbSwing += this.limbSwingAmount; // limbSwing
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public String pageName() {
        return null;
    }

    // natural spawn log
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

    /** 1.12 EntityAIAvoidEntity(Lurker, 8 blocks, speed 4 / 8 when close): swims to water away from the nearest Lurker. */
    static final class AIFleeLurker extends EntityAIBase {
        private final EntityAnadia fish;

        AIFleeLurker(EntityAnadia fish) {
            this.fish = fish;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.fish.isInWater()) return false;
            List<?> list = this.fish.worldObj.getEntitiesWithinAABB(EntityLurker.class, this.fish.boundingBox.copy().expand(8.0D, 3.0D, 8.0D));
            EntityLivingBase lurker = null;
            double best = Double.MAX_VALUE;
            for (Object o : list) {
                EntityLivingBase e = (EntityLivingBase) o;
                double d = this.fish.getDistanceSqToEntity(e);
                if (d < best && d < 64.0D) {
                    best = d;
                    lurker = e;
                }
            }
            if (lurker == null) return false;
            double dx = this.fish.posX - lurker.posX, dz = this.fish.posZ - lurker.posZ;
            double len = Math.max(0.01D, Math.sqrt(dx * dx + dz * dz));
            for (int i = 0; i < 6; i++) {
                double dist = 8.0D - i;
                int x = MathHelper.floor_double(this.fish.posX + dx / len * dist);
                int y = MathHelper.floor_double(this.fish.posY);
                int z = MathHelper.floor_double(this.fish.posZ + dz / len * dist);
                if (wod.blbackport.entity.ai.SwimMoveHelper.isSwimmable(this.fish.worldObj, x, y, z)) {
                    this.fish.swim.moveTo(x + 0.5D, y + 0.5D, z + 0.5D, best < 49.0D ? 8.0D : 4.0D);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return this.fish.swim.isActive();
        }
    }
}
