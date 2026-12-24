import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;

/** Slim dark scroll bar with no arrow buttons. */
public class SteamScrollBarUI extends BasicScrollBarUI {
    public static ComponentUI createUI(JComponent c) { return new SteamScrollBarUI(); }

    private static JButton none() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    @Override protected JButton createDecreaseButton(int o) { return none(); }
    @Override protected JButton createIncreaseButton(int o) { return none(); }

    @Override public Dimension getPreferredSize(JComponent c) {
        return scrollbar.getOrientation() == Adjustable.VERTICAL ? new Dimension(11, 48) : new Dimension(48, 11);
    }

    @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        g.setColor(SteamTheme.PANEL);
        g.fillRect(r.x, r.y, r.width, r.height);
    }

    @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
        if (r.isEmpty()) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(isThumbRollover() || isDragging ? new Color(0x5b7b96) : new Color(0x3d5a73));
        g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
        g.dispose();
    }
}
