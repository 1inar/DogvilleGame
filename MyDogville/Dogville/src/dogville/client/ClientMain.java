package dogville.client;
import dogville.common.Role;

import javax.swing.*;
import java.awt.*;

public class ClientMain {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5555;
        Role role = args.length > 2 ? Role.parse(args[2]) : null;
        if (role == null) {
            role = Role.GRACE;
        }

        Role chosen = role;
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Dogville — " + chosen.title);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new GamePanel(host, port, chosen));
            frame.pack();
            frame.setMinimumSize(new Dimension(900, 600));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

        });
    }
}