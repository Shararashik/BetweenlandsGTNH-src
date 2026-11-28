package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.StatCollector;
import net.minecraft.world.gen.feature.WorldGenerator;
import thebetweenlands.blocks.tree.BlockBLSapling;
import wod.blbackport.WoDBetweenlandsBackport;

/** Sapling of a backported tree: BL 1.7.10 sapling (swamp grass/dirt, dead grass) growing the 1.12 tree. */
public class BlockBackportSapling extends BlockBLSapling {

    private final String texture;

    public BlockBackportSapling(String name, String texture, WorldGenerator tree) {
        super(name);
        this.texture = texture;
        this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
        this.setTreeGenerator(tree);
    }

    @Override
    public String getLocalizedName() {
        return StatCollector.translateToLocal(this.getUnlocalizedName() + ".name");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.blockIcon = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":" + this.texture);
    }
}
