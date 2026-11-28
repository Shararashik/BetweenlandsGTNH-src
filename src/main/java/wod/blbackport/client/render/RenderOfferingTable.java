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
import org.lwjgl.opengl.GL11;
import wod.blbackport.block.OfferingTable;

/**
 * 0.133: what lies on an offering table (1.12 shows its ground item): the Sap Spit in the middle and the Spirit Fruit
 * beside it, flat on the table top (y 0.3125), as thin 2D items turned with the table. Opaque, no blending.
 */
@SideOnly(Side.CLIENT)
public class RenderOfferingTable extends TileEntitySpecialRenderer {

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) { // renderTileEntityAt
        OfferingTable.Tile t = (OfferingTable.Tile) te;
        ItemStack fuel = t.getStackInSlot(0), fruit = t.getStackInSlot(1);
        if (fuel == null && fruit == null) return;
        int facing = te.getBlockMetadata() & 3; // getBlockMetadata
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y + 0.3125D + 0.002D, z + 0.5D);
        GL11.glRotatef(-((facing + 2) & 3) * 90.0F, 0, 1, 0);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1, 1, 1, 1);
        if (fuel != null) this.flat(fuel, fruit == null ? 0.0F : -0.17F, 0.0F, 15.0F);
        if (fruit != null) this.flat(fruit, fuel == null ? 0.0F : 0.17F, 0.0F, -20.0F);
        GL11.glPopMatrix();
    }

    private void flat(ItemStack s, float ox, float oz, float yaw) {
        IIcon icon = s.getIconIndex(); // getIconIndex
        if (icon == null) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(s.getItemSpriteNumber() == 0 ? TextureMap.locationBlocksTexture : TextureMap.locationItemsTexture); // getItemSpriteNumber
        GL11.glPushMatrix();
        GL11.glTranslatef(ox, 0, oz);
        GL11.glRotatef(yaw, 0, 1, 0);
        GL11.glRotatef(90.0F, 1, 0, 0); // lie down
        float size = 0.32F;
        GL11.glScalef(size, size, size);
        GL11.glTranslatef(-0.5F, -0.5F, 0.0F);
        ItemRenderer.renderItemIn2D(Tessellator.instance, icon.getMaxU(), icon.getMinV(), icon.getMinU(), icon.getMaxV(),
                icon.getIconWidth(), icon.getIconHeight(), 0.0625F); // renderItemIn2D
        GL11.glPopMatrix();
    }
}
