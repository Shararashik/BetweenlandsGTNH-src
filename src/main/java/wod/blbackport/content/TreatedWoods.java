package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Stage 2B: Anadia remains, the fish oil bucket and the 1.12 treated wood sets.
 * 1.12 chain: Anadia meat x2 -> Anadia remains (crafting); Steeping Pot: clean water + 4 remains -> fish oil;
 * 8 planks around a fish oil bucket -> 8 treated planks, the empty bucket stays. The Steeping Pot and clean water
 * (Water Filter) are utility blocks this mod does not have, so here fish oil is crafted: a weedwood bucket of
 * (swamp) water + 4 Anadia remains -> weedwood bucket of fish oil (an item, no placeable fluid).
 * Treated sets for Weedwood and Rubber Tree (BL 1.7.10 planks) and the backported Nibbletwig, Hearthgrove, rotten and
 * giant root: planks, stairs, slab, fence, gate, door, trapdoor, the same recipes as the plain sets, textures of 1.12.
 * They do not burn: 1.12 Betweenlands wood never catches fire (no fire info), the plain sets here keep the 1.7.10
 * behaviour.
 */
public final class TreatedWoods {

    public static Item anadiaRemains, fishOilBucket;
    public static BackportWoods.WoodSet weedwood, rubberTree, nibbletwig, hearthgrove, rotten, giantRoot;

    private TreatedWoods() {
    }

    public static void register() {
        String m = WoDBetweenlandsBackport.MODID;
        anadiaRemains = new Item().setUnlocalizedName(m + ".anadiaRemains").setTextureName(m + ":anadia_remains").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(anadiaRemains, "anadiaRemains");
        fishOilBucket = new Item().setUnlocalizedName(m + ".fishOilBucket").setTextureName(m + ":weedwood_bucket_fish_oil")
                .setCreativeTab(BLCreativeTabs.items).setMaxStackSize(1).setContainerItem(BLItemRegistry.weedwoodBucket); // maxStackSize, containerItem
        GameRegistry.registerItem(fishOilBucket, "fishOilBucket");
        GameRegistry.addShapelessRecipe(new ItemStack(anadiaRemains), WoDBetweenlandsBackport.anadiaMeatRaw, WoDBetweenlandsBackport.anadiaMeatRaw);
        GameRegistry.addShapelessRecipe(new ItemStack(fishOilBucket), BLItemRegistry.weedwoodBucketWater, anadiaRemains, anadiaRemains, anadiaRemains, anadiaRemains);

        weedwood = treated("weedwoodTreated", new ItemStack(BLBlockRegistry.weedwoodPlanks));
        rubberTree = treated("rubberTreeTreated", new ItemStack(BLBlockRegistry.rubberTreePlanks));
        nibbletwig = treated("nibbletwigTreated", new ItemStack(BackportWoods.nibbletwig.planks));
        hearthgrove = treated("hearthgroveTreated", new ItemStack(BackportWoods.hearthgrove.planks));
        rotten = treated("rottenTreated", new ItemStack(BackportWoods.rotten.planks));
        giantRoot = treated("giantRootTreated", new ItemStack(BackportWoods.giantRoot.planks));
    }

    private static BackportWoods.WoodSet treated(String wood, ItemStack plainPlanks) {
        BackportWoods.WoodSet s = BackportWoods.register(wood, null, null, null);
        for (Block b : new Block[]{s.planks, s.stairs, s.slab, s.slabDouble, s.fence, s.gate}) {
            Blocks.fire.setFireInfo(b, 0, 0); // fire: never burns
        }
        BackportWoods.derivedRecipes(s);
        GameRegistry.addShapedRecipe(new ItemStack(s.planks, 8), "###", "#B#", "###", '#', plainPlanks, 'B', fishOilBucket);
        return s;
    }
}
