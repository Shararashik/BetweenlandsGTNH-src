package wod.blbackport.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockCoarseSwampDirt: Swamplands filler and surface patches. Ground, hardness 0.5, drops itself; plants of the
 * Plains type grow on it like on swamp dirt. Tilling (1.12: hoe turns it into swamp dirt) is in
 * {@link wod.blbackport.content.CoarseDirtHoe}.
 */
public class BlockCoarseSwampDirt extends Block {

    public BlockCoarseSwampDirt() {
        super(Material.ground); // ground
        this.setHardness(0.5F);
        this.setStepSound(Block.soundTypeGravel); // gravel sound, as 1.12 SoundType.GROUND
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setHarvestLevel("shovel", 0);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".coarseSwampDirt");
        this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":coarse_swamp_dirt");
    }

    @Override
    public boolean canSustainPlant(IBlockAccess world, int x, int y, int z, ForgeDirection direction, IPlantable plantable) {
        EnumPlantType type = plantable.getPlantType(world, x, y + 1, z);
        return type == EnumPlantType.Plains;
    }
}
