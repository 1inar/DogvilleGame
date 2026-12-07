package dogville.common;

import java.util.Arrays;

public final class Town {
    public static final int TILE = 16;
    public static final int COLS = 40;
    public static final int ROWS = 28;
    public static final int WIDTH = COLS * TILE;
    public static final int HEIGHT = ROWS * TILE;

    public static final double SPEED = 64.0;
    public static final double HALF_W = 5.0;
    public static final double HALF_H = 3.0;
    public static final double NEAR_PLACE = 24.0;
    public static final double NEAR_PLAYER = 32.0;

    public static final int ROAD_TOP = 12;
    public static final int ROAD_BOTTOM = 14;

    public static final int MINE = 0;
    public static final int TOM = 1;
    public static final int MISSION = 2;
    public static final int STORE = 3;
    public static final int ORCHARD = 4;
    public static final int BUSHES = 5;

    public enum Tile {
        GRASS(false), PATH(false), DOOR(false), TREE(true), WATER(true),
        WALL(true), FENCE(true), BUSH(true), NPC(true);

        public final boolean solid;

        Tile(boolean solid) {
            this.solid = solid;
        }
    }

    public enum Kind {
        CAVE, BUILDING, ORCHARD, BUSHES
    }

    public static final class Place {
        public final int id;
        public final String name;
        public final Kind kind;
        public final int tx, ty, tw, th;
        public final int ix, iy;

        Place(int id, String name, Kind kind, int tx, int ty, int tw, int th, int ix, int iy) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.tx = tx;
            this.ty = ty;
            this.tw = tw;
            this.th = th;
            this.ix = ix;
            this.iy = iy;
        }

        public double px() {
            return ix * TILE + TILE / 2.0;
        }

