package wod.blbackport.item;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

/** Item of the backported logs: damage = block meta (type, 12 = bark); type 1 of the Hearthgrove log is tarred. */
public class ItemBlockBackportLog extends ItemBlock {

    public ItemBlockBackportLog(Block block) {
        super(block);
        this.setHasSubtypes(true); // setHasSubtypes
        this.setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) { // getMetadata
        return damage;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName(stack) + ((stack.getItemDamage() & 1) != 0 ? "Tarred" : "");
    }
}
