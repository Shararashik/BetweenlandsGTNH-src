package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityChiromawEgg;
import wod.blbackport.entity.EntityChiromawMatriarch;
import wod.blbackport.world.CaveDecor;

/**
 * Port of the 3.9.6 WorldGenChiromawNest (decompiled): a cragrock pile (radius 5, 4 high, mossy higher up, roots around,
 * swamp grass, shoots and mushrooms on it, moss on the walls) with a nest of nesting blocks on top (dome radius 3,
 * 3 deep, a quarter of bones) around a cragrock column; the matriarch spawns in the middle. In the ring around her:
 * half an egg (1.12 an unhatched hatchling; here decorative), else 1 in 4 a greebling corpse (not ported, nothing),
 * else a scattered item (1.12 ground item block; here an item lying on the nest that never despawns) from the 1.12
 * chiromaw_nest_scattered_loot with the items 1.7.10 has. Edge plants and dead moss of 1.12 do not exist in 1.7.10
 * (moss is the 1.7.10 wallPlants moss); rotbulb is replaced by the black hat mushroom. The location guard of 1.12 (blocks
 * protected while the location is guarded) is not ported. Each nest is recorded in {@link ChiromawNests}.
 */
public class WorldGenChiromawNest {

    private static final int CRAG = 1, MOSSY_1 = 2, MOSSY_2 = 3; // genericStone metas

