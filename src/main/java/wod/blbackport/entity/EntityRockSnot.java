package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import thebetweenlands.entities.mobs.EntityLurker;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityRockSnot: a shell on the floor of Deep Waters. When a living in the water comes within 4 blocks around
 * and 2 up (not a creative player, a sneaking one passes, must be visible) it opens and shoots up to 4 tendrils
 * (EntityRockSnotTendril) that grab the first creature they touch and pull it back; the creature is then held in the
 * shell (rides it) and bitten for 1 damage a second. 10 health, does not move, cannot be pushed, drowning-proof.
 * Placed from a Snot Pod (placed_by_player) it never targets players, it eats mobs instead: after 10 seconds the mob
 * is gone and half its experience is stored; at 10 stored experience it digests for 6 seconds and spits one Rock Snot
 * Pearl per 10 experience.
 * 1.7.10: the held creature rides the shell (mountEntity); players can get out by sneaking, as from any mount.
 * Loot (1.12 rock_snot.json): wild 1 Snot (+0..1 looting) and with 1/21 a Rock Snot Pearl (+0..2); placed: its Snot Pod.
 */
public class EntityRockSnot extends EntityCreature implements IEntityBL, ISpawnLogged {

    private static final int DW_TENDRILS = 16, DW_JAW = 17, DW_EATING = 18, DW_PEARL = 19, DW_HOLDING = 20;
    public static final int PEARL_CREATION_TIME = 120;
    private static final Method XP_POINTS = getExperiencePoints();

    public boolean placedByPlayer;
    public int spawnDelayCounter = 20;
    public int xpStored = 0;

