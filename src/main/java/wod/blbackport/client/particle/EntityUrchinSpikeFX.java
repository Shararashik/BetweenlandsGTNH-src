package wod.blbackport.client.particle;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import wod.blbackport.client.model.SpikeRenderer;

/**
 * 1.12 ParticleUrchinSpike: a small spike mesh (SpikeRenderer, length 2, width 0.25, scale 0.2) flying with gravity,
 * oriented along its motion, slowed hard on the ground, fading out over the last 10 of its 60 ticks.
 * Custom render layer 3 (1.7.10 EffectRenderer calls renderParticle for it without a running Tessellator).
 * Not ported: the hit sound of 1 in 15 spikes.
 */
@SideOnly(Side.CLIENT)
public class EntityUrchinSpikeFX extends EntityFX {

    private final float scale;
    private final long seed;
    private SpikeRenderer renderer;
    private double prevMx, prevMy, prevMz;

    public EntityUrchinSpikeFX(World world, double x, double y, double z, double mx, double my, double mz, float scale, long seed) {
        super(world, x, y, z, 0, 0, 0);
        this.motionX = this.prevMx = mx;
        this.motionY = this.prevMy = my;
        this.motionZ = this.prevMz = mz;
        this.scale = scale;
        this.seed = seed;
        this.particleGravity = 1.0F; // particleGravity
        this.particleMaxAge = 60; // particleMaxAge
    }

    @Override
    public int getFXLayer() { // getFXLayer
        return 3;
    }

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
        }
    }

    @Override
    public void renderParticle(Tessellator t, float partialTicks, float rx0, float rz0, float ryz, float rxy, float rxz) { // renderParticle
        if (ParticleSprites.urchinSpike == null) return;
        if (this.renderer == null) {
            this.renderer = new SpikeRenderer(2, 0.25F, 1.0F, 1.0F, this.seed, 0, 0, 0).build(ParticleSprites.urchinSpike, ParticleSprites.urchinSpike);
        }
        float rx = (float) (this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX); // interpPosX
        float ry = (float) (this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY);
        float rz = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ);
        float alpha = 1.0F;
        if (this.particleAge + partialTicks >= this.particleMaxAge - 10) alpha = 1.0F - (this.particleAge + partialTicks - (this.particleMaxAge - 10)) / 10.0F;
        double mx = this.prevMx + (this.motionX - this.prevMx) * partialTicks;
        double my = this.prevMy + (this.motionY - this.prevMy) * partialTicks;
        double mz = this.prevMz + (this.motionZ - this.prevMz) * partialTicks;
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture); // block atlas
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha);
        GL11.glTranslatef(rx, ry, rz);
        GL11.glRotatef(-((float) Math.toDegrees(Math.atan2(mz, mx))), 0.0F, 1.0F, 0.0F);
        GL11.glRotatef((float) Math.toDegrees(Math.atan2(Math.sqrt(mx * mx + mz * mz), -my)) + 180.0F, 0.0F, 0.0F, 1.0F);
        GL11.glTranslatef(0.0F, -0.5F * this.scale, 0.0F);
        GL11.glScalef(this.scale, this.scale, this.scale);
        t.startDrawingQuads(); // startDrawingQuads
        int light = this.getBrightnessForRender(partialTicks);
        t.setBrightness(light); // setBrightness
        t.setColorRGBA_F(1.0F, 1.0F, 1.0F, alpha); // setColorRGBA_F
        this.renderer.upload(t);
        t.draw(); // draw
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }
}
