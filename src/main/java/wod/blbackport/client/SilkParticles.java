package wod.blbackport.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import thebetweenlands.client.particle.BLParticle;
import thebetweenlands.entities.particles.EntityBugFX;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Silk moth and decay particles (3.9.6 BLParticles.SILK_MOTH, DIRT_DECAY). The silk moth is the Betweenlands 1.7.10 bug
 * particle (EntityBugFX, as its own moths: 400 ticks, speed 0.02, jitter 0.005) with the 1.12 silk_moth texture (2
 * frames); decay is the BL 1.7.10 DIRT_DECAY particle.
 */
@SideOnly(Side.CLIENT)
public final class SilkParticles {

    private static final ResourceLocation SILK_MOTH = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/particle/silk_moth.png");

    private SilkParticles() {}

    public static void moth(World world, double x, double y, double z) {
        if (world == null || !world.isRemote) return;
        Minecraft.getMinecraft().effectRenderer.addEffect( // effectRenderer.addEffect
                new EntityBugFX(world, x, y, z, 400, 0.02F, 0.005F, 0.12F + 0.12F * world.rand.nextFloat(), -1, false, SILK_MOTH, 2));
    }

    public static void decay(World world, double x, double y, double z) {
        if (world == null || !world.isRemote) return;
        BLParticle.DIRT_DECAY.spawn(world, x, y, z);
    }
}
