package wod.blbackport.world;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.events.EnvironmentEvent;
import thebetweenlands.world.events.EnvironmentEventRegistry;
import thebetweenlands.world.events.TimedEnvironmentEvent;
import wod.blbackport.block.Simulacrum;
import wod.blbackport.entity.EntityBLLightningBolt;

/**
 * 0.143: the 1.12 Thunderstorm (EventThunderstorm), a new Betweenlands event (BL 1.7.10 has none), added to the event
 * registry of BL by MixinBLThunderstormRegistry, so BL saves it (environmentEvent:thunderstorm), syncs it and /blevent knows it.
 * - Only during Heavy Rain: its off timer (5000..8999 ticks) counts down only while Heavy Rain is on (1.12 canActivate),
 *   it lasts 4000..7999 ticks and ends with the rain.
 * - The world is thundering (thunderingStrength 1 on both sides, as 1.12 WorldProviderBetweenlands.updateWeather): darker sky.
 * - In every chunk around the players (view distance), with chance 1/2500 a tick where the provider allows lightning, a
 *   lightning bolt of BL (EntityBLLightningBolt). Target: the nearest working simulacrum of Attraction within 64 blocks (on
 *   top of it); else the nearest player flying above y 130, more than 8 blocks above the ground, within 50 blocks
 *   (where he will be in 60 ticks at his speed, ±2, delay 50 ticks); else a living thing under the open sky within 3
 *   blocks of the rain column; else the rain height. It strikes only above y 150 or with chance 1/8, where it rains.
 *   Heights are the 1.12 ones: the 1.7.10 world is the same height, so they are kept (setting: Thunderstorm Height Shift).
 */
public class EventThunderstorm extends TimedEnvironmentEvent {

