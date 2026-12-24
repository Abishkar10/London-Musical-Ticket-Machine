import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Generated poster for the selected musical: fades in, slides up, and a shine sweeps across. */
public class PosterPanel extends JPanel {
    private Musical musical;
    private long start;
    private final javax.swing.Timer timer = new javax.swing.Timer(16, e -> { repaint(); if (progress() >= 1.0) ((javax.swing.Timer) e.getSource()).stop(); });

    private boolean hovering;
    private double mx, my, tiltX, tiltY, targetX, targetY;
    private final javax.swing.Timer tilt = new javax.swing.Timer(16, e -> {
        tiltX += (targetX - tiltX) * 0.2;
        tiltY += (targetY - tiltY) * 0.2;
        if (!hovering && Math.abs(tiltX) < 0.01 && Math.abs(tiltY) < 0.01) { tiltX = tiltY = 0; ((javax.swing.Timer) e.getSource()).stop(); }
        repaint();
    });

    public PosterPanel() {
        setPreferredSize(new Dimension(170, 230));
        setOpaque(false);
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent e) {
                hovering = true;
                mx = e.getX(); my = e.getY();
                targetX = (mx / getWidth() - 0.5) * 2;
                targetY = (my / getHeight() - 0.5) * 2;
                if (!tilt.isRunning()) tilt.start();
            }
        });
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseExited(java.awt.event.MouseEvent e) { hovering = false; targetX = targetY = 0; }
        });
    }

    public void setMusical(Musical m) {
        this.musical = m;
        start = System.nanoTime();
        timer.restart();
        repaint();
    }

    private double progress() { return (System.nanoTime() - start) / 1.3e9; } // 0..1 over 1.3 s

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        if (musical == null) {
            g.setColor(Color.GRAY);
            g.drawString("Select a musical", 40, h / 2);
            g.dispose();
            return;
        }
        double p = Math.min(1.0, progress());
        double fade = Math.min(1.0, p / 0.35), ease = 1 - Math.pow(1 - fade, 3);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) ease));
        g.translate(0, (1 - ease) * 16);
        g.translate(w / 2.0, h / 2.0);
        g.shear(tiltX * 0.05, tiltY * 0.03);
        g.scale(1 + Math.abs(tiltX) * 0.015 + Math.abs(tiltY) * 0.015, 1 + Math.abs(tiltX) * 0.015 + Math.abs(tiltY) * 0.015);
        g.translate(-w / 2.0, -h / 2.0);
        Shape card = new RoundRectangle2D.Double(0, 0, w, h - 8, 4, 4);
        g.setClip(card);

        float hue = (Math.abs(musical.getTitle().hashCode()) % 360) / 360f;
        g.setPaint(new GradientPaint(0, 0, Color.getHSBColor(hue, 0.8f, 0.45f), 0, h, Color.getHSBColor(hue, 0.5f, 0.95f)));
        g.fill(card);
        g.setColor(new Color(255, 255, 255, 120));
        for (int i = 0; i < 12; i++) {
            int x = (int) (((musical.getTitle().hashCode() >> i) & 0xff) / 255.0 * (w - 20)) + 5;
            int y = (i * 37 + 11) % (h / 2);
            int tw = (int) (2 + 2.5 * Math.abs(Math.sin(i + p * 6))); // twinkle
            g.fillOval(x, y, tw + 2, tw + 2);
        }
        g.setColor(Color.WHITE);
        g.setFont(new Font("Serif", Font.BOLD, 20));
        FontMetrics fm = g.getFontMetrics();
        int y = h / 2 + 6;
        StringBuilder line = new StringBuilder();
        for (String word : musical.getTitle().split(" ")) {
            if (fm.stringWidth(line + word) > w - 20 && line.length() > 0) {
                String s = line.toString().trim();
                g.drawString(s, (w - fm.stringWidth(s)) / 2, y);
                y += fm.getHeight(); line.setLength(0);
            }
            line.append(word).append(' ');
        }
        String s = line.toString().trim();
        g.drawString(s, (w - fm.stringWidth(s)) / 2, y);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        String v = musical.getVenue();
        g.drawString(v, (w - g.getFontMetrics().stringWidth(v)) / 2, h - 22);

        double sp = (p - 0.3) / 0.6; // shine sweep
        if (sp > 0 && sp < 1) {
            double x = -60 + sp * (w + 120);
            g.setPaint(new GradientPaint((float) x, 0, new Color(255, 255, 255, 0), (float) x + 30, 30, new Color(255, 255, 255, 110)));
            Path2D band = new Path2D.Double();
            band.moveTo(x, 0); band.lineTo(x + 40, 0); band.lineTo(x + 10, h); band.lineTo(x - 30, h); band.closePath();
            g.fill(band);
        }
        if (hovering) { // light follows the cursor
            g.setPaint(new RadialGradientPaint(new Point2D.Double(mx, my), 90f, new float[]{0f, 1f},
                    new Color[]{new Color(255, 255, 255, 70), new Color(255, 255, 255, 0)}));
            g.fill(card);
        }
        g.dispose();
    }
}
