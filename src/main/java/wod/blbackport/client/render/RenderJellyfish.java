package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;
import thebetweenlands.client.render.shader.LightSource;
import thebetweenlands.client.render.shader.ShaderHelper;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelJellyfish;
import wod.blbackport.client.model.ModelJellyfishCave;
import wod.blbackport.compat.BetweenlandsShaderTweaks;
import wod.blbackport.entity.EntityJellyfish;
import wod.blbackport.entity.EntityJellyfishCave;

/**
 * Port of RenderJellyfish / RenderJellyfishCave (1.12): drawn half its height higher, scaled by size and length,
 * pulsing with the swim (limb swing), tilted toward its trailing orientation point; full bright, first an additive
 * pass without depth writes, then a normal blended pass. Under the Betweenlands' own shader it adds a coloured light
 * (radius 3, 5 x size; cave: 2 x size, blue-white); under a shaderpack that light is scaled like the firefly glow.
 */
@SideOnly(Side.CLIENT)
public class RenderJellyfish extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[5];
    private static final ResourceLocation CAVE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/jellyfish_cave.png");
    private static final float[][] GLOW = {{0.93333334F, 0.6784314F, 0.44705883F}, {0.7058824F, 0.16470589F, 0.16470589F},
            {0.8784314F, 0.3254902F, 0.42352942F}, {0.3529412F, 0.6666667F, 0.5686275F}, {0.84313726F, 0.6901961F, 0.7647059F}};

    static {
        for (int i = 0; i < 5; i++) TEXTURES[i] = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/jellyfish_" + (i + 1) + ".png");
    }

    private final boolean cave;

    public RenderJellyfish(boolean cave) {
        super(cave ? new ModelJellyfishCave() : (ModelBase) new ModelJellyfish(), 0.5F);
        this.cave = cave;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        if (this.cave) return CAVE;
        int c = ((EntityJellyfish) entity).getJellyfishColour();
        return TEXTURES[c >= 0 && c < 5 ? c : 0];
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partialTicks) { // doRender
        super.doRender(e, x, y + e.height * 0.5F, z, yaw, partialTicks);
        this.addLighting((EntityJellyfish) e, partialTicks);
    }

    private void addLighting(EntityJellyfish j, float partialTicks) {
        if (!ShaderHelper.INSTANCE.isWorldShaderActive()) return;
        double ix = j.lastTickPosX + (j.posX - j.lastTickPosX) * partialTicks;
        double iy = j.lastTickPosY + (j.posY - j.lastTickPosY) * partialTicks;
        double iz = j.lastTickPosZ + (j.posZ - j.lastTickPosZ) * partialTicks;
        float mult = BetweenlandsShaderTweaks.shaderPackInUse() ? BetweenlandsShaderTweaks.fireflyGlow : 1.0F;
        if (this.cave) {
            float str = 2.0F * j.getJellyfishSize() * mult;
            ShaderHelper.INSTANCE.addDynLight(new LightSource(ix, iy, iz, 3.0F, str * 0.49F, str, str));
        } else {
            float str = 5.0F * j.getJellyfishSize() * mult;
            float[] c = GLOW[Math.max(0, Math.min(4, j.getJellyfishColour()))];
            ShaderHelper.INSTANCE.addDynLight(new LightSource(ix, iy, iz, 3.0F, str * c[0], str * c[1], str * c[2]));
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partialTicks) { // preRenderCallback (1.12 prepareScale)
        EntityJellyfish j = (EntityJellyfish) e;
        float scale = j.getJellyfishSize();
        GL11.glScalef(scale, scale * j.getJellyfishLength(), scale);
        float amount = j.prevLimbSwingAmount + (j.limbSwingAmount - j.prevLimbSwingAmount) * partialTicks;
        float swing = j.limbSwing - j.limbSwingAmount * (1.0F - partialTicks);
        float s = MathHelper.sin(swing) * Math.min(amount, 0.2F);
        GL11.glScalef(1.0F + s * 2.0F, 1.0F - s, 1.0F + s * 2.0F);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float ageInTicks, float rotationYaw, float partialTicks) { // rotateCorpse (1.12 applyRotations)
        EntityJellyfish j = (EntityJellyfish) e;
        Vec3 w = j.getOrientationPos(partialTicks);
        double dx = j.lastTickPosX + (j.posX - j.lastTickPosX) * partialTicks - w.xCoord;
        double dy = j.lastTickPosY + (j.posY - j.lastTickPosY) * partialTicks - w.yCoord;
        double dz = j.lastTickPosZ + (j.posZ - j.lastTickPosZ) * partialTicks - w.zCoord;
        float yaw = -((float) Math.toDegrees(Math.atan2(dz, dx)));
        float pitch = (float) Math.toDegrees(Math.atan2(Math.sqrt(dx * dx + dz * dz), -dy)) - 180.0F;
        GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(pitch, 0.0F, 0.0F, 1.0F);
        GL11.glRotatef(-yaw, 0.0F, 1.0F, 0.0F);
    }

    @Override
    protected void renderModel(EntityLivingBase e, float f, float f1, float f2, float f3, float f4, float f5) { // renderModel
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL11.GL_CULL_FACE);
        float light = BetweenlandsShaderTweaks.glowLightmap();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light, light); // full bright
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDepthMask(false);
        super.renderModel(e, f, f1, f2, f3, f4, f5);
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        super.renderModel(e, f, f1, f2, f3, f4, f5);
        int bright = e.getBrightnessForRender(1.0F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, bright % 65536, bright / 65536);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
    }
}
