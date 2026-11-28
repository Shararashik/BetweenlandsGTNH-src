package wod.blbackport.entity.climber;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Navigator of the climbers (replaces the 1.12 ObstructionAwarePathNavigateClimber + CustomPathFinder, which sit on
 * the 1.12 node processors). A* over block cells: a node is a passable cell (no collision, no lava or fire) with a
 * solid face next to it (floor, wall or ceiling) or water; moves to the 6 face neighbours and the 12 edge neighbours
 * (around an edge one of the two cells in between must be passable). Cost: distance + the climber's pathing malus,
 * nodes the climber does not allow are skipped. Out of expansions or unreachable: the path to the node closest to the
 * target (as vanilla). Path following: the next node within 0.75 blocks of the body centre is passed.
 */
public class ClimberNavigator extends PathNavigate {

    private static final int[][] DIRS;

    static {
        List<int[]> d = new ArrayList<int[]>();
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            int n = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if (n == 1 || n == 2) d.add(new int[]{x, y, z});
        }
        DIRS = d.toArray(new int[0][]);
    }

    private final EntityClimberBase climber;
    private final World world;
    private PathEntity path;
    private double speed;
    public int maxExpansions = 400;
    private int ticks, lastProgressTick;
    private double lastX, lastY, lastZ;

    public ClimberNavigator(EntityClimberBase climber, World world) {
        super(climber, world);
        this.climber = climber;
        this.world = world;
    }

    // --- node rules ---

    public boolean isPassable(int x, int y, int z) {
        Block b = this.world.getBlock(x, y, z);
        Material m = b.getMaterial();
        if (m == Material.lava || m == Material.fire) return false; // lava, fire
        return b.getCollisionBoundingBoxFromPool(this.world, x, y, z) == null; // no collision box
    }

    private boolean isSolid(int x, int y, int z) {
        Block b = this.world.getBlock(x, y, z);
        return b.getCollisionBoundingBoxFromPool(this.world, x, y, z) != null;
    }

    /** 1.12 climber node type WALKABLE: a passable cell with a face to climb on (or water). */
    public boolean isWalkable(int x, int y, int z) {
        if (!this.isPassable(x, y, z)) return false;
        if (this.world.getBlock(x, y, z).getMaterial() == Material.water) return true; // water
        return this.isSolid(x, y - 1, z) || this.isSolid(x, y + 1, z) || this.isSolid(x - 1, y, z) || this.isSolid(x + 1, y, z)
                || this.isSolid(x, y, z - 1) || this.isSolid(x, y, z + 1);
    }

    private boolean isNode(int x, int y, int z) {
        return y >= 0 && y < 256 && this.isWalkable(x, y, z) && this.climber.isPathNodeAllowed(x, y, z);
    }

    // --- A* ---

    private static final class Node implements Comparable<Node> {
        final int x, y, z;
        double g, f;
        Node parent;
        boolean closed;

        Node(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public int compareTo(Node o) {
            return Double.compare(this.f, o.f);
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (z & 0x3FFFFFF);
    }

    public PathEntity findPath(int tx, int ty, int tz) {
        int sx = MathHelper.floor_double(this.climber.posX), sy = MathHelper.floor_double(this.climber.posY + 0.1D),
                sz = MathHelper.floor_double(this.climber.posZ);
        if (!this.isPassable(sx, sy, sz) && this.isPassable(sx, sy + 1, sz)) sy++;
        float range = this.getPathSearchRange() + 8.0F; // getPathSearchRange
        if ((sx - tx) * (sx - tx) + (sy - ty) * (sy - ty) + (sz - tz) * (sz - tz) > range * range) return null;
        Map<Long, Node> nodes = new HashMap<Long, Node>();
        Map<Long, Float> costs = new HashMap<Long, Float>(); // per search: node malus, negative = not a node
        PriorityQueue<Node> open = new PriorityQueue<Node>();
        Node start = new Node(sx, sy, sz);
        start.f = dist(sx, sy, sz, tx, ty, tz);
        nodes.put(key(sx, sy, sz), start);
        open.add(start);
        Node best = start;
        double bestH = start.f;
        int expansions = 0;
        while (!open.isEmpty() && expansions++ < this.maxExpansions) {
            Node n = open.poll();
            if (n.closed) continue;
            n.closed = true;
            double h = dist(n.x, n.y, n.z, tx, ty, tz);
            if (h < bestH) {
                bestH = h;
                best = n;
            }
            if (n.x == tx && n.y == ty && n.z == tz) break;
            for (int[] d : DIRS) {
                int nx = n.x + d[0], ny = n.y + d[1], nz = n.z + d[2];
                long k = key(nx, ny, nz);
                Float cost = costs.get(k);
                if (cost == null) {
                    cost = this.isNode(nx, ny, nz) ? Math.max(0.0F, this.climber.getPathingMalus(nx, ny, nz)) : -1.0F;
                    costs.put(k, cost);
                }
                if (cost < 0) continue;
                int axes = Math.abs(d[0]) + Math.abs(d[1]) + Math.abs(d[2]);
                if (axes == 2) { // around an edge: one of the two cells in between must be passable
                    int ax = d[0] != 0 ? d[0] : 0, ay = d[1] != 0 && d[0] == 0 ? d[1] : 0, az = d[0] == 0 && d[1] == 0 ? d[2] : 0;
                    int bx = d[0] - ax, by = d[1] - ay, bz = d[2] - az;
                    if (!this.isPassable(n.x + ax, n.y + ay, n.z + az) && !this.isPassable(n.x + bx, n.y + by, n.z + bz)) continue;
                }
                double g = n.g + (axes == 1 ? 1.0D : 1.41421356D) + cost;
                Node m = nodes.get(k);
                if (m == null) {
                    m = new Node(nx, ny, nz);
                    nodes.put(k, m);
                } else if (m.closed || g >= m.g) {
                    continue;
                }
                m.g = g;
                m.f = g + dist(nx, ny, nz, tx, ty, tz);
                m.parent = n;
                open.add(m);
            }
        }
        if (best == start) return null;
        List<PathPoint> points = new ArrayList<PathPoint>();
        for (Node n = best; n != null; n = n.parent) points.add(0, new PathPoint(n.x, n.y, n.z));
        return new PathEntity(points.toArray(new PathPoint[0]));
    }

    private static double dist(int x, int y, int z, int tx, int ty, int tz) {
        int dx = x - tx, dy = y - ty, dz = z - tz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    // --- PathNavigate ---

    @Override
    public PathEntity getPathToXYZ(double x, double y, double z) { // getPathToXYZ
        return this.findPath(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    @Override
    public boolean tryMoveToXYZ(double x, double y, double z, double speed) { // tryMoveToXYZ
        return this.setPath(this.getPathToXYZ(x, y, z), speed);
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity e) { // getPathToEntityLiving
        int[] t = this.climber.getPathTargetFor(e);
        return this.findPath(t[0], t[1], t[2]);
    }

    @Override
    public boolean tryMoveToEntityLiving(Entity e, double speed) { // tryMoveToEntityLiving
        PathEntity p = this.getPathToEntityLiving(e);
        return p != null && this.setPath(p, speed);
    }

    @Override
    public boolean setPath(PathEntity p, double speed) { // setPath
        if (p == null) {
            this.path = null;
            return false;
        }
        if (p != this.path) {
            this.path = p;
            this.lastProgressTick = this.ticks;
            this.lastX = this.climber.posX;
            this.lastY = this.climber.posY;
            this.lastZ = this.climber.posZ;
        }
        this.speed = speed;
        return p.getCurrentPathLength() > 0;
    }

    @Override
    public PathEntity getPath() { // getPath
        return this.path;
    }

    @Override
    public boolean noPath() { // noPath
        return this.path == null || this.path.isFinished();
    }

    @Override
    public void clearPathEntity() { // clearPathEntity
        this.path = null;
    }

    @Override
    public void setSpeed(double speed) { // setSpeed
        this.speed = speed;
    }

    @Override
    public void onUpdateNavigation() { // onUpdateNavigation
        this.ticks++;
        if (this.noPath()) return;
        double cx = this.climber.posX, cy = this.climber.posY + this.climber.height / 2.0D, cz = this.climber.posZ;
        int len = this.path.getCurrentPathLength();
        // pass the nodes the body centre has reached (also skipping ahead to a later reached node)
        for (int i = Math.min(len - 1, this.path.getCurrentPathIndex() + 3); i >= this.path.getCurrentPathIndex(); i--) {
            PathPoint p = this.path.getPathPointFromIndex(i);
            double dx = p.xCoord + 0.5D - cx, dy = p.yCoord + 0.5D - cy, dz = p.zCoord + 0.5D - cz;
            if (dx * dx + dy * dy + dz * dz < 0.75D * 0.75D) {
                this.path.setCurrentPathIndex(i + 1); // setCurrentPathIndex
                break;
            }
        }
        if (this.path.isFinished()) { // isFinished
            this.path = null;
            return;
        }
        // stuck check (vanilla: every 100 ticks, less than 1.5 blocks moved)
        if (this.ticks - this.lastProgressTick > 100) {
            double dx = this.climber.posX - this.lastX, dy = this.climber.posY - this.lastY, dz = this.climber.posZ - this.lastZ;
            if (dx * dx + dy * dy + dz * dz < 2.25D) {
                this.path = null;
                return;
            }
            this.lastProgressTick = this.ticks;
            this.lastX = this.climber.posX;
            this.lastY = this.climber.posY;
            this.lastZ = this.climber.posZ;
        }
        PathPoint p = this.path.getPathPointFromIndex(this.path.getCurrentPathIndex());
        this.climber.getMoveHelper().setMoveTo(p.xCoord + 0.5D, p.yCoord, p.zCoord + 0.5D, this.speed); // moveHelper.setMoveTo
    }
}
