package wod.blbackport.block;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 BlockMudBricksClimbable: mud bricks with wooden rungs on one side, a ladder (meta = horizontal
 * facing of the rungs, S 0, W 1, N 2, E 3, toward the player who placed it). The 1.12 model: the brick box ends 2 px
 * before the rung side (front texture mud_bricks_climbable_front), 8 rungs of 1 px stick out 2 px; here the rungs are
 * boxes drawn with the rotten bark texture. Collision 0.99 deep on the rung side (1.12), hardness 0.4, drops 1 itself.
 */
public class BlockMudBricksClimbable extends Block {

    public static int renderId = -1;
    // rungs of the 1.12 model for facing south: x from, y from, x to, y to (px), z 14..16
    private static final int[][] RUNGS = {{4, 14, 14, 15}, {3, 10, 15, 11}, {2, 5, 13, 6}, {2, 2, 14, 3}, {2, 9, 14, 10}, {1, 6, 14, 7}, {3, 1, 15, 2}, {2, 13, 14, 14}};
    @SideOnly(Side.CLIENT)
    private IIcon bricks, front, bark;

    public BlockMudBricksClimbable() {
        super(Material.rock);
        this.setHardness(0.4F);
        this.setStepSound(Block.soundTypeStone);
        this.setLightOpacity(191); // setLightOpacity
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".mudBricksClimbable");
        this.setCreativeTab(BLCreativeTabs.blocks);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.bricks = reg.registerIcon("thebetweenlands:mudBrick");
        this.front = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/mud_bricks_climbable_front");
        this.bark = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/rotten_bark_rotated");
        this.blockIcon = this.bricks;
    }

    private static int sideOf(int facing) { return new int[]{3, 4, 2, 5}[facing & 3]; } // ForgeDirection of the rung side

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == sideOf(meta) ? this.front : this.bricks;
    }

    @Override
    public boolean isOpaqueCube() { return false; }

    @Override
    public boolean renderAsNormalBlock() { return false; }

    @Override
    public int getRenderType() { return renderId; }

    @Override
    public boolean isLadder(IBlockAccess w, int x, int y, int z, EntityLivingBase e) { return true; }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack stack) {
        int dir = MathHelper.floor_double(e.rotationYaw * 4.0F / 360.0F + 0.5D) & 3; // the player looks S 0, W 1, N 2, E 3
        w.setBlockMetadataWithNotify(x, y, z, (dir + 2) & 3, 2); // rungs toward the player
    }

    /** Box in block units turned from the south-facing model to the facing. */
    static float[] turn(int facing, float x0, float y0, float z0, float x1, float y1, float z1) {
        switch (facing & 3) {
            case 2: return new float[]{1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0};       // north
            case 1: return new float[]{1 - z1, y0, x0, 1 - z0, y1, x1};               // west
            case 3: return new float[]{z0, y0, 1 - x1, z1, y1, 1 - x0};               // east
            default: return new float[]{x0, y0, z0, x1, y1, z1};                      // south
        }
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) {
        float[] b = turn(w.getBlockMetadata(x, y, z), 0, 0, 0, 1, 1, 0.99F);
        this.setBlockBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    @Override
    public void setBlockBoundsForItemRender() { this.setBlockBounds(0, 0, 0, 1, 1, 1); } // setBlockBoundsForItemRender

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void addCollisionBoxesToList(World w, int x, int y, int z, AxisAlignedBB mask, List list, Entity e) { // addCollisionBoxesToList
        this.setBlockBoundsBasedOnState(w, x, y, z);
        super.addCollisionBoxesToList(w, x, y, z, mask, list, e);
        this.setBlockBounds(0, 0, 0, 1, 1, 1);
    }

    @Override
    public int damageDropped(int meta) { return 0; }

    @Override
    public int quantityDropped(Random r) { return 1; }

    /** ISBRH: the brick box (14 px deep) with the front texture on the rung side, then the rungs. */
    @SideOnly(Side.CLIENT)
    public static class Renderer implements ISimpleBlockRenderingHandler {
        @Override
        public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks r) {
            // a plain cube drawn face by face (renderBlockAsItem would call this handler again: StackOverflowError)
            net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
            block.setBlockBoundsForItemRender();
            r.setRenderBoundsFromBlock(block); // setRenderBoundsFromBlock
            org.lwjgl.opengl.GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
            t.startDrawingQuads(); t.setNormal(0F, -1F, 0F); r.renderFaceYNeg(block, 0, 0, 0, r.getBlockIconFromSideAndMetadata(block, 0, 0)); t.draw();
            t.startDrawingQuads(); t.setNormal(0F, 1F, 0F); r.renderFaceYPos(block, 0, 0, 0, r.getBlockIconFromSideAndMetadata(block, 1, 0)); t.draw();
            t.startDrawingQuads(); t.setNormal(0F, 0F, -1F); r.renderFaceZNeg(block, 0, 0, 0, r.getBlockIconFromSideAndMetadata(block, 2, 0)); t.draw();
            t.startDrawingQuads(); t.setNormal(0F, 0F, 1F); r.renderFaceZPos(block, 0, 0, 0, r.getBlockIconFromSideAndMetadata(block, 3, 0)); t.draw();
            t.startDrawingQuads(); t.setNormal(-1F, 0F, 0F); r.renderFaceXNeg(block, 0, 0, 0, r.getBlockIconFromSideAndMetadata(block, 4, 0)); t.draw();
            t.startDrawingQuads(); t.setNormal(1F, 0F, 0F); r.renderFaceXPos(block, 0, 0, 0, r.getBlockIconFromSideAndMetadata(block, 5, 0)); t.draw();
            org.lwjgl.opengl.GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        }

        @Override
        public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int modelId, RenderBlocks r) {
            BlockMudBricksClimbable b = (BlockMudBricksClimbable) block;
            int meta = w.getBlockMetadata(x, y, z);
            float[] main = turn(meta, 0, 0, 0, 1, 1, 14 / 16F);
            r.setRenderBounds(main[0], main[1], main[2], main[3], main[4], main[5]); // setRenderBounds
            r.renderStandardBlock(block, x, y, z); // renderStandardBlock
            if (r.overrideBlockTexture == null) r.setOverrideBlockTexture(b.bark); // setOverrideBlockTexture
            for (int[] g : RUNGS) {
                float[] box = turn(meta, g[0] / 16F, g[1] / 16F, 14 / 16F, g[2] / 16F, g[3] / 16F, 1);
                r.setRenderBounds(box[0], box[1], box[2], box[3], box[4], box[5]);
                r.renderStandardBlock(block, x, y, z);
            }
            if (r.overrideBlockTexture == b.bark) r.clearOverrideBlockTexture(); // clearOverrideBlockTexture
            r.setRenderBounds(0, 0, 0, 1, 1, 1);
            return true;
        }

        @Override
        public boolean shouldRender3DInInventory(int modelId) { return true; }

        @Override
        public int getRenderId() { return renderId; }
    }
}
