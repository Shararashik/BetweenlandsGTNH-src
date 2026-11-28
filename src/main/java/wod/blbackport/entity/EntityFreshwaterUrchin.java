package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.particle.EntityUrchinSpikeFX;

/**
 * 1.12 EntityFreshwaterUrchin: slow bottom crawler of Deep Waters. Avoids players (10 blocks) and wanders (chance
 * 1/40) on the water floor. Every 80 ticks its spikes are grown; when a living (not an urchin, not an Anadia, not a
 * creative player, a sneaking one passes) comes within 2 blocks around and 1 up and can be seen, it shoots: a spike
 * box grows to that size in 10 ticks, the first creature inside without hurt cooldown takes 2 damage. Hitting it bare
 * handed also stings for 2. Drowning-proof, 3 health, sinks in water, falls straight out of it.
 * 1.7.10 pathfinding cannot walk under water, so its AI steers the vanilla move helper straight to a floor spot.
 * Loot (1.12 freshwater_urchin.json): killed by a player, 1-2 rolls of 1-2 Urchin Spikes (+0..1 looting).
 */
public class EntityFreshwaterUrchin extends EntityCreature implements IEntityBL, ISpawnLogged {

    private static final int DW_SPIKE_COOLDOWN = 16, DW_SPIKE_BOX = 17;
    public static final byte EVENT_ATTACK = 66;
    public static final int MAX_SPIKE_TIMER = 10;

    private boolean shootSpikes;
    public final DamageSource urchinSpikesDamageSource = new EntityDamageSource("bl.urchin_spikes", this);

