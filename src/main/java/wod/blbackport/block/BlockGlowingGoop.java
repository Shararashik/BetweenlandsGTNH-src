package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockGlowingGoop: a glowing blob (light 0.8 = 12) stuck to a solid face, meta = facing away from the support
 * (0 down .. 5 east). Breaks instantly, falls off when the support goes, no collision, translucent.
 * The blob is drawn as its 12x4x12 outer box (the 1.12 model adds an 8x2x8 inner core). The 1.12 underwater variant
 * (goop that keeps the water around it) is not ported: in water the goop replaces the water block.
 */
public class BlockGlowingGoop extends Block {

    public BlockGlowingGoop() {
        super(Material.glass); // glass
        this.setLightLevel(0.8F); // setLightLevel
        this.setHardness(0.0F);
        this.setResistance(2.0F);
        this.setStepSound(Block.soundTypeCloth); // cloth (1.12 SLIME sound is not in 1.7.10)
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".glowingGoop");
        this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":glowing_goop");
    }

    @Override
    public boolean isOpaqueCube() { // isOpaqueCube
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() { // renderAsNormalBlock
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() { // getRenderBlockPass: translucent
        return 1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) { // getCollisionBoundingBoxFromPool
        return null;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) { // setBlockBoundsBasedOnState
        switch (world.getBlockMetadata(x, y, z) & 7) {
            case 0: this.setBlockBounds(0.125F, 0.75F, 0.125F, 0.875F, 1.0F, 0.875F); break; // hangs from the ceiling
            case 2: this.setBlockBounds(0.125F, 0.125F, 0.75F, 0.875F, 0.875F, 1.0F); break; // facing north: on the south block
            case 3: this.setBlockBounds(0.125F, 0.125F, 0.0F, 0.875F, 0.875F, 0.25F); break;
            case 4: this.setBlockBounds(0.75F, 0.125F, 0.125F, 1.0F, 0.875F, 0.875F); break;
            case 5: this.setBlockBounds(0.0F, 0.125F, 0.125F, 0.25F, 0.875F, 0.875F); break;
            default: this.setBlockBounds(0.125F, 0.0F, 0.125F, 0.875F, 0.25F, 0.875F); // on the floor
        }
    }

    @Override
    public void setBlockBoundsForItemRender() { // setBlockBoundsForItemRender
        this.setBlockBounds(0.125F, 0.0F, 0.125F, 0.875F, 0.25F, 0.875F);
    }

    /** The support is the neighbour opposite to the facing; it must have a solid face toward the goop. */
    public static boolean canStay(World world, int x, int y, int z, int facing) {
        ForgeDirection f = ForgeDirection.getOrientation(facing);
        return world.isSideSolid(x - f.offsetX, y - f.offsetY, z - f.offsetZ, f);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) { // canPlaceBlockOnSide
        return canStay(world, x, y, z, side);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) { // canPlaceBlockAt
        for (int f = 0; f < 6; f++) if (canStay(world, x, y, z, f)) return true;
        return false;
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hx, float hy, float hz, int meta) { // onBlockPlaced
        return side;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) { // onNeighborBlockChange
        if (!canStay(world, x, y, z, world.getBlockMetadata(x, y, z) & 7)) {
            this.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0); // dropBlockAsItem
            world.setBlockToAir(x, y, z); // setBlockToAir
        }
    }

    @Override
    public int damageDropped(int meta) { // damageDropped
        return 0;
    }
}
