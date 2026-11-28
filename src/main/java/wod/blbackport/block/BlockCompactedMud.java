package wod.blbackport.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockCompactedMud: mud that everything can walk on (a solid full block, no sinking), hardness 1, shovel, ground
 * sound (here gravel, as 1.7.10 mud). Top block of Sludge Plains Clearing; in 1.12 also the Sludge Worm Dungeon.
 */
public class BlockCompactedMud extends Block {

    public BlockCompactedMud() {
        super(Material.ground); // ground
        this.setHardness(1.0F);
        this.setStepSound(Block.soundTypeGravel); // soundTypeGravel
        this.setHarvestLevel("shovel", 0);
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".compactedMud");
        this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":compacted_mud");
    }
}
