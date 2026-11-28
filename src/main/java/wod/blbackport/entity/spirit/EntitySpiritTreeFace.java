package wod.blbackport.entity.spirit;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.world.gen.SpiritTrees;
import wod.blbackport.world.gen.WorldGenSpiritTree;

/**
 * Port of the 1.12 EntitySpiritTreeFace: a wall face living in spirit tree logs. Glows when it spits or is hit; spit
 * attack (sap ball after 6 ticks); invulnerable to drowning, lava, suffocation, and to projectiles shot from farther
 * than 26 blocks (outer circle + 12); axes do double damage; never despawns; wood break/hit sounds when hurt or killed.
 */
public abstract class EntitySpiritTreeFace extends EntityWallFace {

    public static final byte EVENT_ATTACKED = 2, EVENT_DEATH = 3, EVENT_EMERGE_SOUND = 81, EVENT_HURT_SOUND = 82, EVENT_SPIT = 83;
    protected int spitTicks = 0;
    protected float spitDamage;
    private boolean emergeSound = false;
    protected int prevGlowTicks = 0, glowTicks = 0, glowDuration = 0;

    public EntitySpiritTreeFace(World world) {
        super(world);
        this.experienceValue = 4; // experienceValue
    }

    public void setGlowTicks(int duration) {
        duration = Math.max(duration, 1);
        this.glowTicks = duration;
        this.glowDuration = duration;
    }

    public float getGlow(float pt) {
        if (this.glowDuration <= 0) return 0;
        return (this.prevGlowTicks + (this.glowTicks - this.prevGlowTicks) * pt) / (float) this.glowDuration;
    }

    protected void playSpitSound() {
    }

    protected void playEmergeSound() {
    }

    @Override
    protected String getDeathSound() { return null; } // death sound: the wood sounds of EVENT_DEATH

