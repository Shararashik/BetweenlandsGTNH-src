package wod.blbackport.entity;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 0.128: "Them", the simulacrum effect THEM as the author reworked it. In 1.12 THEM only draws far-off silhouettes
 * (ParticleThem) in the dense fog near the statue; here the figures are entities that walk up to a player within 16
 * blocks of a working THEM statue while the Dense Fog is on, and dissolve with a whisper 2 blocks from them. They can't
 * be hit and do no harm. While a figure is within 12 blocks of its player: the screen wavers (client, ThemEffects), BL
 * life crystals in the inventory charge (one point of wear per second), and Thaumcraft warp slowly builds (one
 * temporary warp every "Them Warp Interval" ticks of exposure; only if Thaumcraft is installed). Drawn as the 1.12
 * silhouette sprite (5 figures), without writing depth, so the shaderpack fog behind them stays.
 */
public class EntityThem extends Entity {

    public static int warpInterval = 200; // 0.134: faster (was 600)
    public static boolean chargeCrystals = true;
    /** 0.132 (author): the decay meter fills as if eating a Sap Ball (2 points) every this many ticks near the figures. */
    public static int decayInterval = 200;

    private static void healDecay(EntityPlayer p) {
        if (!thebetweenlands.decay.DecayManager.isDecayEnabled(p)) return;
        thebetweenlands.decay.DecayManager.getDecayStats(p).addStats(2, 0.0F); // ItemSapBall.getDecayHealAmount = 2
    }

    private static final int DW_TARGET = 20, DW_SPRITE = 21, DW_DISSOLVE = 22;
    private int life;

    public EntityThem(World w) {
        super(w);
        this.setSize(0.6F, 1.8F); // setSize
        this.stepHeight = 1.0F; // stepHeight
    }

    public EntityThem(World w, EntityPlayer target) {
        this(w);
        this.dataWatcher.updateObject(DW_TARGET, target.getEntityId());
        this.dataWatcher.updateObject(DW_SPRITE, (byte) w.rand.nextInt(5));
    }

    @Override
    protected void entityInit() { // entityInit
        this.dataWatcher.addObject(DW_TARGET, -1);
        this.dataWatcher.addObject(DW_SPRITE, (byte) 0);
        this.dataWatcher.addObject(DW_DISSOLVE, (byte) 0);
    }

    public int sprite() { return this.dataWatcher.getWatchableObjectByte(DW_SPRITE); }

    public int dissolveTicks() { return this.dataWatcher.getWatchableObjectByte(DW_DISSOLVE); }

    public EntityPlayer target() {
        Entity e = this.worldObj.getEntityByID(this.dataWatcher.getWatchableObjectInt(DW_TARGET));
        return e instanceof EntityPlayer ? (EntityPlayer) e : null;
    }

    public int age() { return this.life; }

    @Override
    public boolean canBeCollidedWith() { return false; } // canBeCollidedWith: can't be hit

    @Override
    public boolean canBePushed() { return false; } // canBePushed

    @Override
    public boolean hitByEntity(Entity e) { return true; } // hitByEntity: ignore

    @Override
    public boolean attackEntityFrom(DamageSource s, float a) { return false; } // attackEntityFrom

