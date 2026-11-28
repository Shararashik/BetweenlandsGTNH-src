package wod.blbackport.entity.spirit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.world.gen.SpiritTrees;
import wod.blbackport.world.gen.WorldGenSpiritTree;

/**
 * Port of the 1.12 EntitySpiritTreeFaceLarge, the Spirit Tree mini-boss (1.12-dev source): 600 health, attack 12
 * (x wisp strength), speed 0.15, 300 XP (x strength), 1.8 x 1.8, lives in the trunk (anchors = trunk positions of
 * the tree). Targets: whoever hurt it, players. Attacks:
 * spit (sap ball, attack / 3, after a 10-tick wind-up), melee bite, blow (target within 5 blocks in front: wind-up,
 * suck-in sound and smoke, then every 15 ticks for 140 ticks root spikes burst out and everything in front within 5
 * blocks is bitten), rotating spike wave (target 6..14 blocks away: two rings of spike segments run around between the
 * wisp circles, 3 times, damage 10 x strength), crawling spike wave (target 14..50 blocks away: a 22.5 degree band of
 * spikes crawls outwards from 14 blocks towards the target, 3 times), root grabber under a target on the ground
 * (within 50 blocks), and it keeps 8 small faces alive on the branches (respawns one every 180..279 ticks / strength).
 * Wisp strength: the wisps of the two circles; fewer wisps than generated weaken it (down to 0.5), more strengthen
 * it (up to 2: higher damage, shorter wind-ups and cooldowns, damage taken / (1 + (s - 1) x 2)); while it fights it
 * locks one wisp every 10 ticks (player-placed spots first, the generated ones below half health): locked wisps
 * cannot be broken. Death: small faces vanish, wisps go out, logs near the trunk (1 in 5) and on the branches (1 in
 * 10) become spreading rot, grass and dirt near the trunk (1 in 3) sludgy dirt (1.12: spreading sludgy dirt), the tree's
 * blocks can be broken again. Boss bar: the Betweenlands one (IBossBL, since 0.44; 1.12 shows a mini-boss name tag).
 * Loot of 1.12 (bark amulet, masks, spirit tree saplings by strength) comes with those items.
 */
public class EntitySpiritTreeFaceLarge extends EntitySpiritTreeFace implements IMob, thebetweenlands.entities.mobs.boss.IBossBL, thebetweenlands.entities.IEntityMusic {

    public static final byte EVENT_BLOW_ATTACK = 40, EVENT_WISP_LOCK = 42;
    protected static final UUID STRENGTH_MULTIPLIER_UUID = UUID.fromString("8a8dccae-273d-445d-b581-81d4a8a979a5");
    private static final int BLOW_STATE = 26, SPIT_STATE = 27, ROTATING_WAVE_STATE = 28, CRAWLING_WAVE_STATE = 29, WISP_STRENGTH = 30, LAST_LOCKED_WISP = 31;

    private int blowTicks = 0;
    private float rotatingWaveStart = 0;
    private int rotatingWaveTicks = 0;
    protected static final int CRAWLING_WAVE_RANGE = 36;
    private float crawlingWaveAngle = 0;
    private int crawlingWaveTicks = 0;
    protected static final int DEFAULT_XP = 300, DEFAULT_SPIT_DELAY = 10, DEFAULT_BLOW_DELAY = 30, DEFAULT_ROTATING_WAVE_DELAY = 40, DEFAULT_CRAWLING_WAVE_DELAY = 40;
    protected int spitDelay = DEFAULT_SPIT_DELAY, blowDelay = DEFAULT_BLOW_DELAY, rotatingWaveDelay = DEFAULT_ROTATING_WAVE_DELAY, crawlingWaveDelay = DEFAULT_CRAWLING_WAVE_DELAY;

