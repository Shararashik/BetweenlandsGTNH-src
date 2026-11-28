package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 cracked and mossy cragrock bricks and tiles (building blocks of the 3.9.6 underwater ruins; 1.7.10 has only
 * the plain cragrock bricks and tiles). Plain stone blocks with the 1.12 textures, cragrock hardness.
 */
public final class CragrockVariants {

    public static Block bricksCracked, bricksMossy, tilesCracked, tilesMossy;

    private CragrockVariants() {}

    private static Block make(String name, String texture) {
        Block b = new Block(Material.rock) { }; // rock
        b.setHardness(1.5F).setResistance(10.0F); // setHardness, setResistance
        b.setStepSound(Block.soundTypeStone); // soundTypePiston (stone)
        b.setBlockName(WoDBetweenlandsBackport.MODID + "." + name); // setBlockName
        b.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":" + texture); // setBlockTextureName
        b.setCreativeTab(BLCreativeTabs.blocks);
        GameRegistry.registerBlock(b, name);
        return b;
    }

    public static void register() {
        bricksCracked = make("cragrockBricksCracked", "cragrock_bricks_cracked");
        bricksMossy = make("cragrockBricksMossy", "cragrock_bricks_mossy");
        tilesCracked = make("cragrockTilesCracked", "cragrock_tiles_cracked");
        tilesMossy = make("cragrockTilesMossy", "cragrock_tiles_mossy");
    }
}
