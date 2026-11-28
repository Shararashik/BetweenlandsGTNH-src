package wod.blbackport.client.render;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import wod.blbackport.block.BlockSpiritTreeLeaves;

/**
 * Block models of the 1.12 spirit tree leaves: two diagonal planes (drawCrossedSquares) and four double-sided side
 * planes at the block edge (top) or 0.2 px inside (middle, bottom), plus for the top a lid at y 1 (top_top up, the side
 * texture down). Outer faces are culled against solid neighbours like the 1.12 cullface; shading 0.8 / 0.6 / 1 / 0.5.
 * In the inventory the block is a flat icon.
 */
@SideOnly(Side.CLIENT)
public class SpiritLeavesRenderer implements ISimpleBlockRenderingHandler {

    private final int renderId;

    public SpiritLeavesRenderer(int renderId) {
        this.renderId = renderId;
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks renderer) {
        BlockSpiritTreeLeaves leaves = (BlockSpiritTreeLeaves) block;
        Tessellator t = Tessellator.instance;
        IIcon icon = renderer.getBlockIcon(block); // getBlockIconFromSide... (block icon, respects override)
        if (renderer.hasOverrideBlockTexture()) icon = renderer.overrideBlockTexture; // hasOverrideBlockTexture (breaking)
        t.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z)); // setBrightness(getMixedBrightnessForBlock)
        t.setColorOpaque_F(1.0F, 1.0F, 1.0F); // setColorOpaque_F
        renderer.drawCrossedSquares(icon, x, y, z, 1.0F); // drawCrossedSquares
        double in = leaves.type == BlockSpiritTreeLeaves.TOP ? 0.0D : 0.2D / 16.0D;
        double u0 = icon.getMinU(), u1 = icon.getMaxU(), v0 = icon.getMinV(), v1 = icon.getMaxV();
        boolean all = renderer.renderAllFaces; // renderAllFaces
        // north (z = in) and south (z = 1 - in)
        if (all || block.shouldSideBeRendered(world, x, y, z - 1, 2)) {
            t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
            quadZ(t, x, y, z + in, u0, u1, v0, v1);
        }
        if (all || block.shouldSideBeRendered(world, x, y, z + 1, 3)) {
            t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
            quadZ(t, x, y, z + 1 - in, u0, u1, v0, v1);
        }
        if (all || block.shouldSideBeRendered(world, x - 1, y, z, 4)) {
            t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
            quadX(t, x + in, y, z, u0, u1, v0, v1);
        }
        if (all || block.shouldSideBeRendered(world, x + 1, y, z, 5)) {
            t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
            quadX(t, x + 1 - in, y, z, u0, u1, v0, v1);
        }
        if (leaves.type == BlockSpiritTreeLeaves.TOP && (all || block.shouldSideBeRendered(world, x, y + 1, z, 1))) {
            IIcon top = renderer.hasOverrideBlockTexture() ? icon : leaves.topIcon;
            double tu0 = top.getMinU(), tu1 = top.getMaxU(), tv0 = top.getMinV(), tv1 = top.getMaxV();
            double yy = y + 1;
            t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
            t.addVertexWithUV(x, yy, z, tu0, tv0);
            t.addVertexWithUV(x, yy, z + 1, tu0, tv1);
            t.addVertexWithUV(x + 1, yy, z + 1, tu1, tv1);
            t.addVertexWithUV(x + 1, yy, z, tu1, tv0);
            t.setColorOpaque_F(0.5F, 0.5F, 0.5F);
            t.addVertexWithUV(x, yy, z, u0, v0);
            t.addVertexWithUV(x + 1, yy, z, u1, v0);
            t.addVertexWithUV(x + 1, yy, z + 1, u1, v1);
            t.addVertexWithUV(x, yy, z + 1, u0, v1);
        }
        return true;
    }

    /** A plane at z, both sides. */
    private static void quadZ(Tessellator t, double x, double y, double z, double u0, double u1, double v0, double v1) {
        t.addVertexWithUV(x, y + 1, z, u0, v0); // addVertexWithUV
        t.addVertexWithUV(x + 1, y + 1, z, u1, v0);
        t.addVertexWithUV(x + 1, y, z, u1, v1);
        t.addVertexWithUV(x, y, z, u0, v1);
        t.addVertexWithUV(x, y, z, u0, v1);
        t.addVertexWithUV(x + 1, y, z, u1, v1);
        t.addVertexWithUV(x + 1, y + 1, z, u1, v0);
        t.addVertexWithUV(x, y + 1, z, u0, v0);
    }

    /** A plane at x, both sides. */
    private static void quadX(Tessellator t, double x, double y, double z, double u0, double u1, double v0, double v1) {
        t.addVertexWithUV(x, y + 1, z, u0, v0);
        t.addVertexWithUV(x, y + 1, z + 1, u1, v0);
        t.addVertexWithUV(x, y, z + 1, u1, v1);
        t.addVertexWithUV(x, y, z, u0, v1);
        t.addVertexWithUV(x, y, z, u0, v1);
        t.addVertexWithUV(x, y, z + 1, u1, v1);
        t.addVertexWithUV(x, y + 1, z + 1, u1, v0);
        t.addVertexWithUV(x, y + 1, z, u0, v0);
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return false;
    }

    @Override
    public int getRenderId() {
        return this.renderId;
    }
}
