import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

/**
 * Phoebe the chibi guide, animated from the front, side and back sprites in data/images.
 * Reactions: breathing, hop, twirl, cheer, sulk, watching the seat map, turning to the cursor, speech bubbles.
 * Idle life: sway, look around, peek, stretch, bounce, stroll, and falling asleep (Z's) when left alone.
 * Emotes: hearts, music notes, "!", "?", sweat drop, sleepy Z's.
 */
public class PhoebePanel extends JPanel {
    private enum Pose { FRONT, SIDE, BACK }
    private enum Act { NONE, SWAY, LOOK, PEEK, STRETCH, BOUNCE, WALK, SLEEP }

    public enum Emote { HEART, NOTE, EXCLAIM, QUESTION, ZZZ, SWEAT }

    private static final String[] TIPS = {
            "Click a seat, pick a ticket type, then press Add to basket.",
            "Drag a box over seats to add several at once.",
            "Try the Best seats button for seats together!",
            "Press 1, 2 or 3 to switch between Adult, Senior and Student.",
            "Click a green seat again to take it out of your basket.",
            "You can type a seat like B7 instead of clicking.",
            "Row A is the closest to the stage!",
            "Seniors pay 80% and students 70% of the adult price."};
    private static final String[] CHATTER = {
            "Hehe, that tickles!", "Hi! Need help picking a seat?", "Shall we see a show?",
            "I love a matinee.", "Psst... the best seats go fast!"};

    private BufferedImage front, side, back;
    private final long t0 = System.nanoTime();
    private final Random rnd = new Random();

    private double watchAt = -10, hopStart = -10, cheerUntil = -1, oopsUntil = -1, twirlStart = -10,
            lastActivity = 0, lastTip = 0, tipEvery = 28;
    private Act act = Act.NONE;
    private double actStart, actDur, nextIdle = 6;
    private boolean actEmoted;
    private Pose shownPose = Pose.FRONT;
    private boolean shownFlip;
    private double poseChanged = -10, curCx = 110, curLift;

    private String bubbleText = "";
    private double bubbleStart = -10, bubbleEnd = -10;
    private boolean bubbleOops;

    private static class Spark { double x, y, vx, vy, life, max; }
    private static class Em { Emote type; double x, y, vx, vy, life, max, size, phase; }
    private final List<Spark> sparks = new ArrayList<>();
    private final List<Em> emotes = new ArrayList<>();
    private final javax.swing.Timer timer = new javax.swing.Timer(16, e -> tick());
    private double lastTick;

