package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityRainFX;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.particle.RainFX;

/**
 * 0.142, client, Betweenlands only: the look and sound of the 1.12 Heavy Rain (1.7.10 draws and plays vanilla rain).
 * Look (Betweenlands Rain 1.12):
 * - the weather renderer of the Betweenlands provider is BLRainRenderer (1.12 WorldProviderBetweenlands.getWeatherRenderer);
 * - 1.12 EventHeavyRain.updateWeather: every tick up to 50 x strength^2 drops near the camera (half in fast graphics, particle
 *   setting as vanilla) land on the surface 10 blocks around: 4..9 BL rain splashes and one water ripple of a random size,
 *   in the water colour of the biome;
 * - the vanilla rain splashes (EntityRainFX that EntityRenderer.addRainParticles adds; 1.12 cancels them with its
 *   AddRainParticlesEvent) are taken out of the particle lists at the end of the tick, before they are drawn.
 * Sound (Betweenlands Rain Sounds 1.12), 1.12 AmbienceSoundPlayHandler: the vanilla rain sounds (ambient.weather.rain, still
 * played at the drops by addRainParticles) are not played; their positions are collected (40 ticks each), and every 30..49
 * ticks a BL rain sound plays by the distance to the nearest drop (strong, medium, weak, dripping; rain on a roof counts as
 * farther): short ones at the latest drops and one background sound without attenuation at their weighted average. Riding a
 * Draeton in the rain: the 1.12 mount rain loop (rain_mount), louder the higher above the ground.
 */
@SideOnly(Side.CLIENT)
public class BLRain {

    public static boolean look = true, sounds = true;

    public static void loadConfig(Configuration config) {
        look = config.getBoolean("Betweenlands Rain 1.12", "client", true,
                "Heavy Rain in the Betweenlands drawn as in 1.12: its rain texture in the water colour of the biome, its splashes and ripples on the surface.");
        sounds = config.getBoolean("Betweenlands Rain Sounds 1.12", "client", true,
                "Heavy Rain in the Betweenlands sounds as in 1.12: rain sounds by the distance to the rain, the rain on a Draeton.");
    }

    private static final class RainPosition {
        static final int MAX_TIMER = 40;
        final float x, y, z;
        final boolean above;
        int timer = MAX_TIMER;

        RainPosition(float x, float y, float z, boolean above) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.above = above;
        }

