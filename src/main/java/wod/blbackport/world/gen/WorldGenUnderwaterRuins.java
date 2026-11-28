package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.BlockBLSpawner;
import thebetweenlands.tileentities.spawner.TileEntityBLSpawner;
import thebetweenlands.world.loot.LootTables;
import thebetweenlands.world.loot.LootUtil;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.content.CragrockVariants;

/**
 * Port of the 3.9.6 WorldGenUnderwaterRuins (Deep Waters, 0.3 a chunk; not in the 1.12-dev branch): one of five ruins
 * of cragrock bricks and tiles (plain, cracked, mossy) on the sea floor: shelter (walls, sometimes a flooded basement),
 * arch, pillars, ring, shrine (with an Angler spawner); loot pots, pearl blocks; then water weeds, underwater swamp
 * reeds and kelp around (±8). Mud loot pots of 3.9.6 are the 1.7.10 loot pots here, with the 1.7.10 pot loot
 * (1.12 CAVE_POT and UNDERWATER_RUINS_POT tables); the invisible 3.9.6 "underwater_ruins" location is not ported.
 * WorldGenHelper of 1.12 with width = depth = 0 (as this class uses it): rotatedCubeVolume does not shift the origin.
 */
public class WorldGenUnderwaterRuins extends WorldGenerator {

    private static final int[] STAIR = {0, 3, 1, 2}, UPSIDE_DOWN_STAIR = {4, 7, 5, 6};

    public WorldGenUnderwaterRuins() {
        super(false);
    }

    private static void set(World w, int x, int y, int z, Block b, int meta) {
        w.setBlock(x, y, z, b, meta, 2);
    }

    private static Block brick(Random r) {
        switch (r.nextInt(3)) {
            case 1: return CragrockVariants.bricksCracked;
            case 2: return CragrockVariants.bricksMossy;
            default: return BLBlockRegistry.cragrockBrick;
        }
    }

    private static Block tile(Random r) {
        switch (r.nextInt(3)) {
            case 1: return CragrockVariants.tilesCracked;
            case 2: return CragrockVariants.tilesMossy;
            default: return BLBlockRegistry.cragTiles;
        }
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        boolean generated;
        switch (rand.nextInt(5)) {
            case 1: generated = this.arch(world, rand, x, y, z); break;
            case 2: generated = this.pillars(world, rand, x, y, z); break;
            case 3: generated = this.ring(world, rand, x, y, z); break;
            case 4: generated = this.shrine(world, rand, x, y, z); break;
            default: generated = this.shelter(world, rand, x, y, z); break;
        }
        if (!generated) return false;
        for (int dx = -8; dx <= 8; ++dx) {
            for (int dz = -8; dz <= 8; ++dz) {
                if (rand.nextInt(4) != 0) continue;
                int choice = rand.nextInt(3); // 1.12 list: underwater swamp reed, water weeds, swamp kelp
                int px = x + dx, pz = z + dz;
                Block ground = world.getBlock(px, y, pz);
                if (choice == 1) {
                    if (isDirt(ground) && world.getBlock(px, y + 1, pz) == BLBlockRegistry.swampWater) {
                        set(world, px, y + 1, pz, BLBlockRegistry.waterWeeds, 0);
                    }
                } else if (isDirt(ground)) {
                    Block plant = choice == 0 ? BLBlockRegistry.swampReedUW : BLBlockRegistry.swampKelp;
                    int len = rand.nextInt(6) + 3;
                    for (int dy = 0; dy <= len; ++dy) {
                        Block b = world.getBlock(px, y + dy + 1, pz);
                        if (!b.isAir(world, px, y + dy + 1, pz) && b != BLBlockRegistry.swampWater) break;
                        if (b == BLBlockRegistry.swampWater) set(world, px, y + dy + 1, pz, plant, 0);
                    }
                }
            }
        }
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Underwater ruins at %d %d %d", x, y, z);
        return true;
    }

    private static boolean isDirt(Block b) {
        return b == BLBlockRegistry.swampDirt || b == BLBlockRegistry.mud || b == BLBlockRegistry.peat || b == BLBlockRegistry.sludgyDirt
                || b == WoDBetweenlandsBackport.coarseSwampDirt;
    }

