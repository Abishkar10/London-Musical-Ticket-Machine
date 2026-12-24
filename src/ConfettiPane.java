import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/** Transparent glass pane that rains confetti. Mouse events pass straight through it. */
public class ConfettiPane extends JComponent {
    private static final Color[] COLOURS = {new Color(0xE74C3C), new Color(0xF1C40F), new Color(0x3498DB),
            new Color(0x2ECC71), new Color(0x9B59B6), new Color(0xFF8FB1), new Color(0xFF9F43)};

    private static class Piece { double x, y, vx, vy, rot, vr, size; Color c; }

    private static class Fly { double u; Point2D.Double from, to, ctrl; Runnable land; }
    private final List<Fly> flies = new ArrayList<>();
    private final List<Piece> pieces = new ArrayList<>();
    private final Random rnd = new Random();
    private final javax.swing.Timer timer = new javax.swing.Timer(16, e -> tick());

    public ConfettiPane() { setOpaque(false); }

    @Override public boolean contains(int x, int y) { return false; } // let clicks through

    public void celebrate() {
        int w = Math.max(getWidth(), 400), h = Math.max(getHeight(), 300);
        for (int i = 0; i < 70; i++) add(0, h, 250 + rnd.nextDouble() * 450, -(650 + rnd.nextDouble() * 500));
        for (int i = 0; i < 70; i++) add(w, h, -(250 + rnd.nextDouble() * 450), -(650 + rnd.nextDouble() * 500));
        for (int i = 0; i < 60; i++) add(rnd.nextDouble() * w, -20, (rnd.nextDouble() - 0.5) * 120, 40 + rnd.nextDouble() * 120);
        if (!timer.isRunning()) timer.start();
    }

    /** A little ticket flies from one point to another along an arc, then runs onLand. */
    public void fly(Point from, Point to, Runnable onLand) {
        Fly f = new Fly();
        f.from = new Point2D.Double(from.x, from.y);
        f.to = new Point2D.Double(to.x, to.y);
        f.ctrl = new Point2D.Double((from.x + to.x) / 2.0, Math.min(from.y, to.y) - 120);
        f.land = onLand;
        flies.add(f);
        if (!timer.isRunning()) timer.start();
    }

    private void add(double x, double y, double vx, double vy) {
        Piece p = new Piece();
        p.x = x; p.y = y; p.vx = vx; p.vy = vy;
        p.rot = rnd.nextDouble() * 6.28; p.vr = (rnd.nextDouble() - 0.5) * 14;
        p.size = 6 + rnd.nextDouble() * 6;
        p.c = COLOURS[rnd.nextInt(COLOURS.length)];
        pieces.add(p);
    }

    private void tick() {
        double dt = 0.016;
        for (Iterator<Piece> it = pieces.iterator(); it.hasNext(); ) {
            Piece p = it.next();
            p.vy += 900 * dt;
            p.vx *= 0.995;
            p.vy *= 0.992;
            p.x += p.vx * dt; p.y += p.vy * dt; p.rot += p.vr * dt;
            if (p.y > getHeight() + 30) it.remove();
        }
        for (Iterator<Fly> it = flies.iterator(); it.hasNext(); ) {
            Fly f = it.next();
            f.u += 0.032;
            if (f.u >= 1) { it.remove(); if (f.land != null) f.land.run(); }
        }
        if (pieces.isEmpty() && flies.isEmpty()) timer.stop();
        repaint();
    }

    @Override protected void paintComponent(Graphics g0) {
        if (pieces.isEmpty() && flies.isEmpty()) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (Fly f : flies) {
            for (int k = 4; k >= 0; k--) { // trail + ticket
                double u = Math.max(0, f.u - k * 0.03), v = 1 - u;
                double x = v * v * f.from.x + 2 * v * u * f.ctrl.x + u * u * f.to.x, y = v * v * f.from.y + 2 * v * u * f.ctrl.y + u * u * f.to.y;
                if (k > 0) { g.setColor(new Color(164, 208, 7, 60 - k * 10)); g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8)); continue; }
                double sc = 1 - 0.45 * f.u;
                g.setColor(new Color(0x75B022));
                g.fill(new RoundRectangle2D.Double(x - 11 * sc, y - 7 * sc, 22 * sc, 14 * sc, 4, 4));
                g.setColor(new Color(0xA4D007));
                g.draw(new RoundRectangle2D.Double(x - 11 * sc, y - 7 * sc, 22 * sc, 14 * sc, 4, 4));
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(x - 2 * sc, y - 2 * sc, 4 * sc, 4 * sc));
            }
        }
        if (pieces.isEmpty()) { g.dispose(); return; }
        for (Piece p : pieces) {
            g.setColor(p.c);
            Graphics2D gg = (Graphics2D) g.create();
            gg.translate(p.x, p.y);
            gg.rotate(p.rot);
            gg.fillRect((int) (-p.size / 2), (int) (-p.size / 4), (int) p.size, (int) (p.size / 2));
            gg.dispose();
        }
        g.dispose();
    }
}
