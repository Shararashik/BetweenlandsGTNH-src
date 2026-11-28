package wod.blbackport.client.particle;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntitySwarm;
import wod.blbackport.util.V3;

/**
 * Client part of the 1.12 EntitySwarm (updateClient) with its particles: ParticleSwarm / ParticleEmissiveSwarm (bugs
 * crawling on the faces of the full blocks around the swarm towards it, 40 ticks; 1.12 draws them without depth test, here with it and a polygon offset),
 * ParticleBug FLY and ParticleEmissiveBug Swarm (bugs flying around it); the emissive variants draw a second, fullbright
 * layer. Textures and frame orders from the 1.12 mcmeta files, each texture bound on its own, nearest filtering (1.12
 * batch TRANSLUCENT_NEAREST_NEIGHBOR), world lightmap. Also the looping idle sound (1.12 EntitySound SWARM_IDLE, 0.8,
 * while the swarm is alive and within 16 blocks). Drawn in RenderWorldLastEvent.
 */
@SideOnly(Side.CLIENT)
public final class SwarmParticles {

    // textures: 0..3 swarm_1..4, 4 swarm_4_emissive, 5 swarm_5, 6 swarm_5_emissive, 7 fly
    static final ResourceLocation[] TEX = new ResourceLocation[8];
    static final int[] STRIP_FRAMES = {3, 3, 3, 3, 3, 3, 3, 2};
    static final int[][] SEQ = {{0, 1, 0, 2}, {0, 1, 0, 2}, {0, 1, 0, 2}, {0, 1, 0, 2}, {0, 1, 0, 2}, {0, 1, 0, 1, 2, 1}, {0, 1, 0, 1, 2, 1}, {0, 1}};
    static final float[] CRAWLER_SCALE = {1, 1, 1, 2};

    static {
        String[] names = {"swarm_1", "swarm_2", "swarm_3", "swarm_4", "swarm_4_emissive", "swarm_5", "swarm_5_emissive", "fly"};
        for (int i = 0; i < names.length; i++) TEX[i] = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/particle/" + names[i] + ".png");
    }

