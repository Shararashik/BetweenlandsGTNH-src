package wod.blbackport.entity;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import java.util.List;
import java.util.Random;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowOwner;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAISit;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * 0.137: the 1.12 tame Emberling (EntityEmberling). A wild emberling becomes one when a player right clicks it with an
 * Undying Ember (1.12 ItemMisc.itemInteractionForEntity; the ember is used up, hearts). 40 health, attack 2, speed 0.5,
 * fire immune, does not drown or suffocate, swims like the wild one (1.12 EmberlingMoveHelper and water travel), breathes
 * fire at its target 2..5 blocks away. Owner's right click: sit (sleep: the 1.12 sleeping texture and pose, smoke at the
 * tail) or get up; octine nugget heals 5, octine ingot heals fully; asleep on an octine block it heals 1 a minute. Follows
 * its owner (teleports past 10 blocks), attacks monsters (not creepers or ghasts), whoever hurts its owner and what its
 * owner attacks, never its owner's other emberlings or tamed horses. Never despawns. Loot as the wild one (1.12
 * emberling.json). Not ported: amulets, the Ring of Gathering.
 */
public class EntityEmberlingTame extends EntityTameable implements IEntityBL, IEmberling {

    private static final int IS_FLAME_ATTACKING = 20;
    public float animationTicks, prevAnimationTicks;

