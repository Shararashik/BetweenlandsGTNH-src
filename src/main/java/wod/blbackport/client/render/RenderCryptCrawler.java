package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelCryptCrawler;
import wod.blbackport.entity.dungeon.EntityCryptCrawler;

/**
 * 1.12 RenderCryptCrawler: the chief 1.35 times bigger; held items of the biped as 1.12 LayerAttachedItems: at the end of
 * the front leg (chain body, leg 1, 2, 3), 2 px up and 3 px forward, turned -180 around x and 180 around y, scale 0.75, then
 * the 1.12 third person item transform of item/handheld (right hand: rotation 0 -90 55, translation 0 4 0.5 px, scale 0.85)
 * and the flat 1.7.10 icon put onto the 1.12 item quad (0.79 left the icon mirrored and off centre: the grip was 5 px from
 * the paw and the blade lay flat). The shield (left paw): its 1.12 transform is made for the 1.12 shield model frame, so it
 * is placed by hand: at the paw tip, 1.5 px out and forward, the leg chain's rotation cancelled (always upright, face
 * forward), scale 0.75.
 */
@SideOnly(Side.CLIENT)
public class RenderCryptCrawler extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/crypt_crawler.png");
    private final ModelCryptCrawler model;

    public RenderCryptCrawler() {
        super(new ModelCryptCrawler(), 0.5F);
        this.model = (ModelCryptCrawler) this.mainModel;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) { // preRenderCallback
        if (((EntityCryptCrawler) e).isChief()) GL11.glScalef(1.35F, 1.35F, 1.35F);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float pt) { // renderEquippedItems
        super.renderEquippedItems(e, pt);
        EntityCryptCrawler c = (EntityCryptCrawler) e;
        if (!c.isBiped()) return;
        ItemStack main = c.getHeldItem(), off = c.getOffhand();
        if (main != null) this.renderHeld(c, main, false);
        if (off != null) this.renderHeld(c, off, true);
    }

    private void renderHeld(EntityCryptCrawler c, ItemStack stack, boolean left) {
        float s = 0.0625F;
        net.minecraftforge.client.IItemRenderer custom = net.minecraftforge.client.MinecraftForgeClient.getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED);
        GL11.glPushMatrix();
        this.model.postRenderFrontLeg(left, s);
        GL11.glTranslatef(0.0F, -2.0F * s, -3.0F * s); // the 1.12 attachment point: tip of the paw
        if (custom != null) {
            // shield (the 1.12 transform is made for the 1.12 shield model frame): upright, face forward, at the paw
            this.model.undoFrontLegRotation(left);
            GL11.glTranslatef((left ? 1.5F : -1.5F) * s, 0.0F, -1.5F * s);
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            // ShieldItemRenderer EQUIPPED = translate(0.5, 0.5, -1/32), scale 0.95, rotate 180 z, then the model (y down, face -z):
            // undo it so the shield model is drawn in the crawler's model axes
            GL11.glRotatef(-180.0F, 0.0F, 0.0F, 1.0F);
            GL11.glScalef(1 / 0.95F, 1 / 0.95F, 1 / 0.95F);
            GL11.glTranslatef(-0.5F, -0.5F, 0.03125F);
            this.bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationItemsTexture);
            custom.renderItem(net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED, stack, this.field_147909_c, c);
        } else {
            // weapon: 1.12 LayerAttachedItems + item/handheld third person right hand
            GL11.glRotatef(-180.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            GL11.glTranslatef(0.0F, 4.0F * s, 0.5F * s);
            GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(55.0F, 0.0F, 0.0F, 1.0F);
            GL11.glScalef(0.85F, 0.85F, 0.85F);
            // the 1.7.10 icon (renderItemIn2D: x 0..1 mirrored, y 0..1, z 0..-1/16) onto the 1.12 item quad centred on the origin
            GL11.glTranslatef(0.5F, -0.5F, -0.03125F);
            GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
            net.minecraft.util.IIcon icon = c.getItemIcon(stack, 0); // getItemIcon
            if (icon != null) {
                this.bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationItemsTexture);
                net.minecraft.client.renderer.ItemRenderer.renderItemIn2D(net.minecraft.client.renderer.Tessellator.instance, icon.getMaxU(), icon.getMinV(),
                        icon.getMinU(), icon.getMaxV(), icon.getIconWidth(), icon.getIconHeight(), 0.0625F); // renderItemIn2D
            }
        }
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEXTURE; }
}
