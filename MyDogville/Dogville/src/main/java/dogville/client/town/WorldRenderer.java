package dogville.client.town;

import dogville.client.art.Art;
import dogville.common.Npc;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static dogville.client.art.Palette.*;

final class WorldRenderer {
    private static final int T = Town.TILE;

    private final Camera camera;
    private final Map<Role, double[]> shown;
    private final Map<Role, Pose> target;
    private final HoverInfo hover;

    WorldRenderer(Camera camera, Map<Role, double[]> shown, Map<Role, Pose> target, HoverInfo hover) {
        this.camera = camera;
        this.shown = shown;
        this.target = target;
        this.hover = hover;
    }

    void draw(Graphics2D g, double animTime) {
        Graphics2D wg = (Graphics2D) g.create();
        wg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        wg.scale(camera.zoom, camera.zoom);
        wg.translate(-camera.x, -camera.y);

        int tx0 = Math.max(0, Math.floorDiv(camera.x, T));
        int ty0 = Math.max(0, Math.floorDiv(camera.y, T));
        int tx1 = Math.min(Town.COLS - 1, (int) Math.ceil((camera.x + camera.viewW) / T));
        int ty1 = Math.min(Town.ROWS - 1, (int) Math.ceil((camera.y + camera.viewH) / T));
        int waterFrame = (int) (animTime / 0.5) % 3;

        List<Item> items = new ArrayList<>();

        for (int ty = ty0; ty <= ty1; ty++) {
            for (int tx = tx0; tx <= tx1; tx++) {
                Town.Tile t = Town.tile(tx, ty);
                int px = tx * T;
                int py = ty * T;
                int hs = hash(tx, ty);

                switch (t) {
                    case PATH:
                    case DOOR:
                        drawPath(wg, tx, ty, hs);
                        break;
                    case WATER:
                        wg.drawImage(Art.water(waterFrame), px, py, null);
                        break;
                    default:
                        wg.drawImage(Art.grass(hs % 11 == 0 ? 3 : hs % 3), px, py, null);
                }

                switch (t) {
                    case TREE:
                        items.add(new Item(inOrchard(tx, ty) ? Art.appleTree() : Art.tree(hs % 3), px, py - T, py + T));
                        break;
                    case BUSH:
                        items.add(new Item(Art.bush(), px, py, py + T));
                        break;
                    case FENCE:
                        items.add(new Item(fenceImage(tx, ty), px, py, py + T));
                        break;
                    case DOOR:
                        if (isGate(tx, ty)) {
                            items.add(new Item(Art.gate(), px, py, py + T));
                        }
                        break;
                    default:
                        break;
                }
            }
        }

        for (Town.Place p : Town.PLACES) {
            BufferedImage b = Art.building(p.id);
            if (b != null) {
                items.add(new Item(b, p.tx * T, p.ty * T, (p.ty + p.th - 1) * T + 4));
            }
        }

        for (Npc n : Npc.ALL) {
            if (n.tx < tx0 - 1 || n.tx > tx1 + 1 || n.ty < ty0 - 1 || n.ty > ty1 + 2) {
                continue;
            }
            items.add(new Item(Art.npcSprite(n, n.facing), n.tx * T, n.ty * T + T - Art.CHAR_H, n.ty * T + T));
        }

        wg.setColor(new Color(0, 0, 0, 70));
        for (Npc n : Npc.ALL) {
            wg.fillOval(n.tx * T + 2, n.ty * T + T - 3, 12, 5);
        }
        for (Role r : Role.values()) {
            double[] s = shown.get(r);
            if (s != null) {
                wg.fillOval((int) Math.round(s[0]) - 6, (int) Math.round(s[1]) + 1, 12, 5);
            }
        }

        for (Role r : Role.values()) {
            double[] s = shown.get(r);
            Pose p = target.get(r);
            if (s == null || p == null) {
                continue;
            }
            int frame = p.moving ? (int) (animTime / 0.14) % 4 : 0;
            int bob = p.moving && (frame == 1 || frame == 3) ? 1 : 0;
            items.add(new Item(Art.character(r, p.facing, frame),
                    (int) Math.round(s[0]) - Art.CHAR_W / 2,
                    (int) Math.round(s[1]) + 4 - Art.CHAR_H - bob,
                    s[1] + Town.HALF_H));
        }

        items.sort(Comparator.comparingDouble((Item i) -> i.sortY));
        for (Item i : items) {
            wg.drawImage(i.img, i.x, i.y, null);
        }

        if (hover.npc != null) {
            int bounce = (int) Math.round(Math.sin(animTime * 6) * 1.5);
            int cx = hover.npc.tx * T + T / 2;
            int top = hover.npc.ty * T + T - Art.CHAR_H - 8 + bounce;
            wg.setColor(INK);
            wg.fillPolygon(new int[]{cx - 4, cx + 4, cx}, new int[]{top - 1, top - 1, top + 5}, 3);
            wg.setColor(new Color(0xF2C94C));
            wg.fillPolygon(new int[]{cx - 3, cx + 3, cx}, new int[]{top, top, top + 4}, 3);
        }

        wg.dispose();
    }

