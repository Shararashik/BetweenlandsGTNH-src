package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelChiromaw;
import wod.blbackport.entity.EntityChiromawGreeblingRider;

/**
 * Port of RenderChiromawGreeblingRider (1.12): ModelChiromaw with the glowing overlay chiromaw_glow.png (as the shaman's
 * LayerOverlay), the wing-flap bob, and the slingshot in the greebling's left hand (1.12 LayerAttachedItems: lower left
 * arm, point 1.8/6.5/-4.75, turned 1.5 rad, scale 0.75, item model third-person left-hand transform 0/2/1 px, -45 deg Z,
 * 0.55), drawn as the flat slingshot icon.
 */
@SideOnly(Side.CLIENT)
public class RenderChiromawGreeblingRider extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw.png");
    public static final ResourceLocation GLOW = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw_glow.png");
    private final ModelChiromaw model;

    public RenderChiromawGreeblingRider() {
        super(new ModelChiromaw(), 0.5F);
        this.model = (ModelChiromaw) this.mainModel;
        this.setRenderPassModel(this.model); // setRenderPassModel
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) { // preRenderCallback
        EntityChiromawGreeblingRider c = (EntityChiromawGreeblingRider) e;
        if (!c.getIsHanging()) {
            float flap = MathHelper.sin((c.ticksExisted + pt) * 0.5F) * 0.6F;
            GL11.glTranslatef(0.0F, -flap * 0.5F, 0.0F);
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float pt) { // shouldRenderPass
        if (pass == 0) {
            this.bindTexture(GLOW);
            return GlowOverlay.begin(entity);
        }
        if (pass == 1) GlowOverlay.end(entity, pt);
        return -1;
    }

    @Override
    protected void func_82408_c(EntityLivingBase entity, int pass, float pt) {
        GlowOverlay.additive(entity);
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float pt) { // inheritRenderPass
        return -1;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float pt) { // renderEquippedItems
        super.renderEquippedItems(e, pt);
        IIcon icon = WoDBetweenlandsBackport.simpleSlingshot.getIconFromDamage(0); // getIconFromDamage
        if (icon == null) return;
        float scale = 0.0625F;
        GL11.glPushMatrix();
        this.model.postRenderLeftLowerArm(scale);
        GL11.glTranslatef(1.8F * scale, 6.5F * scale, -4.75F * scale);
        GL11.glRotatef(1.5F * 57.295776F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(-180.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
        GL11.glScalef(0.75F, 0.75F, 0.75F);
        // item model "thirdperson_lefthand": translation 0 2 1 (px), rotation 0 0 -45, scale 0.55
        GL11.glTranslatef(0.0F, 2.0F / 16.0F, 1.0F / 16.0F);
        GL11.glRotatef(45.0F, 0.0F, 0.0F, 1.0F); // left hand: 1.12 mirrors the json rotation (y, z negated)
        GL11.glScalef(0.55F, 0.55F, 0.55F);
        GL11.glTranslatef(-0.5F, -0.5F, 1.0F / 32.0F); // centre the flat icon
        this.bindTexture(TextureMap.locationItemsTexture); // items atlas
        ItemRenderer.renderItemIn2D(Tessellator.instance, icon.getMaxU(), icon.getMinV(), icon.getMinU(), icon.getMaxV(),
                icon.getIconWidth(), icon.getIconHeight(), 0.0625F); // renderItemIn2D
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
