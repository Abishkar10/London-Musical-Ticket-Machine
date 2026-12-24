import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;

/** Flat dark combo box with a small accent-coloured arrow. */
public class SteamComboBoxUI extends BasicComboBoxUI {
    public static ComponentUI createUI(JComponent c) { return new SteamComboBoxUI(); }

    @Override protected JButton createArrowButton() {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(SteamTheme.PANEL_LIGHT);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(SteamTheme.ACCENT);
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g.fillPolygon(new int[]{cx - 5, cx + 5, cx}, new int[]{cy - 2, cy - 2, cy + 3}, 3);
                g.dispose();
            }
        };
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        return b;
    }

    @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean hasFocus) {
        g.setColor(SteamTheme.PANEL_LIGHT);
        g.fillRect(r.x, r.y, r.width, r.height);
    }

    @Override protected void installDefaults() {
        super.installDefaults();
        comboBox.setBorder(SteamTheme.fieldBorder());
        comboBox.setBackground(SteamTheme.PANEL_LIGHT);
        comboBox.setForeground(SteamTheme.WHITE);
    }
}
