package wod.blbackport.entity.dungeon;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import thebetweenlands.entities.EntityShockwaveBlock;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockLootUrn;
import wod.blbackport.block.BlockMudBrickAlcove;
import wod.blbackport.world.gen.mud.SludgeDungeons;

/**
 * 1.12 EntityBarrishee, the mini boss behind the mimic rune door of maze level 3 (it rises out of the floor screaming
 * when the trap door falls). 200 health, attack 7, speed 0.24, follow range 24, knockback resistance 0.75, 150 experience,
 * 2.25 x 1.8, solid for others and pushes them aside. Attacks (as 1.12, at most one special attack, then 3 s cooldown):
 * <ul>
 * <li>scream every 60..100 ticks with a target, and whenever it gets stuck on its way (the 1.12 navigator's "path
 * obstructed"; here: a path, a target and less than 0.5 blocks moved in 40 ticks): 50 ticks, sound barrishee.scream; from
 * tick 25 it breaks the blocks around it in a box growing to 1.4 blocks wider and 1 higher (mob griefing; not the guarded
 * blocks of the dungeon), loot urns and urns in alcoves burst into Ash Sprites (their loot drops);</li>
 * <li>sonic beam at a target 3..12 blocks away that it looks straight at: after the scream wind-up (25 ticks) every 2
 * ticks the beam goes one block further toward the target (from 2 blocks, up to 12 or the target's distance), anything
 * living in the beam's block takes its attack and is knocked back 0.75; sonic scream rings fly along;</li>
 * <li>slam at a target 3..9 blocks away: it bends down, a shockwave of the floor blocks (BL 1.7.10 EntityShockwaveBlock,
 * normal cubes without tile entities, hardness 0..5) runs toward the target, a block every 2 ticks from 2.5 blocks (up to
 * 9 or the distance), sound wall.slam;</li>
 * <li>melee (reach squared 4 + target width).</li>
 * </ul>
 * Loot (1.12 barrishee.json): the rune door key and a life crystal (1.12 weights: 68% used 1, 50% 3, 25% 2, 20% 1).
 * Music: the 3.9.6 track barrishee_theme within 32 blocks (SpiritTreeMusic). Extra mechanical sounds (0.82, not in 1.12): a
 * gear rumble while it moves (vanilla minecart.base, pitch 0.5), a piston clank with each step, a ratchet click now and then,
 * a piston hiss when it screams, a metal clang when hit and when it slams. The slam shockwave has no owner (generic
 * damage): with the Barrishee as owner the BL 1.7.10 wave deals "player" damage and Et Futurum crashed casting it to a
 * player. Not ported: the screen shake and the light of the BL world shader while it screams.
 */
public class EntityBarrishee extends EntityMob implements IEntityBL, thebetweenlands.entities.IEntityMusic {

    private static final int W_AMBUSH = 20, W_SCREAM = 21, W_SCREAM_TIMER = 22, W_BEAM = 23, W_SLAM = 24;
    private static final int SCREAM_MAX = 50;
    protected static final int MUTEX_SPECIAL_ATTACK = 8;

    public float standingAngle, prevStandingAngle;
    protected int actionCooldown = 0;
    private int prevScreamTimer;
    private double stuckX, stuckZ;
    private int stuckTicks;

