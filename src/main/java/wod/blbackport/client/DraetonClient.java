package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.particle.EntityFlameFX;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import wod.blbackport.entity.draeton.EntityDraeton;
import wod.blbackport.network.BLBNetwork;

/** Client side of the Draeton: burner flame and sounds (1.12 DraetonBurnerSound, DraetonLeakSound), leak sync, rider input. */
@SideOnly(Side.CLIENT)
public class DraetonClient {

    private boolean lastDescend;
    private int sendTicks;

    /** Network thread: the entity picks the list up on its next tick. */
    public static void setLeaks(int id, List<EntityDraeton.Leak> leaks) {
        World w = Minecraft.getMinecraft().theWorld;
        if (w == null) return;
        Entity e = w.getEntityByID(id);
        if (e instanceof EntityDraeton) ((EntityDraeton) e).pendingLeaks = leaks;
    }

    public static void setSync(int id, BLBNetwork.DraetonSync msg) {
        World w = Minecraft.getMinecraft().theWorld;
        if (w == null) return;
        Entity e = w.getEntityByID(id);
        if (e instanceof EntityDraeton) ((EntityDraeton) e).pendingSync.add(msg);
    }

    /** Rider: the sprint key is "descend" (sent when it changes and once a second). */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !(mc.thePlayer.ridingEntity instanceof EntityDraeton)) {
            this.lastDescend = false;
            return;
        }
        boolean d = mc.gameSettings.keyBindSprint.getIsKeyPressed(); // keyBindSprint.getIsKeyPressed
        mc.thePlayer.setSprinting(false); // setSprinting: the sprint key only means "descend" here (0.119)
        if (d != this.lastDescend || ++this.sendTicks >= 20) {
            this.sendTicks = 0;
            this.lastDescend = d;
            BLBNetwork.channel.sendToServer(new BLBNetwork.DraetonInput(mc.thePlayer.ridingEntity, d));
        }
    }

    /** 0.119: no sprint FOV zoom while riding (the sprint key is "descend"). */
    @SubscribeEvent
    public void onFov(net.minecraftforge.client.event.FOVUpdateEvent e) {
        if (e.entity.ridingEntity instanceof EntityDraeton) e.newfov = 1.0F;
    }

    public static void spawnFlame(EntityDraeton d) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new Flame(d)); // effectRenderer.addEffect
        if (d.ticksExisted % 2 == 0) Minecraft.getMinecraft().effectRenderer.addEffect(new Glow(d));
    }

    public static void playBurner(EntityDraeton d) {
        // 0.117: louder (author): full volume and a second copy of the loop on top (1.12: 0.6)
        Minecraft.getMinecraft().getSoundHandler().playSound(new Loop(d, "wodblbackport:draeton.burner", false)); // getSoundHandler().playSound
        Minecraft.getMinecraft().getSoundHandler().playSound(new Loop(d, "wodblbackport:draeton.burner", false));
    }

    public static void playLeak(EntityDraeton d) {
        Minecraft.getMinecraft().getSoundHandler().playSound(new Loop(d, "wodblbackport:draeton.leakLoop", true));
    }

    /** 1.12 ParticleDraetonBurnerFlame: a blue flame that rides along with the burner for 3 ticks. */
    static class Flame extends EntityFlameFX {
        private final EntityDraeton d;
        private double bx, by, bz;

        Flame(EntityDraeton d) {
            super(d.worldObj, 0, 0, 0, 0, 0.1D, 0);
            this.d = d;
            double[] b = this.burner();
            this.bx = b[0]; this.by = b[1]; this.bz = b[2];
            this.setPosition(b[0], b[1], b[2]);
            this.prevPosX = b[0]; this.prevPosY = b[1]; this.prevPosZ = b[2];
            this.motionX = 0; this.motionY = 0.1D; this.motionZ = 0;
            this.particleMaxAge = 3; // particleMaxAge
            this.setRBGColorF(0.0F, 0.8F, 1.0F); // setRBGColorF
            this.setAlphaF(0.8F); // setAlphaF
        }

        private double[] burner() {
            double[] b = this.d.getBalloonPos(1);
            double[] o = this.d.balloonPoint(0, -0.15D, 0, 1);
            return new double[]{b[0] + o[0], b[1] + o[1], b[2] + o[2]};
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            double[] b = this.burner();
            this.posX += b[0] - this.bx;
            this.posY += b[1] - this.by;
            this.posZ += b[2] - this.bz;
            this.setPosition(this.posX, this.posY, this.posZ);
            this.bx = b[0]; this.by = b[1]; this.bz = b[2];
        }
    }

    /**
     * 0.117: a faint blue halo around the burner flame (author: a weak glow under shaders). Own render layer: an additive
     * soft disc at full brightness, no depth writes, about 1.3 blocks wide, lives 3 ticks and follows the burner.
     */
    static class Glow extends net.minecraft.client.particle.EntityFX {
        private static final ResourceLocation TEX = new ResourceLocation("wodblbackport", "textures/particle/draeton_glow.png");
        private final EntityDraeton d;

        Glow(EntityDraeton d) {
            super(d.worldObj, 0, 0, 0);
            this.d = d;
            this.particleMaxAge = 3;
            this.noClip = true; // noClip
            this.follow();
            this.prevPosX = this.posX; this.prevPosY = this.posY; this.prevPosZ = this.posZ;
        }

        private void follow() {
            double[] b = this.d.getBalloonPos(1);
            double[] o = this.d.balloonPoint(0, -0.05D, 0, 1);
            this.setPosition(b[0] + o[0], b[1] + o[1], b[2] + o[2]);
        }

        @Override
        public int getFXLayer() { return 3; } // getFXLayer: own texture

        @Override
        public void onUpdate() {
            this.prevPosX = this.posX; this.prevPosY = this.posY; this.prevPosZ = this.posZ;
            if (this.particleAge++ >= this.particleMaxAge || this.d.isDead) { this.setDead(); return; }
            this.follow();
        }

        @Override
        public int getBrightnessForRender(float pt) { return 0xF000F0; } // getBrightnessForRender

        @Override
        public void renderParticle(net.minecraft.client.renderer.Tessellator t, float pt, float rx, float rz, float ryz, float rxy, float rxz) {
            float x = (float) (this.prevPosX + (this.posX - this.prevPosX) * pt - interpPosX);
            float y = (float) (this.prevPosY + (this.posY - this.prevPosY) * pt - interpPosY);
            float z = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * pt - interpPosZ);
            float age = (this.particleAge + pt) / this.particleMaxAge;
            float a = 0.22F * (1.0F - Math.abs(age - 0.5F)) * (0.85F + 0.15F * (float) Math.sin((this.d.ticksExisted + pt) * 0.7F));
            float s = 0.65F;
            Minecraft.getMinecraft().getTextureManager().bindTexture(TEX);
            org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_BLEND);
            org.lwjgl.opengl.GL11.glBlendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA, org.lwjgl.opengl.GL11.GL_ONE);
            org.lwjgl.opengl.GL11.glDepthMask(false);
            t.startDrawingQuads();
            t.setBrightness(0xF000F0);
            t.setColorRGBA_F(0.25F, 0.75F, 1.0F, a);
            t.addVertexWithUV(x - rx * s - ryz * s, y - rxz * s, z - rz * s - rxy * s, 0, 1);
            t.addVertexWithUV(x - rx * s + ryz * s, y + rxz * s, z - rz * s + rxy * s, 0, 0);
            t.addVertexWithUV(x + rx * s + ryz * s, y + rxz * s, z + rz * s + rxy * s, 1, 0);
            t.addVertexWithUV(x + rx * s - ryz * s, y - rxz * s, z + rz * s - rxy * s, 1, 1);
            t.draw();
            org.lwjgl.opengl.GL11.glDepthMask(true);
            org.lwjgl.opengl.GL11.glBlendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA, org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    /** Looping sound at the balloon while the burner runs / while it leaks; fades in and out. */
    static class Loop extends MovingSound {
        private final EntityDraeton d;
        private final boolean leak;
        private boolean fading;

        Loop(EntityDraeton d, String sound, boolean leak) {
            super(new ResourceLocation(sound));
            this.d = d;
            this.leak = leak;
            this.repeat = true; // repeat
            this.field_147665_h = 0; // repeatDelay
            this.volume = 0.01F; // volume
            this.updatePosition();
        }

        private void updatePosition() {
            double[] b = this.d.getBalloonPos(1);
            this.xPosF = (float) b[0];
            this.yPosF = (float) b[1];
            this.zPosF = (float) b[2];
        }

        @Override
        public void update() {
            boolean on = !this.d.isDead && (this.leak ? this.d.isLeaking() : this.d.isBurnerRunning());
            if (!on) this.fading = true;
            float target = this.fading ? 0.0F : (this.leak ? Math.min(this.d.leaks.size(), 8) / 8.0F * 0.8F + 0.1F : 1.0F);
            if (this.volume < target) this.volume = Math.min(target, this.volume + 0.1F);
            else if (this.volume > target) this.volume = Math.max(0.0F, this.volume - 0.1F);
            if (this.fading && this.volume <= 0.0F) this.donePlaying = true; // donePlaying
            this.updatePosition();
        }
    }
}
