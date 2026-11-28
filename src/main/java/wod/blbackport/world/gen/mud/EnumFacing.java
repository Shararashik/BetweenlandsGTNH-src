package wod.blbackport.world.gen.mud;

/**
 * Minimal 1.12 EnumFacing (same order and indices: DOWN 0, UP 1, NORTH 2, SOUTH 3, WEST 4, EAST 5 = ForgeDirection;
 * horizontal index SOUTH 0, WEST 1, NORTH 2, EAST 3).
 */
public enum EnumFacing {
    DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), WEST(-1, 0, 0), EAST(1, 0, 0);

    public static final EnumFacing[] HORIZONTALS = {SOUTH, WEST, NORTH, EAST};
    public static final EnumFacing[] VALUES = values();

    private final int dx, dy, dz;

    EnumFacing(int dx, int dy, int dz) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
    }

    public int getIndex() { return this.ordinal(); }
    public int getXOffset() { return this.dx; }
    public int getYOffset() { return this.dy; }
    public int getZOffset() { return this.dz; }
    public int getFrontOffsetX() { return this.dx; }
    public int getFrontOffsetZ() { return this.dz; }

    public int getHorizontalIndex() {
        switch (this) { case SOUTH: return 0; case WEST: return 1; case NORTH: return 2; case EAST: return 3; default: return -1; }
    }

    public static EnumFacing byHorizontalIndex(int i) { return HORIZONTALS[Math.abs(i % 4)]; }

    public static EnumFacing byIndex(int i) { return VALUES[Math.abs(i % 6)]; }

    public EnumFacing getOpposite() {
        switch (this) {
            case DOWN: return UP; case UP: return DOWN; case NORTH: return SOUTH; case SOUTH: return NORTH; case WEST: return EAST; default: return WEST;
        }
    }

    /** Clockwise seen from above (NORTH -> EAST -> SOUTH -> WEST). */
    public EnumFacing rotateY() {
        switch (this) { case NORTH: return EAST; case EAST: return SOUTH; case SOUTH: return WEST; case WEST: return NORTH; default: return this; }
    }

    public EnumFacing rotateYCCW() {
        switch (this) { case NORTH: return WEST; case WEST: return SOUTH; case SOUTH: return EAST; case EAST: return NORTH; default: return this; }
    }

    public float getHorizontalAngle() { return this.getHorizontalIndex() * 90.0F; }

    public boolean isHorizontal() { return this.dy == 0; }
}
