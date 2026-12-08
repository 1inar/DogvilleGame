package dogville.client;

import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

public class WalkDemo {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(WalkDemo::show);
    }

    static TownPanel build() {
        TownPanel panel = new TownPanel();
        panel.setLocalRole(Role.GRACE);
        for (Role r : Role.values()) panel.setPose(r, Town.spawn(r));

        Pose start = Town.spawn(Role.GRACE);
        double[] me = {start.x, start.y};
        Pose.Facing[] face = {Pose.Facing.DOWN};
        double[] clock = {0};

        panel.setUpdater(dt -> {
            clock[0] += dt;
            int dx = panel.dx(), dy = panel.dy();
            double[] n = Town.step(me[0], me[1], dx, dy, dt);
            boolean moved = n[0] != me[0] || n[1] != me[1];
            me[0] = n[0];
            me[1] = n[1];
            if (dx != 0 || dy != 0) face[0] = Pose.Facing.of(dx, dy, face[0]);
            panel.setPose(Role.GRACE, new Pose(me[0], me[1], face[0], moved));

            double tomX = 360 + 60 * Math.sin(clock[0] * 0.7);
            double tomV = Math.cos(clock[0] * 0.7);
            panel.setPose(Role.TOM, new Pose(tomX, 14 * Town.TILE + 8,
                    tomV > 0 ? Pose.Facing.RIGHT : Pose.Facing.LEFT, true));

            double chuckY = 15 * Town.TILE + 12 + 8 * Math.sin(clock[0] * 1.1);
            double chuckV = Math.cos(clock[0] * 1.1);
            panel.setPose(Role.CHUCK, new Pose(8 * Town.TILE + 8, chuckY,
                    chuckV > 0 ? Pose.Facing.DOWN : Pose.Facing.UP, true));
        });

        int[] story = {1, 25};
        panel.setStory(story[0], story[1]);
        for (int d = 0; d <= 9; d++) {
            int chapter = d;
            panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_0 + d, 0), "chapter" + d);
            panel.getActionMap().put("chapter" + d, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    story[0] = chapter;
                    panel.setStory(story[0], story[1]);
                }
            });
        }
        panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_K, 0), "cruel");
        panel.getActionMap().put("cruel", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                story[1] = story[1] < 60 ? 80 : 25;
                panel.setStory(story[0], story[1]);
            }
        });
        return panel;
    }

    static void show() {
        TownPanel panel = build();
        JFrame frame = new JFrame("Догвилль: прогулка");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(panel);
        frame.setMinimumSize(new Dimension(640, 400));
        frame.setSize(1100, 680);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        panel.requestFocusInWindow();
        panel.start();
    }
}