        public double py() {
            return iy * TILE + TILE / 2.0;
        }
    }

    public static final Place[] PLACES = {
            new Place(MINE,    "Шахта",  Kind.CAVE,2,  3,  6, 5,  5,  7),
            new Place(TOM,     "Дом Тома",Kind.BUILDING,11, 4,  7, 5, 14,  8),
            new Place(MISSION, "Миссия", Kind.BUILDING,21, 3,  8, 6, 25,  8),
            new Place(STORE,   "Лавка",  Kind.BUILDING,31, 4,  7, 5, 34,  8),
            new Place(ORCHARD, "Сад Чака", Kind.ORCHARD,2,  17, 14, 8,  8, 17),
            new Place(BUSHES,  "Крыжовник",  Kind.BUSHES,21, 19, 6, 2, 23, 18)
    };

    private static final Tile[][] GRID = build();

    private Town() {
    }

    private static Tile[][] build() {
        Tile[][] g = new Tile[ROWS][COLS];
        for (Tile[] row : g) {
            Arrays.fill(row, Tile.GRASS);
        }

        for (int x = 0; x < COLS; x++) {
            g[0][x] = Tile.TREE;
            g[ROWS - 1][x] = Tile.TREE;
        }
        for (int y = 0; y < ROWS; y++) {
            g[y][0] = Tile.TREE;
            g[y][COLS - 1] = Tile.TREE;
        }

        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                boolean margin = y <= 2 || y >= 25 || x == 1 || x == COLS - 2;
                if (margin && (x * 7 + y * 13) % 5 == 0) {
                    g[y][x] = Tile.TREE;
                }
            }
        }

        int[][] extra = {{9, 5}, {9, 6}, {19, 6}, {29, 7}, {18, 17}, {19, 23}, {28, 15}};
        for (int[] t : extra) {
            g[t[1]][t[0]] = Tile.TREE;
        }

        for (int y = 18; y <= 24; y++) {
            for (int x = 30; x <= 37; x++) {
                g[y][x] = Tile.WATER;
            }
        }

        for (Place p : PLACES) {
            switch (p.kind) {
                case CAVE:
                case BUILDING:
                    fill(g, p, Tile.WALL);
                    break;
                case BUSHES:
                    fill(g, p, Tile.BUSH);
                    break;
                case ORCHARD:
                    fillOrchard(g, p);
                    break;
            }
        }

        for (int y = ROAD_TOP; y <= ROAD_BOTTOM; y++) {
            for (int x = 1; x < COLS - 1; x++) {
                g[y][x] = Tile.PATH;
            }
        }

        for (Place p : PLACES) {
            carvePath(g, p);
        }
        for (Npc n : Npc.ALL) {
            g[n.ty][n.tx] = Tile.NPC;
        }
        return g;
    }

    private static void fill(Tile[][] g, Place p, Tile t) {
        for (int y = p.ty; y < p.ty + p.th; y++) {
            for (int x = p.tx; x < p.tx + p.tw; x++) {
                g[y][x] = t;
            }
        }
    }

    private static void fillOrchard(Tile[][] g, Place p) {
        for (int y = p.ty; y < p.ty + p.th; y++) {
            for (int x = p.tx; x < p.tx + p.tw; x++) {
                boolean edge = x == p.tx || x == p.tx + p.tw - 1
                        || y == p.ty || y == p.ty + p.th - 1;
                if (edge) {
                    g[y][x] = Tile.FENCE;
                } else if ((x - p.tx - 1) % 3 == 1 && (y - p.ty - 1) % 3 == 1) {
                    g[y][x] = Tile.TREE;
                } else {
                    g[y][x] = Tile.GRASS;
                }
            }
        }
    }

    private static void carvePath(Tile[][] g, Place p) {
        if (p.iy < ROAD_TOP) {
            for (int y = p.iy + 1; y < ROAD_TOP; y++) {
                g[y][p.ix] = Tile.PATH;
            }
        } else {
            for (int y = ROAD_BOTTOM + 1; y < p.iy; y++) {
                g[y][p.ix] = Tile.PATH;
            }
        }
        g[p.iy][p.ix] = p.kind == Kind.BUSHES ? Tile.PATH : Tile.DOOR;
    }

    public static Tile tile(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= COLS || ty >= ROWS) {
            return Tile.TREE;
        }
        return GRID[ty][tx];
    }

    public static boolean solidAt(double px, double py) {
        return tile((int) Math.floor(px / TILE), (int) Math.floor(py / TILE)).solid;
    }

    public static boolean canStand(double x, double y) {
        return !solidAt(x - HALF_W, y - HALF_H) && !solidAt(x + HALF_W, y - HALF_H)
                && !solidAt(x - HALF_W, y + HALF_H) && !solidAt(x + HALF_W, y + HALF_H);
    }

    public static double[] step(double x, double y, double dx, double dy, double dt) {
        double len = Math.hypot(dx, dy);
        if (len == 0) {
            return new double[]{x, y};
        }
        double vx = dx / len * SPEED * dt;
        double vy = dy / len * SPEED * dt;
        double nx = x;
        double ny = y;
        if (canStand(x + vx, y)) {
            nx = x + vx;
        }
        if (canStand(nx, y + vy)) {
            ny = y + vy;
        }
        return new double[]{nx, ny};
    }

    public static int nearPlace(double x, double y) {
        int best = -1;
        double bestDist = NEAR_PLACE;
        for (Place p : PLACES) {
            double d = Math.hypot(x - p.px(), y - p.py());
            if (d <= bestDist) {
                best = p.id;
                bestDist = d;
            }
        }
        return best;
    }

    public static boolean nearEachOther(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2) <= NEAR_PLAYER;
    }

    public static Pose spawn(Role role) {
        int tx;
        int ty;
        switch (role) {
            case GRACE:
                tx = 20;
                ty = 13;
                break;
            case TOM:
                tx = 14;
                ty = 10;
                break;
            default:
                tx = 8;
                ty = 15;
                break;
        }
        return new Pose(tx * TILE + TILE / 2.0, ty * TILE + TILE / 2.0, Pose.Facing.DOWN, false);
    }
}