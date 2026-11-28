package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/** 1.12 WorldGenNibbletwigTree, line by line (logs with bark on all sides, leaves without decay check, poison ivy). */
public class WorldGenNibbletwigTree extends TreeGenBase {

    public WorldGenNibbletwigTree(boolean notify) {
        super(notify);
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        double foldedNormalDist = (Math.abs(rand.nextGaussian()) + 0.2D) / 3.0D;
        int height = (int) (Math.pow((1 - Math.min(foldedNormalDist, 1)), 1.5D) * 10) + 5;

        if (cantReplace(world, x, y + 2, z, -2, 0, -2, 5, height, 5)) return false;

        int bend1 = rand.nextInt(3) + 6;
        int bend2 = rand.nextInt(2) == 0 ? rand.nextInt(3) + 10 : -1;
        int canopy1 = rand.nextInt(3) + 3;

        Block log = WoDBetweenlandsBackport.nibbletwigLog;
        final int logMeta = 12; // EnumAxis.NONE
        Block leaves = WoDBetweenlandsBackport.nibbletwigLeaves;
        Block ivy = BLBlockRegistry.poisonIvy;

        int[] xo = new int[height + 1];
        int[] zo = new int[height + 1];
        for (int i = 0; i <= height; i++) {
            int bxo = i == 0 ? 0 : xo[i - 1];
            int bzo = i == 0 ? 0 : zo[i - 1];
            if (i == bend1 || i == bend2) {
                int[] off = HORIZONTALS[rand.nextInt(4)];
                bxo += off[0];
                bzo += off[1];
            }
            xo[i] = bxo;
            zo[i] = bzo;
            this.set(world, x + bxo, y + i, z + bzo, log, logMeta);
        }

        final World w = world;
        PosPredicate isAir = new PosPredicate() {
            public boolean test(int px, int py, int pz) { return w.isAirBlock(px, py, pz); }
        };

        this.cube(world, isAir, xo[canopy1] + x, y + canopy1, zo[canopy1] + z, -1, 0, -1, leaves, 0, 3, 1, 3, null);
        for (int[] off : HORIZONTALS) {
            int ox = x + xo[canopy1] + off[0], oy = y + canopy1 + 1, oz = z + zo[canopy1] + off[1];
            if (air(world, ox, oy, oz)) this.set(world, ox, oy, oz, leaves, 0);

            int dx = x + xo[canopy1] + off[0] * 2, dy = y + canopy1, dz = z + zo[canopy1] + off[1] * 2;
            int droopLength = rand.nextInt(2) + 2;
            for (int yo = 0; yo < droopLength; yo++) {
                if (air(world, dx, dy - yo, dz)) this.set(world, dx, dy - yo, dz, leaves, 0);
            }

            if (rand.nextInt(3) == 0) {
                int ix = x + xo[canopy1] + off[0] * 3, iy = y + canopy1, iz = z + zo[canopy1] + off[1] * 3;
                int ivyLength = rand.nextInt(5) + 3;
                for (int yo = 0; yo < ivyLength; yo++) {
                    if (air(world, ix, iy - yo, iz)) {
                        this.set(world, ix, iy - yo, iz, ivy, vineBit(-off[0], -off[1]));
                    } else {
                        break;
                    }
                }
            }
        }

        int tx = xo[height - 1] + x, ty = y + height - 1, tz = zo[height - 1] + z;
        this.cube(world, isAir, tx, ty, tz, -1, 0, -2, leaves, 0, 3, 2, 5, null);
        this.cube(world, isAir, tx, ty, tz, -2, 0, -1, leaves, 0, 5, 2, 3, null);
        this.cube(world, isAir, tx, ty + 2, tz, -1, 0, 0, leaves, 0, 3, 1, 1, null);
        this.cube(world, isAir, tx, ty + 2, tz, 0, 0, -1, leaves, 0, 1, 1, 3, null);
        this.cube(world, isAir, tx, ty + 3, tz, 0, 0, 0, leaves, 0, 1, 1, 1, null);

        boolean[] generatedDroops = new boolean[9 * 9];
        int droops = 4 + rand.nextInt(8);
        for (int i = 0; i < droops; i++) {
            int droopXO = rand.nextInt(7) - 3;
            int droopZO;
            if (Math.abs(droopXO) <= 1) {
                droopZO = rand.nextInt(7) - 3;
            } else {
                droopZO = rand.nextInt(3) - 1;
            }
            int idx = droopXO + 3 + 1 + (droopZO + 3 + 1) * 9;
            if (Math.abs(droopXO) + Math.abs(droopZO) > 1 && !generatedDroops[idx] && !generatedDroops[idx - 9]
                    && !generatedDroops[idx + 9] && !generatedDroops[idx + 1] && !generatedDroops[idx - 1]) {
                int dx = tx + droopXO, dy = ty, dz = tz + droopZO;
                int droopLength = rand.nextInt(3) + 2;
                for (int yo = 0; yo < droopLength; yo++) {
                    if (air(world, dx, dy - yo, dz)) this.set(world, dx, dy - yo, dz, leaves, 0);
                }
                int[] ivyOff = HORIZONTALS[rand.nextInt(4)];
                int ix = dx + ivyOff[0], iz = dz + ivyOff[1];
                int ivyLength = rand.nextInt(9) + 3;
                for (int yo = 0; yo < ivyLength; yo++) {
                    if (air(world, ix, dy - yo, iz)) {
                        this.set(world, ix, dy - yo, iz, ivy, vineBit(-ivyOff[0], -ivyOff[1]));
                    } else {
                        break;
                    }
                }
                generatedDroops[idx] = true;
            }
        }
        return true;
    }
}
