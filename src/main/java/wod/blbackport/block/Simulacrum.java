package wod.blbackport.block;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 0.127: 3.9.6 simulacrum effects (TileEntitySimulacrum), with the author's changes. A generated statue sleeps (as 1.12:
 * it gets a random effect but stays inactive); a statue placed by a player is active, and works only while it has fuel:
 * Sap Spit in the fuel slot of its window, one spit = one Minecraft day (24000 ticks). Blessing takes the Spirit Fruit
 * from the offering slot of the window (1.12: an offering table next to the statue). Effects: RANDOM (a random secondary
 * effect now and then), IMITATION (the viewer hears the last mob they killed), WEAKNESS (slower mining within 16),
 * RESURRECTION (1 of 4 dying mobs within 16 comes back after 3..6 s; not EvilCraft's vengeance spirits), SANCTUARY (relays
 * a running BL repeller within 18: repels monsters around the statue with the repeller's fuel), FERTILITY (mire snails
 * during Heavy Rain), WISP (a wisp above the statue during Auroras), WISDOM (a fountain of false experience orbs, some
 * take experience), BLESSING (a blessed player who dies in this dimension gets back up), THEM (0.128: figures in the
 * dense fog walk up to players, EntityThem). ATTRACTION comes with the 1.12 thunderstorm. Creative + sneak + right click cycles the effect.
 */
public final class Simulacrum {

    private Simulacrum() {}

    public static final String[] EFFECTS = {"none", "random", "them", "imitation", "weakness", "resurrection", "sanctuary",
            "fertility", "attraction", "wisp", "wisdom", "blessing"};
    public static final int NONE = 0, RANDOM = 1, THEM = 2, IMITATION = 3, WEAKNESS = 4, RESURRECTION = 5, SANCTUARY = 6,
            FERTILITY = 7, ATTRACTION = 8, WISP = 9, WISDOM = 10, BLESSING = 11;
    public static final int FUEL_TICKS = 24000;
    public static final String NBT_EFFECT = "simulacrumEffectId";

    /** Working statues of the loaded worlds (both sides). */
    static final Set<Tile> WORKING = Collections.newSetFromMap(new WeakHashMap<Tile, Boolean>());

