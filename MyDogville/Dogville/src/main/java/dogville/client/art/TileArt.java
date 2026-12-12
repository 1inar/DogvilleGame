package dogville.client.art;

import dogville.client.art.Art;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import static dogville.client.art.Palette.*;

final class TileArt {
    private static final int T = Art.T;

    private static final BufferedImage[] GRASS_TILES = new BufferedImage[4];
    private static final BufferedImage[] PATH_TILES = new BufferedImage[4];
    private static final BufferedImage[] WATER_TILES = new BufferedImage[3];
    private static final BufferedImage[] TREES = new BufferedImage[3];
    private static final BufferedImage APPLE_TREE;
    private static final BufferedImage BUSH;
    private static final BufferedImage FENCE_H;
    private static final BufferedImage FENCE_V;
    private static final BufferedImage FENCE_POST;
    private static final BufferedImage GATE;

    static {
        for (int i = 0; i < 4; i++) {
            GRASS_TILES[i] = makeGrass(i);
            PATH_TILES[i] = makePath(i);
        }
        for (int i = 0; i < 3; i++) {
            WATER_TILES[i] = makeWater(i);
            TREES[i] = makeTree(i, false);
        }
        APPLE_TREE = makeTree(0, true);
        BUSH = makeBush();
        FENCE_H = makeFence(true, false);
        FENCE_V = makeFence(false, true);
        FENCE_POST = makeFence(true, true);
        GATE = makeGate();
    }

    private TileArt() {
    }

    static BufferedImage grass(int v) {
        return GRASS_TILES[v];
    }

    static BufferedImage path(int v) {
        return PATH_TILES[v];
    }

    static BufferedImage water(int f) {
        return WATER_TILES[f];
    }

    static BufferedImage tree(int v) {
        return TREES[v];
    }

    static BufferedImage appleTree() {
        return APPLE_TREE;
    }

    static BufferedImage bush() {
        return BUSH;
    }

    static BufferedImage fenceH() {
        return FENCE_H;
    }

    static BufferedImage fenceV() {
        return FENCE_V;
    }

    static BufferedImage fencePost() {
        return FENCE_POST;
    }

    static BufferedImage gate() {
        return GATE;
    }

