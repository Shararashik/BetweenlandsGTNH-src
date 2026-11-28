package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.SwarmedState;

/**
 * Port of the 1.12 SwarmOverlayRenderer + GuiCrawler + SwarmAttackSound: while the local player is swarmed, bugs crawl
 * over the screen from its edges (the more the stronger the swarm), the indicator overlay darkens the edges (alpha 0.4
 * x strength) and the looping attack sound follows the strength (0.5 x strength). When the player shakes them off
 * (swing, jump, sneak) the crawlers flinch and turn red for 10 ticks. Drawn before the rest of the HUD.
 */
@SideOnly(Side.CLIENT)
public final class SwarmOverlay {

    private static final ResourceLocation INDICATOR = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/gui/overlay/swarm_indicator_overlay.png");
    private static final ResourceLocation[] CRAWLER_TEX = new ResourceLocation[4];
    private static final float[] CRAWLER_SCALE = {1, 1, 1, 2};
    private static final int[] SEQ = {0, 1, 0, 2};

    static {
        for (int i = 0; i < 4; i++) CRAWLER_TEX[i] = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/particle/swarm_" + (i + 1) + ".png");
    }

    private final List<Crawler> crawlers = new ArrayList<Crawler>();
    private final Random rand = new Random();
    private float prevStrength, strength;
    private int activeCrawlers, hurtTicks = 0;
    private AttackSound attackSound;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.isGamePaused()) return; // paused
        EntityPlayer player = mc.thePlayer;
        this.prevStrength = this.strength;
        this.strength = 0;
        if (player != null) {
            SwarmedState cap = SwarmedState.get(player);
            this.strength = cap.strength;
            if (this.strength > 0.05f && (this.attackSound == null || !mc.getSoundHandler().isSoundPlaying(this.attackSound))) {
                this.attackSound = new AttackSound();
                mc.getSoundHandler().playSound(this.attackSound);
            }
            if (this.hurtTicks == -1 && cap.hurtTimer > 0) this.hurtTicks = 10;
        } else {
            this.crawlers.clear();
        }
        int maxAge = 80;
        int maxSpawns = (int) ((this.strength <= 0.5f ? 2 * 1.0f / ((0.5f - this.strength) / 0.5f * 20 + 1) : 0.5f * ((this.strength - 0.5f) / 0.5f * 20 + 1)) * maxAge);
        int exceeding = this.activeCrawlers - maxSpawns;
        this.activeCrawlers = 0;
        for (Iterator<Crawler> it = this.crawlers.iterator(); it.hasNext(); ) {
            Crawler c = it.next();
            c.update(this.hurtTicks);
            if (c.dead) {
                it.remove();
            } else if (!c.dropping) {
                this.activeCrawlers++;
                if (c.updateCounter < 70 && this.rand.nextInt(20) == 0 && exceeding-- > 0) c.dropping = true;
            }
        }
        if (this.strength > 0.01f) {
            int numSpawns = this.strength <= 0.5f ? (this.rand.nextInt((int) ((0.5f - this.strength) / 0.5f * 20 + 1)) == 0 ? 1 : 0)
                    : (int) (this.rand.nextFloat() * (this.strength - 0.5f) / 0.5f * 20) + 1;
            ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
            int w = res.getScaledWidth(), h = res.getScaledHeight();
            for (int i = 0; i < numSpawns && this.crawlers.size() < maxSpawns; i++) {
                float margin = 20;
                float speed = (1.0f + this.rand.nextFloat() * 3.0f) * 0.002f;
                switch (this.rand.nextInt(4)) {
                    case 0: this.crawlers.add(new Crawler(-margin, this.rand.nextFloat() * h, speed * w, 0)); break;
                    case 1: this.crawlers.add(new Crawler(w + margin, this.rand.nextFloat() * h, -speed * w, 0)); break;
                    case 2: this.crawlers.add(new Crawler(this.rand.nextFloat() * w, -margin, 0, speed * h)); break;
                    default: this.crawlers.add(new Crawler(this.rand.nextFloat() * w, h + margin, 0, -speed * h)); break;
                }
            }
        }
        if (this.hurtTicks > -1) this.hurtTicks--;
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || this.crawlers.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        float pt = event.partialTicks;
        ScaledResolution res = event.resolution;
        Tessellator t = Tessellator.instance;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        float alpha = (this.prevStrength + (this.strength - this.prevStrength) * pt) * 0.4f;
        mc.getTextureManager().bindTexture(INDICATOR);
        t.startDrawingQuads();
        t.setColorRGBA_F(1, 1, 1, alpha);
        t.addVertexWithUV(0, res.getScaledHeight(), -90, 0, 1);
        t.addVertexWithUV(res.getScaledWidth(), res.getScaledHeight(), -90, 1, 1);
        t.addVertexWithUV(res.getScaledWidth(), 0, -90, 1, 0);
        t.addVertexWithUV(0, 0, -90, 0, 0);
        t.draw();
        for (int tex = 0; tex < 4; tex++) {
            mc.getTextureManager().bindTexture(CRAWLER_TEX[tex]);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            t.startDrawingQuads();
            for (Crawler c : this.crawlers) if (c.tex == tex) c.draw(t, pt);
            t.draw();
        }
        GL11.glDepthMask(true);
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** 1.12 GuiCrawler. */
    private final class Crawler {
        float updateCounter, prevX, prevY, x, y, mx, my, rotateBias, rotation, prevHurtRotation, hurtRotation, hurtTint, alpha = 1, scale;
        final int hurtDir, tex;
        int anim;
        boolean dead, dropping;

        Crawler(float x, float y, float mx, float my) {
            this.x = this.prevX = x;
            this.y = this.prevY = y;
            this.mx = mx;
            this.my = my;
            this.hurtDir = SwarmOverlay.this.rand.nextBoolean() ? 1 : -1;
            this.tex = SwarmOverlay.this.rand.nextInt(4);
            this.scale = CRAWLER_SCALE[this.tex];
        }

        void update(int hurtTicks) {
            this.prevHurtRotation = this.hurtRotation;
            if (hurtTicks > 0) {
                this.hurtRotation = (float) Math.pow((hurtTicks / 10.0f) - 0.5f, 5) * 16 * (float) Math.PI;
                this.hurtTint = hurtTicks / 10.0f;
            } else {
                this.hurtRotation = 0;
                this.hurtTint = 0;
            }
            this.anim++;
            this.updateCounter++;
            if (this.updateCounter > 80) this.dead = true;
            else if (this.updateCounter > 70) this.alpha = (80 - this.updateCounter) / 10.0f;
            this.prevX = this.x;
            this.prevY = this.y;
            this.y += this.my;
            this.x += this.mx;
            double speed = Math.sqrt(this.mx * this.mx + this.my * this.my);
            Random r = SwarmOverlay.this.rand;
            if (r.nextInt(10) == 0) this.rotateBias = (r.nextFloat() - 0.5f) * 0.1f;
            // side = normalize(motion) x (0, 0, 1)
            double len = speed > 0 ? speed : 1;
            double sx = this.my / len, sy = -this.mx / len;
            double k = speed * ((r.nextFloat() - 0.5f) * 0.5f + this.rotateBias);
            double nx = this.mx + sx * k, ny = this.my + sy * k;
            double nl = Math.sqrt(nx * nx + ny * ny);
            if (nl > 0) {
                this.mx = (float) (nx / nl * speed);
                this.my = (float) (ny / nl * speed);
            }
            this.rotation = (float) Math.atan2(this.my, this.mx) + (float) Math.PI * 0.5f;
            if (this.dropping) {
                this.my += 8;
                this.mx *= 0.5f;
            }
        }

        void draw(Tessellator t, float pt) {
            float ix = this.prevX + (this.x - this.prevX) * pt, iy = this.prevY + (this.y - this.prevY) * pt;
            int frame = SEQ[this.anim % SEQ.length];
            float minU = 0, maxU = 1, minV = frame / 3.0f, maxV = (frame + 1) / 3.0f;
            float width = 16 * this.scale, height = 16 * this.scale;
            float rot = this.rotation + this.hurtDir * (this.prevHurtRotation + (this.hurtRotation - this.prevHurtRotation) * pt);
            float cos = (float) Math.cos(rot), sin = (float) Math.sin(rot);
            float minX = ix, maxX = ix + width, minY = iy, maxY = iy + height, cx = ix + width * 0.5f, cy = iy + height * 0.5f;
            float nnx = (minX - cx) * cos - (minY - cy) * sin + cx, nny = (minX - cx) * sin + (minY - cy) * cos + cy;
            float ppx = (maxX - cx) * cos - (maxY - cy) * sin + cx, ppy = (maxX - cx) * sin + (maxY - cy) * cos + cy;
            float mpx = (minX - cx) * cos - (maxY - cy) * sin + cx, mpy = (minX - cx) * sin + (maxY - cy) * cos + cy;
            float pmx = (maxX - cx) * cos - (minY - cy) * sin + cx, pmy = (maxX - cx) * sin + (minY - cy) * cos + cy;
            float gb = 1 - this.hurtTint;
            t.setColorRGBA_F(1.0f, gb, gb, this.alpha);
            t.addVertexWithUV(mpx, mpy, -90, minU, maxV);
            t.addVertexWithUV(ppx, ppy, -90, maxU, maxV);
            t.addVertexWithUV(pmx, pmy, -90, maxU, minV);
            t.addVertexWithUV(nnx, nny, -90, minU, minV);
        }
    }

    /** 1.12 SwarmAttackSound: looping at the player, volume eases to 0.5 x strength (0.05 per tick), stops at 0. */
    private static final class AttackSound extends MovingSound {
        AttackSound() {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, "swarm.attack"));
            this.volume = 0.001f;
            this.repeat = true;
            this.field_147665_h = 0;
            this.field_147666_i = net.minecraft.client.audio.ISound.AttenuationType.LINEAR;
            this.update();
        }

        @Override
        public void update() {
            Minecraft mc = Minecraft.getMinecraft();
            EntityPlayer view = mc.thePlayer;
            if (view == null) {
                this.donePlaying = true;
                this.repeat = false;
                return;
            }
            this.xPosF = (float) view.posX;
            this.yPosF = (float) view.posY;
            this.zPosF = (float) view.posZ;
            float target = SwarmedState.get(view).strength * 0.5f;
            if (this.volume > target) {
                this.volume -= 0.05f;
                if (this.volume < target) {
                    this.volume = target;
                    if (target <= 0) {
                        this.repeat = false;
                        this.donePlaying = true;
                    }
                }
            } else if (this.volume < target) {
                this.volume = Math.min(target, this.volume + 0.05f);
            }
        }
    }
}
