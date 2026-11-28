package wod.blbackport.client.particle;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Port of thebetweenlands.client.render.particle.entity.ParticleSwirl (1.12 Particle -> 1.7.10 EntityFX):
 * a particle spiralling up from target + offset to the target over 100 ticks (progress += 0.01), radius growing
 * to 0.35..0.7, lagging behind a moving target (drag). Not drawn for the first 2 ticks. The rotate3D branch of the
 * original is not ported (ember swirl does not use it).
 */
@SideOnly(Side.CLIENT)
public class ParticleSwirl extends EntityFX {

    protected float progress;
    protected float startRotation;
    protected float endRadius;
    protected double dragX, dragY, dragZ;
    protected double offsetX, offsetY, offsetZ;
    protected double targetX, targetY, targetZ;
    protected double targetMotionX, targetMotionY, targetMotionZ;
    private boolean firstUpdate = true;
    protected double prevRotSinX, prevRotCosZ, rotSinX, rotCosZ;
    protected double rotationSpeed = 4.0D;

    public ParticleSwirl(World world, double x, double y, double z, int maxAge, float scale, float progress) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        this.motionX = this.motionY = this.motionZ = 0.0D;
        this.progress = progress;
        this.startRotation = (float) (this.rand.nextFloat() * Math.PI * 2.0D);
        this.endRadius = 0.35F + this.rand.nextFloat() * 0.35F;
        this.particleMaxAge = maxAge; // particleMaxAge
        this.particleScale = scale; // particleScale
        this.particleRed = this.particleGreen = this.particleBlue = 1.0F; // particleRed/Green/Blue
        this.particleAlpha = 1.0F; // particleAlpha
        this.noClip = true; // noClip
    }

    public ParticleSwirl setOffset(double x, double y, double z) {
        this.offsetX = x;
        this.offsetY = y;
        this.offsetZ = z;
        return this;
    }

    public ParticleSwirl setTarget(double x, double y, double z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        if (this.firstUpdate) {
            this.updatePosition();
            this.prevPosX = this.posX; // prevPos
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
        }
        return this;
    }

    public ParticleSwirl setTargetMotion(double x, double y, double z) {
        this.targetMotionX = x;
        this.targetMotionY = y;
        this.targetMotionZ = z;
        if (this.firstUpdate) {
            this.dragX = MathHelper.clamp_double(x * 4.0D, -1.0D, 1.0D); // clamp_double
            this.dragY = MathHelper.clamp_double(y * 4.0D, -0.3D, 1.0D);
            this.dragZ = MathHelper.clamp_double(z * 4.0D, -1.0D, 1.0D);
        }
        return this;
    }

    public ParticleSwirl setRotationSpeed(double speed) {
        this.rotationSpeed = speed;
        return this;
    }

    @Override
    public void renderParticle(Tessellator t, float partialTicks, float rx, float rxz, float rz, float ryz, float rxy) { // renderParticle
        if (this.particleAge > 2) super.renderParticle(t, partialTicks, rx, rxz, rz, ryz, rxy);
    }

    @Override
    public void onUpdate() { // onUpdate
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) this.setDead();
        if (this.progress > 1.0F) this.setDead();
        this.progress += 0.01F;
        this.updateDrag();
        this.updatePosition();
        this.firstUpdate = false;
    }

    protected void updateDrag() {
        double tmx = this.targetMotionX * 4.0D;
        double my = this.targetMotionY * 4.0D;
        double tmz = this.targetMotionZ * 4.0D;
        float inc = 0.1F;
        if (this.dragX > tmx) this.dragX -= inc; else if (this.dragX < tmx) this.dragX += inc;
        if (Math.abs(this.dragX - tmx) <= inc) this.dragX = tmx;
        if (this.dragY > my) this.dragY -= inc; else if (this.dragY < my) this.dragY += inc;
        if (Math.abs(this.dragY - my) <= inc) this.dragY = my;
        if (this.dragZ > tmz) this.dragZ -= inc; else if (this.dragZ < tmz) this.dragZ += inc;
        if (Math.abs(this.dragZ - tmz) <= inc) this.dragZ = tmz;
        this.dragX = MathHelper.clamp_double(this.dragX, -1.0D, 1.0D);
        this.dragY = MathHelper.clamp_double(this.dragY, -0.3D, 1.0D);
        this.dragZ = MathHelper.clamp_double(this.dragZ, -1.0D, 1.0D);
    }

    protected void updatePosition() {
        double sx = this.targetX + this.offsetX - this.dragX;
        double sy = this.targetY + this.offsetY - this.dragY;
        double sz = this.targetZ + this.offsetZ - this.dragZ;
        double dx = this.targetX - sx;
        double dy = this.targetY - sy;
        double dz = this.targetZ - sz;
        this.prevRotSinX = this.rotSinX;
        this.prevRotCosZ = this.rotCosZ;
        double angle = this.startRotation + this.progress * this.rotationSpeed * Math.PI * 2.0D;
        this.rotSinX = Math.sin(angle);
        this.rotCosZ = Math.cos(angle);
        double ease = 1.0D - Math.pow(1.0F - this.progress, 3.0D);
        this.posX = sx + dx * ease + this.rotSinX * this.progress * this.endRadius;
        this.posY = sy + dy * this.progress;
        this.posZ = sz + dz * ease + this.rotCosZ * this.progress * this.endRadius;
    }
}