    public EntityFreshwaterUrchin(World world) {
        super(world);
        this.setSize(0.6875F, 0.4375F);
        this.stepHeight = 1.0F;
        this.tasks.addTask(0, new AIFloorMove(this, true, 10.0F, 1.0D, 0));
        this.tasks.addTask(1, new AIFloorMove(this, false, 0.0F, 1.0D, 40));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_SPIKE_COOLDOWN, Integer.valueOf(80));
        this.dataWatcher.addObject(DW_SPIKE_BOX, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(3.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.05D);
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
                MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ)) == BLBlockRegistry.swampWater;
    }

    public int getSpikeGrowTimer() {
        return this.dataWatcher.getWatchableObjectInt(DW_SPIKE_COOLDOWN);
    }

    public void setSpikeGrowTimer(int v) {
        this.dataWatcher.updateObject(DW_SPIKE_COOLDOWN, Integer.valueOf(v));
    }

    public int getSpikeBoxTimer() {
        return this.dataWatcher.getWatchableObjectInt(DW_SPIKE_BOX);
    }

    public void setSpikeBoxTimer(int v) {
        this.dataWatcher.updateObject(DW_SPIKE_BOX, Integer.valueOf(v));
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems
        if (!recentlyHit) return;
        int rolls = 1 + this.rand.nextInt(2);
        for (int i = 0; i < rolls; i++) {
            int n = 1 + this.rand.nextInt(2) + Math.round(looting * this.rand.nextFloat());
            this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.urchinSpike, n), 0.0F);
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote) {
            this.checkAOEDamage();
            if (this.getSpikeGrowTimer() < 80) this.setSpikeGrowTimer(this.getSpikeGrowTimer() + 1);
            if (this.getSpikeGrowTimer() >= 80 && this.worldObj.getTotalWorldTime() % 5L == 0L) this.checkAreaHere();
            if (this.shootSpikes) {
                if (this.getSpikeBoxTimer() < MAX_SPIKE_TIMER) this.setSpikeBoxTimer(this.getSpikeBoxTimer() + 1);
                if (this.getSpikeBoxTimer() >= MAX_SPIKE_TIMER) {
                    this.shootSpikes = false;
                    this.setSpikeBoxTimer(0);
                }
            }
        }
    }

    private static boolean isCreative(EntityLivingBase e) {
        return e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isCreativeMode;
    }

    private void checkAOEDamage() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.spikesBox());
        for (Iterator<?> it = list.iterator(); it.hasNext(); ) {
            EntityLivingBase e = (EntityLivingBase) it.next();
            if (e instanceof EntityFreshwaterUrchin || isCreative(e)) it.remove();
        }
        if (list.isEmpty()) return;
        EntityLivingBase target = (EntityLivingBase) list.get(0);
        if (target.hurtResistantTime <= 0) { // hurtResistantTime
            target.attackEntityFrom(this.urchinSpikesDamageSource, 2.0F);
            this.shootSpikes = false;
            this.setSpikeBoxTimer(0);
        }
    }

    public void checkAreaHere() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL || !this.isInWater()) return;
        List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.proximityBox());
        for (Iterator<?> it = list.iterator(); it.hasNext(); ) {
            EntityLivingBase e = (EntityLivingBase) it.next();
            if (e instanceof EntityFreshwaterUrchin || e instanceof EntityAnadia || isCreative(e)) it.remove();
        }
        if (list.isEmpty()) return;
        EntityLivingBase target = (EntityLivingBase) list.get(0);
        if (target.isSneaking()) return; // isSneaking: can sneak past
        if (!this.canEntityBeSeen(target)) return; // canEntityBeSeen
        this.shootSpikes();
    }

    private void shootSpikes() {
        this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":urchin.shoot", 1.0F,
                1.5F + (this.worldObj.rand.nextFloat() - this.worldObj.rand.nextFloat()) * 0.5F);
        this.setSpikeGrowTimer(0);
        this.shootSpikes = true;
        this.worldObj.setEntityState(this, EVENT_ATTACK);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_ATTACK) {
            Random rnd = this.worldObj.rand;
            for (int i = 0; i < 64; ++i) {
                double vx = rnd.nextFloat() * 4.0F - 2.0F, vy = rnd.nextFloat() * 4.0F - 2.0F, vz = rnd.nextFloat() * 4.0F - 2.0F;
                double len = Math.max(1.0E-4D, Math.sqrt(vx * vx + vy * vy + vz * vz));
                vx /= len;
                vy /= len;
                vz /= len;
                Minecraft.getMinecraft().effectRenderer.addEffect(new EntityUrchinSpikeFX(this.worldObj, this.posX,
                        this.posY - 0.25D, this.posZ, vx * 0.175D, vy * 0.15D + 0.35D, vz * 0.175D, 0.2F, rnd.nextLong()));
            }
        }
    }

    @Override
    public boolean canAttackClass(Class cls) { // canAttackClass
        return cls != EntityFreshwaterUrchin.class;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.drown) return false; // drown
        Entity attacker = source.getSourceOfDamage(); // getSourceOfDamage (direct)
        if (attacker instanceof EntityLivingBase && !(attacker instanceof EntityFreshwaterUrchin) && attacker.hurtResistantTime <= 0
                && ((EntityLivingBase) attacker).getHeldItem() == null) { // getHeldItem: bare handed
            attacker.attackEntityFrom(this.urchinSpikesDamageSource, 2.0F);
        }
        return super.attackEntityFrom(source, damage);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) { // moveEntityWithHeading, 1.12 travel
        if (!this.worldObj.isRemote) {
            if (this.isInWater()) {
                this.moveFlying(strafe, forward, 0.1F);
                this.moveEntity(this.motionX, this.motionY, this.motionZ);
                this.motionX *= 0.75D;
                this.motionY *= 0.75D;
                this.motionZ *= 0.75D;
                this.motionY -= 0.006D;
            } else {
                this.moveEntity(this.motionX, this.motionY, this.motionZ);
                this.motionX = 0.0D;
                this.motionY = -0.2D;
                this.motionZ = 0.0D;
            }
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public float getEyeHeight() { // getEyeHeight
        return this.height;
    }

    @Override
    public boolean canBreatheUnderwater() { // canBreatheUnderwater
        return true;
    }

    public AxisAlignedBB proximityBox() {
        return AxisAlignedBB.getBoundingBox(this.posX - 0.5D, this.posY, this.posZ - 0.5D, this.posX + 0.5D,
                this.posY + 1.0D, this.posZ + 0.5D).expand(2.0D, 1.0D, 2.0D).offset(0.0D, 1.0D + this.height, 0.0D);
    }

    public AxisAlignedBB spikesBox() {
        float t = this.getSpikeBoxTimer() / (float) MAX_SPIKE_TIMER;
        float x = 2.0F * t, y = 1.0F * t;
        return AxisAlignedBB.getBoundingBox(this.posX - 0.5D, this.posY, this.posZ - 0.5D, this.posX + 0.5D,
                this.posY + 0.5D, this.posZ + 0.5D).expand(x, y, x).offset(0.0D, y, 0.0D);
    }

    @Override
    public String pageName() {
        return null;
    }

    private boolean loadedFromDisk, fromEgg, spawnLogged;

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.loadedFromDisk = true;
    }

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

    /**
     * 1.12 EntityAIAvoidEntity(player, 10, 1.0, 1.0) / EntityAIWander(1.0, chance 40) for a bottom crawler: picks a water
     * spot with a solid floor (away from the nearest player when fleeing) and walks there with the vanilla move helper.
     */
    static final class AIFloorMove extends EntityAIBase {
        private final EntityFreshwaterUrchin urchin;
        private final boolean flee;
        private final float fleeDist;
        private final double speed;
        private final int chance;
        private double tx, ty, tz;
        private int time;

        AIFloorMove(EntityFreshwaterUrchin urchin, boolean flee, float fleeDist, double speed, int chance) {
            this.urchin = urchin;
            this.flee = flee;
            this.fleeDist = fleeDist;
            this.speed = speed;
            this.chance = chance;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            Random r = this.urchin.getRNG();
            EntityPlayer threat = null;
            if (this.flee) {
                threat = this.urchin.worldObj.getClosestPlayerToEntity(this.urchin, this.fleeDist); // getClosestPlayerToEntity
                if (threat == null || threat.capabilities.isCreativeMode) return false;
            } else if (r.nextInt(this.chance) != 0) {
                return false;
            }
            for (int i = 0; i < 10; i++) {
                double dx, dz;
                if (threat != null) {
                    double ax = this.urchin.posX - threat.posX, az = this.urchin.posZ - threat.posZ;
                    double len = Math.max(0.01D, Math.sqrt(ax * ax + az * az));
                    dx = ax / len * (4 + r.nextInt(4)) + r.nextInt(3) - 1;
                    dz = az / len * (4 + r.nextInt(4)) + r.nextInt(3) - 1;
                } else {
                    dx = r.nextInt(15) - 7;
                    dz = r.nextInt(15) - 7;
                }
                int x = MathHelper.floor_double(this.urchin.posX + dx), z = MathHelper.floor_double(this.urchin.posZ + dz);
                int y0 = MathHelper.floor_double(this.urchin.posY);
                for (int y = y0 + 2; y >= y0 - 3; y--) {
                    if (this.urchin.worldObj.getBlock(x, y, z) == BLBlockRegistry.swampWater
                            && this.urchin.worldObj.getBlock(x, y - 1, z).getMaterial().isSolid()) { // isSolid
                        this.tx = x + 0.5D;
                        this.ty = y;
                        this.tz = z + 0.5D;
                        this.time = 100;
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            double dx = this.tx - this.urchin.posX, dz = this.tz - this.urchin.posZ;
            return --this.time > 0 && dx * dx + dz * dz > 0.25D;
        }

        @Override
        public void updateTask() {
            this.urchin.getMoveHelper().setMoveTo(this.tx, this.ty, this.tz, this.speed); // getMoveHelper().setMoveTo
        }
    }
}
