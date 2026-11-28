package wod.blbackport.client.particle;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import wod.blbackport.entity.EntityChiromawDroppings;

/**
 * Port of ParticleChiromawDroppings (1.12): a brown drip (vanilla particle sheet, drip frame 112, 114 when it lands),
 * gravity 0.03, horizontal drag 0.18, 40..80 ticks, gone in a liquid or a solid block. Plus the splat cloud: 1.12 draws
 * BL gas clouds (100, 100, 0), here vanilla "mobSpell" puffs of that colour over the cloud area.
 */
@SideOnly(Side.CLIENT)
public class ChiromawDroppingsFX extends EntityFX {

    public ChiromawDroppingsFX(World world, double x, double y, double z, double vx, double vy, double vz, float scale) {
        super(world, x, y, z, vx, vy, vz);
        this.motionX += vx;
        this.motionY += vy;
        this.motionZ += vz;
        this.particleScale = scale; // particleScale
        this.setSize(0.01F, 0.01F);
        this.setParticleTextureIndex(112); // setParticleTextureIndex
        this.particleGravity = 0.03F; // particleGravity
        this.particleMaxAge = 40 + (int) (Math.random() * 40.0D); // particleMaxAge
        this.setRBGColorF(0.4118F, 0.2745F, 0.1568F);
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.motionY -= this.particleGravity;
        this.motionX *= 0.18D;
        this.motionZ *= 0.18D;
        if (this.particleMaxAge-- <= 0) this.setDead();
        if (this.onGround) {
            this.setParticleTextureIndex(114);
            this.motionX *= 0.7D;
            this.motionZ *= 0.7D;
        }
        int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY), bz = MathHelper.floor_double(this.posZ);
        Block b = this.worldObj.getBlock(bx, by, bz);
        Material m = b.getMaterial();
        if (m.isLiquid() || m.isSolid()) {
            double top = by + 1 - BlockLiquid.getLiquidHeightPercent(this.worldObj.getBlockMetadata(bx, by, bz)); // getLiquidHeightPercent
            if (this.posY < top) this.setDead();
        }
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
    }

    /** 1.12 EntityChiromawDroppings.spawnDroppingsParticles: six drips around the falling dropping. */
    public static void drips(EntityChiromawDroppings e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.particleSetting == 2) return;
        double x0 = e.posX - 0.075D, x1 = e.posX + 0.075D, z0 = e.posZ - 0.075D, z1 = e.posZ + 0.075D;
        double y = e.posY + e.motionY;
        double[][] pts = {{x0, y, z1}, {x1, y, z0}, {x1, y, z1}, {x0, y, z0}, {e.posX, y + 0.25D, e.posZ}, {x0, y, z0}};
        java.util.Random r = e.worldObj.rand;
        for (double[] p : pts) {
            mc.effectRenderer.addEffect(new ChiromawDroppingsFX(e.worldObj, p[0], p[1], p[2],
                    0.08D * y * (r.nextFloat() - 0.5F) * 0.01D, e.motionY + 0.1F * (r.nextFloat() - 0.5F), 0.08D * y * (r.nextFloat() - 0.5F) * 0.01D, 2.5F));
        }
    }

    /** The splat cloud. */
    public static void cloud(EntityChiromawDroppings e) {
        java.util.Random r = e.worldObj.rand;
        float size = e.getAOESizeXZ();
        for (int i = 0; i < 2; i++) {
            double x = e.posX + (r.nextFloat() - 0.5F) * size, z = e.posZ + (r.nextFloat() - 0.5F) * size;
            e.worldObj.spawnParticle("mobSpell", x, e.posY + 0.1D + r.nextFloat() * 0.4D, z, 100 / 255.0D, 100 / 255.0D, 0.0D);
        }
    }
}