        float length() { return MathHelper.sqrt_float(this.x * this.x + this.y * this.y + this.z * this.z); }
    }

    private final Random rand = new Random();
    private final List<RainPosition> rainPositions = new ArrayList<RainPosition>();
    static float relRainX, relRainY, relRainZ, rainAbove, rainVolume;
    private int rainSoundTimer = 30;
    private MountSound mountSound;
    private static Field fxLayers;
    private static boolean removeFailed;

    private static boolean inBL(WorldClient w) {
        return w != null && w.provider instanceof WorldProviderBetweenlands;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient w = mc.theWorld;
        if (!inBL(w)) return;
        if (event.phase == TickEvent.Phase.START) {
            if (look && w.provider.getWeatherRenderer() != BLRainRenderer.INSTANCE) w.provider.setWeatherRenderer(BLRainRenderer.INSTANCE);
            if (!look && w.provider.getWeatherRenderer() == BLRainRenderer.INSTANCE) w.provider.setWeatherRenderer(null);
            if (mc.isGamePaused()) return; // isGamePaused
            BLRainRenderer.INSTANCE.renderUpdateTicks++;
            if (sounds && mc.thePlayer != null) this.updateSounds(mc, mc.thePlayer);
            return;
        }
        if (mc.isGamePaused() || mc.renderViewEntity == null) return;
        if (look) {
            if (!removeFailed) this.removeVanillaSplashes(mc.effectRenderer);
            this.spawnParticles(mc, w);
        }
    }

    // ---------------------------------------------------------------- look

    private void spawnParticles(Minecraft mc, WorldClient world) {
        float strength = world.getRainStrength(1.0F); // getRainStrength
        if (!mc.gameSettings.fancyGraphics) strength /= 2.0F; // fancyGraphics
        if (strength <= 0.001F) return;
        EntityLivingBase view = mc.renderViewEntity;
        int cx = MathHelper.floor_double(view.posX), cy = MathHelper.floor_double(view.posY), cz = MathHelper.floor_double(view.posZ);
        int num = (int) (50.0F * strength * strength);
        if (mc.gameSettings.particleSetting == 1) num >>= 1; // particleSetting
        else if (mc.gameSettings.particleSetting == 2) num = 0;
        for (int l = 0; l < num; ++l) {
            int x = cx + this.rand.nextInt(10) - this.rand.nextInt(10), z = cz + this.rand.nextInt(10) - this.rand.nextInt(10);
            int y = world.getPrecipitationHeight(x, z); // getPrecipitationHeight
            if (y > cy + 10 || y < cy - 10) continue;
            BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
            if (biome == null || !biome.canSpawnLightningBolt() || biome.getFloatTemperature(x, y, z) < 0.15F) continue; // canSpawnLightningBolt (rain), getFloatTemperature
            Block below = world.getBlock(x, y - 1, z);
            if (below.getMaterial() == Material.air || below.getMaterial() == Material.lava) continue; // air, lava
            below.setBlockBoundsBasedOnState(world, x, y - 1, z); // setBlockBoundsBasedOnState
            float rangeX = (float) (below.getBlockBoundsMaxX() - below.getBlockBoundsMinX()), rangeZ = (float) (below.getBlockBoundsMaxZ() - below.getBlockBoundsMinZ());
            float size = 0.025F + this.rand.nextFloat() * 0.4F;
            if (size * 2 >= rangeX || size * 2 >= rangeZ) continue;
            double rx = this.rand.nextDouble() * (rangeX - size * 2) + size + below.getBlockBoundsMinX();
            double rz = this.rand.nextDouble() * (rangeZ - size * 2) + size + below.getBlockBoundsMinZ();
            double py = y - 1 + 0.1F + below.getBlockBoundsMaxY(); // maxY
            int water = biome.getWaterColorMultiplier();
            float r = (water >> 16 & 255) / 255.0F, g = (water >> 8 & 255) / 255.0F, b = (water & 255) / 255.0F;
            int n = 4 + this.rand.nextInt(6);
            for (int i = 0; i < n; i++) {
                mc.effectRenderer.addEffect(new RainFX.Splash(world, x + rx, py, z + rz, r, g, Math.min(1.0F, b + 0.075F))); // addEffect
            }
            mc.effectRenderer.addEffect(new RainFX.Ripple(world, x + rx, py, z + rz, size * 10.0F,
                    Math.min(1.0F, r * 1.15F), Math.min(1.0F, g * 1.15F), Math.min(1.0F, b * 1.15F)));
        }
    }

    private void removeVanillaSplashes(EffectRenderer er) {
        try {
            if (fxLayers == null) {
                fxLayers = EffectRenderer.class.getDeclaredField("field_78876_b");
                fxLayers.setAccessible(true);
            }
            for (Object layer : (List<?>[]) fxLayers.get(er)) {
                for (Iterator<?> it = ((List<?>) layer).iterator(); it.hasNext(); ) {
                    if (it.next().getClass() == EntityRainFX.class) it.remove();
                }
            }
        } catch (Exception e) {
            cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Vanilla rain splashes not removed: %s", e);
            removeFailed = true;
        }
    }

    // ---------------------------------------------------------------- sound

    @SubscribeEvent
    public void onPlaySound(PlaySoundEvent17 event) {
        if (!sounds || event.sound == null || !"ambient.weather.rain".equals(event.name)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!inBL(mc.theWorld) || mc.renderViewEntity == null) return;
        EntityLivingBase view = mc.renderViewEntity;
        if (this.rainPositions.size() < 100) {
            this.rainPositions.add(new RainPosition(event.sound.getXPosF() - (float) view.posX, event.sound.getYPosF() - (float) view.posY,
                    event.sound.getZPosF() - (float) view.posZ, event.sound.getPitch() < 0.75F)); // getXPosF.., getPitch (vanilla: 0.5 above)
        }
        event.result = null;
    }

    private static String soundForDistance(float distance, float rainAbove) {
        float value = distance + rainAbove * 2.0F;
        if (value >= 3.0F) return "rain.dripping";
        if (value >= 2.0F) return "rain.weak";
        if (value >= 1.0F) return "rain.medium";
        return "rain.strong";
    }

    private void updateSounds(Minecraft mc, EntityPlayer player) {
        if (!this.rainPositions.isEmpty()) {
            float rx = 0, ry = 0, rz = 0, above = 0, rd = Float.MAX_VALUE, total = 0;
            boolean play = false;
            if (this.rainSoundTimer-- < 0) {
                this.rainSoundTimer = 30 + this.rand.nextInt(20);
                play = true;
            }
            for (Iterator<RainPosition> it = this.rainPositions.iterator(); it.hasNext(); ) {
                RainPosition p = it.next();
                float weight = (p.timer + 1) / (float) (RainPosition.MAX_TIMER + 1);
                total += weight;
                rx += p.x * weight;
                ry += p.y * weight;
                rz += p.z * weight;
                above += (p.above ? 1 : 0) * weight;
                rd = Math.min(rd, MathHelper.sqrt_float(p.length()));
                if (play && p.timer > RainPosition.MAX_TIMER - 12) {
                    mc.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(WoDBetweenlandsBackport.MODID, soundForDistance(p.length() - 3.0F, p.above ? 1 : 0)),
                            p.above ? 0.05F : 0.1F, p.above ? 0.5F : 0.9F, p.x + (float) player.posX, p.y + (float) player.posY, p.z + (float) player.posZ)); // getSoundHandler, playSound
                }
                if (--p.timer < 0) it.remove();
            }
            rx /= total;
            ry /= total;
            rz /= total;
            above /= total;
            float blend = 0.25F;
            relRainX = (1 - blend) * relRainX + blend * rx;
            relRainY = (1 - blend) * relRainY + blend * ry;
            relRainZ = (1 - blend) * relRainZ + blend * rz;
            rainAbove = (1 - blend) * rainAbove + blend * above;
            rainVolume = (1 - blend) * rainVolume + blend * Math.max(0.0F, Math.min(1.0F, 1.0F / (rd - 0.5F)));
            if (play) mc.getSoundHandler().playSound(new Background(soundForDistance(rd, rainAbove * 2.0F)));
        }
        // the rain on a Draeton (1.12 MountRainAmbienceType: Volarkite or Draeton; there is no Volarkite here)
        if (this.mountSound == null || this.mountSound.isDonePlaying()) { // isDonePlaying
            this.mountSound = null;
            if (mountRain(player) > 0.01F) {
                this.mountSound = new MountSound(player);
                mc.getSoundHandler().playSound(this.mountSound);
            }
        }
    }

    static float mountRain(EntityPlayer player) {
        if (!(player.ridingEntity instanceof wod.blbackport.entity.draeton.EntityDraeton)) return 0.0F;
        int x = MathHelper.floor_double(player.posX), y = MathHelper.floor_double(player.posY), z = MathHelper.floor_double(player.posZ);
        if (!player.worldObj.canLightningStrikeAt(x, y + 2, z)) return 0.0F; // canLightningStrikeAt = isRainingAt
        float distance = (float) (player.posY - player.worldObj.getHeightValue(x, z)); // getHeightValue
        if (distance > -1) return Math.max(0.0F, Math.min(1.0F, (distance + 1) / 3.0F + 0.3F));
        return 0.0F;
    }

    /** 1.12 RainBackgroundSound: no attenuation, follows the weighted average of the latest drops. */
    static final class Background extends MovingSound {
        Background(String sound) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, sound));
            this.field_147666_i = net.minecraft.client.audio.ISound.AttenuationType.NONE;
            this.update();
        }

        @Override
        public void update() { // update
            EntityLivingBase view = Minecraft.getMinecraft().renderViewEntity;
            if (view == null) return;
            this.xPosF = relRainX + (float) view.posX;
            this.yPosF = relRainY + (float) view.posY;
            this.zPosF = relRainZ + (float) view.posZ;
            this.field_147663_c = 1.0F - rainAbove * 0.5F; // pitch
            this.volume = (0.5F - rainAbove * 0.4F) * rainVolume; // volume
        }
    }

    /** 1.12 MountRainAmbienceType: loop, volume = air rain strength x 0.5, fades in and out over 10 ticks. */
    static final class MountSound extends MovingSound {
        private final EntityPlayer player;

        MountSound(EntityPlayer player) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, "rain.mount"));
            this.player = player;
            this.repeat = true; // repeat
            this.field_147665_h = 0;
            this.volume = 0.01F;
            this.field_147666_i = net.minecraft.client.audio.ISound.AttenuationType.NONE;
            this.update();
        }

        @Override
        public void update() {
            this.xPosF = (float) this.player.posX;
            this.yPosF = (float) this.player.posY;
            this.zPosF = (float) this.player.posZ;
            float target = this.player.isDead ? 0.0F : mountRain(this.player) * 0.5F;
            if (this.volume < target) this.volume = Math.min(target, this.volume + 0.05F);
            else if (this.volume > target) this.volume = Math.max(0.0F, this.volume - 0.05F);
            if (target <= 0.0F && this.volume <= 0.0F) this.donePlaying = true; // donePlaying
        }
    }
}
