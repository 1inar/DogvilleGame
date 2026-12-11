package dogville.client;

import dogville.common.Msg;
import dogville.common.Role;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;

public final class MenuPanel extends JPanel {
    public interface Actions {
        void host(String name, Role role, int port, boolean solo, boolean fast);

        void join(String name, Role role, String host, int port);

        void ready(boolean on);

    }

    private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    private static final int TILE = Art.T * 3;

    private final Actions actions;
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final JTextField nameField = new JTextField("Игрок", 14);
    private final JTextField hostField = new JTextField("localhost", 14);
    private final JTextField portField = new JTextField("5000", 6);
    private final JComboBox<String> roleBox = new JComboBox<>();
    private final JCheckBox soloBox = new JCheckBox("Тестовый режим: начать без всех троих");
    private final JCheckBox fastBox = new JCheckBox("Быстрый режим для показа (раунды по 12 секунд)");
    private final JLabel connectStatus = new JLabel(" ");
    private final JButton hostButton = new JButton("Создать игру");
    private final JButton joinButton = new JButton("Подключиться");
    private final JLabel[] roleLabels = new JLabel[Role.values().length];
    private final JLabel info = new JLabel(" ");
    private final JLabel lobbyStatus = new JLabel(" ");
    private final JButton readyButton = new JButton("Готов");

    private boolean readyOn;

