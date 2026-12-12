package dogville.client.town;

import dogville.client.StoryView;
import dogville.common.Npc;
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
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.Map;

public final class TownPanel extends JPanel {
    public interface InputListener {
        void onInput(int dx, int dy);
    }

    public interface Updater {
        void update(double dt);
    }

    public interface Overlay {
        void paint(Graphics2D g, int w, int h);
    }

    private final Map<Role, Pose> target = new EnumMap<>(Role.class);
    private final Map<Role, double[]> shown = new EnumMap<>(Role.class);
    private final InputState input = new InputState();
    private final Camera camera = new Camera();
    private final HoverInfo hover = new HoverInfo();
    private final Timer timer;

    private Role local;
    private InputListener inputListener;
    private Updater updater;
    private Overlay overlay;
    private WorldRenderer world;
    private HudRenderer hud;

    private double animTime;
    private long lastNanos;
    private int lastDx;
    private int lastDy;
    private int mouseX = -1;
    private int mouseY = -1;
    private int chapter = -1;
    private int cruelty = 25;

    public TownPanel() {
        setFocusable(true);
        setBackground(new Color(0x1F2A17));
        bindKeys();
        bindMouse();

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                input.clear();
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

    private WorldRenderer world() {
        if (world == null) {
            world = new WorldRenderer(camera, shown, target, hover);
        }
        return world;
    }

    private HudRenderer hud() {
        if (hud == null) {
            hud = new HudRenderer(camera, shown, hover);
        }
        return hud;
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

    public void setOverlay(Overlay o) {
        this.overlay = o;
    }

    public void bindKey(int code, Runnable action) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(code, 0), "key" + code);
        getActionMap().put("key" + code, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    public void setPose(Role role, Pose pose) {
        target.put(role, pose);
    }

    public Pose pose(Role role) {
        return target.get(role);
    }

    public void removePose(Role role) {
        target.remove(role);
        shown.remove(role);
    }

    public void clear() {
        target.clear();
        shown.clear();
        input.clear();
        lastDx = 0;
        lastDy = 0;
    }

    public void setStory(int chapter, int cruelty) {
        this.chapter = chapter;
        this.cruelty = cruelty;
    }

    public void start() {
        lastNanos = System.nanoTime();
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    public int dx() {
        return input.dx();
    }

    public int dy() {
        return input.dy();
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
                    if (input.press(code)) {
                        fireInput();
                    }
                }
            });
            am.put("release" + code, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (input.release(code)) {
                        fireInput();
                    }
                }
            });
        }
    }

    private void bindMouse() {
        MouseAdapter m = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseX = -1;
                mouseY = -1;
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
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

        double[] focus = local != null ? shown.get(local) : null;
        camera.update(w, h, focus, animTime);

        Npc found = HudRenderer.hoverAt(mouseX, mouseY, camera);
        if (found != hover.npc) {
            hover.npc = found;
            hover.since = animTime;
            setCursor(Cursor.getPredefinedCursor(found != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        world().draw(g, animTime);

        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        hud().drawNames(g, local, target);
        hud().drawHud(g, w, h, local, chapter);
        hud().drawDialog(g, w, h, chapter, cruelty, animTime);

        if (overlay != null) {
            overlay.paint(g, w, h);
        }
        g.dispose();
    }
}