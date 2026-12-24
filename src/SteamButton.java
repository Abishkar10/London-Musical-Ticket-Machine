import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Flat store-style button: green PRIMARY, translucent-blue SECONDARY, or text-only FLAT (nav). */
public class SteamButton extends JButton {
    public enum Kind { PRIMARY, SECONDARY, FLAT }

    private Kind kind;
    private boolean active;
    private double hover, rt = -1;
    private int rx, ry;
    private final javax.swing.Timer anim = new javax.swing.Timer(16, e -> step());

    public SteamButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(SteamTheme.font(Font.BOLD, 12.5f));
        setForeground(Color.WHITE);
        getModel().addChangeListener(e -> { if (!anim.isRunning()) anim.start(); });
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { rx = e.getX(); ry = e.getY(); rt = 0; if (!anim.isRunning()) anim.start(); }
        });
    }

    public void setKind(Kind k) { this.kind = k; repaint(); }
    public void setActive(boolean a) { this.active = a; repaint(); }

    private void step() {
        double target = getModel().isRollover() && isEnabled() ? 1 : 0;
        hover += (target - hover) * 0.3;
        if (rt >= 0) { rt += 0.07; if (rt >= 1) rt = -1; }
        if (Math.abs(hover - target) < 0.02) { hover = target; if (rt < 0) anim.stop(); }
        repaint();
    }

    @Override public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        FontMetrics fm = getFontMetrics(getFont());
        int padX = kind == Kind.FLAT ? 14 : 18;
        return new Dimension(fm.stringWidth(getText()) + padX * 2, kind == Kind.FLAT ? 40 : 30);
    }

    private static Color lerp(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        int dy = getModel().isPressed() ? 1 : 0;
        Color text;
        if (kind == Kind.PRIMARY) {
            Color a = lerp(SteamTheme.GREEN, new Color(0x8ed629), hover), b = lerp(SteamTheme.GREEN_DARK, new Color(0x6aa621), hover);
            if (!isEnabled()) { a = new Color(0x44505c); b = new Color(0x3a444f); }
            g.setPaint(new GradientPaint(0, 0, a, w, 0, b));
            g.fill(new RoundRectangle2D.Double(0, dy, w, h - 1, 4, 4));
            text = isEnabled() ? Color.WHITE : SteamTheme.DIM;
        } else if (kind == Kind.SECONDARY) {
            g.setColor(new Color(102, 192, 244, (int) (50 + 60 * hover)));
            g.fill(new RoundRectangle2D.Double(0, dy, w, h - 1, 4, 4));
            text = isEnabled() ? lerp(SteamTheme.ACCENT, Color.WHITE, hover) : SteamTheme.DIM;
        } else {
            text = lerp(new Color(0xb8b6b4), Color.WHITE, Math.max(hover, active ? 1 : 0));
            if (active) { g.setColor(SteamTheme.ACCENT); g.fillRect(10, h - 4, w - 20, 3); }
        }
        if (rt >= 0 && kind != Kind.FLAT) { // click ripple
            Graphics2D rg = (Graphics2D) g.create();
            rg.clip(new RoundRectangle2D.Double(0, 0, w, h, 4, 4));
            rg.setColor(new Color(255, 255, 255, (int) (80 * (1 - rt))));
            double r = rt * Math.max(w, h) * 1.2;
            rg.fill(new java.awt.geom.Ellipse2D.Double(rx - r, ry - r, r * 2, r * 2));
            rg.dispose();
        }
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        g.setColor(text);
        g.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h + fm.getAscent() - fm.getDescent()) / 2 + dy);
        g.dispose();
    }
}
