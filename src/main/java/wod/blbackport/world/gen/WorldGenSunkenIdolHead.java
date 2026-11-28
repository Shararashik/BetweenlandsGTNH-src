package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric;
import thebetweenlands.world.loot.LootItemStack;
import thebetweenlands.world.loot.LootUtil;
import thebetweenlands.world.loot.WeightedLootList;
import wod.blbackport.world.CaveDecor;

/**
 * 3.9.6 sunken idol head (DecorationHelper.generateSunkenIdolHead, Patchy Islands, 0.3 a chunk; land idol heads are
 * no longer generated in 1.12, BL 1.7.10 keeps its own). The three heads are the same in 1.7.10 WorldGenIdolHeads and
 * 1.12; the geometry is taken from 1.7.10 (decompiled), the rest from 1.12: the space above may be water (1.12 checks
 * air or replaceable, 1.7.10 only air, so its generator never works under water), there must be ground within 5 blocks
 * below every column, then 40..199 patches of cracks and moss (smooth cragrock to cragrock or mossy cragrock, smooth
 * slabs and stairs to cragrock brick ones, moss and lichen clusters), and a weedwood chest under the head with the 1.12
 * idol_heads_chest loot (6..8 rolls), items 1.7.10 has: syrmorite/octine nuggets as ingots, valonite splinters as
 * shards; shock arrows, bone wayfinder and lore scraps are left out.
 */
public class WorldGenSunkenIdolHead extends WorldGenerator {

    private static final int SIZE = 8;
    private final Block solid = BLBlockRegistry.smoothCragrock, slab = BLBlockRegistry.smoothCragrockSlab, stairs = BLBlockRegistry.smoothCragrockStairs,
            octine = BLBlockRegistry.octineBlock;
    private int direction;
    private static WeightedLootList loot;

    public WorldGenSunkenIdolHead() {
        super(false);
    }

    private static LootItemStack g(EnumItemGeneric e, int min, int max, int weight) {
        return new LootItemStack(BLItemRegistry.itemsGeneric).setDamage(ItemGeneric.createStack(e).getItemDamage()).setAmount(min, max).setWeight(weight);
    }

    private static LootItemStack i(Item item, int min, int max, int weight) {
        return new LootItemStack(item).setAmount(min, max).setWeight(weight);
    }

    private static WeightedLootList loot() {
        if (loot == null) {
            loot = new WeightedLootList(new LootItemStack[]{
                    i(BLItemRegistry.marshmallowPink, 1, 1, 24), g(EnumItemGeneric.LURKER_SKIN, 1, 2, 20), g(EnumItemGeneric.SULFUR, 8, 16, 20),
                    g(EnumItemGeneric.SWAMP_REED_ROPE, 1, 3, 20), i(BLItemRegistry.anglerToothArrow, 4, 8, 20),
                    g(EnumItemGeneric.SYRMORITE_INGOT, 1, 3, 25), g(EnumItemGeneric.OCTINE_INGOT, 1, 3, 25), // 1.12: 4..16 nuggets
                    i(BLItemRegistry.marshmallow, 1, 1, 24), i(BLItemRegistry.reedDonut, 1, 2, 18), i(BLItemRegistry.jamDonut, 1, 1, 18),
                    g(EnumItemGeneric.AMULET_SOCKET, 1, 1, 15), i(BLItemRegistry.scroll, 1, 1, 16), i(BLItemRegistry.sapBall, 2, 8, 18),
                    i(BLItemRegistry.poisonedAnglerToothArrow, 4, 8, 13), i(BLItemRegistry.wightsHeart, 1, 2, 12),
                    i(BLItemRegistry.weepingBluePetal, 1, 3, 11), i(BLItemRegistry.octineArrow, 4, 8, 11), i(BLItemRegistry.basiliskArrow, 1, 3, 6),
                    g(EnumItemGeneric.SYRMORITE_INGOT, 1, 2, 15), g(EnumItemGeneric.OCTINE_INGOT, 1, 2, 15), i(BLItemRegistry.angryPebble, 1, 3, 10),
                    g(EnumItemGeneric.VALONITE_SHARD, 1, 1, 8), // 1.12: 1..4 splinters
                    g(EnumItemGeneric.VALONITE_SHARD, 1, 1, 6), i(BLItemRegistry.explorerHat, 1, 1, 4)});
        }
        return loot;
    }

