package wod.blbackport.client.particle;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.SpikeRenderer;

/**
 * Port of the 1.12 ParticleRootSpike: a small root spike (SpikeRenderer length 2, width 0.25, spirit tree bark) flying
 * along its motion with gravity, stopping on the ground (optional hit sound), fading out in the last 10 of 60 ticks.
 */
@SideOnly(Side.CLIENT)
public class RootSpikeFX extends EntityFX {

    private final float scale;
    private final long seed;
    private SpikeRenderer renderer;
    private double prevMx, prevMy, prevMz;
    private boolean sound;

    public RootSpikeFX(World world, double x, double y, double z, double mx, double my, double mz, float scale, boolean sound) {
        super(world, x, y, z, 0, 0, 0);
        this.motionX = this.prevMx = mx;
        this.motionY = this.prevMy = my;
        this.motionZ = this.prevMz = mz;
        this.scale = scale;
        this.seed = world.rand.nextLong();
        this.sound = sound;
        this.particleGravity = 1.0F;
        this.particleMaxAge = 60;
    }

    /** Client-side spawn helper (safe to call from common code on the client only). */
    public static void spawn(World world, double x, double y, double z, double mx, double my, double mz, float scale, boolean sound) {
        if (!world.isRemote) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.particleSetting == 2) return; // particles minimal
        mc.effectRenderer.addEffect(new RootSpikeFX(world, x, y, z, mx, my, mz, scale, sound));
    }

    public static IIcon sprite() {
        return WoDBetweenlandsBackport.spiritTreeLog.getIcon(2, 0); // the bark icon in the block atlas
    }

    @Override
    public int getFXLayer() { return 3; }

    @Override
    public void onUpdate() {
        this.prevMx = this.motionX;
        this.prevMy = this.motionY;
        this.prevMz = this.motionZ;
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setDead();
            return;
        }
        this.motionY -= 0.04D * this.particleGravity;
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.98D;
        this.motionY *= 0.98D;
        this.motionZ *= 0.98D;
        if (this.onGround) {
            this.motionX *= 0.01D;
            this.motionY *= 0.01D;
            this.motionZ *= 0.01D;
            if (this.sound) {
                this.sound = false;
                this.worldObj.playSound(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":rootSpike.hit", 1,
                        0.9F + this.rand.nextFloat() * 0.2F, false);
            }
        }
    }

    @Override
    public void renderParticle(Tessellator t, float pt, float a, float b, float c, float d, float e) {
        IIcon icon = sprite();
        if (icon == null) return;
        if (this.renderer == null) this.renderer = new SpikeRenderer(2, 0.25F, 1.0F, 1.0F, this.seed, 0, 0, 0).build(icon, icon);
        float rx = (float) (this.prevPosX + (this.posX - this.prevPosX) * pt - interpPosX);
        float ry = (float) (this.prevPosY + (this.posY - this.prevPosY) * pt - interpPosY);
        float rz = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * pt - interpPosZ);
        float alpha = 1.0F;
        if (this.particleAge + pt >= this.particleMaxAge - 10) alpha = 1.0F - (this.particleAge + pt - (this.particleMaxAge - 10)) / 10.0F;
        double mx = this.prevMx + (this.motionX - this.prevMx) * pt, my = this.prevMy + (this.motionY - this.prevMy) * pt, mz = this.prevMz + (this.motionZ - this.prevMz) * pt;
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glTranslatef(rx, ry, rz);
        GL11.glRotatef(-((float) Math.toDegrees(Math.atan2(mz, mx))), 0.0F, 1.0F, 0.0F);
        GL11.glRotatef((float) Math.toDegrees(Math.atan2(Math.sqrt(mx * mx + mz * mz), -my)) + 180.0F, 0.0F, 0.0F, 1.0F);
        GL11.glTranslatef(0.0F, -0.5F * this.scale, 0.0F);
        GL11.glScalef(this.scale, this.scale, this.scale);
        t.startDrawingQuads();
        t.setBrightness(this.getBrightnessForRender(pt));
        t.setColorRGBA_F(1.0F, 1.0F, 1.0F, alpha);
        this.renderer.upload(t);
        t.draw();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }
}