    public EntitySpiritTreeFaceLarge(World world) {
        super(world);
        this.setSize(1.8F, 1.8F);
        this.experienceValue = DEFAULT_XP;
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, false));
        this.tasks.addTask(0, new AITrackTarget(this, false, 0));
        this.tasks.addTask(1, new AIAttackMelee(this));
        this.tasks.addTask(2, new AISpit(this, 4.5F, 30, 80) { // 1.12: 50..170 (author: too long between attacks)
            @Override
            protected float getSpitDamage() {
                return (float) EntitySpiritTreeFaceLarge.this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() / 3.0F;
            }
        });
        this.tasks.addTask(3, new AIBlowAttack(this));
        this.tasks.addTask(4, new AIRotatingWaveAttack(this));
        this.tasks.addTask(5, new AICrawlingWaveAttack(this));
        this.tasks.addTask(6, new AIGrabAttack(this));
        this.tasks.addTask(7, new AIRespawnSmallFaces(this));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(BLOW_STATE, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(SPIT_STATE, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(ROTATING_WAVE_STATE, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(CRAWLING_WAVE_STATE, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(WISP_STRENGTH, Float.valueOf(1.0F));
        this.dataWatcher.addObject(LAST_LOCKED_WISP, Integer.valueOf(0));
    }

    private int state(int id) { return this.dataWatcher.getWatchableObjectByte(id); }

    private void setState(int id, int v) {
        if (this.state(id) != v) this.dataWatcher.updateObject(id, Byte.valueOf((byte) v));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.15D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(12.0D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(600.0D);
    }

    public float getWispStrengthModifier() {
        return this.dataWatcher.getWatchableObjectFloat(WISP_STRENGTH);
    }

    /** 1.12: the boss is active (invulnerable and idle otherwise) unless the difficulty is peaceful. */
    @Override
    public boolean isActive() {
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL;
    }

    @Override
    public boolean isAttacking() {
        return super.isAttacking() || this.blowTicks > 0;
    }

    @Override
    public List<int[]> findNearbyBlocksForMovement() {
        SpiritTrees.Tree t = this.getTree();
        if (t != null && !t.largeFaces.isEmpty()) return new ArrayList<int[]>(t.largeFaces);
        return super.findNearbyBlocksForMovement();
    }

    protected List<int[]> findSmallFacesBlocks() {
        SpiritTrees.Tree t = this.getTree();
        if (t != null && !t.smallFaces.isEmpty()) return t.smallFaces;
        return this.findNearbyBlocksForMovement();
    }

    @Override
    protected String getDeathSound() { return WoDBetweenlandsBackport.MODID + ":spiritTreeFace.largeDeath"; }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":spiritTreeFace.largeLiving"; }

    @Override
    protected void playSpitSound() {
        this.playSound(WoDBetweenlandsBackport.MODID + ":spiritTreeFace.largeSpit", 1, 0.8F + this.rand.nextFloat() * 0.3F);
    }

    @Override
    protected void playEmergeSound() {
        this.playSound(WoDBetweenlandsBackport.MODID + ":spiritTreeFace.largeEmerge", 1, 0.8F + this.rand.nextFloat() * 0.3F);
    }

    @Override
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (!this.worldObj.isRemote) return;
        double[] fc = this.getFrontCenter();
        int logId = Block.getIdFromBlock(WoDBetweenlandsBackport.spiritTreeLog);
        int f = this.getFacing();
        if (id == EVENT_ATTACKED) {
            for (int i = 0; i < 16; i++) {
                float rx = this.rand.nextFloat() * 2 - 1, ry = this.rand.nextFloat() * 2 - 1, rz = this.rand.nextFloat() * 2 - 1;
                double len = Math.max(1.0E-4, Math.sqrt(rx * rx + ry * ry + rz * rz));
                this.worldObj.spawnParticle("blockcrack_" + logId + "_0", fc[0] + rx, fc[1] + ry, fc[2] + rz, rx / len * 1.5F, ry / len * 1.5F, rz / len * 1.5F);
            }
        } else if (id == EVENT_BLOW_ATTACK) {
            for (int i = 0; i < 64; i++) {
                float rx = this.rand.nextFloat() * 6 - 3 + DIR[f][0] * 2, ry = this.rand.nextFloat() * 6 - 3 + DIR[f][1] * 2, rz = this.rand.nextFloat() * 6 - 3 + DIR[f][2] * 2;
                double len = Math.max(1.0E-4, Math.sqrt(rx * rx + ry * ry + rz * rz));
                wod.blbackport.client.particle.RootSpikeFX.spawn(this.worldObj, fc[0], fc[1] - 0.25D, fc[2], rx / len * 0.45F, ry / len * 0.45F + 0.2F, rz / len * 0.45F, 0.5F,
                        this.rand.nextInt(15) == 0);
            }
            String sap = "iconcrack_" + net.minecraft.item.Item.getIdFromItem(WoDBetweenlandsBackport.sapSpit);
            for (int i = 0; i < 32; i++) {
                float rx = this.rand.nextFloat() - 0.5F + DIR[f][0] * 0.5F, ry = this.rand.nextFloat() - 0.5F + DIR[f][1] * 0.5F, rz = this.rand.nextFloat() - 0.5F + DIR[f][2] * 0.5F;
                double len = Math.max(1.0E-4, Math.sqrt(rx * rx + ry * ry + rz * rz));
                this.worldObj.spawnParticle(sap, fc[0], fc[1] - 0.25D, fc[2], rx / len * 0.25F, ry / len * 0.25F, rz / len * 0.25F);
            }
        } else if (id == EVENT_WISP_LOCK) {
            int packed = this.dataWatcher.getWatchableObjectInt(LAST_LOCKED_WISP);
            int[] a = this.getAnchor();
            double x = a[0] + (byte) (packed >> 16) + 0.5D, y = a[1] + (byte) (packed >> 8) + 0.5D, z = a[2] + (byte) packed + 0.5D;
            for (int i = 0; i < 64; i++) {
                double dx = this.rand.nextFloat() - 0.5F, dy = this.rand.nextFloat() - 0.5F + 0.25F, dz = this.rand.nextFloat() - 0.5F;
                double len = Math.max(1.0E-4, Math.sqrt(dx * dx + dy * dy + dz * dz)) / 0.2D;
                this.worldObj.spawnParticle("witchMagic", x + this.rand.nextFloat() / 2 - 0.25F, y + this.rand.nextFloat() / 2 - 0.25F,
                        z + this.rand.nextFloat() / 2 - 0.25F, dx / len, dy / len, dz / len);
            }
            this.worldObj.playSound(x, y, z, "random.anvil_land", 0.35F, 0.5F, false); // 1.12 DAMAGE_REDUCTION sound
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float s = this.getWispStrengthModifier();
        if (s > 1.0F) amount /= 1.0F + (s - 1.0F) * 2.0F;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void onDeath(DamageSource cause) { // onDeath
        super.onDeath(cause);
        if (this.worldObj.isRemote) return;
        SpiritTrees data = SpiritTrees.get(this.worldObj);
        SpiritTrees.Tree tree = this.getTree();
        if (tree == null) return;
        World w = this.worldObj;
        AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(tree.x - 32, tree.y - 10, tree.z - 32, tree.x + 34, tree.y + 24, tree.z + 34);
        for (Object o : w.getEntitiesWithinAABB(EntitySpiritTreeFaceSmall.class, bounds)) ((EntitySpiritTreeFaceSmall) o).despawnQuietly();
        List<int[]> wisps = new ArrayList<int[]>(tree.wispsGenerated);
        wisps.addAll(tree.wispsNotGenerated);
        for (int[] p : wisps) if (w.getBlock(p[0], p[1], p[2]) == BLBlockRegistry.wisp) w.setBlockToAir(p[0], p[1], p[2]);
        int[] lowest = null;
        for (int[] p : tree.largeFaces) if (lowest == null || lowest[1] > p[1]) lowest = p;
        if (lowest != null) {
            int r = 5;
            for (int xo = -r; xo <= r; xo++) for (int yo = -r; yo <= r; yo++) for (int zo = -r; zo <= r; zo++) {
                if (xo * xo + yo * yo + zo * zo > r * r) continue;
                int x = lowest[0] + xo, y = lowest[1] + yo, z = lowest[2] + zo;
                Block b = w.getBlock(x, y, z);
                if ((b == BLBlockRegistry.swampGrass || b == BLBlockRegistry.deadGrass || b == BLBlockRegistry.swampDirt || b == BLBlockRegistry.mud
                        || b == WoDBetweenlandsBackport.coarseSwampDirt) && !w.getBlock(x, y + 1, z).isNormalCube() && this.rand.nextInt(3) == 0) {
                    w.setBlock(x, y, z, BLBlockRegistry.sludgyDirt);
                }
                if (b == WoDBetweenlandsBackport.spiritTreeLog && this.rand.nextInt(5) == 0) w.setBlock(x, y, z, WoDBetweenlandsBackport.spreadingRottenLog);
            }
        }
        for (int[] p : tree.smallFaces) {
            if (w.getBlock(p[0], p[1], p[2]) == WoDBetweenlandsBackport.spiritTreeLog && this.rand.nextInt(10) == 0) {
                w.setBlock(p[0], p[1], p[2], WoDBetweenlandsBackport.spreadingRottenLog);
            }
        }
        tree.defeated = true;
        tree.lockedWisps.clear();
        data.markDirty();
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Spirit tree at %d %d %d defeated (wisp strength %.2f)", tree.x, tree.y, tree.z, this.getWispStrengthModifier());
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // dropFewItems: 1.12 spirit_tree_face_large.json
        // by wisp strength: 1 sapling always, extra ones from 1.2 (1 in 6), 1.4 (1 in 5), 1.6 (1 in 4), 1.8 (1 in 3),
        // 1.95 (1 in 2), the large mask from 1.4; the bark amulet is not ported (BL 1.7.10 has no amulet slots)
        float s = this.getWispStrengthModifier();
        int saplings = 1;
        float[] min = {1.2F, 1.4F, 1.6F, 1.8F, 1.95F};
        int[] nothing = {5, 4, 3, 2, 1};
        for (int i = 0; i < min.length; i++) {
            if (s >= min[i] && this.rand.nextInt(nothing[i] + 1) == 0) saplings++;
        }
        if (WoDBetweenlandsBackport.spiritTreeSapling != null) this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.spiritTreeSapling, saplings), 0);
        if (s >= 1.4F && WoDBetweenlandsBackport.spiritTreeFaceLargeMask != null) this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.spiritTreeFaceLargeMask), 0);
        // 0.130 (author, not in 1.12): Sap Spit, the fuel of the simulacra; 0.133: just one
        int sap = 1;
        this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.sapSpit, sap), 0);
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Spirit tree large face loot: %d sapling(s)%s, %d sap spit (wisp strength %.2f)", saplings, s >= 1.4F ? ", large mask" : "", sap, s);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.setSize(1.8F, this.isAnchored() ? 1.8F : 0.2F);
        if (this.state(BLOW_STATE) != 0 || this.state(ROTATING_WAVE_STATE) != 0 || this.state(CRAWLING_WAVE_STATE) != 0 || this.state(SPIT_STATE) != 0) this.setGlowTicks(20);
        World w = this.worldObj;
        if (w.isRemote) {
            if (this.state(BLOW_STATE) == 2) {
                double[] fc = this.getFrontCenter();
                int f = this.getFacing();
                for (int i = 0; i < 4; i++) {
                    float rx = this.rand.nextFloat() * 4 - 2 + DIR[f][0] * 4, ry = this.rand.nextFloat() * 4 - 2 + DIR[f][1] * 4, rz = this.rand.nextFloat() * 4 - 2 + DIR[f][2] * 4;
                    double len = Math.max(1.0E-4, Math.sqrt(rx * rx + ry * ry + rz * rz));
                    w.spawnParticle("smoke", fc[0] + rx, fc[1] - 0.75D + ry, fc[2] + rz, -rx / len * 0.5F, -ry / len * 0.5F, -rz / len * 0.5F);
                }
            }
            return;
        }
        if (this.isActive() && this.isEntityAlive() && this.getAttackTarget() != null) {
            if (this.ticksExisted % 20 == 0) this.updateWispStrengthModifier();
            if (this.ticksExisted % 10 == 0) this.lockWisp();
        }
        float s = this.getWispStrengthModifier();
        this.experienceValue = s <= 1.0F ? (int) (DEFAULT_XP * s) : (int) (DEFAULT_XP * (1 + (s - 1) * 6));
        IAttributeInstance attack = this.getEntityAttribute(SharedMonsterAttributes.attackDamage);
        AttributeModifier old = attack.getModifier(STRENGTH_MULTIPLIER_UUID);
        if (old == null || old.getAmount() != s - 1.0F) {
            if (old != null) attack.removeModifier(old);
            attack.applyModifier(new AttributeModifier(STRENGTH_MULTIPLIER_UUID, "Wisp strength modifier", s - 1.0F, 2));
        }
        this.updateBlow();
        this.updateRotatingWave();
        this.updateCrawlingWave();
        this.updateRelocation();
    }

    private int relocateTimer = 60;

    /**
     * 0.44 (not in 1.12, author: it rarely moves on the tree): while fighting, every 80..139 ticks / strength the face
     * moves to another trunk anchor from which it can see the target (1.12 only moves when it loses sight of it).
     */
    private void updateRelocation() {
        EntityLivingBase t = this.getAttackTarget();
        if (t == null || !this.isActive() || this.isMoving() || this.isAttacking()) return;
        if (--this.relocateTimer > 0) return;
        this.relocateTimer = (int) ((80 + this.rand.nextInt(60)) / this.getWispStrengthModifier());
        List<int[]> anchors = this.findNearbyBlocksForMovement();
        Collections.shuffle(anchors, this.rand);
        int[] cur = this.getAnchor();
        for (int[] a : anchors) {
            if (Math.abs(a[1] - cur[1]) < 2 && a[0] == cur[0] && a[2] == cur[2]) continue;
            double[] center = {a[0] + this.getBlockWidth() / 2.0D, a[1] + this.getBlockHeight() / 2.0D, a[2] + this.getBlockWidth() / 2.0D};
            double[] look = {t.posX - center[0], t.posY + t.getEyeHeight() - center[1], t.posZ - center[2]};
            int f = facingFromVector(look[0], 0, look[2]);
            double[] dir = {DIR[f][0], 0, DIR[f][2]};
            if (this.checkAnchorAt(center, dir, CHECK_ALL) == 0) {
                this.setMoveTo(center[0], center[1], center[2], 1);
                this.setLookDirection(dir[0], 0, dir[2]);
                return;
            }
        }
    }

    private void lockWisp() {
        SpiritTrees.Tree tree = this.getTree();
        if (tree == null) return;
        List<int[]> positions = new ArrayList<int[]>(tree.wispsNotGenerated);
        if (this.getHealth() < this.getMaxHealth() / 2) positions.addAll(tree.wispsGenerated);
        for (int[] p : positions) {
            if (!tree.isLocked(p) && this.worldObj.getBlock(p[0], p[1], p[2]) == BLBlockRegistry.wisp) {
                tree.lockedWisps.add(SpiritTrees.key(p));
                SpiritTrees.get(this.worldObj).markDirty();
                int[] a = this.getAnchor();
                int packed = ((p[0] - a[0]) & 0xFF) << 16 | ((p[1] - a[1]) & 0xFF) << 8 | ((p[2] - a[2]) & 0xFF);
                this.dataWatcher.updateObject(LAST_LOCKED_WISP, Integer.valueOf(packed));
                this.worldObj.setEntityState(this, EVENT_WISP_LOCK);
                break;
            }
        }
    }

    private void updateBlow() {
        if (this.blowTicks <= 0) return;
        if (this.blowTicks > 20 + this.blowDelay) {
            this.setState(BLOW_STATE, 3);
            if ((this.blowTicks - (21 + this.blowDelay)) % 15 == 0) {
                this.doBlowAttack();
                this.worldObj.setEntityState(this, EVENT_BLOW_ATTACK);
                this.playSound(WoDBetweenlandsBackport.MODID + ":spiritTreeFace.spitRootSpikes", 1, 0.9F + this.rand.nextFloat() * 0.2F);
            }
        } else if (this.blowTicks > this.blowDelay) {
            this.setState(BLOW_STATE, 2);
            if (this.blowTicks == this.blowDelay + 1) this.playSound(WoDBetweenlandsBackport.MODID + ":spiritTreeFace.suck", 1, 1);
        } else {
            this.setState(BLOW_STATE, 1);
        }
        if (this.blowTicks > 160 + this.blowDelay) {
            this.setState(BLOW_STATE, 0);
            this.blowTicks = 0;
        } else {
            this.blowTicks++;
        }
    }

    private void spawnWave(List<int[]> blocks, int yOff) {
        EntitySpikeWave wave = new EntitySpikeWave(this.worldObj);
        wave.delay = 2;
        wave.setAttackDamage(10.0F * this.getWispStrengthModifier());
        for (int[] p : blocks) {
            int[] g = this.getWaveGroundPos(p, yOff);
            if (g != null) wave.addPosition(g);
        }
        if (!wave.positions.isEmpty()) this.worldObj.spawnEntityInWorld(wave);
    }

    private void updateRotatingWave() {
        if (this.rotatingWaveTicks <= 0) return;
        if (this.rotatingWaveTicks > this.rotatingWaveDelay) {
            this.setState(ROTATING_WAVE_STATE, 2);
            if ((this.rotatingWaveTicks - 1 - this.rotatingWaveDelay) % 3 == 0) {
                for (int i = 0; i < 2; i++) {
                    double inc = Math.PI * 2 / 20;
                    double a1 = (this.rotatingWaveStart + (this.rotatingWaveTicks - this.rotatingWaveDelay) / 3 * inc) * (i == 0 ? 1 : -1);
                    double a2 = (this.rotatingWaveStart + ((this.rotatingWaveTicks - this.rotatingWaveDelay) / 3 + 1) * inc) * (i == 0 ? 1 : -1);
                    this.spawnWave(ringSegment(this.getAnchor(), Math.min(a1, a2), Math.max(a1, a2), WorldGenSpiritTree.RADIUS_INNER_CIRCLE + 0.5D,
                            WorldGenSpiritTree.RADIUS_OUTER_CIRCLE + 0.5D), 0);
                }
            }
        } else {
            this.setState(ROTATING_WAVE_STATE, 1);
        }
        if (this.rotatingWaveTicks >= 3 * 20 * 3 + this.rotatingWaveDelay) {
            this.rotatingWaveTicks = 0;
            this.setState(ROTATING_WAVE_STATE, 0);
        } else {
            this.rotatingWaveTicks++;
        }
    }

    private void updateCrawlingWave() {
        if (this.crawlingWaveTicks <= 0) return;
        final int ticksPerWave = CRAWLING_WAVE_RANGE / 3 * 4;
        if (this.crawlingWaveTicks > this.crawlingWaveDelay) {
            this.setState(CRAWLING_WAVE_STATE, 2);
            EntityLivingBase t = this.getAttackTarget();
            if (t != null) {
                if ((this.crawlingWaveTicks - 1 - this.crawlingWaveDelay) % ticksPerWave == 0) {
                    this.crawlingWaveAngle = (float) Math.atan2(t.posZ - this.posZ, t.posX - this.posX);
                }
                if ((this.crawlingWaveTicks - 1 - this.crawlingWaveDelay) % 4 == 0) {
                    int dist = WorldGenSpiritTree.RADIUS_OUTER_CIRCLE + ((this.crawlingWaveTicks - 1 - this.crawlingWaveDelay) / 4 * 3) % CRAWLING_WAVE_RANGE;
                    this.spawnWave(ringSegment(this.getAnchor(), this.crawlingWaveAngle - Math.PI / 16, this.crawlingWaveAngle + Math.PI / 16, dist, dist + 3), 4);
                }
            }
        } else {
            this.setState(CRAWLING_WAVE_STATE, 1);
        }
        if (this.crawlingWaveTicks >= ticksPerWave * 3 + this.crawlingWaveDelay) {
            this.crawlingWaveTicks = 0;
            this.setState(CRAWLING_WAVE_STATE, 0);
        } else {
            this.crawlingWaveTicks++;
        }
    }

    /** 1.12 BlockShapeUtils.getRingSegment(center, a1, a2, inner, outer, false): blocks of the ring whose angle lies in [a1, a2]. */
    static List<int[]> ringSegment(int[] c, double a1, double a2, double inner, double outer) {
        List<int[]> list = new ArrayList<int[]>();
        int r = (int) Math.ceil(outer);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d < inner || d > outer) continue;
            double a = Math.atan2(z, x);
            boolean in = false;
            for (int k = -2; k <= 2 && !in; k++) {
                double aa = a + k * Math.PI * 2;
                in = aa >= a1 && aa <= a2;
            }
            if (in) list.add(new int[]{c[0] + x, c[1], c[2] + z});
        }
        return list;
    }

    protected int[] getWaveGroundPos(int[] p, int yOff) {
        for (int yo = 0; yo < 16; yo++) {
            int x = p[0], y = p[1] - yo + yOff, z = p[2];
            Block b = this.worldObj.getBlock(x, y, z);
            if (b.getCollisionBoundingBoxFromPool(this.worldObj, x, y, z) != null) { // getCollisionBoundingBoxFromPool
                if (b.isSideSolid(this.worldObj, x, y, z, net.minecraftforge.common.util.ForgeDirection.UP)) return new int[]{x, y, z};
                break;
            }
        }
        return null;
    }

    public boolean isTargetInBlowRange(EntityLivingBase t) {
        if (t.getDistanceSqToEntity(this) > 25) return false;
        double[] c = this.getFrontCenter();
        double dx = t.posX - c[0], dy = t.posY + t.getEyeHeight() - c[1], dz = t.posZ - c[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4) return true;
        int f = this.getFacing();
        double dot = (dx * DIR[f][0] + dy * DIR[f][1] + dz * DIR[f][2]) / len;
        float angle = (float) (Math.acos(Math.max(-1, Math.min(1, dot))) / 2 / Math.PI) * 360.0F;
        return angle >= 0.0F && angle <= 90.0F;
    }

    /**
     * 1.12: the spikes of the blow are particles only, damage is a bite of everything within 5 blocks of the face and
     * 90 degrees of its facing (eye height). The particles fly in a wider spread (the author was hit by them under the
     * face and took nothing, 0.43), so since 0.44: within 6 blocks of the front centre, 120 degrees, box centre.
     */
    public void doBlowAttack() {
        double[] c = this.getFrontCenter();
        int f = this.getFacing();
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(c[0] - 6, c[1] - 6, c[2] - 6, c[0] + 6, c[1] + 6, c[2] + 6))) {
            EntityLivingBase t = (EntityLivingBase) o;
            if (t == this || t instanceof EntitySpiritTreeFace) continue;
            double dx = t.posX - c[0], dy = (t.boundingBox.minY + t.boundingBox.maxY) / 2 - c[1], dz = t.posZ - c[2];
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len > 6) continue;
            double dot = len < 1.0E-4 ? 1 : (dx * DIR[f][0] + dy * DIR[f][1] + dz * DIR[f][2]) / len;
            if (Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot)))) <= 120.0D) this.attackEntityAsMob(t);
        }
    }

    private int scaled(int base) {
        float s = this.getWispStrengthModifier();
        return s > 1.0F ? (int) (base / (1.0F + (s - 1.0F) * 2.0F)) : base;
    }

    public void startBlowAttack() {
        this.blowTicks = 1;
        this.blowDelay = this.scaled(DEFAULT_BLOW_DELAY);
    }

    private double horizontalDistSq(EntityLivingBase t) {
        double dx = this.posX - t.posX, dz = this.posZ - t.posZ;
        return dx * dx + dz * dz;
    }

    public boolean isTargetInRotatingWaveAttackRange(EntityLivingBase t) {
        double d = this.horizontalDistSq(t);
        int in = WorldGenSpiritTree.RADIUS_INNER_CIRCLE, out = WorldGenSpiritTree.RADIUS_OUTER_CIRCLE;
        return d >= in * in && d <= out * out;
    }

    public void startRotatingWaveAttack() {
        this.rotatingWaveTicks = 1;
        this.rotatingWaveStart = this.rand.nextFloat() * (float) Math.PI * 2;
        this.rotatingWaveDelay = this.scaled(DEFAULT_ROTATING_WAVE_DELAY);
        this.setState(ROTATING_WAVE_STATE, 1);
    }

    public boolean isTargetInCrawlingWaveAttackRange(EntityLivingBase t) {
        double d = this.horizontalDistSq(t);
        int in = WorldGenSpiritTree.RADIUS_OUTER_CIRCLE, out = WorldGenSpiritTree.RADIUS_OUTER_CIRCLE + CRAWLING_WAVE_RANGE;
        return d >= in * in && d <= out * out;
    }

    public void startCrawlingWaveAttack() {
        this.crawlingWaveTicks = 1;
        this.crawlingWaveDelay = this.scaled(DEFAULT_CRAWLING_WAVE_DELAY);
        this.setState(CRAWLING_WAVE_STATE, 1);
    }

    public boolean isTargetInGrabAttackRange(EntityLivingBase t) {
        int out = WorldGenSpiritTree.RADIUS_OUTER_CIRCLE + CRAWLING_WAVE_RANGE;
        return this.horizontalDistSq(t) <= out * out;
    }

    public boolean startGrabAttack() {
        EntityLivingBase t = this.getAttackTarget();
        if (t == null) return false;
        World w = this.worldObj;
        for (int i = 0; i < 6; i++) {
            int x = MathHelper.floor_double(t.posX) + this.rand.nextInt(3) - 1, y = MathHelper.floor_double(t.boundingBox.minY) - 1,
                    z = MathHelper.floor_double(t.posZ) + this.rand.nextInt(3) - 1;
            if (!w.isAirBlock(x, y + 1, z) || !w.isAirBlock(x, y + 2, z)) continue;
            boolean valid = true;
            // 1.12: all 3x3 blocks under the target must be full cubes; 0.47: 6 of 9 (grass tufts, plants and edges no longer
            // make most tries fail)
            int solid = 0;
            for (int xo = -1; xo <= 1; xo++) for (int zo = -1; zo <= 1; zo++) if (w.getBlock(x + xo, y, z + zo).isNormalCube()) solid++;
            valid = solid >= 6 && w.getBlock(x, y, z).isNormalCube();
            if (valid) {
                EntityRootGrabber g = new EntityRootGrabber(w);
                g.setPosition(new int[]{x, y, z}, (int) (20 / this.getWispStrengthModifier())); // 1.12: 40 (author: too slow)
                g.setLow(true); // 0.87 (author): round the legs, as at the decay pit
                w.spawnEntityInWorld(g);
                return true;
            }
        }
        return false;
    }

    @Override
    public void startSpit(float damage) {
        super.startSpit(damage);
        this.spitDelay = this.scaled(DEFAULT_SPIT_DELAY);
        this.setState(SPIT_STATE, 1);
    }

    @Override
    protected void updateSpitAttack() {
        if (this.spitTicks == this.spitDelay) {
            this.worldObj.setEntityState(this, EVENT_SPIT);
            this.setGlowTicks(10);
            this.playSpitSound();
        }
        if (this.spitTicks > 6 + this.spitDelay) {
            this.doSpitAttack();
            this.setState(SPIT_STATE, 0);
            this.spitTicks = 0;
        } else {
            this.spitTicks++;
        }
    }

    protected void updateWispStrengthModifier() {
        SpiritTrees.Tree tree = this.getTree();
        if (tree == null) return;
        int active = 0;
        for (int[] p : tree.wispsGenerated) if (this.worldObj.getBlock(p[0], p[1], p[2]) == BLBlockRegistry.wisp) active++;
        for (int[] p : tree.wispsNotGenerated) if (this.worldObj.getBlock(p[0], p[1], p[2]) == BLBlockRegistry.wisp) active++;
        int generated = tree.wispsGenerated.size();
        float mod;
        if (active < generated) mod = 0.5F + active / (float) generated * 0.5F;
        else mod = Math.min(1.0F + (active - generated) / 6.0F, 2.0F);
        float decay = (float) Math.pow(this.getHealth() / this.getMaxHealth(), 6) * 0.33F;
        this.dataWatcher.updateObject(WISP_STRENGTH, Float.valueOf(decay * mod + (1 - decay) * this.getWispStrengthModifier()));
    }

    // IBossBL: the Betweenlands boss bar (GuiOverlay draws it for the nearest IBossBL entity, as for the Primordial Malevolence)
    @Override
    public float getMaxBossHealth() { return this.getMaxHealth(); }

    @Override
    public float getBossHealth() { return this.getHealth(); }

    @Override
    public net.minecraft.util.IChatComponent getBossName() { return this.func_145748_c_(); }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setFloat("wispStrengthModifier", this.getWispStrengthModifier());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("wispStrengthModifier")) this.dataWatcher.updateObject(WISP_STRENGTH, Float.valueOf(nbt.getFloat("wispStrengthModifier")));
    }

    // ------------------------------------------------------------------------------------------- AI

    /** 1.12 AIRespawnSmallFaces: fewer than 8 small faces within 40 blocks: one more every 180..279 ticks / strength. */
    public static class AIRespawnSmallFaces extends EntityAIBase {
        protected final EntitySpiritTreeFaceLarge entity;
        protected int executeCheckCooldown = 0, spawnCooldown = 0;
        protected boolean shouldContinue = true;

        public AIRespawnSmallFaces(EntitySpiritTreeFaceLarge e) {
            this.entity = e;
        }

        protected boolean enough() {
            return this.entity.worldObj.getEntitiesWithinAABB(EntitySpiritTreeFaceSmall.class, this.entity.boundingBox.copy().expand(40, 40, 40)).size() >= 8;
        }

        @Override
        public boolean shouldExecute() {
            if (this.entity.isEntityAlive() && this.entity.isActive()) {
                if (this.executeCheckCooldown <= 0) {
                    this.executeCheckCooldown = 20 + this.entity.getRNG().nextInt(20);
                    return !this.enough();
                }
                this.executeCheckCooldown--;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.shouldContinue = true;
        }

        @Override
        public void updateTask() {
            if (this.spawnCooldown <= 0) {
                this.spawnCooldown = (int) ((180 + this.entity.getRNG().nextInt(100)) / this.entity.getWispStrengthModifier());
                if (spawnSmallFace(this.entity.worldObj, this.entity.findSmallFacesBlocks(), this.entity.getRNG()) && this.enough()) this.shouldContinue = false;
            }
            this.spawnCooldown--;
        }

        @Override
        public boolean continueExecuting() {
            return this.entity.isActive() && this.shouldContinue;
        }
    }

    /** Places a small face on a random branch anchor (16 tries, all 6 facings in random order). */
    public static boolean spawnSmallFace(World w, List<int[]> blocks, java.util.Random rand) {
        if (blocks.isEmpty()) return false;
        EntitySpiritTreeFaceSmall face = new EntitySpiritTreeFaceSmall(w);
        for (int i = 0; i < 16; i++) {
            int[] anchor = blocks.get(rand.nextInt(blocks.size()));
            List<Integer> facings = new ArrayList<Integer>(Arrays.asList(0, 1, 2, 3, 4, 5));
            Collections.shuffle(facings, rand);
            for (int f : facings) {
                int up = f < 2 ? HORIZONTALS[rand.nextInt(4)] : UP;
                if (face.checkAnchorAt(anchor, f, up, CHECK_ALL) == 0) {
                    face.setVariant(rand.nextInt(2));
                    face.setPositionToAnchor(anchor, f, up);
                    w.spawnEntityInWorld(face);
                    return true;
                }
            }
        }
        return false;
    }

    abstract static class Cooldown extends EntityAIBase {
        protected final EntitySpiritTreeFaceLarge entity;
        protected int cooldown = 30;

        Cooldown(EntitySpiritTreeFaceLarge e) {
            this.entity = e;
        }

        abstract boolean ready(EntityLivingBase target);

        abstract int nextCooldown();

        abstract void start();

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.entity.getAttackTarget();
            if (this.entity.isActive() && t != null && this.ready(t)) {
                if (this.cooldown <= 0) {
                    this.cooldown = (int) (this.nextCooldown() / this.entity.getWispStrengthModifier());
                    return true;
                }
                this.cooldown--;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.start();
        }

        @Override
        public boolean continueExecuting() {
            return false;
        }
    }

    public static class AIBlowAttack extends Cooldown {
        AIBlowAttack(EntitySpiritTreeFaceLarge e) { super(e); }

        boolean ready(EntityLivingBase t) { return !this.entity.isAttacking() && this.entity.isTargetInBlowRange(t); }

        int nextCooldown() { return 20 + this.entity.getRNG().nextInt(20); } // 1.12: 30..59

        void start() { this.entity.startBlowAttack(); }
    }

    public static class AIRotatingWaveAttack extends Cooldown {
        AIRotatingWaveAttack(EntitySpiritTreeFaceLarge e) { super(e); }

        boolean ready(EntityLivingBase t) { return this.entity.rotatingWaveTicks == 0 && this.entity.isTargetInRotatingWaveAttackRange(t); }

        int nextCooldown() { return 40 + this.entity.getRNG().nextInt(40); } // 1.12: 60..139

        void start() { this.entity.startRotatingWaveAttack(); }
    }

    public static class AICrawlingWaveAttack extends Cooldown {
        AICrawlingWaveAttack(EntitySpiritTreeFaceLarge e) { super(e); }

        boolean ready(EntityLivingBase t) { return this.entity.crawlingWaveTicks == 0 && this.entity.isTargetInCrawlingWaveAttackRange(t); }

        int nextCooldown() { return 40 + this.entity.getRNG().nextInt(40); } // 1.12: 60..139

        void start() { this.entity.startCrawlingWaveAttack(); }
    }

    public static class AIGrabAttack extends Cooldown {
        AIGrabAttack(EntitySpiritTreeFaceLarge e) { super(e); }

        boolean ready(EntityLivingBase t) { return t.onGround && this.entity.isTargetInGrabAttackRange(t); } // 0.47: also while spitting/blowing

        int nextCooldown() { return 10 + this.entity.getRNG().nextInt(20); } // 1.12: 60..139, 0.44: 20..49

        void start() { this.entity.startGrabAttack(); }
    }

    // ---------------------------------------------------------------- stage 7: boss music through the Betweenlands' own music ticker
    // (BLMusicHandler plays it instead of the dimension music while the boss is within 32 blocks)

    @Override
    public String getMusicFile(net.minecraft.entity.player.EntityPlayer listener) { return "wodblbackport:spiritTree.fightMusic"; }

    @Override
    public double getMusicRange(net.minecraft.entity.player.EntityPlayer listener) { return 32.0D; }

    @Override
    public boolean isMusicActive(net.minecraft.entity.player.EntityPlayer listener) {
        return this.isEntityAlive() && this.getHealth() > 0 && this.worldObj.difficultySetting != net.minecraft.world.EnumDifficulty.PEACEFUL;
    }
}
