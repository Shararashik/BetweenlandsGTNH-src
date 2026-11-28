package wod.blbackport.content;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.entities.mobs.EntityMireSnailEgg;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.herblore.ItemGenericCrushed;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 3.9.6 food (stage 8). White pear (middle fruit), its seeds and White Pear Jello already exist in Betweenlands 1.7.10.
 * New (numbers as 1.12 ItemRegistry):
 * - Mire Snail Egg (2 / 0.2, stack 1): right click on a Betweenlands 1.7.10 mire snail egg (the one snails lay when
 *   bred) picks it up with its hatch time (1.12 EntityMireSnailEgg.processInteract); used on a block it is put back and
 *   goes on hatching. Smelts into Cooked Mire Snail Egg (8 / 1.0).
 * - Mire Scramble (12 / 1.0): weedwood bowl + cooked snail egg + yellow dotted fungus; the bowl comes back.
 * - Weeping Blue Petal Salad (6 / 1.2, always edible): weedwood bowl + 6 weeping blue petals; Ripening III for 4200
 *   ticks (1.12: amplifier 2), the bowl comes back.
 * - Sushi (5 / 1.0): 3 swamp kelp / 3 raw anadia meat / 3 ground lichen -> 3.
 * Spoilage is set in the EnviroMine profile (config/enviromine/profiles/default/CustomProperties/wodblbackport.cfg).
 */
public final class BLFoods {

    public static Item mireSnailEgg, mireSnailEggCooked, mireScramble, weepingBluePetalSalad, sushi;

    private BLFoods() {}

    public static void register() {
        mireSnailEgg = new SnailEgg();
        mireSnailEggCooked = food(new ItemFood(8, 1.0F, false), "mireSnailEggCooked", "cooked_snail_egg");
        mireScramble = food(new BowlFood(12, 1.0F, false), "mireScramble", "mire_scramble");
        weepingBluePetalSalad = food(new BowlFood(6, 1.2F, true), "weepingBluePetalSalad", "weeping_blue_petal_salad");
        sushi = food(new ItemFood(5, 1.0F, false), "sushi", "sushi");
        GameRegistry.registerItem(mireSnailEgg, "mireSnailEgg");
        GameRegistry.registerItem(mireSnailEggCooked, "mireSnailEggCooked");
        GameRegistry.registerItem(mireScramble, "mireScramble");
        GameRegistry.registerItem(weepingBluePetalSalad, "weepingBluePetalSalad");
        GameRegistry.registerItem(sushi, "sushi");

        GameRegistry.addSmelting(mireSnailEgg, new ItemStack(mireSnailEggCooked), 0.35F);
        ItemStack bowl = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_BOWL, 1);
        GameRegistry.addShapelessRecipe(new ItemStack(mireScramble), bowl, mireSnailEggCooked, BLItemRegistry.yellowDottedFungus);
        ItemStack petal = new ItemStack(BLItemRegistry.weepingBluePetal);
        GameRegistry.addShapelessRecipe(new ItemStack(weepingBluePetalSalad), bowl, petal, petal, petal, petal, petal, petal);
        GameRegistry.addRecipe(new ItemStack(sushi, 3), "kkk", "aaa", "lll",
                'k', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_KELP, 1),
                'a', WoDBetweenlandsBackport.anadiaMeatRaw,
                'l', ItemGenericCrushed.createStack(ItemGenericCrushed.EnumItemGenericCrushed.GROUND_LICHEN, 1));

        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private static Item food(Item i, String name, String texture) {
        return i.setUnlocalizedName(WoDBetweenlandsBackport.MODID + "." + name).setTextureName(WoDBetweenlandsBackport.MODID + ":food/" + texture)
                .setCreativeTab(BLCreativeTabs.items);
    }

    /** Dish in a weedwood bowl (1.12 getContainerItem): the bowl goes back to the inventory or is dropped. */
    public static class BowlFood extends ItemFood {
        private final boolean salad;

        public BowlFood(int heal, float saturation, boolean salad) {
            super(heal, saturation, false);
            this.salad = salad;
            this.setMaxStackSize(1); // stack 1 like vanilla stews
            if (salad) this.setAlwaysEdible(); // setAlwaysEdible
        }

        @Override
        public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) { // onEaten
            ItemStack rest = super.onEaten(stack, world, player);
            if (this.salad && !world.isRemote) {
                player.addPotionEffect(ElixirEffectRegistry.EFFECT_RIPENING.createEffect(4200, 2));
            }
            ItemStack bowl = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_BOWL, 1);
            if (rest == null || rest.stackSize <= 0) return bowl;
            if (!player.inventory.addItemStackToInventory(bowl)) player.dropPlayerItemWithRandomChoice(bowl, false);
            return rest;
        }
    }

    /** 1.12 ItemMireSnailEgg: raw food that carries a laid egg (NBT "egg") and puts it back on a block. */
    public static class SnailEgg extends ItemFood {
        public SnailEgg() {
            super(2, 0.2F, false);
            this.setMaxStackSize(1);
            this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".mireSnailEgg");
            this.setTextureName(WoDBetweenlandsBackport.MODID + ":food/mire_snail_egg");
            this.setCreativeTab(BLCreativeTabs.items);
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) { // onItemUse
            if (world.isRemote) return true;
            int[] d = {0, 0, 0};
            switch (side) {
                case 0: d[1] = -1; break;
                case 1: d[1] = 1; break;
                case 2: d[2] = -1; break;
                case 3: d[2] = 1; break;
                case 4: d[0] = -1; break;
                default: d[0] = 1; break;
            }
            EntityMireSnailEgg egg = new EntityMireSnailEgg(world);
            if (stack.hasTagCompound() && stack.getTagCompound().hasKey("egg")) {
                egg.readEntityFromNBT(stack.getTagCompound().getCompoundTag("egg")); // readEntityFromNBT
            }
            egg.setLocationAndAngles(x + d[0] + 0.5D, y + d[1] + (d[1] < 0 ? 1.0D - egg.height : 0.005D), z + d[2] + 0.5D, 0, 0); // in the block next to the clicked side
            if (!egg.handleLavaMovement()) return false; // getCanSpawnHere: room for it
            world.spawnEntityInWorld(egg);
            egg.playLivingSound(); // playLivingSound
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return true;
        }
    }

    public static class Events {
        /** 1.12 EntityMireSnailEgg.processInteract: right click picks the egg up as an item (it keeps its hatch time). */
        @SubscribeEvent
        public void onInteract(EntityInteractEvent event) {
            if (!(event.target instanceof EntityMireSnailEgg) || event.target.isDead) return;
            event.setCanceled(true);
            if (event.entityPlayer.worldObj.isRemote) return;
            ItemStack item = new ItemStack(mireSnailEgg);
            NBTTagCompound tag = new NBTTagCompound();
            ((EntityMireSnailEgg) event.target).writeEntityToNBT(tag); // writeEntityToNBT
            item.setTagInfo("egg", tag); // setTagInfo
            if (!event.entityPlayer.inventory.addItemStackToInventory(item)) event.entityPlayer.dropPlayerItemWithRandomChoice(item, false);
            event.target.setDead(); // setDead
        }
    }
}
