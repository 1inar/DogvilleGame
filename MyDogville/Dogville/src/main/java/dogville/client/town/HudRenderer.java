package dogville.client.town;

import dogville.client.art.Art;
import dogville.common.Npc;
import dogville.common.Role;
import dogville.common.Town;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static dogville.client.art.Palette.*;

final class HudRenderer {
    private final Camera camera;
    private final Map<Role, double[]> shown;
    private final HoverInfo hover;

    HudRenderer(Camera camera, Map<Role, double[]> shown, HoverInfo hover) {
        this.camera = camera;
        this.shown = shown;
        this.hover = hover;
    }

    void drawNames(Graphics2D g, Role local, Map<Role, ?> target) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();

        for (Role r : Role.values()) {
            double[] s = shown.get(r);
            if (s == null || target.get(r) == null) {
                continue;
            }
            int sx = camera.toScreenX(s[0]);
            int sy = camera.toScreenY(s[1] + 4 - Art.CHAR_H - 5);
            String name = r.title;
            int x = sx - fm.stringWidth(name) / 2;

            g.setColor(INK);
            for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                g.drawString(name, x + d[0], sy + d[1]);
            }
            g.setColor(r.color.brighter());
            g.drawString(name, x, sy);
        }
    }

    void drawHud(Graphics2D g, int w, int h, Role local, int chapter) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        String hint = "WASD или стрелки — ходьба, мышь на жителе — разговор";
        int bw = fm.stringWidth(hint) + 48;

        Art.panel(g, 12, 12, bw, 44, 3);
        g.setColor(INK);
        g.drawString(hint, 36, 40);

        if (chapter >= 0) {
            String label = chapter == 0 ? "Пролог" : "Глава " + chapter;
            int lw = fm.stringWidth(label) + 48;
            Art.panel(g, w - lw - 12, 12, lw, 44, 3);
            g.setColor(INK);
            g.drawString(label, w - lw + 12, 40);
        }

        double[] s = local == null ? null : shown.get(local);
        if (s == null) {
            return;
        }
        int id = Town.nearPlace(s[0], s[1]);
        if (id < 0 || hover.npc != null) {
            return;
        }

        String name = Town.PLACES[id].name;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        fm = g.getFontMetrics();
        int pw = fm.stringWidth(name) + 64;

        Art.panel(g, (w - pw) / 2, h - 76, pw, 52, 3);
        g.setColor(INK);
        g.drawString(name, (w - fm.stringWidth(name)) / 2, h - 43);
    }

    void drawDialog(Graphics2D g, int w, int h, int chapter, int cruelty, double animTime) {
        if (hover.npc == null) {
            return;
        }
        int s = 3;
        int pw = Math.min(w - 48, 820);
        int ph = 196;
        int x0 = (w - pw) / 2;
        int y0 = h - ph - 20;
        Art.panel(g, x0, y0, pw, ph, s);

        int ps = 128;
        int px = x0 + 4 * s + 20;
        int py = y0 + 4 * s + 16;

        g.setColor(WOOD_DARK);
        g.fillRect(px - 6, py - 6, ps + 12, ps + 12);
        g.setColor(WOOD_LIGHT);
        g.fillRect(px - 4, py - 4, ps + 8, ps + 8);

        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(Art.portrait(hover.npc), px, py, ps, ps, null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                old == null ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : old);

        int tx = px + ps + 30;
        int tw = x0 + pw - 4 * s - 20 - tx;

        g.setColor(INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.drawString(hover.npc.name, tx, py + 20);

        g.setColor(WOOD_MID);
        g.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 15));
        g.drawString(hover.npc.title, tx, py + 42);

        g.setColor(INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        FontMetrics fm = g.getFontMetrics();
        int left = (int) Math.min(100000, (animTime - hover.since) * 45);
        int y = py + 72;

        for (String line : wrap(hover.npc.line(chapter, cruelty), fm, tw)) {
            if (left <= 0) {
                break;
            }
            g.drawString(line.length() <= left ? line : line.substring(0, left), tx, y);
            left -= line.length() + 1;
            y += 24;
        }
    }

    static Npc hoverAt(int mouseX, int mouseY, Camera camera) {
        if (mouseX < 0 || camera.zoom <= 0) {
            return null;
        }
        double wx = camera.toWorldX(mouseX);
        double wy = camera.toWorldY(mouseY);
        for (Npc n : Npc.ALL) {
            if (wx >= n.tx * Town.TILE && wx < n.tx * Town.TILE + Town.TILE
                    && wy >= n.ty * Town.TILE + Town.TILE - Art.CHAR_H
                    && wy < n.ty * Town.TILE + Town.TILE) {
                return n;
            }
        }
        return null;
    }

    private static List<String> wrap(String text, FontMetrics fm, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();

        for (String word : text.split(" ")) {
            String next = cur.length() == 0 ? word : cur + " " + word;
            if (fm.stringWidth(next) > width && cur.length() > 0) {
                lines.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(next);
            }
        }

        if (cur.length() > 0) {
            lines.add(cur.toString());
        }
        return lines;
    }
}