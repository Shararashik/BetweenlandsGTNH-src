package wod.blbackport.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 ItemNibblestick: 1 hunger, 0.1 saturation, and 0-3 experience when eaten (nextInt(4)). The 1.12 food sickness
 * ("hatred" grows 4x faster for this item) does not exist in BL 1.7.10; SpiceOfLife does the same job here.
 */
public class ItemNibblestick extends ItemFood {

    public ItemNibblestick() {
        super(1, 0.1F, false);
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".nibblestick");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":nibblestick");
        this.setCreativeTab(BLCreativeTabs.items);
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) { // onFoodEaten
        int xp = world.rand.nextInt(4);
        if (xp > 0 && !world.isRemote) {
            player.addExperience(xp); // addExperience
            world.playSoundAtEntity(player, "random.orb", 0.5F, 0.8F + world.rand.nextFloat() * 0.4F);
        }
        super.onFoodEaten(stack, world, player);
    }
}