    public PhoebePanel() {
        setPreferredSize(new Dimension(220, 290));
        setOpaque(false);
        front = load("phoebe_front.png");
        side = load("phoebe_side.png");
        back = load("phoebe_back.png");
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { if (act != Act.SLEEP && now() > 2) hop(); }
            @Override public void mouseClicked(MouseEvent e) {
                if (!overSprite(e.getPoint())) return;
                poke();
                if (e.getClickCount() >= 2) { twirl(); Sfx.twirl(); emote(Emote.NOTE); say("Ta-da!", 2200); }
                else { hop(); Sfx.giggle(); emote(Emote.HEART); say(CHATTER[rnd.nextInt(CHATTER.length)], 3200); }
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                setCursor(Cursor.getPredefinedCursor(overSprite(e.getPoint()) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
    }

    private BufferedImage load(String name) {
        try { return ImageIO.read(new File("data/images/" + name)); } catch (Exception e) { return null; }
    }

    @Override public void addNotify() { super.addNotify(); timer.start(); }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    // ---------- public reactions ----------
    public void say(String text, int ms) {
        setBubble(text, ms, false);
        poke();
    }

    public void hop() { hopStart = now(); }
    public void twirl() { twirlStart = now(); }

    public void cheer(String text) {
        cheerUntil = now() + 2.6;
        Sfx.cheer();
        if (text != null) say(text, 4500);
        for (int i = 0; i < 26; i++) spark();
        emote(Emote.HEART);
    }

    /** Sulk with her back turned and show the problem in the speech bubble. */
    public void oops(String text) {
        oopsUntil = now() + 1.4;
        Sfx.oops();
        setBubble(text, 5000, true);
        emote(Emote.SWEAT);
        emote(Emote.EXCLAIM);
        poke();
    }

    public void poke() { lastActivity = now(); }

    /** She turns to watch whatever you are doing on the right-hand side of the window. */
    public void watch() { watchAt = now(); }

    /** Pops an emote above her head. */
    public void emote(Emote type) {
        int n = type == Emote.HEART ? 3 : type == Emote.NOTE ? 2 : 1;
        for (int i = 0; i < n; i++) {
            Em e = new Em();
            e.type = type;
            e.x = curCx + 6 + (rnd.nextDouble() - 0.3) * 56;
            e.y = baseY() - curLift - spriteH() * (0.78 + rnd.nextDouble() * 0.2);
            e.phase = rnd.nextDouble() * 6.28;
            e.max = e.life = (type == Emote.EXCLAIM || type == Emote.QUESTION ? 1.3 : 1.6 + rnd.nextDouble() * 0.5) + i * 0.1;
            e.size = type == Emote.HEART ? 8 + rnd.nextDouble() * 5 : type == Emote.ZZZ ? 8 : 10;
            e.vx = type == Emote.ZZZ ? 14 : (rnd.nextDouble() - 0.5) * 26;
            e.vy = type == Emote.EXCLAIM || type == Emote.QUESTION ? -6 : type == Emote.SWEAT ? 18 : -(26 + rnd.nextDouble() * 24);
            if (type == Emote.SWEAT) { e.x = curCx - 28; e.y = baseY() - curLift - spriteH() * 0.9; }
            if (i > 0) e.life += 0; // staggered via max
            emotes.add(e);
        }
    }

    // ---------- internals ----------
    private double now() { return (System.nanoTime() - t0) / 1e9; }
    private double spriteH() { return 168; }
    private double baseY() { return getHeight() - 12; }

    private boolean overSprite(Point p) {
        return Math.abs(p.x - curCx) < 70 && p.y > baseY() - spriteH() - 8 && p.y < baseY() + 6;
    }

    private void setBubble(String text, int ms, boolean oops) {
        bubbleText = text.replace('\n', ' ');
        bubbleStart = now();
        bubbleEnd = bubbleStart + ms / 1000.0;
        bubbleOops = oops;
    }

    private void spark() {
        Spark s = new Spark();
        s.x = curCx + (rnd.nextDouble() - 0.5) * 120;
        s.y = baseY() - spriteH() * (0.2 + rnd.nextDouble() * 0.8);
        s.vx = (rnd.nextDouble() - 0.5) * 80;
        s.vy = -40 - rnd.nextDouble() * 70;
        s.max = s.life = 0.7 + rnd.nextDouble() * 0.6;
        sparks.add(s);
    }

    private boolean busy(double t) {
        return t < 1.6 || t < cheerUntil || t < oopsUntil || t - twirlStart < 1.0 || t - hopStart < 0.6 || t < bubbleEnd;
    }

    private void startAct(Act a, double dur) {
        act = a;
        actStart = now();
        actDur = dur;
        actEmoted = false;
    }

    private void startRandomIdle() {
        double r = rnd.nextDouble();
        if (r < 0.22) startAct(Act.SWAY, 2.6);
        else if (r < 0.42) startAct(Act.LOOK, 3.4);
        else if (r < 0.58) startAct(Act.PEEK, 2.2);
        else if (r < 0.72) startAct(Act.STRETCH, 2.4);
        else if (r < 0.84) startAct(Act.BOUNCE, 1.4);
        else startAct(Act.WALK, 7.0);
    }

    private void tick() {
        double t = now(), dt = t - lastTick;
        lastTick = t;
        if (t < cheerUntil && rnd.nextDouble() < 0.5) spark();
        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) {
            Spark s = it.next();
            s.life -= dt; s.x += s.vx * dt; s.y += s.vy * dt;
            if (s.life <= 0) it.remove();
        }
        for (Iterator<Em> it = emotes.iterator(); it.hasNext(); ) {
            Em e = it.next();
            e.life -= dt; e.x += e.vx * dt + Math.sin(t * 4 + e.phase) * 0.25; e.y += e.vy * dt;
            if (e.life <= 0) it.remove();
        }
        if (act == Act.SLEEP) {
            if (t - lastActivity < 1.0) { // woken up!
                act = Act.NONE;
                nextIdle = t + 8;
                Sfx.wake();
                hop();
                emote(Emote.EXCLAIM);
                setBubble("Oh! I'm awake, I'm awake!", 2600, false);
            } else if (rnd.nextDouble() < 0.012) emote(Emote.ZZZ);
        } else if (t - lastActivity > 75 && t > 5) {
            startAct(Act.SLEEP, 1e9);
        } else if (act != Act.NONE && t - actStart > actDur) {
            act = Act.NONE;
            nextIdle = t + 5 + rnd.nextDouble() * 6;
        } else if (act == Act.NONE && t >= nextIdle && !busy(t) && t - lastActivity > 4) {
            startRandomIdle();
        }
        if (t - lastActivity > tipEvery && t - lastTip > tipEvery && !busy(t) && act != Act.SLEEP) { // idle tip
            lastTip = t;
            twirl();
            setBubble(TIPS[rnd.nextInt(TIPS.length)], 5200, false);
        }
        repaint();
    }

    /** Chooses the pose. Returns {pose, flipped?} where flipped is encoded as SIDE (true) or FRONT (false). */
    private Pose[] choosePose(double t) {
        Pose p = Pose.FRONT;
        boolean flip = false;
        double intro = t / 1.5;
        double u = (t - twirlStart) / 1.0;
        double au = act == Act.NONE ? 0 : (t - actStart) / actDur;
        Point m = mousePoint();
        if (intro < 1) { p = Pose.SIDE; }                         // walking in, facing right
        else if (t < oopsUntil) { p = Pose.BACK; }                // sulking
        else if (u >= 0 && u < 1) {                               // twirl: front, side, back, side(flipped), front
            double a = u * 2 * Math.PI, c = Math.cos(a), s = Math.sin(a);
            if (c > 0.6) p = Pose.FRONT;
            else if (c < -0.6) p = Pose.BACK;
            else { p = Pose.SIDE; flip = s < 0; }
        } else if (t - watchAt < 1.2) {                           // watching the seat map
            p = Pose.SIDE;
        } else if (m != null && contains(m) && Math.abs(m.x - curCx) > 55) { // looking towards the cursor
            p = Pose.SIDE;
            flip = m.x < curCx;
        } else if (act == Act.LOOK) {
            if (au < 0.28) p = Pose.SIDE;
            else if (au < 0.5) p = Pose.FRONT;
            else if (au < 0.8) { p = Pose.SIDE; flip = true; }
        } else if (act == Act.PEEK) {
            if (au < 0.45) p = Pose.BACK;
        } else if (act == Act.WALK) {
            if (au > 0.04 && au < 0.96) { p = Pose.SIDE; flip = Math.cos(au * 2 * Math.PI) < 0; }
        }
        return new Pose[]{p, flip ? Pose.SIDE : Pose.FRONT};
    }

    private Point mousePoint() {
        try {
            PointerInfo pi = MouseInfo.getPointerInfo();
            if (pi == null || !isShowing()) return null;
            Point p = pi.getLocation();
            SwingUtilities.convertPointFromScreen(p, this);
            return p;
        } catch (Exception e) { return null; }
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double t = now();
        int w = getWidth(), h = getHeight();

        g.setPaint(new GradientPaint(0, h * 0.34f, new Color(0x233B52), 0, h, new Color(0x16202D)));
        g.fill(new RoundRectangle2D.Double(0, h * 0.34, w, h * 0.66, 4, 4));
        g.setColor(new Color(102, 192, 244, 70));
        g.fillRect(0, (int) (h * 0.34), w, 2);

        Pose[] pf = choosePose(t);
        Pose pose = pf[0];
        boolean flip = pf[1] == Pose.SIDE;
        if (pose != shownPose || flip != shownFlip) { shownPose = pose; shownFlip = flip; poseChanged = t; }

        double cx = w / 2.0, yLift = 0, sx = 1, sy = 1, tilt = 0;
        double intro = Math.min(1, t / 1.5);
        if (intro < 1) {
            double e = 1 - Math.pow(1 - intro, 2);
            cx = -80 + (w / 2.0 + 80) * e;
            yLift += Math.abs(Math.sin(t * 9)) * 7;
        }
        double hu = (t - hopStart) / 0.55;
        if (hu >= 0 && hu <= 1) {
            yLift += 30 * 4 * hu * (1 - hu);
            double sq = 0.1 * (1 - Math.sin(Math.PI * hu));
            sx *= 1 + sq; sy *= 1 - sq;
        }
        if (t < cheerUntil) {
            yLift += Math.abs(Math.sin(t * 8)) * 22;
            tilt += Math.sin(t * 8) * 0.10;
        }
        if (t < oopsUntil) tilt += Math.sin(t * 38) * 0.04 * ((oopsUntil - t) / 1.4);

        // idle behaviours
        double breath = 2.3;
        if (act != Act.NONE && intro >= 1) {
            double au = Math.min(1, (t - actStart) / actDur), tau = 2 * Math.PI;
            switch (act) {
                case SWAY -> {
                    tilt += Math.sin(au * tau * 2) * 0.07;
                    cx += Math.sin(au * tau * 2) * 5;
                    if (!actEmoted) { actEmoted = true; emote(Emote.NOTE); }
                }
                case PEEK -> { if (au > 0.45 && au < 0.65) yLift += 9 * Math.sin((au - 0.45) / 0.2 * Math.PI); }
                case STRETCH -> {
                    double k = Math.sin(Math.PI * au);
                    sy *= 1 + 0.07 * k; sx *= 1 - 0.04 * k; yLift += 2 * k;
                }
                case BOUNCE -> {
                    double b = Math.abs(Math.sin(au * Math.PI * 3));
                    yLift += b * 11; sy *= 1 - 0.05 * (1 - b); sx *= 1 + 0.05 * (1 - b);
                }
                case WALK -> {
                    cx += 30 * Math.sin(au * tau);
                    if (au > 0.04 && au < 0.96) { yLift += Math.abs(Math.sin(au * tau * 9)) * 4; tilt += Math.cos(au * tau) * 0.035; }
                }
                case SLEEP -> { tilt += 0.07 + Math.sin(t * 0.8) * 0.02; sy *= 0.955; breath = 1.0; }
                default -> { }
            }
        }
        sy *= 1 + 0.012 * Math.sin(t * breath);
        sx *= 1 - 0.006 * Math.sin(t * breath);
        double sinceSwap = t - poseChanged;
        if (sinceSwap >= 0 && sinceSwap < 0.2) sx *= 0.72 + 0.28 * Math.abs(sinceSwap / 0.2 * 2 - 1);
        curCx = cx;
        curLift = yLift;

        double shadow = Math.max(0.45, 1 - yLift / 80.0);
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Ellipse2D.Double(cx - 48 * shadow, baseY() - 4, 96 * shadow, 12));

        BufferedImage img = pose == Pose.FRONT ? front : pose == Pose.SIDE ? side : back;
        if (img != null) {
            double ih = spriteH(), iw = ih * img.getWidth() / img.getHeight();
            Graphics2D gs = (Graphics2D) g.create();
            gs.translate(cx, baseY() - yLift);
            gs.rotate(tilt);
            gs.scale(sx * (flip && pose == Pose.SIDE ? -1 : 1), sy);
            gs.drawImage(img, (int) (-iw / 2), (int) -ih, (int) iw, (int) ih, null);
            gs.dispose();
        } else {
            g.setColor(Color.GRAY);
            g.drawString("(add data/images/phoebe_*.png)", 8, h / 2);
        }

        for (Spark s : sparks) {
            float a = (float) Math.max(0, Math.min(1, s.life / s.max));
            g.setColor(new Color(255, 214, 90, (int) (255 * a)));
            double r = 3 + 4 * a;
            Path2D star = new Path2D.Double();
            for (int i = 0; i < 8; i++) {
                double ang = i * Math.PI / 4, rad = i % 2 == 0 ? r : r * 0.35;
                double px = s.x + Math.cos(ang) * rad, py = s.y + Math.sin(ang) * rad;
                if (i == 0) star.moveTo(px, py); else star.lineTo(px, py);
            }
            star.closePath();
            g.fill(star);
        }
        for (Em e : emotes) drawEmote(g, e);

        drawBubble(g, t, w, cx);
        g.dispose();
    }

    private void drawEmote(Graphics2D g0, Em e) {
        Graphics2D g = (Graphics2D) g0.create();
        double age = e.max - e.life;
        float alpha = (float) Math.max(0, Math.min(1, Math.min(e.life / 0.35, age / 0.12 + 0.01)));
        double pop = Math.min(1, 0.55 + age / 0.2 * 0.45);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.translate(e.x, e.y);
        g.scale(pop, pop);
        double s = e.size;
        switch (e.type) {
            case HEART -> {
                Path2D h = new Path2D.Double();
                h.moveTo(0, s * 0.9);
                h.curveTo(-s * 1.4, s * 0.1, -s * 0.7, -s * 0.95, 0, -s * 0.3);
                h.curveTo(s * 0.7, -s * 0.95, s * 1.4, s * 0.1, 0, s * 0.9);
                g.setColor(new Color(0xFF6B9D));
                g.fill(h);
                g.setColor(new Color(255, 255, 255, 140));
                g.fill(new Ellipse2D.Double(-s * 0.7, -s * 0.5, s * 0.35, s * 0.25));
            }
            case NOTE -> {
                g.setColor(new Color(0x66C0F4));
                g.rotate(-0.35);
                g.fill(new Ellipse2D.Double(-s * 0.5, 0, s * 0.95, s * 0.65));
                g.setStroke(new BasicStroke(2f));
                g.draw(new Line2D.Double(s * 0.4, s * 0.2, s * 0.4, -s * 1.3));
                Path2D flag = new Path2D.Double();
                flag.moveTo(s * 0.4, -s * 1.3);
                flag.curveTo(s * 1.2, -s * 1.0, s * 1.2, -s * 0.5, s * 0.8, -s * 0.2);
                g.draw(flag);
            }
            case EXCLAIM, QUESTION -> {
                g.setFont(SteamTheme.font(Font.BOLD, 30f));
                String t = e.type == Emote.EXCLAIM ? "!" : "?";
                FontMetrics fm = g.getFontMetrics();
                g.setColor(new Color(0, 0, 0, 120));
                g.drawString(t, -fm.stringWidth(t) / 2f + 1, 11);
                g.setColor(e.type == Emote.EXCLAIM ? new Color(0xFFD24A) : new Color(0x66C0F4));
                g.drawString(t, -fm.stringWidth(t) / 2f, 10);
            }
            case ZZZ -> {
                double grow = 1 + age * 0.6;
                g.setFont(SteamTheme.font(Font.BOLD | Font.ITALIC, (float) (14 * grow)));
                g.setColor(new Color(0x9FC4FF));
                g.drawString("Z", 0, 0);
            }
            case SWEAT -> {
                Path2D d = new Path2D.Double();
                d.moveTo(0, -s);
                d.curveTo(s * 0.9, s * 0.1, s * 0.6, s * 0.9, 0, s * 0.9);
                d.curveTo(-s * 0.6, s * 0.9, -s * 0.9, s * 0.1, 0, -s);
                g.setColor(new Color(0x8FD3FF));
                g.fill(d);
            }
        }
        g.dispose();
    }

    private void drawBubble(Graphics2D g, double t, int w, double tailX) {
        if (t > bubbleEnd || bubbleText.isEmpty()) return;
        double inP = Math.min(1, (t - bubbleStart) / 0.18), outP = Math.min(1, (bubbleEnd - t) / 0.3);
        double alpha = Math.min(inP, outP), pop = 0.85 + 0.15 * (1 - Math.pow(1 - inP, 3));
        Font f = getFont().deriveFont(Font.PLAIN, 12.5f);
        FontMetrics fm = g.getFontMetrics(f);
        int maxW = w - 36;
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : bubbleText.split(" ")) {
            if (fm.stringWidth(cur + word) > maxW && cur.length() > 0) { lines.add(cur.toString().trim()); cur.setLength(0); }
            cur.append(word).append(' ');
        }
        lines.add(cur.toString().trim());
        if (lines.size() > 5) { lines = new ArrayList<>(lines.subList(0, 5)); lines.set(4, lines.get(4) + "..."); }
        int lh = fm.getHeight(), bw = 0;
        for (String l : lines) bw = Math.max(bw, fm.stringWidth(l));
        bw += 22;
        int bh = lines.size() * lh + 16, bx = (w - bw) / 2, by = Math.max(4, 100 - bh);
        Graphics2D gb = (Graphics2D) g.create();
        gb.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        gb.translate(w / 2.0, by + bh); gb.scale(pop, pop); gb.translate(-w / 2.0, -(by + bh));
        Shape box = new RoundRectangle2D.Double(bx, by, bw, bh, 8, 8);
        Path2D tail = new Path2D.Double();
        double tx = Math.max(bx + 18, Math.min(bx + bw - 18, tailX));
        tail.moveTo(tx - 8, by + bh - 1); tail.lineTo(tx, by + bh + 12); tail.lineTo(tx + 8, by + bh - 1); tail.closePath();
        Color fill = bubbleOops ? new Color(0x4A2429) : new Color(0x2A475E), edge = bubbleOops ? new Color(0xD95353) : new Color(0x66C0F4);
        gb.setColor(new Color(0, 0, 0, 80));
        gb.fill(new RoundRectangle2D.Double(bx + 1, by + 3, bw, bh, 8, 8));
        gb.setColor(fill); gb.fill(box); gb.fill(tail);
        gb.setColor(edge); gb.setStroke(new BasicStroke(1.6f)); gb.draw(box);
        gb.setColor(fill); gb.setStroke(new BasicStroke(2.4f)); gb.draw(new Line2D.Double(tx - 7, by + bh, tx + 7, by + bh));
        gb.setColor(edge); gb.setStroke(new BasicStroke(1.6f));
        gb.draw(new Line2D.Double(tx - 8, by + bh, tx, by + bh + 12)); gb.draw(new Line2D.Double(tx + 8, by + bh, tx, by + bh + 12));
        gb.setFont(f);
        gb.setColor(bubbleOops ? new Color(0xFFD6D6) : new Color(0xE5F2FC));
        int y = by + 8 + fm.getAscent();
        for (String l : lines) { gb.drawString(l, bx + (bw - fm.stringWidth(l)) / 2, y); y += lh; }
        gb.dispose();
    }
}