    private static boolean open(World world, int x, int y, int z) {
        Block b = world.getBlock(x, y, z);
        return b.isAir(world, x, y, z) || b.isReplaceable(world, x, y, z);
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        // 1.12 check: open (air or replaceable, e.g. water) above, ground within 5 blocks below every column
        for (int xx = x - SIZE / 2; xx <= x + SIZE / 2; ++xx) {
            for (int zz = z - SIZE / 2; zz <= z + SIZE / 2; ++zz) {
                for (int yy = y + 1; yy < y + SIZE; ++yy) {
                    if (!open(world, xx, yy, zz)) return false;
                }
                for (int yy = y; yy >= y - 5; yy--) {
                    if (!open(world, xx, yy, zz)) break;
                    if (yy <= y - 5) return false;
                }
            }
        }
        this.direction = rand.nextInt(4);
        int headType = rand.nextInt(3);
        int xx = x - SIZE / 2, zz = z - SIZE / 2;
        int d = this.direction;
        int sA = d == 0 ? 1 : d == 2 ? 0 : d == 1 ? 3 : 2, sB = d == 0 ? 0 : d == 2 ? 1 : d == 1 ? 2 : 3;
        int sC = d == 0 ? 5 : d == 2 ? 4 : d == 1 ? 7 : 6, sD = d == 0 ? 4 : d == 2 ? 5 : d == 1 ? 6 : 7;
        switch (headType) {
            case 0: // gold
                cube(world, xx, y, zz, 1, 0, 2, solid, 0, 6, 4, 5);
                cube(world, xx, y, zz, 0, 3, 4, solid, 0, 1, 2, 2);
                cube(world, xx, y, zz, 7, 3, 4, solid, 0, 1, 2, 2);
                cube(world, xx, y, zz, 1, 5, 1, solid, 0, 6, 2, 6);
                cube(world, xx, y, zz, 1, 4, 3, solid, 0, 6, 1, 4);
                cube(world, xx, y, zz, 3, 3, 0, solid, 0, 2, 4, 3);
                cube(world, xx, y, zz, 2, 3, 1, solid, 0, 1, 1, 1);
                cube(world, xx, y, zz, 5, 3, 1, solid, 0, 1, 1, 1);
                cube(world, xx, y, zz, 3, 7, 1, solid, 0, 2, 1, 1);
                cube(world, xx, y, zz, 3, 7, 3, solid, 0, 2, 1, 2);
                cube(world, xx, y, zz, 3, 7, 6, solid, 0, 2, 1, 1);
                cube(world, xx, y, zz, 3, 6, 7, solid, 0, 2, 1, 1);
                cube(world, xx, y, zz, 3, 4, 7, solid, 0, 2, 1, 1);
                cube(world, xx, y, zz, 2, 4, 3, octine, 0, 1, 1, 1);
                cube(world, xx, y, zz, 5, 4, 3, octine, 0, 1, 1, 1);
                cube(world, xx, y, zz, 2, 1, 1, slab, 0, 4, 1, 1);
                cube(world, xx, y, zz, 2, 2, 1, slab, 8, 4, 1, 1);
                cube(world, xx, y, zz, 1, 1, 1, stairs, sA, 1, 1, 1);
                cube(world, xx, y, zz, 6, 1, 1, stairs, sB, 1, 1, 1);
                cube(world, xx, y, zz, 1, 2, 1, stairs, sC, 1, 1, 1);
                cube(world, xx, y, zz, 6, 2, 1, stairs, sD, 1, 1, 1);
                break;
            case 1: // silver
                cube(world, xx, y, zz, 1, 0, 2, solid, 0, 6, 4, 5);
                cube(world, xx, y, zz, 0, 1, 4, solid, 0, 1, 5, 2);
                cube(world, xx, y, zz, 7, 1, 4, solid, 0, 1, 5, 2);
                cube(world, xx, y, zz, 3, 1, 7, solid, 0, 2, 5, 1);
                cube(world, xx, y, zz, 1, 4, 3, solid, 0, 6, 3, 4);
                cube(world, xx, y, zz, 1, 7, 1, solid, 0, 2, 1, 6);
                cube(world, xx, y, zz, 1, 6, 1, slab, 8, 2, 1, 2);
                cube(world, xx, y, zz, 3, 7, 1, slab, 0, 2, 1, 6);
                cube(world, xx, y, zz, 5, 7, 1, solid, 0, 2, 1, 6);
                cube(world, xx, y, zz, 5, 6, 1, slab, 8, 2, 1, 2);
                cube(world, xx, y, zz, 3, 3, 0, solid, 0, 2, 3, 3);
                cube(world, xx, y, zz, 3, 6, 1, solid, 0, 2, 1, 2);
                cube(world, xx, y, zz, 1, 4, 2, slab, 0, 2, 1, 1);
                cube(world, xx, y, zz, 5, 4, 2, slab, 0, 2, 1, 1);
                cube(world, xx, y, zz, 2, 3, 1, solid, 0, 4, 1, 1);
                cube(world, xx, y, zz, 2, 5, 3, octine, 0, 1, 1, 1);
                cube(world, xx, y, zz, 5, 5, 3, octine, 0, 1, 1, 1);
                cube(world, xx, y, zz, 3, 1, 1, stairs, sA, 1, 1, 1);
                cube(world, xx, y, zz, 4, 1, 1, stairs, sB, 1, 1, 1);
                cube(world, xx, y, zz, 3, 2, 1, stairs, sC, 1, 1, 1);
                cube(world, xx, y, zz, 4, 2, 1, stairs, sD, 1, 1, 1);
                break;
            default: // bronze
                cube(world, xx, y, zz, 1, 0, 2, solid, 0, 6, 4, 5);
                cube(world, xx, y, zz, 0, 1, 4, solid, 0, 1, 5, 2);
                cube(world, xx, y, zz, 7, 1, 4, solid, 0, 1, 5, 2);
                cube(world, xx, y, zz, 2, 2, 7, solid, 0, 4, 4, 1);
                cube(world, xx, y, zz, 1, 6, 1, solid, 0, 6, 1, 6);
                cube(world, xx, y, zz, 2, 7, 1, solid, 0, 4, 1, 2);
                cube(world, xx, y, zz, 2, 7, 4, solid, 0, 4, 1, 2);
                cube(world, xx, y, zz, 1, 4, 3, solid, 0, 6, 2, 4);
                cube(world, xx, y, zz, 3, 3, 0, solid, 0, 2, 4, 3);
                cube(world, xx, y, zz, 1, 4, 2, slab, 0, 2, 1, 1);
                cube(world, xx, y, zz, 5, 4, 2, slab, 0, 2, 1, 1);
                cube(world, xx, y, zz, 2, 3, 1, solid, 0, 4, 1, 1);
                cube(world, xx, y, zz, 2, 5, 3, octine, 0, 1, 1, 1);
                cube(world, xx, y, zz, 5, 5, 3, octine, 0, 1, 1, 1);
                cube(world, xx, y, zz, 3, 1, 1, slab, 0, 2, 1, 1);
                cube(world, xx, y, zz, 3, 2, 1, slab, 8, 2, 1, 1);
                cube(world, xx, y, zz, 2, 1, 1, stairs, sA, 1, 1, 1);
                cube(world, xx, y, zz, 5, 1, 1, stairs, sB, 1, 1, 1);
                cube(world, xx, y, zz, 2, 2, 1, stairs, sC, 1, 1, 1);
                cube(world, xx, y, zz, 5, 2, 1, stairs, sD, 1, 1, 1);
                break;
        }
        // 1.12: cracks, moss and lichen
        int n = 40 + rand.nextInt(160);
        for (int k = 0; k < n; k++) {
            int px = x - 3 + rand.nextInt(6), py = y + 6 - 3 + rand.nextInt(6), pz = z - 3 + rand.nextInt(6);
            switch (rand.nextInt(4)) {
                case 1: replaceCluster(world, rand, px, py, pz, slab, BLBlockRegistry.cragrockBrickSlab, -1); break;
                case 2: replaceCluster(world, rand, px, py, pz, stairs, BLBlockRegistry.cragrockBrickStairs, -1); break;
                case 3: replaceCluster(world, rand, px, py, pz, solid, BLBlockRegistry.genericStone, 3); break; // mossy cragrock (1.12 MOSSY_2)
                default: replaceCluster(world, rand, px, py, pz, solid, BLBlockRegistry.genericStone, 1); break; // cragrock
            }
            if (rand.nextInt(4) == 0) {
                int mx = x - 3 + rand.nextInt(6), my = y + 6 - 3 + rand.nextInt(6), mz = z - 3 + rand.nextInt(6);
                CaveDecor.mossCluster(world, rand, mx, my, mz, rand.nextInt(8) == 0 ? CaveDecor.LICHEN_META : CaveDecor.MOSS_META, 8, 256); // 1.12 default WorldGenMossCluster
            }
        }
        world.setBlock(x, y - 1, z, BLBlockRegistry.weedwoodChest, 0, 2);
        TileEntity te = world.getTileEntity(x, y - 1, z);
        if (te instanceof IInventory) {
            LootUtil.generateLoot((IInventory) te, rand, loot(), 6, 8);
            wod.blbackport.block.Waystone.maybeAddWayfinder((IInventory) te, rand, 6); // 1.12 idol_heads_chest: weight 10 of 408, 6..8 rolls
        }
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sunken idol head at %d %d %d", x, y, z);
        return true;
    }

