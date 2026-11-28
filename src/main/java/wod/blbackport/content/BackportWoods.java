package wod.blbackport.content;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.IFuelHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import thebetweenlands.blocks.BlockBLDoor;
import thebetweenlands.blocks.BlockBLFence;
import thebetweenlands.blocks.BlockBLFenceGate;
import thebetweenlands.blocks.BlockBLSlab;
import thebetweenlands.blocks.BlockBLStairs;
import thebetweenlands.blocks.BlockBLTrapDoor;
import thebetweenlands.blocks.BlockGenericPlanks;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.block.ItemBLDoor;
import thebetweenlands.items.block.ItemBlockSlab;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockHearthgroveLog;

/**
 * Planks and derived blocks of the backported woods, built from the BL 1.7.10 classes (as BL builds its Weedwood
 * set), plus recipes, fuel and the Hearthgrove tarring. The 1.12 treated variants are not here: they are made with a
 * fish oil bucket, which BL 1.7.10 does not have yet.
 * Texture names of the BL classes are fixed to the "thebetweenlands" domain, so those textures are in this jar under
 * assets/thebetweenlands/textures (planks, doors).
 */
public final class BackportWoods {

    public static final class WoodSet {
        public Block log, leaves, sapling, planks, stairs, fence, gate, door, trapdoor;
        public BlockBLSlab slab, slabDouble;
        public Item doorItem;
    }

    public static WoodSet nibbletwig, hearthgrove, rotten, giantRoot;

    private BackportWoods() {
    }

    /** Planks and derived blocks; log, leaves and sapling are registered by the main mod class. */
    public static WoodSet register(String wood, Block log, Block leaves, Block sapling) {
        WoodSet s = new WoodSet();
        s.log = log;
        s.leaves = leaves;
        s.sapling = sapling;
        String m = WoDBetweenlandsBackport.MODID + ".";

        s.planks = new BlockGenericPlanks(wood + "Planks", Material.wood) {
            @Override
            public String getLocalizedName() {
                return net.minecraft.util.StatCollector.translateToLocal(this.getUnlocalizedName() + ".name");
            }
        }.setHardness(1.75F).setBlockName(m + wood + "Planks"); // 1.12: hardness 1.75, resistance 5
        GameRegistry.registerBlock(s.planks, wood + "Planks");

        s.stairs = new BlockBLStairs(s.planks, 0).setBlockName(m + wood + "PlankStairs");
        GameRegistry.registerBlock(s.stairs, wood + "PlankStairs");

        s.slab = new BlockBLSlab(false, Material.wood, wood + "Planks", null, "axe");
        s.slabDouble = new BlockBLSlab(true, Material.wood, wood + "Planks", s.slab, "axe");
        s.slab.setBlockName(m + wood + "PlankSlab");
        s.slabDouble.setBlockName(m + wood + "PlankSlab");
        GameRegistry.registerBlock(s.slab, ItemBlockSlab.class, wood + "PlankSlab", s.slab, s.slabDouble, false);
        GameRegistry.registerBlock(s.slabDouble, ItemBlockSlab.class, wood + "PlankSlabDouble", s.slab, s.slabDouble, true);

        s.fence = new BlockBLFence(wood + "Planks", Material.wood).setBlockName(m + wood + "PlankFence");
        GameRegistry.registerBlock(s.fence, wood + "PlankFence");

        s.gate = new BlockBLFenceGate(wood + "Planks").setBlockName(m + wood + "PlankFenceGate");
        GameRegistry.registerBlock(s.gate, wood + "PlankFenceGate");

        s.door = new BlockBLDoor(wood, Material.wood); // textures thebetweenlands:door_<wood>_upper/_lower
        GameRegistry.registerBlock(s.door, (Class<? extends ItemBlock>) null, wood + "PlankDoor");
        s.doorItem = new ItemBLDoor(s.door); // icon thebetweenlands:door_<wood>, name tile.thebetweenlands.door<wood>.name
        GameRegistry.registerItem(s.doorItem, wood + "PlankDoorItem");

        s.trapdoor = new BlockBLTrapDoor(wood, Material.wood).setBlockName(m + wood + "PlankTrapdoor")
                .setBlockTextureName(WoDBetweenlandsBackport.MODID + ":" + wood + "/trapdoor");
        GameRegistry.registerBlock(s.trapdoor, wood + "PlankTrapdoor");

        if (leaves != null) { // the rotten set uses the 1.7.10 rotten bark, which already has its fire info
            Blocks.fire.setFireInfo(log, 5, 5); // fire
            Blocks.fire.setFireInfo(leaves, 30, 60);
        }
        Blocks.fire.setFireInfo(s.planks, 5, 20);
        Blocks.fire.setFireInfo(s.stairs, 5, 20);
        Blocks.fire.setFireInfo(s.slab, 5, 20);
        Blocks.fire.setFireInfo(s.slabDouble, 5, 20);
        Blocks.fire.setFireInfo(s.fence, 5, 20);
        Blocks.fire.setFireInfo(s.gate, 5, 20);
        return s;
    }