    private static BufferedImage image(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    private static void fill(Graphics2D g, Color c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    private static BufferedImage makeGrass(int v) {
        BufferedImage im = image(T, T);
        Graphics2D g = im.createGraphics();
        fill(g, GRASS, 0, 0, T, T);
        Random r = new Random(100 + v);

        for (int i = 0; i < 7; i++) {
            fill(g, GRASS_DARK, r.nextInt(T - 1), 1 + r.nextInt(T - 2), 1, 2);
        }
        for (int i = 0; i < 5; i++) {
            fill(g, GRASS_LIGHT, r.nextInt(T), r.nextInt(T), 1, 1);
        }

        if (v == 3) {
            fill(g, new Color(0xFFF2A8), 4, 5, 2, 2);
            fill(g, new Color(0xF28CB1), 10, 10, 2, 2);
        }
        g.dispose();
        return im;
    }

    private static BufferedImage makePath(int v) {
        BufferedImage im = image(T, T);
        Graphics2D g = im.createGraphics();
        fill(g, DIRT, 0, 0, T, T);
        Random r = new Random(200 + v);

        for (int i = 0; i < 9; i++) {
            fill(g, DIRT_DARK, r.nextInt(T - 2), r.nextInt(T), 2, 1);
        }
        for (int i = 0; i < 2; i++) {
            int x = r.nextInt(T - 3);
            int y = r.nextInt(T - 3);
            fill(g, PEBBLE, x, y, 2, 2);
            fill(g, new Color(0xDDBA86), x, y, 1, 1);
        }
        g.dispose();
        return im;
    }

    private static BufferedImage makeWater(int f) {
        BufferedImage im = image(T, T);
        Graphics2D g = im.createGraphics();
        fill(g, WATER, 0, 0, T, T);
        fill(g, WATER_DEEP, 2, 12, 5, 2);
        fill(g, WATER_DEEP, 10, 4, 4, 2);

        for (int k = 0; k < 3; k++) {
            int x = (k * 6 + f * 3) % 13;
            int y = 2 + k * 5;
            fill(g, WATER_LIGHT, x, y, 3, 1);
            fill(g, WATER_DEEP, x + 1, y + 1, 3, 1);
        }
        g.dispose();
        return im;
    }

    private static BufferedImage makeTree(int v, boolean apples) {
        Color[] dark = {new Color(0x2F7230), new Color(0x3A7F31), new Color(0x2A6E42)};
        Color[] mid = {new Color(0x3E8E3A), new Color(0x4A9A3F), new Color(0x358A52)};
        Color[] light = {new Color(0x5AAE4A), new Color(0x68B957), new Color(0x4FA66A)};
        BufferedImage im = image(T, 2 * T);
        Graphics2D g = im.createGraphics();

        fill(g, new Color(0x4E3420), 6, 20, 4, 11);
        fill(g, new Color(0x6B4A2B), 6, 20, 2, 11);
        fill(g, new Color(0x4E3420), 4, 29, 8, 2);

        g.setColor(dark[v]);
        g.fillOval(1, 2, 14, 20);
        g.setColor(mid[v]);
        g.fillOval(2, 2, 12, 17);
        g.setColor(light[v]);
        g.fillOval(4, 3, 6, 6);

        if (apples) {
            int[][] spots = {{3, 9}, {10, 7}, {6, 14}, {11, 13}, {8, 5}};
            for (int[] a : spots) {
                fill(g, new Color(0xD43F3A), a[0], a[1], 2, 2);
                fill(g, new Color(0xF28B82), a[0], a[1], 1, 1);
            }
        }
        g.dispose();
        ArtSupport.outline(im, TREE_OUTLINE);
        return im;
    }

    private static BufferedImage makeBush() {
        BufferedImage im = image(T, T);
        Graphics2D g = im.createGraphics();

        g.setColor(new Color(0x2F7230));
        g.fillOval(1, 5, 14, 11);
        g.setColor(new Color(0x3E8E3A));
        g.fillOval(2, 4, 12, 10);
        g.setColor(new Color(0x5AAE4A));
        g.fillOval(4, 5, 5, 3);

        int[][] berries = {{4, 8}, {9, 7}, {7, 11}, {11, 10}};
        for (int[] b : berries) {
            fill(g, new Color(0xE3D98A), b[0], b[1], 2, 2);
            fill(g, new Color(0xC9714A), b[0] + 1, b[1] + 1, 1, 1);
        }
        g.dispose();
        ArtSupport.outline(im, TREE_OUTLINE);
        return im;
    }

    private static BufferedImage makeFence(boolean horizontal, boolean vertical) {
        BufferedImage im = image(T, T);
        Graphics2D g = im.createGraphics();
        Color wood = new Color(0xB07A40);
        Color dark = new Color(0x7C5226);
        Color light = new Color(0xD29A5C);

        if (horizontal && !vertical) {
            fill(g, dark, 0, 6, T, 3);
            fill(g, wood, 0, 6, T, 2);
            fill(g, dark, 0, 11, T, 3);
            fill(g, wood, 0, 11, T, 2);
            fill(g, dark, 6, 3, 4, 12);
            fill(g, wood, 6, 3, 3, 11);
            fill(g, light, 6, 3, 3, 1);
        } else if (vertical && !horizontal) {
            fill(g, dark, 6, 0, 4, T);
            fill(g, wood, 6, 0, 3, T);
            fill(g, dark, 5, 5, 6, 6);
            fill(g, light, 5, 5, 5, 5);
        } else {
            fill(g, dark, 5, 3, 6, 12);
            fill(g, wood, 5, 3, 5, 11);
            fill(g, light, 5, 3, 5, 2);
        }
        g.dispose();
        return im;
    }

    private static BufferedImage makeGate() {
        BufferedImage im = image(T, T);
        Graphics2D g = im.createGraphics();
        Color wood = new Color(0xB07A40);
        Color dark = new Color(0x7C5226);
        Color light = new Color(0xD29A5C);

        for (int x : new int[]{0, 12}) {
            fill(g, dark, x, 2, 4, 13);
            fill(g, wood, x, 2, 3, 12);
            fill(g, light, x, 2, 3, 1);
        }
        g.dispose();
        return im;
    }
}