    /** 1.12 WorldGenBlockReplacementCluster (offset 8, 128 attempts): replace the matching block; meta -1 keeps the old one. */
    private static void replaceCluster(World world, Random rand, int x, int y, int z, Block match, Block to, int meta) {
        while (y > 0 && (world.isAirBlock(x, y, z) || world.getBlock(x, y, z).isLeaves(world, x, y, z))) y--;
        for (int i = 0; i < 128; i++) {
            int bx = x + rand.nextInt(8) - rand.nextInt(8), by = y + rand.nextInt(5) - rand.nextInt(5), bz = z + rand.nextInt(8) - rand.nextInt(8);
            if (!world.blockExists(bx, by, bz) || world.getBlock(bx, by, bz) != match) continue; // blockExists
            world.setBlock(bx, by, bz, to, meta < 0 ? world.getBlockMetadata(bx, by, bz) : meta, 2);
        }
    }

    /** 1.7.10 WorldGenIdolHeads.rotatedCubeVolume. */
    private void cube(World world, int x, int y, int z, int offsetA, int offsetB, int offsetC, Block block, int meta, int sizeWidth, int sizeHeight, int sizeDepth) {
        switch (this.direction) {
            case 0:
                for (int yy = y + offsetB; yy < y + offsetB + sizeHeight; ++yy)
                    for (int xx = x + offsetA; xx < x + offsetA + sizeWidth; ++xx)
                        for (int zz = z + offsetC; zz < z + offsetC + sizeDepth; ++zz) world.setBlock(xx, yy, zz, block, meta, 2);
                return;
            case 1:
                for (int yy = y + offsetB; yy < y + offsetB + sizeHeight; ++yy)
                    for (int zz = z + offsetA; zz < z + offsetA + sizeWidth; ++zz)
                        for (int xx = x + offsetC; xx < x + offsetC + sizeDepth; ++xx) world.setBlock(xx, yy, zz, block, meta, 2);
                return;
            case 2:
                for (int yy = y + offsetB; yy < y + offsetB + sizeHeight; ++yy)
                    for (int xx = x + SIZE - offsetA - 1; xx > x + SIZE - offsetA - sizeWidth - 1; --xx)
                        for (int zz = z + SIZE - offsetC - 1; zz > z + SIZE - offsetC - sizeDepth - 1; --zz) world.setBlock(xx, yy, zz, block, meta, 2);
                return;
            default:
                for (int yy = y + offsetB; yy < y + offsetB + sizeHeight; ++yy)
                    for (int zz = z + SIZE - offsetA - 1; zz > z + SIZE - offsetA - sizeWidth - 1; --zz)
                        for (int xx = x + SIZE - offsetC - 1; xx > x + SIZE - offsetC - sizeDepth - 1; --xx) world.setBlock(xx, yy, zz, block, meta, 2);
        }
    }
}
