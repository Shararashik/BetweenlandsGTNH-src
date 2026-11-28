package wod.blbackport.entity.dungeon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.EntityLeech;
import thebetweenlands.entities.mobs.EntitySludgeBall;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.world.gen.mud.SludgeDungeons;

/**
 * 1.12 EntitySludgeMenace, the boss of the Sludge Worm Dungeon (part 8): a sludge arm 9 blocks long (16 segments, parts
 * from 0.2 at the tip to 0.95 at the base) growing up out of the decay pit control block (anchored there, it never travels).
 * 600 health, attack 6; projectiles, explosions and fire do nothing (axes deal double, as the wall root). Heals 1 every 12
 * ticks while no player is within 14 blocks (13 up/down). Targets the player that hurt it (8 blocks) and players.
 * Every 10..39 ticks idle with a target it starts an action (1.12 odds): SPIT_MOBS 18%: bulges travel up the arm and come
 * out of the tip as leeches (BL 1.7.10, up to 2 around), tiny worm egg sacs (3), large sludge worms (1), a series of 12
 * sludge balls (BL 1.7.10 EntitySludgeBall of the Dreadful Mummy, 6) or single ones, weights 25/15/10/50/30, for 200 ticks;
 * SWING 17%: the arm circles the pit for 300 ticks, faster and faster, knocking back what it hits; a player blocking with a
 * sword stops it 1 time in 3 (STUNNED, 150 ticks of twitching); POKE 33%: aims at the target for 40 ticks, then strikes; a
 * hit target is held at the tip (1.12 rides an invisible part; here it is put back to the tip every tick) and drained:
 * each bite heals the boss by 9; it lets go after 15 damage or 6 hits taken, or when the target is down to 4 health;
 * SLAM 32%: the arm rises, then slams down on the target's last position (tick 63): sludge jets come out of the floor
 * under every part. Any part touching the target (or other non-monsters) hits it, at most once a second.
 * Death: 130 ticks of thrashing, 800 experience every 5 ticks after tick 100 and 3000 at the end; the dungeon is marked
 * defeated (its block guard and maze spawns end). The boss bar is the Betweenlands one (IBossBL); music
 * boss/pit_of_decay_loop in 32 blocks. Loot: config "Sludge Menace Loot" (worldgen; default the valonite block; the 1.12
 * ring of dispersion and amulet slot do not exist in 1.7.10). Not ported: screen shake.
 */
public class EntitySludgeMenace extends EntityWallLivingRoot implements thebetweenlands.entities.mobs.boss.IBossBL, thebetweenlands.entities.IEntityMusic {

    public enum ActionState { IDLE, SLAM, POKE, SWING, SPIT_MOBS, STUNNED, DEATH }

    public enum BulgeType {
        LEECH(2, 25, 1, 0.01F, 0.8F, 1.0F), EGG_SAC(3, 15, 1, 0.01F, 0.9F, 1.0F), LARGE_SLUDGE_WORM(1, 10, 1, 0.01F, 1.2F, 1.6F),
        SLUDGE_BALL_SERIES(6, 50, 12, 0.07F, 0.7F, 1.0F), SLUDGE_BALL(6, 30, 1, 0.01F, 0.7F, 1.0F);

        public final int maxEntityCount, weight, spawnSeries;
        public final float speed, size, length;

        BulgeType(int max, int weight, int series, float speed, float size, float length) {
            this.maxEntityCount = max;
            this.weight = weight;
            this.spawnSeries = series;
            this.speed = speed;
            this.size = size;
            this.length = length;
        }

        Class<? extends Entity> entityType() {
            switch (this) {
                case LEECH: return EntityLeech.class;
                case EGG_SAC: return EntityTinyWormEggSac.class;
                case LARGE_SLUDGE_WORM: return EntityLargeSludgeWorm.class;
                default: return EntitySludgeBall.class;
            }
        }
    }

    public static class Bulge {
        public float renderPosition, renderSize;
        public BulgeType type;
        float prevSize, size, prevPosition, position;
    }

    private static final int W_ACTION = 29;
    private static final byte EVENT_START_ACTION = 90, EVENT_SLAM_HIT = 91, EVENT_BULGE = 92; // 92 + bulge ordinal

