package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.util.PosRandom;

/** 1.12 LOG_NIBBLETWIG: four equally weighted bark textures chosen by block position (blockstate variants). */
public class BlockNibbletwigLog extends BlockBackportLog {

    @SideOnly(Side.CLIENT)
    private IIcon[] sides;
    @SideOnly(Side.CLIENT)
    private IIcon top;

    public BlockNibbletwigLog() {
        super(Material.wood, "nibbletwigLog"); // wood
    }

    @Override
    protected int[] types() {
        return new int[]{0};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.sides = new IIcon[4];
        for (int i = 0; i < 4; i++) this.sides[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":nibbletwig/log_" + (i + 1));
        this.top = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":nibbletwig/log_top");
        this.blockIcon = this.sides[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getSideIcon(int type) { // getSideIcon
        return this.sides[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getTopIcon(int type) { // getTopIcon
        return this.top;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) { // getIcon(world)
        int axis = world.getBlockMetadata(x, y, z) & 12;
        boolean end = axis == 0 && side < 2 || axis == 4 && side >= 4 || axis == 8 && (side == 2 || side == 3);
        return end ? this.top : this.sides[PosRandom.weighted(x, y, z, 4)];
    }
}
