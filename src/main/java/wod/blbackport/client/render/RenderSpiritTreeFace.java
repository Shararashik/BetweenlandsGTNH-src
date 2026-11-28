package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelSpiritTreeFaceLarge;
import wod.blbackport.client.model.ModelSpiritTreeFaceSmall1;
import wod.blbackport.client.model.ModelSpiritTreeFaceSmall2;
import wod.blbackport.entity.spirit.EntitySpiritTreeFace;
import wod.blbackport.entity.spirit.EntitySpiritTreeFaceLarge;
import wod.blbackport.entity.spirit.EntitySpiritTreeFaceSmall;

/**
 * Port of RenderWallFace + RenderSpiritTreeFaceLarge/Small (1.12): turned to the face's facing and pitch (no death
 * flip), scaled 0.8..1 while it sinks into or emerges from the wood, pushed into the block when anchored; pass 0 the
 * block-breaking cracks by missing health (destroy_stage textures, multiplied, texture x8), pass 1 the glowing overlay
 * with the glow alpha (spitting, hit, attacks); the large face's glow is greener with fewer wisps and redder with more.
 * The large face's boss bar is the Betweenlands one (IBossBL, drawn by BL's GuiOverlay).
 */
@SideOnly(Side.CLIENT)
public class RenderSpiritTreeFace extends RenderLiving {

    private static final ResourceLocation[] DESTROY = new ResourceLocation[10];
    static {
        for (int i = 0; i < 10; i++) DESTROY[i] = new ResourceLocation("textures/blocks/destroy_stage_" + i + ".png");
    }
    private final boolean large;
    private final ResourceLocation texture, glow;
    private final ModelBase small1 = new ModelSpiritTreeFaceSmall1(), small2 = new ModelSpiritTreeFaceSmall2();
    private boolean texMatrixPushed;

    public RenderSpiritTreeFace(boolean large) {
        super(large ? new ModelSpiritTreeFaceLarge() : new ModelSpiritTreeFaceSmall1(), 0);
        this.large = large;
        String n = large ? "large" : "small";
        this.texture = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/spirit_tree_face_" + n + ".png");
        this.glow = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/spirit_tree_face_" + n + "_glow.png");
        this.setRenderPassModel(this.mainModel);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) { // doRender
        if (!this.large) {
            ModelBase m = ((wod.blbackport.entity.spirit.EntitySpiritTreeFaceSmallBase) e).getVariant() == 0 ? this.small1 : this.small2;
            this.mainModel = m;
            this.setRenderPassModel(m);
        }
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float pt) { // rotateCorpse: facing only
        GL11.glRotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) { // preRenderCallback
        EntitySpiritTreeFace f = (EntitySpiritTreeFace) e;
        GL11.glTranslatef(0, -f.width / 2, 0);
        GL11.glRotatef(f.prevRotationPitch + (f.rotationPitch - f.prevRotationPitch) * pt, 1, 0, 0);
        GL11.glTranslatef(0, f.width / 2, 0);
        float h = f.getHalfMovementProgress(pt);
        float scale = 0.8F + h * h * 0.2F;
        GL11.glScalef(scale, scale, scale);
        if (this.large) {
            GL11.glTranslated(0, 0.15D, f.isAnchored() ? -0.7D : 0.9D);
        } else if (((wod.blbackport.entity.spirit.EntitySpiritTreeFaceSmallBase) f).getVariant() == 0) {
            GL11.glTranslated(0, 1, f.isAnchored() ? -0.25D : 0.45D);
        } else if (f.isAnchored()) {
            GL11.glTranslated(0, 0, -0.74D);
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float pt) { // shouldRenderPass
        EntitySpiritTreeFace f = (EntitySpiritTreeFace) e;
        if (pass == 0) {
            int damage = MathHelper.ceiling_float_int((1.0F - f.getHealth() / f.getMaxHealth()) * 10.0F);
            if (damage <= 0 || damage > 10) return -1;
            this.bindTexture(DESTROY[damage - 1]);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_SRC_COLOR);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.5F);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glPolygonOffset(-3.0F, -3.0F);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();
            GL11.glScalef(8.0F, 8.0F, 0.0F);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            this.texMatrixPushed = true;
            return 1;
        }
        if (pass == 1) {
            this.endCracks();
            float a = f.getGlow(pt);
            if (a <= 0.01F) return -1;
            float r = 1, g = 1, b = 1;
            if (this.large) {
                float s = ((EntitySpiritTreeFaceLarge) f).getWispStrengthModifier();
                if (s < 1.0F) {
                    float c = Math.max((s - 0.5F) / 0.5F, 0.0F) * 0.4F + 0.6F;
                    r = b = (float) Math.pow(c, 1.2F);
                    g = c;
                } else if (s > 1.0F) {
                    float red = Math.min((s - 1.0F) / 2.0F, 1.0F) * 0.8F + 0.2F;
                    g = b = 1 - red;
                }
            }
            GlowOverlay.tint(r, g, b, a);
            this.bindTexture(this.glow);
            return GlowOverlay.begin(e);
        }
        if (pass == 2) {
            GlowOverlay.end(e, pt);
            GlowOverlay.tint(1, 1, 1, 1);
        }
        return -1;
    }

    private void endCracks() {
        if (!this.texMatrixPushed) return;
        this.texMatrixPushed = false;
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPolygonOffset(0.0F, 0.0F);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_BLEND);
    }

    @Override
    protected void func_82408_c(EntityLivingBase e, int pass, float pt) {
        if (pass == 1) GlowOverlay.additive(e);
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float pt) { // inheritRenderPass
        return -1;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return this.texture;
    }
}
