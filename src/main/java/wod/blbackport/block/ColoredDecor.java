package wod.blbackport.block;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBreakable;
import net.minecraft.block.BlockPane;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlockWithMetadata;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.BlockBLStairs;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.content.BackportStone;
import wod.blbackport.content.Dyes;
import wod.blbackport.content.Silk;

/**
 * 3.9.6 decor, part 1: blocks coloured with the Betweenlands dyes (meta = EnumBLDyeColor, see Dyes).
 * - Filtered silt (author: 8 silt around a silk thread -> 8; 1.12 filters silt in the Crab Pot, not ported) smelts into
 *   filtered silt glass; 16 stained filtered silt glasses; filtered silt glass pane (6 -> 16). The glass uses the plain
 *   texture of the 1.12 connected set (filtered_silt_glass_0), translucent pass, glass breaking (drops only with silk
 *   touch). 1.12 jar not ported.
 * - Reed mat (3 swamp reed rope -> 1, 2 px) and 16 coloured reed mats (coloured -> plain by crafting it alone). The 1.12
 *   seat (sitting on a mat) is not ported.
 * - Samite in 16 colours (wool-like; 9 silk thread -> champagne samite, samite -> 9 silk thread) and samite canvas
 *   panels (stick / stick samite stick / stick -> 4): a 2 px samite sheet in a weedwood frame, turned to the placer
 *   (two blocks, as 1.12 samite_canvas_panel and samite_canvas_panel_rotated).
 * - 16 stained mud brick shingles with stairs and slabs (1.12: no stained walls).
 * Dyeing as 1.12 (RecipeStainedGlass etc.): 8 plain blocks around a dye -> 8 coloured (samite: any samite), the bowl
 * stays in the grid.
 */
public final class ColoredDecor {

    public static Block filteredSilt, filteredSiltGlass, filteredSiltGlassStained, filteredSiltGlassPane;
    public static Block reedMat, reedMatColored, samite, canvasPanel, canvasPanelRotated, shinglesStained;
    public static Block[] shingleStairs = new Block[16], shingleSlabs = new Block[16];
    public static int canvasRenderId = -1;

    private ColoredDecor() {}

    public static void register() {
        String m = WoDBetweenlandsBackport.MODID;
        filteredSilt = GameRegistry.registerBlock(new Simple(Material.sand, "filteredSilt", "filtered_silt", 0.5F, Block.soundTypeGravel), "filteredSilt");
        filteredSiltGlass = GameRegistry.registerBlock(new Glass("filteredSiltGlass", false), "filteredSiltGlass");
        filteredSiltGlassStained = GameRegistry.registerBlock(new Glass("filteredSiltGlassStained", true), Colored.Item.class, "filteredSiltGlassStained");
        filteredSiltGlassPane = GameRegistry.registerBlock(new Pane(), "filteredSiltGlassPane");
        reedMat = GameRegistry.registerBlock(new ReedMat(false), "reedMat");
        reedMatColored = GameRegistry.registerBlock(new ReedMat(true), Colored.Item.class, "reedMatColored");
        samite = GameRegistry.registerBlock(new Colored(Material.cloth, "samite", "samite_", 0.8F, Block.soundTypeCloth), Colored.Item.class, "samite");
        canvasPanel = GameRegistry.registerBlock(new CanvasPanel(false), CanvasPanel.Item.class, "samiteCanvasPanel");
        canvasPanelRotated = GameRegistry.registerBlock(new CanvasPanel(true), Colored.Item.class, "samiteCanvasPanelRotated");
        shinglesStained = GameRegistry.registerBlock(new Colored(Material.rock, "mudBrickShingleStained", "mud_brick_shingles_stained_", 1.5F, Block.soundTypeStone)
                .setResistance(10.0F), Colored.Item.class, "mudBrickShingleStained");
        for (int c = 0; c < 16; c++) {
            Block[] sh = BackportStone.stairsAndSlab("mudBrickShingle" + Character.toUpperCase(Dyes.NAMES[c].charAt(0)) + Dyes.NAMES[c].substring(1), shinglesStained, c);
            shingleStairs[c] = sh[0];
            shingleSlabs[c] = sh[1];
        }
    }

