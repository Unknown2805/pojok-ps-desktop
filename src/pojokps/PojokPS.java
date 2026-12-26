package pojokps;

import java.awt.Color;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import ui.LoginFrame;

public final class PojokPS {
    private PojokPS() {
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            // Dark theme defaults untuk JOptionPane & Popup
            UIManager.put("OptionPane.background", new Color(19, 28, 49));
            UIManager.put("Panel.background", new Color(19, 28, 49));
            UIManager.put("OptionPane.messageForeground", new Color(241, 245, 249));
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}