package wod.blbackport.client.render;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;
import org.lwjgl.opengl.GL11;
import wod.blbackport.block.BlockLootUrn;
import wod.blbackport.block.BlockPebblePile;
import wod.blbackport.client.model.BlockModels;
import wod.blbackport.util.PosRandom;

/** Chunk renderer of the submod's baked 1.12 block models (land pebble piles, loot urns). */
@SideOnly(Side.CLIENT)
public class BakedBlockRenderer implements ISimpleBlockRenderingHandler {

    private final int id;

    public BakedBlockRenderer(int id) {
        this.id = id;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks renderer) {
        if (block instanceof wod.blbackport.block.IBakedBlock) {
            ((wod.blbackport.block.IBakedBlock) block).renderBakedInventory(meta);
            return;
        }
        if (block instanceof BlockLootUrn) {
            int v = (meta >> 2) & 3;
            GL11.glPushMatrix();
            GL11.glTranslatef(0.0F, 0.1F, 0.0F);
            BlockModels.urn(v).renderInventory(((BlockLootUrn) block).sheets[Math.min(v, 2)], 180.0F);
            GL11.glPopMatrix();
        } else if (block instanceof wod.blbackport.block.BlockSimulacrum) {
            wod.blbackport.block.BlockSimulacrum s = (wod.blbackport.block.BlockSimulacrum) block;
            int v = Math.min((meta >> 2) & 3, 2);
            GL11.glPushMatrix();
            GL11.glScalef(0.9F, 0.9F, 0.9F);
            BlockModels.simulacrum(s.kind, v).renderInventory(s.sheets[v], 180.0F);
            GL11.glPopMatrix();
        } else if (block instanceof BlockPebblePile) {
            GL11.glPushMatrix();
            GL11.glScalef(1.6F, 1.6F, 1.6F);
            BlockModels.pebblePile(meta).renderInventory(((BlockPebblePile) block).sheet, 0.0F);
            GL11.glPopMatrix();
        }
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks renderer) {
        if (renderer.overrideBlockTexture != null) return false; // overrideBlockTexture: no breaking overlay on the model
        int meta = world.getBlockMetadata(x, y, z);
        Tessellator t = Tessellator.instance;
        int light = block.getMixedBrightnessForBlock(world, x, y, z); // getMixedBrightnessForBlock
        if (block instanceof wod.blbackport.block.IBakedBlock) return ((wod.blbackport.block.IBakedBlock) block).renderBaked(world, x, y, z, meta, light);
        if (block instanceof BlockPebblePile) {
            float[] o = BlockPebblePile.offset(x, z);
            BlockModels.pebblePile(meta).renderWorld(t, ((BlockPebblePile) block).sheet, x + o[0], y, z + o[1],
                    BlockModels.randomQuarterTurn(x, y, z), light, 1.0F, 1.0F, 1.0F);
            return true;
        }
        if (block instanceof wod.blbackport.block.BlockSimulacrum) {
            wod.blbackport.block.BlockSimulacrum s = (wod.blbackport.block.BlockSimulacrum) block;
            int v = Math.min((meta >> 2) & 3, 2);
            // 1.12 blockstate: north y 0, east 90, south 180, west 270 (meta facing = horizontal index S 0, W 1, N 2, E 3)
            float yaw = (((meta & 3) + 2) & 3) * 90.0F;
            BlockModels.simulacrum(s.kind, v).renderWorld(t, s.sheets[v], x, y, z, yaw, light, 1.0F, 1.0F, 1.0F);
            return true;
        }
        if (block instanceof BlockLootUrn) {
            int v = Math.min((meta >> 2) & 3, 2);
            float[] o = BlockPebblePile.offset(x, z);
            // 1.12 blockstate: per facing the plain model or one turned 15 degrees, equally weighted
            float yaw = (meta & 3) * 90.0F + (PosRandom.weighted(x, y, z, 2) == 0 ? 0.0F : ((meta & 1) == 0 ? 15.0F : -15.0F));
            BlockModels.urn(v).renderWorld(t, ((BlockLootUrn) block).sheets[v], x + o[0], y, z + o[1], yaw, light, 1.0F, 1.0F, 1.0F);
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return id;
    }
}