    public MenuPanel(Actions actions) {
        this.actions = actions;
        setLayout(new GridBagLayout());

        for (Role r : Role.values()) {
            roleBox.addItem(r.title);
        }

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Art.PAPER);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Art.WOOD_DARK, 6),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Art.WOOD_LIGHT, 4),
                        BorderFactory.createEmptyBorder(18, 24, 18, 24))));

        body.setOpaque(false);
        body.add(buildConnect(), "connect");
        body.add(buildLobby(), "lobby");
        card.add(body);

        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.NORTH;
        c.weighty = 1;
        c.insets = new Insets(160, 0, 0, 0);
        add(card, c);
        setPreferredSize(new Dimension(1100, 680));
    }

    private JPanel buildConnect() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        row(p, 0, "Имя", nameField);
        row(p, 1, "Роль", roleBox);
        row(p, 2, "Адрес сервера", hostField);
        row(p, 3, "Порт", portField);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(8, 0, 8, 0);

        style(soloBox);
        soloBox.setOpaque(false);
        p.add(soloBox, c);

        style(fastBox);
        fastBox.setOpaque(false);
        c.gridy = 5;
        p.add(fastBox, c);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.add(styled(hostButton));
        buttons.add(styled(joinButton));
        c.gridy = 6;
        p.add(buttons, c);

        style(connectStatus);

        connectStatus.setForeground(new Color(0x9A2A1E));
        c.gridy = 7;
        p.add(connectStatus, c);

        hostButton.addActionListener(e -> {
            Integer port = port();
            if (port == null) {
                return;
            }
            setBusy(true);
            setStatus("Запускаем сервер…");
            actions.host(name(), role(), port, soloBox.isSelected(), fastBox.isSelected());
        });

        joinButton.addActionListener(e -> {
            Integer port = port();
            if (port == null) {
                return;

            }
            String host = hostField.getText().trim();
            if (host.isEmpty()) {
                setStatus("Укажите адрес сервера");
                return;
            }
            setBusy(true);
            setStatus("Подключаемся…");
            actions.join(name(), role(), host, port);
        });
        return p;
    }

    private JPanel buildLobby() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Ждём остальных жителей");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        title.setForeground(Art.INK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(title);
        p.add(Box.createVerticalStrut(12));

        for (Role r : Role.values()) {
            JLabel l = new JLabel(r.title);
            style(l);
            l.setIcon(new ColorIcon(r.color));
            l.setIconTextGap(12);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            roleLabels[r.ordinal()] = l;
            p.add(l);
            p.add(Box.createVerticalStrut(8));

        }

        p.add(Box.createVerticalStrut(6));
        style(info);
        info.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(info);
        p.add(Box.createVerticalStrut(6));
        style(lobbyStatus);
        lobbyStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lobbyStatus);
        p.add(Box.createVerticalStrut(10));

        styled(readyButton);
        readyButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(readyButton);

            readyButton.addActionListener(e -> {
            readyOn = !readyOn;
            readyButton.setText(readyOn ? "Не готов" : "Готов");
            actions.ready(readyOn);
        });
        return p;
    }

    private void row(JPanel p, int y, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(4, 0, 4, 12);
        c.anchor = GridBagConstraints.WEST;

        JLabel l = new JLabel(label);
        style(l);
        p.add(l, c);
        c.gridx = 1;
        c.insets = new Insets(4, 0, 4, 0);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        style(field);
        p.add(field, c);
    }

    private static void style(JComponent c) {
        c.setFont(FONT);
        c.setForeground(Art.INK);
    }

    private static JButton styled(JButton b) {

        style(b);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBackground(Art.WOOD_LIGHT);

        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Art.WOOD_DARK, 3),
                BorderFactory.createEmptyBorder(8, 18, 8, 18)));
        return b;
    }

    private String name() {

        String n = nameField.getText().trim();
        return n.isEmpty() ? role().title : n;
    }

    private Role role() {
        return Role.values()[Math.max(0, roleBox.getSelectedIndex())];
    }


    private Integer port() {
        try {
            int p = Integer.parseInt(portField.getText().trim());
            if (p < 1 || p > 65535) {
                throw new NumberFormatException();
            }
            return p;
        } catch (NumberFormatException e) {

            setStatus("Порт должен быть числом от 1 до 65535");
            return null;
        }
    }

    public void setStatus(String text) {
        connectStatus.setText(text.isEmpty() ? " " : text);
    }

    public void setBusy(boolean busy) {
        hostButton.setEnabled(!busy);
        joinButton.setEnabled(!busy);
    }

    public void showConnect() {
        setBusy(false);
        readyOn = false;
        readyButton.setText("Готов");
        cards.show(body, "connect");
    }

        public void showLobby(String infoText) {
        readyOn = false;
        readyButton.setText("Готов");
        info.setText(infoText);
        cards.show(body, "lobby");
    }

    public void updateLobby(Msg m, Role me) {
        int joined = 0;

        for (Role r : Role.values()) {
            String n = m.get(r.name(), "");
            boolean ready = "1".equals(m.get(r.name() + "_R"));
            StringBuilder sb = new StringBuilder(r.title).append(" — ");

            if (n.isEmpty()) {
                sb.append("ждём игрока…");

            } else {
                joined++;
                sb.append(n);
                if (r == me) {
                    sb.append(" (вы)");
                }
                sb.append(ready ? "  ✔ готов" : "  …");
            }

            roleLabels[r.ordinal()].setText(sb.toString());
            if (r == me) {
                readyOn = ready;
                readyButton.setText(ready ? "Не готов" : "Готов");
            }
        }

        int need = m.getInt("need", 3);

        lobbyStatus.setText("Игра начнётся, когда все нажмут «Готов» (нужно игроков: " + need + ", сейчас: " + joined + ")");
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        for (int y = 0; y < getHeight(); y += TILE) {

            for (int x = 0; x < getWidth(); x += TILE) {
                int hs = (x / TILE * 73856093) ^ (y / TILE * 19349663);
                int v = Math.abs(hs % 11) == 0 ? 3 : Math.abs(hs) % 3;
                g.drawImage(Art.grass(v), x, y, TILE, TILE, null);
            }
        }

        int w = getWidth();
            int pw = Math.min(w - 48, 560);
            Art.panel(g, (w - pw) / 2, 28, pw, 104, 4);

        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 46));
        FontMetrics fm = g.getFontMetrics();
        String title = "ДОГВИЛЛЬ";
        g.setColor(Art.INK);
        g.drawString(title, (w - fm.stringWidth(title)) / 2, 88);

        g.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 15));
        fm = g.getFontMetrics();
        String sub = "кооперативная история для троих";
        g.setColor(Art.WOOD_MID);
        g.drawString(sub, (w - fm.stringWidth(sub)) / 2, 114);
        g.dispose();
    }

    private static final class ColorIcon implements Icon {
        private final Color color;

         ColorIcon(Color color) {
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(Art.OUTLINE);
            g.fillRect(x, y, 20, 20);
            g.setColor(color);
            g.fillRect(x + 2, y + 2, 16, 16);
        }

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 20;
        }
    }
}