    public static boolean generate(World world, Random rand, int x, int y, int z) {
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            if (dx * dx + dz * dz <= 16) {
                Block b = world.getBlock(x + dx, y - 1, z + dz);
                if (world.isAirBlock(x + dx, y - 1, z + dz) || b.getMaterial().isLiquid()) return false;
            }
        }
        for (int dx = -2; dx <= 2; dx++) for (int dy = 3; dy <= 6; dy++) for (int dz = -2; dz <= 2; dz++) {
            Block b = world.getBlock(x + dx, y + dy, z + dz);
            if (!b.isReplaceable(world, x + dx, y + dy, z + dz) && !mixedGround(b) && !(b instanceof net.minecraft.block.BlockBush)) return false;
        }
        generateRockPile(world, rand, x, y, z);
        generateNest(world, rand, x, y + 6, z);
        ChiromawNests.get(world).add(x, y + 6, z);
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Chiromaw matriarch nest at %d %d %d", x, y + 6, z);
        return true;
    }

    private static void set(World w, int x, int y, int z, Block b, int meta) {
        w.setBlock(x, y, z, b, meta, 2);
    }

    private static void generateNest(World world, Random rand, int x, int y, int z) {
        for (int xx = -3; xx <= 3; xx++) for (int zz = -3; zz <= 3; zz++) for (int yy = 0; yy > -3; yy--) {
            long d = Math.round(Math.sqrt(xx * xx + zz * zz + yy * yy));
            if (d < 4) {
                set(world, x + xx, y + yy, z + zz, rand.nextInt(4) == 0 ? WoDBetweenlandsBackport.nestingBlockBones : WoDBetweenlandsBackport.nestingBlockSticks, 0);
                if (yy == 0 && d == 1) {
                    world.setBlockToAir(x + xx, y + yy, z + zz); // setBlockToAir
                    addEntitiesAndLoot(world, rand, x + xx, y + yy, z + zz);
                }
                if (yy == 0 && d == 0) addMatriarch(world, x + xx, y + yy, z + zz);
            }
            set(world, x, y + yy, z, BLBlockRegistry.genericStone, cragrockFor(rand, yy + 3));
        }
    }

    private static void addMatriarch(World world, int x, int y, int z) {
        EntityChiromawMatriarch m = new EntityChiromawMatriarch(world);
        m.setLocationAndAngles(x + 0.5D, y + 0.5D, z + 0.5D, world.rand.nextFloat() * 360F, 0F);
        m.onSpawnWithEgg(null); // onSpawnWithEgg: binds the nest
        world.spawnEntityInWorld(m);
    }

    private static void addEntitiesAndLoot(World world, Random rand, int x, int y, int z) {
        if (rand.nextBoolean()) {
            wod.blbackport.entity.EntityChiromawHatchling egg = new wod.blbackport.entity.EntityChiromawHatchling(world);
            egg.setPosition(x + 0.5D, y + 0.5D, z + 0.5D);
            if (rand.nextBoolean()) egg.setIsWild(true); // 1.12: half of them turn into wild chiromaws as a player comes near
            world.spawnEntityInWorld(egg);
        } else if (rand.nextBoolean() && rand.nextBoolean()) {
            // 1.12 EntityGreeblingCorpse: not ported
        } else {
            EntityItem item = new EntityItem(world, x + 0.5D, y + 0.1D, z + 0.5D, scatteredLoot(rand));
            item.motionX = item.motionY = item.motionZ = 0;
            item.age = -32768; // age: never despawns
            world.spawnEntityInWorld(item);
        }
    }

    /** 1.12 chiromaw_nest_scattered_loot, entries that exist in 1.7.10 (weights as 1.12). */
    private static ItemStack scatteredLoot(Random rand) {
        int r = rand.nextInt(21);
        if (r < 1) return new ItemStack(BLItemRegistry.crimsonMiddleGem);
        if (r < 2) return new ItemStack(BLItemRegistry.aquaMiddleGem);
        if (r < 3) return new ItemStack(BLItemRegistry.greenMiddleGem);
        if (r < 11) return new ItemStack(WoDBetweenlandsBackport.chiromawBarb);
        if (r < 13) return ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.TAR_BEAST_HEART, 1);
        if (r < 18) return new ItemStack(WoDBetweenlandsBackport.betweenstonePebble);
        if (r < 19) return new ItemStack(BLItemRegistry.dentrothystVial, 1, rand.nextInt(2));
        if (r < 20) return new ItemStack(BLItemRegistry.dentrothystVial, 1, 2);
        return new ItemStack(BLItemRegistry.explorerHat);
    }

    private static void generateRockPile(World world, Random rand, int x, int y, int z) {
        for (int xx = -6; xx <= 6; xx++) for (int zz = -6; zz <= 6; zz++) for (int yy = 0; yy < 4; yy++) {
            long d = Math.round(Math.sqrt(xx * xx + zz * zz + yy * yy));
            if (yy == 0 && rand.nextBoolean() && d == 5) set(world, x + xx, y + yy, z + zz, BLBlockRegistry.genericStone, cragrockFor(rand, 1));
            if (yy == 0 && rand.nextBoolean() && d == 6 && plantableAbove(world, x + xx, y + yy, z + zz)) randomRoot(world, rand, x + xx, y + yy, z + zz);
            if (d < 5) set(world, x + xx, y + yy, z + zz, BLBlockRegistry.genericStone, cragrockFor(rand, yy));
        }
        for (int yy = -1; yy < 4; yy++) groundPlants(world, rand, x - 5, y + yy, z - 5, 11, 11);
        wallMoss(world, rand, x + 2, y, z - 2, 3, 4, 5, ForgeDirection.EAST);
        wallMoss(world, rand, x - 4, y, z - 2, 3, 4, 5, ForgeDirection.WEST);
        wallMoss(world, rand, x - 2, y, z - 4, 5, 4, 3, ForgeDirection.NORTH);
        wallMoss(world, rand, x - 2, y, z + 2, 5, 4, 3, ForgeDirection.SOUTH);
    }

    private static void randomRoot(World world, Random rand, int x, int y, int z) {
        int rnd = rand.nextInt(32);
        int h = rnd < 8 ? 1 : rnd < 16 ? 2 : rnd < 24 ? 3 : 4;
        set(world, x, y, z, BLBlockRegistry.root, 0);
        for (int i = 1; i < h; i++) if (!world.isAirBlock(x, y + i, z)) return;
        for (int i = 1; i < h; i++) set(world, x, y + i, z, BLBlockRegistry.root, 0);
    }

    private static void groundPlants(World world, Random rand, int x, int y, int z, int sx, int sz) {
        for (int i = 0; i < sx; i++) for (int k = 0; k < sz; k++) {
            if (!plantableAbove(world, x + i, y, z + k)) continue;
            if (chance(rand)) {
                set(world, x + i, y + 1, z + k, rand.nextBoolean() ? BLBlockRegistry.swampTallGrass : BLBlockRegistry.shoots, 0);
            } else if (chance(rand)) {
                int t = rand.nextInt(30);
                set(world, x + i, y + 1, z + k, t < 10 ? BLBlockRegistry.flatHeadMushroom : BLBlockRegistry.blackHatMushroom, 0);
            }
            // 1.12 addEdgePlant: no edge plants in 1.7.10
        }
    }

    private static void wallMoss(World world, Random rand, int x, int y, int z, int sx, int sy, int sz, ForgeDirection facing) {
        for (int i = 0; i < sx; i++) for (int k = 0; k < sz; k++) for (int j = 0; j < sy; j++) {
            int px = x + i, py = y + j, pz = z + k;
            if (chance(rand) && world.getBlock(px, py, pz).isOpaqueCube()
                    && world.isAirBlock(px + facing.offsetX, py + facing.offsetY, pz + facing.offsetZ)) {
                set(world, px + facing.offsetX, py + facing.offsetY, pz + facing.offsetZ, BLBlockRegistry.wallPlants, CaveDecor.MOSS_META + facing.ordinal());
            }
        }
    }

    private static boolean plantableAbove(World world, int x, int y, int z) {
        Block b = world.getBlock(x, y, z);
        return (b == BLBlockRegistry.swampGrass || b == BLBlockRegistry.deadGrass || b == BLBlockRegistry.swampDirt || b == BLBlockRegistry.mud
                || b == BLBlockRegistry.peat || b == WoDBetweenlandsBackport.coarseSwampDirt) && world.isAirBlock(x, y + 1, z);
    }

    private static boolean mixedGround(Block b) {
        return b == BLBlockRegistry.swampGrass || b == BLBlockRegistry.deadGrass || b == BLBlockRegistry.swampDirt || b == BLBlockRegistry.mud
                || b == BLBlockRegistry.peat || b == BLBlockRegistry.silt || b == BLBlockRegistry.genericStone || b == WoDBetweenlandsBackport.coarseSwampDirt;
    }

    private static boolean chance(Random rand) {
        return rand.nextBoolean() && rand.nextBoolean();
    }

    private static int cragrockFor(Random rand, int y) {
        return y < 1 ? CRAG : y < 3 ? (rand.nextBoolean() ? CRAG : MOSSY_2) : MOSSY_1;
    }
}
