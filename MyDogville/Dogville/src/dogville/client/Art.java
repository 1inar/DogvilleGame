package dogville.client;

import dogville.common.Look;
import dogville.common.Npc;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

public final class Art {
    public static final int T = Town.TILE;
    public static final int CHAR_W = 16;
    public static final int CHAR_H = 24;

    public static final Color GRASS = new Color(0x86C54B);
    public static final Color GRASS_DARK = new Color(0x6FAE3A);
    public static final Color GRASS_LIGHT = new Color(0xA3DB63);
    public static final Color DIRT = new Color(0xC9A06B);
    public static final Color DIRT_DARK = new Color(0xB08850);
    public static final Color DIRT_EDGE = new Color(0x9C7843);
    public static final Color PEBBLE = new Color(0x8E7350);
    public static final Color WATER = new Color(0x4FA8D8);
    public static final Color WATER_DEEP = new Color(0x3A8CC0);
    public static final Color WATER_LIGHT = new Color(0x9ADCF5);
    public static final Color OUTLINE = new Color(0x3A2A22);
    public static final Color TREE_OUTLINE = new Color(0x1F4A22);
    public static final Color WOOD_DARK = new Color(0x4A2E14);
    public static final Color WOOD_MID = new Color(0x8A5A2B);
    public static final Color WOOD_LIGHT = new Color(0xC58B4E);
    public static final Color PAPER = new Color(0xF7E8C4);
    public static final Color INK = new Color(0x3B2A1E);
    public static final Color SKIN = new Color(0xF2C9A0);

    private static final BufferedImage[] GRASS_TILES = new BufferedImage[4];
    private static final BufferedImage[] PATH_TILES = new BufferedImage[4];
    private static final BufferedImage[] WATER_TILES = new BufferedImage[3];
    private static final BufferedImage[] TREES = new BufferedImage[3];
    private static final BufferedImage[] BUILDINGS = new BufferedImage[Town.PLACES.length];
    private static final BufferedImage[][][] CHARACTERS = new BufferedImage[Role.values().length][4][4];
    private static final BufferedImage[][] NPC_SPRITES = new BufferedImage[Npc.ALL.length][4];
    private static final BufferedImage[] ROLE_PORTRAITS = new BufferedImage[Role.values().length];
    private static final BufferedImage[] NPC_PORTRAITS = new BufferedImage[Npc.ALL.length];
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