    private void drawPath(Graphics2D g, int tx, int ty, int hs) {
        int px = tx * T;
        int py = ty * T;
        g.drawImage(Art.path(hs % 4), px, py, null);
        if (!pathLike(tx, ty - 1)) {
            edge(g, px, py, T, 1, px, py + 1, T, 1);
        }
        if (!pathLike(tx, ty + 1)) {
            edge(g, px, py + T - 1, T, 1, px, py + T - 2, T, 1);
        }
        if (!pathLike(tx - 1, ty)) {
            edge(g, px, py, 1, T, px + 1, py, 1, T);
        }
        if (!pathLike(tx + 1, ty)) {
            edge(g, px + T - 1, py, 1, T, px + T - 2, py, 1, T);
        }
    }

    private static void edge(Graphics2D g, int x1, int y1, int w1, int h1, int x2, int y2, int w2, int h2) {
        g.setColor(DIRT_EDGE);
        g.fillRect(x1, y1, w1, h1);
        g.setColor(DIRT_DARK);
        g.fillRect(x2, y2, w2, h2);
    }

    private static boolean pathLike(int tx, int ty) {
        Town.Tile t = Town.tile(tx, ty);
        return t == Town.Tile.PATH || t == Town.Tile.DOOR;
    }

    private static boolean isGate(int tx, int ty) {
        Town.Place o = Town.PLACES[Town.ORCHARD];
        return o.ix == tx && o.iy == ty;
    }

    private static boolean fenceLike(int tx, int ty) {
        Town.Tile t = Town.tile(tx, ty);
        return t == Town.Tile.FENCE || (t == Town.Tile.DOOR && isGate(tx, ty));
    }

    private static BufferedImage fenceImage(int tx, int ty) {
        boolean h = fenceLike(tx - 1, ty) || fenceLike(tx + 1, ty);
        boolean v = fenceLike(tx, ty - 1) || fenceLike(tx, ty + 1);
        if (h && v) {
            return Art.fencePost();
        }
        return v ? Art.fenceV() : Art.fenceH();
    }

    private static boolean inOrchard(int tx, int ty) {
        Town.Place o = Town.PLACES[Town.ORCHARD];
        return tx >= o.tx && tx < o.tx + o.tw && ty >= o.ty && ty < o.ty + o.th;
    }

    private static int hash(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h & 0x7fffffff;
    }

    private static final class Item {
        final BufferedImage img;
        final int x;
        final int y;
        final double sortY;

        Item(BufferedImage img, int x, int y, double sortY) {
            this.img = img;
            this.x = x;
            this.y = y;
            this.sortY = sortY;
        }
    }
}