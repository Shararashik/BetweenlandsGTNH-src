package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelAnadia;
import wod.blbackport.entity.EntityAnadia;

/**
 * Port of RenderAnadia (1.12): scale = fish size, pitch rotation around the middle of the fish, head, body and tail
 * drawn separately, each with the texture sheet of its part type (anadia_1/2/3) in the fish colour.
 */
@SideOnly(Side.CLIENT)
public class RenderAnadia extends RenderLiving {

    private static final String[] COLOURS = {"smoked", "rotten", "base", "silver", "purple", "green"};
    private static final ResourceLocation[][] TEXTURES = new ResourceLocation[3][6];

    static {
        for (int t = 0; t < 3; t++) {
            for (int c = 0; c < 6; c++) {
                TEXTURES[t][c] = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/anadia_" + (t + 1) + "_" + COLOURS[c] + ".png");
            }
        }
    }

    private static final ModelAnadia MODEL = new ModelAnadia();

    public RenderAnadia() {
        super(MODEL, 0.5F);
    }

    private static ResourceLocation texture(int type, EntityAnadia.Colour colour) {
        int c = colour.ordinal() < 6 ? colour.ordinal() : 2;
        return TEXTURES[Math.min(type, 2)][c];
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURES[0][2];
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float ageInTicks, float rotationYaw, float partialTicks) { // rotateCorpse
        EntityAnadia entity = (EntityAnadia) e;
        float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks;
        float yaw = entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks;
        GL11.glRotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
        float scale = entity.getFishSize();
        GL11.glTranslatef(0.0F, 0.4F * scale, 0.0F);
        GL11.glRotatef(-pitch, 1.0F, 0.0F, 0.0F);
        GL11.glTranslatef(0.0F, -0.4F * scale, 0.0F);
        if (entity.deathTime > 0) { // deathTime
            float f = (entity.deathTime + partialTicks - 1.0F) / 20.0F * 1.6F;
            f = MathHelper.sqrt_float(f);
            if (f > 1.0F) f = 1.0F;
            GL11.glRotatef(f * this.getDeathMaxRotation(entity), 0.0F, 0.0F, 1.0F); // getDeathMaxRotation
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) { // preRenderCallback
        float scale = ((EntityAnadia) entity).getFishSize();
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch, float scale) { // renderModel
        EntityAnadia entity = (EntityAnadia) e;
        if (entity.isInvisible()) return; // isInvisible
        GL11.glEnable(GL11.GL_CULL_FACE);
        this.bindTexture(texture(entity.getHeadType().ordinal(), entity.getFishColour())); // bindTexture
        MODEL.renderHead(entity.getHeadType(), 0.0625F);
        this.bindTexture(texture(entity.getBodyType().ordinal(), entity.getFishColour()));
        MODEL.renderBody(entity.getBodyType(), 0.0625F);
        this.bindTexture(texture(entity.getTailType().ordinal(), entity.getFishColour()));
        MODEL.renderTail(entity.getTailType(), 0.0625F);
        GL11.glDisable(GL11.GL_CULL_FACE);
    }
}
