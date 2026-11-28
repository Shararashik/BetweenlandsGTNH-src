package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.herblore.aspects.AspectManager;
import thebetweenlands.recipes.misc.PestleAndMortarRecipe;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Herbs of the Sludge Worm Dungeon plants (3.9.6 plant drops and ground herbs), 0.95. Meta (both items): 0 Edge Shroom,
 * 1 Edge Moss, 2 Edge Leaf, 3 Rotbulb, 4 Pale Grass, 5 String Roots, 6 Cryptweed.
 * dungeonHerb: what a Betweenlands sickle cuts from the plant (DungeonPlants, ISickleHarvestable): Edge Shroom Gills, Edge
 * Moss Clump, Edge Leaf, Rotbulb Stalk, Pale Grass Blades, String Root Fibers, Cryptweed Blades.
 * groundDungeonHerb: ground in the pestle and mortar (PestleAndMortarRecipe). Aspects as 1.12 AspectRegistry: the 1.12
 * SLUDGE_WORM_DUNGEON group only has Wodren and Uduriis, which are not ported (author), so only the HERB group entries of
 * 1.12 are registered (tier, amount, variation and count as there), with the 14 aspects of 1.7.10.
 */
public final class DungeonHerbs {

    public static final String[] HERBS = {"edge_shroom_gills", "edge_moss_clump", "edge_leaf_item", "rotbulb_stalk", "pale_grass_blades", "string_root_fibres", "cryptweed_blades"};
    public static final String[] GROUND = {"ground_edge_shroom", "ground_edge_moss", "ground_edge_leaf", "ground_rotbulb", "ground_pale_grass", "ground_string_roots", "ground_cryptweed"};
    public static final String[] NAMES = {"edgeShroomGills", "edgeMossClump", "edgeLeaf", "rotbulbStalk", "paleGrassBlades", "stringRootFibers", "cryptweedBlades"};
    public static final String[] GROUND_NAMES = {"groundEdgeShroom", "groundEdgeMoss", "groundEdgeLeaf", "groundRotbulb", "groundPaleGrass", "groundStringRoots", "groundCryptweed"};
    public static final int EDGE_SHROOM = 0, EDGE_MOSS = 1, EDGE_LEAF = 2, ROTBULB = 3, PALE_GRASS = 4, STRING_ROOTS = 5, CRYPTWEED = 6;

    public static Item herb, ground;

    private DungeonHerbs() {}

    public static void register() {
        herb = new MetaItem("dungeonHerb", HERBS, NAMES);
        ground = new MetaItem("groundDungeonHerb", GROUND, GROUND_NAMES);
        GameRegistry.registerItem(herb, "dungeonHerb");
        GameRegistry.registerItem(ground, "groundDungeonHerb");
    }

    public static ItemStack herb(int meta) { return new ItemStack(herb, 1, meta); }

    /** Pestle and mortar recipes and aspects (postInit: after the Betweenlands registered its own). */
    public static void postInit() {
        for (int i = 0; i < HERBS.length; i++) PestleAndMortarRecipe.addRecipe(new ItemStack(ground, 1, i), new ItemStack(herb, 1, i));
        // 1.12 AspectRegistry HERB lines: tier, amount multiplier, variation, count
        aspects(EDGE_SHROOM, AspectManager.AspectTier.COMMON, 0.425F, 0.35F, 1);
        aspects(EDGE_MOSS, AspectManager.AspectTier.COMMON, 0.425F, 0.35F, 2);
        aspects(EDGE_LEAF, AspectManager.AspectTier.COMMON, 0.15F, 0.2F, 3);
        aspects(ROTBULB, AspectManager.AspectTier.COMMON, 0.425F, 0.35F, 2);
        aspects(PALE_GRASS, AspectManager.AspectTier.UNCOMMON, 0.425F, 0.35F, 1);
        aspects(STRING_ROOTS, AspectManager.AspectTier.COMMON, 0.425F, 0.35F, 2);
        aspects(CRYPTWEED, AspectManager.AspectTier.COMMON, 0.425F, 0.35F, 2);
        // 0.127 (author): the urchin spike is a herblore reagent too (the infuser takes any item with aspects)
        AspectManager.addStaticAspectsToItem(new AspectManager.AspectItemEntry(new AspectManager.AspectItem(WoDBetweenlandsBackport.urchinSpike, 0),
                AspectManager.AspectTier.UNCOMMON, AspectManager.AspectGroup.HERB, 0.425F, 0.35F), 1);
    }

    private static void aspects(int meta, AspectManager.AspectTier tier, float amount, float variation, int count) {
        AspectManager.addStaticAspectsToItem(new AspectManager.AspectItemEntry(new AspectManager.AspectItem(ground, meta), tier, AspectManager.AspectGroup.HERB, amount, variation), count);
    }

    static class MetaItem extends Item {
        private final String[] textures, names;
        @SideOnly(Side.CLIENT)
        private IIcon[] icons;

        MetaItem(String name, String[] textures, String[] names) {
            this.textures = textures;
            this.names = names;
            this.setHasSubtypes(true); // setHasSubtypes
            this.setMaxDamage(0);
            this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.herbLore);
        }

        @Override
        public String getUnlocalizedName(ItemStack s) { // getUnlocalizedName
            int m = Math.max(0, Math.min(this.names.length - 1, s.getItemDamage()));
            return "item." + WoDBetweenlandsBackport.MODID + "." + this.names[m];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) { // registerIcons
            this.icons = new IIcon[this.textures.length];
            for (int i = 0; i < this.textures.length; i++) this.icons[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":herbs/" + this.textures[i]);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int meta) { return this.icons[Math.max(0, Math.min(this.icons.length - 1, meta))]; }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubItems(Item item, CreativeTabs tab, List list) { // getSubItems
            for (int i = 0; i < this.textures.length; i++) list.add(new ItemStack(item, 1, i));
        }
    }
}
