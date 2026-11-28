package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import thebetweenlands.blocks.tree.BlockBLLeaves;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Leaves of the backported trees: BL 1.7.10 leaves (decay, 1/35 sapling drop, leaf particles) with the 1.12 texture
 * (fancy) and a generated opaque one (fast), dropping their own sapling. Not tinted, like 1.12 (cube_all model).
 */
public class BlockBackportLeaves extends BlockBLLeaves {

    private final String texture;
    private Block sapling;
    @SideOnly(Side.CLIENT)
    private IIcon fancy, fast;

    public BlockBackportLeaves(String name, String texture) {
        super(name);
        this.texture = texture;
        this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
    }

    public BlockBackportLeaves setSapling(Block sapling) {
        this.sapling = sapling;
        return this;
    }

    @Override
    public String getLocalizedName() { // getLocalizedName
        return StatCollector.translateToLocal(this.getUnlocalizedName() + ".name");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.fancy = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":" + this.texture + "_fancy");
        this.fast = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":" + this.texture + "_fast");
        this.blockIcon = this.fancy;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return Minecraft.getMinecraft().gameSettings.fancyGraphics ? this.fancy : this.fast; // fancyGraphics
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) { // getItemDropped
        return Item.getItemFromBlock(this.sapling);
    }
}
