package wod.blbackport.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 ItemSpiritTreeFaceMaskSmallAnimated: the small mask brought to life in the Animator (small mask,
 * fuel 24, life 24). Rare, BL specials tab, animated icon; held in hand it now and then (1 in 60 per tick) makes the
 * small face's living sound. In 1.12 it is an ingredient of the Living Weedwood Shield and the Grub Hub.
 */
public class ItemSpiritTreeFaceMaskSmallAnimated extends Item {

    public ItemSpiritTreeFaceMaskSmallAnimated() {
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".spiritTreeFaceSmallMaskAnimated");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":spirit_tree_face_small_mask_animated");
        this.setCreativeTab(thebetweenlands.creativetabs.BLCreativeTabs.specials);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) { return EnumRarity.rare; }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) { // onUpdate
        if (world.isRemote || !(entity instanceof EntityLivingBase)) return;
        if (((EntityLivingBase) entity).getHeldItem() == stack && world.rand.nextInt(60) == 0) {
            world.playSoundEffect(entity.posX, entity.posY + entity.height / 2, entity.posZ,
                    WoDBetweenlandsBackport.MODID + ":spiritTreeFace.smallLiving", 0.35F, 1.4F);
        }
    }
}