    private boolean ring(World world, Random rand, int x, int y, int z) {
        int size = Math.max(4, Math.min(7, rand.nextInt(6) + 2)), c = size / 2, pillar = size + rand.nextInt(3);
        if (!validSpace(world, x, y, z, size, pillar + 1, size)) return false;
        for (int fx = -c; fx <= c; ++fx) {
            for (int fz = -c; fz <= c; ++fz) {
                set(world, x + fx, y, z + fz, tile(rand), 0);
                if (fx > -c + 1 && fx < c - 1 && fx != 0 && fz != 0 && rand.nextInt(7) == 0) lootPot(world, rand, x + fx, y + 1, z + fz);
                if (Math.abs(fx) == c && Math.abs(fz) == c) {
                    this.pillar(world, rand, x + fx, y + 1, z + fz, pillar);
                } else if (Math.abs(fx) == c || Math.abs(fz) == c) {
                    set(world, x + fx, y + 1, z + fz, brick(rand), 0);
                    if (rand.nextInt(5) == 0) lootPot(world, rand, x + fx, y + 2, z + fz);
                }
                if (size >= 7 && fx == 0 && fz == 0) this.pillar(world, rand, x, y + 1, z, size);
            }
        }
        return true;
    }

    private void pillar(World world, Random rand, int x, int y, int z, int height) {
        for (int dy = 0; dy <= height; ++dy) set(world, x, y + dy, z, tile(rand), 0);
        if (rand.nextInt(4) == 0) lootPot(world, rand, x, y + height + 1, z);
    }