    public static final String NAME = "thunderstorm";
    public static boolean enabled = true;
    /** 1.12 heights (130 flying, 150 always strikes) are shifted by this (the 1.7.10 Betweenlands surface is 40 lower). */
    public static int heightShift = -40;

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Thunderstorms", "general", true,
                "The 1.12 Thunderstorm event of the Betweenlands: during Heavy Rain, Betweenlands lightning (aimed at Simulacra of Attraction and at flying players).");
        heightShift = config.getInt("Thunderstorm Height Shift", "general", -40, -128, 128,
                "1.12 heights of the Thunderstorm (players above y 130 count as flying, lightning above y 150 always strikes) are shifted by this; the 1.7.10 Betweenlands surface is 40 lower.");
    }

    private int lcg = new Random().nextInt();

    public EventThunderstorm(EnvironmentEventRegistry registry) {
        super(registry);
    }

    @Override
    public String getEventName() { return NAME; }

    @Override
    public int getOffTime(Random rnd) { return 5000 + rnd.nextInt(4000); }

    @Override
    public int getOnTime(Random rnd) { return 4000 + rnd.nextInt(4000); }

    @Override
    public void loadEventData() {
        super.loadEventData();
        if (!this.getData().hasKey("time")) this.setDefaults(); // hasKey: a world from before 0.143 starts with a full off timer
    }

    private boolean rain() {
        EnvironmentEvent e = this.getRegistry().forName("heavyRain");
        return e != null && e.isActive();
    }

    @Override
    public void setActive(boolean active, boolean markDirty) {
        if (!active || (enabled && this.rain())) super.setActive(active, markDirty);
    }

    @Override
    public void update(World world) {
        if (!world.isRemote) {
            if (this.isActive() && (!this.rain() || !enabled)) this.setActive(false, true);
            if (this.isActive() || (enabled && this.rain())) super.update(world); // 1.12: the timer runs only while it can start
        }
        boolean on = this.isActive() && world.provider instanceof WorldProviderBetweenlands;
        world.prevThunderingStrength = world.thunderingStrength = on ? 1.0F : 0.0F; // prevThunderingStrength, thunderingStrength
        if (on && !world.isRemote && world instanceof WorldServer) this.strikes((WorldServer) world);
    }

    private void strikes(WorldServer w) {
        Set<ChunkCoordIntPair> chunks = new HashSet<ChunkCoordIntPair>();
        int view = w.func_73046_m().getConfigurationManager().getViewDistance(); // getConfigurationManager().getViewDistance()
        for (Object o : w.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            int cx = MathHelper.floor_double(p.posX / 16.0D), cz = MathHelper.floor_double(p.posZ / 16.0D);
            for (int x = -view; x <= view; x++) for (int z = -view; z <= view; z++) chunks.add(new ChunkCoordIntPair(cx + x, cz + z));
        }
        for (ChunkCoordIntPair c : chunks) {
            if (w.rand.nextInt(2500) != 0 || !w.getChunkProvider().chunkExists(c.chunkXPos, c.chunkZPos)) continue; // chunkExists
            Chunk chunk = w.getChunkFromChunkCoords(c.chunkXPos, c.chunkZPos);
            if (!w.provider.canDoLightning(chunk)) continue;
            this.lcg = this.lcg * 3 + 1013904223;
            int l = this.lcg >> 2;
            int sx = c.chunkXPos * 16 + (l & 15), sz = c.chunkZPos * 16 + (l >> 8 & 15);
            int[] pos;
            boolean flying = false;
            Simulacrum.Tile s = Simulacrum.closest(w, sx + 0.5D, w.getHeightValue(sx, sz), sz + 0.5D, 64.0D, Simulacrum.ATTRACTION);
            if (s != null) {
                pos = new int[]{s.xCoord, s.yCoord + 1, s.zCoord};
            } else {
                pos = flyingPlayer(w, sx, sz);
                if (pos == null) pos = nearbyEntity(w, sx, sz);
                else flying = true;
            }
            if ((pos[1] > 150 + heightShift || w.rand.nextInt(8) == 0) && w.canLightningStrikeAt(pos[0], pos[1], pos[2])) { // canLightningStrikeAt (isRainingAt)
                w.spawnEntityInWorld(new EntityBLLightningBolt(w, pos[0] + 0.5D, pos[1], pos[2] + 0.5D, flying ? 50 : 400, flying, false));
                cpw.mods.fml.common.FMLLog.fine("[WoDBLBackport] Thunderstorm lightning at %d %d %d (%s)", pos[0], pos[1], pos[2],
                        s != null ? "simulacrum of attraction" : flying ? "flying player" : "ground");
            }
        }
    }

    private static int[] flyingPlayer(WorldServer w, int x, int z) {
        EntityPlayer closest = null;
        double best = Double.MAX_VALUE;
        for (Object o : w.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            int px = MathHelper.floor_double(p.posX), pz = MathHelper.floor_double(p.posZ);
            if (p.posY > 130 + heightShift && (!p.onGround || p.ridingEntity != null) && p.posY - w.getHeightValue(px, pz) > 8) { // onGround, ridingEntity, getHeightValue
                double d = (x - p.posX) * (x - p.posX) + (z - p.posZ) * (z - p.posZ);
                if (d < best) {
                    best = d;
                    closest = p;
                }
            }
        }
        if (closest == null || best >= 50 * 50) return null;
        Entity m = closest.ridingEntity != null ? closest.ridingEntity : closest;
        Random r = w.rand;
        return new int[]{MathHelper.floor_double(closest.posX + m.motionX * 60) + r.nextInt(5) - 2,
                MathHelper.floor_double(closest.posY + m.motionY * 60) + r.nextInt(5) - 2,
                MathHelper.floor_double(closest.posZ + m.motionZ * 60) + r.nextInt(5) - 2};
    }

    private static int[] nearbyEntity(WorldServer w, int x, int z) {
        int y = w.getPrecipitationHeight(x, z); // getPrecipitationHeight
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, w.getHeight(), z + 1).expand(3.0D, 3.0D, 3.0D); // getHeight
        List<?> list = w.getEntitiesWithinAABB(EntityLivingBase.class, box);
        for (int i = list.size() - 1; i >= 0; i--) {
            EntityLivingBase e = (EntityLivingBase) list.get(i);
            if (!e.isEntityAlive() || !w.canBlockSeeTheSky(MathHelper.floor_double(e.posX), MathHelper.floor_double(e.posY), MathHelper.floor_double(e.posZ))) // isEntityAlive, canBlockSeeTheSky
                list.remove(i);
        }
        if (!list.isEmpty()) {
            EntityLivingBase e = (EntityLivingBase) list.get(w.rand.nextInt(list.size()));
            return new int[]{MathHelper.floor_double(e.posX), MathHelper.floor_double(e.posY), MathHelper.floor_double(e.posZ)};
        }
        if (y == -1) y += 2;
        return new int[]{x, y, z};
    }
}