    public static void recipes() {
        ItemStack thread = new ItemStack(Silk.silkThread);
        GameRegistry.addRecipe(new ItemStack(filteredSilt, 8), "SSS", "STS", "SSS", 'S', BLBlockRegistry.silt, 'T', thread);
        GameRegistry.addSmelting(filteredSilt, new ItemStack(filteredSiltGlass), 0.1F);
        GameRegistry.addRecipe(new ItemStack(filteredSiltGlassPane, 16), "xxx", "xxx", 'x', filteredSiltGlass);
        GameRegistry.addRecipe(new ItemStack(reedMat), "xxx", 'x', thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, 1));
        GameRegistry.addShapelessRecipe(new ItemStack(reedMat), new ItemStack(reedMatColored, 1, 32767));
        GameRegistry.addRecipe(new ItemStack(samite, 1, Dyes.CHAMPAGNE), "xxx", "xxx", "xxx", 'x', thread);
        GameRegistry.addShapelessRecipe(new ItemStack(Silk.silkThread, 9), new ItemStack(samite, 1, 32767));
        ItemStack stick = thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1);
        for (int c = 0; c < 16; c++) {
            ItemStack d = Dyes.dye(c);
            GameRegistry.addRecipe(new ItemStack(filteredSiltGlassStained, 8, c), "xxx", "xdx", "xxx", 'x', filteredSiltGlass, 'd', d);
            GameRegistry.addRecipe(new ItemStack(reedMatColored, 8, c), "xxx", "xdx", "xxx", 'x', reedMat, 'd', d);
            GameRegistry.addRecipe(new ItemStack(samite, 8, c), "xxx", "xdx", "xxx", 'x', new ItemStack(samite, 1, 32767), 'd', d);
            GameRegistry.addRecipe(new ItemStack(shinglesStained, 8, c), "xxx", "xdx", "xxx", 'x', BackportStone.mudBrickShingles, 'd', d);
            GameRegistry.addRecipe(new ItemStack(canvasPanel, 4, c), " s ", "sxs", " s ", 's', stick, 'x', new ItemStack(samite, 1, c));
        }
    }

    // ------------------------------------------------------------------------------------------------ blocks

    public static class Simple extends Block {
        private final String tex;

        public Simple(Material mat, String name, String tex, float hardness, Block.SoundType sound) {
            super(mat);
            this.tex = tex;
            this.setHardness(hardness);
            this.setStepSound(sound);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) { this.blockIcon = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":decor/" + this.tex); }
    }

    /** 16 colours by meta, texture prefix + colour. */
    public static class Colored extends Block {
        protected final String prefix;
        @SideOnly(Side.CLIENT)
        protected IIcon[] icons;

        public Colored(Material mat, String name, String prefix, float hardness, Block.SoundType sound) {
            super(mat);
            this.prefix = prefix;
            this.setHardness(hardness);
            this.setStepSound(sound);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public int damageDropped(int meta) { return meta & 15; } // damageDropped

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.icons = new IIcon[16];
            for (int i = 0; i < 16; i++) this.icons[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":decor/" + this.prefix + Dyes.COLORS[i]);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) { return this.icons[meta & 15]; }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubBlocks(net.minecraft.item.Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < 16; i++) list.add(new ItemStack(item, 1, i));
        }

        /** Item with the colour name: tile.<name>.<colour>.name. */
        public static class Item extends ItemBlockWithMetadata {
            public Item(Block b) { super(b, b); }

            @Override
            public String getUnlocalizedName(ItemStack s) {
                return this.field_150939_a.getUnlocalizedName() + "." + Dyes.NAMES[s.getItemDamage() & 15];
            }
        }
    }

    public static class Glass extends BlockBreakable {
        private final boolean stained;
        @SideOnly(Side.CLIENT)
        private IIcon[] icons;

        public Glass(String name, boolean stained) {
            super("glass", Material.glass, false);
            this.stained = stained;
            this.setHardness(0.3F);
            this.setStepSound(Block.soundTypeGlass);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public int quantityDropped(Random r) { return 0; } // quantityDropped: silk touch only, like glass

        @Override
        protected boolean canSilkHarvest() { return true; } // canSilkHarvest

        @Override
        public int damageDropped(int meta) { return this.stained ? meta & 15 : 0; }

        @Override
        public int getRenderBlockPass() { return 1; } // translucent

        @Override
        public boolean renderAsNormalBlock() { return false; }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            String d = WoDBetweenlandsBackport.MODID + ":decor/";
            this.icons = new IIcon[this.stained ? 16 : 1];
            for (int i = 0; i < this.icons.length; i++) {
                this.icons[i] = reg.registerIcon(d + (this.stained ? "filtered_silt_glass_stained_" + Dyes.COLORS[i] + "_0" : "filtered_silt_glass_0"));
            }
            this.blockIcon = this.icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) { return this.icons[this.stained ? meta & 15 : 0]; }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubBlocks(net.minecraft.item.Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < (this.stained ? 16 : 1); i++) list.add(new ItemStack(item, 1, i));
        }
    }

    public static class Pane extends BlockPane {
        public Pane() {
            super(WoDBetweenlandsBackport.MODID + ":decor/filtered_silt_glass_0", WoDBetweenlandsBackport.MODID + ":decor/filtered_silt_glass_0", Material.glass, false);
            this.setHardness(0.3F);
            this.setStepSound(Block.soundTypeGlass);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".filteredSiltGlassPane");
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public int getRenderBlockPass() { return 1; }
    }

    /** 1.12 BlockReedMat: a 2 px mat (hardness 0.2, resistance 5). */
    public static class ReedMat extends Colored {
        private final boolean colored;

        public ReedMat(boolean colored) {
            super(Material.cloth, colored ? "reedMatColored" : "reedMat", "reed_mat_colored_", 0.2F, Block.soundTypeGrass);
            this.colored = colored;
            this.setResistance(5.0F);
            this.setBlockBounds(0, 0, 0, 1, 0.125F, 1);
        }

        @Override
        public boolean isOpaqueCube() { return false; }

        @Override
        public boolean renderAsNormalBlock() { return false; }

        @Override
        public int damageDropped(int meta) { return this.colored ? meta & 15 : 0; }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int side) { // shouldSideBeRendered
            return side == 1 || super.shouldSideBeRendered(w, x, y, z, side);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            if (this.colored) {
                super.registerBlockIcons(reg);
            } else {
                this.icons = new IIcon[]{reg.registerIcon(WoDBetweenlandsBackport.MODID + ":decor/reed_mat")};
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) { return this.icons[this.colored ? meta & 15 : 0]; }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubBlocks(net.minecraft.item.Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < (this.colored ? 16 : 1); i++) list.add(new ItemStack(item, 1, i));
        }
    }

    /**
     * 1.12 samite canvas panel: a 2 px samite sheet (x 7..9, full height and width) in a weedwood frame (two uprights, two
     * cross bars). The rotated one is turned 90 degrees (sheet along x).
     */
    public static class CanvasPanel extends Colored {
        public final boolean rotated;

        public CanvasPanel(boolean rotated) {
            super(Material.cloth, "samiteCanvasPanel", "samite_", 0.8F, Block.soundTypeCloth);
            this.rotated = rotated;
            if (rotated) this.setCreativeTab(null);
            if (rotated) this.setBlockBounds(0, 0, 7 / 16F, 1, 1, 9 / 16F);
            else this.setBlockBounds(6 / 16F, 0, 0, 10 / 16F, 1, 1);
        }

        @Override
        public boolean isOpaqueCube() { return false; }

        @Override
        public boolean renderAsNormalBlock() { return false; }

        @Override
        public int getRenderType() { return canvasRenderId; }

        @Override
        public net.minecraft.item.Item getItemDropped(int meta, Random r, int fortune) { // drop the unrotated item
            return net.minecraft.item.Item.getItemFromBlock(canvasPanel);
        }

        @Override
        public ItemStack getPickBlock(net.minecraft.util.MovingObjectPosition t, World w, int x, int y, int z) {
            return new ItemStack(canvasPanel, 1, w.getBlockMetadata(x, y, z) & 15);
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
            int f = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3; // S W N E
            if (!this.rotated && (f == 0 || f == 2)) w.setBlock(x, y, z, canvasPanelRotated, w.getBlockMetadata(x, y, z), 2);
        }

        /** Places by the player facing (the item places the unrotated block, onBlockPlacedBy turns it). */
        public static class Item extends Colored.Item {
            public Item(Block b) { super(b); }
        }

        /** Boxes in pixels: {x0, y0, z0, x1, y1, z1, frame?}. Unrotated: sheet in the x middle. */
        static final float[][] BOXES = {
            {7, 0, 0, 9, 16, 16, 0},
            {6, 0.01F, 1, 10, 15.99F, 2, 1}, {6, 0.01F, 14, 10, 15.99F, 15, 1},
            {6.01F, 0.98F, 0.01F, 9.99F, 1.98F, 15.99F, 1}, {5.99F, 14, 0.01F, 9.97F, 15, 15.99F, 1}};

        @SideOnly(Side.CLIENT)
        public static class Renderer implements ISimpleBlockRenderingHandler {
            @Override
            public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks r) {
                Tessellator t = Tessellator.instance;
                GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
                for (float[] b : BOXES) {
                    IIcon icon = b[6] > 0 ? BLBlockRegistry.weedwood.getIcon(2, 0) : block.getIcon(0, meta);
                    r.setRenderBounds(b[0] / 16, b[1] / 16, b[2] / 16, b[3] / 16, b[4] / 16, b[5] / 16); // setRenderBounds
                    t.startDrawingQuads(); t.setNormal(0, -1, 0); r.renderFaceYNeg(block, 0, 0, 0, icon); t.draw();
                    t.startDrawingQuads(); t.setNormal(0, 1, 0); r.renderFaceYPos(block, 0, 0, 0, icon); t.draw();
                    t.startDrawingQuads(); t.setNormal(0, 0, -1); r.renderFaceZNeg(block, 0, 0, 0, icon); t.draw();
                    t.startDrawingQuads(); t.setNormal(0, 0, 1); r.renderFaceZPos(block, 0, 0, 0, icon); t.draw();
                    t.startDrawingQuads(); t.setNormal(-1, 0, 0); r.renderFaceXNeg(block, 0, 0, 0, icon); t.draw();
                    t.startDrawingQuads(); t.setNormal(1, 0, 0); r.renderFaceXPos(block, 0, 0, 0, icon); t.draw();
                }
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                r.setRenderBounds(0, 0, 0, 1, 1, 1);
            }

            @Override
            public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int modelId, RenderBlocks r) {
                boolean rot = block instanceof CanvasPanel && ((CanvasPanel) block).rotated;
                int meta = w.getBlockMetadata(x, y, z);
                boolean was = r.renderAllFaces; // renderAllFaces
                r.renderAllFaces = true;
                for (float[] b : BOXES) {
                    IIcon icon = b[6] > 0 ? BLBlockRegistry.weedwood.getIcon(2, 0) : block.getIcon(0, meta);
                    if (rot) r.setRenderBounds(b[2] / 16, b[1] / 16, b[0] / 16, b[5] / 16, b[4] / 16, b[3] / 16);
                    else r.setRenderBounds(b[0] / 16, b[1] / 16, b[2] / 16, b[3] / 16, b[4] / 16, b[5] / 16);
                    r.setOverrideBlockTexture(icon); // setOverrideBlockTexture
                    r.renderStandardBlock(block, x, y, z); // renderStandardBlock
                    r.clearOverrideBlockTexture(); // clearOverrideBlockTexture
                }
                r.renderAllFaces = was;
                r.setRenderBounds(0, 0, 0, 1, 1, 1);
                return true;
            }

            @Override
            public boolean shouldRender3DInInventory(int modelId) { return true; }

            @Override
            public int getRenderId() { return canvasRenderId; }
        }
    }
}
