package wod.blbackport.item;

import net.minecraft.block.Block;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

/** ItemBlock with the rare rarity (1.12 BlockSaplingSpiritTree.getItemBlock). */
public class ItemBlockRare extends ItemBlock {

    public ItemBlockRare(Block block) {
        super(block);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.rare;
    }
}