    @Override
    protected String getHurtSound() { // hurt sound: wood
        if (!this.worldObj.isRemote) this.worldObj.setEntityState(this, EVENT_HURT_SOUND);
        return null;
    }

    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        if (id == EVENT_SPIT || id == EVENT_ATTACKED) {
            if (this.glowTicks < 10) this.setGlowTicks(10);
        } else if (id == EVENT_HURT_SOUND || id == EVENT_DEATH) {
            this.worldObj.playSound(this.posX, this.posY, this.posZ, "dig.wood", 1.5F / 1.3F, 0.8F, false);
            this.worldObj.playSound(this.posX, this.posY, this.posZ, "step.wood", 0.5F, 0.5F, false);
        }
    }

    public boolean isActive() {
        return true;
    }

    public boolean isAttacking() {
        return this.spitTicks > 0;
    }

    @Override
    protected boolean isMovementBlocked() { // isMovementBlocked
        return !this.isActive() || this.isAttacking() || super.isMovementBlocked();
    }

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    @Override
    public boolean canResideInBlock(int x, int y, int z, int facing, int facingUp) {
        return this.worldObj.getBlock(x, y, z) == WoDBetweenlandsBackport.spiritTreeLog;
    }

    @Override
    protected boolean isValidBlockForMovement(int x, int y, int z, Block block) {
        return block == WoDBetweenlandsBackport.spiritTreeLog;
    }

    @Override
    public boolean isEntityInvulnerable() { // isEntityInvulnerable
        return !this.isActive() || super.isEntityInvulnerable();
    }

    @Override
    public boolean hitByEntity(Entity e) { // hitByEntity: true = no damage
        return this.isEntityInvulnerable() || super.hitByEntity(e);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.isEntityInvulnerable()) return false;
        if (source == DamageSource.drown || source == DamageSource.lava) return false; // drown, lava
        Entity immediate = source.getSourceOfDamage(), attacker = source.getEntity();
        if (immediate instanceof IProjectile && attacker != null && attacker.getDistanceToEntity(this) >= WorldGenSpiritTree.RADIUS_OUTER_CIRCLE + 12) return false;
        if (immediate instanceof EntityLivingBase) {
            ItemStack held = ((EntityLivingBase) immediate).getHeldItem(); // getHeldItem
            if (held != null && held.getItem().getToolClasses(held).contains("axe")) amount *= 2.0F;
        }
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !this.worldObj.isRemote) this.worldObj.setEntityState(this, EVENT_ATTACKED);
        return hurt;
    }

    @Override
    public void setDead() { // setDead
        super.setDead();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.prevGlowTicks = this.glowTicks;
        if (this.glowTicks > 0) this.glowTicks--;
        if (!this.worldObj.isRemote) {
            float p = this.getMovementProgress(1);
            if (p < 0.6F) {
                this.emergeSound = false;
            } else {
                if (!this.emergeSound) {
                    this.worldObj.setEntityState(this, EVENT_EMERGE_SOUND);
                    this.playEmergeSound();
                }
                this.emergeSound = true;
            }
        }
        if (this.spitTicks > 0) this.updateSpitAttack();
    }

    protected void updateSpitAttack() {
        if (this.spitTicks == 1) {
            this.worldObj.setEntityState(this, EVENT_SPIT);
            this.setGlowTicks(10);
            this.playSpitSound();
        }
        if (this.spitTicks > 6) {
            this.doSpitAttack();
            this.spitTicks = 0;
        } else {
            this.spitTicks++;
        }
    }

    public void startSpit(float damage) {
        this.spitTicks = 1;
        this.spitDamage = damage;
    }

    public void doSpitAttack() {
        Entity target = this.getAttackTarget();
        if (target == null || this.worldObj.isRemote) return;
        int f = this.getFacing();
        EntitySapSpit spit = new EntitySapSpit(this.worldObj, this, this.spitDamage);
        spit.setPosition(this.posX + DIR[f][0] * (this.width / 2 + 0.1F), this.posY + this.height / 2.0F + DIR[f][1] * (this.height / 2 + 0.1F),
                this.posZ + DIR[f][2] * (this.width / 2 + 0.1F));
        double dx = target.posX - spit.posX, dy = target.boundingBox.minY + target.height / 3.0F - spit.posY,
                dz = target.posZ - spit.posZ;
        double dist = MathHelper.sqrt_double(dx * dx + dz * dz);
        spit.setThrowableHeading(dx, dy + dist * 0.2D, dz, 1, 1); // setThrowableHeading
        this.worldObj.spawnEntityInWorld(spit);
    }

    /** The spirit tree this face belongs to (1.12 LocationSpiritTree containing it). */
    public SpiritTrees.Tree getTree() {
        if (this.worldObj.isRemote) return null;
        return SpiritTrees.get(this.worldObj).treeAt(MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY), MathHelper.floor_double(this.posZ));
    }

    /** 1.12 AISpit: spit at the visible target, first after 20..59 ticks, then every min..max ticks. */
    public static class AISpit extends EntityAIBase {
        protected final EntitySpiritTreeFace entity;
        protected final int minCooldown, maxCooldown;
        protected int cooldown = 0;
        protected final float spitDamage;

        public AISpit(EntitySpiritTreeFace entity, float spitDamage) {
            this(entity, spitDamage, 50, 170);
        }

        public AISpit(EntitySpiritTreeFace entity, float spitDamage, int min, int max) {
            this.entity = entity;
            this.spitDamage = spitDamage;
            this.minCooldown = min;
            this.maxCooldown = max;
            this.setMutexBits(0);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.entity.getAttackTarget();
            return this.entity.isActive() && !this.entity.isAttacking() && !this.entity.isMoving() && t != null && t.isEntityAlive()
                    && this.entity.getEntitySenses().canSee(t);
        }

        @Override
        public void startExecuting() {
            this.cooldown = 20 + this.entity.getRNG().nextInt(40);
        }

        @Override
        public void updateTask() {
            if (!this.entity.isAttacking()) {
                if (this.cooldown <= 0) {
                    this.cooldown = this.minCooldown + this.entity.getRNG().nextInt(this.maxCooldown - this.minCooldown + 1);
                    this.entity.startSpit(this.getSpitDamage());
                }
                this.cooldown--;
            }
        }

        @Override
        public boolean continueExecuting() {
            return this.shouldExecute();
        }

        protected float getSpitDamage() {
            return this.spitDamage;
        }
    }

    /** Players in survival as targets (1.12 EntityAINearestAttackableTarget(EntityPlayer) with checkSight false). */
    protected static boolean validPlayer(Entity e) {
        return e instanceof EntityPlayer && !((EntityPlayer) e).capabilities.disableDamage && e.isEntityAlive();
    }

    protected static List<?> list(World w, Class<?> c, net.minecraft.util.AxisAlignedBB box) {
        return w.getEntitiesWithinAABB(c, box);
    }
}