    public EntityEmberlingTame(World world) {
        super(world);
        this.setSize(0.9F, 0.85F);
        this.stepHeight = 1.0F;
        this.isImmuneToFire = true;
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, new MoveHelper(this), "field_70765_h", "moveHelper");
        this.getNavigator().setCanSwim(true); // setCanSwim
        this.getNavigator().setAvoidsWater(true); // setAvoidsWater
        this.tasks.addTask(0, new AIFlameBreath(this));
        this.tasks.addTask(1, this.aiSit); // aiSit
        this.tasks.addTask(2, new EntityAIAttackMeleeBL(this, 0.65D, false, 4.0D));
        this.tasks.addTask(3, new EntityAIFollowOwner(this, 0.6D, 10.0F, 2.0F));
        this.tasks.addTask(4, new EntityAIWander(this, 0.6D));
        this.tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(5, new EntityAILookIdle(this));
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityMob.class, 0, false, true, new IEntitySelector() {
            @Override
            public boolean isEntityApplicable(Entity e) { // isEntityApplicable
                return EntityEmberlingTame.this.isTamed() && !(e instanceof EntityCreeper) && !(e instanceof EntityGhast);
            }
        }));
        this.targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        this.targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
        this.targetTasks.addTask(3, new EntityAIHurtByTarget(this, true));
    }

    @Override
    public boolean isAIEnabled() { return true; } // isAIEnabled

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(IS_FLAME_ATTACKING, Byte.valueOf((byte) 0));
    }

    public void setIsFlameAttacking(boolean b) { this.dataWatcher.updateObject(IS_FLAME_ATTACKING, Byte.valueOf((byte) (b ? 1 : 0))); }

    @Override
    public boolean getIsFlameAttacking() { return this.dataWatcher.getWatchableObjectByte(IS_FLAME_ATTACKING) != 0; }

    @Override
    public float animationTicks() { return this.animationTicks; }

    @Override
    public float smoothedAngle(float pt) { return this.prevAnimationTicks + (this.animationTicks - this.prevAnimationTicks) * pt; }

    @Override
    public boolean isEmberlingSitting() { return this.isSitting(); }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40.0D);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D); // registerAttribute
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.25D);
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":emberling.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":emberling.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":emberling.death"; }

    @Override
    public boolean attackEntityAsMob(Entity e) { // attackEntityAsMob
        return e.attackEntityFrom(DamageSource.causeMobDamage(this), (int) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) { // shouldAttackEntity (1.12)
        if (target instanceof EntityCreeper || target instanceof EntityGhast) return false;
        if (target instanceof EntityEmberlingTame && ((EntityEmberlingTame) target).isTamed() && ((EntityEmberlingTame) target).getOwner() == owner) return false;
        if (target instanceof EntityPlayer && owner instanceof EntityPlayer && !((EntityPlayer) owner).canAttackPlayer((EntityPlayer) target)) return false; // canAttackPlayer
        return !(target instanceof EntityHorse) || !((EntityHorse) target).isTame(); // isTame
    }

    @Override
    public boolean isPushedByWater() { return false; } // isPushedByWater

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    @Override
    public boolean isBreedingItem(ItemStack s) { return false; } // isBreedingItem

    @Override
    public EntityAgeable createChild(EntityAgeable other) { return null; } // createChild

    private double[] tailPos() {
        double a = Math.toRadians(this.renderYawOffset);
        double back = this.isSitting() ? -0.2D : 1.85D;
        return new double[]{this.posX + Math.sin(a) * back, this.posY + 0.2D, this.posZ - Math.cos(a) * back};
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        World w = this.worldObj;
        if (!w.isRemote && this.isSitting() && this.getHealth() < this.getMaxHealth() && this.ticksExisted % 1200 == 0) {
            int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY) - 1, bz = MathHelper.floor_double(this.posZ);
            if (w.getBlock(bx, by, bz) == BLBlockRegistry.octineBlock) { // 1 health a minute asleep on octine
                this.heal(1.0F);
                w.setEntityState(this, (byte) 7); // hearts
            }
        }
        if (w.isRemote) {
            if (!this.getIsFlameAttacking() && this.ticksExisted % 5 == 0) {
                double[] t = this.tailPos();
                if (!this.isSitting()) this.flameParticles(t[0], t[1] + 0.25D, t[2], this.rand);
                else this.sleepingParticles(t[0], t[1] + 0.25D, t[2], this.rand);
            }
            if (this.getIsFlameAttacking()) this.flameBreathParticles();
        }
    }

    private void flameParticles(double x, double y, double z, Random r) {
        for (int i = 0; i < 3; i++) {
            int mx = r.nextBoolean() ? 1 : -1, mz = r.nextBoolean() ? 1 : -1;
            double vy = r.nextFloat() * 0.05D, vz = r.nextFloat() * 0.025D * mz, vx = r.nextFloat() * 0.025D * mx;
            if (this.isInWater()) {
                this.worldObj.spawnParticle("bubble", x, y, z, vx, vy, vz);
                this.worldObj.spawnParticle("smoke", x, y, z, vx, vy, vz);
            } else {
                this.worldObj.spawnParticle("flame", x, y, z, vx, vy, vz);
            }
        }
    }

    private void sleepingParticles(double x, double y, double z, Random r) {
        int mx = r.nextBoolean() ? 1 : -1, mz = r.nextBoolean() ? 1 : -1;
        this.worldObj.spawnParticle("smoke", x, y, z, r.nextFloat() * 0.025D * mx, r.nextFloat() * 0.05D, r.nextFloat() * 0.025D * mz);
    }

    private void flameBreathParticles() {
        Vec3 look = this.getLook(1.0F).normalize();
        double a = Math.toRadians(this.renderYawOffset);
        double ox = -Math.sin(a), oz = Math.cos(a);
        for (int i = 0; i < 5; i++) {
            int mx = this.rand.nextBoolean() ? 1 : -1, my = this.rand.nextBoolean() ? 1 : -1, mz = this.rand.nextBoolean() ? 1 : -1;
            double vx = this.rand.nextFloat() * 0.1D * mx, vy = this.rand.nextFloat() * 0.1D * my, vz = this.rand.nextFloat() * 0.1D * mz;
            this.worldObj.spawnParticle("flame", this.posX + ox + vx, this.posY + this.getEyeHeight() * 0.75D + vy, this.posZ + oz + vz,
                    look.xCoord * 0.15D, look.yCoord * 0.15D, look.zCoord * 0.15D);
        }
    }

    @Override
    public boolean interact(EntityPlayer p) { // interact
        ItemStack s = p.inventory.getCurrentItem();
        if (s != null && this.isTamed()) {
            boolean nugget = s.getItem() == WoDBetweenlandsBackport.octineNugget;
            boolean ingot = s.getItem() == thebetweenlands.items.BLItemRegistry.itemsGeneric && s.getItemDamage() == ItemGeneric.EnumItemGeneric.OCTINE_INGOT.id;
            if ((nugget || ingot) && this.getHealth() < this.getMaxHealth()) {
                if (!this.worldObj.isRemote) {
                    this.heal(nugget ? 5.0F : this.getMaxHealth() - this.getHealth());
                    if (!p.capabilities.isCreativeMode && --s.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                    if (this.getHealth() >= this.getMaxHealth()) this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":emberling.living", 1.0F, 0.75F);
                } else {
                    this.playTameEffect(true);
                }
                return true;
            }
        }
        if (this.isTamed() && this.func_152114_e(p) && !this.worldObj.isRemote) { // owner: sit / get up
            this.aiSit.setSitting(!this.isSitting()); // aiSit.setSitting
            this.isJumping = false;
            this.getNavigator().clearPathEntity(); // clearPathEntity
            this.setAttackTarget(null); // setAttackTarget
            return true;
        }
        return super.interact(p);
    }

    /** 1.12 travel: in water (server) 0.1 thrust, 0.9 drag, a slow bob without a target. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!this.worldObj.isRemote && this.isInWater()) {
            this.moveFlying(strafe, forward, 0.1F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY *= 0.9D;
            this.motionZ *= 0.9D;
            if (this.getAttackTarget() == null) this.motionY += Math.sin(this.ticksExisted * 0.05D) * 0.0035D - 0.0002D;
            this.prevLimbSwingAmount = this.limbSwingAmount;
            double dx = this.posX - this.prevPosX, dz = this.posZ - this.prevPosZ;
            float f = Math.min(MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F, 1.0F);
            this.limbSwingAmount += (f - this.limbSwingAmount) * 0.4F;
            this.limbSwing += this.limbSwingAmount;
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.inWall || source == DamageSource.drown) return false; // inWall, drown
        if (this.isEntityInvulnerable()) return false; // isEntityInvulnerable
        this.aiSit.setSitting(false); // hurt: wake up (like wolves)
        return super.attackEntityFrom(source, damage);
    }

    @Override
    public float getBlockPathWeight(int x, int y, int z) { return 0.5F; } // getBlockPathWeight

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // 1.12: the same loot as the wild one
        int nuggets = 1;
        for (int i = 0; i < looting; i++) nuggets += 1 + this.rand.nextInt(3);
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.octineNugget, nuggets), 0.0F);
        if (recentlyHit) {
            int rolls = 1 + this.rand.nextInt(2);
            for (int i = 0; i < rolls; i++) {
                int n = this.rand.nextInt(2) + Math.round(looting * this.rand.nextFloat());
                if (n > 0) this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.undyingEmber, n), 0.0F);
            }
        }
    }

    @Override
    public String pageName() { return null; }

    /** 1.12 EntityAIFlameBreath (not while sitting). */
    static class AIFlameBreath extends EntityAIBase {
        private final EntityEmberlingTame e;
        private EntityLivingBase target;
        private int missileCount, shootCount;

        AIFlameBreath(EntityEmberlingTame e) {
            this.e = e;
            this.setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() {
            this.target = this.e.getAttackTarget();
            if (this.target == null || this.e.isInWater() || this.e.isSitting()) return false;
            double d = this.e.getDistanceSqToEntity(this.target);
            return d >= 4.0D && d <= 25.0D && this.e.onGround && this.e.rand.nextInt(8) == 0;
        }

        @Override
        public boolean continueExecuting() { return this.shootCount != -1 && this.missileCount != -1 && this.e.recentlyHit <= 40; }

        @Override
        public void startExecuting() {
            this.missileCount = 0;
            this.shootCount = 0;
            this.e.worldObj.playSoundAtEntity(this.e, WoDBetweenlandsBackport.MODID + ":emberling.flames", 1.0F, 1.0F);
        }

        @Override
        public void resetTask() {
            this.shootCount = -1;
            this.missileCount = -1;
            if (this.e.getIsFlameAttacking()) this.e.setIsFlameAttacking(false);
        }

        @Override
        public void updateTask() {
            if (this.target == null) return;
            if (!this.e.getIsFlameAttacking()) this.e.setIsFlameAttacking(true);
            this.e.getLookHelper().setLookPositionWithEntity(this.target, 30.0F, 30.0F);
            float f = (float) Math.atan2(this.target.posZ - this.e.posZ, this.target.posX - this.e.posX);
            int distance = MathHelper.floor_float(this.e.getDistanceToEntity(this.target));
            this.missileCount++;
            if (this.missileCount % 5 == 0) {
                this.shootCount++;
                double d2 = this.shootCount;
                int bx = MathHelper.floor_double(this.e.posX + MathHelper.cos(f) * d2), by = MathHelper.floor_double(this.e.posY),
                        bz = MathHelper.floor_double(this.e.posZ + MathHelper.sin(f) * d2);
                List<?> list = this.e.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(bx, by, bz, bx + 1, by + 1, bz + 1));
                for (Object o : list) {
                    EntityLivingBase t = (EntityLivingBase) o;
                    if (t == this.target && !t.isBurning()) t.setFire(5);
                }
            }
            if (this.shootCount >= distance || this.shootCount >= 4) this.resetTask();
        }
    }

    /** Vanilla move helper on land, 1.12 EmberlingMoveHelper in water (as EntityEmberlingWild.MoveHelper). */
    static class MoveHelper extends EntityMoveHelper {
        private final EntityEmberlingTame e;
        private double tx, ty, tz, speed;
        private boolean update;

        MoveHelper(EntityEmberlingTame e) {
            super(e);
            this.e = e;
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            super.setMoveTo(x, y, z, speed);
            this.tx = x;
            this.ty = y;
            this.tz = z;
            this.speed = speed;
            this.update = true;
        }

        @Override
        public void onUpdateMoveHelper() {
            EntityEmberlingTame e = this.e;
            if (!e.isInWater()) {
                this.update = false;
                super.onUpdateMoveHelper();
                return;
            }
            EntityLivingBase target = e.getAttackTarget();
            PathEntity path = e.getNavigator().getPath();
            boolean go = this.update && path != null && !path.isFinished();
            if (!go && target != null) {
                this.tx = target.posX;
                this.ty = target.posY;
                this.tz = target.posZ;
                this.speed = 1.0D;
                go = true;
            }
            this.update = false;
            if (!go) {
                e.setAIMoveSpeed(0.0F);
                e.setMoveForward(0.0F);
                return;
            }
            double d0 = this.tx - e.posX, d1 = this.ty - e.posY, d2 = this.tz - e.posZ;
            double d3 = MathHelper.sqrt_double(d0 * d0 + d1 * d1 + d2 * d2);
            if (d3 < 1.0E-4D) return;
            d1 = d1 / d3;
            float f = (float) (Math.atan2(d2, d0) * (180D / Math.PI)) - 90.0F;
            float diff = MathHelper.wrapAngleTo180_float(f - e.rotationYaw);
            e.rotationYaw = e.rotationYaw + Math.max(-90.0F, Math.min(90.0F, diff));
            e.renderYawOffset = e.rotationYaw;
            float f1 = (float) (this.speed * e.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
            e.setAIMoveSpeed(e.getAIMoveSpeed() + (f1 - e.getAIMoveSpeed()) * 0.125F);
            double d4 = Math.sin((e.ticksExisted + e.getEntityId()) * 0.5D) * 0.05D;
            double d5 = Math.cos(e.rotationYaw * 0.017453292F), d6 = Math.sin(e.rotationYaw * 0.017453292F);
            e.motionX += d4 * d5;
            e.motionZ += d4 * d6;
            d4 = Math.sin((e.ticksExisted + e.getEntityId()) * 0.75D) * 0.05D;
            e.motionY += d4 * (d6 + d5) * 0.25D;
            if (Math.abs(e.motionY) < 0.35) {
                e.motionY += e.getAIMoveSpeed() * d1 * 0.1D * (2 + (d1 > 0 ? 0.4 : 0) + (e.isCollidedHorizontally ? 20 : 0));
            }
            e.getLookHelper().setLookPosition(e.posX + d0 / d3 * 2.0D, e.getEyeHeight() + e.posY + d1 / d3, e.posZ + d2 / d3 * 2.0D, 10.0F, 40.0F);
        }
    }

    /** 1.12 ItemMisc.itemInteractionForEntity: an Undying Ember on a wild emberling tames it. */
    public static class Taming {
        @SubscribeEvent
        public void onInteract(EntityInteractEvent event) {
            EntityPlayer p = event.entityPlayer;
            ItemStack s = p.inventory.getCurrentItem();
            if (!(event.target instanceof EntityEmberlingWild) || s == null || s.getItem() != WoDBetweenlandsBackport.undyingEmber) return;
            event.setCanceled(true);
            EntityEmberlingWild old = (EntityEmberlingWild) event.target;
            World w = p.worldObj;
            if (w.isRemote) {
                for (int i = 0; i < 7; i++) {
                    w.spawnParticle("heart", old.posX + (w.rand.nextDouble() - 0.5D), old.posY + 0.5D + w.rand.nextDouble() * 0.5D,
                            old.posZ + (w.rand.nextDouble() - 0.5D), 0, 0.02D, 0);
                }
                return;
            }
            EntityEmberlingTame tame = new EntityEmberlingTame(w);
            tame.setLocationAndAngles(old.posX, old.posY, old.posZ, old.rotationYaw, old.rotationPitch);
            tame.renderYawOffset = old.renderYawOffset;
            tame.setTamed(true); // setTamed
            tame.func_152115_b(p.getUniqueID().toString()); // setOwner (UUID)
            tame.func_110163_bv(); // enablePersistence
            tame.setHealth(tame.getMaxHealth());
            w.removeEntity(old); // removeEntity
            w.spawnEntityInWorld(tame);
            w.setEntityState(tame, (byte) 7); // hearts
            if (!p.capabilities.isCreativeMode && --s.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] %s tamed an emberling at %.0f %.0f %.0f", p.getCommandSenderName(), tame.posX, tame.posY, tame.posZ);
        }
    }
}