    private boolean pillars(World world, Random rand, int x, int y, int z) {
        if (!validSpace(world, x, y, z, 7, 9, 7)) return false;
        int base = 3;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                if (rand.nextInt(3) == 0) set(world, x + dx, y, z + dz, tile(rand), 0);
                if (rand.nextInt(8) == 0) lootPot(world, rand, x + dx, y, z + dz);
            }
        }
        set(world, x - 1, y, z, brick(rand), 0);
        set(world, x + 1, y, z, brick(rand), 0);
        set(world, x, y, z - 1, brick(rand), 0);
        set(world, x, y, z + 1, brick(rand), 0);
        int[][] at = {{0, -3}, {2, -2}, {3, 0}, {2, 2}, {0, 3}, {-2, 2}, {-3, 0}, {-2, -2}};
        for (int[] a : at) this.pillar2(world, rand, x + a[0], y, z + a[1], rand.nextInt(6) + base);
        return true;
    }

    private void pillar2(World world, Random rand, int x, int y, int z, int height) {
        for (int dy = 0; dy <= height; ++dy) {
            if (dy == height) set(world, x, y + dy, z, BLBlockRegistry.carvedCrag, 0);
            else set(world, x, y + dy, z, tile(rand), 0);
        }
        if (rand.nextInt(4) == 0) lootPot(world, rand, x, y + height + 1, z);
    }

    private boolean arch(World world, Random rand, int x, int y, int z) {
        if (!validSpace(world, x, y, z, 7, 7, 7)) return false;
        boolean n, s, e, w;
        do {
            n = this.archSide(world, rand, x + 1, y, z + 1, 2); // NORTH
            e = this.archSide(world, rand, x + 1, y, z, 3); // EAST
            s = this.archSide(world, rand, x, y, z, 0); // SOUTH
            w = this.archSide(world, rand, x, y, z + 1, 1); // WEST
        } while (!n && !s && !e && !w);
        for (int dx = -3; dx <= 3; ++dx) {
            for (int dz = -3; dz <= 3; ++dz) {
                if (rand.nextInt(9) == 0) set(world, x + dx, y, z + dz, WoDBetweenlandsBackport.pearlBlock, 0);
            }
        }
        return true;
    }

    /** dir: 1.12 EnumFacing horizontal index (S 0, W 1, N 2, E 3). */
    private boolean archSide(World world, Random rand, int x, int y, int z, int dir) {
        if (!rand.nextBoolean()) return false;
        cube(world, x, y, z, 0, 0, -3, brick(rand), 0, 1, 4, 1, dir);
        cube(world, x, y, z, 0, 4, -3, BLBlockRegistry.cragrockBrickStairs, STAIR[(dir + 3) % 4], 1, 1, 1, dir);
        cube(world, x, y, z, 0, 4, -2, BLBlockRegistry.cragrockBrickStairs, UPSIDE_DOWN_STAIR[(dir + 1) % 4], 1, 1, 1, dir);
        cube(world, x, y, z, 0, 5, -2, BLBlockRegistry.cragrockBrickStairs, STAIR[(dir + 3) % 4], 1, 1, 1, dir);
        cube(world, x, y, z, 0, 5, -1, BLBlockRegistry.cragrockBrickStairs, UPSIDE_DOWN_STAIR[(dir + 1) % 4], 1, 1, 1, dir);
        return true;
    }

    private boolean shelter(World world, Random rand, int x, int y, int z) {
        int length = (rand.nextInt(3) + 7) / 2, width = (rand.nextInt(3) + 7) / 2;
        boolean basement = rand.nextInt(5) == 0;
        if (!validSpace(world, x, y, z, length * 2, 5, width * 2)) return false;
        for (int dx = -length; dx <= length; ++dx) {
            for (int dz = -width; dz <= width; ++dz) {
                set(world, x + dx, y, z + dz, tile(rand), 0);
                boolean edge = Math.abs(dx) == length || Math.abs(dz) == width, corner = Math.abs(dx) == length && Math.abs(dz) == width;
                if (edge) {
                    int h = rand.nextInt(3) + 2;
                    for (int dy = 0; dy <= h; ++dy) set(world, x + dx, y + dy + 1, z + dz, brick(rand), 0);
                }
                if (!corner && rand.nextInt(10) == 0) lootPot(world, rand, x + dx, y, z + dz);
                if (basement) {
                    for (int dy = -1; dy >= -3; --dy) {
                        if (Math.abs(dx) != length && Math.abs(dz) != width) {
                            if (dy == -3) set(world, x + dx, y + dy, z + dz, tile(rand), 0);
                            else world.setBlock(x + dx, y + dy, z + dz, BLBlockRegistry.swampWater, 0, 3);
                        } else {
                            set(world, x + dx, y + dy, z + dz, brick(rand), 0);
                        }
                        if (!corner && dy == -2 && rand.nextInt(3) == 0) lootPot(world, rand, x + dx, y + dy, z + dz);
                    }
                }
            }
        }
        return true;
    }

    private boolean shrine(World world, Random rand, int x, int y, int z) {
        int base = 5;
        if (!validSpace(world, x, y, z, 10, base + 5, 10)) return false;
        for (int sx = -4; sx <= 4; ++sx) {
            for (int sz = -4; sz <= 4; ++sz) {
                if (rand.nextBoolean()) set(world, x + sx, y, z + sz, tile(rand), 0);
            }
        }
        int[][] at = {{-2, -5}, {0, -5}, {2, -5}, {-5, -2}, {-5, 0}, {-5, 2}, {-2, 5}, {0, 5}, {2, 5}, {5, -2}, {5, 0}, {5, 2},
                {-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] a : at) this.pillar3(world, rand, x + a[0], y, z + a[1], rand.nextInt(4) + base);
        for (int sx = -2; sx <= 2; ++sx) {
            for (int sz = -2; sz <= 2; ++sz) {
                boolean corner = Math.abs(sx) == 2 && Math.abs(sz) == 2;
                for (int sy = 1; sy <= 5; ++sy) {
                    if (!corner && sy == 1) set(world, x + sx, y + sy, z + sz, tile(rand), 0);
                    if (corner && sy <= 3) set(world, x + sx, y + sy, z + sz, brick(rand), 0);
                    if (!corner && sy == 4 && (Math.abs(sx) == 2 || Math.abs(sz) == 2)) set(world, x + sx, y + sy, z + sz, brick(rand), 0);
                    if ((Math.abs(sx) == 2 && sz == 0 || sx == 0 && Math.abs(sz) == 2) && sy == 5) set(world, x + sx, y + sy, z + sz, brick(rand), 0);
                    if (sx == 0 && sz == 0 && sy == 2) {
                        int px = x, py = y + 2, pz = z;
                        world.setBlock(px, py, pz, BLBlockRegistry.blSpawner, 0, 2);
                        BlockBLSpawner.setMob(world, px, py, pz, "thebetweenlands.angler");
                        TileEntity te = world.getTileEntity(px, py, pz);
                        if (te instanceof TileEntityBLSpawner) {
                            ((TileEntityBLSpawner) te).getSpawnerLogic().setCheckRange(32.0D).setSpawnRange(6).setMaxEntities(1 + world.rand.nextInt(3));
                        }
                    }
                }
            }
        }
        return true;
    }

    private void pillar3(World world, Random rand, int x, int y, int z, int height) {
        for (int dy = 0; dy <= height; ++dy) set(world, x, y + dy, z, brick(rand), 0);
        if (rand.nextInt(4) == 0) lootPot(world, rand, x, y + height + 1, z);
    }

    /** 1.12 checkValidSpace: full blocks under the two lowest layers, open (air or replaceable, e.g. water) above. */
    private static boolean validSpace(World world, int px, int py, int pz, int width, int height, int depth) {
        int hx = width / 2, hz = depth / 2;
        for (int mx = px - hx; mx <= px + hx; ++mx) {
            for (int mz = pz - hz; mz <= pz + hz; ++mz) {
                for (int my = py; my <= py + height; ++my) {
                    if (my <= py + 1) {
                        if (!world.getBlock(mx, my - 1, mz).renderAsNormalBlock()) return false; // renderAsNormalBlock (mud is not opaque in 1.7.10)
                    } else {
                        Block b = world.getBlock(mx, my, mz);
                        if (!b.isAir(world, mx, my, mz) && !b.isReplaceable(world, mx, my, mz)) return false;
                    }
                }
            }
        }
        return true;
    }

    /** 1.12 setLootPot: in water a quarter are pearl blocks, else a loot pot (1.7.10 pots, pot loot). */
    private static void lootPot(World world, Random rand, int x, int y, int z) {
        if (world.getBlock(x, y, z) == BLBlockRegistry.swampWater && rand.nextInt(4) == 0) {
            set(world, x, y, z, WoDBetweenlandsBackport.pearlBlock, 0);
            return;
        }
        Block[] pots = {BLBlockRegistry.lootPot1, BLBlockRegistry.lootPot2, BLBlockRegistry.lootPot3};
        set(world, x, y, z, pots[rand.nextInt(3)], rand.nextInt(4));
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof IInventory) {
            LootUtil.generateLoot((IInventory) te, rand, LootTables.COMMON_POT_LOOT, 1, 3);
            wod.blbackport.item.ItemDeepWaterRecord.maybeAdd((IInventory) te, rand, 25); // stage 7: Deep Water Theme disc
        }
    }

    /** 1.12 WorldGenHelper.rotatedCubeVolume with width = depth = 0. */
    private static void cube(World world, int x, int y, int z, int ox, int oy, int oz, Block b, int meta, int sw, int sh, int sd, int rot) {
        switch (rot) {
            case 0:
                for (int yy = y + oy; yy < y + oy + sh; yy++)
                    for (int xx = x + ox; xx < x + ox + sw; xx++)
                        for (int zz = z + oz; zz < z + oz + sd; zz++) set(world, xx, yy, zz, b, meta);
                break;
            case 1:
                for (int yy = y + oy; yy < y + oy + sh; yy++)
                    for (int zz = z - ox - 1; zz > z - ox - sw - 1; zz--)
                        for (int xx = x + oz; xx < x + oz + sd; xx++) set(world, xx, yy, zz, b, meta);
                break;
            case 2:
                for (int yy = y + oy; yy < y + oy + sh; yy++)
                    for (int xx = x - ox - 1; xx > x - ox - sw - 1; xx--)
                        for (int zz = z - oz - 1; zz > z - oz - sd - 1; zz--) set(world, xx, yy, zz, b, meta);
                break;
            default:
                for (int yy = y + oy; yy < y + oy + sh; yy++)
                    for (int zz = z + ox; zz < z + ox + sw; zz++)
                        for (int xx = x - oz - 1; xx > x - oz - sd - 1; xx--) set(world, xx, yy, zz, b, meta);
                break;
        }
    }
}
