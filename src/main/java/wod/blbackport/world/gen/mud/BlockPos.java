package wod.blbackport.world.gen.mud;

/** Minimal 1.12 BlockPos for the ported Sludge Worm Dungeon generator (immutable). */
public final class BlockPos {
    private final int x, y, z;

    public BlockPos(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public BlockPos(double x, double y, double z) {
        this((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    public int getX() { return this.x; }
    public int getY() { return this.y; }
    public int getZ() { return this.z; }

    public BlockPos add(int dx, int dy, int dz) { return dx == 0 && dy == 0 && dz == 0 ? this : new BlockPos(this.x + dx, this.y + dy, this.z + dz); }
    public BlockPos add(double dx, double dy, double dz) { return this.add((int) Math.floor(dx), (int) Math.floor(dy), (int) Math.floor(dz)); }
    public BlockPos add(BlockPos o) { return this.add(o.x, o.y, o.z); }
    public BlockPos subtract(BlockPos o) { return this.add(-o.x, -o.y, -o.z); }
    public BlockPos up() { return this.add(0, 1, 0); }
    public BlockPos up(int n) { return this.add(0, n, 0); }
    public BlockPos down() { return this.add(0, -1, 0); }
    public BlockPos down(int n) { return this.add(0, -n, 0); }
    public BlockPos north() { return this.add(0, 0, -1); }
    public BlockPos north(int n) { return this.add(0, 0, -n); }
    public BlockPos south() { return this.add(0, 0, 1); }
    public BlockPos south(int n) { return this.add(0, 0, n); }
    public BlockPos west() { return this.add(-1, 0, 0); }
    public BlockPos west(int n) { return this.add(-n, 0, 0); }
    public BlockPos east() { return this.add(1, 0, 0); }
    public BlockPos east(int n) { return this.add(n, 0, 0); }
    public BlockPos offset(EnumFacing f) { return this.add(f.getXOffset(), f.getYOffset(), f.getZOffset()); }
    public BlockPos offset(EnumFacing f, int n) { return this.add(f.getXOffset() * n, f.getYOffset() * n, f.getZOffset() * n); }

    public double getDistance(int ox, int oy, int oz) {
        double dx = this.x - ox, dy = this.y - oy, dz = this.z - oz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public double distanceSq(double ox, double oy, double oz) {
        double dx = this.x - ox, dy = this.y - oy, dz = this.z - oz;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof BlockPos)) return false;
        BlockPos p = (BlockPos) o;
        return p.x == this.x && p.y == this.y && p.z == this.z;
    }

    @Override
    public int hashCode() { return (this.y + this.z * 31) * 31 + this.x; }

    @Override
    public String toString() { return this.x + " " + this.y + " " + this.z; }
}
