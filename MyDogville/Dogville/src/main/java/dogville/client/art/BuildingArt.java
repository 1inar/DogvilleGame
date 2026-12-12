package dogville.client.art;

import dogville.client.art.Art;
import dogville.common.Town;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import static dogville.client.art.Palette.*;

final class BuildingArt {
    private static final int T = Art.T;

    private BuildingArt() {
    }

    static BufferedImage building(Town.Place p) {
        int w = p.tw * T;
        int h = p.th * T;
        BufferedImage im = ArtSupport.image(w, h);
        Graphics2D g = im.createGraphics();
        int doorX = (p.ix - p.tx) * T;

        if (p.kind == Town.Kind.CAVE) {
            drawCave(g, w, h, doorX);
        } else {
            drawHouse(g, p.id, w, h, doorX);
        }
        g.dispose();
        ArtSupport.outline(im, OUTLINE);
        return im;
    }

    private static void drawHouse(Graphics2D g, int id, int w, int h, int doorX) {
        Color roof;
        Color roofDark;
        Color roofLight;
        Color wall;
        Color wallDark;
        Color trim;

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

        ArtSupport.fill(g, wall, 0, rh, w, 2 * T);
        for (int x = 3; x < w; x += 4) {
            ArtSupport.fill(g, wallDark, x, rh + 3, 1, 2 * T - 6);
        }
        ArtSupport.fill(g, new Color(0x8E8A80), 0, h - 3, w, 3);
        ArtSupport.fill(g, new Color(0xA8A49A), 0, h - 3, w, 1);

        for (int cx : new int[]{doorX - 22, doorX + 26}) {
            if (cx >= 4 && cx + 12 <= w - 4) {
                drawWindow(g, cx, rh + 8, trim, id == Town.TOM);
            }
        }
        ArtSupport.fill(g, trim, doorX + 2, h - 17, 12, 17);
        ArtSupport.fill(g, new Color(0x5C3A1E), doorX + 3, h - 16, 10, 16);
        ArtSupport.fill(g, new Color(0x7A4E2A), doorX + 4, h - 15, 3, 14);
        ArtSupport.fill(g, new Color(0x7A4E2A), doorX + 9, h - 15, 3, 14);
        ArtSupport.fill(g, new Color(0xF2C94C), doorX + 11, h - 8, 2, 2);

        if (id == Town.MISSION) {
            ArtSupport.fill(g, trim, doorX + 7, rh + 3, 2, 8);
            ArtSupport.fill(g, trim, doorX + 4, rh + 6, 8, 2);
        }

        ArtSupport.fill(g, roof, 0, 0, w, rh);
        for (int y = 0; y < rh; y += 4) {
            ArtSupport.fill(g, roofDark, 0, y + 3, w, 1);
            for (int x = ((y / 4) % 2) * 3; x < w; x += 6) {
                ArtSupport.fill(g, roofDark, x, y, 1, 3);
            }
        }
        ArtSupport.fill(g, roofLight, 0, 0, w, 2);
        ArtSupport.fill(g, roofDark, 0, 0, 1, rh);
        ArtSupport.fill(g, roofDark, w - 1, 0, 1, rh);
        ArtSupport.fill(g, trim, 0, rh - 2, w, 2);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(0, rh, w, 3);

        if (id == Town.TOM) {
            ArtSupport.fill(g, new Color(0x5E3328), w - 29, 2, 11, 3);
            ArtSupport.fill(g, new Color(0x8A4B3A), w - 28, 5, 9, 12);
            ArtSupport.fill(g, new Color(0xA45F4A), w - 28, 5, 3, 12);
        } else if (id == Town.MISSION) {
            ArtSupport.fill(g, new Color(0xF1E8D4), w / 2 - 1, 6, 3, 14);
            ArtSupport.fill(g, new Color(0xF1E8D4), w / 2 - 5, 10, 11, 3);
        } else if (id == Town.STORE) {
            for (int x = 2, i = 0; x < w - 4; x += 4, i++) {
                Color c = i % 2 == 0 ? new Color(0xD04A3A) : new Color(0xF4EEE0);
                ArtSupport.fill(g, c, x, rh + 3, 4, 7);
                ArtSupport.fill(g, c, x + 1, rh + 10, 2, 1);
            }
        }
    }

    private static void drawWindow(Graphics2D g, int x, int y, Color trim, boolean shutters) {
        ArtSupport.fill(g, trim, x - 1, y - 1, 14, 12);
        ArtSupport.fill(g, new Color(0xCFE8F5), x, y, 12, 10);
        ArtSupport.fill(g, new Color(0xEAF6FC), x + 1, y + 1, 3, 3);
        ArtSupport.fill(g, trim, x + 5, y, 2, 10);
        ArtSupport.fill(g, trim, x, y + 4, 12, 2);

        if (shutters) {
            ArtSupport.fill(g, new Color(0x4F7F45), x - 4, y - 1, 3, 12);
            ArtSupport.fill(g, new Color(0x4F7F45), x + 13, y - 1, 3, 12);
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
            ArtSupport.fill(g, c, r.nextInt(w - 4), r.nextInt(h - 4), 3 + r.nextInt(4), 2 + r.nextInt(2));
        }
        ArtSupport.fill(g, new Color(0x9A9AA4), 8, 1, w - 16, 2);
        g.setClip(null);

        int x0 = doorX - 4;
        g.setColor(new Color(0x1E1A22));
        g.fillRoundRect(x0, h - 30, 24, 44, 14, 14);
        Color beam = new Color(0x7A5230);
        ArtSupport.fill(g, beam, x0 - 3, h - 30, 4, 30);
        ArtSupport.fill(g, beam, x0 + 23, h - 30, 4, 30);
        ArtSupport.fill(g, beam, x0 - 3, h - 33, 30, 4);
        ArtSupport.fill(g, new Color(0xF2C94C), x0 + 20, h - 28, 2, 3);
    }
}