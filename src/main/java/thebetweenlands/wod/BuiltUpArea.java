package thebetweenlands.wod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockWall;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/**
 * WoD: from WoDCompat (BuiltUpArea), used by DruidCircles.
 * Tells whether a site already holds something built: a village, a castle, a structure of another mod. World
 * generators that dig or place over the surface (NovaCraft craters, Betweenlands druid circles) check it first, so
 * they do not cut into buildings that were generated before them. Only chunks that already exist are looked at.
 */
public final class BuiltUpArea {

    /** Blocks found in this many places count as a building; a single block may be a stray drop of world generation. */
    private static final int REQUIRED_HITS = 3;

    private static boolean initialized;
    private static Block cobblestone, mossyCobblestone, stoneBrick, brick, netherBrick, torch, farmland, ironBars,
            quartz, glowstone;
    private static Material glass, cloth, carpet;
    /** Planks of all mods; logs are left out because mod trees often do not extend BlockLog. */
    private static final Set<Block> planks = new HashSet<Block>();

    /** The blocks that made the last positive answer, for the log. */
    public static String lastFound = "";

    private BuiltUpArea() {}

    /**
     * Looks at a square of the given radius around (x, z), from y - below to y + above, every step blocks
     * horizontally.
     */
    public static boolean isBuiltUp(World world, int x, int y, int z, int radius, int below, int above, int step) {
        init();
        int hits = 0;
        StringBuilder found = new StringBuilder();
        int minY = Math.max(1, y - below);
        int maxY = Math.min(255, y + above);
        for (int dx = -radius; dx <= radius; dx += step) {
            for (int dz = -radius; dz <= radius; dz += step) {
                int bx = x + dx;
                int bz = z + dz;
                // blockExists does not load or generate the chunk.
                if (!world.blockExists(bx, 64, bz)) {
                    continue;
                }
                for (int by = minY; by <= maxY; by++) {
                    if (isBuilt(world, bx, by, bz)) {
                        found.append(' ').append(Block.blockRegistry.getNameForObject(world.getBlock(bx, by, bz)))
                                .append('@').append(bx).append(',').append(by).append(',').append(bz);
                        if (++hits >= REQUIRED_HITS) {
                            lastFound = found.toString().trim();
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean isBuilt(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block == null || block.getMaterial() == null) {
            return false;
        }
        if (block == cobblestone || block == mossyCobblestone || block == stoneBrick || block == brick
                || block == netherBrick || block == torch || block == farmland || block == ironBars || block == quartz
                || block == glowstone) {
            return true;
        }
        if (block instanceof BlockStairs || block instanceof BlockSlab || block instanceof BlockFence
                || block instanceof BlockFenceGate || block instanceof BlockWall || block instanceof BlockPane
                || block instanceof BlockDoor) {
            return true;
        }
        if (planks.contains(block)) {
            return true;
        }
        Material material = block.getMaterial();
        if (material == glass || material == cloth || material == carpet) {
            return true;
        }
        // Chests, spawners, furnaces and similar blocks of any mod.
        return world.getTileEntity(x, y, z) != null;
    }

    private static void init() {
        if (initialized) {
            return;
        }
        cobblestone = Block.getBlockFromName("cobblestone");
        mossyCobblestone = Block.getBlockFromName("mossy_cobblestone");
        stoneBrick = Block.getBlockFromName("stonebrick");
        brick = Block.getBlockFromName("brick_block");
        netherBrick = Block.getBlockFromName("nether_brick");
        torch = Block.getBlockFromName("torch");
        farmland = Block.getBlockFromName("farmland");
        ironBars = Block.getBlockFromName("iron_bars");
        quartz = Block.getBlockFromName("quartz_block");
        glowstone = Block.getBlockFromName("glowstone");
        planks.add(Block.getBlockFromName("planks"));
        for (ItemStack stack : OreDictionary.getOres("plankWood")) {
            Block plank = stack.getItem() == null ? null : Block.getBlockFromItem(stack.getItem());
            if (plank != null && plank != Block.getBlockFromName("air")) {
                planks.add(plank);
            }
        }
        glass = Block.getBlockFromName("glass").getMaterial();
        cloth = Block.getBlockFromName("wool").getMaterial();
        carpet = Block.getBlockFromName("carpet").getMaterial();
        initialized = true;
    }
}
