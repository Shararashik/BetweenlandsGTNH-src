package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPane;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.BlockRope;
import thebetweenlands.client.particle.BLParticle;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.BakedBlockModel;

/**
 * Amate paper (3.9.6, stage 8, author: only lanterns and panes; the amate paper is the Betweenlands 1.7.10 parchment,
 * which 1.12 also calls "parchment" (ItemMisc PARCHMENT)).
 * Lanterns (1.12 BlockLantern, BlockLanternSiltGlass): paper lanterns 1..3 and the silt glass lantern, light 15,
 * hardness 0.1, 1.12 Java models (ModelLanternPaper, ModelLanternSiltGlass + Glass) turned in 8 steps of 45 degrees to
 * the placer (meta 0..7; on a rope only even steps), stand on a solid top or hang from a solid bottom or a Betweenlands
 * rope (then with the 1.12 lantern rope above, taller box), drop when neither; at night under the open sky now and then
 * a moth or a fly comes to the light (1.12). They speed up moth houses (BlockMothHouse.IMothLantern). The silt glass
 * lantern draws its glass in the translucent pass.
 * Recipes: 1.12 (slabs, panes, planks) but a sulfur torch in place of the caught firefly (author: no beetle); paper
 * lanterns and panes turn 1 -> 2 -> 3 -> 1 by crafting one alone, as in 1.12.
 * Panes (1.12 BlockAmatePaperPane, thick panes with a weedwood post): here plain 1.7.10 panes with the paper texture
 * (pane 1 the framed one of its connected textures), weedwood edges, translucent; 1.12 recipe: 4 weedwood sticks around
 * a paper -> 1.
 */
public final class AmateBlocks {

    public static Block[] paperLanterns = new Block[3], paperPanes = new Block[3];
    public static Block siltGlassLantern;

    private AmateBlocks() {}