    public EntityRockSnot(World world) {
        super(world);
        this.setSize(1.0F, 0.5F);
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, true));
        this.tasks.addTask(2, new AIShootTendril(this));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_TENDRILS, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_JAW, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_EATING, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_PEARL, Integer.valueOf(-1));
        this.dataWatcher.addObject(DW_HOLDING, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D); // knockbackResistance
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1.0D);
    }

    @Override
    protected String getHurtSound() {
        return WoDBetweenlandsBackport.MODID + ":crunch";
    }

    @Override
    protected String getDeathSound() {
        return WoDBetweenlandsBackport.MODID + ":crunch";
    }

    @Override
    public boolean getCanSpawnHere() {
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL && this.worldObj.getBlock(MathHelper.floor_double(this.posX),
                MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)).getMaterial() == net.minecraft.block.material.Material.water;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // 1.12 rock_snot.json
        if (this.placedByPlayer) {
            this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.snotPod), 0.0F);
            return;
        }
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.snot, 1 + Math.round(looting * this.rand.nextFloat())), 0.0F);
        if (this.rand.nextInt(21) == 0) {
            this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.rockSnotPearl, 1 + Math.round(looting * 2 * this.rand.nextFloat())), 0.0F);
        }
    }

    public int getTendrilCount() {
        return this.dataWatcher.getWatchableObjectInt(DW_TENDRILS);
    }

    public void setTendrilCount(int v) {
        this.dataWatcher.updateObject(DW_TENDRILS, Integer.valueOf(v));
    }

    public int getJawAngle() {
        return this.dataWatcher.getWatchableObjectInt(DW_JAW);
    }

    public void setJawAngle(int v) {
        this.dataWatcher.updateObject(DW_JAW, Integer.valueOf(v));
    }

    public int getEatingHeight() {
        return this.dataWatcher.getWatchableObjectInt(DW_EATING);
    }

    public void setEatingHeight(int v) {
        this.dataWatcher.updateObject(DW_EATING, Integer.valueOf(v));
    }

    public int getPearlTimer() {
        return this.dataWatcher.getWatchableObjectInt(DW_PEARL);
    }

    public void setPearlTimer(int v) {
        this.dataWatcher.updateObject(DW_PEARL, Integer.valueOf(v));
    }

    public boolean getCanShootTendril() {
        return this.getTendrilCount() < 4 && this.getPearlTimer() <= 0;
    }

    /**
     * 1.7.10: a creature under water riding an EntityLivingBase is dismounted every tick by vanilla
     * (EntityLivingBase.onEntityUpdate), so the catch cannot ride the shell as in 1.12. The tendril that brought it
     * stays in the shell (holding) and keeps it; this is that tendril (server).
     */
    public EntityRockSnotTendril holder;

    /** The creature held in the shell (server), or null. */
    public Entity getHeld() {
        if (this.holder == null) return null;
        if (this.holder.isDead || this.holder.riddenByEntity == null || this.holder.riddenByEntity.isDead) {
            if (this.holder.isDead) this.holder = null;
            return null;
        }
        return this.holder.riddenByEntity;
    }

    public boolean isBeingEaten() {
        if (this.worldObj.isRemote) return this.dataWatcher.getWatchableObjectByte(DW_HOLDING) != 0;
        return this.getHeld() != null;
    }

    @Override
    public void onLivingUpdate() {
        if (!this.worldObj.isRemote && this.spawnDelayCounter > 0) --this.spawnDelayCounter;
        super.onLivingUpdate();
    }

    @Override
    public void onUpdate() {
        if (this.worldObj.isRemote) {
            if (this.isBeingEaten() && this.getJawAngle() == 16 && this.worldObj.getTotalWorldTime() % 20L == 0L) this.spawnEatingParticles();
            if (this.getPearlTimer() == 1) this.spawnSpittingParticles();
            if (this.getPearlTimer() >= 30 && this.worldObj.getTotalWorldTime() % 10L == 0L) this.spawnMakingParticles();
        } else {
            Entity rider = this.getHeld();
            byte holding = (byte) (rider != null ? 1 : 0);
            if (this.dataWatcher.getWatchableObjectByte(DW_HOLDING) != holding) this.dataWatcher.updateObject(DW_HOLDING, Byte.valueOf(holding));
            if (this.getPearlTimer() < 0) {
                if (this.worldObj.getTotalWorldTime() % 5L == 0L) this.checkAreaHere();
                if (this.getAttackTarget() != null && rider == null && this.getJawAngle() < 80) {
                    this.setJawAngle(this.getJawAngle() + 8);
                    if (this.getEatingHeight() > 0) this.setEatingHeight(0);
                }
                // 1.12 closes the jaw on the catch only while it still has an attack target; the caught creature sits
                // in the shell, below the search box, the target gets cleared and the jaw stuck open: no bites (0.21)
                if (rider != null && this.getJawAngle() != 16) {
                    this.setJawAngle(this.getJawAngle() > 16 ? Math.max(16, this.getJawAngle() - 8) : 16);
                }
                if (this.getAttackTarget() == null && rider == null && this.getJawAngle() > 0 && this.getTendrilCount() <= 0) {
                    this.setJawAngle(this.getJawAngle() - 8);
                }
                if (rider != null && this.getJawAngle() == 16 && this.placedByPlayer && this.worldObj.getTotalWorldTime() % 20L == 0L) {
                    this.setEatingHeight(this.getEatingHeight() + 1);
                    this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":rockSnot.eat", 1.0F, 1.0F);
                    rider.attackEntityFrom(DamageSource.generic, 0.0F); // generic, for the hurt animation
                    if (this.getEatingHeight() == 10) {
                        int gained = rider instanceof EntityLivingBase ? Math.round(this.getXPEaten((EntityLivingBase) rider) * 0.5F) : 0;
                        this.xpStored += gained;
                        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Rock Snot at %d %d %d ate %s: +%d xp (half of its experience), stored %d, "
                                + "a pearl per 10", MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY),
                                MathHelper.floor_double(this.posZ), rider.getCommandSenderName(), gained, this.xpStored); // getCommandSenderName
                        rider.setDead();
                        if (this.xpStored >= 10) this.setPearlTimer(PEARL_CREATION_TIME);
                        this.setEatingHeight(0);
                        this.setJawAngle(0);
                    }
                }
                if (rider != null && this.getJawAngle() == 16 && !this.placedByPlayer && this.worldObj.getTotalWorldTime() % 20L == 0L) {
                    this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":rockSnot.eat", 1.0F, 1.0F);
                    rider.attackEntityFrom(DamageSource.causeMobDamage(this), (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue()); // causeMobDamage
                }
            } else {
                this.setPearlTimer(this.getPearlTimer() - 1);
                if (this.worldObj.getTotalWorldTime() % 20L == 0L && this.getPearlTimer() >= 30) {
                    this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":rockSnot.digest", 1.0F, 0.8F + this.rand.nextFloat() * 0.5F);
                }
                if (this.getPearlTimer() == 0) {
                    int pearls = this.xpStored / 10;
                    this.xpStored -= pearls * 10;
                    EntityItem item = new EntityItem(this.worldObj, this.posX, this.posY + 0.5D, this.posZ,
                            new ItemStack(WoDBetweenlandsBackport.rockSnotPearl, pearls));
                    item.motionX = item.motionZ = 0.0D;
                    item.motionY = 0.4D;
                    this.worldObj.spawnEntityInWorld(item);
                    this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":rockSnot.spit", 1.0F, 1.0F);
                }
            }
        }
        super.onUpdate();
    }

    public int getXPEaten(EntityLivingBase entity) {
        if (XP_POINTS == null || !(this.worldObj instanceof WorldServer)) return 0;
        try {
            return ((Integer) XP_POINTS.invoke(entity, FakePlayerFactory.getMinecraft((WorldServer) this.worldObj))).intValue();
        } catch (Exception e) {
            return 0;
        }
    }

    private static Method getExperiencePoints() {
        try {
            Method m = EntityLivingBase.class.getDeclaredMethod("func_70693_a", EntityPlayer.class); // getExperiencePoints
            m.setAccessible(true);
            return m;
        } catch (Exception e) {
            try {
                Method m = EntityLivingBase.class.getDeclaredMethod("getExperiencePoints", EntityPlayer.class);
                m.setAccessible(true);
                return m;
            } catch (Exception e2) {
                return null;
            }
        }
    }

    /** Not catchable: invisible or no-clip creatures (EvilCraft Vengeance Spirits fly through blocks), bosses, snots, Lurkers. */
    public static boolean isCatchable(EntityLivingBase e) {
        if (e instanceof EntityRockSnot || e instanceof EntityLurker || e instanceof IBossDisplayData) return false;
        if (e.isInvisible() || e.noClip) return false; // isInvisible, noClip
        return !e.getClass().getName().contains("VengeanceSpirit");
    }

    public boolean canTarget(EntityLivingBase e) {
        if (!isCatchable(e)) return false;
        if (e instanceof EntityPlayer && (this.placedByPlayer || ((EntityPlayer) e).capabilities.isCreativeMode)) return false;
        if (e instanceof EntityRockSnot || e instanceof EntityLurker || e instanceof IBossDisplayData) return false;
        return this.inWater; // inWater
    }

    protected AxisAlignedBB proximityBox() {
        int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY), z = MathHelper.floor_double(this.posZ);
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1).expand(4.0D, 2.0D, 4.0D).offset(0.0D, 2.0D + this.height, 0.0D);
    }

    public void checkAreaHere() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.proximityBox());
        for (Iterator<?> it = list.iterator(); it.hasNext(); ) {
            if (!this.canTarget((EntityLivingBase) it.next())) it.remove();
        }
        if (list.isEmpty()) {
            this.setAttackTarget(null);
            return;
        }
        EntityLivingBase target = (EntityLivingBase) list.get(0);
        if (target.isSneaking()) return; // sneaking
        if (!this.canEntityBeSeen(target)) return; // canEntityBeSeen
        if (this.getCanShootTendril()) this.setAttackTarget(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase e) { // setAttackTarget
        if (this.placedByPlayer && e instanceof EntityPlayer) return;
        super.setAttackTarget(e);
    }

    @Override
    public boolean canAttackClass(Class cls) { // canAttackClass
        if (cls == EntityPlayer.class && this.placedByPlayer) return false;
        return cls != EntityRockSnot.class && cls != EntityRockSnotTendril.class && cls != EntityLurker.class && super.canAttackClass(cls);
    }

    @Override
    public boolean attackEntityAsMob(Entity e) { // attackEntityAsMob
        return this.canEntityBeSeen(e) && super.attackEntityAsMob(e);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.drown) return false;
        if (source instanceof EntityDamageSource) {
            Entity src = source.getEntity(); // getEntity
            if (!(src instanceof EntityPlayer) && src != null && src == this.getHeld()) return false;
            if (src instanceof EntityPlayer && ((EntityPlayer) src).capabilities.isCreativeMode) this.setDead();
        }
        return super.attackEntityFrom(source, damage);
    }

    /** Where the held creature sits (1.12 updatePassenger): sinks in while eaten. Used by the holding tendril. */
    public void positionHeld(Entity e) {
        e.setPosition(this.posX, this.posY + this.height * 0.5F - e.height / 10.0F * this.getEatingHeight()
                + e.yOffset, this.posZ); // yOffset
    }

    @Override
    public double getMountedYOffset() { // getMountedYOffset
        return this.height * 0.5D;
    }

    @Override
    public void addVelocity(double x, double y, double z) { // addVelocity: never moved
        this.motionX = this.motionY = this.motionZ = 0.0D;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean canBePushed() { // canBePushed
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public float getEyeHeight() {
        return this.height;
    }

    @SideOnly(Side.CLIENT)
    private void spawnMakingParticles() {
        for (int i = 0; i < 5; ++i) {
            this.worldObj.spawnParticle("happyVillager", this.posX + (this.rand.nextDouble() - 0.5D),
                    this.posY + 0.5D + this.rand.nextDouble(), this.posZ + (this.rand.nextDouble() - 0.5D), 0, 0, 0);
        }
    }

    @SideOnly(Side.CLIENT)
    private void spawnEatingParticles() {
        String p = "iconcrack_" + Item.getIdFromItem(WoDBetweenlandsBackport.snot) + "_0"; // getIdFromItem
        for (int i = 0; i < 5; ++i) {
            this.worldObj.spawnParticle(p, this.posX + (this.rand.nextDouble() - 0.5D), this.posY + this.rand.nextDouble(),
                    this.posZ + (this.rand.nextDouble() - 0.5D), 0, 0.05D, 0);
        }
    }

    @SideOnly(Side.CLIENT)
    private void spawnSpittingParticles() {
        for (int c = 0; c < 5; ++c) {
            for (int m = 0; m < 5; ++m) {
                this.worldObj.spawnParticle(this.inWater ? "bubble" : "splash", this.posX, this.posY + c * 0.5D, this.posZ, 0.0D, 0.1D, 0.0D);
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("placed_by_player", this.placedByPlayer);
        nbt.setInteger("xpStored", this.xpStored);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
        this.placedByPlayer = nbt.getBoolean("placed_by_player");
        this.xpStored = nbt.getInteger("xpStored");
    }

    @Override
    protected boolean canDespawn() { // canDespawn: a placed one stays
        return !this.placedByPlayer && super.canDespawn();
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

    /** 1.12 EntityRockSnot.EntityAIShootTendril: a tendril toward the target, at most 4, one every 10 ticks. */
    static final class AIShootTendril extends EntityAIBase {
        private final EntityRockSnot snot;
        private EntityLivingBase target;

        AIShootTendril(EntityRockSnot snot) {
            this.snot = snot;
            this.setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() {
            this.target = this.snot.getAttackTarget();
            return this.target != null && !this.snot.isBeingEaten() && this.snot.getCanShootTendril() && this.snot.spawnDelayCounter == 0;
        }

        @Override
        public boolean continueExecuting() {
            return this.target != null && this.snot.recentlyHit <= 40 && this.snot.getCanShootTendril() // recentlyHit
                    && this.snot.spawnDelayCounter == 0 && !this.snot.isBeingEaten();
        }

        @Override
        public void updateTask() {
            if (this.target == null) return;
            double tx = this.target.posX - this.snot.posX;
            double ty = this.target.boundingBox.minY + this.target.height / 2.0F - (this.snot.posY + this.snot.height / 2.0F);
            double tz = this.target.posZ - this.snot.posZ;
            EntityRockSnotTendril grabber = new EntityRockSnotTendril(this.snot);
            grabber.setLocationAndAngles(this.snot.posX, this.snot.posY + this.snot.height * 0.5D, this.snot.posZ, 0, 0); // setLocationAndAngles
            grabber.moveToTarget(tx, ty, tz, 0.3F);
            grabber.setExtending(true);
            this.snot.worldObj.spawnEntityInWorld(grabber);
            this.snot.worldObj.playSoundAtEntity(this.snot, WoDBetweenlandsBackport.MODID + ":rockSnot.attack", 1.0F, 1.0F);
            this.snot.setTendrilCount(this.snot.getTendrilCount() + 1);
            this.snot.spawnDelayCounter = 10;
        }

        @Override
        public void resetTask() {
            this.target = null;
        }
    }
}
