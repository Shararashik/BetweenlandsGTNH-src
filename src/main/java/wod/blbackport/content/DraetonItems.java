package wod.blbackport.content;

import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.Censer;
import wod.blbackport.entity.draeton.EntityDraeton;
import wod.blbackport.entity.draeton.EntityPullerChiromaw;
import wod.blbackport.entity.draeton.EntityPullerFirefly;

/**
 * Stage 8 item 7b: the Draeton items (1.12 ItemDraeton, draeton_balloon, draeton_burner, lurker_skin_patch) and recipes
 * (1.12 shapes; the ancient remnants of the burner are octine ingots, as for the wind chime). Burner fuel: sulfur of BL,
 * of MineFantasy 2 and anything in an ore name with "sulfur"/"sulphur" (author; 1.12: Shallowbreath fluid).
 */
public final class DraetonItems {

    public static Item draeton, draetonBalloon, draetonBurner, lurkerSkinPatch, dragonfly, upgradeAnchor, upgradeFurnace, upgradeCrafting;
    /** Burner fuel per sulfur (config general "Draeton Sulfur Fuel"; the burner burns 1 a tick, +1 per leak, max 24000). */
    public static int sulfurFuel = 1200;

    private DraetonItems() {}

    public static void register(int draetonId, int chiromawPullerId, int fireflyPullerId, int dragonflyPullerId) {
        EntityRegistry.registerModEntity(wod.blbackport.entity.draeton.EntityPullerDragonfly.class, "pullerDragonfly", dragonflyPullerId, WoDBetweenlandsBackport.instance, 160, 1, true);
        EntityRegistry.registerModEntity(EntityDraeton.class, "draeton", draetonId, WoDBetweenlandsBackport.instance, 160, 1, true);
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(wod.blbackport.entity.draeton.DraetonFurnace.class, WoDBetweenlandsBackport.MODID + ":draetonFurnace"); // 0.125: TileEntity.writeToNBT needs a mapping
        EntityRegistry.registerModEntity(EntityPullerChiromaw.class, "pullerChiromaw", chiromawPullerId, WoDBetweenlandsBackport.instance, 160, 1, true);
        EntityRegistry.registerModEntity(EntityPullerFirefly.class, "pullerFirefly", fireflyPullerId, WoDBetweenlandsBackport.instance, 160, 1, true);
        draeton = new ItemDraeton();
        draetonBalloon = simple("draetonBalloon", "draeton/draeton_balloon", 64, null);
        draetonBurner = simple("draetonBurner", "draeton/draeton_burner", 64, null);
        lurkerSkinPatch = simple("lurkerSkinPatch", "draeton/lurker_skin_patch", 64, "tooltip.wodblbackport.lurkerSkinPatch");
        GameRegistry.registerItem(draeton, "draeton");
        GameRegistry.registerItem(draetonBalloon, "draetonBalloon");
        GameRegistry.registerItem(draetonBurner, "draetonBurner");
        GameRegistry.registerItem(lurkerSkinPatch, "lurkerSkinPatch");
        dragonfly = new Item() { // 0.120: a dragonfly caught with the BL net; right click on a block lets it go
            @Override
            public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy, float hz) {
                if (w.isRemote) return true;
                net.minecraftforge.common.util.ForgeDirection d = net.minecraftforge.common.util.ForgeDirection.getOrientation(side);
                thebetweenlands.entities.mobs.EntityDragonFly e = new thebetweenlands.entities.mobs.EntityDragonFly(w);
                e.setLocationAndAngles(x + d.offsetX + 0.5D, y + d.offsetY, z + d.offsetZ + 0.5D, 0, 0);
                if (s.hasDisplayName()) e.setCustomNameTag(s.getDisplayName());
                w.spawnEntityInWorld(e);
                if (!p.capabilities.isCreativeMode) --s.stackSize;
                return true;
            }
        };
        dragonfly.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".dragonfly").setTextureName(WoDBetweenlandsBackport.MODID + ":draeton/dragonfly").setCreativeTab(BLCreativeTabs.items).setMaxStackSize(1);
        GameRegistry.registerItem(dragonfly, "dragonfly");
        // 0.124 (7c): upgrades; drawn as their 3D models (RenderDraeton.UpgradeItemRenderer)
        upgradeAnchor = simple("draetonUpgradeAnchor", "draeton/draeton_burner", 1, "tooltip.wodblbackport.draetonUpgradeAnchor");
        upgradeFurnace = simple("draetonUpgradeFurnace", "draeton/draeton_burner", 1, "tooltip.wodblbackport.draetonUpgradeFurnace");
        upgradeCrafting = simple("draetonUpgradeCrafting", "draeton/draeton_burner", 1, "tooltip.wodblbackport.draetonUpgradeCrafting");
        GameRegistry.registerItem(upgradeAnchor, "draetonUpgradeAnchor");
        GameRegistry.registerItem(upgradeFurnace, "draetonUpgradeFurnace");
        GameRegistry.registerItem(upgradeCrafting, "draetonUpgradeCrafting");
    }

    public static void addRecipes() {
        ItemStack lurker = ItemGeneric.createStack(EnumItemGeneric.LURKER_SKIN, 1);
        GameRegistry.addShapelessRecipe(new ItemStack(lurkerSkinPatch, 4), ItemGeneric.createStack(EnumItemGeneric.TAR_DRIP, 1), lurker);
        // 0.127 (author): a chiromaw barb in the middle of the rubber row (1.12: "LLL", "RRR", "R R")
        GameRegistry.addShapedRecipe(new ItemStack(draetonBalloon), "LLL", "RCR", "R R", 'L', lurker, 'R', ItemGeneric.createStack(EnumItemGeneric.RUBBER_BALL, 1),
                'C', WoDBetweenlandsBackport.chiromawBarb);
        GameRegistry.addShapedRecipe(new ItemStack(draetonBurner), "AAA", "ACA", " E ", 'A', ItemGeneric.createStack(EnumItemGeneric.OCTINE_INGOT, 1),
                'C', Censer.censer, 'E', WoDBetweenlandsBackport.undyingEmber);
        GameRegistry.addShapedRecipe(new ItemStack(draeton), "BBB", "RER", "SWS", 'B', draetonBalloon, 'R', ItemGeneric.createStack(EnumItemGeneric.SWAMP_REED_ROPE, 1),
                'E', draetonBurner, 'S', ItemGeneric.createStack(EnumItemGeneric.SYRMORITE_INGOT, 1), 'W', BLItemRegistry.weedwoodRowboat);
        // 0.124: upgrades, 1.12 shapes; the grappling hook of the anchor (not in 1.7.10) is the shambler tongue it is made from
        ItemStack stick = ItemGeneric.createStack(EnumItemGeneric.WEEDWOOD_STICK, 1);
        ItemStack slab = new ItemStack(thebetweenlands.blocks.BLBlockRegistry.weedwoodPlankSlab);
        GameRegistry.addShapedRecipe(new ItemStack(upgradeAnchor), " R ", "SGS", " S ", 'R', ItemGeneric.createStack(EnumItemGeneric.SWAMP_REED_ROPE, 1),
                'S', ItemGeneric.createStack(EnumItemGeneric.SYRMORITE_INGOT, 1), 'G', WoDBetweenlandsBackport.shamblerTongue);
        GameRegistry.addShapedRecipe(new ItemStack(upgradeCrafting), "WCW", "SIS", 'W', slab, 'C', thebetweenlands.blocks.BLBlockRegistry.weedwoodCraftingTable,
                'S', stick, 'I', ItemGeneric.createStack(EnumItemGeneric.OCTINE_INGOT, 1));
        GameRegistry.addShapedRecipe(new ItemStack(upgradeFurnace), "WFW", "SIS", 'W', slab, 'F', thebetweenlands.blocks.BLBlockRegistry.furnaceBL,
                'S', stick, 'I', ItemGeneric.createStack(EnumItemGeneric.SYRMORITE_INGOT, 1));
    }

    private static Item simple(String name, String texture, int stack, final String tooltip) {
        Item i = new Item() {
            @Override
            @SuppressWarnings({"rawtypes", "unchecked"})
            public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
                if (tooltip != null) list.add("§7" + StatCollector.translateToLocal(tooltip));
            }
        };
        i.setUnlocalizedName(WoDBetweenlandsBackport.MODID + "." + name);
        i.setTextureName(WoDBetweenlandsBackport.MODID + ":" + texture);
        i.setCreativeTab(BLCreativeTabs.items);
        i.setMaxStackSize(stack);
        return i;
    }

    public static boolean isSulfur(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        ItemStack bl = ItemGeneric.createStack(EnumItemGeneric.SULFUR, 1);
        if (s.getItem() == bl.getItem() && s.getItemDamage() == bl.getItemDamage()) return true;
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(s.getItem());
        if (id != null && id.modId.toLowerCase().startsWith("minefantasy") && id.name.toLowerCase().contains("sulfur")) return true;
        for (int o : OreDictionary.getOreIDs(s)) {
            String n = OreDictionary.getOreName(o).toLowerCase();
            if ((n.contains("sulfur") || n.contains("sulphur")) && !n.startsWith("ore") && !n.startsWith("block")) return true;
        }
        return false;
    }

    public static boolean isFurnaceUpgrade(ItemStack s) { return s != null && s.getItem() == upgradeFurnace; }

    public static boolean isCraftingUpgrade(ItemStack s) { return s != null && s.getItem() == upgradeCrafting; }

    public static boolean isStorageUpgrade(ItemStack s) { return s != null && s.getItem() == BLItemRegistry.lurkerSkinPouch; }

    public static boolean isAnchorUpgrade(ItemStack s) { return s != null && s.getItem() == upgradeAnchor; }

    public static boolean isUtilityUpgrade(ItemStack s) { return isFurnaceUpgrade(s) || isCraftingUpgrade(s) || isStorageUpgrade(s); }

    public static boolean isPullerItem(ItemStack s) {
        if (s == null) return false;
        Item i = s.getItem();
        return i == ChiromawPets.chiromawTame || i == ChiromawPets.chiromawTameLightning || i == BLItemRegistry.fireFly || i == dragonfly;
    }

    /** The puller entity for a puller slot item (not spawned). */
    public static Entity createPuller(ItemStack s, World world) {
        Item i = s.getItem();
        if (i == BLItemRegistry.fireFly) return new EntityPullerFirefly(world);
        if (i == dragonfly) {
            wod.blbackport.entity.draeton.EntityPullerDragonfly e = new wod.blbackport.entity.draeton.EntityPullerDragonfly(world);
            if (s.hasDisplayName()) e.setCustomNameTag(s.getDisplayName());
            return e;
        }
        if (i == ChiromawPets.chiromawTame || i == ChiromawPets.chiromawTameLightning) {
            EntityPullerChiromaw e = new EntityPullerChiromaw(world);
            if (s.hasTagCompound() && s.getTagCompound().hasKey("Entity")) {
                NBTTagCompound n = s.getTagCompound().getCompoundTag("Entity");
                e.readFromNBT(n); // readFromNBT
            } else {
                e.setElectricBoogaloo(i == ChiromawPets.chiromawTameLightning);
            }
            if (s.hasDisplayName()) e.setCustomNameTag(s.getDisplayName()); // custom name
            return e;
        }
        return null;
    }

    /** 1.12 ItemDraeton: placed on the top of a block, where there is room. */
    public static class ItemDraeton extends Item {
        ItemDraeton() {
            this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".draeton");
            this.setTextureName(WoDBetweenlandsBackport.MODID + ":draeton/draeton_balloon");
            this.setCreativeTab(BLCreativeTabs.items);
            this.setMaxStackSize(1);
        }

        @Override
        public EnumRarity getRarity(ItemStack s) { return EnumRarity.uncommon; }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) {
            if (side != 1) return false;
            if (world.isRemote) return true;
            EntityDraeton d = new EntityDraeton(world);
            d.setLocationAndAngles(x + hx, y + hy, z + hz, player.rotationYaw, 0.0F);
            if (!world.getCollidingBoundingBoxes(d, d.boundingBox.expand(1, 0, 1).addCoord(0, 3, 0)).isEmpty()) return false;
            world.spawnEntityInWorld(d);
            if (!player.capabilities.isCreativeMode) --stack.stackSize;
            return true;
        }
    }
}
