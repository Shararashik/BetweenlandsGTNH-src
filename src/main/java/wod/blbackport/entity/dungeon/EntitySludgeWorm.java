package wod.blbackport.entity.dungeon;

import net.minecraft.block.Block;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * 1.12 EntitySludgeWorm ("small sludge worm", let out of the walls of maze floor 1 by EntityMovingSpawnerHole): a head and
 * 8 body parts (EntityDragonPart, the 1.12 MultiPartEntityPart) that follow the head with a 0.3 block spacing and fall
 * with gravity. Hits on the parts deal 75% to the worm. 10 health, attack 1.25, speed 0.21, knockback resistance 1, fire
 * immune, no suffocation damage the first 40 ticks (it comes out of a wall), always crawls forward. Targets: the player
 * that hurt it, players, and other living things that are not monsters or Betweenlands creatures. Loot 1.12
 * small_sludge_worm: 0..1 sludge ball (+0..1 per looting level).
 */
public class EntitySludgeWorm extends EntityMob implements IEntityMultiPart, IEntityBL {

    public EntityDragonPart[] parts;
    private int wallInvulnerabilityTicks = 40;
    protected boolean doSpawningAnimation = true;

    public EntitySludgeWorm(World world) {
        super(world);
        this.setSize(0.4375F, 0.3125F);
        this.isImmuneToFire = true; // isImmuneToFire
        this.ignoreFrustumCheck = true; // ignoreFrustumCheck: the parts reach out of the head's box
        this.parts = this.createParts();
        this.initAI();
    }

    protected EntityDragonPart[] createParts() {
        EntityDragonPart[] p = new EntityDragonPart[9];
        p[0] = new EntityDragonPart(this, "part1", 0.4375F, 0.3125F);
        for (int i = 1; i < p.length; i++) p[i] = new EntityDragonPart(this, "part" + (i + 1), 0.3125F, 0.3125F);
        return p;
    }