    /** 1.12 recipes of the wood set (crafting table, like the BL 1.7.10 Weedwood set). */
    public static void recipes(WoodSet s, int[] logTypes) {
        ItemStack stick = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1);
        for (int t : logTypes) {
            GameRegistry.addShapedRecipe(new ItemStack(s.planks, 4), "#", '#', new ItemStack(s.log, 1, t));
            GameRegistry.addShapedRecipe(new ItemStack(s.planks, 4), "#", '#', new ItemStack(s.log, 1, t | 12));
            GameRegistry.addShapedRecipe(new ItemStack(s.log, 4, t | 12), "##", "##", '#', new ItemStack(s.log, 1, t));
            GameRegistry.addShapedRecipe(new ItemStack(s.log, 4, t), "##", "##", '#', new ItemStack(s.log, 1, t | 12));
        }
        derivedRecipes(s);
    }

    /** Stairs, slab, fence, gate, door, trapdoor from the planks (1.12 recipes). */
    public static void derivedRecipes(WoodSet s) {
        ItemStack stick = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1);
        GameRegistry.addShapedRecipe(new ItemStack(s.stairs, 4), "#  ", "## ", "###", '#', s.planks);
        GameRegistry.addShapedRecipe(new ItemStack(s.slab, 6), "###", '#', s.planks);
        GameRegistry.addShapedRecipe(new ItemStack(s.fence, 3), "#S#", "#S#", '#', s.planks, 'S', stick);
        GameRegistry.addShapedRecipe(new ItemStack(s.gate, 1), "S#S", "S#S", '#', s.planks, 'S', stick);
        GameRegistry.addShapedRecipe(new ItemStack(s.doorItem, 3), "##", "##", "##", '#', s.planks);
        GameRegistry.addShapedRecipe(new ItemStack(s.trapdoor, 2), "###", "###", '#', s.planks);
    }

    /** Hearthgrove: tarring (1-8 logs + tar bucket, the empty bucket comes back), fuel 800 / tarred 4800. */
    public static void hearthgroveExtras() {
        final Block log = hearthgrove.log;
        for (int n = 1; n <= 8; n++) {
            Object[] in = new Object[n + 1];
            for (int i = 0; i < n; i++) in[i] = new ItemStack(log, 1, 0);
            in[n] = BLItemRegistry.weedwoodBucketTar;
            GameRegistry.addShapelessRecipe(new ItemStack(log, n, 1), in);
            in = in.clone();
            for (int i = 0; i < n; i++) in[i] = new ItemStack(log, 1, 12);
            GameRegistry.addShapelessRecipe(new ItemStack(log, n, 13), in);
        }
        GameRegistry.registerFuelHandler(new IFuelHandler() {
            @Override
            public int getBurnTime(ItemStack fuel) {
                if (fuel == null || fuel.getItem() != Item.getItemFromBlock(log)) return 0;
                return BlockHearthgroveLog.isTarred(fuel.getItemDamage()) ? 4800 : 800;
            }
        });
        FMLCommonHandler.instance().bus().register(new TarBucketReturn());
    }

    /**
     * Gives the empty bucket back after tarring (the 1.7.10 tar bucket has no container item). A public named class:
     * FML's generated event handler lives in another class loader and cannot call into an anonymous (package-private)
     * class; in 0.9 that crashed every crafting event (IllegalAccessError).
     */
    public static final class TarBucketReturn {
        @SubscribeEvent
        public void onCraft(PlayerEvent.ItemCraftedEvent event) {
            ItemStack out = event.crafting;
            Block log = hearthgrove.log;
            if (out == null || out.getItem() != Item.getItemFromBlock(log) || !BlockHearthgroveLog.isTarred(out.getItemDamage())) return;
            for (int i = 0; i < event.craftMatrix.getSizeInventory(); i++) {
                ItemStack in = event.craftMatrix.getStackInSlot(i);
                if (in != null && in.getItem() == BLItemRegistry.weedwoodBucketTar) {
                    ItemStack empty = new ItemStack(BLItemRegistry.weedwoodBucket);
                    if (!event.player.inventory.addItemStackToInventory(empty)) event.player.dropPlayerItemWithRandomChoice(empty, false);
                    return;
                }
            }
        }
    }

    /**
     * Ore dictionary as BL 1.7.10 does for its own woods (BLRecipes: weedwood, weedwoodLog, sapTreeLog are logWood):
     * logs are logWood, leaves treeLeaves, saplings treeSapling. Planks are NOT plankWood, like Weedwood planks:
     * otherwise every vanilla/mod wooden recipe (crafting table, chest, sticks, tools) would take Betweenlands planks.
     */
    public static void oreDict(WoodSet s) {
        net.minecraftforge.oredict.OreDictionary.registerOre("logWood", new ItemStack(s.log, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        net.minecraftforge.oredict.OreDictionary.registerOre("treeLeaves", new ItemStack(s.leaves, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        net.minecraftforge.oredict.OreDictionary.registerOre("treeSapling", new ItemStack(s.sapling, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
    }
}