    public static void register() {
        GameRegistry.registerTileEntity(Tile.class, WoDBetweenlandsBackport.MODID + ":simulacrum");
        Events ev = new Events();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ev);
    }

    public static void registerEntities(int orbId, int resurrectionId) {
        EntityRegistry.registerModEntity(FalseXPOrb.class, "falseXPOrb", orbId, WoDBetweenlandsBackport.instance, 64, 20, true);
        EntityRegistry.registerModEntity(Resurrection.class, "resurrection", resurrectionId, WoDBetweenlandsBackport.instance, 64, 20, false);
    }

    /** 0.138 (author): statues work only in the Betweenlands, unless "Simulacra Outside Betweenlands" (general) is on. */
    public static boolean outsideBetweenlands = false;

    public static boolean dimensionAllowed(World w) {
        return outsideBetweenlands || (w != null && w.provider instanceof thebetweenlands.world.WorldProviderBetweenlands);
    }

    public static boolean isFuel(ItemStack s) { return s != null && s.getItem() == WoDBetweenlandsBackport.sapSpit; }

    public static boolean isOffering(ItemStack s) { return s != null && s.getItem() == WoDBetweenlandsBackport.spiritFruit; }

    /** 1.12 getClosestActiveTile: the nearest working statue with the effect (main or secondary) in range. */
    public static Tile closest(World w, double x, double y, double z, double range, int effect) {
        Tile best = null;
        double bestD = range * range;
        synchronized (WORKING) {
            for (Tile t : WORKING) {
                if (t.isInvalid() || t.getWorldObj() != w || !t.has(effect)) continue;
                double dx = t.xCoord + 0.5D - x, dy = t.yCoord + 0.5D - y, dz = t.zCoord + 0.5D - z;
                double d = dx * dx + dy * dy + dz * dz;
                if (d <= bestD) { bestD = d; best = t; }
            }
        }
        return best;
    }

    /** Working statues of this world within range (client: the hum). */
    public static java.util.List<Tile> workingNear(World w, double x, double y, double z, double range) {
        java.util.List<Tile> out = new ArrayList<Tile>();
        synchronized (WORKING) {
            for (Tile t : WORKING) {
                if (t.isInvalid() || t.getWorldObj() != w) continue;
                double dx = t.xCoord + 0.5D - x, dy = t.yCoord + 0.5D - y, dz = t.zCoord + 0.5D - z;
                if (dx * dx + dy * dy + dz * dz <= range * range) out.add(t);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------------------------

    public static class Tile extends TileEntity implements IInventory {
        public int effect = NONE, secondary = NONE;
        /** Placed by a player (generated statues sleep). */
        public boolean active;
        /** The effect was chosen (a fresh generated statue picks a random one on its first tick). */
        private boolean initialised;
        public int fuel;
        private final ItemStack[] items = new ItemStack[2];
        private String customName = "";
        // client mirror of "working" and of the offering slot, from the description packet
        private boolean clientWorking, clientOffering;
        private int soundCooldown, snailTimer = -1, sanctuaryDeploy;
        private boolean lastWorking;

        public boolean working() {
            return this.worldObj != null && this.worldObj.isRemote ? this.clientWorking : this.active && this.fuel > 0 && this.table() != null && dimensionAllowed(this.worldObj);
        }

        /** 0.131: the offering table standing in front of the statue (where its face looks), or null. */
        public OfferingTable.Tile table() {
            if (this.worldObj == null) return null;
            int f = this.worldObj.getBlockMetadata(this.xCoord, this.yCoord, this.zCoord) & 3;
            int[] o = DungeonModelBlocks.offset(f);
            TileEntity te = this.worldObj.getTileEntity(this.xCoord + o[0], this.yCoord, this.zCoord + o[1]);
            return te instanceof OfferingTable.Tile ? (OfferingTable.Tile) te : null;
        }

        public boolean has(int e) { return this.effect == e || this.secondary == e; }

        /** A statue from before 0.127 (or not ticked yet) gets its random generated effect now. */
        public void ensureInitialised() {
            if (this.initialised || this.worldObj == null) return;
            this.initialised = true;
            this.effect = this.worldObj.rand.nextInt(EFFECTS.length);
        }

        public void setEffect(int e) {
            this.effect = e;
            this.secondary = NONE;
            this.initialised = true;
            this.sync();
        }

        public String getCustomName() { return this.customName; }

        public void setCustomName(String n) { this.customName = n == null ? "" : n; }

        void sync() {
            this.markDirty();
            if (this.worldObj != null) {
                this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord); // markBlockForUpdate
                this.sendState();
            }
        }

        /** 0.132: the state for clients also goes by own packet (the description packet alone did not reach them reliably). */
        void sendState() {
            if (this.worldObj == null || this.worldObj.isRemote) return;
            OfferingTable.Tile table = this.table();
            int flags = (this.active && this.fuel > 0 && table != null && dimensionAllowed(this.worldObj) ? 1 : 0) | (table != null && isOffering(table.getStackInSlot(1)) ? 2 : 0);
            wod.blbackport.network.BLBNetwork.channel.sendToAllAround(new wod.blbackport.network.BLBNetwork.SimulacrumState(
                            this.xCoord, this.yCoord, this.zCoord, this.effect, this.secondary, flags),
                    new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(this.worldObj.provider.dimensionId,
                            this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D, 80.0D));
        }

        /** Client: state from SimulacrumState. */
        public void applyState(int effect, int secondary, int flags) {
            this.effect = effect;
            this.secondary = secondary;
            boolean was = this.clientWorking;
            this.clientWorking = (flags & 1) != 0;
            this.clientOffering = (flags & 2) != 0;
            if (was != this.clientWorking && this.worldObj != null) {
                cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Simulacrum at %d %d %d (client): %s, effect %s", this.xCoord,
                        this.yCoord, this.zCoord, this.clientWorking ? "awake" : "asleep", EFFECTS[Math.max(0, Math.min(EFFECTS.length - 1, effect))]);
                this.worldObj.func_147479_m(this.xCoord, this.yCoord, this.zCoord);
                this.worldObj.func_147451_t(this.xCoord, this.yCoord, this.zCoord);
            }
        }

        @Override
        public void updateEntity() { // updateEntity
            World w = this.worldObj;
            if (!w.isRemote) {
                if (!this.initialised) { // generated: 1.12 WorldGenSimulacrum gives a random effect (NONE included)
                    this.initialised = true;
                    this.effect = w.rand.nextInt(EFFECTS.length);
                    this.markDirty();
                }
                OfferingTable.Tile table = this.table();
                boolean here = dimensionAllowed(w); // 0.138: only in the Betweenlands unless configured
                if (here && this.active && table != null && this.fuel <= 0 && isFuel(table.getStackInSlot(0))) {
                    table.decrStackSize(0, 1);
                    this.fuel = FUEL_TICKS;
                }
                if (here && this.active && table != null && this.fuel > 0) this.fuel--;
                boolean working = here && this.active && this.fuel > 0 && table != null;
                if ((w.getTotalWorldTime() + this.xCoord * 7 + this.zCoord * 3) % 40 == 0) this.sendState(); // for new viewers
                if (working != this.lastWorking) {
                    this.lastWorking = working;
                    this.sync();
                    w.func_147451_t(this.xCoord, this.yCoord, this.zCoord); // updateAllLightTypes: the glow
                }
            }
            boolean working = this.working();
            synchronized (WORKING) {
                if (working) WORKING.add(this); else WORKING.remove(this);
            }
            if (!working) return;
            this.update(this.effect);
            if (this.secondary != this.effect) this.update(this.secondary);
        }

        private void update(int e) {
            World w = this.worldObj;
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            switch (e) {
                case RANDOM: // 0.132 (author): now and then a random Betweenlands elixir to the players around (1.12: a random secondary effect)
                    if (!w.isRemote && w.getTotalWorldTime() % 20 == 0 && w.rand.nextInt(200) == 0) this.randomElixir();
                    break;
                case THEM: // 0.128: the figures walk up to players (EntityThem)
                    if (!w.isRemote && w.getTotalWorldTime() % 20 == 0) wod.blbackport.entity.EntityThem.spawnNear(w, x, y, z);
                    break;
                case IMITATION:
                    if (w.isRemote && w.getTotalWorldTime() % 20 == 0 && --this.soundCooldown <= 0) {
                        this.soundCooldown = w.rand.nextInt(30) + 30;
                        Client.playImitation(this);
                    }
                    break;
                case SANCTUARY:
                    this.sanctuary();
                    break;
                case FERTILITY:
                    if (!w.isRemote) this.fertility(); // 0.132: always (1.12: during Heavy Rain)
                    break;
                case WISP:
                    if (!w.isRemote && w.getTotalWorldTime() % 200 == 0 && w.isAirBlock(x, y + 1, z)) { // 0.132: always (1.12: during Auroras)
                        w.setBlock(x, y + 1, z, thebetweenlands.blocks.BLBlockRegistry.wisp); // setBlock
                    }
                    break;
                case WISDOM:
                    if (!w.isRemote && w.getTotalWorldTime() % 160 == 0) this.wisdom();
                    break;
                case BLESSING:
                    if (w.getTotalWorldTime() % 4 == 0) this.blessing();
                    break;
                default:
                    break;
            }
        }

        // --- SANCTUARY: 1.12 extends the closest active repeller within 18 (the statue repels with radius state 3) ---------


        private void sanctuary() {
            World w = this.worldObj;
            double cx = this.xCoord + 0.5D, cy = this.yCoord + 0.5D, cz = this.zCoord + 0.5D;
            thebetweenlands.tileentities.TileEntityRepeller source = null;
            double best = 18.0D * 18.0D;
            for (Object o : w.loadedTileEntityList) { // loadedTileEntityList
                if (!(o instanceof thebetweenlands.tileentities.TileEntityRepeller)) continue;
                thebetweenlands.tileentities.TileEntityRepeller r = (thebetweenlands.tileentities.TileEntityRepeller) o;
                double d = r.getDistanceFrom(cx, cy, cz); // getDistanceFrom (squared)
                float radius = r.getRadius(1.0F);
                if (d <= best && d <= radius * radius && r.isRunning()) { best = d; source = r; }
            }
            if (source == null) { this.sanctuaryDeploy = 0; return; }
            if (this.sanctuaryDeploy < 80) this.sanctuaryDeploy++;
            if (w.isRemote) return;
            float radius = 18.0F * this.sanctuaryDeploy / 80.0F;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx - radius - 5, cy - radius - 5, cz - radius - 5, cx + radius + 5, cy + radius + 5, cz + radius + 5);
            int pushed = 0;
            for (Object o : w.getEntitiesWithinAABB(IMob.class, box)) {
                Entity m = (Entity) o;
                if (m instanceof thebetweenlands.entities.mobs.EntityWight || m instanceof thebetweenlands.entities.mobs.boss.IBossBL) continue;
                double dx = m.posX - cx, dz = m.posZ - cz, dy = m.posY - cy;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist >= radius || dist < 1.0E-4D) continue;
                double len = Math.sqrt(dx * dx + dz * dz) + 1.0E-4D;
                double push = (1.0D - dist / radius) * 1.5D + 0.5D;
                m.motionX = dx / len * push * 0.25D;
                m.motionZ = dz / len * push * 0.25D;
                m.velocityChanged = true; // velocityChanged
                if (m instanceof EntityLivingBase) ((EntityLivingBase) m).addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 1));
                pushed++;
            }
            // fuel of the source: as the 1.7.10 repeller, 4e-6 x (radius state + 1) per tick, state 3
            source.fuel = Math.max(0.0F, source.fuel - 4.0E-6F * 4);
            if (pushed > 0) source.markDirty();
        }

        // --- RANDOM (0.132): a random Betweenlands elixir, 1..3 minutes, strength I or II, to every player within 16 ---------

        private void randomElixir() {
            World w = this.worldObj;
            java.util.List<thebetweenlands.herblore.elixirs.effects.ElixirEffect> all = thebetweenlands.herblore.elixirs.ElixirEffectRegistry.getEffects();
            if (all == null || all.isEmpty()) return;
            thebetweenlands.herblore.elixirs.effects.ElixirEffect el = all.get(w.rand.nextInt(all.size()));
            int duration = 1200 + w.rand.nextInt(2400), strength = w.rand.nextInt(2);
            for (Object o : w.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                if (p.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) > 16 * 16) continue;
                p.addPotionEffect(el.createEffect(duration, strength));
                cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Random simulacrum at %d %d %d gave %s the elixir %s (%d ticks, strength %d)",
                        this.xCoord, this.yCoord, this.zCoord, p.getCommandSenderName(), el.getEffectName(), duration, strength + 1);
            }
            w.playSoundEffect(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D, "random.levelup", 0.4F, 0.5F);
        }

        // --- FERTILITY: 1.12 mire snail spawner (delay 600..1200, one at a time, check range 24) during Heavy Rain ---------

        private void fertility() {
            World w = this.worldObj;
            if (this.snailTimer < 0) this.snailTimer = 600 + w.rand.nextInt(600);
            if (--this.snailTimer > 0) return;
            this.snailTimer = 600 + w.rand.nextInt(600);
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 24, y - 24, z - 24, x + 25, y + 25, z + 25);
            if (w.getEntitiesWithinAABB(thebetweenlands.entities.mobs.EntityMireSnail.class, box).size() >= 6) return;
            for (int i = 0; i < 8; i++) {
                int sx = x + w.rand.nextInt(9) - 4, sz = z + w.rand.nextInt(9) - 4, sy = y + w.rand.nextInt(3) - 1;
                if (!w.isAirBlock(sx, sy, sz) || !w.isSideSolid(sx, sy - 1, sz, ForgeDirection.UP)) continue;
                thebetweenlands.entities.mobs.EntityMireSnail snail = new thebetweenlands.entities.mobs.EntityMireSnail(w);
                snail.setLocationAndAngles(sx + 0.5D, sy, sz + 0.5D, w.rand.nextFloat() * 360.0F, 0.0F);
                if (!snail.getCanSpawnHere()) continue; // getCanSpawnHere
                snail.onSpawnWithEgg(null); // onSpawnWithEgg
                w.spawnEntityInWorld(snail);
                return;
            }
        }

        // --- WISDOM: 1.12 fountain of false experience orbs for the closest player within 8 ---------------------------------

        private void wisdom() {
            World w = this.worldObj;
            double cx = this.xCoord + 0.5D, cy = this.yCoord, cz = this.zCoord + 0.5D;
            if (!w.getEntitiesWithinAABB(FalseXPOrb.class, AxisAlignedBB.getBoundingBox(cx - 16, cy - 16, cz - 16, cx + 16, cy + 16, cz + 16)).isEmpty()) return;
            EntityPlayer player = w.getClosestPlayer(cx, cy + 0.5D, cz, 8.0D); // getClosestPlayer
            if (player == null) return;
            java.util.Random r = w.rand;
            // 0.132: works for any player (1.12: only when the drawn amount is below the player's experience, so nothing
            // happened with little experience); the negative orbs can't take more than the player has
            int total = Math.max(player.experienceTotal, 100); // experienceTotal
            int xp = r.nextInt((int) Math.min(Math.abs(r.nextGaussian() * Math.min(total, 1200)), 2400) + 1);
            xp = Math.max(xp, 10 + r.nextInt(21)); // 0.133: the 1.12 draw is often 0 for little experience (an empty fountain)
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Simulacrum of wisdom at %d %d %d: a fountain of %d experience for %s",
                    this.xCoord, this.yCoord, this.zCoord, xp, player.getCommandSenderName());
            UUID uuid = player.getUniqueID();
            int negativeXp = xp;
            float multiplier = 1.0F + MathHelper.clamp_float((float) r.nextGaussian(), -0.5F, 0.5F) - 0.025F;
            xp = (int) (xp * multiplier);
            List<Entity> orbs = new ArrayList<Entity>();
            for (int i = 0; i < 32; i++) {
                int neg = 0;
                if (negativeXp > 0) {
                    if (i != 31) { neg = r.nextInt(negativeXp / 8 + 1) + 1; negativeXp -= neg; } else neg = negativeXp;
                }
                int pos = 0;
                if (xp > 0) {
                    if (i != 31) { pos = r.nextInt(xp / 8 + 1) + 1; xp -= pos; } else pos = xp;
                }
                if (neg > 0) orbs.add(new FalseXPOrb(w, cx, cy, cz, -neg, uuid));
                if (pos > 0) orbs.add(new FalseXPOrb(w, cx, cy, cz, pos, uuid));
            }
            if (orbs.isEmpty()) return;
            Collections.shuffle(orbs, r);
            float stepH = (float) Math.PI * 2 / orbs.size() * 6, stepV = (float) Math.PI * 2 / orbs.size() / 4;
            for (int i = 0; i < orbs.size(); i++) {
                double hc = Math.cos(stepH * i), hs = Math.sin(stepH * i), vc = Math.cos(stepV * i), vs = Math.sin(stepV * i);
                double dx = hs * vc, dy = vs, dz = hc * vc;
                Entity orb = orbs.get(i);
                orb.motionX = dx * 0.25D;
                orb.motionY = 0.1D + dy * 0.35D;
                orb.motionZ = dz * 0.25D;
                orb.setLocationAndAngles(orb.posX + dx * 0.65D, orb.posY + dy * 2.0D, orb.posZ + dz * 0.65D, 0, 0);
                w.spawnEntityInWorld(orb);
            }
        }

        // --- BLESSING: the offering slot (1.12: a Spirit Fruit on an offering table within 2.5 of the player) --------------

        private void blessing() {
            World w = this.worldObj;
            double cx = this.xCoord + 0.5D, cy = this.yCoord + 0.5D, cz = this.zCoord + 0.5D;
            OfferingTable.Tile table = w.isRemote ? null : this.table();
            boolean offering = w.isRemote ? this.clientOffering : table != null && isOffering(table.getStackInSlot(1));
            if (!offering) return;
            EntityPlayer target = null;
            double best = 16.0D;
            for (Object o : w.playerEntities) { // playerEntities
                EntityPlayer p = (EntityPlayer) o;
                double d = p.getDistanceSq(cx, cy, cz);
                if (d <= best && !this.isBlessedHere(p)) { best = d; target = p; }
            }
            if (target == null) return;
            if (!w.isRemote) {
                if (w.rand.nextInt(40) == 0) {
                    table.decrStackSize(1, 1);
                    NBTTagCompound b = new NBTTagCompound();
                    b.setInteger("dim", target.dimension);
                    b.setInteger("x", this.xCoord);
                    b.setInteger("y", this.yCoord);
                    b.setInteger("z", this.zCoord);
                    persisted(target).setTag(BLESSING_TAG, b);
                    target.addChatComponentMessage(new ChatComponentTranslation("chat.wodblbackport.simulacrum.blessed"));
                    w.playSoundEffect(cx, cy, cz, "random.levelup", 0.5F, 0.6F);
                    cpw.mods.fml.common.FMLLog.info("%s", "[WoDBLBackport] " + target.getCommandSenderName() + " blessed by the simulacrum at "
                            + this.xCoord + " " + this.yCoord + " " + this.zCoord);
                }
            } else {
                Client.blessingParticles(w, (float) cx, (float) (cy + 0.6D), (float) cz);
            }
        }

        private boolean isBlessedHere(EntityPlayer p) {
            if (p.worldObj.isRemote) return false; // the client doesn't know; it only draws particles
            NBTTagCompound b = persisted(p).getCompoundTag(BLESSING_TAG);
            return b.hasKey("dim") && b.getInteger("dim") == p.dimension && b.getInteger("x") == this.xCoord
                    && b.getInteger("y") == this.yCoord && b.getInteger("z") == this.zCoord;
        }

        @Override
        public void invalidate() { // invalidate
            super.invalidate();
            synchronized (WORKING) { WORKING.remove(this); }
        }

        @Override
        public void onChunkUnload() {
            synchronized (WORKING) { WORKING.remove(this); }
        }

        // --- NBT, sync ----------------------------------------------------------------------------------------------------

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.effect = n.getInteger("effectId");
            this.secondary = n.getInteger("secondaryEffectId");
            this.active = n.getBoolean("isActive");
            this.initialised = n.getBoolean("initialised");
            this.fuel = n.getInteger("fuel");
            this.customName = n.getString("customName");
            NBTTagList list = n.getTagList("Items", 10);
            for (int i = 0; i < this.items.length; i++) this.items[i] = null;
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound t = list.getCompoundTagAt(i);
                int slot = t.getByte("Slot");
                if (slot >= 0 && slot < this.items.length) this.items[slot] = ItemStack.loadItemStackFromNBT(t);
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setInteger("effectId", this.effect);
            n.setInteger("secondaryEffectId", this.secondary);
            n.setBoolean("isActive", this.active);
            n.setBoolean("initialised", this.initialised);
            n.setInteger("fuel", this.fuel);
            n.setString("customName", this.customName);
            NBTTagList list = new NBTTagList();
            for (int i = 0; i < this.items.length; i++) {
                if (this.items[i] == null) continue;
                NBTTagCompound t = new NBTTagCompound();
                t.setByte("Slot", (byte) i);
                this.items[i].writeToNBT(t);
                list.appendTag(t);
            }
            n.setTag("Items", list);
        }

        @Override
        public Packet getDescriptionPacket() { // getDescriptionPacket
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger("effectId", this.effect);
            n.setInteger("secondaryEffectId", this.secondary);
            OfferingTable.Tile table = this.table();
            n.setBoolean("working", this.active && this.fuel > 0 && table != null && dimensionAllowed(this.worldObj));
            n.setBoolean("offering", table != null && isOffering(table.getStackInSlot(1)));
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
            NBTTagCompound n = pkt.func_148857_g();
            this.effect = n.getInteger("effectId");
            this.secondary = n.getInteger("secondaryEffectId");
            boolean was = this.clientWorking;
            this.clientWorking = n.getBoolean("working");
            this.clientOffering = n.getBoolean("offering");
            if (was != this.clientWorking && this.worldObj != null) { // glowing eyes and light
                this.worldObj.func_147479_m(this.xCoord, this.yCoord, this.zCoord); // markBlockForRenderUpdate
                this.worldObj.func_147451_t(this.xCoord, this.yCoord, this.zCoord);
            }
        }

        // --- IInventory: 0 fuel (Sap Spit), 1 offering (Spirit Fruit) -----------------------------------------------------

        @Override public int getSizeInventory() { return 2; }
        @Override public ItemStack getStackInSlot(int i) { return this.items[i]; }

        @Override
        public ItemStack decrStackSize(int i, int n) {
            if (this.items[i] == null) return null;
            ItemStack s = this.items[i].splitStack(n); // splitStack
            if (this.items[i].stackSize <= 0) this.items[i] = null;
            this.sync();
            return s;
        }

        @Override public ItemStack getStackInSlotOnClosing(int i) { ItemStack s = this.items[i]; this.items[i] = null; return s; }
        @Override public void setInventorySlotContents(int i, ItemStack s) { this.items[i] = s; this.sync(); }
        @Override public String getInventoryName() { return "container." + WoDBetweenlandsBackport.MODID + ".simulacrum"; }
        @Override public boolean hasCustomInventoryName() { return false; }
        @Override public int getInventoryStackLimit() { return 64; }
        @Override public boolean isUseableByPlayer(EntityPlayer p) { return this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) == this && p.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) <= 64.0D; }
        @Override public void openInventory() {}
        @Override public void closeInventory() {}
        @Override public boolean isItemValidForSlot(int i, ItemStack s) { return i == 0 ? isFuel(s) : isOffering(s); }

        public void dropItems() {
            for (int i = 0; i < this.items.length; i++) {
                if (this.items[i] == null) continue;
                net.minecraft.entity.item.EntityItem e = new net.minecraft.entity.item.EntityItem(this.worldObj,
                        this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D, this.items[i]);
                this.worldObj.spawnEntityInWorld(e);
                this.items[i] = null;
            }
        }
    }

    static final String BLESSING_TAG = "wodblbackport:blessing";

    static NBTTagCompound persisted(EntityPlayer p) {
        NBTTagCompound data = p.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    /** A BL environment event (Betweenlands only). */
    public static boolean eventActive(World w, String name) {
        if (!(w.provider instanceof thebetweenlands.world.WorldProviderBetweenlands)) return false;
        try {
            thebetweenlands.world.events.EnvironmentEvent e = ((thebetweenlands.world.WorldProviderBetweenlands) w.provider)
                    .getWorldData().getEnvironmentEventRegistry().forName(name);
            return e != null && e.isActive();
        } catch (Exception ex) {
            return false;
        }
    }

    /** Takes experience points from the player (1.12 ItemRing.removeXp); returns how many were taken. */
    static int removeXp(EntityPlayer p, int amount) {
        int total = p.experienceTotal;
        int taken = Math.min(total, amount);
        int left = total - taken;
        p.experienceLevel = 0; // experienceLevel
        p.experience = 0.0F; // experience
        p.experienceTotal = 0;
        p.addExperience(left); // addExperience
        return taken;
    }

    // ---------------------------------------------------------------------------------------------------------------------

    /**
     * 0.131: the window of the offering table in front of a statue: fuel slot (Sap Spit), offering slot (Spirit Fruit),
     * and the state of the statue behind the table (effect, secondary effect, fuel, awake or not, or no statue).
     */
    public static class Container extends net.minecraft.inventory.Container {
        private final OfferingTable.Tile table;
        private int lastFuel = -1, lastEffect = -1, lastSecondary = -1, lastState = -1;
        /** Client values: fuel, effect, secondary, state (0 no statue, 1 dormant, 2 placed by a player). */
        public int fuel, effect, secondary, state;

        public Container(net.minecraft.entity.player.InventoryPlayer inv, OfferingTable.Tile table) {
            this.table = table;
            if (!inv.player.worldObj.isRemote) { // 0.134: tables from 0.131..0.133 may hold whole stacks
                for (int i = 0; i < 2; i++) {
                    ItemStack s = table.getStackInSlot(i);
                    if (s != null && s.stackSize > 1) {
                        ItemStack extra = s.splitStack(s.stackSize - 1);
                        if (!inv.addItemStackToInventory(extra)) inv.player.dropPlayerItemWithRandomChoice(extra, false); // addItemStackToInventory / dropPlayerItem
                        table.markDirty();
                    }
                }
            }
            this.addSlotToContainer(new Slot(table, 0, 44, 53) {
                @Override public boolean isItemValid(ItemStack s) { return isFuel(s); }
                @Override public int getSlotStackLimit() { return 1; } // getSlotStackLimit
            });
            this.addSlotToContainer(new Slot(table, 1, 134, 53) { // 0.133: only next to a statue with Blessing
                @Override public boolean isItemValid(ItemStack s) { return isOffering(s) && Container.this.blessing(); }
                @Override public int getSlotStackLimit() { return 1; }
            });
            for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) this.addSlotToContainer(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
            for (int c = 0; c < 9; c++) this.addSlotToContainer(new Slot(inv, c, 8 + c * 18, 142));
        }

        public OfferingTable.Tile table() { return this.table; }

        /** The statue behind the table has Blessing (server: from the statue; client: from the synced effects). */
        public boolean blessing() {
            World w = this.table.getWorldObj();
            if (w != null && !w.isRemote) {
                Tile st = this.table.statue();
                return st != null && st.has(BLESSING);
            }
            return this.state != 0 && (this.effect == BLESSING || this.secondary == BLESSING);
        }

        @Override
        public boolean canInteractWith(EntityPlayer p) { return this.table.isUseableByPlayer(p); }

        @Override
        public ItemStack transferStackInSlot(EntityPlayer p, int index) { // transferStackInSlot
            Slot slot = (Slot) this.inventorySlots.get(index);
            if (slot == null || !slot.getHasStack()) return null;
            ItemStack s = slot.getStack();
            ItemStack copy = s.copy();
            if (index < 2) {
                if (!this.mergeItemStack(s, 2, 38, true)) return null;
            } else if (isFuel(s) || (isOffering(s) && this.blessing())) { // 0.134: one item into an empty slot
                int target = isFuel(s) ? 0 : 1;
                Slot to = (Slot) this.inventorySlots.get(target);
                if (to.getHasStack()) return null;
                to.putStack(s.splitStack(1)); // putStack(splitStack(1))
            } else {
                return null;
            }
            if (s.stackSize == 0) slot.putStack(null); else slot.onSlotChanged();
            return copy;
        }

        private void send(net.minecraft.inventory.ICrafting c, int id, int v) {
            c.sendProgressBarUpdate(this, id * 2, v & 0x7FFF);
            c.sendProgressBarUpdate(this, id * 2 + 1, (v >> 15) & 0x7FFF);
        }

        @Override
        public void detectAndSendChanges() { // detectAndSendChanges
            super.detectAndSendChanges();
            Tile st = this.table.statue();
            int f = st == null ? 0 : st.fuel, e = st == null ? 0 : st.effect, sec = st == null ? 0 : st.secondary;
            int state = st == null ? 0 : !dimensionAllowed(this.table.getWorldObj()) ? 3 : st.active ? 2 : 1;
            for (Object o : this.crafters) {
                net.minecraft.inventory.ICrafting c = (net.minecraft.inventory.ICrafting) o;
                if (this.lastFuel != f) this.send(c, 0, f);
                if (this.lastEffect != e) this.send(c, 1, e);
                if (this.lastSecondary != sec) this.send(c, 2, sec);
                if (this.lastState != state) this.send(c, 3, state);
            }
            this.lastFuel = f;
            this.lastEffect = e;
            this.lastSecondary = sec;
            this.lastState = state;
        }

        private final int[] bars = new int[8];

        @Override
        @SideOnly(Side.CLIENT)
        public void updateProgressBar(int id, int v) { // updateProgressBar
            if (id < 0 || id >= this.bars.length) return;
            this.bars[id] = v;
            int value = this.bars[id & ~1] | (this.bars[id | 1] << 15);
            switch (id >> 1) {
                case 0: this.fuel = value; break;
                case 1: this.effect = value; break;
                case 2: this.secondary = value; break;
                case 3: this.state = value; break;
                default: break;
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------

    /** 1.12 EntityFalseXPOrb: an experience orb only one player can pick up; a negative one takes experience. */
    public static class FalseXPOrb extends EntityXPOrb implements IEntityAdditionalSpawnData {
        private UUID player;

        public FalseXPOrb(World w) { super(w); }

        public FalseXPOrb(World w, double x, double y, double z, int xp, UUID player) {
            super(w, x, y, z, xp);
            this.player = player;
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound n) {
            super.writeEntityToNBT(n);
            if (this.player != null) {
                n.setLong("PlayerUuidMost", this.player.getMostSignificantBits());
                n.setLong("PlayerUuidLeast", this.player.getLeastSignificantBits());
            }
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound n) {
            super.readEntityFromNBT(n);
            if (n.hasKey("PlayerUuidMost")) this.player = new UUID(n.getLong("PlayerUuidMost"), n.getLong("PlayerUuidLeast"));
        }

        @Override
        public void onCollideWithPlayer(EntityPlayer p) { // onCollideWithPlayer
            if (this.player != null && !this.player.equals(p.getUniqueID())) return;
            if (this.xpValue < 0) { // xpValue
                if (!this.worldObj.isRemote && this.field_70532_c == 0 && p.xpCooldown == 0) { // delayBeforeCanPickup, xpCooldown
                    p.xpCooldown = 2;
                    p.onItemPickup(this, 1); // onItemPickup
                    this.xpValue = Math.min(this.xpValue + removeXp(p, -this.xpValue), 0);
                    this.worldObj.playSoundAtEntity(p, "random.orb", 0.1F, 0.25F * ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.7F + 1.8F));
                    if (this.xpValue >= 0) this.setDead();
                }
            } else {
                super.onCollideWithPlayer(p);
            }
        }

        @Override
        public void writeSpawnData(ByteBuf b) { b.writeInt(Math.abs(this.xpValue)); }

        @Override
        public void readSpawnData(ByteBuf b) { this.xpValue = b.readInt(); }
    }

    /** 1.12 EntityResurrection: brings a dead mob back from its NBT after a delay, with smoke before it returns. */
    public static class Resurrection extends Entity {
        private NBTTagCompound entityNbt;
        private int timer, resurrectionTime;
        private Entity follow;

        public Resurrection(World w) {
            super(w);
            this.setSize(0.1F, 0.1F);
            this.noClip = true; // noClip
        }

        public Resurrection(World w, NBTTagCompound nbt, Entity follow, int time) {
            this(w);
            this.entityNbt = nbt;
            this.follow = follow;
            this.resurrectionTime = time;
        }

        @Override protected void entityInit() { this.dataWatcher.addObject(16, (byte) 0); } // entityInit: respawning flag

        @Override
        protected void readEntityFromNBT(NBTTagCompound n) {
            this.timer = n.getInteger("respawnTimer");
            this.entityNbt = n.getCompoundTag("entityNbt");
            this.resurrectionTime = n.getInteger("resurrectionTime");
        }

        @Override
        protected void writeEntityToNBT(NBTTagCompound n) {
            n.setInteger("respawnTimer", this.timer);
            if (this.entityNbt != null) n.setTag("entityNbt", this.entityNbt);
            n.setInteger("resurrectionTime", this.resurrectionTime);
        }

        @Override
        public void onUpdate() { // onUpdate
            super.onUpdate();
            if (!this.worldObj.isRemote) {
                if (this.follow != null && !this.follow.isDead) {
                    this.setLocationAndAngles(this.follow.posX, this.follow.posY, this.follow.posZ, this.rotationYaw, this.rotationPitch);
                } else {
                    this.follow = null;
                }
                if (this.timer++ > this.resurrectionTime - 20) {
                    this.dataWatcher.updateObject(16, (byte) 1);
                    if (this.timer > this.resurrectionTime) {
                        this.respawn();
                        this.setDead();
                    }
                }
            } else if (this.dataWatcher.getWatchableObjectByte(16) != 0) {
                for (int i = 0; i < 3; i++) {
                    this.worldObj.spawnParticle("largesmoke", this.posX + (this.rand.nextFloat() - 0.5F) * 2,
                            this.posY + 1 + (this.rand.nextFloat() - 0.5F) * 2, this.posZ + (this.rand.nextFloat() - 0.5F) * 2,
                            (this.rand.nextFloat() - 0.5F) * 0.1F, (this.rand.nextFloat() - 0.5F) * 0.1F, (this.rand.nextFloat() - 0.5F) * 0.1F);
                }
            }
        }

        private void respawn() {
            if (this.entityNbt == null) return;
            this.entityNbt.setShort("DeathTime", (short) 0);
            this.entityNbt.setShort("HurtTime", (short) 0);
            Entity e = EntityList.createEntityFromNBT(this.entityNbt, this.worldObj); // createEntityFromNBT
            if (e == null) return;
            UUID id = e.getUniqueID();
            for (Object o : this.worldObj.loadedEntityList) { // loadedEntityList
                if (((Entity) o).getUniqueID().equals(id) && !((Entity) o).isDead) return;
            }
            if (e instanceof net.minecraft.entity.boss.IBossDisplayData) return;
            if (e instanceof EntityLivingBase) {
                EntityLivingBase l = (EntityLivingBase) e;
                l.setHealth(Math.max(l.getHealth(), l.getMaxHealth() * 0.5F)); // setHealth
            }
            e.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
            e.motionX = e.motionY = e.motionZ = 0;
            this.worldObj.spawnEntityInWorld(e);
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Simulacrum of resurrection: %s rose at %.0f %.0f %.0f", EntityList.getEntityString(e),
                    this.posX, this.posY, this.posZ);
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":resurrection", 1.0F, 1.0F);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------

    public static class Events {
        /** Mobs that will be resurrected: they drop nothing (1.12 setDropItemsWhenDead(false)). */
        private final Set<Entity> noDrops = Collections.newSetFromMap(new WeakHashMap<Entity, Boolean>());

        @SubscribeEvent
        public void onBreakSpeed(PlayerEvent.BreakSpeed event) { // WEAKNESS
            Tile t = closest(event.entityPlayer.worldObj, event.x + 0.5D, event.y + 0.5D, event.z + 0.5D, 16.0D, WEAKNESS);
            if (t == null) return;
            double dx = t.xCoord - event.x, dy = t.yCoord - event.y, dz = t.zCoord - event.z;
            double dst = dx * dx + dy * dy + dz * dz;
            event.newSpeed *= (float) (0.075D + 0.925D * dst / 256.0D);
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onDeath(LivingDeathEvent event) {
            EntityLivingBase e = event.entityLiving;
            World w = e.worldObj;
            if (w.isRemote || event.isCanceled()) return;
            if (event.source.getEntity() instanceof EntityPlayerMP && !(e instanceof EntityPlayer)) { // IMITATION: last kill
                String name = EntityList.getEntityString(e);
                if (name != null) {
                    EntityPlayerMP killer = (EntityPlayerMP) event.source.getEntity();
                    persisted(killer).setString("wodblbackport:lastKilled", name);
                    wod.blbackport.network.BLBNetwork.channel.sendTo(new wod.blbackport.network.BLBNetwork.LastKilled(name), killer);
                }
            }
            if (!(e instanceof EntityPlayer)) {
                if (w.rand.nextInt(4) == 0 && !e.getClass().getName().contains("VengeanceSpirit")
                        && !(e instanceof net.minecraft.entity.boss.IBossDisplayData)
                        && closest(w, e.posX, e.posY, e.posZ, 16.0D, RESURRECTION) != null) {
                    NBTTagCompound nbt = new NBTTagCompound();
                    if (e.writeToNBTOptional(nbt)) { // writeToNBTOptional
                        this.noDrops.add(e);
                        Resurrection r = new Resurrection(w, nbt, e, 60 + w.rand.nextInt(60));
                        r.setLocationAndAngles(e.posX, e.posY, e.posZ, e.rotationYaw, e.rotationPitch);
                        w.spawnEntityInWorld(r);
                        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Simulacrum of resurrection: %s will rise at %.0f %.0f %.0f",
                                EntityList.getEntityString(e), e.posX, e.posY, e.posZ);
                    }
                }
                return;
            }
            EntityPlayer player = (EntityPlayer) e;
            NBTTagCompound b = persisted(player).getCompoundTag(BLESSING_TAG);
            if (!b.hasKey("dim") || b.getInteger("dim") != player.dimension) return;
            event.setCanceled(true);
            persisted(player).removeTag(BLESSING_TAG); // removeTag
            player.setHealth(player.getMaxHealth() * 0.5F);
            int dropped = player.experienceTotal / 3;
            player.experienceLevel = 0;
            player.experience = 0.0F;
            player.experienceTotal = 0;
            while (dropped > 0) {
                int xp = EntityXPOrb.getXPSplit(dropped); // getXPSplit
                dropped -= xp;
                EntityXPOrb orb = new EntityXPOrb(w, player.posX, player.posY, player.posZ, xp);
                orb.field_70532_c = 40;
                w.spawnEntityInWorld(orb);
            }
            int sx = b.getInteger("x"), sy = b.getInteger("y"), sz = b.getInteger("z");
            if (w.rand.nextBoolean()) {
                int[] spot = spawnPointNear(w, sx, sy, sz);
                if (spot != null) {
                    if (player.getDistanceSq(spot[0] + 0.5D, spot[1], spot[2] + 0.5D) > 24) thunder(w, player.posX, player.posY, player.posZ);
                    player.setPositionAndUpdate(spot[0] + 0.5D, spot[1], spot[2] + 0.5D); // setPositionAndUpdate
                    thunder(w, player.posX, player.posY, player.posZ);
                    player.addPotionEffect(new PotionEffect(Potion.blindness.id, 60, 1)); // blindness
                } else {
                    player.addChatComponentMessage(new ChatComponentTranslation("chat.wodblbackport.simulacrum.obstructed"));
                }
            } else {
                thunder(w, player.posX, player.posY, player.posZ);
            }
            cpw.mods.fml.common.FMLLog.info("%s", "[WoDBLBackport] " + player.getCommandSenderName() + " saved by the blessing of the simulacrum at " + sx + " " + sy + " " + sz);
        }

        @SubscribeEvent
        public void onDrops(LivingDropsEvent event) {
            if (this.noDrops.remove(event.entityLiving)) event.setCanceled(true);
        }

        @SubscribeEvent
        public void onClone(PlayerEvent.Clone event) { // keep the last kill for IMITATION after respawn (persisted tag already)
        }

        @SubscribeEvent
        public void onLogin(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
            if (!(event.player instanceof EntityPlayerMP)) return;
            String name = persisted(event.player).getString("wodblbackport:lastKilled");
            if (!name.isEmpty()) wod.blbackport.network.BLBNetwork.channel.sendTo(new wod.blbackport.network.BLBNetwork.LastKilled(name), (EntityPlayerMP) event.player);
        }
    }

    /** 1.12 PlayerRespawnHandler.getSpawnPointNearPos (range 8): a standable place near the statue. */
    static int[] spawnPointNear(World w, int x, int y, int z) {
        for (int r = 1; r <= 8; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                for (int dy = 4; dy >= -4; dy--) {
                    int px = x + dx, py = y + dy, pz = z + dz;
                    if (w.isSideSolid(px, py - 1, pz, ForgeDirection.UP) && w.isAirBlock(px, py, pz) && w.isAirBlock(px, py + 1, pz)
                            && !w.getBlock(px, py - 1, pz).getMaterial().isLiquid()) return new int[]{px, py, pz};
                }
            }
        }
        return null;
    }

    static void thunder(World w, double x, double y, double z) {
        w.playSoundEffect(x, y, z, "ambient.weather.thunder", 0.75F, 0.75F);
        w.playSoundEffect(x, y, z, "random.explode", 0.4F, 1.4F);
    }

    // ---------------------------------------------------------------------------------------------------------------------

    @SideOnly(Side.CLIENT)
    public static final class Client {
        private Client() {}

        /** The last mob the local player killed (BLBNetwork.LastKilled; 1.12 ILastKilledCapability). */
        public static String lastKilled;
        private static Method living, hurt, death;

        static void playImitation(Tile t) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            Entity viewer = mc.renderViewEntity; // renderViewEntity
            if (viewer == null || lastKilled == null) return;
            double dx = viewer.posX - t.xCoord, dy = viewer.posY - t.yCoord, dz = viewer.posZ - t.zCoord;
            if (dx * dx + dy * dy + dz * dz >= 16 * 16) return;
            Entity e = EntityList.createEntityByName(lastKilled, viewer.worldObj); // createEntityByName
            if (!(e instanceof EntityLiving)) return;
            try {
                if (living == null) {
                    living = method(EntityLiving.class, "func_70639_aQ", "getLivingSound");
                    hurt = method(EntityLivingBase.class, "func_70621_aR", "getHurtSound");
                    death = method(EntityLivingBase.class, "func_70673_aS", "getDeathSound");
                }
                int r = viewer.worldObj.rand.nextInt(20);
                String sound = (String) (r <= 15 ? living : r <= 18 ? hurt : death).invoke(e);
                if (sound != null) viewer.worldObj.playSound(t.xCoord + 0.5D, t.yCoord + 0.5D, t.zCoord + 0.5D, sound, 0.75F, 0.9F, false);
            } catch (Exception ex) {
                // no sound
            }
        }

        private static Method method(Class<?> c, String srg, String mcp) throws NoSuchMethodException {
            Method m;
            try { m = c.getDeclaredMethod(srg); } catch (NoSuchMethodException ex) { m = c.getDeclaredMethod(mcp); }
            m.setAccessible(true);
            return m;
        }

        static void blessingParticles(World w, float x, float y, float z) {
            float rot = w.getTotalWorldTime() * 0.025F, step = (float) Math.PI * 2 / 20;
            for (int i = 0; i < 20; i++) {
                float dx = (float) Math.cos(rot + step * i), dz = (float) Math.sin(rot + step * i);
                w.spawnParticle("witchMagic", x + dx * 0.5F, y, z + dz * 0.5F, dx * 0.05F, 0.2F, dz * 0.05F);
            }
        }
    }
}
