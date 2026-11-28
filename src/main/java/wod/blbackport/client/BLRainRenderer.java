package wod.blbackport.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.IRenderHandler;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 0.142: 1.12 BLRainRenderer, the weather renderer of the Betweenlands (set as the WorldProvider weather renderer by
 * BLRain): vanilla-like rain columns around the camera with the 1.12 rain texture (textures/environment/rain.png),
 * tinted with the water colour of the biome x 1.5 (+0.1 blue), fading with the distance, 10 columns around (5 in fast
 * graphics). Ported line by line; 1.7.10 Tessellator instead of the BufferBuilder.
 */
@SideOnly(Side.CLIENT)
public class BLRainRenderer extends IRenderHandler {

    public static final BLRainRenderer INSTANCE = new BLRainRenderer();

    private static final ResourceLocation RAIN_TEXTURES = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/environment/rain.png");

    private final float[] rainXCoords = new float[1024];
    private final float[] rainYCoords = new float[1024];
    private final Random random = new Random();

    long renderUpdateTicks;

    private BLRainRenderer() {
        for (int i = 0; i < 32; ++i) {
            for (int j = 0; j < 32; ++j) {
                float f = (float) (j - 16);
                float f1 = (float) (i - 16);
                float f2 = MathHelper.sqrt_float(f * f + f1 * f1); // sqrt
                this.rainXCoords[i << 5 | j] = -f1 / f2;
                this.rainYCoords[i << 5 | j] = f / f2;
            }
        }
    }

    @Override
    public void render(float partialTicks, WorldClient world, Minecraft mc) {
        EntityRenderer renderer = mc.entityRenderer;
        float rainStrength = world.getRainStrength(partialTicks); // getRainStrength
        if (rainStrength <= 0.0F) return;
        renderer.enableLightmap(partialTicks); // enableLightmap
        EntityLivingBase entity = mc.renderViewEntity; // renderViewEntity
        int px = MathHelper.floor_double(entity.posX);
        int py = MathHelper.floor_double(entity.posY);
        int pz = MathHelper.floor_double(entity.posZ);
        Tessellator t = Tessellator.instance;
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0); // glBlendFunc separate
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);

        double interpX = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
        double interpY = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks;
        double interpZ = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;
        int interpYFloor = MathHelper.floor_double(interpY);
        int layers = mc.gameSettings.fancyGraphics ? 10 : 5; // fancyGraphics

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(RAIN_TEXTURES); // getTextureManager, bindTexture
        t.startDrawingQuads(); // startDrawingQuads
        t.setTranslation(-interpX, -interpY, -interpZ); // setTranslation

        for (int layerZ = pz - layers; layerZ <= pz + layers; ++layerZ) {
            for (int layerX = px - layers; layerX <= px + layers; ++layerX) {
                int coordsIndex = (layerZ - pz + 16) * 32 + layerX - px + 16;
                double rainXCoord = this.rainXCoords[coordsIndex] * 0.5D;
                double rainYCoord = this.rainYCoords[coordsIndex] * 0.5D;
                int precipationHeight = world.getPrecipitationHeight(layerX, layerZ); // getPrecipitationHeight
                int layerY = py - layers;
                int maxLayerY = py + layers;
                if (layerY < precipationHeight) layerY = precipationHeight;
                if (maxLayerY < precipationHeight) maxLayerY = precipationHeight;
                int maxHeight = precipationHeight;
                if (precipationHeight < interpYFloor) maxHeight = interpYFloor;
                if (layerY == maxLayerY) continue;
                BiomeGenBase biome = world.getBiomeGenForCoords(layerX, layerZ);
                int waterColor = biome == null ? 0xFFFFFF : biome.getWaterColorMultiplier();
                float r = (waterColor >> 16 & 255) / 255.0F * 1.5F;
                float g = (waterColor >> 8 & 255) / 255.0F * 1.5F;
                float b = (waterColor & 255) / 255.0F * 1.5F + 0.1F;
                this.random.setSeed((long) (layerX * layerX * 3121 + layerX * 45238971 ^ layerZ * layerZ * 418711 + layerZ * 13761));
                double uvShiftY = -((double) (this.renderUpdateTicks + layerX * layerX * 3121 + layerX * 45238971 + layerZ * layerZ * 418711 + layerZ * 13761 & 31)
                        + (double) partialTicks) / 64.0D * (3.0D + this.random.nextDouble());
                double dx = layerX + 0.5F - entity.posX;
                double dz = layerZ + 0.5F - entity.posZ;
                float distance = MathHelper.sqrt_double(dx * dx + dz * dz) / (float) layers; // sqrt_double
                float visibility = ((1.0F - distance * distance) * 0.5F + 0.5F) * rainStrength;
                t.setBrightness(world.getLightBrightnessForSkyBlocks(layerX, maxHeight, layerZ, 0)); // setBrightness(getLightBrightnessForSkyBlocks)
                t.setColorRGBA_F(Math.min(r, 1.0F), Math.min(g, 1.0F), Math.min(b, 1.0F), visibility); // setColorRGBA_F
                t.addVertexWithUV(layerX - rainXCoord + 0.5D, maxLayerY, layerZ - rainYCoord + 0.5D, 0.0D, layerY * 0.25D + uvShiftY + uvShiftY);
                t.addVertexWithUV(layerX + rainXCoord + 0.5D, maxLayerY, layerZ + rainYCoord + 0.5D, 1.0D, layerY * 0.25D + uvShiftY + uvShiftY);
                t.addVertexWithUV(layerX + rainXCoord + 0.5D, layerY, layerZ + rainYCoord + 0.5D, 1.0D, maxLayerY * 0.25D + uvShiftY + uvShiftY);
                t.addVertexWithUV(layerX - rainXCoord + 0.5D, layerY, layerZ - rainYCoord + 0.5D, 0.0D, maxLayerY * 0.25D + uvShiftY + uvShiftY);
            }
        }

        t.draw(); // draw
        t.setTranslation(0.0D, 0.0D, 0.0D);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        renderer.disableLightmap(partialTicks); // disableLightmap
    }
}
