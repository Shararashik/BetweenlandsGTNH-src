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
 * 1.12 BlockGiantRoot: the wood of the giant roots (texture root_top). Holds leaves (the leafy branches of the roots)
 * and plains plants, beach plants next to water.
 */
public class BlockGiantRoot extends Block {

    public BlockGiantRoot() {
        super(Material.wood); // wood
        this.setHardness(2.0F);
        this.setStepSound(Block.soundTypeWood);
        this.setHarvestLevel("axe", 0);
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".giantRoot");
        this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":giant_root");
    }

    @Override
    public boolean canSustainLeaves(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean isWood(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean canSustainPlant(IBlockAccess world, int x, int y, int z, ForgeDirection direction, IPlantable plantable) {
        if (super.canSustainPlant(world, x, y, z, direction, plantable)) return true;
        EnumPlantType type = plantable.getPlantType(world, x + direction.offsetX, y + direction.offsetY, z + direction.offsetZ);
        if (type == EnumPlantType.Plains) return true;
        if (type == EnumPlantType.Beach) {
            return world.getBlock(x + 1, y, z).getMaterial() == Material.water
                    || world.getBlock(x - 1, y, z).getMaterial() == Material.water
                    || world.getBlock(x, y, z + 1).getMaterial() == Material.water
                    || world.getBlock(x, y, z - 1).getMaterial() == Material.water;
        }
        return false;
    }
}
