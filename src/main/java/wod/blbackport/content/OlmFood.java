package wod.blbackport.content;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Stage 2C food of the Olm (1.12 values): raw Olm egg 1/0.2, cooked 2/0.2 (furnace), Olmlette mixture = flat head
 * mushroom + black hat mushroom + 2 raw Olm eggs + weedwood stick + weedwood bowl (the stick and the bowl come back,
 * 1.12 RecipeOlmletteMixture), furnace -> Olmlette 8/0.6. Snot (from the Rock Snot of stage 2D) makes an Olm lay an egg.
 */
public final class OlmFood {

    private OlmFood() {
    }

    public static void register() {
        String m = WoDBetweenlandsBackport.MODID;
        WoDBetweenlandsBackport.olmEggRaw = food(1, 0.2F, "olmEggRaw", "olm_egg_raw");
        WoDBetweenlandsBackport.olmEggCooked = food(2, 0.2F, "olmEggCooked", "olm_egg_cooked");
        WoDBetweenlandsBackport.olmlette = food(8, 0.6F, "olmlette", "olmlette");
        WoDBetweenlandsBackport.olmletteMixture = new Item().setUnlocalizedName(m + ".olmletteMixture").setTextureName(m + ":olmlette_mixture")
                .setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(WoDBetweenlandsBackport.olmletteMixture, "olmletteMixture");
        WoDBetweenlandsBackport.snot = new Item().setUnlocalizedName(m + ".snot").setTextureName(m + ":snot").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(WoDBetweenlandsBackport.snot, "snot");

        GameRegistry.addSmelting(WoDBetweenlandsBackport.olmEggRaw, new ItemStack(WoDBetweenlandsBackport.olmEggCooked), 0.1F);
        GameRegistry.addSmelting(WoDBetweenlandsBackport.olmletteMixture, new ItemStack(WoDBetweenlandsBackport.olmlette), 0.1F);
        GameRegistry.addShapelessRecipe(new ItemStack(WoDBetweenlandsBackport.olmletteMixture), BLItemRegistry.flatheadMushroomItem,
                BLItemRegistry.blackHatMushroomItem, WoDBetweenlandsBackport.olmEggRaw, WoDBetweenlandsBackport.olmEggRaw,
                ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1),
                ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_BOWL, 1));
        FMLCommonHandler.instance().bus().register(new ToolsBack());
    }

    private static Item food(int hunger, float saturation, String name, String texture) {
        String m = WoDBetweenlandsBackport.MODID;
        Item item = new ItemFood(hunger, saturation, false).setUnlocalizedName(m + "." + name).setTextureName(m + ":" + texture)
                .setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(item, name);
        return item;
    }

    /** Gives back the weedwood stick and bowl of the Olmlette mixture (public named class, see BackportWoods.TarBucketReturn). */
    public static final class ToolsBack {
        @SubscribeEvent
        public void onCraft(PlayerEvent.ItemCraftedEvent event) {
            if (event.crafting == null || event.crafting.getItem() != WoDBetweenlandsBackport.olmletteMixture) return;
            for (ItemGeneric.EnumItemGeneric t : new ItemGeneric.EnumItemGeneric[]{ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK,
                    ItemGeneric.EnumItemGeneric.WEEDWOOD_BOWL}) {
                ItemStack back = ItemGeneric.createStack(t, 1);
                if (!event.player.inventory.addItemStackToInventory(back)) event.player.dropPlayerItemWithRandomChoice(back, false); // addItemStackToInventory, dropPlayerItem
            }
        }
    }
}
