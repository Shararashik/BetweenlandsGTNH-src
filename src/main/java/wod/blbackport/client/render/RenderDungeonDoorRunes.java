package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockDungeonDoorRunes;
import wod.blbackport.client.model.block.ModelDungeonDoorRunes;

/**
 * Port of the 1.12 RenderDungeonDoorRunes: the door model turned to the facing, then the three rune rings (overlay
 * boxes of ModelDungeonDoorRunesLayer with the rune texture of the ring's state). 1.12 draws the runes with a stencil
 * and a pulsing glow (dungeon_runes_glow); here the rune overlay is drawn at full brightness with alpha blending and a
 * pulsing additive copy. Also the item renderer (1.12 renderTileAsItem).
 */
@SideOnly(Side.CLIENT)
public class RenderDungeonDoorRunes extends TileEntitySpecialRenderer implements IItemRenderer {

    private static final ModelDungeonDoorRunes DOOR = new ModelDungeonDoorRunes();
    private static final Layer LAYER = new Layer();
    private static final ResourceLocation TEXTURE = tex("dungeon_door_runes");
    private static final ResourceLocation[] RUNES = new ResourceLocation[8];
    static {
        for (int i = 0; i < 8; i++) RUNES[i] = tex("rune_overlay_" + (i + 1));
    }

    private static ResourceLocation tex(String n) {
        return new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/blocks/mud_dungeon/" + n + ".png");
    }

    /** 1.12 ModelDungeonDoorRunesLayer: the three rune overlay boxes (texture 32x32). */
    static class Layer extends ModelBase {
        final ModelRenderer top, mid, bottom;

        Layer() {
            this.textureWidth = 32;
            this.textureHeight = 32;
            this.top = new ModelRenderer(this, 0, 0);
            this.top.setRotationPoint(0.0F, -4.5F, -5.5F);
            this.top.addBox(-7.0F, -2.5F, -2.5F, 14, 5, 5, 0.0F);
            this.mid = new ModelRenderer(this, 1, 11);
            this.mid.setRotationPoint(0.0F, 0.0F, -6.0F);
            this.mid.addBox(-7.0F, -2.0F, -2.0F, 14, 4, 4, 0.0F);
            this.bottom = new ModelRenderer(this, 0, 20);
            this.bottom.setRotationPoint(0.0F, 4.5F, -5.5F);
            this.bottom.addBox(-7.0F, -2.5F, -2.5F, 14, 5, 5, 0.0F);
        }
    }

    private static float lerp(int last, int now, float pt) {
        return (last + (now - last) * pt) / (180F / (float) Math.PI);
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
        // own base state: an opaque, depth-writing body drawn from both sides (with back-face culling the converted model
        // lost its outer faces at some view angles and looked see-through), whatever the previous tile renderer left
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glColor4f(1, 1, 1, 1);
        if (te instanceof wod.blbackport.block.BlockDungeonDoorCombination.Tile) {
            wod.blbackport.block.BlockDungeonDoorCombination.Tile c = (wod.blbackport.block.BlockDungeonDoorCombination.Tile) te;
            int f = te.getBlockMetadata();
            GL11.glPushMatrix();
            GL11.glTranslatef((float) x + 0.5F, (float) y + 0.5F, (float) z + 0.5F);
            GL11.glScalef(1F, -1F, -1F);
            switch (f) {
                case 2: GL11.glRotatef(180F, 0F, 1F, 0F); break;
                case 4: GL11.glRotatef(90F, 0F, 1F, 0F); break;
                case 5: GL11.glRotatef(-90F, 0F, 1F, 0F); break;
                default: break;
            }
            LAYER.top.rotateAngleX = LAYER.mid.rotateAngleX = LAYER.bottom.rotateAngleX = 0;
            float glow = 0.6F + 0.4F * (float) Math.sin((c.renderTicks + pt) * 0.08F);
            renderRune(this, LAYER.top, c.top_code, glow);
            renderRune(this, LAYER.mid, c.mid_code, glow);
            renderRune(this, LAYER.bottom, c.bottom_code, glow);
            GL11.glPopMatrix();
            GL11.glEnable(GL11.GL_CULL_FACE);
            return;
        }
        if (!(te instanceof BlockDungeonDoorRunes.Tile) || BlockDungeonDoorRunes.invisible(te.getBlockMetadata())) {
            GL11.glEnable(GL11.GL_CULL_FACE);
            return;
        }
        BlockDungeonDoorRunes.Tile tile = (BlockDungeonDoorRunes.Tile) te;
        int meta = te.getBlockMetadata();
        int facing = BlockDungeonDoorRunes.facing(meta);
        this.bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x + 0.5F, (float) y + 0.5F, (float) z + 0.5F);
        GL11.glScalef(1F, -1F, -1F);
        switch (facing) {
            case 2: GL11.glRotatef(180F, 0F, 1F, 0F); break;
            case 4: GL11.glRotatef(90F, 0F, 1F, 0F); break;
            case 5: GL11.glRotatef(-90F, 0F, 1F, 0F); break;
            default: break;
        }
        DOOR.render(tile, 0.0625F, pt);
        if (!tile.isMimic()) {
            GL11.glTranslatef(0F, 0.1375F * (tile.last_tick_slate_1_rotate + (tile.slate_1_rotate - tile.last_tick_slate_1_rotate) * pt) * 0.0625F,
                    0.275F * (tile.last_tick_recess_pos + (tile.recess_pos - tile.last_tick_recess_pos) * pt) * 0.0625F);
        }
        if (!tile.is_gate_entrance && !tile.hide_lock) {
            LAYER.top.rotateAngleX = lerp(tile.lastTickTopRotate, tile.top_rotate, pt);
            LAYER.mid.rotateAngleX = lerp(tile.lastTickMidRotate, tile.mid_rotate, pt);
            LAYER.bottom.rotateAngleX = lerp(tile.lastTickBottomRotate, tile.bottom_rotate, pt);
            float glow = 0.6F + 0.4F * (float) Math.sin((tile.renderTicks + pt) * 0.08F);
            renderRune(this, LAYER.top, tile.top_state_prev, glow);
            renderRune(this, LAYER.mid, tile.mid_state_prev, glow);
            renderRune(this, LAYER.bottom, tile.bottom_state_prev, glow);
        }
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static void renderRune(RenderDungeonDoorRunes r, ModelRenderer box, int state, float glow) {
        r.bindTexture(RUNES[state & 7]);
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GL11.glPushMatrix();
        GL11.glScalef(1.02F, 1.02F, 1.02F);
        // cutout pass with depth write (seen under shaderpacks too), then the additive glow
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-1F, -10F);
        box.render(0.0625F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glColor4f(1, 1, 1, glow * 0.6F);
        box.render(0.0625F);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) { return true; }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) { return true; }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        GL11.glPushMatrix();
        switch (type) {
            case EQUIPPED:
            case EQUIPPED_FIRST_PERSON: GL11.glTranslatef(0.5F, 1.0F, 0.5F); break;
            case INVENTORY: GL11.glTranslatef(0.0F, 0.35F, 0.0F); GL11.glScalef(0.4F, 0.4F, 0.4F); break;
            default: GL11.glTranslatef(0.0F, 0.6F, 0.0F); GL11.glScalef(0.5F, 0.5F, 0.5F); break;
        }
        GL11.glScalef(-1, -1, 1);
        DOOR.renderItem(0.0625F);
        GL11.glPopMatrix();
    }
}
