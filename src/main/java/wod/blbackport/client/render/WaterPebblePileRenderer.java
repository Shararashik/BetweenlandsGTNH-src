package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import thebetweenlands.client.render.block.water.IWaterRenderer;
import wod.blbackport.block.BlockPebblePileWater;
import wod.blbackport.client.model.BlockModels;

/** Special renderer of the underwater pebble pile; BL's BlockSwampWaterRenderer draws the water after it. */
@SideOnly(Side.CLIENT)
public class WaterPebblePileRenderer implements IWaterRenderer {

    private final BlockPebblePileWater block;

    public WaterPebblePileRenderer(BlockPebblePileWater block) {
        this.block = block;
    }

    @Override
    public void renderInventoryBlock(Block b, int meta, int modelId, RenderBlocks renderer) {
        BlockModels.pebblePile(meta).renderInventory(block.sheet, 0.0F);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block b, int modelId, RenderBlocks renderer) {
        int meta = world.getBlockMetadata(x, y, z);
        BlockModels.pebblePile(meta).renderWorld(Tessellator.instance, block.sheet, x, y, z,
                BlockModels.randomQuarterTurn(x, y, z), b.getMixedBrightnessForBlock(world, x, y, z), 1.0F, 1.0F, 1.0F);
        return true;
    }

    @Override
    public IIcon getIcon() {
        return block.sheet;
    }
}