    protected void initAI() {
        this.tasks.addTask(1, new EntityAIAttackMeleeBL(this, 1.0D, false, (this.width * 2.0F) * (this.width * 2.0F)));
        this.tasks.addTask(3, new EntityAIWander(this, 0.8D));
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 10, true, false, new IEntitySelector() {
            @Override
            public boolean isEntityApplicable(Entity e) {
                return !(e instanceof IMob) && !(e instanceof IEntityBL) && !(e instanceof EntityPlayer);
            }
        }));
    }

    public EntitySludgeWorm(World world, boolean doSpawningAnimation) {
        this(world);
        this.doSpawningAnimation = doSpawningAnimation;
    }

    @Override
    public boolean isAIEnabled() { return true; } // isAIEnabled

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10.0D); // maxHealth
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D); // followRange
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D); // knockbackResistance
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.21D); // movementSpeed
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1.25D); // attackDamage
    }

    @Override
    public String pageName() { return null; }

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        super.onLivingUpdate();
        this.moveForward = 0.2F; // setMoveForward
        this.setHitBoxes();
    }

    protected float getHeadMotionYMultiplier() {
        return this.doSpawningAnimation && this.ticksExisted < 20 ? 0.65F : 1.0F;
    }

    protected float getTailMotionYMultiplier() {
        return this.doSpawningAnimation && this.ticksExisted < 20 ? 0.0F : 1.0F;
    }

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        if (this.worldObj.isRemote && this.ticksExisted % 10 == 0) {
            int n = 1 + this.rand.nextInt(4);
            for (int i = 0; i < n; i++) { // 1.12 TAR_BEAST_DRIP in the worm's mud colour
                this.worldObj.spawnParticle("reddust", this.posX + this.rand.nextDouble() * 0.3D - this.rand.nextDouble() * 0.3D,
                        this.posY, this.posZ + this.rand.nextDouble() * 0.3D - this.rand.nextDouble() * 0.3D, 0.41D, 0.27D, 0.16D);
            }
        }
        if (this.wallInvulnerabilityTicks > 0) this.wallInvulnerabilityTicks--;
        this.motionY *= this.getHeadMotionYMultiplier();
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float dmg) { // attackEntityFromPart
        this.damageWorm(source, dmg * 0.75F);
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall && this.wallInvulnerabilityTicks > 0) return false; // inWall
        this.damageWorm(source, amount);
        return true;
    }

    protected boolean damageWorm(DamageSource source, float amount) {
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean canAttackClass(Class cls) { // canAttackClass
        return !IEntityBL.class.isAssignableFrom(cls);
    }

    @Override
    public World func_82194_d() { return this.worldObj; } // getWorld

    @Override
    public Entity[] getParts() { return this.parts; } // getParts

    private void setHitBoxes() {
        if (this.ticksExisted == 1) {
            for (int i = 1; i < this.parts.length; i++) this.parts[i].setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, 0.0F);
        }
        this.parts[0].setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, 0.0F);
        for (EntityDragonPart part : this.parts) {
            part.prevRotationYaw = part.rotationYaw; // prevRotationYaw
            part.prevRotationPitch = part.rotationPitch; // prevRotationPitch
            if (part != this.parts[0]) {
                part.prevPosX = part.lastTickPosX = part.posX;
                part.prevPosY = part.lastTickPosY = part.posY;
                part.prevPosZ = part.lastTickPosZ = part.posZ;
                if (part.posY < this.posY && !this.worldObj.func_147461_a(part.boundingBox).isEmpty()) {
                    part.moveEntity(0, 0.1D, 0);
                    part.motionY = 0.0D;
                }
                part.moveEntity(0, part.motionY, 0);
                part.motionY -= 0.08D;
                part.motionY *= 0.98D * this.getTailMotionYMultiplier();
            }
        }
        for (int i = 1; i < this.parts.length; i++) this.movePiecePos(this.parts[i], this.parts[i - 1], 4.5F, 2F);
    }

    protected double getMaxPieceDistance() { return 0.3D; }

    public void movePiecePos(EntityDragonPart target, EntityDragonPart dest, float speed, float yawSpeed) {
        double tolerance = 0.05D, maxDist = this.getMaxPieceDistance();
        boolean correctY = false;
        for (int i = 0; i < 5; i++) {
            double dx = dest.posX - target.posX, dy = dest.posY - target.posY, dz = dest.posZ - target.posZ;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len > maxDist) {
                double f = 1.0D / len * (len - maxDist);
                target.posX += dx * f;
                target.posZ += dz * f;
                target.setPosition(target.posX, target.posY, target.posZ); // setPosition
                double cy = target.posY;
                target.moveEntity(0, dy * f, 0);
                if (Math.abs((target.posY - cy) - dy * f) <= tolerance) {
                    correctY = true;
                    break;
                }
            }
        }
        if (!correctY) { // failed to move smoothly along y: clip (1.12 compares the squared length here)
            double dx = dest.posX - target.posX, dy = dest.posY - target.posY, dz = dest.posZ - target.posZ;
            double len = dx * dx + dy * dy + dz * dz;
            if (len > maxDist) {
                double f = 1.0D / len * (len - maxDist);
                target.posX += dx * f;
                target.posY += dy * f;
                target.posZ += dz * f;
            }
        }
        double ddx = dest.posX - target.posX, ddz = dest.posZ - target.posZ;
        float destYaw = (float) Math.toDegrees(Math.atan2(ddz, ddx)) - 90.0F;
        double yawDiff = (destYaw - target.rotationYaw) % 360.0F;
        double yawInterpolant = 2 * yawDiff % 360.0F - yawDiff;
        target.rotationYaw += yawInterpolant / yawSpeed;
        target.rotationPitch = 0;
        target.setPosition(target.posX, target.posY, target.posZ);
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":worm.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":worm.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":worm.death"; }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) { // playStepSound
        this.playSound(WoDBetweenlandsBackport.MODID + ":worm.living", 0.5F, 1.0F);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) { // dropFewItems: 1.12 small_sludge_worm
        if (this.rand.nextBoolean()) {
            this.entityDropItem(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SLUDGE_BALL, 1 + this.rand.nextInt(looting + 1)), 0.0F);
        }
    }
}
