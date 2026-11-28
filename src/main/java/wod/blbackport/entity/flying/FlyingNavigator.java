package wod.blbackport.entity.flying;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Navigator of the flying mobs (replaces the 1.12 PathNavigateFlyingBL, which sits on the 1.12 node processors). A*
 * through open cells for the mob's box (1.12 chiromaw priorities: water and blocked cells are not allowed, open air is
 * preferred), 26 neighbours (diagonals only when the cells in between are open too), 300 expansions; an unreachable
 * target gives the path to the closest cell. A straight line is tried first. Follows the path through the move helper.
 */
public class FlyingNavigator extends PathNavigate {

    private static final int[][] DIRS;

    static {
        List<int[]> d = new ArrayList<int[]>();
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) if (x != 0 || y != 0 || z != 0) d.add(new int[]{x, y, z});
        DIRS = d.toArray(new int[0][]);
    }

    private final EntityLiving mob;
    private final World world;
    private final int sizeXZ, sizeY;
    private PathEntity path;
    private double speed;
    public int maxExpansions = 300;
    private int ticks, lastProgressTick;
    private double lastX, lastY, lastZ;

    public FlyingNavigator(EntityLiving mob, World world) {
        super(mob, world);
        this.mob = mob;
        this.world = world;
        this.sizeXZ = Math.max(1, MathHelper.ceiling_float_int(mob.width)); // ceiling
        this.sizeY = Math.max(1, MathHelper.ceiling_float_int(mob.height));
    }

    private boolean isOpenCell(int x, int y, int z) {
        if (y < 1 || y > 255) return false;
        Block b = this.world.getBlock(x, y, z);
        Material m = b.getMaterial();
        if (m.isLiquid()) return false; // liquid: 1.12 WATER -8, lava
        return b.getCollisionBoundingBoxFromPool(this.world, x, y, z) == null;
    }

    public boolean isOpen(int x, int y, int z) {
        for (int dx = 0; dx < this.sizeXZ; dx++) for (int dz = 0; dz < this.sizeXZ; dz++) for (int dy = 0; dy < this.sizeY; dy++) {
            if (!this.isOpenCell(x + dx, y + dy, z + dz)) return false;
        }
        return true;
    }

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

    private static double dist(int x, int y, int z, int tx, int ty, int tz) {
        int dx = x - tx, dy = y - ty, dz = z - tz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private boolean straightLine(int sx, int sy, int sz, int tx, int ty, int tz) {
        double d = dist(sx, sy, sz, tx, ty, tz);
        int steps = (int) Math.ceil(d * 2);
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            if (!this.isOpen(MathHelper.floor_double(sx + 0.5 + (tx - sx) * t), MathHelper.floor_double(sy + 0.5 + (ty - sy) * t),
                    MathHelper.floor_double(sz + 0.5 + (tz - sz) * t))) return false;
        }
        return true;
    }

    public PathEntity findPath(int tx, int ty, int tz) {
        int sx = MathHelper.floor_double(this.mob.posX - this.mob.width / 2 + 0.01), sy = MathHelper.floor_double(this.mob.posY + 0.01),
                sz = MathHelper.floor_double(this.mob.posZ - this.mob.width / 2 + 0.01);
        float range = this.getPathSearchRange() + 8.0F;
        if (dist(sx, sy, sz, tx, ty, tz) > range) return null;
        if (this.isOpen(tx, ty, tz) && this.straightLine(sx, sy, sz, tx, ty, tz)) {
            return new PathEntity(new PathPoint[]{new PathPoint(sx, sy, sz), new PathPoint(tx, ty, tz)});
        }
        Map<Long, Node> nodes = new HashMap<Long, Node>();
        Map<Long, Boolean> open = new HashMap<Long, Boolean>();
        PriorityQueue<Node> queue = new PriorityQueue<Node>();
        Node start = new Node(sx, sy, sz);
        start.f = dist(sx, sy, sz, tx, ty, tz);
        nodes.put(key(sx, sy, sz), start);
        queue.add(start);
        Node best = start;
        double bestH = start.f;
        int expansions = 0;
        while (!queue.isEmpty() && expansions++ < this.maxExpansions) {
            Node n = queue.poll();
            if (n.closed) continue;
            n.closed = true;
            double h = dist(n.x, n.y, n.z, tx, ty, tz);
            if (h < bestH) {
                bestH = h;
                best = n;
            }
            if (h < 1.0D) break;
            for (int[] d : DIRS) {
                int nx = n.x + d[0], ny = n.y + d[1], nz = n.z + d[2];
                long k = key(nx, ny, nz);
                Boolean o = open.get(k);
                if (o == null) {
                    o = this.isOpen(nx, ny, nz);
                    open.put(k, o);
                }
                if (!o) continue;
                int axes = Math.abs(d[0]) + Math.abs(d[1]) + Math.abs(d[2]);
                if (axes > 1 && (!this.isOpen(n.x + d[0], n.y, n.z) || !this.isOpen(n.x, n.y + d[1], n.z) || !this.isOpen(n.x, n.y, n.z + d[2]))) continue;
                double g = n.g + Math.sqrt(axes);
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
                queue.add(m);
            }
        }
        if (best == start) return null;
        List<PathPoint> points = new ArrayList<PathPoint>();
        for (Node n = best; n != null; n = n.parent) points.add(0, new PathPoint(n.x, n.y, n.z));
        return new PathEntity(points.toArray(new PathPoint[0]));
    }

    @Override
    public PathEntity getPathToXYZ(double x, double y, double z) {
        return this.findPath(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    @Override
    public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
        return this.setPath(this.getPathToXYZ(x, y, z), speed);
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity e) {
        return this.findPath(MathHelper.floor_double(e.posX), MathHelper.floor_double(e.boundingBox.minY + 0.1D), MathHelper.floor_double(e.posZ));
    }

    @Override
    public boolean tryMoveToEntityLiving(Entity e, double speed) {
        PathEntity p = this.getPathToEntityLiving(e);
        return p != null && this.setPath(p, speed);
    }

    @Override
    public boolean setPath(PathEntity p, double speed) {
        if (p == null) {
            this.path = null;
            return false;
        }
        if (p != this.path) {
            this.path = p;
            this.lastProgressTick = this.ticks;
            this.lastX = this.mob.posX;
            this.lastY = this.mob.posY;
            this.lastZ = this.mob.posZ;
        }
        this.speed = speed;
        return p.getCurrentPathLength() > 0;
    }

    @Override
    public PathEntity getPath() { return this.path; }

    @Override
    public boolean noPath() { return this.path == null || this.path.isFinished(); }

    @Override
    public void clearPathEntity() { this.path = null; }

    @Override
    public void setSpeed(double speed) { this.speed = speed; }

    @Override
    public void onUpdateNavigation() {
        this.ticks++;
        if (this.noPath()) return;
        double half = this.sizeXZ / 2.0D;
        double cx = this.mob.posX, cy = this.mob.posY, cz = this.mob.posZ;
        int len = this.path.getCurrentPathLength();
        for (int i = Math.min(len - 1, this.path.getCurrentPathIndex() + 3); i >= this.path.getCurrentPathIndex(); i--) {
            PathPoint p = this.path.getPathPointFromIndex(i);
            double dx = p.xCoord + half - cx, dy = p.yCoord - cy, dz = p.zCoord + half - cz;
            if (dx * dx + dy * dy + dz * dz < 1.0D) {
                this.path.setCurrentPathIndex(i + 1);
                break;
            }
        }
        if (this.path.isFinished()) {
            this.path = null;
            return;
        }
        if (this.ticks - this.lastProgressTick > 100) {
            double dx = this.mob.posX - this.lastX, dy = this.mob.posY - this.lastY, dz = this.mob.posZ - this.lastZ;
            if (dx * dx + dy * dy + dz * dz < 2.25D) {
                this.path = null;
                return;
            }
            this.lastProgressTick = this.ticks;
            this.lastX = this.mob.posX;
            this.lastY = this.mob.posY;
            this.lastZ = this.mob.posZ;
        }
        PathPoint p = this.path.getPathPointFromIndex(this.path.getCurrentPathIndex());
        this.mob.getMoveHelper().setMoveTo(p.xCoord + half, p.yCoord, p.zCoord + half, this.speed);
    }
}
