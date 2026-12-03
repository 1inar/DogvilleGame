package dogville.client;

import dogville.common.Msg;
import dogville.common.MsgType;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GamePanel extends JPanel {

    private final Map<Role, Pose> poses = new HashMap<>();
    private final List<String> availableActions = new ArrayList<>();
    private final JTextArea log = new JTextArea(6, 40);
    private final JLabel status = new JLabel("Подключение...");

    private Socket socket;
    private BufferedWriter out;
    private Role me;

    public GamePanel(String host, int port, Role role) {
        setLayout(new BorderLayout());
        setBackground(new Color(0x2B2B2B));

        JPanel side = new JPanel(new BorderLayout());
        log.setEditable(false);
        log.setFocusable(false);
        side.add(new JScrollPane(log), BorderLayout.CENTER);
        side.add(status, BorderLayout.SOUTH);
        side.setPreferredSize(new Dimension(340, 0));
        add(side, BorderLayout.EAST);

        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKey(e);
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });

        connect(host, port, role);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Town.WIDTH, Town.HEIGHT);
    }

    private void connect(String host, int port, Role role) {
        new Thread(() -> {
            try {
                socket = new Socket(host, port);
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out = new BufferedWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                send(Msg.of(MsgType.JOIN, "role", role.name()));
                send(Msg.of(MsgType.READY));
                String line;
                while ((line = in.readLine()) != null) {
                    Msg msg = Msg.decode(line);
                    SwingUtilities.invokeLater(() -> handle(msg));
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> status.setText("Отключено: " + ex.getMessage()));
            }
        }, "net").start();
    }

    private void send(Msg msg) {
        try {
            out.write(msg.encode());
            out.write('\n');
            out.flush();
        } catch (Exception ignored) {
        }
    }

    private void handle(Msg msg) {
        switch (msg.type) {
            case JOIN_OK:
                me = Role.parse(msg.get("role", ""));
                status.setText("Вы: " + (me == null ? "?" : me.title));
                break;
            case ROUND:
                handleRound(msg);
                break;
            case RESULT:
                log.append(msg.get("text", ""));
                log.append("\n");
                log.append("Жестокость " + msg.get("cruelty") + " / Достоинство " + msg.get("dignity") + " / Тревога " + msg.get("alarm") + "\n");
                status.setText("Ожидание других игроков...");
                scrollLogToBottom();
                break;
            case END:
                log.append("\n" + msg.get("text", "") + "\n");
                status.setText("Игра окончена");
                scrollLogToBottom();
                break;
            case ERR:
                log.append("Ошибка: " + msg.get("text", "") + "\n");
                scrollLogToBottom();
                break;
            default:
                break;
        }
    }

    private void handleRound(Msg msg) {
        availableActions.clear();
        String ids = msg.get("actions", "");
        if (!ids.isEmpty()) {
            for (String id : ids.split(",")) {
                availableActions.add(id);
            }
        }
        applyPoses(msg.get("poses", ""));
        log.append("Глава " + msg.get("chapter") + "\n");
        status.setText("Действия: " + ids + " — нажмите 1.." + availableActions.size());
        scrollLogToBottom();
        repaint();
    }

    private void applyPoses(String field) {
        poses.clear();
        if (field.isEmpty()) {
            return;
        }
        for (String entry : field.split(";")) {
            int colon = entry.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            Role r = Role.parse(entry.substring(0, colon));
            Pose p = Pose.parse(entry.substring(colon + 1));
            if (r != null && p != null) {
                poses.put(r, p);
            }
        }
    }

    private void handleKey(KeyEvent e) {
        if (availableActions.isEmpty()) {
            return;
        }
        int index = e.getKeyChar() - '1';
        if (index < 0 || index >= availableActions.size()) {
            return;
        }
        send(Msg.of(MsgType.ACTION, "action", availableActions.get(index)));
        availableActions.clear();
        status.setText("Ход принят");
    }

    private void scrollLogToBottom() {
        log.setCaretPosition(log.getDocument().getLength());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        int scale = Math.min(getWidth() / Town.WIDTH, getHeight() / Town.HEIGHT);
        if (scale < 1) {
            scale = 1;
        }
        int offsetX = (getWidth() - Town.WIDTH * scale) / 2;
        int offsetY = (getHeight() - Town.HEIGHT * scale) / 2;

        g2.translate(offsetX, offsetY);
        g2.scale(scale, scale);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        for (int ty = 0; ty < Town.ROWS; ty++) {
            for (int tx = 0; tx < Town.COLS; tx++) {
                int x = tx * Town.TILE;
                int y = ty * Town.TILE;
                switch (Town.tile(tx, ty)) {
                    case GRASS:
                        g2.drawImage(Art.grass((tx + ty) % 4), x, y, null);
                        break;
                    case PATH:
                        g2.drawImage(Art.path((tx + ty) % 4), x, y, null);
                        break;
                    case WATER:
                        g2.drawImage(Art.water((tx + ty) % 3), x, y, null);
                        break;
                    case TREE:
                        g2.drawImage(Art.tree((tx + ty) % 3), x, y - Town.TILE, null);
                        break;
                    case FENCE:
                        g2.drawImage(Art.fenceH(), x, y, null);
                        break;
                    case BUSH:
                        g2.drawImage(Art.bush(), x, y, null);
                        break;
                    default:
                        break;
                }
            }
        }

        for (Town.Place p : Town.PLACES) {
            if (p.kind == Town.Kind.BUILDING || p.kind == Town.Kind.CAVE) {
                g2.drawImage(Art.building(p.id), p.tx * Town.TILE, p.ty * Town.TILE, null);
            }
        }

        for (Map.Entry<Role, Pose> e : poses.entrySet()) {
            Pose p = e.getValue();
            g2.drawImage(Art.character(e.getKey(), p.facing, 0),
                    (int) p.x - Art.CHAR_W / 2, (int) p.y - Art.CHAR_H, null);
        }
    }
}