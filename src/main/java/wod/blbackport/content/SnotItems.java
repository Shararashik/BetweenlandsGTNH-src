package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.recipes.misc.AnimatorRecipe;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityRockSnot;

/**
 * Stage 2D items of the Freshwater Urchin and the Rock Snot (1.12 values): Urchin Spike (material; its 1.12 uses, the
 * amphibious armour and spears, are not ported), Snot Pod (places a Rock Snot of your own on top of a block in water;
 * Animator: Snot, fuel 10, life 6 -> Snot Pod), Rock Snot Pearl (food 0, always edible, 16 ticks, +10 experience),
 * Pearled Pear (8 pearls around a Middle Fruit; food 6/0.6, always edible, 32 ticks, +80 experience), Block of Pearl
 * (9 pearls <-> 1).
 */
public final class SnotItems {

    private SnotItems() {
    }

    /** 1.12 ItemRockSnotPearl. */
    public static class Pearl extends ItemFood {
        private final int xp, useTime;

        public Pearl(int hunger, float saturation, int xp, int useTime) {
            super(hunger, saturation, false);
            this.xp = xp;
            this.useTime = useTime;
            this.setAlwaysEdible(); // setAlwaysEdible
        }

        @Override
        public int getMaxItemUseDuration(ItemStack stack) { // getMaxItemUseDuration
            return this.useTime;
        }

        @Override
        protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) { // onFoodEaten
            if (!world.isRemote) {
                player.addExperience(this.xp); // addExperience
                world.playSoundEffect(player.posX, player.posY + 0.5D, player.posZ, "random.orb", 0.5F, 0.8F + world.rand.nextFloat() * 0.4F);
            }
            super.onFoodEaten(stack, world, player);
        }
    }

    /** 1.12 ItemSnotPod: on the top face of a block, in water, spawns a Rock Snot placed by the player. */
    public static class SnotPod extends Item {
        public SnotPod() {
            this.setMaxStackSize(1);
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) { // onItemUse
            if (!world.isRemote && side == 1) {
                EntityRockSnot snot = new EntityRockSnot(world);
                snot.placedByPlayer = true;
                snot.setPosition(x + 0.5D, y + 1.0D, z + 0.5D);
                if (snot.getCanSpawnHere()) { // getCanSpawnHere: in water, not peaceful
                    snot.markFromEgg();
                    world.spawnEntityInWorld(snot);
                    if (!player.capabilities.isCreativeMode) --stack.stackSize;
                }
            }
            return true;
        }
    }

    public static void register() {
        String m = WoDBetweenlandsBackport.MODID;
        WoDBetweenlandsBackport.urchinSpike = new Item().setUnlocalizedName(m + ".urchinSpike").setTextureName(m + ":urchin_spike").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(WoDBetweenlandsBackport.urchinSpike, "urchinSpike");
        WoDBetweenlandsBackport.snotPod = new SnotPod().setUnlocalizedName(m + ".snotPod").setTextureName(m + ":snot_pod").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(WoDBetweenlandsBackport.snotPod, "snotPod");
        WoDBetweenlandsBackport.rockSnotPearl = new Pearl(0, 0.0F, 10, 16).setUnlocalizedName(m + ".rockSnotPearl").setTextureName(m + ":rock_snot_pearl")
                .setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(WoDBetweenlandsBackport.rockSnotPearl, "rockSnotPearl");
        WoDBetweenlandsBackport.pearledPear = new Pearl(6, 0.6F, 80, 32).setUnlocalizedName(m + ".pearledPear").setTextureName(m + ":pearled_pear")
                .setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(WoDBetweenlandsBackport.pearledPear, "pearledPear");
        Block pearlBlock = new BackportStone.Simple(Material.rock, "pearlBlock", "pearl_block", 1.5F, 10.0F, Block.soundTypeStone);
        GameRegistry.registerBlock(pearlBlock, "pearlBlock");
        WoDBetweenlandsBackport.pearlBlock = pearlBlock;

        GameRegistry.addShapedRecipe(new ItemStack(pearlBlock), "xxx", "xxx", "xxx", 'x', WoDBetweenlandsBackport.rockSnotPearl);
        GameRegistry.addShapelessRecipe(new ItemStack(WoDBetweenlandsBackport.rockSnotPearl, 9), pearlBlock);
        GameRegistry.addShapedRecipe(new ItemStack(WoDBetweenlandsBackport.pearledPear), "###", "#P#", "###", '#', WoDBetweenlandsBackport.rockSnotPearl,
                'P', BLItemRegistry.middleFruit);
        AnimatorRecipe.addRecipe(new AnimatorRecipe(new ItemStack(WoDBetweenlandsBackport.snot), 10, 6, new ItemStack(WoDBetweenlandsBackport.snotPod)));
    }
}
