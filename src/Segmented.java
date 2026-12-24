import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Three-way ticket type switch with a sliding highlight. */
public class Segmented extends JComponent {
    private final TicketType[] types = TicketType.values();
    private int selected = 0, hover = -1;
    private double pos = 0;
    private final List<Runnable> listeners = new ArrayList<>();
    private final javax.swing.Timer anim = new javax.swing.Timer(16, e -> {
        pos += (selected - pos) * 0.28;
        if (Math.abs(selected - pos) < 0.01) { pos = selected; ((javax.swing.Timer) e.getSource()).stop(); }
        repaint();
    });

    public Segmented() {
        setPreferredSize(new Dimension(250, 30));
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); setSelectedIndex(indexAt(e.getX())); }
            @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) { hover = indexAt(e.getX()); repaint(); }
        });
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_LEFT) setSelectedIndex(selected - 1);
                if (e.getKeyCode() == KeyEvent.VK_RIGHT) setSelectedIndex(selected + 1);
            }
        });
    }

    private int indexAt(int x) { return Math.max(0, Math.min(types.length - 1, x * types.length / Math.max(1, getWidth()))); }

    public TicketType getSelected() { return types[selected]; }
    public void addChangeListener(Runnable r) { listeners.add(r); }

    public void setSelectedIndex(int i) {
        i = Math.max(0, Math.min(types.length - 1, i));
        if (i == selected) return;
        selected = i;
        anim.start();
        listeners.forEach(Runnable::run);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        double sw = w / (double) types.length;
        g.setColor(SteamTheme.PANEL);
        g.fill(new RoundRectangle2D.Double(0, 0, w, h, 6, 6));
        g.setColor(SteamTheme.LINE);
        g.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 6, 6));
        g.setPaint(new GradientPaint(0, 0, SteamTheme.GREEN, 0, h, SteamTheme.GREEN_DARK));
        g.fill(new RoundRectangle2D.Double(pos * sw + 2, 2, sw - 4, h - 4, 5, 5));
        g.setFont(SteamTheme.font(Font.BOLD, 12f));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < types.length; i++) {
            String t = types[i].toString();
            double near = Math.max(0, 1 - Math.abs(pos - i));
            g.setColor(near > 0.5 ? Color.WHITE : i == hover ? SteamTheme.WHITE : SteamTheme.DIM);
            g.drawString(t, (float) (i * sw + (sw - fm.stringWidth(t)) / 2), (h + fm.getAscent() - fm.getDescent()) / 2f);
        }
        if (hasFocus()) { g.setColor(new Color(102, 192, 244, 160)); g.draw(new RoundRectangle2D.Double(1, 1, w - 3, h - 3, 6, 6)); }
        g.dispose();
    }
}