    @Override
    public boolean isInRangeToRenderDist(double d) { return d < 64 * 64; } // isInRangeToRenderDist

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        this.life++;
        EntityPlayer p = this.target();
        int dissolve = this.dissolveTicks();
        if (this.worldObj.isRemote) {
            if (dissolve > 0) {
                for (int i = 0; i < 2; i++) {
                    this.worldObj.spawnParticle("largesmoke", this.posX + (this.rand.nextDouble() - 0.5D) * 0.6D,
                            this.posY + this.rand.nextDouble() * 1.8D, this.posZ + (this.rand.nextDouble() - 0.5D) * 0.6D, 0, 0.02D, 0);
                }
            }
            return;
        }
        if (dissolve > 0) {
            this.dataWatcher.updateObject(DW_DISSOLVE, (byte) (dissolve + 1));
            if (dissolve >= 20) this.setDead();
            return;
        }
        if (p == null || p.isDead || p.worldObj != this.worldObj || this.getDistanceSqToEntity(p) > 48 * 48 || this.life > 1200
                || (this.life % 20 == 0 && wod.blbackport.block.Simulacrum.closest(this.worldObj, p.posX, p.posY, p.posZ,
                        32.0D, wod.blbackport.block.Simulacrum.THEM) == null)) { // 0.130: only while a THEM statue near the player works
            this.dissolve(false);
            return;
        }
        double dx = p.posX - this.posX, dz = p.posZ - this.posZ;
        double dist = Math.sqrt(dx * dx + dz * dz);
        this.rotationYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        if (dist < 2.0D) {
            this.dissolve(true);
            return;
        }
        double speed = 0.11D;
        this.motionX = dx / dist * speed;
        this.motionZ = dz / dist * speed;
        this.motionY -= 0.08D;
        if (this.isCollidedHorizontally && this.onGround) this.motionY = 0.42D; // jump over what the step doesn't
        this.moveEntity(this.motionX, this.motionY, this.motionZ); // moveEntity
        this.motionY *= 0.98D;
        if (this.onGround) this.motionY = Math.max(this.motionY, 0.0D);
        if (dist < 12.0D) expose(p);
    }

    private void dissolve(boolean whisper) {
        this.dataWatcher.updateObject(DW_DISSOLVE, (byte) 1);
        if (whisper) this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":them.whisper", 0.8F, 0.9F + this.rand.nextFloat() * 0.2F);
    }

    // --- exposure: crystals and warp, once per tick per player -----------------------------------------------------------

    private static final Map<EntityPlayer, long[]> EXPOSURE = new WeakHashMap<EntityPlayer, long[]>();
    private static Method addWarp;
    private static boolean warpChecked;

    private static void expose(EntityPlayer p) {
        long now = p.worldObj.getTotalWorldTime();
        long[] s = EXPOSURE.get(p);
        if (s == null) EXPOSURE.put(p, s = new long[]{-1, 0});
        if (s[0] == now) return;
        s[0] = now;
        s[1]++;
        if (chargeCrystals && s[1] % 20 == 0) chargeCrystal(p);
        if (warpInterval > 0 && s[1] % warpInterval == 0) addWarp(p);
        if (decayInterval > 0 && s[1] % decayInterval == 0) healDecay(p);
    }

    private static void chargeCrystal(EntityPlayer p) {
        net.minecraft.item.Item crystal = thebetweenlands.items.BLItemRegistry.lifeCrystal;
        for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s != null && s.getItem() == crystal && s.getItemDamage() > 0) {
                s.setItemDamage(s.getItemDamage() - 1); // setItemDamage
                return;
            }
        }
    }

    /** Thaumcraft warp (temporary), only if Thaumcraft is installed (ThaumcraftApiHelper.addWarpToPlayer by reflection). */
    private static void addWarp(EntityPlayer p) {
        if (!warpChecked) {
            warpChecked = true;
            try {
                addWarp = Class.forName("thaumcraft.api.ThaumcraftApiHelper").getMethod("addWarpToPlayer", EntityPlayer.class, int.class, boolean.class);
            } catch (Throwable t) {
                addWarp = null;
            }
        }
        if (addWarp == null) return;
        try {
            addWarp.invoke(null, p, 1, true);
        } catch (Throwable t) {
            // no warp
        }
    }

    // --- spawning by a THEM statue (Simulacrum.Tile, server, once a second) ----------------------------------------------

    public static void spawnNear(World w, int sx, int sy, int sz) {
        // 0.131: no longer needs the Dense Fog event (the own fog of 0.131..0.134 was removed in 0.135)
        for (Object o : w.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode || p.getDistanceSq(sx + 0.5D, sy + 0.5D, sz + 0.5D) > 24 * 24) continue;
            if (w.rand.nextInt(2) != 0) continue; // 0.131: 1 of 2 each second (1.12: 1 of 5)
            int count = 0;
            for (Object e : w.getEntitiesWithinAABB(EntityThem.class, p.boundingBox.expand(48, 24, 48))) {
                if (((EntityThem) e).target() == p) count++;
            }
            if (count >= 4) continue;
            for (int tries = 0; tries < 8; tries++) {
                double a = w.rand.nextDouble() * Math.PI * 2, r = 12 + w.rand.nextDouble() * 12;
                int x = MathHelper.floor_double(p.posX + Math.cos(a) * r), z = MathHelper.floor_double(p.posZ + Math.sin(a) * r);
                int y0 = MathHelper.floor_double(p.posY);
                for (int dy = 4; dy >= -6; dy--) {
                    int y = y0 + dy;
                    if (w.isSideSolid(x, y - 1, z, ForgeDirection.UP) && w.isAirBlock(x, y, z) && w.isAirBlock(x, y + 1, z)) {
                        EntityThem t = new EntityThem(w, p);
                        t.setLocationAndAngles(x + 0.5D, y, z + 0.5D, w.rand.nextFloat() * 360.0F, 0.0F);
                        w.spawnEntityInWorld(t);
                        tries = 8;
                        break;
                    }
                }
            }
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) { this.setDead(); } // never kept: they vanish with the fog

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound n) { return false; } // writeToNBTOptional: not saved
}
