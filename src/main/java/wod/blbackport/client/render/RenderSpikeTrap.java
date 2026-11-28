package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockSpikeTrap;
import wod.blbackport.client.model.block.ModelSpikeBlock;

/**
 * Port of the 1.12 RenderSpikeTrap: when the trap is armed (type 1) the active top as a quad just over the facing side;
 * while the spikes are out, ModelSpikeBlock turned to the facing and moved out by the animation, lit like the block in
 * front.
 */
@SideOnly(Side.CLIENT)
public class RenderSpikeTrap extends TileEntitySpecialRenderer {

    private static final ModelSpikeBlock MODEL = new ModelSpikeBlock();
    private static final ResourceLocation SPIKES_1 = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/blocks/mud_dungeon/spike_block_spikes_1.png");
    private static final ResourceLocation SPIKES_2 = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/blocks/mud_dungeon/spike_block_spikes_2.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) { // renderTileEntityAt
        if (!(te instanceof BlockSpikeTrap.Tile) || !(te.getBlockType() instanceof BlockSpikeTrap)) return;
        BlockSpikeTrap.Tile tile = (BlockSpikeTrap.Tile) te;
        BlockSpikeTrap block = (BlockSpikeTrap) te.getBlockType();
        int facing = te.getBlockMetadata();
        if (facing > 5) facing = 1;
        int[][] dir = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
        int lx = te.xCoord + dir[facing][0], ly = te.yCoord + dir[facing][1], lz = te.zCoord + dir[facing][2];
        int light = te.getWorldObj().getLightBrightnessForSkyBlocks(lx, ly, lz, 0); // getLightBrightnessForSkyBlocks
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536); // setLightmapTextureCoords
        GL11.glColor4f(1, 1, 1, 1);
        if (tile.type != 0 && block.activeTop != null) {
            this.bindTexture(TextureMap.locationBlocksTexture); // block atlas
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            orient(facing);
            RenderHelper.disableStandardItemLighting(); // disableStandardItemLighting
            IIcon i = block.activeTop;
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setBrightness(light);
            t.addVertexWithUV(-0.5, 0.5016, -0.5, i.getMinU(), i.getMinV());
            t.addVertexWithUV(-0.5, 0.5016, 0.5, i.getMinU(), i.getMaxV());
            t.addVertexWithUV(0.5, 0.5016, 0.5, i.getMaxU(), i.getMaxV());
            t.addVertexWithUV(0.5, 0.5016, -0.5, i.getMaxU(), i.getMinV());
            t.draw();
            RenderHelper.enableStandardItemLighting(); // enableStandardItemLighting
            GL11.glPopMatrix();
        }
        float anim = tile.prevAnimationTicks + (tile.animationTicks - tile.prevAnimationTicks) * pt;
        if (anim > 0) {
            this.bindTexture(block.tiles ? SPIKES_2 : SPIKES_1);
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            orient(facing);
            GL11.glScalef(-1, -1, 1);
            GL11.glTranslatef(0, -1, 0);
            GL11.glDisable(GL11.GL_CULL_FACE);
            MODEL.renderSpikes(anim);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
        }
    }

    /** Turns +y (the model's up) to the facing (ForgeDirection index). */
    private static void orient(int facing) {
        switch (facing) {
            case 0: GL11.glRotatef(180, 1, 0, 0); break;
            case 2: GL11.glRotatef(-90, 1, 0, 0); break;
            case 3: GL11.glRotatef(90, 1, 0, 0); break;
            case 4: GL11.glRotatef(90, 0, 0, 1); break;
            case 5: GL11.glRotatef(-90, 0, 0, 1); break;
            default: break;
        }
    }
}