    public static void register() {
        for (int i = 0; i < 3; i++) {
            paperLanterns[i] = GameRegistry.registerBlock(new Lantern(false, i + 1), "lanternPaper" + (i + 1));
            paperPanes[i] = GameRegistry.registerBlock(new PaperPane(i + 1), "amatePaperPane" + (i + 1));
        }
        siltGlassLantern = GameRegistry.registerBlock(new Lantern(true, 0), "lanternSiltGlass");

        ItemStack slab = new ItemStack(BLBlockRegistry.weedwoodPlankSlab), planks = new ItemStack(BLBlockRegistry.weedwoodPlanks);
        ItemStack torch = new ItemStack(BLBlockRegistry.sulfurTorch);
        ItemStack stick = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1);
        ItemStack paper = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.PARCHMENT, 1);
        for (int i = 0; i < 3; i++) {
            GameRegistry.addRecipe(new ItemStack(paperLanterns[0]), "SSS", "RFR", "PPP", 'S', slab, 'R', paperPanes[i], 'F', torch, 'P', planks);
            GameRegistry.addShapelessRecipe(new ItemStack(paperLanterns[(i + 1) % 3]), paperLanterns[i]);
            GameRegistry.addShapelessRecipe(new ItemStack(paperPanes[(i + 1) % 3]), paperPanes[i]);
        }
        GameRegistry.addRecipe(new ItemStack(siltGlassLantern), "SSS", "RFR", "PPP", 'S', slab, 'R', BLBlockRegistry.siltGlasPane, 'F', torch, 'P', planks);
        GameRegistry.addRecipe(new ItemStack(paperPanes[0]), " s ", "s#s", " s ", 's', stick, '#', paper);
    }

    // ------------------------------------------------------------------------------------------------- lantern

    public static class Lantern extends Block implements IBakedBlock, BlockMothHouse.IMothLantern {
        private final boolean siltGlass;
        private final int variant;
        @SideOnly(Side.CLIENT)
        private IIcon sheet, glassSheet, rope;
        @SideOnly(Side.CLIENT)
        private BakedBlockModel model, glass;

        public Lantern(boolean siltGlass, int variant) {
            super(Material.cloth); // cloth (1.12 BlockLantern)
            this.siltGlass = siltGlass;
            this.variant = variant;
            this.setHardness(0.1F);
            this.setLightLevel(1.0F); // light 15
            this.setStepSound(siltGlass ? Block.soundTypeGlass : Block.soundTypeWood); // glass / wood sound
            this.setBlockName(WoDBetweenlandsBackport.MODID + (siltGlass ? ".lanternSiltGlass" : ".lanternPaper" + variant));
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        public static boolean hanging(IBlockAccess w, int x, int y, int z) {
            return w.isSideSolid(x, y + 1, z, ForgeDirection.DOWN, false) || w.getBlock(x, y + 1, z) instanceof BlockRope;
        }

        private static boolean canStay(World w, int x, int y, int z) {
            return hanging(w, x, y, z) || w.isSideSolid(x, y - 1, z, ForgeDirection.UP);
        }

        @Override
        public boolean canPlaceBlockAt(World w, int x, int y, int z) { // canPlaceBlockAt
            return super.canPlaceBlockAt(w, x, y, z) && canStay(w, x, y, z);
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block n) { // onNeighborBlockChange
            if (!w.isRemote && !canStay(w, x, y, z)) {
                this.dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
                w.setBlockToAir(x, y, z);
            }
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
            int rot = MathHelper.floor_double((placer.rotationYaw + 180.0F) * 8.0F / 360.0F + 0.5D) & 7;
            if (w.getBlock(x, y + 1, z) instanceof BlockRope) rot -= rot % 2;
            w.setBlockMetadataWithNotify(x, y, z, rot, 2);
        }

        @Override
        public int damageDropped(int meta) { return 0; } // damageDropped

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) { // setBlockBoundsBasedOnState
            this.setBlockBounds(0.25F, 0, 0.25F, 0.75F, hanging(w, x, y, z) ? 1.0F : 0.6F, 0.75F);
        }

        @Override
        public void setBlockBoundsForItemRender() { this.setBlockBounds(0.25F, 0, 0.25F, 0.75F, 0.6F, 0.75F); } // setBlockBoundsForItemRender

        @Override
        public boolean isOpaqueCube() { return false; }

        @Override
        public boolean renderAsNormalBlock() { return false; }

        @Override
        public int getRenderType() { return DungeonModelBlocks.renderId; }

        @Override
        public int getRenderBlockPass() { return this.siltGlass ? 1 : 0; } // getRenderBlockPass

        @Override
        public boolean canRenderInPass(int pass) { return pass == 0 || (this.siltGlass && pass == 1); }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            String d = WoDBetweenlandsBackport.MODID + ":amate/";
            this.sheet = reg.registerIcon(d + (this.siltGlass ? "lantern_silt_glass_frame" : "lantern_paper_" + this.variant));
            if (this.siltGlass) this.glassSheet = reg.registerIcon(d + "lantern_silt_glass_glass");
            this.rope = reg.registerIcon(d + "lantern_rope");
            this.blockIcon = reg.registerIcon(this.siltGlass ? "thebetweenlands:siltGlass1" : d + "amate_paper_pane_" + this.variant); // particles (BL silt glass, paper pane)
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) { return this.blockIcon; }

        @SideOnly(Side.CLIENT)
        private void models() {
            if (this.model != null) return;
            if (this.siltGlass) {
                this.model = new BakedBlockModel(new wod.blbackport.client.model.block.ModelLanternSiltGlass(), 0.5F); // 64x32 sheet padded to 64x64
                this.glass = new BakedBlockModel(new wod.blbackport.client.model.block.ModelLanternSiltGlassGlass(), 0.5F);
            } else {
                this.model = new BakedBlockModel(new wod.blbackport.client.model.block.ModelLanternPaper(), 1.0F);
            }
        }

        /** 1.12 blockstate y for rotation r: 0 -> 0, 1 -> 315, ..., 7 -> 45. */
        private static float yaw(int meta) { return ((8 - (meta & 7)) & 7) * 45.0F; }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            this.models();
            Tessellator t = Tessellator.instance;
            int pass = net.minecraftforge.client.ForgeHooksClient.getWorldRenderPass();
            if (pass == 1) {
                if (this.glass == null) return false;
                this.glass.renderWorld(t, this.glassSheet, x, y, z, yaw(meta), light, 1, 1, 1);
                return true;
            }
            this.model.renderWorld(t, this.sheet, x, y, z, yaw(meta), light, 1, 1, 1);
            if (hanging(w, x, y, z)) cross(t, this.rope, x, y, z, light);
            return true;
        }

        /** The 1.12 lantern rope (block/cross model): two crossed quads, both sides. */
        @SideOnly(Side.CLIENT)
        private static void cross(Tessellator t, IIcon i, int x, int y, int z, int light) {
            t.setBrightness(light);
            t.setColorOpaque_F(1, 1, 1);
            double u0 = i.getMinU(), u1 = i.getMaxU(), v0 = i.getMinV(), v1 = i.getMaxV();
            double a = 0.5D - 0.45D, b = 0.5D + 0.45D;
            double[][] q = {{a, a, b, b}, {a, b, b, a}};
            for (double[] c : q) {
                double x0 = x + c[0], z0 = z + c[1], x1 = x + c[2], z1 = z + c[3];
                t.addVertexWithUV(x0, y + 1, z0, u0, v0);
                t.addVertexWithUV(x0, y, z0, u0, v1);
                t.addVertexWithUV(x1, y, z1, u1, v1);
                t.addVertexWithUV(x1, y + 1, z1, u1, v0);
                t.addVertexWithUV(x1, y + 1, z1, u1, v0);
                t.addVertexWithUV(x1, y, z1, u1, v1);
                t.addVertexWithUV(x0, y, z0, u0, v1);
                t.addVertexWithUV(x0, y + 1, z0, u0, v0);
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) {
            this.models();
            GL11.glPushMatrix();
            GL11.glScalef(1.3F, 1.3F, 1.3F);
            GL11.glTranslatef(0, 0.15F, 0);
            this.model.renderInventory(this.sheet, 180.0F);
            if (this.glass != null) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                this.glass.renderInventory(this.glassSheet, 180.0F);
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glPopMatrix();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(World w, int x, int y, int z, Random rand) { // randomDisplayTick: bugs come to the light at night (1.12)
            if (rand.nextInt(20) == 0 && w.canBlockSeeTheSky(x, y, z) && !w.isDaytime()) { // canBlockSeeTheSky, !isDaytime
                double px = x + 0.5D + (rand.nextDouble() - 0.5D), py = y + 0.3D + rand.nextDouble() * 0.5D, pz = z + 0.5D + (rand.nextDouble() - 0.5D);
                (rand.nextInt(2) == 0 ? BLParticle.FLY : BLParticle.MOTH).spawn(w, px, py, pz);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------- pane

    public static class PaperPane extends BlockPane {
        public PaperPane(int variant) {
            super(WoDBetweenlandsBackport.MODID + ":amate/amate_paper_pane_" + variant, "thebetweenlands:weedwoodPlanks", Material.cloth, true);
            this.setHardness(0.3F);
            this.setStepSound(Block.soundTypeWood);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".amatePaperPane" + variant);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public int getRenderBlockPass() { return 1; } // translucent paper, as 1.12
    }
}
