package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityGreebling;

/**
 * 1.12 greebling music (EntityMusic layers GREEBLING_1 and GREEBLING_2): one track per greebling type, bound to the
 * closest greebling of that type within 40 blocks, looping, without distance attenuation; volume 0.75 x (1 - distance
 * / 40). 1.12 also syncs the two tracks by OpenAL offset; here they start together when both types are found in the
 * same check (every 10 ticks), as a group of both types is.
 */
@SideOnly(Side.CLIENT)
public final class GreeblingMusic {

    private static final double RANGE = 40.0D;
    private final Track[] playing = new Track[2];

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) { // theWorld, thePlayer
            this.playing[0] = this.playing[1] = null;
            return;
        }
        if (mc.theWorld.getTotalWorldTime() % 10L != 0L) return;
        for (int type = 0; type < 2; type++) {
            Track t = this.playing[type];
            if (t != null && !t.isDonePlaying() && mc.getSoundHandler().isSoundPlaying(t)) continue; // isDonePlaying, getSoundHandler, isSoundPlaying
            if (t != null) t.stop();
            this.playing[type] = null;
            EntityGreebling best = null;
            double bestDist = RANGE * RANGE;
            for (Object o : mc.theWorld.loadedEntityList) { // loadedEntityList
                if (!(o instanceof EntityGreebling)) continue;
                EntityGreebling g = (EntityGreebling) o;
                if (g.getType() != type || g.isDead || g.disappearTimer > 0) continue;
                double d = g.getDistanceSqToEntity(mc.thePlayer);
                if (d < bestDist) {
                    bestDist = d;
                    best = g;
                }
            }
            if (best != null) {
                Track n = new Track(best, type);
                this.playing[type] = n;
                mc.getSoundHandler().playSound(n); // playSound
            }
        }
    }

    private static final class Track extends MovingSound {
        private final EntityGreebling greebling;

        Track(EntityGreebling greebling, int type) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, type == 0 ? "greebling.music1" : "greebling.music2"));
            this.greebling = greebling;
            this.repeat = true; // repeat
            this.field_147665_h = 0;
            this.field_147666_i = net.minecraft.client.audio.ISound.AttenuationType.NONE; // the SRG jar has no InnerClasses entry for it
            this.volume = 0.0001F;
            this.updatePosition();
        }

        void stop() {
            this.donePlaying = true;
        }

        private void updatePosition() {
            Minecraft mc = Minecraft.getMinecraft();
            if (this.greebling.isDead || mc.thePlayer == null || this.greebling.worldObj != mc.theWorld) {
                this.donePlaying = true; // donePlaying
                return;
            }
            double dist = mc.thePlayer.getDistanceToEntity(this.greebling); // getDistanceToEntity
            if (dist > RANGE) {
                this.donePlaying = true;
                return;
            }
            this.xPosF = (float) this.greebling.posX;
            this.yPosF = (float) this.greebling.posY;
            this.zPosF = (float) this.greebling.posZ;
            float fade = this.greebling.disappearTimer > 0 ? Math.max(0.0F, 1.0F - this.greebling.disappearTimer / 8.0F) : 1.0F;
            this.volume = Math.max(0.0001F, (float) (0.75D * (1.0D - dist / RANGE)) * fade);
        }

        @Override
        public void update() { // update (ITickableSound)
            this.updatePosition();
        }
    }
}
