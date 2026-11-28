package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 WorldGenSimulacrum and its three subclasses: from an air spot down through at most 8 air blocks, on a solid
 * top face a simulacrum with a random model and facing. Deepman: on betweenstone. Lake Cavern: on pitstone with water
 * 3 blocks to a side (1 or 2 below). Rootman: on a giant root under a floating island with grass or dirt on top.
 * Not ported: the offering table with an offering beside two thirds of the Deepman / Lake Cavern ones (no offering
 * table and ground item tile in 1.7.10), the 0..2 mud flower pot candles around them, and the random effect.
 */
public class WorldGenSimulacrum {

    public static final int DEEPMAN = 0, LAKE_CAVERN = 1, ROOTMAN = 2;

    private WorldGenSimulacrum() {
    }

    public static boolean generate(World world, Random rand, int x, int y, int z, int kind) {
        if (!world.isAirBlock(x, y, z)) return false; // isAirBlock
        int drop = kind == LAKE_CAVERN ? 14 : 8; // 0.42: lake caverns are searched from above the cave water level (y 20) down
        for (int i = 0; i < drop && world.isAirBlock(x, y, z); i++) y--;
        y++;
        if (!world.isAirBlock(x, y, z) || !world.isSideSolid(x, y - 1, z, ForgeDirection.UP) || !canGenerateHere(world, x, y, z, kind)) return false;
        Block block = kind == DEEPMAN ? WoDBetweenlandsBackport.simulacrumDeepman
                : kind == LAKE_CAVERN ? WoDBetweenlandsBackport.simulacrumLakeCavern : WoDBetweenlandsBackport.simulacrumRootman;
        int meta = rand.nextInt(3) << 2 | rand.nextInt(4);
        world.setBlock(x, y, z, block, meta, 2);
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] %s at %d %d %d", block.getUnlocalizedName(), x, y, z);
        return true;
    }

    private static boolean canGenerateHere(World world, int x, int y, int z, int kind) {
        Block below = world.getBlock(x, y - 1, z);
        if (kind == DEEPMAN) return below == BLBlockRegistry.betweenstone;
        if (kind == LAKE_CAVERN) {
            if (below != BLBlockRegistry.pitstone) return false;
            int[][] d = {{0, -3}, {0, 3}, {-3, 0}, {3, 0}};
            for (int[] o : d) {
                if (world.getBlock(x + o[0], y - 1, z + o[1]).getMaterial() == Material.water
                        || world.getBlock(x + o[0], y - 2, z + o[1]).getMaterial() == Material.water) return true;
            }
            return false;
        }
        // Rootman: 1.12 surface above > LAYER_HEIGHT + 24 (just under the lowest floating island), grass or dirt on top
        if (below != WoDBetweenlandsBackport.giantRoot) return false;
        int surface = world.getHeightValue(x, z); // getHeightValue
        if (surface <= FloatingIslands.ISLAND_MIN_Y - 1) return false;
        Block top = world.getBlock(x, surface - 1, z);
        return top == BLBlockRegistry.swampGrass || top == BLBlockRegistry.deadGrass || top == BLBlockRegistry.swampDirt
                || top == BLBlockRegistry.mud || top == BLBlockRegistry.peat || top == BLBlockRegistry.sludgyDirt
                || top == WoDBetweenlandsBackport.coarseSwampDirt;
    }
}
