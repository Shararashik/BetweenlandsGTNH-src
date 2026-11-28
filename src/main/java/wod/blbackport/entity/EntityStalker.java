package wod.blbackport.entity;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntitySenses;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;
import wod.blbackport.entity.climber.EntityClimberBase;
import wod.blbackport.util.V3;

/**
 * Port of the 1.12 EntityStalker (pitstone caves): climbs walls and ceilings, stalks its target out of view (prefers
 * paths above the ground, behind the target and not too close, to the ceiling above the target), flees when looked at,
 * after 10 s in view stops stalking (paralysis screech within 16 blocks). Drops from the ceiling on a target 3+ blocks
 * below within 5 blocks, breaks light sources out of the target's view (mob griefing), scurries away when looked at
 * directly, screeches for 1..3 allies once below half health. 40 health, 10 damage, 30 XP, no loot, no fall damage.
 * Differences: the 1.12 Root Bound elixir of the paralysis (no moving, no jumping) is Slowness XI here (1.7.10 BL has
 * no such elixir), the sonic scream particles are client/particle/SonicScreamFX, path search: see ClimberNavigator.
 */
public class EntityStalker extends EntityClimberBase implements IMob, ISpawnLogged {

    private static final int SCREECHING = 20, DROP = 21;

    protected boolean restrictToPitstone = false;
    protected int maxPathingTargetHeight = 10;
    protected boolean isStalking = true;
    protected float farAnglePathingPenalty = 1.0f, farAngle = 90.0f, nearAnglePathingPenalty = 2.0f, nearAngle = 65.0f;
    protected float stalkingDistanceNear = 4.0f, stalkingDistanceFar = 8.0f, stalkingDistancePenalty = 4.0f;
    protected boolean isFleeingFromView;
    protected int inViewTimer = 0;
    protected int checkSeenTimer = 20;
    protected boolean canStalkerBeSeen = false;

    public double[] eyeRotation = new double[3], prevEyeRotation = new double[3], eyeRotationTarget = new double[3];
    private int nextEyeRotate = 1;
    public int animationOffset;
    private boolean canCallAllies = true;
    public int screechingTicks = 0, prevScreechingTicks = 0;

