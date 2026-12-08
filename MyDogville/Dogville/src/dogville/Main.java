package dogville;

import dogville.client.GameRoot;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GameRoot root = new GameRoot();
            JFrame frame = new JFrame("Догвилль");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {

                @Override
                public void windowClosing(WindowEvent e) {
                    root.shutdown();
                }
            });

            frame.add(root);

            frame.setMinimumSize(new Dimension(800, 560));
            frame.setSize(1100, 680);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}