    public EntityBarrishee(World world) {
        super(world);
        this.setSize(2.25F, 1.8F);
        this.experienceValue = 150;
        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(2, new AIBlockBreakAttack(this, 60, 100));
        this.tasks.addTask(3, new AISonicAttack(this, 32, 50));
        this.tasks.addTask(4, new AISlamAttack(this, 22, 40));
        this.tasks.addTask(5, new AIMelee(this));
        this.tasks.addTask(6, new EntityAIWander(this, 0.8D));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true, true));
        this.targetTasks.addTask(3, new EntityAIHurtByTarget(this, true));
    }

    @Override
    public boolean isAIEnabled() { return true; }

    @Override
    public String pageName() { return null; }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_AMBUSH, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_SCREAM, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_SCREAM_TIMER, Integer.valueOf(SCREAM_MAX));
        this.dataWatcher.addObject(W_BEAM, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_SLAM, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.24D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(200D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(7.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(24.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.75D);
    }

    private boolean flag(int id) { return this.dataWatcher.getWatchableObjectByte(id) != 0; }

    private void setWatcherFlag(int id, boolean b) {
        if (this.flag(id) != b) this.dataWatcher.updateObject(id, Byte.valueOf((byte) (b ? 1 : 0)));
    }

    public boolean isAmbushSpawn() { return this.flag(W_AMBUSH); }
    public void setIsAmbushSpawn(boolean b) { this.setWatcherFlag(W_AMBUSH, b); }
    public boolean isScreaming() { return this.flag(W_SCREAM); }
    public void setIsScreaming(boolean b) { this.setWatcherFlag(W_SCREAM, b); }
    public int getScreamTimer() { return this.dataWatcher.getWatchableObjectInt(W_SCREAM_TIMER); }
    public void setScreamTimer(int t) { this.dataWatcher.updateObject(W_SCREAM_TIMER, Integer.valueOf(t)); }
    public boolean isScreamingBeam() { return this.flag(W_BEAM); }
    public void setIsScreamingBeam(boolean b) { this.setWatcherFlag(W_BEAM, b); }
    public boolean isSlamming() { return this.flag(W_SLAM); }
    public void setIsSlamming(boolean b) { this.setWatcherFlag(W_SLAM, b); }

    public float getSmoothedStandingAngle(float pt) {
        return this.prevStandingAngle + (this.standingAngle - this.prevStandingAngle) * pt;
    }

    @Override
    public int getMaxSpawnedInChunk() { return 1; } // getMaxSpawnedInChunk

    @Override
    public void onLivingUpdate() { // onLivingUpdate
        World w = this.worldObj;
        if (w.isRemote && !this.isSlamming()) {
            this.prevStandingAngle = this.standingAngle;
            if (this.standingAngle <= 0.1F) this.standingAngle += this.isAmbushSpawn() ? 0.01F : 0.2F;
            if (this.standingAngle > 0.1F && this.standingAngle <= 1F) this.standingAngle += this.isAmbushSpawn() ? 0.1F : 0.2F;
            if (this.standingAngle > 1F) {
                this.standingAngle = 1F;
                if (this.isAmbushSpawn()) this.setIsAmbushSpawn(false);
            }
        }
        if (w.isRemote && this.isSlamming()) {
            this.prevStandingAngle = this.standingAngle;
            if (this.standingAngle >= 0F && this.standingAngle <= 1F) this.standingAngle -= 0.2F;
            if (this.standingAngle < 0F) {
                this.setIsSlamming(false);
                this.standingAngle = 0F;
            }
        }
        this.prevScreamTimer = this.getScreamTimer();
        if (!w.isRemote) {
            if (this.getScreamTimer() == 0) {
                this.setIsScreaming(true);
                this.setScreamTimer(1);
            }
            if (this.getScreamTimer() == 1) {
                this.playSoundAt("barrishee.scream", 0.75F, 0.5F);
                this.mechanical("tile.piston.out", 0.8F, 0.4F);
            }
            if (this.rand.nextInt(140) == 0) this.mechanical("random.click", 0.5F, 0.45F + this.rand.nextFloat() * 0.15F); // ratchet
            if (this.getScreamTimer() > 0 && this.getScreamTimer() <= SCREAM_MAX) this.setScreamTimer(this.getScreamTimer() + 1);
            this.setIsScreaming(this.getScreamTimer() < SCREAM_MAX);
            EntityLivingBase t = this.getAttackTarget();
            if (t != null) {
                this.getLookHelper().setLookPositionWithEntity(t, 100F, 100F); // setLookPositionWithEntity
                if (this.isScreaming()) this.getNavigator().clearPathEntity(); // stands still while screaming
            }
            this.checkStuck(t);
        }
        if (w.isRemote && this.isScreamingBeam()) this.spawnScreamParticles();
        if (w.isRemote) wod.blbackport.client.render.RenderBarrishee.tickGearSound(this);
        if (!w.isRemote && this.isScreaming() && !this.isScreamingBeam() && this.getScreamTimer() >= 25) this.breakBlocksForAOEScream();
        if (!w.isRemote) {
            if (this.isDoingSpecialAttack()) this.actionCooldown = 60;
            else if (this.actionCooldown > 0) this.actionCooldown--;
        }
        super.onLivingUpdate();
    }

    /** 1.12 PathNavigateBarrishee calls onPathingObstructed when stuck: here a path, a target and no progress for 40 ticks. */
    private void checkStuck(EntityLivingBase target) {
        if (target == null || this.getNavigator().noPath()) { // noPath
            this.stuckTicks = 0;
            return;
        }
        double dx = this.posX - this.stuckX, dz = this.posZ - this.stuckZ;
        if (dx * dx + dz * dz > 0.25D) {
            this.stuckX = this.posX;
            this.stuckZ = this.posZ;
            this.stuckTicks = 0;
        } else if (++this.stuckTicks >= 40) {
            this.stuckTicks = 0;
            if (this.isReadyForSpecialAttack()) this.setScreamTimer(0);
        }
    }

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        this.pushEntitiesAway();
    }

    @Override
    public AxisAlignedBB getBoundingBox() { return this.boundingBox; } // solid for others

    @Override
    public boolean canBePushed() { return false; } // canBePushed

    protected void pushEntitiesAway() {
        AxisAlignedBB box = this.boundingBox.getOffsetBoundingBox(this.motionX, this.motionY, this.motionZ); // getOffsetBoundingBox
        for (Object o : this.worldObj.getEntitiesWithinAABBExcludingEntity(this, box)) {
            Entity e = (Entity) o;
            if (!e.canBeCollidedWith() || !e.canBePushed()) continue;
            AxisAlignedBB eb = e.boundingBox;
            double dx = Math.max(box.minX - eb.maxX, eb.minX - box.maxX);
            double dz = Math.max(box.minZ - eb.maxZ, eb.minZ - box.maxZ);
            if (Math.abs(dz) < Math.abs(dx)) e.moveEntity(0, 0, (dz - 0.005D) * Math.signum(this.posZ - e.posZ));
            else e.moveEntity((dx - 0.005D) * Math.signum(this.posX - e.posX), 0, 0);
            e.moveEntity(0, -0.01D, 0);
        }
    }

    private void breakBlocksForAOEScream() {
        World w = this.worldObj;
        if (!w.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        float grow = 0.0275F * this.getScreamTimer();
        AxisAlignedBB b = this.boundingBox.expand(grow, 0, grow).addCoord(0, 1, 0); // expand, addCoord
        int minX = MathHelper.floor_double(b.minX), minY = MathHelper.floor_double(b.minY), minZ = MathHelper.floor_double(b.minZ);
        int maxX = MathHelper.floor_double(b.maxX), maxY = MathHelper.floor_double(b.maxY), maxZ = MathHelper.floor_double(b.maxZ);
        SludgeDungeons guard = SludgeDungeons.get(w);
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) for (int y = minY; y <= maxY; y++) {
            Block block = w.getBlock(x, y, z);
            if (block.isAir(w, x, y, z)) continue;
            if (block instanceof BlockMudBrickAlcove) {
                int meta = w.getBlockMetadata(x, y, z);
                if (BlockMudBrickAlcove.breakUrn(w, x, y, z)) {
                    int[] f = BlockMudBrickAlcove.front(meta);
                    this.spawnAshSprite(x + f[0], y, z + f[1]);
                }
            }
            if (block.getBlockHardness(w, x, y, z) >= 0 && block.canEntityDestroy(w, x, y, z, this)) {
                if (block instanceof BlockLootUrn) {
                    this.spawnAshSprite(x, y, z);
                    w.func_147480_a(x, y, z, true);
                } else if (!guard.isGuarded(x, y, z)) {
                    w.func_147480_a(x, y, z, true);
                }
            }
        }
    }

    private void spawnAshSprite(int x, int y, int z) {
        EntityAshSprite s = new EntityAshSprite(this.worldObj);
        s.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0.0F, 0.0F);
        s.setBoundOrigin(x, y, z);
        this.worldObj.spawnEntityInWorld(s);
    }

    private void spawnScreamParticles() {
        Vec3 look = this.getLook(1.0F).normalize(); // getLook, normalize
        float speed = 0.6F;
        int t = this.getScreamTimer();
        double y = this.posY + (t < 25 ? 0.8D + t * 0.0125F : 1.25D - (25 - t) * 0.025F);
        wod.blbackport.client.particle.SonicScreamFX.spawn(this.worldObj, this.posX, y, this.posZ,
                look.xCoord * speed, look.yCoord * speed, look.zCoord * speed, 10, 30, MathHelper.floor_float(this.ticksExisted * 3.3F),
                1.0F, 0.9F, 0.8F, 1.0F);
    }

    boolean isLookingAtAttackTarget(Entity e) {
        Vec3 look = this.getLook(1.0F).normalize();
        Vec3 to = Vec3.createVectorHelper(e.posX - this.posX, e.boundingBox.minY + e.getEyeHeight() - (this.posY + this.getEyeHeight()),
                e.posZ - this.posZ);
        double d = to.lengthVector();
        to = to.normalize();
        return look.dotProduct(to) > 1.0D - 0.025D / d && this.canEntityBeSeen(e);
    }

    public float getScreamingProgress(float pt) {
        return 1.0F / SCREAM_MAX * (this.prevScreamTimer + (this.getScreamTimer() - this.prevScreamTimer) * pt);
    }

    public boolean isDoingSpecialAttack() { return this.isScreaming() || this.isScreamingBeam() || this.isSlamming(); }

    public boolean isReadyForSpecialAttack() { return !this.isDoingSpecialAttack() && this.actionCooldown <= 0; }

    private void playSoundAt(String s, float volume, float pitch) {
        this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":" + s, volume, pitch);
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":barrishee.living"; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":barrishee.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":barrishee.death"; }

    @Override
    protected void func_145780_a(int x, int y, int z, Block b) { // playStepSound
        this.playSound(WoDBetweenlandsBackport.MODID + ":barrishee.step", 0.5F, 1F);
        this.playSound("tile.piston.in", 0.15F, 0.45F + this.rand.nextFloat() * 0.1F); // clank of the mechanism
    }

    /** Extra mechanical sounds (0.82, the author asked: it is a machine; 1.12 has only steps, scream, hurt and death). */
    void mechanical(String sound, float volume, float pitch) {
        this.worldObj.playSoundAtEntity(this, sound, volume, pitch);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !this.worldObj.isRemote) this.mechanical("random.anvil_land", 0.2F, 1.3F + this.rand.nextFloat() * 0.3F);
        return hurt;
    }

    /** Client: the gear rumble while it moves (RenderBarrishee.GearSound). */
    public Object gearSound;

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems: 1.12 barrishee.json
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.runeDoorKey), 0.0F);
        int r = this.rand.nextInt(7);
        float used = r < 1 ? 0.68F : r < 4 ? 0.5F : r < 6 ? 0.25F : 0.2F;
        ItemStack crystal = new ItemStack(BLItemRegistry.lifeCrystal);
        if (crystal.getMaxDamage() > 0) crystal.setItemDamage(Math.round(crystal.getMaxDamage() * used));
        this.entityDropItem(crystal, 0.0F);
    }

    // ---------------------------------------------------------------------------------------------------------- AI

    static class AIBlockBreakAttack extends EntityAIBase {
        final EntityBarrishee b;
        int cooldown;
        final int min, max;

        AIBlockBreakAttack(EntityBarrishee b, int min, int max) {
            this.b = b;
            this.min = min;
            this.max = max;
            this.cooldown = min + b.rand.nextInt(max - min);
            this.setMutexBits(MUTEX_SPECIAL_ATTACK | 1 | 2);
        }

        @Override
        public boolean shouldExecute() {
            return this.b.getAttackTarget() != null && this.b.isReadyForSpecialAttack() && this.cooldown-- < 0;
        }

        @Override
        public boolean continueExecuting() { return false; }

        @Override
        public void startExecuting() { this.b.setScreamTimer(0); }

        @Override
        public void resetTask() { this.cooldown = this.min + this.b.rand.nextInt(this.max - this.min); }
    }

    static class AISonicAttack extends EntityAIBase {
        final EntityBarrishee b;
        int cooldown, missileCount, shootCount;
        final int min, max;

        AISonicAttack(EntityBarrishee b, int min, int max) {
            this.b = b;
            this.min = min;
            this.max = max;
            this.cooldown = min + b.rand.nextInt(max - min);
            this.setMutexBits(MUTEX_SPECIAL_ATTACK | 1 | 2);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.b.getAttackTarget();
            if (t == null) return false;
            double d = this.b.getDistanceSqToEntity(t);
            return d >= 9.0D && d <= 144.0D && this.b.onGround && this.b.isReadyForSpecialAttack() && this.b.isLookingAtAttackTarget(t) && this.cooldown-- < 0;
        }

        @Override
        public boolean continueExecuting() { return this.b.getAttackTarget() != null && this.shootCount != -1 && this.missileCount != -1; }

        @Override
        public void startExecuting() {
            this.missileCount = 0;
            this.shootCount = 0;
            this.b.playSoundAt("barrishee.scream", 0.75F, 0.5F);
            this.b.setScreamTimer(0);
        }

        @Override
        public void resetTask() {
            this.cooldown = this.min + this.b.rand.nextInt(this.max - this.min);
            this.shootCount = -1;
            this.missileCount = -1;
            this.b.setIsScreamingBeam(false);
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.b.getAttackTarget();
            if (t == null) return;
            int distance = MathHelper.floor_float(this.b.getDistanceToEntity(t));
            if (this.b.getScreamTimer() >= 25) {
                this.b.setIsScreamingBeam(true);
                float f = (float) Math.atan2(t.posZ - this.b.posZ, t.posX - this.b.posX);
                if (++this.missileCount % 2 == 0) {
                    this.shootCount++;
                    double d2 = 2D + this.shootCount;
                    this.hit(MathHelper.floor_double(this.b.posX + MathHelper.cos(f) * d2), MathHelper.floor_double(this.b.posY + this.b.getEyeHeight()),
                            MathHelper.floor_double(this.b.posZ + MathHelper.sin(f) * d2));
                }
            }
            if (this.shootCount >= distance || this.shootCount >= 12 || t.isDead) this.resetTask();
        }

        private void hit(int x, int y, int z) {
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x, y - 0.25D, z, x + 1, y + 1.25D, z + 1);
            List<?> list = this.b.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
            for (Object o : list) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (e == this.b) continue;
                if (this.b.attackEntityAsMob(e)) {
                    float yaw = this.b.rotationYaw * (float) Math.PI / 180F;
                    e.knockBack(this.b, 0.75F, MathHelper.sin(yaw), -MathHelper.cos(yaw));
                }
            }
        }
    }

    static class AISlamAttack extends EntityAIBase {
        final EntityBarrishee b;
        int cooldown, missileCount, shootCount;
        final int min, max;

        AISlamAttack(EntityBarrishee b, int min, int max) {
            this.b = b;
            this.min = min;
            this.max = max;
            this.cooldown = min + b.rand.nextInt(max - min);
            this.setMutexBits(MUTEX_SPECIAL_ATTACK | 1);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.b.getAttackTarget();
            if (t == null) return false;
            double d = this.b.getDistanceSqToEntity(t);
            return d >= 9.0D && d <= 81.0D && this.b.onGround && this.b.isReadyForSpecialAttack() && this.cooldown-- < 0;
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase t = this.b.getAttackTarget();
            return t != null && this.shootCount != -1 && this.missileCount != -1 && this.b.isLookingAtAttackTarget(t);
        }

        @Override
        public void startExecuting() {
            this.missileCount = 0;
            this.shootCount = 0;
            this.b.setIsSlamming(true);
        }

        @Override
        public void resetTask() {
            this.cooldown = this.min + this.b.rand.nextInt(this.max - this.min);
            this.shootCount = -1;
            this.missileCount = -1;
            this.b.setIsSlamming(false);
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.b.getAttackTarget();
            if (t == null) return;
            World w = this.b.worldObj;
            int distance = MathHelper.floor_float(this.b.getDistanceToEntity(t));
            if (this.b.isLookingAtAttackTarget(t)) {
                float f = (float) Math.atan2(t.posZ - this.b.posZ, t.posX - this.b.posX);
                if (++this.missileCount % 2 == 0) {
                    this.shootCount++;
                    if (this.shootCount == 1) {
                        this.b.playSoundAt("wall.slam", 1F, 1F);
                        this.b.mechanical("random.anvil_land", 0.6F, 0.6F);
                    }
                    double d2 = 2.5D + this.shootCount;
                    int x = MathHelper.floor_double(this.b.posX + MathHelper.cos(f) * d2), y = MathHelper.floor_double(this.b.posY - 1D),
                            z = MathHelper.floor_double(this.b.posZ + MathHelper.sin(f) * d2);
                    Block block = w.getBlock(x, y, z);
                    float hardness = block.getBlockHardness(w, x, y, z);
                    if (block.isNormalCube() && !block.hasTileEntity(w.getBlockMetadata(x, y, z)) && hardness <= 5.0F && hardness >= 0.0F && block.isOpaqueCube()) {
                        EntityShockwaveBlock s = new EntityShockwaveBlock(w);
                        s.setOrigin(x, y, z, 10, x + 0.5D, z + 0.5D, this.b);
                        // no owner: with one the BL 1.7.10 wave deals "player" damage (EntityDamageSourceIndirect "player"),
                        // and Et Futurum's LivingHurtEvent casts such an attacker to EntityPlayer (crash 0.81); generic damage instead
                        s.setOwner("");
                        s.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0.0F, 0.0F);
                        s.setBlock(block, w.getBlockMetadata(x, y, z));
                        w.spawnEntityInWorld(s);
                    }
                }
            }
            if (this.shootCount >= distance || this.shootCount >= 9 || t.isDead) this.resetTask();
        }
    }

    /** 1.12 EntityAIAttackMelee(1, true) with reach squared 4 + target width. */
    static class AIMelee extends EntityAIBase {
        final EntityBarrishee b;
        int attackTick, delay;

        AIMelee(EntityBarrishee b) {
            this.b = b;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.b.getAttackTarget();
            return t != null && t.isEntityAlive();
        }

        @Override
        public void startExecuting() {
            this.delay = 0;
        }

        @Override
        public void resetTask() { this.b.getNavigator().clearPathEntity(); }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.b.getAttackTarget();
            if (t == null) return;
            this.b.getLookHelper().setLookPositionWithEntity(t, 30.0F, 30.0F);
            if (--this.delay <= 0) {
                this.delay = 4 + this.b.rand.nextInt(7);
                this.b.getNavigator().tryMoveToEntityLiving(t, 1.0D);
            }
            this.attackTick = Math.max(this.attackTick - 1, 0);
            if (this.b.getDistanceSqToEntity(t) <= 4.0D + t.width && this.attackTick <= 0) {
                this.attackTick = 20;
                this.b.swingItem();
                this.b.attackEntityAsMob(t);
            }
        }
    }

    // ---------------------------------------------------------------- stage 7: boss music through the Betweenlands' own music ticker
    // (BLMusicHandler plays it instead of the dimension music while the boss is within 32 blocks)

    @Override
    public String getMusicFile(net.minecraft.entity.player.EntityPlayer listener) { return "wodblbackport:barrishee.theme"; }

    @Override
    public double getMusicRange(net.minecraft.entity.player.EntityPlayer listener) { return 32.0D; }

    @Override
    public boolean isMusicActive(net.minecraft.entity.player.EntityPlayer listener) {
        return this.isEntityAlive() && this.worldObj.difficultySetting != net.minecraft.world.EnumDifficulty.PEACEFUL;
    }
}