    public EntityStalker(World world) {
        super(world);
        this.experienceValue = 30; // experienceValue
        this.animationOffset = this.rand.nextInt(200);
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AIDropAttack(this));
        this.tasks.addTask(2, new AIScurry(this, 1.75f));
        this.tasks.addTask(3, new AIScreech(this, 80, 160, 1, 3));
        this.tasks.addTask(4, new AIBreakLightSources(this));
        this.tasks.addTask(5, new EntityAIAttackMeleeBL(this, 1.1D, false, (this.width * 2.0F) * (this.width * 2.0F)));
        this.tasks.addTask(6, new EntityAIMoveTowardsRestriction(this, 1.0D));
        this.tasks.addTask(7, new EntityAIWander(this, 0.75D));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 1, false, false));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(SCREECHING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DROP, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage); // registerAttribute(attackDamage)
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40.0D);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D); // knockbackResistance
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) { // onSpawnWithEgg (1.12 onInitialSpawn)
        if (this.posY < WorldProviderBetweenlands.PITSTONE_HEIGHT + 3 && this.worldObj.provider instanceof WorldProviderBetweenlands) {
            this.restrictToPitstone = true;
        }
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("restrictToPitstone", this.restrictToPitstone);
        nbt.setBoolean("canCallAllies", this.canCallAllies);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.restrictToPitstone = nbt.getBoolean("restrictToPitstone");
        this.canCallAllies = nbt.getBoolean("canCallAllies");
        this.loadedFromDisk = true;
    }

    public void setCanCallAllies(boolean b) { this.canCallAllies = b; }

    public boolean canCallAllies() { return this.canCallAllies; }

    public void setScreeching(boolean b) { this.dataWatcher.updateObject(SCREECHING, Byte.valueOf((byte) (b ? 1 : 0))); }

    public boolean isScreeching() { return this.dataWatcher.getWatchableObjectByte(SCREECHING) != 0; }

    public void setDropping(boolean b) {
        if (this.isDropping() != b) this.dataWatcher.updateObject(DROP, Byte.valueOf((byte) (b ? 1 : 0)));
    }

    public boolean isDropping() { return this.dataWatcher.getWatchableObjectByte(DROP) != 0; }

    @Override
    public float getMovementSpeed() {
        return super.getMovementSpeed() + (this.isStalking && this.isFleeingFromView ? 0.25f : 0.0f);
    }

    /** 1.12 view angle (degrees) of a point from the target's eyes, measured from one block behind the eyes. */
    private static float viewAngle(EntityLivingBase target, V3 p) {
        V3 look = V3.look(target);
        V3 dir = p.sub(V3.eyes(target).sub(look)).normalize();
        return (float) Math.toDegrees(Math.acos(MathHelper.clamp_double(look.dot(dir), -1, 1)));
    }

    @Override
    public float getPathingMalus(int x, int y, int z) {
        float penalty = 0;
        if (this.restrictToPitstone && this.posY > WorldProviderBetweenlands.PITSTONE_HEIGHT + 3 && y >= this.posY) {
            penalty += Math.min((y - this.posY) * 0.5f, 8);
        }
        if (this.isStalking) {
            int height = 0;
            while (y - height > 0 && height < 8) {
                height++;
                if (!this.worldObj.isAirBlock(x, y - height, z)) break;
            }
            penalty += Math.max(0, 6 - height) * 0.1f;
            EntityLivingBase target = this.getAttackTarget();
            if (target != null) {
                V3 c = new V3(x + 0.5f, y + 0.5f, z + 0.5f);
                float angle = viewAngle(target, c);
                penalty += Math.max(0, this.nearAngle - angle) / this.nearAngle * this.nearAnglePathingPenalty;
                penalty += Math.max(0, (this.farAngle - this.nearAngle) - (angle - this.nearAngle)) / (this.farAngle - this.nearAngle) * this.farAnglePathingPenalty;
                double dst = c.distanceTo(V3.eyes(target));
                penalty += (1 - (MathHelper.clamp_double(dst, this.stalkingDistanceNear, this.stalkingDistanceFar) - this.stalkingDistanceNear)
                        / (this.stalkingDistanceFar - this.stalkingDistanceNear)) * this.stalkingDistancePenalty;
            }
        }
        return penalty;
    }

    @Override
    public boolean isPathNodeAllowed(int x, int y, int z) {
        if (this.restrictToPitstone && this.posY <= WorldProviderBetweenlands.PITSTONE_HEIGHT + 3 && y >= WorldProviderBetweenlands.PITSTONE_HEIGHT + 2) {
            return false;
        }
        if (this.isStalking) {
            EntityLivingBase target = this.getAttackTarget();
            if (target != null) {
                if (target.getDistance(x + 0.5f, y + 0.5f, z + 0.5f) > this.stalkingDistanceNear) return true;
                if (viewAngle(target, V3.pos(this)) < this.nearAngle) {
                    V3 tp = V3.pos(target);
                    return new V3(x + 0.5f, y + 0.5f, z + 0.5f).distanceTo(tp) > V3.pos(this).distanceTo(tp);
                }
                return false;
            }
        }
        return true;
    }

    /** 1.12: while stalking (and not fleeing) the path goes to the ceiling above the target if there is one. */
    @Override
    public int[] getPathTargetFor(Entity target) {
        int[] pos = super.getPathTargetFor(target);
        if (this.isStalking && !this.isFleeingFromView) {
            for (int i = 1; i <= this.maxPathingTargetHeight; i++) {
                if (this.climberNavigator.isWalkable(pos[0], pos[1] + i, pos[2])) {
                    pos[1] += i;
                    break;
                }
            }
        }
        return pos;
    }

    @Override
    public V3 getStickingForce(Object[] walkingSide) {
        if (this.isDropping()) return new V3(0, -0.08D, 0);
        return super.getStickingForce(walkingSide);
    }

    @Override
    protected boolean canAttachToWalls() {
        return super.canAttachToWalls() && !this.isDropping();
    }

    private boolean canSeePosition(V3 start, V3 end) {
        return this.worldObj.func_147447_a(start.toVec3(), end.toVec3(), false, true, false) == null; // rayTraceBlocks
    }

    @Override
    public void onUpdate() { // onUpdate
        if (!this.worldObj.isRemote) this.setDropping(false);
        super.onUpdate();
        this.prevScreechingTicks = this.screechingTicks;
        if (this.isScreeching()) {
            this.screechingTicks++;
            if (this.screechingTicks == 40 && !this.worldObj.isRemote) {
                this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":stalker.screech", this.getSoundVolume(), 1.0F); // playSoundAtEntity
            }
        } else {
            this.screechingTicks = Math.min(Math.max(this.screechingTicks - 2, 0), 40);
        }
        if (this.worldObj.isRemote && this.screechingTicks > 40 && this.ticksExisted % 2 == 0) {
            WoDBetweenlandsBackport.proxy.spawnSonicScream(this, this.screechingTicks); // 1.12 spawnScreechingParticles
        }
        if (!this.worldObj.isRemote) {
            boolean wasFleeingFromView = this.isFleeingFromView;
            this.isFleeingFromView = false;
            EntityLivingBase target = this.getAttackTarget();
            boolean isPotentiallySeen = false;
            if (this.isStalking) {
                if (target != null) {
                    V3 look = V3.look(target);
                    if (viewAngle(target, V3.pos(this)) < this.nearAngle) {
                        isPotentiallySeen = true;
                        AxisAlignedBB aabb = this.boundingBox;
                        V3 center = new V3((aabb.minX + aabb.maxX) * 0.5D, (aabb.minY + aabb.maxY) * 0.5D, (aabb.minZ + aabb.maxZ) * 0.5D);
                        if (this.checkSeenTimer++ >= 20) {
                            this.checkSeenTimer = 0;
                            this.canStalkerBeSeen = false;
                            V3 eyes = V3.eyes(target);
                            if (this.canSeePosition(eyes, center)) {
                                this.canStalkerBeSeen = true;
                            } else {
                                checks:
                                for (int xo = 0; xo <= 1; xo++) for (int yo = 0; yo <= 1; yo++) for (int zo = 0; zo <= 1; zo++) {
                                    V3 cp = new V3(xo == 0 ? aabb.minX - 1 : aabb.maxX + 1, yo == 0 ? aabb.minY - 1 : aabb.maxY + 1,
                                            zo == 0 ? aabb.minZ - 1 : aabb.maxZ + 1);
                                    if (this.canSeePosition(eyes, cp)) {
                                        this.canStalkerBeSeen = true;
                                        break checks;
                                    }
                                }
                            }
                        }
                        if (this.canStalkerBeSeen) {
                            this.isFleeingFromView = true;
                            if (this.climberNavigator.noPath() && this.ticksExisted % 10 == 0) {
                                V3 right = look.cross(V3.UP);
                                V3 up = right.cross(look);
                                float rot = this.rand.nextFloat() * (float) Math.PI * 2;
                                float radius = 8.0f;
                                V3 offset = right.scale(Math.cos(rot) * radius).add(up.scale(Math.sin(rot) * radius)).add(look.scale(-radius * 0.5f));
                                MovingObjectPosition result = this.worldObj.func_147447_a(center.toVec3(), center.add(offset).toVec3(), false, true, false);
                                if (result != null && result.hitVec != null) offset = V3.of(result.hitVec); // 1.12 uses the hit position as offset
                                this.climberNavigator.tryMoveToXYZ(this.posX + offset.x, this.posY + offset.y, this.posZ + offset.z, 1.0f);
                            }
                        }
                    }
                }
            } else if (target == null) {
                this.isStalking = true;
            }
            if (!isPotentiallySeen) this.checkSeenTimer = 20;
            if (wasFleeingFromView && !this.isFleeingFromView) this.climberNavigator.clearPathEntity();
            if (this.isFleeingFromView && (target == null || this.getEntitySenses().canSee(target))) {
                this.inViewTimer++;
                if (this.inViewTimer > 200) {
                    this.isStalking = false;
                    if (target != null && this.getDistanceToEntity(target) < 16.0f) this.useParalysisAttack(target);
                }
            } else {
                this.inViewTimer = Math.max(0, this.inViewTimer - 3);
            }
            if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) this.setDead();
        }
        // eye animation
        this.prevEyeRotation = this.eyeRotation.clone();
        if ((this.ticksExisted + this.animationOffset) % this.nextEyeRotate == 0) {
            this.eyeRotationTarget = new double[]{this.rand.nextFloat() - 0.5, this.rand.nextFloat() - 0.5, this.rand.nextFloat() - 0.5};
            this.nextEyeRotate = this.rand.nextInt(15) + 20;
        }
        for (int i = 0; i < 3; i++) this.eyeRotation[i] += (this.eyeRotationTarget[i] - this.eyeRotation[i]) * 0.5;
    }

    @Override
    protected void fall(float distance) { // fall: no fall damage
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) { // attackEntityFrom
        if (super.attackEntityFrom(source, amount)) {
            if (this.getAttackTarget() != null && source.getEntity() == this.getAttackTarget()) this.isStalking = false;
            if (amount >= 5 && this.isScreeching()) this.setScreeching(false);
            return true;
        }
        return false;
    }

    /** BL 1.12 EntityAIAttackOnCollide.useStandardAttack = EntityMob.attackEntityAsMob. */
    @Override
    public boolean attackEntityAsMob(Entity target) {
        float damage = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage); // causeMobDamage
        return hit;
    }

    @Override
    public boolean getCanSpawnHere() { // getCanSpawnHere
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL && super.getCanSpawnHere();
    }

    public void useParalysisAttack(EntityLivingBase target) {
        target.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 3)); // slowness IV
        target.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 10)); // 1.12 Root Bound (80, 10): here Slowness XI
        this.playSound(WoDBetweenlandsBackport.MODID + ":stalker.scream", 0.6f, 1.0f);
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) { // playStepSound
        this.playSound(WoDBetweenlandsBackport.MODID + ":stalker.step", 1.5f, 1.0f);
    }

    @Override
    protected String getLivingSound() { return !this.isStalking ? WoDBetweenlandsBackport.MODID + ":stalker.living" : null; }

    @Override
    protected String getHurtSound() { return WoDBetweenlandsBackport.MODID + ":stalker.hurt"; }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":stalker.death"; }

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

    private static boolean mobGriefing(World w) {
        return w.getGameRules().getGameRuleBooleanValue("mobGriefing");
    }

    // ---------------------------------------------------------------------------------------------------------------

    /** 1.12 AIBreakLightSources: walks to light sources out of the target's view and breaks them. */
    public static class AIBreakLightSources extends EntityAIBase {
        private final EntityStalker entity;
        private int[] lightSourcePos = null;
        private int failCount = 0;

        public AIBreakLightSources(EntityStalker entity) {
            this.entity = entity;
            this.setMutexBits(3); // setMutexBits
        }

        private boolean isIgnored(Block b) {
            return b == BLBlockRegistry.octineOre || b == BLBlockRegistry.lifeCrystalOre || b == BLBlockRegistry.blSpawner || b == Blocks.mob_spawner;
        }

        private boolean stopsRay(int x, int y, int z, Block b) {
            World w = this.entity.worldObj;
            return w.getSavedLightValue(EnumSkyBlock.Block, x, y, z) > 0 || (b.getCollisionBoundingBoxFromPool(w, x, y, z) != null && b.canCollideCheck(w.getBlockMetadata(x, y, z), false));
        }

        /** 1.12 rayTraceBlockLight: stops at the first block with block light or a collision box. */
        private int[] rayTraceBlockLight(V3 start, V3 end) {
            World w = this.entity.worldObj;
            int ex = MathHelper.floor_double(end.x), ey = MathHelper.floor_double(end.y), ez = MathHelper.floor_double(end.z);
            int sx = MathHelper.floor_double(start.x), sy = MathHelper.floor_double(start.y), sz = MathHelper.floor_double(start.z);
            if (this.stopsRay(sx, sy, sz, w.getBlock(sx, sy, sz))) return new int[]{sx, sy, sz};
            int steps = 200;
            while (steps-- >= 0) {
                if (sx == ex && sy == ey && sz == ez) return null;
                boolean xDiff = true, yDiff = true, zDiff = true;
                double newX = 999.0D, newY = 999.0D, newZ = 999.0D;
                if (ex > sx) newX = sx + 1.0D; else if (ex < sx) newX = sx; else xDiff = false;
                if (ey > sy) newY = sy + 1.0D; else if (ey < sy) newY = sy; else yDiff = false;
                if (ez > sz) newZ = sz + 1.0D; else if (ez < sz) newZ = sz; else zDiff = false;
                double ox = 999.0D, oy = 999.0D, oz = 999.0D;
                double dx = end.x - start.x, dy = end.y - start.y, dz = end.z - start.z;
                if (xDiff) ox = (newX - start.x) / dx;
                if (yDiff) oy = (newY - start.y) / dy;
                if (zDiff) oz = (newZ - start.z) / dz;
                if (ox == -0.0D) ox = -1.0E-4D;
                if (oy == -0.0D) oy = -1.0E-4D;
                if (oz == -0.0D) oz = -1.0E-4D;
                int hit; // 4 west, 5 east, 0 down, 1 up, 2 north, 3 south (only to pick the cell)
                if (ox < oy && ox < oz) {
                    hit = ex > sx ? 4 : 5;
                    start = new V3(newX, start.y + dy * ox, start.z + dz * ox);
                } else if (oy < oz) {
                    hit = ey > sy ? 0 : 1;
                    start = new V3(start.x + dx * oy, newY, start.z + dz * oy);
                } else {
                    hit = ez > sz ? 2 : 3;
                    start = new V3(start.x + dx * oz, start.y + dy * oz, newZ);
                }
                sx = MathHelper.floor_double(start.x) - (hit == 5 ? 1 : 0);
                sy = MathHelper.floor_double(start.y) - (hit == 1 ? 1 : 0);
                sz = MathHelper.floor_double(start.z) - (hit == 3 ? 1 : 0);
                if (this.stopsRay(sx, sy, sz, w.getBlock(sx, sy, sz))) return new int[]{sx, sy, sz};
            }
            return null;
        }

        /** 1.12 findLightSource: climbs the block light gradient to the emitting block. */
        private int[] findLightSource(int[] pos, int maxChecks) {
            World w = this.entity.worldObj;
            int light = w.getSavedLightValue(EnumSkyBlock.Block, pos[0], pos[1], pos[2]);
            if (light <= 0) return null;
            Set<Long> checked = new HashSet<Long>();
            PriorityQueue<int[]> queue = new PriorityQueue<int[]>(11, (a, b) -> -Integer.compare(a[3], b[3]));
            queue.add(new int[]{pos[0], pos[1], pos[2], light});
            int[][] dirs = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
            while (!queue.isEmpty() && maxChecks-- > 0) {
                int[] q = queue.remove();
                if (w.getBlock(q[0], q[1], q[2]).getLightValue(w, q[0], q[1], q[2]) > 0) return new int[]{q[0], q[1], q[2]};
                for (int[] d : dirs) {
                    int x = q[0] + d[0], y = q[1] + d[1], z = q[2] + d[2];
                    if (y < 0 || y > 255 || !w.blockExists(x, y, z)) continue;
                    int l = w.getSavedLightValue(EnumSkyBlock.Block, x, y, z);
                    if (l > q[3] && checked.add(((long) x << 36) ^ ((long) y << 24) ^ (z & 0xFFFFFFL))) queue.add(new int[]{x, y, z, l});
                }
            }
            return null;
        }

        private boolean isTargetLightSource(int[] p) {
            World w = this.entity.worldObj;
            EntityLivingBase target = this.entity.getAttackTarget();
            if (target != null) {
                if (target.getDistanceSq(p[0], p[1], p[2]) < this.entity.stalkingDistanceFar * this.entity.stalkingDistanceFar) return false;
                if (viewAngle(target, new V3(p[0] + 0.5f, p[1] + 0.5f, p[2] + 0.5f)) < this.entity.farAngle) return false;
            }
            Block b = w.getBlock(p[0], p[1], p[2]);
            if (this.isIgnored(b)) return false;
            float hardness = b.getBlockHardness(w, p[0], p[1], p[2]);
            return b.getLightValue(w, p[0], p[1], p[2]) > 0 && hardness >= 0 && hardness <= 2.5F && b.canEntityDestroy(w, p[0], p[1], p[2], this.entity);
        }

        @Override
        public boolean shouldExecute() { // shouldExecute
            if (this.entity.isStalking && this.entity.ticksExisted % 10 == 0 && mobGriefing(this.entity.worldObj)) {
                V3 start = V3.eyes(this.entity);
                java.util.Random r = this.entity.rand;
                V3 end = start.add(new V3(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f).normalize().scale(32.0f));
                int[] hit = this.rayTraceBlockLight(start, end);
                if (hit != null) {
                    int[] light = this.findLightSource(hit, 32);
                    if (light != null && this.isTargetLightSource(light)
                            && this.entity.climberNavigator.getPathToXYZ(light[0] + 0.5f, light[1] + 0.5f, light[2] + 0.5f) != null) {
                        this.lightSourcePos = light;
                    }
                }
                return this.lightSourcePos != null;
            }
            return false;
        }

        @Override
        public boolean continueExecuting() { // continueExecuting
            return this.entity.isStalking && this.lightSourcePos != null && this.isTargetLightSource(this.lightSourcePos)
                    && mobGriefing(this.entity.worldObj) && this.failCount <= 5;
        }

        @Override
        public void resetTask() { // resetTask
            this.lightSourcePos = null;
            this.failCount = 0;
            this.entity.climberNavigator.clearPathEntity();
        }

        @Override
        public void updateTask() { // updateTask
            if (this.lightSourcePos == null) return;
            int[] p = this.lightSourcePos;
            if (this.failCount == 0 || this.entity.ticksExisted % 20 == 0) {
                if (!this.entity.climberNavigator.tryMoveToXYZ(p[0] + 0.5f, p[1] + 0.5f, p[2] + 0.5f, 1)) this.failCount++;
                else this.failCount = 1;
            }
            if (this.entity.getDistance(p[0] + 0.5f, p[1] + 0.5f - this.entity.height / 2.0f, p[2] + 0.5f) < 2.0f) {
                World w = this.entity.worldObj;
                if (mobGriefing(w) && this.isTargetLightSource(p)) {
                    Block b = w.getBlock(p[0], p[1], p[2]);
                    b.dropBlockAsItemWithChance(w, p[0], p[1], p[2], w.getBlockMetadata(p[0], p[1], p[2]), 1.0f, 0); // dropBlockAsItemWithChance
                    w.setBlockToAir(p[0], p[1], p[2]); // setBlockToAir
                } else {
                    this.lightSourcePos = null;
                }
            }
        }
    }

    /** 1.12 AIScurry: when looked at directly (not stalking), runs back along remembered path points or away. */
    public static class AIScurry extends EntityAIBase {
        private final EntityStalker entity;
        private final float speed;
        private final int maxPathMemory = 32;
        private final LinkedHashMap<String, int[]> pathMemory = new LinkedHashMap<String, int[]>();
        private PathEntity path;
        private V3 scurryingStart;
        private double lastDistance;
        private boolean isScurrying = false;
        private int scurryingCooldown = 0;

        public AIScurry(EntityStalker entity, float speed) {
            this.entity = entity;
            this.speed = speed;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.isScurrying) {
                PathEntity p = this.entity.climberNavigator.getPath();
                if (p != null) {
                    double smallest = Double.MAX_VALUE;
                    PathPoint closest = null;
                    int closestIndex = 0;
                    for (int i = 0; i < p.getCurrentPathIndex(); i++) {
                        PathPoint pt = p.getPathPointFromIndex(i);
                        double d = this.entity.getDistanceSq(pt.xCoord + 0.5f, pt.yCoord + 0.5f, pt.zCoord + 0.5f);
                        if (d <= smallest) {
                            smallest = d;
                            closest = pt;
                            closestIndex = i;
                        }
                    }
                    if (closest != null) {
                        String key = System.identityHashCode(p) + ":" + closestIndex;
                        if (!this.pathMemory.containsKey(key)) {
                            if (this.pathMemory.size() > this.maxPathMemory) this.pathMemory.remove(this.pathMemory.keySet().iterator().next());
                            this.pathMemory.put(key, new int[]{closest.xCoord, closest.yCoord, closest.zCoord});
                        }
                    }
                }
                if (this.entity.isStalking || this.scurryingCooldown++ < 40) return false;
            }
            EntityLivingBase target = this.entity.getAttackTarget();
            if (target != null) {
                V3 dir = V3.eyes(this.entity).sub(V3.eyes(target)).normalize();
                float angle = (float) Math.toDegrees(Math.acos(MathHelper.clamp_double(dir.dot(V3.look(target)), -1, 1)));
                return angle < 5;
            }
            return false;
        }

        @Override
        public void startExecuting() { // startExecuting
            this.scurryingCooldown = 0;
            this.isScurrying = true;
            PathPoint finalPoint = this.path != null ? this.path.getFinalPathPoint() : null;
            EntityLivingBase target = this.entity.getAttackTarget();
            this.scurryingStart = target != null ? V3.pos(target)
                    : finalPoint != null ? new V3(finalPoint.xCoord + 0.5f, finalPoint.yCoord + 0.5f, finalPoint.zCoord + 0.5f) : V3.pos(this.entity);
            PathPoint[] points = new PathPoint[this.pathMemory.size()];
            double furthestDst = 0;
            int[] furthest = null;
            int i = 0;
            for (int[] pos : this.pathMemory.values()) {
                points[this.pathMemory.size() - ++i] = new PathPoint(pos[0], pos[1], pos[2]);
                double dst = new V3(pos[0], pos[1], pos[2]).distanceTo(new V3((int) this.scurryingStart.x, (int) this.scurryingStart.y, (int) this.scurryingStart.z));
                if (dst > furthestDst) {
                    furthestDst = dst;
                    furthest = pos;
                }
            }
            if (furthest != null) this.path = this.entity.climberNavigator.findPath(furthest[0], furthest[1], furthest[2]);
            if (this.path == null && points.length > 0) this.path = new PathEntity(points);
            PathPoint startPoint = new PathPoint((int) this.scurryingStart.x, (int) this.scurryingStart.y, (int) this.scurryingStart.z);
            for (int j = 0; (this.path == null || this.path.getCurrentPathLength() < 6 || this.path.getFinalPathPoint().distanceTo(startPoint) < 6) && j < 3; j++) {
                V3 look = V3.look(this.entity);
                V3 dir = V3.pos(this.entity).sub(this.scurryingStart).add(look.scale(-0.25f)).normalize();
                V3 right = dir.cross(V3.UP);
                V3 up = right.cross(dir);
                java.util.Random r = this.entity.rand;
                V3 t = V3.pos(this.entity).add(dir.scale(32.0f).add(right.scale((r.nextFloat() - 0.5f) * 16.0f)).add(up.scale((r.nextFloat() - 0.5f) * 16.0f)));
                this.path = this.entity.climberNavigator.getPathToXYZ(t.x, t.y, t.z);
            }
            this.entity.playLivingSound(); // playLivingSound
        }

        @Override
        public void updateTask() {
            if (this.path != null) {
                PathPoint finalPoint = this.path.getFinalPathPoint();
                if (finalPoint == null || (this.entity.ticksExisted % 20 == 0
                        && this.entity.climberNavigator.findPath(finalPoint.xCoord, finalPoint.yCoord, finalPoint.zCoord) == null)) {
                    this.isScurrying = false;
                } else {
                    this.entity.climberNavigator.setPath(this.path, this.speed);
                }
            }
        }

        @Override
        public boolean continueExecuting() {
            if (this.scurryingStart != null) {
                double distance = this.scurryingStart.distanceTo(V3.pos(this.entity));
                if (distance < this.lastDistance - 1) return false;
                this.lastDistance = Math.max(this.lastDistance, distance);
            } else {
                return false;
            }
            return this.isScurrying && this.path != null && !this.path.isFinished();
        }

        @Override
        public void resetTask() {
            this.isScurrying = false;
            this.scurryingStart = null;
            this.lastDistance = 0;
            this.path = null;
            this.pathMemory.clear();
            this.entity.climberNavigator.clearPathEntity();
        }
    }

    /** 1.12 AIDropAttack: on the ceiling 3+ blocks above a seen target within 5 blocks for 2 s: lets go and paralyses. */
    public static class AIDropAttack extends EntityAIBase {
        private final EntityStalker entity;
        private final float dropRadius = 5.0f;
        private int dropTimer = 0, waitingTimer = 20;
        private boolean attacked = false;

        public AIDropAttack(EntityStalker entity) {
            this.entity = entity;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.entity.getAttackTarget();
            boolean inRange = false;
            if (target != null && this.entity.getEntitySenses().canSee(target)) { // getEntitySenses().canSee
                V3 diff = V3.pos(target).sub(V3.pos(this.entity));
                if (diff.y <= -3.0D && Math.sqrt(diff.x * diff.x + diff.z * diff.z) <= this.dropRadius) {
                    inRange = true;
                    if (this.dropTimer++ >= 40) return true;
                }
            }
            if (!inRange) this.dropTimer = Math.max(0, this.dropTimer - 1);
            return false;
        }

        @Override
        public void updateTask() {
            this.entity.climberNavigator.clearPathEntity();
            this.entity.getMoveHelper().setMoveTo(this.entity.posX, this.entity.posY, this.entity.posZ, 1);
            this.entity.setDropping(true);
            this.entity.isStalking = false;
            EntityLivingBase target = this.entity.getAttackTarget();
            if (target != null) {
                this.entity.getLookHelper().setLookPositionWithEntity(target, 30, 30); // setLookPositionWithEntity
                if (this.waitingTimer > 30 && this.entity.onGround && !this.attacked) {
                    this.attacked = true;
                    this.entity.useParalysisAttack(target);
                }
            }
            this.waitingTimer++;
        }

        @Override
        public boolean continueExecuting() {
            return this.entity.getAttackTarget() != null && this.waitingTimer < 80;
        }

        @Override
        public void resetTask() {
            this.dropTimer = 0;
            this.waitingTimer = 0;
            this.attacked = false;
        }
    }

    /** 1.12 AIScreech: below half health and 8+ blocks from the target, screeches for 4 s and calls 1..3 stalkers out of the target's sight. */
    public static class AIScreech extends EntityAIBase {
        private final EntityStalker entity;
        private final int minCooldown, maxCooldown, minAllies, maxAllies;
        private int cooldown, allies;
        private boolean didSpawn;

        public AIScreech(EntityStalker entity, int minCooldown, int maxCooldown, int minAllies, int maxAllies) {
            this.entity = entity;
            this.minCooldown = minCooldown;
            this.maxCooldown = maxCooldown;
            this.minAllies = minAllies;
            this.maxAllies = maxAllies;
            this.setMutexBits(3);
        }

        @Override
        public boolean isInterruptible() { // isInterruptible
            return false;
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.entity.getAttackTarget();
            return this.cooldown-- <= 0 && !this.entity.isStalking && this.entity.getHealth() <= this.entity.getMaxHealth() * 0.5f && target != null
                    && this.entity.getDistanceToEntity(target) > 8 && this.entity.canCallAllies();
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase target = this.entity.getAttackTarget();
            return !this.entity.isStalking && target != null && this.entity.canCallAllies() && this.entity.isScreeching() && this.allies > 0
                    && this.entity.screechingTicks < 160;
        }

        @Override
        public void startExecuting() {
            this.cooldown = this.minCooldown + this.entity.rand.nextInt(this.maxCooldown - this.minCooldown + 1);
            this.entity.setScreeching(true);
            this.allies = this.minAllies + this.entity.rand.nextInt(this.maxAllies - this.minAllies + 1);
        }

        @Override
        public void resetTask() {
            this.entity.setScreeching(false);
            if (this.didSpawn) this.entity.setCanCallAllies(false);
        }

        @Override
        public void updateTask() {
            this.entity.setDropping(true);
            if (!this.continueExecuting() || this.entity.screechingTicks < 80) return;
            EntityLivingBase target = this.entity.getAttackTarget();
            EntitySenses targetSenses = target instanceof EntityLiving ? ((EntityLiving) target).getEntitySenses() : null;
            V3 targetLook = V3.look(target);
            World w = this.entity.worldObj;
            java.util.Random r = this.entity.rand;
            EntityStalker stalker = null;
            for (int i = 0; i < 32 && this.allies > 0; i++) {
                float dx = r.nextFloat() - 0.5f, dy = r.nextFloat() - 0.5f, dz = r.nextFloat() - 0.5f;
                float dst = 8 + r.nextFloat() * 8;
                float scale = dst / MathHelper.sqrt_float(dx * dx + dy * dy + dz * dz);
                int x = MathHelper.floor_double(target.posX + dx * scale), y = MathHelper.floor_double(target.posY + dy * scale),
                        z = MathHelper.floor_double(target.posZ + dz * scale);
                for (int j = 0; j < 8 && w.isAirBlock(x, y, z); j++) y--;
                if (!w.isAirBlock(x, y, z) && w.isAirBlock(x, y + 1, z)) {
                    y++;
                    if (stalker == null) stalker = new EntityStalker(w);
                    boolean isBlockedFromSight = true, isNotInView = true;
                    checks:
                    for (int xo = 0; xo <= 1; xo++) for (int yo = 0; yo <= 1; yo++) for (int zo = 0; zo <= 1; zo++) {
                        double cx = xo == 0 ? x - 2 : x + 3, cy = yo == 0 ? y - 2 : y + 3, cz = zo == 0 ? z - 2 : z + 3;
                        if (new V3(cx, cy, cz).sub(V3.eyes(target)).normalize().dot(targetLook) > 0.1f) isNotInView = false;
                        stalker.setLocationAndAngles(cx, cy + 0.1f - stalker.getEyeHeight(), cz, 0, 0); // setLocationAndAngles
                        if ((targetSenses != null && targetSenses.canSee(stalker)) || (targetSenses == null && target.canEntityBeSeen(stalker))) {
                            isBlockedFromSight = false;
                        }
                        if (!isNotInView && !isBlockedFromSight) break checks;
                    }
                    if (isBlockedFromSight || isNotInView) {
                        stalker.setLocationAndAngles(x + 0.5f, y, z + 0.5f, r.nextFloat() * 360.0f, 0);
                        if (stalker.getCanSpawnHere()) {
                            stalker.setCanCallAllies(false);
                            stalker.setAttackTarget(target); // setAttackTarget
                            stalker.isStalking = false;
                            stalker.markFromEgg(); // called, not a natural spawn
                            w.spawnEntityInWorld(stalker); // spawnEntityInWorld
                            stalker = null;
                            this.allies--;
                            this.didSpawn = true;
                        }
                    }
                }
            }
            if (stalker != null) stalker.setDead();
        }
    }
}
