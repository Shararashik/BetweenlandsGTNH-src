package wod.blbackport.item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/** 1.12 ItemSpiritFruit: 4 food, 1.2 saturation, always edible, Regeneration II 5 s and Absorption 2 min, rare, glint. */
public class ItemSpiritFruit extends ItemFood {

    public ItemSpiritFruit() {
        super(4, 1.2F, false);
        this.setAlwaysEdible(); // setAlwaysEdible
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".spiritFruit");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":spirit_fruit");
        this.setCreativeTab(BLCreativeTabs.items);
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) { // onFoodEaten
        if (!world.isRemote) {
            player.addPotionEffect(new PotionEffect(Potion.regeneration.id, 100, 1)); // regeneration
            player.addPotionEffect(new PotionEffect(Potion.field_76444_x.id, 2400, 0)); // absorption
        }
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.rare;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack) { // hasEffect
        return true;
    }
}
