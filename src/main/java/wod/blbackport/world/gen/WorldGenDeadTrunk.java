package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.feature.trees.Fungus;

/**
 * 1.12 WorldGenGiantTreeTrunk + WorldGenGiantTreeDead (the Swamplands "dead trunk"), line by line with the 1.7.10
 * blocks (weedwoodBark, weedwood, dentrothyst, poison ivy, shelf fungus via the 1.7.10 Fungus class, which is the same
 * code). Differences to the 1.7.10 WorldGenGiantTreeDead it replaces: trunk 3 blocks taller (height + 6), the space
 * check samples every second block and treats unloaded chunks as occupied (no cascading chunk generation), ivy on one
 * trunk in five instead of every trunk.
 */
public class WorldGenDeadTrunk {

    private static final int MIN_TRUNK_RADIUS = 2;
    private static final int MAX_TRUNK_RADIUS = 18;
    private static final int STEEPNESS = 160;
    private static final float TILT_SCALE = 0.2F;
    private static final int[][] DIRECTIONS = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}}; // N, S, E, W
    private static final byte[][] TRUNK_LAYERS = new byte[MAX_TRUNK_RADIUS - MIN_TRUNK_RADIUS + 1][];

    static {
        initTrunkLayers();
    }

    private static Block bark() { return BLBlockRegistry.weedwoodBark; }

    private static Block wood() { return BLBlockRegistry.weedwood; }

    private float tiltOffsetX, tiltOffsetZ;
    private boolean genIvy;

    public boolean generate(World world, Random rand, int blockX, int blockY, int blockZ) {
        this.genIvy = rand.nextInt(5) == 0;
        int baseRadius = rand.nextInt(6) + 13;
        int height = rand.nextInt(4 + 1) + baseRadius + 6; // getRadiusHeightRatio() = 1
        if (isSpaceOccupied(world, blockX, blockY, blockZ, baseRadius, height)) return false;

        int mirrorX = rand.nextBoolean() ? -1 : 1;
        int mirrorZ = rand.nextBoolean() ? -1 : 1;
        this.tiltOffsetX = rand.nextFloat() * 2 * (float) Math.PI / TILT_SCALE;
        this.tiltOffsetZ = rand.nextFloat() * 2 * (float) Math.PI / TILT_SCALE;
        List<Fungus> fungi = new ArrayList<Fungus>();
        for (int dy = 0; dy < height; dy++) {
            int y = blockY + dy;
            int radius = getRadius(baseRadius, dy);
            byte[] layer = TRUNK_LAYERS[radius - MIN_TRUNK_RADIUS];
            int size = radius * 2 + 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    byte state = layer[dx * mirrorX + radius + (dz * mirrorZ + radius) * size];
                    switch (state) {
                        case 0:
                            // exposed inner wood under a narrower layer becomes bark (as the 1.7.10 port does;
                            // 1.12 compares with LOG_WEEDWOOD, whose bark state is BARK itself, so it changes little)
                            if (world.getBlock(blockX + dx, y - 1, blockZ + dz) == wood()) {
                                set(world, blockX + dx, y - 1, blockZ + dz, bark(), 0);
                            }
                            break;
                        case 1:
                            placeWood(world, rand, radius, height, blockX, blockY, blockZ, dx, dy, dz);
                            break;
                        case 2:
                            placeBark(world, rand, radius, height, blockX, blockY, blockZ, dx, dy, dz);
                            if (dy % 5 == 0 && dy > 5 && dy <= height - 4 && rand.nextInt(8) == 0) {
                                float distance = MathHelper.sqrt_float(dx * dx + dz * dz);
                                int fungusX = (int) (-dx / distance * 2);
                                int fungusZ = (int) (-dz / distance * 2);
                                int fungusRadius = rand.nextInt(3) + radius / 4 + 3;
                                fungi.add(new Fungus(blockX + dx + fungusX, y, blockZ + dz + fungusZ, fungusRadius));
                            }
                            break;
                        default:
                            break;
                    }
                }
            }
        }
        generateRoots(world, rand, baseRadius, blockX, blockY + 2, blockZ, rand.nextInt(3) + 4, false);
        generateRoots(world, rand, baseRadius, blockX, blockY + 10, blockZ, rand.nextInt(3) + 3, true);
        for (Fungus f : fungi) f.generate(world, rand);
        return true;
    }

    private static void set(World world, int x, int y, int z, Block b, int meta) {
        world.setBlock(x, y, z, b, meta, 2);
    }

    private void placeWood(World world, Random rand, int radius, int height, int bx, int by, int bz, int dx, int dy, int dz) {
        float distanceToTop = MathHelper.sqrt_float(dx * dx + dz * dz + (height - dy) * (height - dy));
        int tilt = calculateTilt(dx, dz);
        if (distanceToTop > radius * (rand.nextFloat() * 0.1F + 0.8F) && height - tilt > dy) {
            boolean dentrothyst = dy < 40 && rand.nextInt(dy * 2 + 60) == 0;
            if (dentrothyst) {
                set(world, bx + dx, by + dy, bz + dz, BLBlockRegistry.dentrothyst, rand.nextInt(20) == 0 ? 1 : 0); // 1 = orange
            } else {
                set(world, bx + dx, by + dy, bz + dz, wood(), 0);
            }
        }
    }

    private void placeBark(World world, Random rand, int radius, int height, int bx, int by, int bz, int dx, int dy, int dz) {
        float distanceToTop = MathHelper.sqrt_float(dx * dx + dz * dz + (height - dy) * (height - dy));
        int tilt = calculateTilt(dx, dz);
        if (distanceToTop > radius * 0.75F && height - tilt > dy) {
            set(world, bx + dx, by + dy, bz + dz, bark(), 0);
            if (this.genIvy) {
                // 1.12 EnumFacing.VALUES[2 + nextInt(3)]: north, south or west
                int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}};
                int[] d = dirs[rand.nextInt(3)];
                int vx = bx + dx + d[0], vy = by + dy, vz = bz + dz + d[1];
                if (world.getBlock(vx, vy, vz).getMaterial().isReplaceable()) { // isReplaceable
                    set(world, vx, vy, vz, BLBlockRegistry.poisonIvy, TreeGenBase.vineBit(-d[0], -d[1]));
                }
            }
        }
    }

    private int calculateTilt(int dx, int dz) {
        final int tiltHeight = 3;
        return (int) ((((MathHelper.sin(dx * TILT_SCALE + tiltOffsetX) * 0.5F
                + MathHelper.sin(dz * TILT_SCALE + tiltOffsetZ) * 0.5F) + 1) * 0.5F) * tiltHeight);
    }

    private void generateRoots(World world, Random rand, int baseRadius, int blockX, int blockY, int blockZ, int rootCount, boolean high) {
        float angle = 2 * (float) Math.PI / rootCount;
        float angleOffset = rand.nextFloat() * 2 * (float) Math.PI;
        for (int root = 0; root < rootCount; root++) {
            float yaw = angle * root + angleOffset;
            float pitch = high ? 0 : -(float) Math.PI / 8 + rand.nextFloat() * (float) Math.PI / 16;
            int length = rand.nextInt(7) + (high ? 25 : 18);
            float posX = MathHelper.cos(yaw) * baseRadius * 0.2F + blockX, posY = blockY,
                    posZ = MathHelper.sin(yaw) * baseRadius * 0.2F + blockZ;
            generateRoot(world, rand, posX, posY, posZ, yaw, pitch, length, 2, 1);
        }
    }

    private void generateRoot(World world, Random rand, float posX, float posY, float posZ, float yaw, float pitch,
                              int length, float startSize, float endSize) {
        float yawDelta = 0, pitchDelta = 0;
        int branchPoint = rand.nextBoolean() ? length / 2 + rand.nextInt(length / 4) : -1;
        int minX = 30000000, minY = 255, minZ = 30000000, maxX = -30000000, maxY = 0, maxZ = -30000000;
        for (int step = 0; step < length; step++) {
            float cosPitch = MathHelper.cos(pitch);
            posX += MathHelper.cos(yaw) * cosPitch;
            posY += MathHelper.sin(pitch);
            posZ += MathHelper.sin(yaw) * cosPitch;
            pitch += pitchDelta * 0.1F;
            yaw += yawDelta * 0.1F;
            pitchDelta *= 0.8F;
            yawDelta *= 0.8F;
            float along = step / (float) length;
            yawDelta += (rand.nextFloat() - rand.nextFloat()) * rand.nextFloat() * 4 * (along + 0.1F);
            if (rand.nextFloat() < 0.75F && pitch > -(float) Math.PI / 4 && along > 0.15F) pitchDelta -= 0.4F;
            float size = along * endSize + (1 - along) * startSize;
            int sizeRange = (int) Math.ceil(size);
            if (step == branchPoint && startSize > 1.75F) {
                float branchYaw = rand.nextFloat() * (float) Math.PI / 8;
                float branchAngle = rand.nextFloat() * (float) Math.PI / 4 + (float) Math.PI / 4;
                generateRoot(world, rand, posX, posY, posZ, yaw + branchYaw + branchAngle, pitch, length - step, size, 1);
                generateRoot(world, rand, posX, posY, posZ, yaw + branchYaw - branchAngle, pitch, length - step, size, 1);
                break;
            }
            if (world.getBlock((int) posX, (int) posY, (int) posZ) == wood()) continue;
            float sizeSq = size * size;
            for (int x = -sizeRange; x <= sizeRange; x++) {
                for (int z = -sizeRange; z <= sizeRange; z++) {
                    for (int y = -sizeRange; y <= sizeRange; y++) {
                        if (x * x + y * y + z * z <= sizeSq) {
                            int bx = (int) posX + x, by = (int) posY + y, bz = (int) posZ + z;
                            set(world, bx, by, bz, bark(), 0);
                            if (bx < minX) minX = bx;
                            if (by < minY) minY = by;
                            if (bz < minZ) minZ = bz;
                            if (bx > maxX) maxX = bx;
                            if (by > maxY) maxY = by;
                            if (bz > maxZ) maxZ = bz;
                        }
                    }
                }
            }
        }
        makeBarkInsideNotBark(world, minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static boolean barkOrWood(Block b) {
        return b == bark() || b == wood();
    }

    private static void makeBarkInsideNotBark(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (world.getBlock(x, y, z) == bark()
                            && barkOrWood(world.getBlock(x + 1, y, z)) && barkOrWood(world.getBlock(x - 1, y, z))
                            && barkOrWood(world.getBlock(x, y + 1, z)) && barkOrWood(world.getBlock(x, y - 1, z))
                            && barkOrWood(world.getBlock(x, y, z + 1)) && barkOrWood(world.getBlock(x, y, z - 1))) {
                        set(world, x, y, z, wood(), 0);
                    }
                }
            }
        }
    }

    private static boolean isSpaceOccupied(World world, int bx, int by, int bz, int maxRadius, int height) {
        for (int x = bx - maxRadius; x <= bx + maxRadius; x += 2) {
            for (int z = bz - maxRadius; z <= bz + maxRadius; z += 2) {
                for (int y = by; y < by + 10 + height; y += 2) {
                    if (!world.blockExists(x, y, z) || world.getBlock(x, y, z).getMaterial() == Material.wood) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static int getRadius(int baseRadius, int dy) {
        return (STEEPNESS * MIN_TRUNK_RADIUS - baseRadius * STEEPNESS) / (-baseRadius * dy - STEEPNESS + MIN_TRUNK_RADIUS * dy) + MIN_TRUNK_RADIUS;
    }

    private static void initTrunkLayers() {
        float slope = 1.5F / (MAX_TRUNK_RADIUS - MIN_TRUNK_RADIUS);
        for (int i = 0; i < TRUNK_LAYERS.length; i++) {
            int radius = i + MIN_TRUNK_RADIUS;
            int size = radius * 2 + 1;
            TRUNK_LAYERS[i] = new byte[size * size];
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    float a = (float) Math.atan2(z, x);
                    float dist = MathHelper.sqrt_float(x * x + z * z);
                    float fold = (MathHelper.sin(a * 2 * (float) Math.PI * 2) + 1) * (slope * (radius - MIN_TRUNK_RADIUS));
                    if (dist <= radius - fold) TRUNK_LAYERS[i][x + radius + (z + radius) * size] = 1;
                }
            }
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    int index = x + z * size;
                    if (TRUNK_LAYERS[i][index] != 1) continue;
                    if (x > 0 && TRUNK_LAYERS[i][x - 1 + z * size] == 0
                            || z > 0 && TRUNK_LAYERS[i][x + (z - 1) * size] == 0
                            || x < size - 1 && TRUNK_LAYERS[i][x + 1 + z * size] == 0
                            || z < size - 1 && TRUNK_LAYERS[i][x + (z + 1) * size] == 0) {
                        TRUNK_LAYERS[i][index] = 2;
                    }
                }
            }
        }
    }
}
