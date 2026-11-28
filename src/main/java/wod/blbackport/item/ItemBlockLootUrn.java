package wod.blbackport.item;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

/** Item of the loot urn: damage = variant << 2 (the block takes the facing from the player). */
public class ItemBlockLootUrn extends ItemBlock {

    public ItemBlockLootUrn(Block block) {
        super(block);
        this.setHasSubtypes(true); // setHasSubtypes
        this.setMaxDamage(0); // setMaxDamage
    }

    @Override
    public int getMetadata(int damage) { // getMetadata
        return damage & 12;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) { // getUnlocalizedName
        return super.getUnlocalizedName(stack) + "." + (((stack.getItemDamage() >> 2) & 3) + 1);
    }
}