    private static final int[][] FACES = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}}; // D U N S W E
    private static final List<Crawler> CRAWLERS = new ArrayList<Crawler>();
    private static final List<Bug> BUGS = new ArrayList<Bug>();
    private static final Map<EntitySwarm, MovingSound> IDLE = new WeakHashMap<EntitySwarm, MovingSound>();
    private static final Random RAND = new Random();

    private SwarmParticles() {
    }

    /** 1.12 EntitySwarm.updateClient, every client tick of a swarm. */
    public static void update(EntitySwarm swarm) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.renderViewEntity;
        if (view == null || view.getDistanceToEntity(swarm) >= 16 || swarm.isInWater()) return;
        MovingSound idle = IDLE.get(swarm);
        if (idle == null || !mc.getSoundHandler().isSoundPlaying(idle)) {
            idle = new IdleSound(swarm);
            IDLE.put(swarm, idle);
            mc.getSoundHandler().playSound(idle);
        }
        World world = swarm.worldObj;
        float w = swarm.width, h = swarm.height;
        List<AxisAlignedBB> boxes = new ArrayList<AxisAlignedBB>();
        int x0 = MathHelper.floor_double(swarm.posX - w - 2), y0 = MathHelper.floor_double(swarm.posY - 2), z0 = MathHelper.floor_double(swarm.posZ - w - 2);
        int x1 = MathHelper.floor_double(swarm.posX + w + 2), y1 = MathHelper.floor_double(swarm.posY + h + 2), z1 = MathHelper.floor_double(swarm.posZ + w + 2);
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
            if (isFullCube(world, x, y, z)) boxes.add(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1));
        }
        float size = swarm.getSwarmSize();
        int setting = mc.gameSettings.particleSetting; // particleSetting
        for (int i = 0; i < Math.max(2 - setting, 1) * size + 1; i++) {
            float rx = (world.rand.nextFloat() - 0.5f) * w, ry = (world.rand.nextFloat() - 0.5f) * h, rz = (world.rand.nextFloat() - 0.5f) * w;
            float len = MathHelper.sqrt_float(rx * rx + ry * ry + rz * rz);
            rx /= len;
            ry /= len;
            rz /= len;
            len = 0.333f + world.rand.nextFloat() * 0.666f;
            double x = swarm.posX + swarm.motionX * 5 + rx * len * (w + 0.3f) * size * 0.5f;
            double y = swarm.posY + swarm.motionY * 5 - 0.15f * size + (h + 0.3f) * size * 0.5f + ry * len * (h + 0.3f) * size;
            double z = swarm.posZ + swarm.motionZ * 5 + rz * len * (w + 0.3f) * size * 0.5f;
            if (swarm.isBurning() && RAND.nextInt(3) == 0) world.spawnParticle("lava", x, y, z, 0, 0, 0); // spawnParticle
            if (RAND.nextInt(8) == 0) {
                if (RAND.nextInt(3) == 0) BUGS.add(new Bug(world, x, y, z, 1.0f, 5)); // FLYING_SWARM_EMISSIVE: scale 0.5 x 2
                else BUGS.add(new Bug(world, x, y, z, 0.15F * world.rand.nextFloat() + 0.25F, 7)); // FLY
            } else {
                AxisAlignedBB p = AxisAlignedBB.getBoundingBox(x - 0.01f, y - 0.01f, z - 0.01f, x + 0.01f, y + 0.01f, z + 0.01f);
                double closestDst = 1, cdx = 0, cdy = 0, cdz = 0;
                for (AxisAlignedBB box : boxes) {
                    double[] d = {box.calculateXOffset(p, -1), box.calculateYOffset(p, -1), box.calculateZOffset(p, -1), box.calculateXOffset(p, 1), box.calculateYOffset(p, 1), box.calculateZOffset(p, 1)};
                    for (int k = 0; k < 6; k++) {
                        if (Math.abs(d[k]) < closestDst) {
                            closestDst = Math.abs(d[k]);
                            cdx = k % 3 == 0 ? d[k] : 0;
                            cdy = k % 3 == 1 ? d[k] : 0;
                            cdz = k % 3 == 2 ? d[k] : 0;
                        }
                    }
                }
                if (closestDst < 1) {
                    x += cdx - Math.signum(cdx) * 0.01f;
                    y += cdy - Math.signum(cdy) * 0.01f;
                    z += cdz - Math.signum(cdz) * 0.01f;
                    double ox = 1 - Math.abs(Math.signum(cdx)), oy = 1 - Math.abs(Math.signum(cdy)), oz = 1 - Math.abs(Math.signum(cdz));
                    int face = cdx != 0 ? (cdx < 0 ? 5 : 4) : cdy != 0 ? (cdy < 0 ? 1 : 0) : (cdz < 0 ? 3 : 2); // facing of (-cdx, -cdy, -cdz)
                    boolean emissive = RAND.nextInt(6) == 0;
                    CRAWLERS.add(new Crawler(world, x, y, z, (world.rand.nextFloat() - 0.5f) * 0.05f * ox, (world.rand.nextFloat() - 0.5f) * 0.05f * oy,
                            (world.rand.nextFloat() - 0.5f) * 0.05f * oz, face, 0.25f, 40, V3.pos(swarm), swarm, emissive));
                }
            }
        }
    }

    static boolean isFullCube(World world, int x, int y, int z) {
        Block b = world.getBlock(x, y, z);
        return b.renderAsNormalBlock() && b.getMaterial().isSolid(); // renderAsNormalBlock, material isSolid
    }

    private static int brightness(World world, double x, double y, double z) {
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        return world.blockExists(bx, by, bz) ? world.getLightBrightnessForSkyBlocks(bx, by, bz, 0) : 0; // getLightBrightnessForSkyBlocks
    }

    /** 1.12 ParticleSwarm (+ ParticleEmissiveSwarm). */
    static final class Crawler {
        final World world;
        double x, y, z, px, py, pz, mx, my, mz;
        final int face, maxAge, tex, emissiveTex;
        final float scale;
        final V3 start;
        final EntitySwarm swarm;
        float rotateBias, angle, prevAngle;
        int age, anim, light;

        Crawler(World world, double x, double y, double z, double mx, double my, double mz, int face, float scale, int maxAge, V3 start, EntitySwarm swarm, boolean emissive) {
            this.world = world;
            this.x = this.px = x;
            this.y = this.py = y;
            this.z = this.pz = z;
            this.mx = mx;
            this.my = my;
            this.mz = mz;
            this.face = face;
            this.maxAge = maxAge;
            this.start = start;
            this.swarm = swarm;
            if (emissive) {
                this.tex = 3;
                this.emissiveTex = 4;
            } else {
                this.tex = RAND.nextInt(4);
                this.emissiveTex = -1;
            }
            this.scale = scale * CRAWLER_SCALE[this.tex];
        }

        boolean tick() {
            this.px = this.x;
            this.py = this.y;
            this.pz = this.z;
            if (this.age++ >= this.maxAge) return false;
            this.x += this.mx;
            this.y += this.my;
            this.z += this.mz;
            this.mx *= 0.98D;
            this.my *= 0.98D;
            this.mz *= 0.98D;
            this.anim++;
            this.light = brightness(this.world, this.x, this.y, this.z);
            double speed = Math.sqrt(this.mx * this.mx + this.my * this.my + this.mz * this.mz);
            V3 dir = V3.pos(this.swarm).sub(this.start);
            dir = dir.dot(dir) > 0.1f ? dir.normalize() : V3.ZERO;
            int[] f = FACES[this.face];
            V3 normal = new V3(f[0], f[1], f[2]);
            V3 motion = new V3(this.mx, this.my, this.mz);
            V3 side = motion.normalize().cross(normal);
            if (RAND.nextInt(20) == 0) this.rotateBias = (RAND.nextFloat() - 0.5f) * 0.5f;
            V3 nm = motion.add(side.scale(speed * ((RAND.nextFloat() - 0.5f) * 0.5f + this.rotateBias))).add(dir.scale(speed * RAND.nextFloat() * 0.85f)).normalize().scale(speed);
            this.mx = nm.x;
            this.my = nm.y;
            this.mz = nm.z;
            if (speed > 0) {
                double ahead = this.scale * 0.2f * 0.125f * 8;
                int bx = MathHelper.floor_double(this.x + this.mx / speed * ahead - f[0] * 0.1f), by = MathHelper.floor_double(this.y + this.my / speed * ahead - f[1] * 0.1f),
                        bz = MathHelper.floor_double(this.z + this.mz / speed * ahead - f[2] * 0.1f);
                if (!isFullCube(this.world, bx, by, bz)) this.age = this.maxAge;
            }
            V3 p1 = this.face == 1 ? new V3(1, 0, 0) : this.face == 0 ? new V3(-1, 0, 0) : new V3(0, 1, 0);
            V3 p2 = p1.cross(normal);
            this.prevAngle = this.angle;
            this.angle = (float) Math.atan2(p1.dot(motion), p2.dot(motion)) + (float) Math.PI * 0.5f;
            return true;
        }

        void draw(Tessellator t, float pt, double cx, double cy, double cz, boolean emissivePass) {
            float scale = 0.1F * this.scale * 2;
            int[] seq = SEQ[emissivePass ? this.emissiveTex : this.tex];
            int frames = STRIP_FRAMES[this.tex];
            int frame = seq[this.anim % seq.length];
            float minU = 0, maxU = 1, minV = frame / (float) frames, maxV = (frame + 1) / (float) frames;
            double rx = this.px + (this.x - this.px) * pt - cx, ry = this.py + (this.y - this.py) * pt - cy, rz = this.pz + (this.z - this.pz) * pt - cz;
            int[] n = FACES[this.face];
            V3 p1 = this.face == 1 ? new V3(1, 0, 0) : this.face == 0 ? new V3(-1, 0, 0) : new V3(0, 1, 0);
            V3 p2 = p1.cross(new V3(n[0], n[1], n[2]));
            float yo = 0.125f;
            V3[] v = {p1.sub(p2).add(p1.scale(yo)).scale(scale), p1.scale(-1).sub(p2).add(p1.scale(yo)).scale(scale),
                    p1.scale(-1).add(p2).add(p1.scale(yo)).scale(scale), p1.add(p2).add(p1.scale(yo)).scale(scale)};
            if (this.angle != 0.0F) {
                float a = this.angle + (this.angle - this.prevAngle) * pt;
                float cos = MathHelper.cos(a * 0.5F), sin = MathHelper.sin(a * 0.5F);
                V3 rd = new V3(sin * n[0], sin * n[1], sin * n[2]);
                double dotrdrd = cos * cos - rd.dot(rd);
                for (int i = 0; i < 4; i++) v[i] = rd.scale(2 * v[i].dot(rd)).add(v[i].scale(dotrdrd)).add(rd.cross(v[i]).scale(2 * cos));
            }
            float alpha = this.age >= this.maxAge - 5 ? (this.maxAge - this.age) / 5.0f : this.age <= 5 ? this.age / 5.0f : 1.0f;
            t.setBrightness(emissivePass ? 0xF000F0 : this.light); // setBrightness
            t.setColorRGBA_F(1, 1, 1, alpha);
            t.addVertexWithUV(rx + v[0].x, ry + v[0].y, rz + v[0].z, maxU, maxV);
            t.addVertexWithUV(rx + v[1].x, ry + v[1].y, rz + v[1].z, maxU, minV);
            t.addVertexWithUV(rx + v[2].x, ry + v[2].y, rz + v[2].z, minU, minV);
            t.addVertexWithUV(rx + v[3].x, ry + v[3].y, rz + v[3].z, minU, maxV);
        }
    }

    /** 1.12 ParticleBug (FLY: 40 ticks, speed 0.01, jitter 0.0025 as the swarm spawns them) and ParticleEmissiveBug. */
    static final class Bug {
        final World world;
        double x, y, z, px, py, pz, mx, my, mz, tx, ty, tz;
        final float scale, speed = 0.01f, jitter = 0.0025f;
        final int maxAge = 40, tex, emissiveTex;
        int age, anim, light;

        Bug(World world, double x, double y, double z, float scale, int tex) {
            this.world = world;
            this.x = this.px = this.tx = x;
            this.y = this.py = this.ty = y;
            this.z = this.pz = this.tz = z;
            this.scale = scale;
            this.tex = tex;
            this.emissiveTex = tex == 5 ? 6 : -1;
            this.anim = RAND.nextInt(SEQ[tex].length); // random start
        }

        private void move(double dx, double dy, double dz) {
            int bx = MathHelper.floor_double(this.x + dx), by = MathHelper.floor_double(this.y + dy), bz = MathHelper.floor_double(this.z + dz);
            Block b = this.world.getBlock(bx, by, bz);
            if (b.getCollisionBoundingBoxFromPool(this.world, bx, by, bz) != null) {
                this.mx = this.my = this.mz = 0;
                return;
            }
            this.x += dx;
            this.y += dy;
            this.z += dz;
        }

        boolean tick() {
            this.anim++;
            this.px = this.x;
            this.py = this.y;
            this.pz = this.z;
            if (this.age++ >= this.maxAge) return false;
            this.move(this.mx, this.my, this.mz);
            this.mx *= 0.98D;
            this.my *= 0.98D;
            this.mz *= 0.98D;
            this.light = brightness(this.world, this.x, this.y, this.z);
            Random r = this.world.rand;
            this.move(r.nextFloat() * this.jitter * 2 - this.jitter, r.nextFloat() * this.jitter * 2 - this.jitter, r.nextFloat() * this.jitter * 2 - this.jitter);
            double dist = Math.sqrt((this.tx - this.x) * (this.tx - this.x) + (this.ty - this.y) * (this.ty - this.y) + (this.tz - this.z) * (this.tz - this.z));
            Block cur = this.world.getBlock(MathHelper.floor_double(this.x), MathHelper.floor_double(this.y), MathHelper.floor_double(this.z));
            if (cur == BLBlockRegistry.swampWater) { // a flying bug in water rises
                this.my += 0.08D;
                this.tx = this.x;
                this.ty = this.y;
                this.tz = this.z;
            } else if (dist <= this.speed + this.jitter) {
                this.tx = this.x + r.nextFloat() * 2.0F - 1.0F;
                this.ty = this.y + r.nextFloat() * 2.0F - 1.0F;
                this.tz = this.z + r.nextFloat() * 2.0F - 1.0F;
                if (this.world.getBlock(MathHelper.floor_double(this.tx), MathHelper.floor_double(this.ty + 0.5D), MathHelper.floor_double(this.tz)) == BLBlockRegistry.swampWater) {
                    this.tx = this.x;
                    this.ty = this.y;
                    this.tz = this.z;
                }
            } else {
                this.move(-(this.x - this.tx) / dist * this.speed, -(this.y - this.ty) / dist * this.speed, -(this.z - this.tz) / dist * this.speed);
            }
            return true;
        }

        void draw(Tessellator t, float pt, double cx, double cy, double cz, boolean emissivePass) {
            int texture = emissivePass ? this.emissiveTex : this.tex;
            int[] seq = SEQ[texture];
            int frames = STRIP_FRAMES[texture];
            int frame = seq[this.anim % seq.length];
            float minV = frame / (float) frames, maxV = (frame + 1) / (float) frames;
            float alpha = 1.0f;
            if (this.emissiveTex >= 0) { // ParticleEmissiveBug fades in and out over 10 ticks
                if (this.age < 10) alpha = this.age / 10.0f;
                else if (this.age > this.maxAge - 10) alpha = (this.maxAge - this.age) / 10.0f;
            }
            float s = 0.1F * this.scale;
            double rx = this.px + (this.x - this.px) * pt - cx, ry = this.py + (this.y - this.py) * pt - cy, rz = this.pz + (this.z - this.pz) * pt - cz;
            float arX = ActiveRenderInfo.rotationX, arXZ = ActiveRenderInfo.rotationZ, arZ = ActiveRenderInfo.rotationYZ,
                    arYZ = ActiveRenderInfo.rotationXY, arXY = ActiveRenderInfo.rotationXZ;
            t.setBrightness(emissivePass ? 0xF000F0 : this.light);
            t.setColorRGBA_F(1, 1, 1, alpha);
            t.addVertexWithUV(rx - arX * s - arYZ * s, ry - arXZ * s, rz - arZ * s - arXY * s, 1, maxV);
            t.addVertexWithUV(rx - arX * s + arYZ * s, ry + arXZ * s, rz - arZ * s + arXY * s, 1, minV);
            t.addVertexWithUV(rx + arX * s + arYZ * s, ry + arXZ * s, rz + arZ * s + arXY * s, 0, minV);
            t.addVertexWithUV(rx + arX * s - arYZ * s, ry - arXZ * s, rz + arZ * s - arXY * s, 0, maxV);
        }
    }

    /** 1.12 EntitySound(SWARM_IDLE, 0.8): loops at the swarm while it is alive. */
    static final class IdleSound extends MovingSound {
        private final EntitySwarm swarm;

        IdleSound(EntitySwarm swarm) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, "swarm.idle"));
            this.swarm = swarm;
            this.repeat = true; // repeat
            this.field_147665_h = 0; // repeatDelay
            this.volume = 0.8F; // volume
            this.update();
        }

        @Override
        public void update() { // update
            if (!this.swarm.isEntityAlive()) {
                this.donePlaying = true; // donePlaying
                return;
            }
            this.xPosF = (float) this.swarm.posX;
            this.yPosF = (float) this.swarm.posY;
            this.zPosF = (float) this.swarm.posZ;
        }
    }

    /** Tick (FML bus) and render (Forge bus) handler. */
    public static final class Handler {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.theWorld == null || mc.isGamePaused()) { // isGamePaused
                if (mc.theWorld == null) {
                    CRAWLERS.clear();
                    BUGS.clear();
                }
                return;
            }
            for (Iterator<Crawler> it = CRAWLERS.iterator(); it.hasNext(); ) {
                Crawler c = it.next();
                if (c.world != mc.theWorld || !c.tick()) it.remove();
            }
            for (Iterator<Bug> it = BUGS.iterator(); it.hasNext(); ) {
                Bug b = it.next();
                if (b.world != mc.theWorld || !b.tick()) it.remove();
            }
        }

        @SubscribeEvent
        public void onRenderWorldLast(RenderWorldLastEvent event) {
            if (CRAWLERS.isEmpty() && BUGS.isEmpty()) return;
            Minecraft mc = Minecraft.getMinecraft();
            EntityLivingBase view = mc.renderViewEntity;
            float pt = event.partialTicks;
            double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
            double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
            double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            mc.entityRenderer.enableLightmap(pt); // enableLightmap
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            Tessellator t = Tessellator.instance;
            for (int tex = 0; tex < TEX.length; tex++) {
                boolean any = false;
                for (Crawler c : CRAWLERS) any |= c.tex == tex || c.emissiveTex == tex;
                for (Bug b : BUGS) any |= b.tex == tex || b.emissiveTex == tex;
                if (!any) continue;
                mc.getTextureManager().bindTexture(TEX[tex]);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                // crawlers: 1.12 draws them without depth test (seen through blocks, author: fix); here with depth test,
                // pulled towards the camera by a polygon offset so they do not flicker on the face they sit 0.01 above
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glPolygonOffset(-1.0F, -10.0F);
                t.startDrawingQuads();
                for (Crawler c : CRAWLERS) {
                    if (c.tex == tex) c.draw(t, pt, cx, cy, cz, false);
                    if (c.emissiveTex == tex) c.draw(t, pt, cx, cy, cz, true);
                }
                t.draw();
                GL11.glPolygonOffset(0.0F, 0.0F);
                GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
                t.startDrawingQuads();
                for (Bug b : BUGS) {
                    if (b.tex == tex) b.draw(t, pt, cx, cy, cz, false);
                    if (b.emissiveTex == tex) b.draw(t, pt, cx, cy, cz, true);
                }
                t.draw();
            }
            GL11.glDepthMask(true);
            mc.entityRenderer.disableLightmap(pt); // disableLightmap
            GL11.glPopAttrib();
        }
    }
}
