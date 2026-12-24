import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Animated seat map: hover row/column glow, grow, click pop, selection pulse, shake on bad seat, reveal on show change,
 * drag-to-select several seats, and keyboard control (arrows to move, Enter/Space to choose).
 */
public class SeatMap extends JComponent {
    public interface Listener { void seatClicked(String code, int clicks); }

    private static final String ROWS = DataStore.ROWS;
    private static final int COLS = DataStore.SEATS_PER_ROW;
    private static final Color FREE = new Color(0x2A475E), FREE_EDGE = new Color(0x3D6C8D), HOVER = new Color(0x3D6C8D),
            SELECTED = new Color(0x66C0F4), HELD = new Color(0x75B022), BOOKED = new Color(0x5E2A31);

    private Show show;
    private final Set<String> held = new HashSet<>();
    private String selected, hover, kbCursor;
    private final Map<String, Double> pop = new HashMap<>(), shake = new HashMap<>(), grow = new HashMap<>();
    private long revealStart = 0;
    private double phase;
    private Listener listener;
    private Consumer<List<String>> dragListener;
    private Point dragStart, dragNow;
    private boolean dragging;
    private final javax.swing.Timer timer = new javax.swing.Timer(16, e -> tick());

    public SeatMap() {
        setPreferredSize(new Dimension(520, 290));
        setOpaque(false);
        setFocusable(true);
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                String s = seatAt(e.getPoint());
                if (!Objects.equals(s, hover)) { hover = s; setCursor(Cursor.getPredefinedCursor(s != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR)); }
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (dragStart == null) return;
                dragNow = e.getPoint();
                if (!dragging && dragStart.distance(dragNow) > 8) dragging = true;
                hover = seatAt(e.getPoint());
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); dragStart = e.getPoint(); dragNow = dragStart; dragging = false; }
            @Override public void mouseExited(MouseEvent e) { if (!dragging) hover = null; }
            @Override public void mouseReleased(MouseEvent e) {
                if (dragging) {
                    List<String> picked = seatsInRect(dragRect());
                    if (!picked.isEmpty() && dragListener != null) dragListener.accept(picked);
                } else {
                    String s = seatAt(e.getPoint());
                    if (s != null) { kbCursor = s; if (listener != null) listener.seatClicked(s, e.getClickCount()); }
                }
                dragging = false; dragStart = null; dragNow = null;
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (kbCursor == null) kbCursor = "A1";
                int r = ROWS.indexOf(kbCursor.charAt(0)), c = Integer.parseInt(kbCursor.substring(1)) - 1;
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT -> c = Math.max(0, c - 1);
                    case KeyEvent.VK_RIGHT -> c = Math.min(COLS - 1, c + 1);
                    case KeyEvent.VK_UP -> r = Math.max(0, r - 1);
                    case KeyEvent.VK_DOWN -> r = Math.min(ROWS.length() - 1, r + 1);
                    case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> { if (listener != null) listener.seatClicked(kbCursor, 1); return; }
                    default -> { return; }
                }
                kbCursor = "" + ROWS.charAt(r) + (c + 1);
                hover = kbCursor;
                e.consume();
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { kbCursor = null; }
        });
    }

    public void setListener(Listener l) { this.listener = l; }
    public void setDragListener(Consumer<List<String>> l) { this.dragListener = l; }

    public void setShow(Show s) {
        if (s == show) return;
        show = s;
        revealStart = System.nanoTime();
    }

    public void setHeld(Collection<String> seats) { held.clear(); held.addAll(seats); }
    public void setSelected(String code) { selected = code; }
    public void pop(String code) { pop.put(code, 1.0); }
    public void shake(String code) { shake.put(code, 1.0); }

    /** Centre of a seat in this component's coordinates (for fly-to-cart animation). */
    public Point seatCentre(String code) {
        int r = ROWS.indexOf(code.charAt(0)), c = Integer.parseInt(code.substring(1)) - 1;
        Point2D.Double p = centre(r, c);
        return new Point((int) p.x, (int) p.y);
    }

    @Override public void addNotify() { super.addNotify(); timer.start(); }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    private void tick() {
        phase += 0.016;
        pop.replaceAll((k, v) -> v - 0.016 * 3.2);
        pop.values().removeIf(v -> v <= 0);
        shake.replaceAll((k, v) -> v - 0.016 * 2.6);
        shake.values().removeIf(v -> v <= 0);
        for (int r = 0; r < ROWS.length(); r++)
            for (int c = 1; c <= COLS; c++) {
                String code = "" + ROWS.charAt(r) + c;
                double cur = grow.getOrDefault(code, 0.0), target = code.equals(hover) ? 1.0 : 0.0;
                double next = cur + (target - cur) * 0.3;
                if (Math.abs(next - target) < 0.01) next = target;
                if (next == 0) grow.remove(code); else grow.put(code, next);
            }
        repaint();
    }

    // ---- geometry ----
    private Point2D.Double centre(int r, int c) {
        double left = 30, top = 52;
        double cw = (getWidth() - left - 10) / (double) COLS, ch = (getHeight() - top - 10) / (double) ROWS.length();
        double norm = ((c + 0.5) / COLS) * 2 - 1;
        return new Point2D.Double(left + cw * (c + 0.5), top + ch * (r + 0.5) + norm * norm * 7);
    }

    private double seatSize() {
        double cw = (getWidth() - 40) / (double) COLS, ch = (getHeight() - 62) / (double) ROWS.length();
        return Math.max(10, Math.min(cw, ch) * 0.82);
    }

    private String seatAt(Point p) {
        double s = seatSize();
        for (int r = 0; r < ROWS.length(); r++)
            for (int c = 0; c < COLS; c++) {
                Point2D.Double ctr = centre(r, c);
                if (Math.abs(p.x - ctr.x) <= s / 2 && Math.abs(p.y - ctr.y) <= s / 2) return "" + ROWS.charAt(r) + (c + 1);
            }
        return null;
    }

    private Rectangle dragRect() {
        return new Rectangle(Math.min(dragStart.x, dragNow.x), Math.min(dragStart.y, dragNow.y),
                Math.abs(dragNow.x - dragStart.x), Math.abs(dragNow.y - dragStart.y));
    }

    private List<String> seatsInRect(Rectangle rect) {
        List<String> out = new ArrayList<>();
        for (int r = 0; r < ROWS.length(); r++)
            for (int c = 0; c < COLS; c++) {
                Point2D.Double ctr = centre(r, c);
                if (rect.contains(ctr.x, ctr.y)) out.add("" + ROWS.charAt(r) + (c + 1));
            }
        return out;
    }

    @Override public String getToolTipText(MouseEvent e) {
        String s = seatAt(e.getPoint());
        if (s == null || show == null) return null;
        if (show.isBooked(s)) return s + ": already booked";
        double a = show.getMusical().getAdultPrice();
        return String.format("%s: Adult \u00a3%.2f | Senior \u00a3%.2f | Student \u00a3%.2f", s, a,
                TicketType.SENIOR.price(a), TicketType.STUDENT.price(a));
    }

    // ---- painting ----
    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();

        double sx = w * 0.16, sw = w * 0.68;
        g.setPaint(new GradientPaint(0, 4, new Color(0x2A475E), 0, 30, new Color(0x1B2838)));
        g.fill(new RoundRectangle2D.Double(sx, 4, sw, 28, 18, 18));
        g.setColor(new Color(0x66C0F4));
        g.fill(new RoundRectangle2D.Double(sx + 20, 30, sw - 40, 2, 2, 2));
        g.setColor(new Color(0xC7D5E0));
        g.setFont(getFont().deriveFont(Font.BOLD, 13f));
        FontMetrics fm = g.getFontMetrics();
        g.drawString("S T A G E", (float) (w / 2.0 - fm.stringWidth("S T A G E") / 2.0), 23);

        double base = seatSize();
        double revealP = Math.min(1.0, (System.nanoTime() - revealStart) / 6.0e8);
        g.setFont(getFont().deriveFont(Font.BOLD, (float) Math.max(9, base * 0.38)));
        fm = g.getFontMetrics();

        // row/column glow following the hovered seat
        if (hover != null && show != null) {
            int hr = ROWS.indexOf(hover.charAt(0)), hc = Integer.parseInt(hover.substring(1)) - 1;
            Point2D.Double a = centre(hr, 0), b = centre(hr, COLS - 1), top = centre(0, hc), bot = centre(ROWS.length() - 1, hc);
            g.setColor(new Color(102, 192, 244, 22));
            g.fill(new RoundRectangle2D.Double(a.x - base * 0.7, a.y - base * 0.62, b.x - a.x + base * 1.4, base * 1.24, 12, 12));
            g.fill(new RoundRectangle2D.Double(top.x - base * 0.62, top.y - base * 0.7, base * 1.24, bot.y - top.y + base * 1.4, 12, 12));
        }

        Set<String> inDrag = dragging ? new HashSet<>(seatsInRect(dragRect())) : Set.of();
        for (int r = 0; r < ROWS.length(); r++) {
            Point2D.Double lab = centre(r, 0);
            g.setColor(new Color(0x8F98A0));
            g.drawString("" + ROWS.charAt(r), 8, (float) (lab.y + fm.getAscent() / 2.0 - 2));
            for (int c = 0; c < COLS; c++) {
                String code = "" + ROWS.charAt(r) + (c + 1);
                double delay = (r * COLS + c) / (double) (ROWS.length() * COLS) * 0.6;
                double local = Math.max(0, Math.min(1, (revealP - delay) / 0.4));
                if (local <= 0) continue;
                double ease = 1 - Math.pow(1 - local, 3);
                boolean none = show == null, booked = !none && show.isBooked(code), isHeld = held.contains(code), sel = code.equals(selected);
                double scale = ease * (1 + 0.16 * grow.getOrDefault(code, 0.0) + 0.35 * Math.sin(Math.PI * (1 - pop.getOrDefault(code, 0.0))) * (pop.containsKey(code) ? 1 : 0));
                Point2D.Double ctr = centre(r, c);
                double shk = Math.sin(phase * 60) * 4 * shake.getOrDefault(code, 0.0);
                double s = base * scale;
                Graphics2D gg = (Graphics2D) g.create();
                gg.translate(ctr.x + shk, ctr.y);
                if (sel || (inDrag.contains(code) && !booked && !isHeld)) {
                    double ring = s * (1.15 + 0.12 * Math.sin(phase * 5));
                    gg.setColor(new Color(102, 192, 244, 90));
                    gg.fill(new RoundRectangle2D.Double(-ring / 2, -ring / 2, ring, ring, 12, 12));
                }
                Color fill = none ? new Color(0x26323F) : booked ? BOOKED : isHeld ? HELD : sel ? SELECTED : code.equals(hover) ? HOVER : FREE;
                gg.setColor(new Color(0, 0, 0, 60));
                gg.fill(new RoundRectangle2D.Double(-s / 2 + 1, -s / 2 + 3, s, s, 7, 7));
                gg.setColor(fill);
                gg.fill(new RoundRectangle2D.Double(-s / 2, -s / 2, s, s, 7, 7));
                gg.setColor(none ? new Color(0x323F4D) : booked ? new Color(0xD95353) : isHeld ? new Color(0xA4D007) : sel ? new Color(0xA8DCF8) : FREE_EDGE);
                gg.setStroke(new BasicStroke(1.4f));
                gg.draw(new RoundRectangle2D.Double(-s / 2, -s / 2, s, s, 7, 7));
                if (code.equals(kbCursor) && hasFocus()) { // keyboard cursor
                    gg.setColor(Color.WHITE);
                    gg.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{3f, 3f}, 0f));
                    gg.draw(new RoundRectangle2D.Double(-s / 2 - 3, -s / 2 - 3, s + 6, s + 6, 9, 9));
                }
                gg.setColor(booked ? new Color(0xE57373) : sel || isHeld ? new Color(0x0E1722) : none ? new Color(0x55616D) : new Color(0xC7D5E0));
                if (booked) {
                    gg.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    double d = s * 0.2;
                    gg.draw(new Line2D.Double(-d, -d, d, d));
                    gg.draw(new Line2D.Double(-d, d, d, -d));
                } else {
                    String t = "" + (c + 1);
                    gg.drawString(t, (float) (-fm.stringWidth(t) / 2.0), (float) (fm.getAscent() / 2.0 - 1));
                }
                gg.dispose();
            }
        }
        if (dragging) { // selection rectangle
            Rectangle r = dragRect();
            g.setColor(new Color(102, 192, 244, 40));
            g.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
            g.setColor(new Color(102, 192, 244, 200));
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{5f, 4f}, (float) (phase * 20 % 9)));
            g.drawRoundRect(r.x, r.y, r.width, r.height, 6, 6);
        }
        g.dispose();
    }
}
