package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 0.137 (author: the random ambient sounds of 1.12 in our Betweenlands). Client, Betweenlands only:
 * - cave noises (1.12 BetweenlandsWorldStorage.updateAmbientCaveSounds / playAmbientCaveSounds, sound ambient_cave_spook):
 *   every 3000..9999 ticks (2.5..8 min) a random point in the chunks around the player (radius 3, up to 6 chunks a try)
 *   that is air, dark (light at most 0..7) and without sky light, 2..16 blocks away, plays the sound there;
 * (0.141: the roar when the Blood Sky starts is removed: BL 1.7.10 EventBloodSky.setActive already plays bloodSkyRoar, it was twice.)
 */
@SideOnly(Side.CLIENT)
public class BLAmbientSounds {

    private final Set<ChunkCoordIntPair> checked = new HashSet<ChunkCoordIntPair>();
    private int ambienceTicks = -1;
    private int lcg = new Random().nextInt();
    private boolean bloodSky;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        World w = mc.theWorld;
        if (player == null || w == null || mc.isGamePaused() || !(w.provider instanceof thebetweenlands.world.WorldProviderBetweenlands)) { // isGamePaused
            this.bloodSky = false;
            return;
        }

        if (this.ambienceTicks < 0) this.ambienceTicks = w.rand.nextInt(7000);
        if (this.ambienceTicks > 0) {
            this.ambienceTicks--;
            return;
        }
        int cx = MathHelper.floor_double(player.posX / 16.0D), cz = MathHelper.floor_double(player.posZ / 16.0D);
        Set<ChunkCoordIntPair> close = new HashSet<ChunkCoordIntPair>();
        for (int ox = -3; ox <= 3; ox++) for (int oz = -3; oz <= 3; oz++) close.add(new ChunkCoordIntPair(cx + ox, cz + oz));
        this.checked.retainAll(close);
        if (this.checked.size() >= close.size()) this.checked.clear();
        int n = 0;
        for (ChunkCoordIntPair c : close) {
            if (this.checked.contains(c)) continue;
            if (this.tryPlay(w, player, c.chunkXPos * 16, c.chunkZPos * 16)) break;
            this.checked.add(c);
            if (++n >= 6) break;
        }
    }

    private boolean tryPlay(World w, EntityPlayer player, int x, int z) {
        if (!w.getChunkProvider().chunkExists(x >> 4, z >> 4)) return false; // chunkExists
        this.lcg = this.lcg * 3 + 1013904223;
        int rnd = this.lcg >> 2;
        int px = (rnd & 15) + x, pz = (rnd >> 8 & 15) + z, py = rnd >> 16 & 255;
        if (w.getBlock(px, py, pz).getMaterial() != Material.air) return false; // air
        if (w.getBlockLightValue(px, py, pz) > w.rand.nextInt(8) || w.getSavedLightValue(EnumSkyBlock.Sky, px, py, pz) > 0) return false; // light, sky light
        double d = player.getDistanceSq(px + 0.5D, py + 0.5D, pz + 0.5D);
        if (d <= 4.0D || d >= 256.0D) return false;
        w.playSound(px + 0.5D, py + 0.5D, pz + 0.5D, WoDBetweenlandsBackport.MODID + ":ambient.caveSpook", 0.85F, 0.8F + w.rand.nextFloat() * 0.2F, false);
        this.ambienceTicks = w.rand.nextInt(7000) + 3000;
        return true;
    }
}
