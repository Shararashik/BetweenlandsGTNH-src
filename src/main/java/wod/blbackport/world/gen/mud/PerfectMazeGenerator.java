package wod.blbackport.world.gen.mud;

import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

/**
 * 1.12 PerfectMazeGenerator + MazeGenerator (MovingBlocks, Apache License 2.0, author synopia): perfect maze by recursive
 * backtracking; cell bits N 1, S 2, E 4, W 8 = open passage. Here the random comes from the generator (1.12: new Random()).
 */
public class PerfectMazeGenerator {

    public enum Direction {
        N(1, 0, -1), S(2, 0, 1), E(4, 1, 0), W(8, -1, 0);
        public final int bit, dx, dy;
        public Direction opposite;

        static {
            N.opposite = S;
            S.opposite = N;
            E.opposite = W;
            W.opposite = E;
        }

        Direction(int bit, int dx, int dy) {
            this.bit = bit;
            this.dx = dx;
            this.dy = dy;
        }
    }

    private final int[][] maze;
    private final int width, height;
    private final Random random;

    public PerfectMazeGenerator(int width, int height, Random random) {
        this.width = width;
        this.height = height;
        this.maze = new int[width][height];
        this.random = random;
    }

    public int[][] generateMaze() {
        this.generateMaze(0, 0);
        return this.maze;
    }

    private void generateMaze(int cx, int cy) {
        Direction[] dirs = Direction.values();
        Collections.shuffle(Arrays.asList(dirs), this.random);
        for (Direction dir : dirs) {
            int nx = cx + dir.dx;
            int ny = cy + dir.dy;
            if (between(nx, this.width) && between(ny, this.height) && this.maze[nx][ny] == 0) {
                this.maze[cx][cy] |= dir.bit;
                this.maze[nx][ny] |= dir.opposite.bit;
                this.generateMaze(nx, ny);
            }
        }
    }

    private static boolean between(int v, int upper) {
        return v >= 0 && v < upper;
    }
}