    protected int actionTimer;
    protected ActionState actionState = ActionState.IDLE;
    protected double[] actionTargetPos;
    protected int hitCounter;
    protected float damageCounter;
    protected final List<Bulge> bulges = new ArrayList<Bulge>();
    protected int bulgeSpawnCooldown, spawnSeriesCount;
    protected BulgeType spawnSeriesType;
    protected EntityLivingBase held;
    public int deathTicks;
    private double[] deathSpazzMotion = {0, 0, 0};

    public EntitySludgeMenace(World world) {
        super(world);
        this.experienceValue = 0;
        this.ignoreFrustumCheck = true; // ignoreFrustumCheck: the arm reaches 9 blocks out of the small box at the anchor
    }

    @Override
    protected void initRootAI() {
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, false));
        this.tasks.addTask(1, new AIMenaceArmAttack(this));
        this.tasks.addTask(2, new AIAction(this, 10, 40));
    }

    @Override protected float getNodeSize(int node) { return 0.2F + node / (float) this.getNumSegments() * 0.75F; }
    @Override protected int getNumSegments() { return 16; }
    @Override protected float getFullArmWidth() { return 0.55F; }
    @Override protected float getArmLengthSlack() { return 0.25F; }
    @Override protected float getMaxArmLength() { return 9.0F; }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_ACTION, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(600.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    /** Spawn egg: anchored in the block under it, arm up (1.12 onInitialSpawn). */
    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        this.anchorUp(MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY) - 1, MathHelper.floor_double(this.posZ));
        return data;
    }

    public void anchorUp(int x, int y, int z) {
        this.setPositionToAnchor(new int[] {x, y, z}, UP, NORTH);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public boolean isInRangeToRenderDist(double distSq) { return distSq < 128 * 128; } // isInRangeToRenderDist

    @Override public boolean canResideInBlock(int x, int y, int z, int facing, int facingUp) { return true; }
    @Override protected boolean isTravelBlocked() { return true; }
    @Override protected boolean canDespawn() { return false; } // canDespawn

    // ------------------------------------------------------------------------------------------------ boss bar

    @Override public float getMaxBossHealth() { return this.getMaxHealth(); }
    @Override public float getBossHealth() { return this.getHealth(); }
    @Override public IChatComponent getBossName() { return this.func_145748_c_(); }

    // ------------------------------------------------------------------------------------------------ sounds

    @Override protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":sludgeMenace.living"; }
    @Override protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":sludgeMenace.hurt"; }
    @Override protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":sludgeMenace.death"; }
    @Override protected float getSoundPitch() { return 1.0F; }
    @Override public int getTalkInterval() { return 120; } // getTalkInterval

    private void sound(String name, float vol) {
        this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":" + name, vol, 1.0F);
    }

    // ------------------------------------------------------------------------------------------------ state

    public ActionState getActionState() { return this.actionState; }

    @Override
    public float getArmSize(float pt) {
        if (this.ticksExisted < 10) return (float) Math.pow((this.ticksExisted + pt) / 10.0F, 6.0F);
        if (this.deathTicks > 0) return (float) Math.max(0, 1 - Math.pow(this.deathTicks / 130.0F, 8.0F));
        return 1.0F;
    }

    @Override
    public float getHoleDepthPercent(float pt) { return 1.0F; }

    protected void startAction(ActionState a) {
        this.actionState = a;
        this.actionTimer = 0;
        if (!this.worldObj.isRemote) {
            this.dataWatcher.updateObject(W_ACTION, Byte.valueOf((byte) a.ordinal()));
            this.worldObj.setEntityState(this, EVENT_START_ACTION);
            if (a != ActionState.POKE) this.release();
        }
    }

    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        if (id == EVENT_START_ACTION) {
            this.actionState = ActionState.values()[this.dataWatcher.getWatchableObjectByte(W_ACTION)];
            this.actionTimer = 0;
        } else if (id == EVENT_SLAM_HIT) {
            this.startSlamHit();
        } else if (id >= EVENT_BULGE && id < EVENT_BULGE + BulgeType.values().length) {
            this.addBulge(BulgeType.values()[id - EVENT_BULGE]);
        } else {
            super.handleHealthUpdate(id);
        }
    }

    protected void addBulge(BulgeType type) {
        Bulge b = new Bulge();
        b.size = b.prevSize = b.renderSize = type.size;
        b.type = type;
        this.bulges.add(b);
        if (!this.worldObj.isRemote) this.worldObj.setEntityState(this, (byte) (EVENT_BULGE + type.ordinal()));
    }

    public List<Bulge> getBulges(float pt) {
        for (Bulge b : this.bulges) {
            b.renderPosition = b.prevPosition + (b.position - b.prevPosition) * pt;
            b.renderSize = b.prevSize + (b.size - b.prevSize) * pt;
        }
        return this.bulges;
    }

    protected void startSlamHit() {
        this.sound("wall.slam", 2.0F);
        this.sound("sludgeMenace.attack", 1.0F);
        if (!this.worldObj.isRemote) this.worldObj.setEntityState(this, EVENT_SLAM_HIT);
    }

    // ------------------------------------------------------------------------------------------------ update

    @Override
    public void onUpdate() {
        World w = this.worldObj;
        if (w.isRemote) this.actionState = ActionState.values()[this.dataWatcher.getWatchableObjectByte(W_ACTION)];
        if (this.actionState != ActionState.IDLE) this.actionTimer++;
        else this.actionTimer = 0;

        double[] g = {0, 0.5D, 0};
        if (this.actionState == ActionState.SLAM) g = new double[] {0, 0, 0};
        else if (this.actionState == ActionState.POKE) g = new double[] {0, 0.8D, 0};
        else if (this.actionState == ActionState.STUNNED) {
            float s = 0.2F;
            g = new double[] {(this.rand.nextFloat() - 0.5F) * s, (this.rand.nextFloat() - 0.5F) * s, (this.rand.nextFloat() - 0.5F) * s};
        }
        int i = 0;
        for (ArmSegment seg : this.armSegments) {
            seg.motion = scale(g, 1 - i / (float) this.armSegments.size());
            i++;
        }

        super.onUpdate();

        this.updateBulges();

        if (w.isRemote) {
            this.tipParticles();
        } else if (this.isEntityAlive()) {
            if (this.ticksExisted % 12 == 0 && this.getHealth() < this.getMaxHealth()) {
                boolean near = false;
                for (Object o : w.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.expand(14, 14, 14))) {
                    EntityPlayer p = (EntityPlayer) o;
                    double dx = p.posX - this.posX, dz = p.posZ - this.posZ;
                    if (dx * dx + dz * dz <= 14 * 14 && Math.abs(p.posY - this.posY) <= 13) near = true;
                }
                if (!near) this.heal(1); // heal
            }
            this.holdGrabbed();
        }
    }

    private double[] tip() { return new double[] {this.rootTip.posX, this.rootTip.posY, this.rootTip.posZ}; }

    private double[] tipDir() {
        Entity[] parts = this.getParts();
        Entity last = parts[parts.length - 1], prev = parts[parts.length - 2];
        // 1.12: direction from the second last to the last part (the end of the arm)
        return norm(sub(new double[] {last.posX, last.posY, last.posZ}, new double[] {prev.posX, prev.posY, prev.posZ}));
    }

    private void tipParticles() {
        double[] t = this.tip(), d = this.tipDir();
        double x = t[0], y = t[1] + this.rootTip.height / 2, z = t[2];
        this.worldObj.spawnParticle("mobSpell", x + d[0] * 0.3, y + d[1] * 0.3, z + d[2] * 0.3, 100 / 255.0D, 70 / 255.0D, 0.0D);
    }

    protected void updateBulges() {
        Iterator<Bulge> it = this.bulges.iterator();
        while (it.hasNext()) {
            Bulge b = it.next();
            b.prevPosition = b.position;
            b.prevSize = b.size;
            b.position += b.type.speed;
            if (b.position >= 0.95F) b.size = Math.max(0, b.size - 0.1F);
            if (b.position >= 1.0F) {
                b.position = 1.0F;
                it.remove();
                if (!this.worldObj.isRemote) this.spit(b.type);
            }
        }
    }

    private void spit(BulgeType type) {
        World w = this.worldObj;
        Entity mob;
        switch (type) {
            case LEECH: mob = new EntityLeech(w); break;
            case EGG_SAC: mob = new EntityTinyWormEggSac(w); break;
            case LARGE_SLUDGE_WORM: mob = new EntityLargeSludgeWorm(w); break;
            default: mob = new EntitySludgeBall(w, this); break;
        }
        double[] d = this.tipDir(), t = this.tip();
        mob.setPosition(t[0] - d[0] * 0.5, t[1] - d[1] * 0.5, t[2] - d[2] * 0.5);
        mob.motionX = d[0] * 0.85;
        mob.motionY = d[1] * 0.85;
        mob.motionZ = d[2] * 0.85;
        if (mob instanceof EntityLeech && this.getAttackTarget() != null) ((EntityLeech) mob).setAttackTarget(this.getAttackTarget()); // setAttackTarget
        w.spawnEntityInWorld(mob);
        this.sound("sludgeMenace.spit", 1.0F);
    }

    // ------------------------------------------------------------------------------------------------ grab (POKE)

    private void holdGrabbed() {
        EntityLivingBase h = this.held;
        if (h == null) return;
        if (h.isDead || this.actionState != ActionState.POKE || !this.isEntityAlive()) {
            this.release();
            return;
        }
        double[] t = this.tip();
        double ty = t[1] - h.height / 2;
        h.motionX = h.motionY = h.motionZ = 0;
        h.fallDistance = 0;
        if (h instanceof EntityPlayerMP) {
            double dx = h.posX - t[0], dy = h.posY - ty, dz = h.posZ - t[2];
            if (dx * dx + dy * dy + dz * dz > 0.04) ((EntityPlayerMP) h).playerNetServerHandler.setPlayerLocation(t[0], ty, t[2], h.rotationYaw, h.rotationPitch);
        } else {
            h.setPosition(t[0], ty, t[2]);
        }
    }

    private void release() {
        this.held = null;
    }

    // ------------------------------------------------------------------------------------------------ combat

    @Override
    public boolean attackEntityAsMob(Entity target) { // attackEntityAsMob
        boolean damaged = super.attackEntityAsMob(target);
        this.sound("sludgeMenace.attack", 1.0F);
        if (this.actionState == ActionState.POKE) {
            if (target == this.getAttackTarget() && this.actionTimer >= 40 && target instanceof EntityLivingBase) {
                this.held = (EntityLivingBase) target;
                if (damaged) this.heal(6.0F * 1.5F);
            }
        } else if (this.actionState == ActionState.SWING) {
            if (!damaged && target instanceof EntityPlayer && ((EntityPlayer) target).isBlocking() && this.rand.nextInt(3) == 0) { // isBlocking
                this.startAction(ActionState.STUNNED);
            } else if (damaged && target instanceof EntityLivingBase) {
                float dx = (float) (this.rootTip.posX - this.posX), dz = (float) (this.rootTip.posZ - this.posZ);
                float l = MathHelper.sqrt_float(dx * dx + dz * dz);
                if (l > 1.0E-4F) ((EntityLivingBase) target).knockBack(this, 1.75F, dz / l, -dx / l); // knockBack
            }
        }
        return damaged;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.isProjectile() || source.isExplosion() || source.isFireDamage()) return false; // projectile, explosion, fire
        if (this.deathTicks > 0) return false;
        if (super.attackEntityFrom(source, amount)) {
            if (!this.worldObj.isRemote && this.actionState == ActionState.POKE) {
                this.damageCounter += amount;
                this.hitCounter++;
                if ((this.damageCounter >= 15 || this.hitCounter >= 6) && this.held != null) {
                    this.release();
                    this.startAction(ActionState.IDLE);
                }
            }
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ arm targets

    @Override
    protected double[] updateTargetTipPos(double[] start, float maxLen, double[] fwd, double[] up) {
        switch (this.actionState) {
            case DEATH: return this.deathTip();
            case SLAM: return this.slamTip(start, maxLen);
            case POKE: return this.pokeTip(start, maxLen, fwd);
            case SWING: return this.swingTip(start, maxLen);
            case SPIT_MOBS: return this.spitTip(start, maxLen, fwd, up);
            case STUNNED: return this.stunnedTip();
            default: return this.idleTip(start, maxLen, fwd, up);
        }
    }

    private static double[] approach(double[] from, double[] to, double max) {
        double[] d = sub(to, from);
        return add(from, scale(norm(d), Math.min(len(d), max)));
    }

    private double[] targetCenter() {
        EntityLivingBase t = this.getAttackTarget();
        return t == null ? null : new double[] {t.posX, t.boundingBox.minY + t.height / 2, t.posZ};
    }

    private double[] deathTip() {
        if (this.rand.nextInt(2) == 0) {
            float v = 2.0F + this.rand.nextFloat() * 4.0F;
            this.deathSpazzMotion = new double[] {(this.rand.nextFloat() - 0.5F) * v, (this.rand.nextFloat() - 0.5F) * v + 1.25F, (this.rand.nextFloat() - 0.5F) * v};
        }
        return add(this.tip(), this.deathSpazzMotion);
    }

    private double[] stunnedTip() {
        if (this.actionTimer >= 150) this.startAction(ActionState.IDLE);
        double[] move = scale(norm(sub(new double[] {this.posX, this.posY, this.posZ}, this.tip())), 0.02F);
        float s = 0.2F;
        return add(this.tip(), new double[] {(this.rand.nextFloat() - 0.5F) * s + move[0], (this.rand.nextFloat() - 0.5F) * s + 0.01F, (this.rand.nextFloat() - 0.5F) * s + move[2]});
    }

    private double[] idleTip(double[] start, float maxLen, double[] fwd, double[] up) {
        float flail = this.isSwingInProgress ? (1 - this.swingProgress) : this.hurtTime > 0 ? (this.hurtTime / (float) this.maxHurtTime) * 0.5F : 0.0F;
        this.armMovementTicks += 1 + (int) (flail * 10);
        float ix = MathHelper.cos(this.armMovementTicks / 9.0F) * 1.25F, iy = MathHelper.sin(this.armMovementTicks / 7.0F) * 0.25F,
                iz = (MathHelper.cos(this.armMovementTicks / 15.0F) + 1) * 0.75F;
        double[] target = add(start, scale(fwd, maxLen));
        double[] tc = this.targetCenter();
        if (tc != null) target = tc;
        float fp = (float) dot(fwd, sub(target, start));
        float oz = fp < 1.0F ? 1.0F - fp : 0.0F;
        target = add(add(add(target, scale(up, iy)), scale(cross(fwd, up), ix)), scale(fwd, oz - iz));
        return approach(this.tip(), target, 0.125D + flail * 0.8D);
    }

    private double[] swingTip(double[] start, float maxLen) {
        float prevDrive = (this.actionTimer - 1) * 0.07F * (1.0F + (this.actionTimer - 1) / 300.0F * 2.0F);
        float drive = this.actionTimer * 0.07F * (1.0F + this.actionTimer / 300.0F * 2.0F);
        float pm = prevDrive % ((float) Math.PI * 2), dm = drive % ((float) Math.PI * 2);
        if (pm <= 1.0F && dm > 1.0F) this.sound("sludgeMenace.attack", 1.0F);
        if (this.actionTimer >= 300) this.startAction(ActionState.IDLE);
        float sl = maxLen + 0.2F;
        double[] target = add(start, new double[] {Math.cos(drive) * sl, 1.8F + (Math.sin(drive * 0.28F) + 1) * 2.2F, Math.sin(drive) * sl});
        return approach(this.tip(), target, 0.5D + this.actionTimer / 300.0F * 2.5D);
    }

    private double[] pokeTip(double[] start, float maxLen, double[] fwd) {
        if (this.held != null) {
            if (this.held.getHealth() <= 4.0F) {
                this.release();
                this.startAction(ActionState.IDLE);
                return this.tip();
            }
            this.armMovementTicks++;
            float ix = MathHelper.cos(this.armMovementTicks / 4.0F) * 0.75F, iy = MathHelper.sin(this.armMovementTicks / 3.0F) * 0.75F,
                    iz = (MathHelper.cos(this.armMovementTicks / 8.0F) + 1) * 0.25F;
            double[] base = this.actionTargetPos != null ? this.actionTargetPos : this.tip();
            return add(base, new double[] {ix, iy + 1.5F, iz});
        }
        if (this.actionTimer >= 70) this.startAction(ActionState.IDLE);
        this.damageCounter = 0;
        this.hitCounter = 0;
        float drive = this.actionTimer;
        EntityLivingBase t = this.getAttackTarget();
        if (drive < 43 && t != null) this.actionTargetPos = new double[] {t.posX, t.boundingBox.minY, t.posZ};
        if (drive < 40) {
            double[] bend = add(start, scale(fwd, maxLen));
            double[] dir = {3, 0, 0};
            if (t != null) dir = scale(norm(sub(new double[] {t.posX, t.boundingBox.minY, t.posZ}, bend)), 5);
            return add(bend, dir);
        } else if (drive < 48) {
            float speed = (drive - 40) / 8.0F * 4.0F;
            double[] target = add(start, scale(fwd, maxLen));
            if (this.actionTargetPos != null) target = add(this.actionTargetPos, new double[] {0, t != null ? t.height / 2 : 0, 0});
            return approach(this.tip(), target, speed);
        }
        return this.tip();
    }

    private double[] slamTip(double[] start, float maxLen) {
        float drive = this.actionTimer;
        EntityLivingBase t = this.getAttackTarget();
        if (drive < 58 && t != null) this.actionTargetPos = new double[] {t.posX, t.boundingBox.minY, t.posZ};
        float rot;
        if (drive < 20) rot = (float) Math.PI / 2;
        else if (drive < 60) {
            float slap = (drive - 20) / 40.0F;
            rot = (float) Math.pow(slap, 6 + slap * 6) * (float) (Math.PI / 2) + (float) Math.PI / 2;
        } else rot = (float) Math.PI;
        double[] dir = {maxLen + 1, 0, 0};
        if (this.actionTargetPos != null) dir = scale(norm(sub(start, this.actionTargetPos)), maxLen + 1.0F);
        if (this.actionTimer >= 90) this.startAction(ActionState.IDLE);
        if (!this.worldObj.isRemote && this.actionTimer == 63) {
            this.startSlamHit();
            World w = this.worldObj;
            for (Entity part : this.getParts()) {
                int x = MathHelper.floor_double(part.posX), y = MathHelper.floor_double(part.posY) - 1, z = MathHelper.floor_double(part.posZ);
                Integer sy = null;
                if (!w.isAirBlock(x, y, z)) sy = y;
                else for (int k = 0; k < 5; k++) {
                    y++;
                    if (w.isAirBlock(x, y, z)) { sy = y - 1; break; }
                }
                if (sy != null) {
                    EntitySludgeJet jet = new EntitySludgeJet(w);
                    jet.setLocationAndAngles(part.posX + this.rand.nextFloat() - 0.5F, sy + 0.5D, part.posZ + this.rand.nextFloat() - 0.5F, 0, 0);
                    w.spawnEntityInWorld(jet);
                }
            }
        }
        double l = len(dir);
        double[] target = add(start, new double[] {dir[0] * Math.cos(rot), Math.sin(rot) * l, dir[2] * Math.cos(rot)});
        return approach(this.tip(), target, 0.5D + this.actionTimer / 90.0F * 5.0D);
    }

    private double[] spitTip(double[] start, float maxLen, double[] fwd, double[] up) {
        World w = this.worldObj;
        if (!w.isRemote && this.actionTimer < 200 && this.bulgeSpawnCooldown-- <= 0) {
            if (this.spawnSeriesType == null) {
                AxisAlignedBB box = this.boundingBox.expand(12, 1, 12).addCoord(0, 11, 0); // expand, addCoord
                List<BulgeType> avail = new ArrayList<BulgeType>();
                int total = 0;
                for (BulgeType bt : BulgeType.values()) {
                    int inBulges = 0;
                    for (Bulge b : this.bulges) if (b.type == bt) inBulges++;
                    if (w.getEntitiesWithinAABB(bt.entityType(), box).size() + inBulges < bt.maxEntityCount && (bt.spawnSeries <= 1 || this.bulges.isEmpty())) {
                        avail.add(bt);
                        total += bt.weight;
                    }
                }
                if (total > 0) {
                    int r = this.rand.nextInt(total);
                    BulgeType pick = avail.get(0);
                    for (BulgeType bt : avail) {
                        r -= bt.weight;
                        if (r < 0) { pick = bt; break; }
                    }
                    this.addBulge(pick);
                    if (pick.spawnSeries > 1) {
                        this.spawnSeriesCount = pick.spawnSeries;
                        this.spawnSeriesType = pick;
                    }
                }
            } else {
                this.addBulge(this.spawnSeriesType);
                if (--this.spawnSeriesCount <= 0) {
                    this.spawnSeriesCount = 0;
                    this.spawnSeriesType = null;
                }
            }
            this.bulgeSpawnCooldown = this.spawnSeriesType == null ? 15 + this.rand.nextInt(15) : 4;
        }
        if (this.actionTimer >= 200 && this.bulges.isEmpty()) this.startAction(ActionState.IDLE);

        Bulge next = null;
        float furthest = 0;
        for (Bulge b : this.bulges) if (b.position > furthest) { furthest = b.position; next = b; }
        this.armMovementTicks++;
        double[] target = add(start, scale(fwd, maxLen + 1.0F));
        EntityLivingBase t = this.getAttackTarget();
        if (next != null && next.type == BulgeType.LARGE_SLUDGE_WORM) {
            target = add(add(start, scale(fwd, maxLen / 2)), new double[] {Math.cos(this.ticksExisted * 0.05F) * 2, 0, Math.sin(this.ticksExisted * 0.05F) * 2});
        } else if (next != null && next.type == BulgeType.LEECH && t != null) {
            double[] bend = add(start, scale(fwd, maxLen));
            target = add(bend, scale(norm(sub(new double[] {t.posX, t.posY, t.posZ}, bend)), 5));
        } else {
            float ix = MathHelper.cos(this.armMovementTicks / 9.0F) * 0.75F, iy = MathHelper.sin(this.armMovementTicks / 7.0F) * 0.75F,
                    iz = (MathHelper.cos(this.armMovementTicks / 15.0F) + 1) * 0.25F;
            float fp = (float) dot(fwd, sub(target, start));
            float oz = fp < 1.0F ? 1.0F - fp : 0.0F;
            target = add(add(add(target, scale(up, iy)), scale(cross(fwd, up), ix)), scale(fwd, oz - iz));
        }
        return approach(this.tip(), target, 0.5D);
    }

    // ------------------------------------------------------------------------------------------------ death

    @Override
    protected void onDeathUpdate() { // onDeathUpdate
        this.deathTicks++;
        World w = this.worldObj;
        if (w.isRemote) return;
        if (this.actionState != ActionState.DEATH) this.startAction(ActionState.DEATH);
        if (this.deathTicks > 100 && this.deathTicks % 5 == 0) this.xp(800);
        if (this.deathTicks > 130) {
            this.xp(3000);
            this.dropLoot();
            int x = MathHelper.floor_double(this.posX), y = MathHelper.floor_double(this.posY) + 2, z = MathHelper.floor_double(this.posZ);
            SludgeDungeons data = SludgeDungeons.get(w);
            SludgeDungeons.Dungeon d = data.dungeonAt(x, y, z);
            if (d != null) {
                d.defeated = true;
                data.markDirty(); // markDirty
            }
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sludge Menace defeated at %d %d %d%s", x, y, z, d != null ? ", dungeon at " + d.x + " " + d.y + " " + d.z + " defeated" : " (no dungeon here)");
            this.setDead();
        }
    }

    /** Config "Sludge Menace Loot" (worldgen): "modid:name[:meta[:count]]" per line; default the valonite block. */
    private void dropLoot() {
        for (String line : wod.blbackport.world.BackportDecorator.sludgeMenaceLoot) {
            String l = line == null ? "" : line.trim();
            if (l.isEmpty()) continue;
            String[] p = l.split(":");
            if (p.length < 2) {
                cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Sludge Menace Loot: bad entry \"%s\"", l);
                continue;
            }
            net.minecraft.item.Item item = cpw.mods.fml.common.registry.GameRegistry.findItem(p[0], p[1]);
            if (item == null) {
                net.minecraft.block.Block b = cpw.mods.fml.common.registry.GameRegistry.findBlock(p[0], p[1]);
                if (b != null) item = net.minecraft.item.Item.getItemFromBlock(b); // getItemFromBlock
            }
            if (item == null) {
                cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Sludge Menace Loot: unknown item \"%s\"", l);
                continue;
            }
            int meta = 0, count = 1;
            try {
                if (p.length > 2 && !p[2].equals("*")) meta = Integer.parseInt(p[2].trim());
                if (p.length > 3) count = Math.max(1, Integer.parseInt(p[3].trim()));
            } catch (NumberFormatException ex) {
                cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Sludge Menace Loot: bad number in \"%s\"", l);
            }
            while (count > 0) {
                int n = Math.min(count, item.getItemStackLimit()); // getItemStackLimit
                this.entityDropItem(new net.minecraft.item.ItemStack(item, n, meta), 1.0F); // entityDropItem
                count -= n;
            }
        }
    }

    private void xp(int xp) {
        while (xp > 0) {
            int drop = EntityXPOrb.getXPSplit(xp);
            xp -= drop;
            this.worldObj.spawnEntityInWorld(new EntityXPOrb(this.worldObj, this.posX, this.posY + this.height / 2.0D, this.posZ, drop));
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.deathTicks = nbt.getInteger("deathTicks");
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("deathTicks", this.deathTicks);
    }

    // ------------------------------------------------------------------------------------------------ AI

    /** 1.12 AISludgeMenaceArmAttack: every part touching the target or another non-monster hits it, once a second. */
    protected static class AIMenaceArmAttack extends EntityAIBase {
        private final EntitySludgeMenace m;
        private int cooldown;

        AIMenaceArmAttack(EntitySludgeMenace m) { this.m = m; }

        @Override public boolean shouldExecute() { return this.m.getAttackTarget() != null; }

        @Override
        public void updateTask() {
            Entity target = this.m.getAttackTarget();
            if (this.cooldown > 0) { this.cooldown--; return; }
            if (target == null || !this.m.isEntityAlive()) return;
            boolean attacked = false;
            Set<Entity> done = new HashSet<Entity>();
            for (Entity part : this.m.getParts()) {
                if (!done.contains(target) && target.boundingBox.intersectsWith(part.boundingBox)) {
                    attacked = true;
                    if (this.m.attackEntityAsMob(target)) done.add(target);
                }
                for (Object o : this.m.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, part.boundingBox)) {
                    EntityLivingBase e = (EntityLivingBase) o;
                    if (e instanceof IMob || e == target || e == this.m || done.contains(e)) continue;
                    attacked = true;
                    if (this.m.attackEntityAsMob(e)) done.add(e);
                }
            }
            if (attacked) {
                this.m.swingItem(); // swingItem
                this.cooldown = 20;
            }
        }
    }

    /** 1.12 AIAction: with a target and idle, every 10..39 ticks one of the actions. */
    protected static class AIAction extends EntityAIBase {
        private final EntitySludgeMenace m;
        private final int min, max;
        private int cooldown;

        AIAction(EntitySludgeMenace m, int min, int max) {
            this.m = m;
            this.min = min;
            this.max = max;
            this.cooldown = min + 5;
        }

        @Override
        public boolean shouldExecute() {
            return this.m.actionState == ActionState.IDLE && this.m.getAttackTarget() != null && this.m.isEntityAlive() && this.cooldown-- <= 0;
        }

        @Override public boolean continueExecuting() { return false; }

        @Override
        public void startExecuting() {
            int nr = this.m.rand.nextInt(100);
            if (nr <= 17) this.m.startAction(ActionState.SPIT_MOBS);
            else if (nr <= 34) this.m.startAction(ActionState.SWING);
            else if (nr <= 67) this.m.startAction(ActionState.POKE);
            else this.m.startAction(ActionState.SLAM);
        }

        @Override
        public void resetTask() { this.cooldown = this.min + this.m.rand.nextInt(this.max - this.min); } // resetTask
    }

    // ---------------------------------------------------------------- stage 7: boss music through the Betweenlands' own music ticker
    // (BLMusicHandler plays it instead of the dimension music while the boss is within 32 blocks)

    @Override
    public String getMusicFile(net.minecraft.entity.player.EntityPlayer listener) { return "wodblbackport:sludgeMenace.theme"; }

    @Override
    public double getMusicRange(net.minecraft.entity.player.EntityPlayer listener) { return 32.0D; }

    @Override
    public boolean isMusicActive(net.minecraft.entity.player.EntityPlayer listener) {
        return this.isEntityAlive() && this.worldObj.difficultySetting != net.minecraft.world.EnumDifficulty.PEACEFUL;
    }
}
