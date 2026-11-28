package wod.blbackport.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Draws the 1.12 shield ModelBase (1.12 ModelFromModelBase item models) for a shield item. The model is centred on its
 * origin, y down, its face toward -z, about 14 x 18 px.
 * EQUIPPED / EQUIPPED_FIRST_PERSON: the frame of a flat item icon (x, y 0..1, front at z 0 facing +z), which is where
 * Battlegear 2 draws its own shields in the offhand, on the arm and on the back. INVENTORY: the 3D block frame of
 * ForgeHooksClient (unit cube around the origin, seen from about (1, 0.8, 1)), the face turned to the viewer.
 * ENTITY: the dropped item, centred.
 */
@SideOnly(Side.CLIENT)
public final class ShieldItemRenderer implements IItemRenderer {

    private final ModelBase model;
    private final ResourceLocation texture;
    private wod.blbackport.client.model.ModelSpiritTreeFaceSmall2 face;
    private static final ResourceLocation FACE_TEXTURE = new ResourceLocation(wod.blbackport.WoDBetweenlandsBackport.MODID, "textures/entity/spirit_tree_face_small.png");

    public ShieldItemRenderer(ModelBase model, ResourceLocation texture) {
        this.model = model;
        this.texture = texture;
    }

    /** Living Weedwood: the small spirit tree face (second model) on the front of the weedwood shield (1.12 RenderLivingWeedwoodShield). */
    public ShieldItemRenderer withFace() {
        this.face = new wod.blbackport.client.model.ModelSpiritTreeFaceSmall2();
        return this;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type != ItemRenderType.FIRST_PERSON_MAP;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        if (type == ItemRenderType.INVENTORY) return helper == ItemRendererHelper.INVENTORY_BLOCK;
        return type == ItemRenderType.ENTITY && (helper == ItemRendererHelper.ENTITY_BOBBING || helper == ItemRendererHelper.ENTITY_ROTATION);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(this.texture); // getTextureManager().bindTexture
        GL11.glPushMatrix();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        switch (type) {
            case EQUIPPED:
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.5F, 0.5F, -0.03125F);
                GL11.glScalef(0.95F, 0.95F, 0.95F);
                GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F); // y up, face toward -z: the handle toward the arm (0.26 had it outward)
                break;
            case INVENTORY:
                GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F); // face toward (1, 0, 1), the viewer
                GL11.glRotatef(180.0F, 1.0F, 0.0F, 0.0F);
                GL11.glScalef(0.9F, 0.9F, 0.9F);
                break;
            default: // ENTITY
                GL11.glTranslatef(0.0F, 0.3F, 0.0F);
                GL11.glScalef(0.6F, 0.6F, 0.6F);
                GL11.glRotatef(180.0F, 1.0F, 0.0F, 0.0F);
                break;
        }
        this.model.render(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F); // render
        if (this.face != null) {
            // face model: head base point (0, 16.5, 8), back at z 8; centre on the shield centre, back on the shield front (z -2)
            Minecraft.getMinecraft().getTextureManager().bindTexture(FACE_TEXTURE);
            GL11.glPushMatrix();
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            GL11.glTranslatef(0.0F, -16.5F / 16.0F, (-2.0F / 0.75F - 8.0F) / 16.0F);
            GL11.glRotatef(-5.0F, 1.0F, 0.0F, 0.0F);
            this.face.renderOnShield();
            GL11.glPopMatrix();
        }
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationItemsTexture); // locationItemsTexture
    }
}
