package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockMothHouse;
import wod.blbackport.client.model.block.ModelMothHouse;

/**
 * Port of the 3.9.6 RenderMothHouse: the 1.12 model, texture mothhouse_0..3 by the amount of silk, turned by the facing
 * (S 180, N 0, E 90, W -90 degrees), 0.38 toward the wall when hung; within 16 blocks the grubs in it (up to 6, the
 * 1.12 positions and angles; here the flat item icon) while it still makes silk. Opaque (no blending). Also the item.
 */
@SideOnly(Side.CLIENT)
public class RenderMothHouse extends TileEntitySpecialRenderer implements IItemRenderer {

    private static final ModelMothHouse MODEL = new ModelMothHouse();
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[4];

    static {
        for (int i = 0; i < 4; i++) TEXTURES[i] = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/blocks/silk/mothhouse_" + i + ".png");
    }

    // 1.12 renderGrubs: grub n (1..6): translate (in the 0.15 scale), rotation Z, extra 180 Y
    private static final double[][] GRUBS = {
        {0.5D, 7.5D, 0.4D, -20, 0}, {-1.0D, 8.0D, 0.4D, 5, 1}, {0.3D, 8.6D, 0.4D, -75, 1},
        {1.1D, 6.8D, 0.4D, -8, 1}, {-0.5D, 6.2D, 0.4D, -80, 0}, {0.5D, 5.8D, 0.4D, 10, 0}};

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) { // renderTileEntityAt
        int meta = te.getBlockMetadata(); // getBlockMetadata
        BlockMothHouse.Tile tile = te instanceof BlockMothHouse.Tile ? (BlockMothHouse.Tile) te : null;
        int stage = tile == null ? 0 : Math.max(0, Math.min(3, tile.getSilkRenderStage()));
        this.bindTexture(TEXTURES[stage]); // bindTexture
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glTranslatef((float) x + 0.5F, (float) y + 1.5F, (float) z + 0.5F);
        GL11.glScalef(1, -1, -1);
        switch (BlockMothHouse.facing(meta)) {
            case 0: GL11.glRotatef(180, 0, 1, 0); break; // S
            case 3: GL11.glRotatef(90, 0, 1, 0); break; // E
            case 1: GL11.glRotatef(-90, 0, 1, 0); break; // W
            default: break; // N
        }
        if (BlockMothHouse.onWall(meta)) GL11.glTranslatef(0, 0, 0.38F);
        MODEL.render();
        if (tile != null && !tile.isSilkProductionFinished() && tile.grubs() > 0
                && Minecraft.getMinecraft().thePlayer != null
                && Minecraft.getMinecraft().thePlayer.getDistanceSq(te.xCoord + 0.5D, te.yCoord + 0.5D, te.zCoord + 0.5D) < 256.0D) {
            this.renderGrubs(tile.getStackInSlot(BlockMothHouse.Tile.SLOT_GRUBS));
        }
        GL11.glPopMatrix();
    }

    private void renderGrubs(ItemStack grubs) {
        IIcon icon = grubs.getIconIndex(); // getIconIndex
        if (icon == null) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationItemsTexture); // items atlas
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        int n = Math.min(6, grubs.stackSize);
        for (int i = 0; i < n; i++) {
            double[] g = GRUBS[i];
            GL11.glPushMatrix();
            GL11.glScaled(0.15D, 0.15D, 0.15D);
            GL11.glTranslated(g[0], g[1], g[2]);
            GL11.glRotatef((float) g[3], 0, 0, 1);
            if (g[4] != 0) GL11.glRotatef(180, 0, 1, 0);
            GL11.glRotatef(180, 1, 0, 0);
            GL11.glTranslatef(-0.5F, -0.5F, 0.03125F); // 1.12 item model centred on its origin
            ItemRenderer.renderItemIn2D(Tessellator.instance, icon.getMaxU(), icon.getMinV(), icon.getMinU(), icon.getMaxV(),
                    icon.getIconWidth(), icon.getIconHeight(), 0.0625F); // renderItemIn2D
            GL11.glPopMatrix();
        }
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
    }

    // ------------------------------------------------------------------------------------------- item

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) { return true; }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) { return true; }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURES[0]);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
        switch (type) {
            case INVENTORY: GL11.glScalef(1.1F, 1.1F, 1.1F); break;
            case ENTITY: GL11.glTranslatef(0, -0.5F, 0); break;
            default: GL11.glTranslatef(0.5F, 0.5F, 0.5F); break; // equipped: the item frame is the block 0..1
        }
        GL11.glTranslatef(0, 1.0F, 0);
        GL11.glScalef(1, -1, -1);
        GL11.glRotatef(180, 0, 1, 0);
        MODEL.render();
        GL11.glPopMatrix();
    }
}
