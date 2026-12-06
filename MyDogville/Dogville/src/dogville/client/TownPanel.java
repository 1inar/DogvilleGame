package dogville.client;

import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TownPanel extends JPanel {
    public interface InputListener {
        void onInput(int dx, int dy);
    }

    public interface Updater {
        void update(double dt);
    }

    private static final int T = Town.TILE;

    private static final class Item {
        final BufferedImage img;
        final int x, y;
        final double sortY;

        Item(BufferedImage img, int x, int y, double sortY) {
            this.img = img;
            this.x = x;
            this.y = y;
            this.sortY = sortY;
        }
    }

    private final Map<Role, Pose> target = new EnumMap<>(Role.class);
    private final Map<Role, double[]> shown = new EnumMap<>(Role.class);
    private final Set<Integer> held = new HashSet<>();
    private final Timer timer;

    private Role local;
    private InputListener inputListener;
    private Updater updater;
    private double animTime;
    private long lastNanos;
    private int lastDx, lastDy;

    public TownPanel() {
        setFocusable(true);
        setBackground(new Color(0x1F2A17));
        bindKeys();

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                held.clear();
                fireInput();
            }
        });

        timer = new Timer(16, e -> {
            long now = System.nanoTime();
            double dt = Math.min(0.1, (now - lastNanos) / 1e9);
            lastNanos = now;
            advance(dt);
        });
    }

    public void setLocalRole(Role role) {
        this.local = role;
    }

    public void setInputListener(InputListener l) {
        this.inputListener = l;
    }

    public void setUpdater(Updater u) {
        this.updater = u;
    }

    public void setPose(Role role, Pose pose) {
        target.put(role, pose);
    }

    public Pose pose(Role role) {
        return target.get(role);
    }

    public void start() {
        lastNanos = System.nanoTime();
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    public int dx() {
        int right = isHeld(KeyEvent.VK_D, KeyEvent.VK_RIGHT) ? 1 : 0;
        int left = isHeld(KeyEvent.VK_A, KeyEvent.VK_LEFT) ? 1 : 0;
        return right - left;
    }

    public int dy() {
        int down = isHeld(KeyEvent.VK_S, KeyEvent.VK_DOWN) ? 1 : 0;
        int up = isHeld(KeyEvent.VK_W, KeyEvent.VK_UP) ? 1 : 0;
        return down - up;
    }

    private boolean isHeld(int a, int b) {
        return held.contains(a) || held.contains(b);
    }

    private void fireInput() {
        int dx = dx();
        int dy = dy();
        if (dx == lastDx && dy == lastDy) {
            return;
        }
        lastDx = dx;
        lastDy = dy;
        if (inputListener != null) {
            inputListener.onInput(dx, dy);
        }
    }

    private void bindKeys() {
        int[] codes = {
                KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D,
                KeyEvent.VK_UP, KeyEvent.VK_LEFT, KeyEvent.VK_DOWN, KeyEvent.VK_RIGHT
        };
        InputMap in = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        for (int code : codes) {
            in.put(KeyStroke.getKeyStroke(code, 0, false), "press" + code);
            in.put(KeyStroke.getKeyStroke(code, 0, true), "release" + code);

            am.put("press" + code, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (held.add(code)) {
                        fireInput();
                    }
                }
            });
            am.put("release" + code, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (held.remove(code)) {
                        fireInput();
                    }
                }
            });
        }
    }

    void advance(double dt) {
        animTime += dt;
        if (updater != null) {
            updater.update(dt);
        }

        for (Map.Entry<Role, Pose> e : target.entrySet()) {
            Role r = e.getKey();
            Pose p = e.getValue();
            double[] s = shown.get(r);

            if (s == null || r == local || Math.hypot(p.x - s[0], p.y - s[1]) > 48) {
                shown.put(r, new double[]{p.x, p.y});
            } else {
                double a = 1 - Math.exp(-dt * 14);
                s[0] += (p.x - s[0]) * a;
                s[1] += (p.y - s[1]) * a;
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        int w = getWidth();
        int h = getHeight();

        g.setColor(getBackground());
        g.fillRect(0, 0, w, h);

        int zoom = Math.max(2, Math.min(w / (20 * T), h / (11 * T)));
        double vw = w / (double) zoom;
        double vh = h / (double) zoom;
        double[] c = local != null && shown.get(local) != null
                ? shown.get(local) : new double[]{Town.WIDTH / 2.0, Town.HEIGHT / 2.0};

        int camX = (int) Math.round(vw >= Town.WIDTH ? (Town.WIDTH - vw) / 2 : clamp(c[0] - vw / 2, 0, Town.WIDTH - vw));
        int camY = (int) Math.round(vh >= Town.HEIGHT ? (Town.HEIGHT - vh) / 2 : clamp(c[1] - vh / 2, 0, Town.HEIGHT - vh));

        Graphics2D wg = (Graphics2D) g.create();
        wg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        wg.scale(zoom, zoom);
        wg.translate(-camX, -camY);
        drawWorld(wg, camX, camY, vw, vh);
        wg.dispose();

        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawNames(g, zoom, camX, camY);
        drawHud(g, w, h);
        g.dispose();
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void drawWorld(Graphics2D g, int camX, int camY, double vw, double vh) {
        int tx0 = Math.max(0, Math.floorDiv(camX, T));
        int ty0 = Math.max(0, Math.floorDiv(camY, T));
        int tx1 = Math.min(Town.COLS - 1, (int) Math.ceil((camX + vw) / T));
        int ty1 = Math.min(Town.ROWS - 1, (int) Math.ceil((camY + vh) / T));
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
                        drawPath(g, tx, ty, hs);
                        break;
                    case WATER:
                        g.drawImage(Art.water(waterFrame), px, py, null);
                        break;
                    default:
                        g.drawImage(Art.grass(hs % 11 == 0 ? 3 : hs % 3), px, py, null);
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

        g.setColor(new Color(0, 0, 0, 70));
        for (Role r : Role.values()) {
            double[] s = shown.get(r);
            if (s != null) {
                g.fillOval((int) Math.round(s[0]) - 6, (int) Math.round(s[1]) + 1, 12, 5);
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
                    (int) Math.round(s[0]) - Art.CHAR_W / 2, (int) Math.round(s[1]) + 4 - Art.CHAR_H - bob,
                    s[1] + Town.HALF_H));
        }

        items.sort(Comparator.comparingDouble((Item i) -> i.sortY));
        for (Item i : items) {
            g.drawImage(i.img, i.x, i.y, null);
        }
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
        g.setColor(Art.DIRT_EDGE);
        g.fillRect(x1, y1, w1, h1);
        g.setColor(Art.DIRT_DARK);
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

    private void drawNames(Graphics2D g, int zoom, int camX, int camY) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();

        for (Role r : Role.values()) {
            double[] s = shown.get(r);
            if (s == null || target.get(r) == null) {
                continue;
            }
            int sx = (int) ((s[0] - camX) * zoom);
            int sy = (int) ((s[1] + 4 - Art.CHAR_H - 5 - camY) * zoom);
            String name = r.title;
            int x = sx - fm.stringWidth(name) / 2;

            g.setColor(Art.INK);
            for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                g.drawString(name, x + d[0], sy + d[1]);
            }
            g.setColor(r.color.brighter());
            g.drawString(name, x, sy);
        }
    }

    private void drawHud(Graphics2D g, int w, int h) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        String hint = "WASD или стрелки — ходьба";
        int bw = fm.stringWidth(hint) + 48;

        Art.panel(g, 12, 12, bw, 44, 3);
        g.setColor(Art.INK);
        g.drawString(hint, 36, 40);

        double[] s = local == null ? null : shown.get(local);
        if (s == null) {
            return;
        }
        int id = Town.nearPlace(s[0], s[1]);
        if (id < 0) {
            return;
        }

        String name = Town.PLACES[id].name;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        fm = g.getFontMetrics();
        int pw = fm.stringWidth(name) + 64;

        Art.panel(g, (w - pw) / 2, h - 76, pw, 52, 3);
        g.setColor(Art.INK);
        g.drawString(name, (w - fm.stringWidth(name)) / 2, h - 43);
    }
}