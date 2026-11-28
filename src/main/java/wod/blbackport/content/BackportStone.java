package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.BlockBLDoor;
import thebetweenlands.blocks.BlockBLSlab;
import thebetweenlands.blocks.BlockBLStairs;
import thebetweenlands.blocks.BlockBLTrapDoor;
import thebetweenlands.blocks.BlockBLWall;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.block.ItemBLDoor;
import thebetweenlands.items.block.ItemBlockSlab;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Stage 1C: craft-only building blocks of 1.12 that BL 1.7.10 lacks, with the 1.12 recipes (crafting table):
 * stairs, slabs and walls of plain betweenstone, cragrock, pitstone and polished limestone; the scabyst set (block,
 * bricks with stairs/slab/wall, three chiseled variants, scabyst lined pitstone, redstone-only door and trapdoor);
 * mud brick shingles with stairs/slab/wall; the rubber block (1.12 is bouncy; here it cancels fall damage).
 * Stairs, slabs and walls take the icons of their base block (BL 1.7.10 classes; slabs subclassed for the icon).
 */
public final class BackportStone {

    private BackportStone() {
    }

    /** A plain block of this mod (1.12 BasicBlock). */
    public static class Simple extends Block {
        public Simple(Material m, String name, String texture, float hardness, float resistance, Block.SoundType sound) {
            super(m);
            this.setHardness(hardness);
            this.setResistance(resistance);
            this.setStepSound(sound);
            this.setCreativeTab(BLCreativeTabs.blocks);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":" + texture);
            if (m == Material.rock) this.setHarvestLevel("pickaxe", 0);
        }
    }

    /** Scabyst lined pitstone: 1.12 model has pitstone bricks on top and bottom. */
    public static class PitstoneTopped extends Simple {
        public PitstoneTopped(String name, String texture) {
            super(Material.rock, name, texture, 1.5F, 10.0F, Block.soundTypeStone);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return side < 2 ? BLBlockRegistry.pitstoneBricks.getIcon(side, 0) : this.blockIcon; // blockIcon
        }
    }

    /** 1.12 BlockBouncyBetweenlands: here only no fall damage (1.7.10 has no landing hook to bounce cleanly). */
    public static class Rubber extends Simple {
        public Rubber() {
            super(Material.cloth, "rubberBlock", "rubber_block", 1.0F, 1.0F, Block.soundTypeCloth); // cloth material, cloth sound
        }

        @Override
        public void onFallenUpon(World world, int x, int y, int z, Entity entity, float fallDistance) { // onFallenUpon
            entity.fallDistance = 0.0F; // fallDistance
        }
    }

    /**
     * ItemBlock of SlabOf: FML looks the ItemBlock constructor up by the exact runtime classes of the arguments, and
     * ItemBlockSlab only has (Block, BlockBLSlab, BlockBLSlab, Boolean), so a SlabOf argument crashed preInit (0.17).
     */
    public static class SlabItem extends ItemBlockSlab {
        public SlabItem(Block block, SlabOf single, SlabOf full, Boolean isFull) {
            super(block, single, full, isFull);
        }
    }

    /** BL 1.7.10 slab that draws the icon of a base block. */
    public static class SlabOf extends BlockBLSlab {
        private final Block base;
        private final int baseMeta;

        public SlabOf(boolean full, Block base, int baseMeta, String name, SlabOf single) {
            super(full, base.getMaterial(), name, single, "pickaxe");
            this.base = base;
            this.baseMeta = baseMeta;
            this.setHardness(1.5F);
            this.setResistance(10.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return this.base.getIcon(side, this.baseMeta);
        }
    }

    public static Block betweenstoneStairs, cragrockStairs, pitstoneStairs, polishedLimestoneStairs;
    public static Block scabystBlock, scabystBricks, scabystChiseled1, scabystChiseled2, scabystChiseled3;
    public static Block scabystPitstoneDotted, scabystPitstoneHorizontal, scabystDoor, scabystTrapdoor;
    public static Block mudBrickShingles, rubberBlock, sulfurBlock;

    /** Stairs and slab (+ double) of a base block with their recipes (4 stairs, 6 slabs); returns {stairs, slab}. */
    public static Block[] stairsAndSlab(String name, Block base, int meta) {
        String m = WoDBetweenlandsBackport.MODID + ".";
        Block stairs = new BlockBLStairs(base, meta).setBlockName(m + name + "Stairs");
        GameRegistry.registerBlock(stairs, name + "Stairs");
        SlabOf slab = new SlabOf(false, base, meta, name + "Slab", null);
        SlabOf slabDouble = new SlabOf(true, base, meta, name + "Slab", slab);
        GameRegistry.registerBlock(slab, SlabItem.class, name + "Slab", slab, slabDouble, false);
        GameRegistry.registerBlock(slabDouble, SlabItem.class, name + "SlabDouble", slab, slabDouble, true);
        ItemStack in = new ItemStack(base, 1, meta);
        GameRegistry.addShapedRecipe(new ItemStack(stairs, 4), "x  ", "xx ", "xxx", 'x', in);
        GameRegistry.addShapedRecipe(new ItemStack(slab, 6), "xxx", 'x', in);
        return new Block[]{stairs, slab};
    }

    /** Registers stairs, slab (+ double) and wall of a base block; returns {stairs, slab, wall}. */
    private static Block[] shapes(String name, Block base, int meta) {
        String m = WoDBetweenlandsBackport.MODID + ".";
        Block stairs = new BlockBLStairs(base, meta).setBlockName(m + name + "Stairs");
        GameRegistry.registerBlock(stairs, name + "Stairs");
        SlabOf slab = new SlabOf(false, base, meta, name + "Slab", null);
        SlabOf slabDouble = new SlabOf(true, base, meta, name + "Slab", slab);
        GameRegistry.registerBlock(slab, SlabItem.class, name + "Slab", slab, slabDouble, false);
        GameRegistry.registerBlock(slabDouble, SlabItem.class, name + "SlabDouble", slab, slabDouble, true);
        Block wall = new BlockBLWall(base, meta).setBlockName(m + name + "Wall");
        GameRegistry.registerBlock(wall, name + "Wall");
        ItemStack in = new ItemStack(base, 1, meta);
        GameRegistry.addShapedRecipe(new ItemStack(stairs, 4), "x  ", "xx ", "xxx", 'x', in);
        GameRegistry.addShapedRecipe(new ItemStack(slab, 6), "xxx", 'x', in);
        GameRegistry.addShapedRecipe(new ItemStack(wall, 6), "xxx", "xxx", 'x', in);
        return new Block[]{stairs, slab, wall};
    }

    public static void register() {
        Block.SoundType stone = Block.soundTypeStone;
        Material rock = Material.rock;
        ItemStack scabyst = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SCABYST, 1);

        betweenstoneStairs = shapes("betweenstone", BLBlockRegistry.betweenstone, 0)[0];
        cragrockStairs = shapes("cragrock", BLBlockRegistry.genericStone, 1)[0]; // genericStone:1 = Cragrock
        pitstoneStairs = shapes("pitstone", BLBlockRegistry.pitstone, 0)[0];
        polishedLimestoneStairs = shapes("polishedLimestone", BLBlockRegistry.polishedLimestone, 0)[0];

        scabystBlock = reg(new Simple(rock, "scabystBlock", "scabyst/block", 1.5F, 10.0F, stone), "scabystBlock");
        scabystBricks = reg(new Simple(rock, "scabystBricks", "scabyst/bricks", 1.5F, 10.0F, stone), "scabystBricks");
        scabystChiseled1 = reg(new Simple(rock, "scabystChiseled1", "scabyst/chiseled_1", 1.5F, 10.0F, stone), "scabystChiseled1");
        scabystChiseled2 = reg(new Simple(rock, "scabystChiseled2", "scabyst/chiseled_2", 1.5F, 10.0F, stone), "scabystChiseled2");
        scabystChiseled3 = reg(new Simple(rock, "scabystChiseled3", "scabyst/chiseled_3", 1.5F, 10.0F, stone), "scabystChiseled3");
        scabystPitstoneDotted = reg(new PitstoneTopped("scabystPitstoneDotted", "scabyst/pitstone_dotted"), "scabystPitstoneDotted");
        scabystPitstoneHorizontal = reg(new PitstoneTopped("scabystPitstoneHorizontal", "scabyst/pitstone_horizontal"), "scabystPitstoneHorizontal");
        Block[] scabystBrickShapes = shapes("scabystBrick", scabystBricks, 0);

        // 1.12 iron door/trapdoor = redstone only; BL 1.7.10 door and trapdoor classes do that for Material.rock
        scabystDoor = new BlockBLDoor("scabyst", rock); // textures thebetweenlands:door_scabyst_upper/_lower
        scabystDoor.setHardness(1.5F).setResistance(10.0F).setStepSound(stone);
        GameRegistry.registerBlock(scabystDoor, (Class<? extends ItemBlock>) null, "scabystDoor");
        ItemBLDoor scabystDoorItem = new ItemBLDoor(scabystDoor);
        GameRegistry.registerItem(scabystDoorItem, "scabystDoorItem");
        scabystTrapdoor = new BlockBLTrapDoor("scabyst", rock).setBlockName(WoDBetweenlandsBackport.MODID + ".scabystTrapdoor")
                .setBlockTextureName(WoDBetweenlandsBackport.MODID + ":scabyst/trapdoor").setHardness(1.75F).setResistance(5.0F);
        scabystTrapdoor.setStepSound(stone);
        GameRegistry.registerBlock(scabystTrapdoor, "scabystTrapdoor");

        mudBrickShingles = reg(new Simple(rock, "mudBrickShingles", "mud_brick_shingles", 1.5F, 10.0F, stone), "mudBrickShingles");
        shapes("mudBrickShingle", mudBrickShingles, 0);
        rubberBlock = reg(new Rubber(), "rubberBlock");
        sulfurBlock = reg(new Simple(rock, "sulfurBlock", "sulfur_block", 1.5F, 10.0F, stone), "sulfurBlock");

        // recipes (1.12 json)
        GameRegistry.addShapedRecipe(new ItemStack(scabystBlock), "xxx", "xxx", "xxx", 'x', scabyst);
        GameRegistry.addShapelessRecipe(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SCABYST, 9), scabystBlock);
        GameRegistry.addShapedRecipe(new ItemStack(scabystBricks, 4), "xx", "xx", 'x', scabyst);
        GameRegistry.addShapedRecipe(new ItemStack(scabystChiseled1), "x", "x", 'x', scabystBrickShapes[1]);
        GameRegistry.addShapelessRecipe(new ItemStack(scabystChiseled2), scabystChiseled1);
        GameRegistry.addShapelessRecipe(new ItemStack(scabystChiseled3), scabystChiseled2);
        GameRegistry.addShapelessRecipe(new ItemStack(scabystChiseled1), scabystChiseled3);
        GameRegistry.addShapedRecipe(new ItemStack(scabystPitstoneDotted, 4), "xxx", "xsx", "xxx", 'x', BLBlockRegistry.pitstoneBricks, 's', scabyst);
        GameRegistry.addShapedRecipe(new ItemStack(scabystPitstoneHorizontal, 4), "xxx", "sss", "xxx", 'x', BLBlockRegistry.pitstoneBricks, 's', scabyst);
        GameRegistry.addShapedRecipe(new ItemStack(scabystDoorItem, 3), "##", "##", "##", '#', scabyst);
        GameRegistry.addShapedRecipe(new ItemStack(scabystTrapdoor, 2), "###", "###", '#', scabyst);
        GameRegistry.addShapedRecipe(new ItemStack(mudBrickShingles, 2), "xxx", "xxx", "xxx", 'x', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.MUD_BRICK, 1));
        GameRegistry.addShapedRecipe(new ItemStack(rubberBlock), "xxx", "xxx", "xxx", 'x', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.RUBBER_BALL, 1));
        GameRegistry.addShapelessRecipe(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.RUBBER_BALL, 9), rubberBlock);
        GameRegistry.addShapedRecipe(new ItemStack(sulfurBlock), "xxx", "xxx", "xxx", 'x', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SULFUR, 1));
        GameRegistry.addShapelessRecipe(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SULFUR, 9), sulfurBlock);
    }

    private static Block reg(Block b, String name) {
        GameRegistry.registerBlock(b, name);
        return b;
    }
}
