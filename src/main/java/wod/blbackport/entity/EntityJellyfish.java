package wod.blbackport.entity;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.SwimMoveHelper;

/**
 * 1.12 EntityJellyfish: drifting glowing jellyfish of Deep Waters. Random size 0.5..1.25, length 0.5..1, one of 5
 * colours. Stings every creature that is not a Betweenlands one and touches it (box + 0.25) for 2 damage, each of them
 * at most every 10 of its ticks; jellyfish do not hurt each other. Wanders (chance 1/20, speed 0.5), sinks slowly, its
 * tentacles trail behind (client orientation point that follows at 0.5 blocks). 5 health, suffocates on land.
 * 1.7.10: swims with SwimMoveHelper (the 1.12 JellyfishMoveHelper turns up to 180 degrees a tick and moves up/down
 * twice as hard; the wiggle of the fish helpers is not in it).
 * Loot (1.12 jellyfish.json): killed by a player, 1 Glowing Goop (+0..1 looting).
 */
public class EntityJellyfish extends EntityCreature implements IEntityBL, IMob, IEntityAdditionalSpawnData, ISpawnLogged, SwimMoveHelper.Swimmer {

    private static final int DW_COLOUR = 16, DW_SIZE = 17;

    protected Vec3 prevOrientationPos = Vec3.createVectorHelper(0, 0, 0), orientationPos = Vec3.createVectorHelper(0, 0, 0);
    protected float lengthScale = 1.0F;

    protected final SwimMoveHelper swim = new SwimMoveHelper(this) {
        @Override
        protected double wiggleAmplitude() { // JellyfishMoveHelper has no side wiggle
            return 0.0D;
        }
    };

    public EntityJellyfish(World world) {
        super(world);
        this.setSize(0.8F, 0.8F);
        this.initAI();
    }

    protected void initAI() {
        this.tasks.addTask(1, new SwimMoveHelper.AIWander(this, this.swim, 0.5D, 20));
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
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_SIZE, Float.valueOf(0.5F));
        this.dataWatcher.addObject(DW_COLOUR, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.2D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(12.0D);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg
        if (!this.worldObj.isRemote) {
            this.setJellyfishSize(0.5F + this.rand.nextFloat() * 0.75F);
            this.lengthScale = 0.5F + this.rand.nextFloat() * 0.5F;
            this.setJellyfishColour((byte) this.rand.nextInt(5));
        }
        return super.onSpawnWithEgg(data);
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.5F;
    }

    public float getJellyfishSize() {
        return this.dataWatcher.getWatchableObjectFloat(DW_SIZE);
    }

    private void setJellyfishSize(float size) {
        this.dataWatcher.updateObject(DW_SIZE, Float.valueOf(size));
        this.setSize(size * 0.5F, size);
        this.setPosition(this.posX, this.posY, this.posZ);
    }

    public float getJellyfishLength() {
        return this.lengthScale;
    }

    public byte getJellyfishColour() {
        return this.dataWatcher.getWatchableObjectByte(DW_COLOUR);
    }

    public void setJellyfishColour(byte c) {
        this.dataWatcher.updateObject(DW_COLOUR, Byte.valueOf(c));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setFloat("jellyfishSize", this.getJellyfishSize());
        nbt.setFloat("jellyfishLength", this.lengthScale);
        nbt.setByte("jellyfishColour", this.getJellyfishColour());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        if (nbt.hasKey("jellyfishSize")) this.setJellyfishSize(nbt.getFloat("jellyfishSize"));
        if (nbt.hasKey("jellyfishLength")) this.lengthScale = nbt.getFloat("jellyfishLength");
        this.setJellyfishColour(nbt.getByte("jellyfishColour"));
    }

    @Override
    protected String getHurtSound() {
        return WoDBetweenlandsBackport.MODID + ":jellyfish.hurt";
    }

    @Override
    protected String getDeathSound() {
        return WoDBetweenlandsBackport.MODID + ":jellyfish.death";
    }

