package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import thebetweenlands.client.render.block.water.IWaterRenderer;
import wod.blbackport.block.BlockBarnacle;
import wod.blbackport.client.model.BlockModels;

/** Special renderer of the barnacle clusters; BL's BlockSwampWaterRenderer draws the water after it. */
@SideOnly(Side.CLIENT)
public class WaterBarnacleRenderer implements IWaterRenderer {

    private final BlockBarnacle block;

    public WaterBarnacleRenderer(BlockBarnacle block) {
        this.block = block;
    }

    @Override
    public void renderInventoryBlock(Block b, int meta, int modelId, RenderBlocks renderer) {
        int stage = block.stage(meta);
        BlockModels.barnacle(stage).renderInventory(BlockBarnacle.sheets[stage], 0.0F);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block b, int modelId, RenderBlocks renderer) {
        int meta = world.getBlockMetadata(x, y, z);
        int stage = block.stage(meta);
        BlockModels.barnacle(stage).renderAttached(Tessellator.instance, BlockBarnacle.sheets[stage], x, y, z,
                BlockBarnacle.attachSide(meta), 0.0F, b.getMixedBrightnessForBlock(world, x, y, z));
        return true;
    }

    @Override
    public IIcon getIcon() {
        return BlockBarnacle.sheets[block.stage(0)];
    }
}
