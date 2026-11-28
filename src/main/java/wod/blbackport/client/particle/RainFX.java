package wod.blbackport.client.particle;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EntityRainFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.World;

/**
 * 0.142: the 1.12 Heavy Rain particles. Splash: 1.12 ParticleBLRain (vanilla rain splash with one of the 4 BL rain
 * sprites, tinted with the water colour). Ripple: 1.12 ParticleWaterRipple (a flat animated ring on the surface, 6 frames
 * of 2 ticks, size 0.1 x scale). Both in the block atlas (particle layer 1), see ParticleSprites.
 */
@SideOnly(Side.CLIENT)
public final class RainFX {

    private RainFX() {
    }

    public static class Splash extends EntityRainFX {
        /** 0.143: false while the EntityRainFX constructor runs: it calls setParticleTextureIndex, which throws on any layer but 0. */
        private boolean atlas;

        public Splash(World world, double x, double y, double z, float r, float g, float b) {
            super(world, x, y, z);
            if (ParticleSprites.rain[0] != null) {
                this.atlas = true;
                this.setParticleIcon(ParticleSprites.rain[world.rand.nextInt(ParticleSprites.rain.length)]); // setParticleIcon
            }
            this.setRBGColorF(r, g, b); // setRBGColorF
        }

        @Override
        public int getFXLayer() { return this.atlas ? 1 : 0; } // getFXLayer: block atlas (vanilla particle sheet until the icon is set)
    }

    public static class Ripple extends EntityFX {
        private int frame;

        public Ripple(World world, double x, double y, double z, float scale, float r, float g, float b) {
            super(world, x, y, z);
            this.particleScale = scale; // particleScale
            this.particleGravity = 0.0F; // particleGravity
            this.motionX = this.motionY = this.motionZ = 0.0D;
            this.particleMaxAge = ParticleSprites.waterRipple.length * 2 - 1; // particleMaxAge
            this.setRBGColorF(r, g, b);
            this.noClip = true; // noClip
            if (ParticleSprites.waterRipple[0] != null) this.setParticleIcon(ParticleSprites.waterRipple[0]);
        }

        @Override
        public int getFXLayer() { return 1; }

        @Override
        public void onUpdate() { // onUpdate
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
            if (this.particleAge++ >= this.particleMaxAge) { // particleAge
                this.setDead();
                return;
            }
            int f = Math.min(this.particleAge / 2, ParticleSprites.waterRipple.length - 1);
            if (f != this.frame && ParticleSprites.waterRipple[f] != null) {
                this.frame = f;
                this.setParticleIcon(ParticleSprites.waterRipple[f]);
            }
        }

        @Override
        public void renderParticle(Tessellator t, float partialTicks, float rx, float rz, float ryz, float rxy, float rxz) { // renderParticle
            if (this.particleIcon == null) return; // particleIcon
            float minU = this.particleIcon.getMinU(), maxU = this.particleIcon.getMaxU();
            float minV = this.particleIcon.getMinV(), maxV = this.particleIcon.getMaxV();
            float scale = 0.1F * this.particleScale;
            float px = (float) (this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX);
            float py = (float) (this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY);
            float pz = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ);
            t.setColorRGBA_F(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha); // particleRed, Green, Blue, Alpha
            t.addVertexWithUV(px - scale, py, pz - scale, maxU, maxV);
            t.addVertexWithUV(px - scale, py, pz + scale, maxU, minV);
            t.addVertexWithUV(px + scale, py, pz + scale, minU, minV);
            t.addVertexWithUV(px + scale, py, pz - scale, minU, maxV);
            // and the other side (particles are drawn with face culling)
            t.addVertexWithUV(px + scale, py, pz - scale, minU, maxV);
            t.addVertexWithUV(px + scale, py, pz + scale, minU, minV);
            t.addVertexWithUV(px - scale, py, pz + scale, maxU, minV);
            t.addVertexWithUV(px - scale, py, pz - scale, maxU, maxV);
        }
    }
}