    @Override
    protected String getSwimSound() {
        return WoDBetweenlandsBackport.MODID + ":jellyfish.swim";
    }

    @Override
    protected float getSoundVolume() {
        return 0.35F;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // 1.12 jellyfish.json
        if (recentlyHit) {
            this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.glowingGoop, 1 + Math.round(looting * this.rand.nextFloat())), 0.0F);
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL && this.worldObj.getBlock(MathHelper.floor_double(this.posX),
                MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)) == BLBlockRegistry.swampWater;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        if (this.inWater) {
            this.setAir(300);
        } else if (this.onGround && this.worldObj.getTotalWorldTime() % 20L == 0L && !this.worldObj.isRemote) {
            this.damageEntity(DamageSource.drown, 0.5F);
        }
        this.prevRotationPitch = this.rotationPitch;
        float h = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
        if (this.motionX != 0 && this.motionZ != 0) {
            this.rotationPitch += (-((float) Math.atan2(h, this.motionY)) * 57.295776F - this.rotationPitch) * 0.1F;
        }
        super.onLivingUpdate();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote) {
            this.updateOrientationPos();
        } else if (this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL) {
            List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.boundingBox.copy().expand(0.25D, 0.25D, 0.25D));
            for (Object o : list) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (e instanceof IEntityBL || e == this) continue;
                if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage) continue; // disableDamage
                if (e.ticksExisted % 10 == 0) {
                    e.attackEntityFrom(DamageSource.causeMobDamage(this), (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
                }
            }
        }
    }

    @Override
    public boolean canBePushed() { // canBePushed
        return false;
    }

    @Override
    protected void collideWithEntity(net.minecraft.entity.Entity e) { // collideWithEntity: nothing
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source instanceof EntityDamageSource && source.getEntity() instanceof EntityJellyfish) return false;
        return super.attackEntityFrom(source, amount);
    }

    protected void updateOrientationPos() {
        Vec3 pos = Vec3.createVectorHelper(this.posX, this.posY, this.posZ); // 1.12 getPositionVector
        this.prevOrientationPos = this.orientationPos;
        this.orientationPos = this.orientationPos.addVector(0, -0.01D, 0); // addVector
        if (this.orientationPos.distanceTo(pos) > 0.5D) { // distanceTo
            Vec3 dir = pos.subtract(this.orientationPos).normalize(); // pos - orientation (subtract is reversed in 1.7.10), normalize
            this.orientationPos = pos.addVector(dir.xCoord * 0.5D, dir.yCoord * 0.5D, dir.zCoord * 0.5D);
        }
    }

    public Vec3 getOrientationPos(float partialTicks) {
        return Vec3.createVectorHelper(this.prevOrientationPos.xCoord + (this.orientationPos.xCoord - this.prevOrientationPos.xCoord) * partialTicks,
                this.prevOrientationPos.yCoord + (this.orientationPos.yCoord - this.prevOrientationPos.yCoord) * partialTicks,
                this.prevOrientationPos.zCoord + (this.orientationPos.zCoord - this.prevOrientationPos.zCoord) * partialTicks);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        this.swim.update();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // 1.12 travel: moveRelative 0.075
        if (!this.worldObj.isRemote && this.isInWater()) {
            this.moveFlying(strafe, forward, 0.075F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.75D;
            this.motionY *= 0.75D;
            this.motionZ *= 0.75D;
            if (this.getAttackTarget() == null) this.motionY -= 0.003D;
            this.prevLimbSwingAmount = this.limbSwingAmount;
            double dx = this.posX - this.prevPosX, dz = this.posZ - this.prevPosZ;
            float f = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
            if (f > 1.0F) f = 1.0F;
            this.limbSwingAmount += (f - this.limbSwingAmount) * 0.4F;
            this.limbSwing += this.limbSwingAmount;
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeFloat(this.lengthScale);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        this.lengthScale = buf.readFloat();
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
