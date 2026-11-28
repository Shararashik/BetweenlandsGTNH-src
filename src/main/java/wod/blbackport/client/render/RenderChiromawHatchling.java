package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.client.model.chiromaw.ModelChiromawEgg;
import wod.blbackport.client.model.chiromaw.ModelChiromawHatchling;
import wod.blbackport.entity.EntityChiromawHatchling;

/**
 * 1.12 RenderChiromawHatchling: the egg (wobbling while it hatches), then the shell and the baby rising out of it,
 * the shell fading while it transforms; blinking textures, lightning textures; the craved food floats above its head
 * while it is hungry (an EntityItem drawn by the item renderer in place of the 1.12 FIXED item model).
 */
@SideOnly(Side.CLIENT)
public class RenderChiromawHatchling extends RenderLiving {
    private static final String D = "wodblbackport:textures/entity/";
    private static final ResourceLocation TEXTURE_HATCHLING = new ResourceLocation(D + "chiromaw_hatchling.png");
    private static final ResourceLocation TEXTURE_BLINK_1 = new ResourceLocation(D + "chiromaw_hatchling_blink_1.png");
    private static final ResourceLocation TEXTURE_BLINK_2 = new ResourceLocation(D + "chiromaw_hatchling_blink_2.png");
    private static final ResourceLocation TEXTURE_LIGHTNING = new ResourceLocation(D + "chiromaw_hatchling_lightning.png");
    private static final ResourceLocation TEXTURE_LIGHTNING_BLINK_1 = new ResourceLocation(D + "chiromaw_hatchling_lightning_blink_1.png");
    private static final ResourceLocation TEXTURE_LIGHTNING_BLINK_2 = new ResourceLocation(D + "chiromaw_hatchling_lightning_blink_2.png");
    private static final ResourceLocation TEXTURE_EGG = new ResourceLocation(D + "chiromaw_egg.png");
    private static final ModelChiromawHatchling MODEL_HATCHLING = new ModelChiromawHatchling();
    private static final ModelChiromawEgg MODEL_EGG = new ModelChiromawEgg();
    private EntityItem foodItem;

    public RenderChiromawHatchling() {
        super(MODEL_HATCHLING, 0.2F);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) { // doRender
        super.doRender(e, x, y, z, yaw, pt);
        EntityChiromawHatchling h = (EntityChiromawHatchling) e;
        ItemStack food = h.getFoodCraved();
        if (h.getIsHungry() && h.getRiseCount() > 0 && food != null) {
            float size = MathHelper.sin((h.ticksExisted + pt) * 0.125F) * 0.0625F;
            float rise = h.prevRise + (h.getRiseCount() - h.prevRise) * pt;
            float scale = (0.25F + size) * rise / EntityChiromawHatchling.MAX_RISE * 2.0F; // the dropped-item model is half a block
            if (this.foodItem == null) this.foodItem = new EntityItem(e.worldObj);
            this.foodItem.worldObj = e.worldObj;
            this.foodItem.setEntityItemStack(food); // setEntityItemStack
            this.foodItem.hoverStart = 0.0F; // hoverStart
            this.foodItem.age = 0; // age: no bobbing
            GL11.glPushMatrix();
            GL11.glTranslated(x, y + 0.5D + rise * 0.025D, z);
            GL11.glScalef(scale, scale, scale);
            GL11.glRotatef(-RenderManager.instance.playerViewY, 0.0F, 1.0F, 0.0F); // face the camera
            RenderManager.instance.renderEntityWithPosYaw(this.foodItem, 0, 0, 0, 0, 0); // renderEntityWithPosYaw
            GL11.glPopMatrix();
        }
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float pt) { // rotateCorpse: no interpolation
        super.rotateCorpse(e, age, e.rotationYaw, pt);
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) { // renderModel
        if (e.isInvisible()) return; // invisible
        EntityChiromawHatchling h = (EntityChiromawHatchling) e;
        this.bindEntityTexture(e); // bindEntityTexture
        float pt = age - e.ticksExisted;
        if (h.getHasHatched()) {
            float eggFade = h.getTransformCount() + (h.prevTransformTick - h.getTransformCount()) * pt;
            if (h.getTransformCount() > 0) GL11.glDepthMask(false);
            GL11.glColor4f(1F, 1F, 1F, 1F - eggFade * 0.02F);
            MODEL_HATCHLING.renderEgg(h, pt, 0.0625F);
            GL11.glDepthMask(true);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            MODEL_HATCHLING.renderBaby(h, pt, 0.0625F);
        } else {
            MODEL_EGG.renderEgg(h, pt, 0.0625F);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityChiromawHatchling h = (EntityChiromawHatchling) e;
        if (!h.getHasHatched()) return TEXTURE_EGG;
        int b = h.blinkCount;
        boolean blink1 = b <= 10 && b > 8 || b <= 4 && b > 2;
        boolean blink2 = b <= 8 && b > 6 || b <= 2 && b > 0;
        if (h.getElectricBoogaloo()) return blink1 ? TEXTURE_LIGHTNING_BLINK_1 : blink2 ? TEXTURE_LIGHTNING_BLINK_2 : TEXTURE_LIGHTNING;
        return blink1 ? TEXTURE_BLINK_1 : blink2 ? TEXTURE_BLINK_2 : TEXTURE_HATCHLING;
    }
}
