package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumDifficulty;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.spirit.EntitySpiritTreeFaceLarge;

/**
 * Fight music of the Spirit Tree (0.44, author's request; 3.9.6 has no music for this boss): the 3.9.6 track
 * "Ghostfaces" (music/ghostfaces) loops while a living large spirit tree face is within 32 blocks of the player
 * (not in peaceful), and fades out over 32..40 blocks or when the face dies.
 */
@SideOnly(Side.CLIENT)
public final class SpiritTreeMusic {

    private static final double START = 32.0D, STOP = 40.0D;
    private Track playing;
    private final Class<? extends net.minecraft.entity.EntityLivingBase> type;
    private final String sound;

    public SpiritTreeMusic() {
        this(EntitySpiritTreeFaceLarge.class, "spiritTree.fightMusic");
    }

    /** The same music logic for another boss (0.81: Barrishee, sound barrishee.theme). */
    public SpiritTreeMusic(Class<? extends net.minecraft.entity.EntityLivingBase> type, String sound) {
        this.type = type;
        this.sound = sound;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            this.playing = null;
            return;
        }
        if (mc.theWorld.getTotalWorldTime() % 10L != 0L) return;
        if (this.playing != null && !this.playing.isDonePlaying() && mc.getSoundHandler().isSoundPlaying(this.playing)) return;
        if (this.playing != null) this.playing.stop();
        this.playing = null;
        if (mc.theWorld.difficultySetting == EnumDifficulty.PEACEFUL) return;
        net.minecraft.entity.EntityLivingBase best = null;
        double bestDist = START * START;
        for (Object o : mc.theWorld.loadedEntityList) {
            if (!this.type.isInstance(o)) continue;
            net.minecraft.entity.EntityLivingBase f = (net.minecraft.entity.EntityLivingBase) o;
            if (f.isDead || f.getHealth() <= 0) continue;
            double d = f.getDistanceSqToEntity(mc.thePlayer);
            if (d < bestDist) {
                bestDist = d;
                best = f;
            }
        }
        if (best != null) {
            this.playing = new Track(best, this.sound);
            mc.getSoundHandler().playSound(this.playing);
        }
    }

    private static final class Track extends MovingSound {
        private final net.minecraft.entity.EntityLivingBase face;
        private float fade = 0;

        Track(net.minecraft.entity.EntityLivingBase face, String sound) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, sound));
            this.face = face;
            this.repeat = true; // repeat
            this.field_147665_h = 0;
            this.field_147666_i = net.minecraft.client.audio.ISound.AttenuationType.NONE;
            this.volume = 0.0001F;
        }

        void stop() {
            this.donePlaying = true;
        }

        @Override
        public void update() {
            Minecraft mc = Minecraft.getMinecraft();
            boolean alive = !this.face.isDead && this.face.getHealth() > 0 && mc.thePlayer != null && this.face.worldObj == mc.theWorld;
            double dist = alive ? mc.thePlayer.getDistanceToEntity(this.face) : STOP + 1;
            float target = dist <= START ? 1.0F : dist >= STOP ? 0.0F : (float) ((STOP - dist) / (STOP - START));
            this.fade += (target - this.fade) * 0.05F;
            if (!alive && this.fade < 0.02F || dist > STOP && this.fade < 0.02F) {
                this.donePlaying = true; // donePlaying
                return;
            }
            if (mc.thePlayer != null) {
                this.xPosF = (float) mc.thePlayer.posX;
                this.yPosF = (float) mc.thePlayer.posY;
                this.zPosF = (float) mc.thePlayer.posZ;
            }
            this.volume = Math.max(0.0001F, this.fade);
        }
    }
}
