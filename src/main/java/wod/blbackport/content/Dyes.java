package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.herblore.ItemGenericCrushed;
import thebetweenlands.items.herblore.ItemGenericCrushed.EnumItemGenericCrushed;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * The 16 Betweenlands dyes of 3.9.6 (EnumBLDyeColor; meta = colour). In 1.12 a dye is a weedwood bowl of dye fluid
 * made in the Steeping Pot (fish oil + 1 or 2 ground herbs); the Steeping Pot is not ported (author), so here: our
 * weedwood bucket of fish oil + the same herbs + 4 weedwood bowls -> 4 dyes in the crafting table, the empty bucket
 * comes back (author's choice). Using a dye in a recipe gives the bowl back (1.12 getRemainingItems of the dyeing
 * recipes). Herbs per colour = the 1.12 steeping pot recipes (raisin black: cremains; pale grass: the ground pale grass
 * of the dungeon herbs).
 */
public final class Dyes {

    public static final String[] COLORS = {"dull_lavender", "maroon", "shadow_green", "camelot_magenta", "saffron", "caribbean_green",
            "vivid_tangerine", "champagne", "raisin_black", "sushi_green", "elm_cyan", "cadmium_green", "lavender_blue", "brown_rust",
            "midnight_purple", "pewter_grey"};
    /** Camel case for registry and lang names. */
    public static final String[] NAMES = {"dullLavender", "maroon", "shadowGreen", "camelotMagenta", "saffron", "caribbeanGreen",
            "vividTangerine", "champagne", "raisinBlack", "sushiGreen", "elmCyan", "cadmiumGreen", "lavenderBlue", "brownRust",
            "midnightPurple", "pewterGrey"};
    public static final int CHAMPAGNE = 7;

    public static Item dye;

    private Dyes() {}

    public static ItemStack dye(int color) { return new ItemStack(dye, 1, color); }

    public static void register() {
        dye = new DyeItem();
        GameRegistry.registerItem(dye, "dye");
    }

    /** Recipes (postInit-safe: needs the dungeon herbs and cremains). */
    public static void recipes() {
        for (int c = 0; c < 16; c++) {
            List<Object> in = new ArrayList<Object>();
            in.add(TreatedWoods.fishOilBucket);
            for (ItemStack h : herbs(c)) in.add(h);
            ItemStack bowl = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_BOWL, 1);
            for (int i = 0; i < 4; i++) in.add(bowl);
            GameRegistry.addShapelessRecipe(new ItemStack(dye, 4, c), in.toArray());
        }
    }

    private static ItemStack g(EnumItemGenericCrushed e) { return ItemGenericCrushed.createStack(e, 1); }

    /** 1.12 RecipeRegistry steeping pot dye recipes. */
    private static ItemStack[] herbs(int c) {
        ItemStack pale = new ItemStack(DungeonHerbs.ground, 1, DungeonHerbs.PALE_GRASS);
        switch (c) {
            case 0: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_BLUE_EYED_GRASS)};
            case 1: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_BLOOD_SNAIL_SHELL)};
            case 2: return new ItemStack[]{pale};
            case 3: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_MILKWEED)};
            case 4: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_GOLDEN_CLUB), g(EnumItemGenericCrushed.GROUND_MARSH_MARIGOLD)};
            case 5: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_DEEP_WATER_CORAL), pale};
            case 6: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_MARSH_HIBISCUS)};
            case 7: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_BUTTON_BUSH)};
            case 8: return new ItemStack[]{new ItemStack(WoDBetweenlandsBackport.cremains)};
            case 9: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_SWAMP_KELP)};
            case 10: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_DEEP_WATER_CORAL)};
            case 11: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_POISON_IVY)};
            case 12: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_BLUE_EYED_GRASS), g(EnumItemGenericCrushed.GROUND_PICKEREL_WEED)};
            case 13: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_COPPER_IRIS)};
            case 14: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_PICKEREL_WEED)};
            default: return new ItemStack[]{g(EnumItemGenericCrushed.GROUND_ANGLER_TOOTH)};
        }
    }

    public static class DyeItem extends Item {
        @SideOnly(Side.CLIENT)
        private IIcon[] icons;

        public DyeItem() {
            this.setHasSubtypes(true); // setHasSubtypes
            this.setMaxDamage(0);
            this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".dye");
            this.setCreativeTab(BLCreativeTabs.items);
        }

        @Override
        public String getUnlocalizedName(ItemStack s) { // getUnlocalizedName
            return "item." + WoDBetweenlandsBackport.MODID + ".dye." + NAMES[s.getItemDamage() & 15];
        }

        @Override
        public boolean hasContainerItem(ItemStack s) { return true; }

        @Override
        public ItemStack getContainerItem(ItemStack s) { // the bowl comes back
            return ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_BOWL, 1);
        }

        @Override
        public boolean doesContainerItemLeaveCraftingGrid(ItemStack s) { return false; } // doesContainerItemLeaveCraftingGrid

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            this.icons = new IIcon[16];
            for (int i = 0; i < 16; i++) this.icons[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":dye/dye_" + COLORS[i]);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int meta) { return this.icons[meta & 15]; }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < 16; i++) list.add(new ItemStack(item, 1, i));
        }
    }
}
