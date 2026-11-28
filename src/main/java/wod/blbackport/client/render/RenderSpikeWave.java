package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.client.model.SpikeRenderer;
import wod.blbackport.client.particle.RootSpikeFX;
import wod.blbackport.entity.spirit.EntitySpikeWave;

/** 1.12 RenderSpikeWave: 1..2 root spikes (SpikeRenderer length 2, scale 0.4..0.6) per block of the wave, moving with it. */
@SideOnly(Side.CLIENT)
public class RenderSpikeWave extends Render {

    @SuppressWarnings("unchecked")
    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntitySpikeWave wave = (EntitySpikeWave) e;
        IIcon icon = RootSpikeFX.sprite();
        if (icon == null || wave.origin == null) return;
        if (wave.modelParts == null) {
            List<SpikeRenderer> parts = new ArrayList<SpikeRenderer>();
            Random rand = new Random(wave.getEntityId()); // getEntityId
            for (int[] p : wave.positions) {
                int n = 1 + rand.nextInt(2);
                for (int i = 0; i < n; i++) {
                    double ox = p[0] + rand.nextDouble() * 0.6D - 0.3D - wave.origin[0], oy = p[1] + 0.25D - wave.origin[1], oz = p[2] + rand.nextDouble() * 0.6D - 0.3D - wave.origin[2];
                    float scale = 0.4F + rand.nextFloat() * 0.2F;
                    parts.add(new SpikeRenderer(2, scale * 0.5F, scale, 1, rand.nextLong(), ox, oy, oz).build(icon, icon));
                }
            }
            wave.modelParts = parts;
        }
        this.bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushMatrix();
        GL11.glTranslated(x - 0.5D, y, z - 0.5D); // spikes are relative to the origin block corner; y is already interpolated
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setBrightness(wave.getBrightnessForRender(pt));
        t.setColorOpaque_F(1, 1, 1);
        for (SpikeRenderer s : (List<SpikeRenderer>) wave.modelParts) s.upload(t);
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TextureMap.locationBlocksTexture;
    }
}