        for (Town.Place p : Town.PLACES) {
            if (p.kind == Town.Kind.BUILDING || p.kind == Town.Kind.CAVE) {
                BUILDINGS[p.id] = makeBuilding(p);
            }
        }
        for (Role r : Role.values()) {
            for (Pose.Facing f : Pose.Facing.values()) {
                for (int frame = 0; frame < 4; frame++) {
                    CHARACTERS[r.ordinal()][f.ordinal()][frame] = makeCharacter(lookOf(r), f, frame);
                }
            }
        }
        for (Role r : Role.values()) {
            ROLE_PORTRAITS[r.ordinal()] = makePortrait(lookOf(r));
        }
        for (Npc n : Npc.ALL) {
            NPC_PORTRAITS[n.id] = makePortrait(n.look);
            for (Pose.Facing f : Pose.Facing.values()) {
                NPC_SPRITES[n.id][f.ordinal()] = makeCharacter(n.look, f, 0);
            }
        }
    }

    private Art() {
    }

    public static BufferedImage grass(int variant) {
        return GRASS_TILES[variant];
    }

    public static BufferedImage path(int variant) {
        return PATH_TILES[variant];
    }

    public static BufferedImage water(int frame) {
        return WATER_TILES[frame];
    }

    public static BufferedImage tree(int variant) {
        return TREES[variant];
    }

    public static BufferedImage appleTree() {
        return APPLE_TREE;
    }

    public static BufferedImage bush() {
        return BUSH;
    }

    public static BufferedImage fenceH() {
        return FENCE_H;
    }

    public static BufferedImage fenceV() {
        return FENCE_V;
    }

    public static BufferedImage fencePost() {
        return FENCE_POST;
    }

    public static BufferedImage gate() {
        return GATE;
    }

    public static BufferedImage building(int placeId) {
        return BUILDINGS[placeId];
    }

    public static BufferedImage character(Role role, Pose.Facing facing, int frame) {
        return CHARACTERS[role.ordinal()][facing.ordinal()][frame];
    }

    public static Look lookOf(Role role) {
        switch (role) {
            case GRACE:
                return new Look(role.hair, role.color, SKIN).skirt().longHair();
            case TOM:
                return new Look(role.hair, role.color, new Color(0x4A5A7A));
            default:
                return new Look(role.hair, role.color, new Color(0x4A5A7A)).cap(0x8B5A2B);
        }
    }

    public static BufferedImage portrait(Role role) {
        return ROLE_PORTRAITS[role.ordinal()];
    }

    public static BufferedImage portrait(Npc npc) {
        return NPC_PORTRAITS[npc.id];
    }

    public static BufferedImage npcSprite(Npc npc, Pose.Facing facing) {
        return NPC_SPRITES[npc.id][facing.ordinal()];
    }

    public static void panel(Graphics2D g, int x, int y, int w, int h, int s) {
        fill(g, WOOD_DARK, x, y, w, h);
        fill(g, WOOD_MID, x + s, y + s, w - 2 * s, h - 2 * s);
        fill(g, WOOD_LIGHT, x + 2 * s, y + 2 * s, w - 4 * s, h - 4 * s);
        fill(g, WOOD_MID, x + 3 * s, y + 3 * s, w - 6 * s, h - 6 * s);
        fill(g, PAPER, x + 4 * s, y + 4 * s, w - 8 * s, h - 8 * s);
        fill(g, WOOD_DARK, x + 2 * s, y + 2 * s, s, s);
        fill(g, WOOD_DARK, x + w - 3 * s, y + 2 * s, s, s);
        fill(g, WOOD_DARK, x + 2 * s, y + h - 3 * s, s, s);
        fill(g, WOOD_DARK, x + w - 3 * s, y + h - 3 * s, s, s);
    }

    private static BufferedImage image(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    private static void fill(Graphics2D g, Color c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    private static void outline(BufferedImage im, Color oc) {
        int w = im.getWidth();
        int h = im.getHeight();
        int[] src = new int[w * h];
        im.getRGB(0, 0, w, h, src, 0, w);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((src[y * w + x] >>> 24) != 0) {
                    continue;
                }
                boolean next = (x > 0 && (src[y * w + x - 1] >>> 24) != 0)
                        || (x < w - 1 && (src[y * w + x + 1] >>> 24) != 0)
                        || (y > 0 && (src[(y - 1) * w + x] >>> 24) != 0)
                        || (y < h - 1 && (src[(y + 1) * w + x] >>> 24) != 0);
                if (next) {
                    im.setRGB(x, y, oc.getRGB());
                }
            }
        }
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
        outline(im, TREE_OUTLINE);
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
        outline(im, TREE_OUTLINE);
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

    private static BufferedImage makeBuilding(Town.Place p) {
        int w = p.tw * T;
        int h = p.th * T;
        BufferedImage im = image(w, h);
        Graphics2D g = im.createGraphics();
        int doorX = (p.ix - p.tx) * T;

        if (p.kind == Town.Kind.CAVE) {
            drawCave(g, w, h, doorX);
        } else {
            drawHouse(g, p.id, w, h, doorX);
        }
        g.dispose();
        outline(im, OUTLINE);
        return im;
    }

    private static void drawHouse(Graphics2D g, int id, int w, int h, int doorX) {
        Color roof, roofDark, roofLight, wall, wallDark, trim;
        switch (id) {
            case Town.MISSION:
                roof = new Color(0x3F6FA8);
                roofDark = new Color(0x2F5784);
                roofLight = new Color(0x5A8CC4);
                wall = new Color(0xF1E8D4);
                wallDark = new Color(0xD9CDB2);
                trim = new Color(0x7A6A55);
                break;
            case Town.STORE:
                roof = new Color(0x8C5A3C);
                roofDark = new Color(0x6E4329);
                roofLight = new Color(0xA9764F);
                wall = new Color(0xC99A63);
                wallDark = new Color(0xB0824E);
                trim = new Color(0x5C3A1E);
                break;
            default:
                roof = new Color(0xA8473A);
                roofDark = new Color(0x8A372E);
                roofLight = new Color(0xC25B4B);
                wall = new Color(0xD9B382);
                wallDark = new Color(0xBF9A68);
                trim = new Color(0x6B4426);
        }
        int rh = h - 2 * T;

        fill(g, wall, 0, rh, w, 2 * T);
        for (int x = 3; x < w; x += 4) {
            fill(g, wallDark, x, rh + 3, 1, 2 * T - 6);
        }
        fill(g, new Color(0x8E8A80), 0, h - 3, w, 3);
        fill(g, new Color(0xA8A49A), 0, h - 3, w, 1);

        for (int cx : new int[]{doorX - 22, doorX + 26}) {
            if (cx >= 4 && cx + 12 <= w - 4) {
                drawWindow(g, cx, rh + 8, trim, id == Town.TOM);
            }
        }
        fill(g, trim, doorX + 2, h - 17, 12, 17);
        fill(g, new Color(0x5C3A1E), doorX + 3, h - 16, 10, 16);
        fill(g, new Color(0x7A4E2A), doorX + 4, h - 15, 3, 14);
        fill(g, new Color(0x7A4E2A), doorX + 9, h - 15, 3, 14);
        fill(g, new Color(0xF2C94C), doorX + 11, h - 8, 2, 2);

        if (id == Town.MISSION) {
            fill(g, trim, doorX + 7, rh + 3, 2, 8);
            fill(g, trim, doorX + 4, rh + 6, 8, 2);
        }

        fill(g, roof, 0, 0, w, rh);
        for (int y = 0; y < rh; y += 4) {
            fill(g, roofDark, 0, y + 3, w, 1);
            for (int x = ((y / 4) % 2) * 3; x < w; x += 6) {
                fill(g, roofDark, x, y, 1, 3);
            }
        }
        fill(g, roofLight, 0, 0, w, 2);
        fill(g, roofDark, 0, 0, 1, rh);
        fill(g, roofDark, w - 1, 0, 1, rh);
        fill(g, trim, 0, rh - 2, w, 2);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(0, rh, w, 3);

        if (id == Town.TOM) {
            fill(g, new Color(0x5E3328), w - 29, 2, 11, 3);
            fill(g, new Color(0x8A4B3A), w - 28, 5, 9, 12);
            fill(g, new Color(0xA45F4A), w - 28, 5, 3, 12);
        } else if (id == Town.MISSION) {
            fill(g, new Color(0xF1E8D4), w / 2 - 1, 6, 3, 14);
            fill(g, new Color(0xF1E8D4), w / 2 - 5, 10, 11, 3);
        } else if (id == Town.STORE) {
            for (int x = 2, i = 0; x < w - 4; x += 4, i++) {
                Color c = i % 2 == 0 ? new Color(0xD04A3A) : new Color(0xF4EEE0);
                fill(g, c, x, rh + 3, 4, 7);
                fill(g, c, x + 1, rh + 10, 2, 1);
            }
        }
    }

    private static void drawWindow(Graphics2D g, int x, int y, Color trim, boolean shutters) {
        fill(g, trim, x - 1, y - 1, 14, 12);
        fill(g, new Color(0xCFE8F5), x, y, 12, 10);
        fill(g, new Color(0xEAF6FC), x + 1, y + 1, 3, 3);
        fill(g, trim, x + 5, y, 2, 10);
        fill(g, trim, x, y + 4, 12, 2);

        if (shutters) {
            fill(g, new Color(0x4F7F45), x - 4, y - 1, 3, 12);
            fill(g, new Color(0x4F7F45), x + 13, y - 1, 3, 12);
        }
    }

    private static void drawCave(Graphics2D g, int w, int h, int doorX) {
        RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w, h + 20, 36, 36);
        g.setColor(new Color(0x77777F));
        g.fill(shape);
        g.setClip(shape);
        Random r = new Random(7);

        for (int i = 0; i < 80; i++) {
            int k = r.nextInt(3);
            Color c;
            if (k == 0) {
                c = new Color(0x5E5E66);
            } else if (k == 1) {
                c = new Color(0x8C8C95);
            } else {
                c = new Color(0x6A6A73);
            }
            fill(g, c, r.nextInt(w - 4), r.nextInt(h - 4), 3 + r.nextInt(4), 2 + r.nextInt(2));
        }
        fill(g, new Color(0x9A9AA4), 8, 1, w - 16, 2);
        g.setClip(null);

        int x0 = doorX - 4;
        g.setColor(new Color(0x1E1A22));
        g.fillRoundRect(x0, h - 30, 24, 44, 14, 14);
        Color beam = new Color(0x7A5230);
        fill(g, beam, x0 - 3, h - 30, 4, 30);
        fill(g, beam, x0 + 23, h - 30, 4, 30);
        fill(g, beam, x0 - 3, h - 33, 30, 4);
        fill(g, new Color(0xF2C94C), x0 + 20, h - 28, 2, 3);
    }

    private static BufferedImage makeCharacter(Look look, Pose.Facing f, int frame) {
        BufferedImage im = image(CHAR_W, CHAR_H);
        Graphics2D g = im.createGraphics();
        Color skin = look.skin;
        Color skinDark = look.skin.darker();
        Color hair = look.hair;
        Color shirt = look.shirt;
        Color shirtDark = shirt.darker();
        Color pants = look.pants;
        Color shoes = new Color(0x4A3224);
        Color rim = new Color(0x5B4A3A);
        boolean side = f == Pose.Facing.LEFT || f == Pose.Facing.RIGHT;
        int legA = frame == 1 ? -1 : 0;
        int legB = frame == 3 ? -1 : 0;
        int arm = frame == 1 ? 1 : frame == 3 ? -1 : 0;

        if (!side) {
            fill(g, pants, 5, 17, 3, 4 + legA);
            fill(g, shoes, 5, 21 + legA, 3, 2);
            fill(g, pants, 8, 17, 3, 4 + legB);
            fill(g, shoes, 8, 21 + legB, 3, 2);
        } else {
            int s = frame == 1 ? 1 : frame == 3 ? -1 : 0;
            int shift = f == Pose.Facing.LEFT ? -1 : 0;
            fill(g, pants, 6 - s, 17, 3, 4);
            fill(g, shoes, 6 - s + shift, 21, 4, 2);
            fill(g, pants, 7 + s, 17, 3, 4);
            fill(g, shoes, 7 + s + shift, 21, 4, 2);
        }

        if (!side) {
            fill(g, shirt, 4, 10, 8, 7);
            fill(g, shirtDark, 4, 15, 8, 2);
            if (look.skirt) {
                fill(g, shirt, 3, 14, 10, 4);
                fill(g, shirtDark, 3, 17, 10, 1);
            }
            fill(g, shirtDark, 2, 11 + arm, 2, 5);
            fill(g, skin, 2, 16 + arm, 2, 1);
            fill(g, shirtDark, 12, 11 - arm, 2, 5);
            fill(g, skin, 12, 16 - arm, 2, 1);
        } else {
            fill(g, shirt, 5, 10, 6, 7);
            fill(g, shirtDark, 5, 15, 6, 2);
            if (look.skirt) {
                fill(g, shirt, 4, 14, 8, 4);
                fill(g, shirtDark, 4, 17, 8, 1);
            }
            fill(g, shirtDark, 7, 11 + arm, 3, 5);
            fill(g, skin, 7, 16 + arm, 3, 1);
        }

        fill(g, skin, 4, 2, 8, 8);
        switch (f) {
            case DOWN:
                fill(g, hair, 4, 2, 8, 3);
                fill(g, hair, 4, 5, 1, 2);
                fill(g, hair, 11, 5, 1, 2);
                fill(g, INK, 6, 6, 1, 2);
                fill(g, INK, 9, 6, 1, 2);
                fill(g, new Color(0xC0766B), 7, 8, 2, 1);
                break;
            case UP:
                fill(g, hair, 4, 2, 8, 7);
                break;
            case LEFT:
                fill(g, hair, 4, 2, 8, 3);
                fill(g, hair, 7, 5, 5, 4);
                fill(g, INK, 5, 6, 1, 2);
                fill(g, skinDark, 4, 8, 1, 1);
                break;
            default:
                fill(g, hair, 4, 2, 8, 3);
                fill(g, hair, 4, 5, 5, 4);
                fill(g, INK, 10, 6, 1, 2);
                fill(g, skinDark, 11, 8, 1, 1);
        }

        if (look.longHair) {
            switch (f) {
                case DOWN:
                    fill(g, hair, 3, 4, 1, 8);
                    fill(g, hair, 12, 4, 1, 8);
                    break;
                case UP:
                    fill(g, hair, 3, 4, 10, 9);
                    break;
                case LEFT:
                    fill(g, hair, 8, 9, 4, 4);
                    break;
                default:
                    fill(g, hair, 4, 9, 4, 4);
            }
        }

        if (look.cap != null) {
            Color brim = look.cap.darker();
            fill(g, look.cap, 4, 1, 8, 3);
            switch (f) {
                case DOWN:
                    fill(g, brim, 4, 4, 8, 1);
                    break;
                case LEFT:
                    fill(g, brim, 2, 4, 5, 1);
                    break;
                case RIGHT:
                    fill(g, brim, 9, 4, 5, 1);
                    break;
                default:
                    break;
            }
        }

        if (look.glasses || look.darkGlasses) {
            switch (f) {
                case DOWN:
                    if (look.darkGlasses) {
                        fill(g, INK, 5, 6, 6, 2);
                    } else {
                        for (int x : new int[]{5, 8}) {
                            fill(g, rim, x, 5, 3, 1);
                            fill(g, rim, x, 8, 3, 1);
                            fill(g, rim, x, 6, 1, 2);
                            fill(g, rim, x + 2, 6, 1, 2);
                        }
                    }
                    break;
                case LEFT:
                    if (look.darkGlasses) {
                        fill(g, INK, 4, 6, 3, 2);
                        fill(g, INK, 7, 6, 3, 1);
                    } else {
                        fill(g, rim, 4, 5, 3, 1);
                        fill(g, rim, 4, 8, 3, 1);
                        fill(g, rim, 4, 6, 1, 2);
                        fill(g, rim, 6, 6, 1, 2);
                        fill(g, rim, 7, 6, 3, 1);
                    }
                    break;
                case RIGHT:
                    if (look.darkGlasses) {
                        fill(g, INK, 9, 6, 3, 2);
                        fill(g, INK, 6, 6, 3, 1);
                    } else {
                        fill(g, rim, 9, 5, 3, 1);
                        fill(g, rim, 9, 8, 3, 1);
                        fill(g, rim, 9, 6, 1, 2);
                        fill(g, rim, 11, 6, 1, 2);
                        fill(g, rim, 6, 6, 3, 1);
                    }
                    break;
                default:
                    break;
            }
        }

        if (look.mustache) {
            switch (f) {
                case DOWN:
                    fill(g, hair, 6, 8, 4, 1);
                    break;
                case LEFT:
                    fill(g, hair, 4, 8, 2, 1);
                    break;
                case RIGHT:
                    fill(g, hair, 10, 8, 2, 1);
                    break;
                default:
                    break;
            }
        }
        g.dispose();
        outline(im, OUTLINE);
        return im;
    }

    private static BufferedImage makePortrait(Look look) {
        BufferedImage im = image(32, 32);
        Graphics2D g = im.createGraphics();
        Color skin = look.skin;
        Color skinDark = look.skin.darker();
        Color hair = look.hair;

        fill(g, new Color(0xD9C48F), 0, 0, 32, 32);
        fill(g, new Color(0xE6D3A1), 0, 0, 32, 20);
        fill(g, new Color(0xEFE0B4), 0, 0, 32, 9);

        if (look.longHair) {
            g.setColor(hair);
            g.fillOval(5, 4, 22, 24);
            fill(g, hair, 6, 14, 20, 14);
        }

        g.setColor(look.shirt);
        g.fillOval(1, 25, 30, 18);
        fill(g, look.shirt.darker(), 11, 25, 10, 2);
        fill(g, skinDark, 13, 20, 6, 7);
        fill(g, skin, 13, 20, 6, 5);

        g.setColor(skin);
        g.fillOval(8, 5, 16, 19);
        fill(g, skin, 7, 14, 2, 4);
        fill(g, skin, 23, 14, 2, 4);
        fill(g, skinDark, 7, 15, 1, 2);
        fill(g, skinDark, 24, 15, 1, 2);

        g.setColor(hair);
        g.fillArc(7, 3, 18, 16, 0, 180);
        fill(g, hair, 7, 10, 2, 6);
        fill(g, hair, 23, 10, 2, 6);
        fill(g, hair, 9, 9, 14, 2);

        if (look.cap != null) {
            fill(g, look.cap, 7, 4, 18, 6);
            fill(g, look.cap.brighter(), 9, 4, 6, 1);
            fill(g, look.cap.darker(), 5, 10, 22, 2);
        }

        Color eyeWhite = new Color(0xFBF7EC);
        fill(g, eyeWhite, 11, 14, 4, 3);
        fill(g, eyeWhite, 17, 14, 4, 3);
        fill(g, INK, 12, 14, 2, 3);
        fill(g, INK, 18, 14, 2, 3);
        fill(g, eyeWhite, 12, 14, 1, 1);
        fill(g, eyeWhite, 18, 14, 1, 1);

        Color brow = hair.darker();
        fill(g, brow, 11, 12, 4, 1);
        fill(g, brow, 17, 12, 4, 1);
        fill(g, skinDark, 15, 17, 2, 2);
        fill(g, new Color(0xE9A58C), 10, 18, 2, 1);
        fill(g, new Color(0xE9A58C), 20, 18, 2, 1);
        fill(g, new Color(0xB5524A), 14, 21, 4, 1);
        fill(g, new Color(0xC9736A), 15, 22, 2, 1);

        if (look.glasses) {
            Color rim = new Color(0x5B4A3A);
            for (int x : new int[]{10, 16}) {
                fill(g, rim, x, 13, 6, 1);
                fill(g, rim, x, 17, 6, 1);
                fill(g, rim, x, 14, 1, 3);
                fill(g, rim, x + 5, 14, 1, 3);
            }
            fill(g, rim, 15, 14, 2, 1);
        }

        if (look.darkGlasses) {
            fill(g, INK, 10, 13, 12, 4);
            fill(g, new Color(0x5E6B78), 11, 14, 2, 1);
            fill(g, new Color(0x5E6B78), 17, 14, 2, 1);
        }

        if (look.mustache) {
            fill(g, hair, 12, 19, 8, 2);
            fill(g, hair.darker(), 12, 20, 8, 1);
        }

        fill(g, OUTLINE, 0, 0, 32, 1);
        fill(g, OUTLINE, 0, 31, 32, 1);
        fill(g, OUTLINE, 0, 0, 1, 32);
        fill(g, OUTLINE, 31, 0, 1, 32);

        g.dispose();
        return im;
    }
}