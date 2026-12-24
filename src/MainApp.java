import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.font.TextAttribute;
import java.awt.geom.*;
import java.awt.print.PrinterException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** London Musical Ticket Machine: dark store-style, interactive and animated main window with Phoebe as guide. */
public class MainApp extends JFrame {
    static { SteamTheme.install(); }

    private static final Color BG = SteamTheme.BG, PANEL = SteamTheme.PANEL, PANEL_LIGHT = SteamTheme.PANEL_LIGHT,
            BLUE_DARK = SteamTheme.BLUE_DARK, BLUE_MID = SteamTheme.BLUE_MID, ACCENT = SteamTheme.ACCENT,
            TEXT = SteamTheme.TEXT, DIM = SteamTheme.DIM, WHITE = SteamTheme.WHITE, LINE = SteamTheme.LINE,
            GOOD = new Color(0x75B022), BAD = SteamTheme.RED;

    private final DataStore store;
    private final DefaultListModel<Musical> listModel = new DefaultListModel<>();
    private final JList<Musical> musicalList = new JList<>(listModel);
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> genreBox = new JComboBox<>();
    private final PosterPanel poster = new PosterPanel();
    private final PhoebePanel phoebe = new PhoebePanel();
    private final ConfettiPane confetti = new ConfettiPane();
    private final SeatMap seatMap = new SeatMap();
    private final JLabel titleLabel = new JLabel(" "), venueLabel = new JLabel(" "), pricesLabel = new JLabel(" ");
    private final JPanel tagsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JComboBox<Show> showBox = new JComboBox<>();
    private final JTextField seatField = new JTextField(4);
    private final Segmented typeSeg = new Segmented();
    private int bestQty = 2;
    private final JLabel qtyLabel = new JLabel("2");
    private javax.swing.Timer cartPulse;
    private final JLabel seatHint = new JLabel("drag to select  |  double-click to add  |  click green to remove");
    private final SteamButton bestBtn = new SteamButton("Best seats", SteamButton.Kind.SECONDARY);
    private final SteamButton addBtn = new SteamButton("Add to basket", SteamButton.Kind.PRIMARY);
    private final JLabel priceLabel = new JLabel(" ");
    private final DefaultTableModel basketModel = new DefaultTableModel(new String[]{"Seat", "Type", "Price"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable basketTable = new JTable(basketModel);
    private final JLabel basketTitle = new JLabel("Your basket is empty");
    private final JLabel totalLabel = new JLabel("Total: \u00a30.00");
    private final JLabel cartLabel = new JLabel("CART (0)  \u00a30.00");
    private final JTextField nameField = new JTextField(16), emailField = new JTextField(16);
    private final SteamButton bookButton = new SteamButton("Book Ticket", SteamButton.Kind.SECONDARY);
    private final SteamButton storeNav = new SteamButton("STORE", SteamButton.Kind.FLAT);

    private final List<BasketItem> basket = new ArrayList<>();
    private Show basketShow;
    private int hoverRow = -1;
    private boolean updating, shaking;
    private double totalShown, totalTarget;
    private final javax.swing.Timer totalTimer = new javax.swing.Timer(16, e -> animateTotal());

    public MainApp(DataStore store) {
        super("London Musical Ticket Machine");
        this.store = store;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setGlassPane(confetti);
        confetti.setVisible(true);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        root.add(buildHeader(), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(12, 12));
        body.setBorder(new EmptyBorder(12, 12, 12, 12));
        body.setOpaque(false);
        body.add(buildLeft(), BorderLayout.WEST);
        body.add(buildCentre(), BorderLayout.CENTER);
        body.add(buildRight(), BorderLayout.EAST);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        wireLiveFeedback();
        filter();
        updatePriceLabel();
        updateCartLabel();
        pack();
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1280, scr.width - 40), Math.min(780, scr.height - 80));
        setMinimumSize(new Dimension(1000, 660));
        installShortcuts();
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { applyLayoutMode(); }
        });
        setLocationRelativeTo(null);
        Toolkit.getDefaultToolkit().addAWTEventListener(ev -> phoebe.poke(),
                AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);
        javax.swing.Timer hello = new javax.swing.Timer(1500, e -> { Sfx.hello(); phoebe.emote(PhoebePanel.Emote.NOTE); phoebe.say("Welcome to the West End! Pick a musical on the left.", 5500); });
        hello.setRepeats(false);
        hello.start();
    }

    // ================= building blocks =================
    private static JLabel label(String text, Color c, float size, int style) {
        JLabel l = new JLabel(text);
        l.setForeground(c);
        l.setFont(SteamTheme.font(style, size));
        return l;
    }

    private static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(new LineBorder(LINE, 1));
        sp.getViewport().setBackground(PANEL);
        sp.setBackground(PANEL);
        return sp;
    }

    /** Dark box with a header band, like a store page section. */
    private static JPanel section(String title, String hint, JComponent body) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PANEL);
        p.setBorder(new LineBorder(LINE, 1));
        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(BLUE_DARK);
        head.setBorder(new EmptyBorder(6, 10, 6, 10));
        head.add(label(title, ACCENT, 12f, Font.BOLD), BorderLayout.WEST);
        if (hint != null) head.add(label(hint, DIM, 11f, Font.PLAIN), BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private static class Chip extends JLabel {
        Chip(String t) {
            super(t);
            setForeground(ACCENT);
            setFont(SteamTheme.font(Font.BOLD, 11f));
            setBorder(new EmptyBorder(3, 9, 3, 9));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(102, 192, 244, 45));
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 4, 4));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    private static class Brand extends JComponent {
        Brand() { setPreferredSize(new Dimension(300, 46)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Graphics2D t = (Graphics2D) g.create(); // little ticket icon
            t.translate(26, 23);
            t.rotate(Math.toRadians(-12));
            t.setPaint(new GradientPaint(-14, -10, ACCENT, 14, 10, BLUE_MID));
            t.fill(new RoundRectangle2D.Double(-16, -10, 32, 20, 5, 5));
            t.setColor(SteamTheme.HEADER);
            t.fill(new Ellipse2D.Double(-20, -3, 6, 6));
            t.fill(new Ellipse2D.Double(14, -3, 6, 6));
            t.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            t.drawLine(-6, -3, 6, -3);
            t.drawLine(-6, 3, 3, 3);
            t.dispose();
            Font f = SteamTheme.font(Font.BOLD, 17f).deriveFont(Map.of(TextAttribute.TRACKING, 0.1f));
            g.setFont(f);
            g.setColor(Color.WHITE);
            g.drawString("LONDON MUSICALS", 52, 29);
            g.dispose();
        }
    }

    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setPaint(new GradientPaint(0, 0, new Color(0x1f2430), 0, getHeight(), SteamTheme.HEADER));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(LINE);
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
                g.dispose();
            }
        };
        h.setPreferredSize(new Dimension(0, 48));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        left.setOpaque(false);
        left.add(new Brand());
        storeNav.setActive(true);
        storeNav.addActionListener(e -> { searchField.requestFocusInWindow(); phoebe.say("Search the store or pick a musical from the list.", 3200); });
        SteamButton schedule = new SteamButton("SCHEDULE", SteamButton.Kind.FLAT);
        schedule.addActionListener(e -> showSchedule());
        left.add(storeNav);
        left.add(schedule);
        h.add(left, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 12));
        right.setOpaque(false);
        cartLabel.setForeground(SteamTheme.LIME);
        cartLabel.setFont(SteamTheme.font(Font.BOLD, 12.5f));
        SteamButton sound = new SteamButton("Sound: ON", SteamButton.Kind.FLAT);
        sound.setPreferredSize(new Dimension(100, 26));
        sound.addActionListener(e -> { Sfx.enabled = !Sfx.enabled; sound.setText(Sfx.enabled ? "Sound: ON" : "Sound: OFF"); });
        right.add(sound);
        right.add(cartLabel);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private JPanel buildLeft() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(236, 0));

        JPanel top = new JPanel(new GridLayout(0, 1, 0, 4));
        top.setOpaque(false);
        top.add(label("SEARCH THE STORE", DIM, 11f, Font.BOLD));
        top.add(searchField);
        genreBox.addItem("All genres");
        store.getMusicals().stream().map(Musical::getGenre).distinct().sorted().forEach(genreBox::addItem);
        top.add(genreBox);
        p.add(top, BorderLayout.NORTH);

        musicalList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        musicalList.setFixedCellHeight(46);
        musicalList.setCellRenderer(new MusicalCell());
        musicalList.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent e) {
                int i = musicalList.locationToIndex(e.getPoint());
                if (i >= 0 && !musicalList.getCellBounds(i, i).contains(e.getPoint())) i = -1;
                if (i != hoverRow) { hoverRow = i; musicalList.repaint(); }
            }
        });
        musicalList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseExited(java.awt.event.MouseEvent e) { hoverRow = -1; musicalList.repaint(); }
        });
        p.add(scroll(musicalList), BorderLayout.CENTER);
        p.add(phoebe, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(simpleListener(this::filter));
        genreBox.addActionListener(e -> filter());
        musicalList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) onMusicalSelected(); });
        return p;
    }

    /** Library-style list row: coloured thumbnail, title, venue, accent bar when selected. */
    private class MusicalCell extends JPanel implements ListCellRenderer<Musical> {
        private Musical m;
        private boolean sel, hov;
        @Override public Component getListCellRendererComponent(JList<? extends Musical> l, Musical v, int i, boolean s, boolean f) {
            m = v; sel = s; hov = i == hoverRow;
            return this;
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            if (sel) g.setPaint(new GradientPaint(0, 0, BLUE_MID, w, 0, BLUE_DARK));
            else g.setColor(hov ? new Color(0x22384C) : PANEL);
            g.fillRect(0, 0, w, h);
            if (sel) { g.setColor(ACCENT); g.fillRect(0, 0, 3, h); }
            if (m == null) { g.dispose(); return; }
            float hue = (Math.abs(m.getTitle().hashCode()) % 360) / 360f;
            g.setPaint(new GradientPaint(0, 8, Color.getHSBColor(hue, 0.8f, 0.45f), 0, 38, Color.getHSBColor(hue, 0.5f, 0.95f)));
            g.fill(new RoundRectangle2D.Double(10, 8, 30, 30, 4, 4));
            g.setColor(Color.WHITE);
            g.setFont(SteamTheme.font(Font.BOLD, 14f));
            String ini = m.getTitle().substring(0, 1);
            g.drawString(ini, 25 - g.getFontMetrics().stringWidth(ini) / 2, 29);
            g.setFont(SteamTheme.font(Font.BOLD, 13f));
            g.setColor(sel || hov ? Color.WHITE : TEXT);
            g.drawString(clip(g, m.getTitle(), w - 56), 50, 21);
            g.setFont(SteamTheme.font(Font.PLAIN, 11f));
            g.setColor(sel ? new Color(0xB8D4E8) : DIM);
            g.drawString(clip(g, m.getVenue(), w - 56), 50, 36);
            g.dispose();
        }
        private String clip(Graphics2D g, String s, int max) {
            FontMetrics fm = g.getFontMetrics();
            if (fm.stringWidth(s) <= max) return s;
            while (s.length() > 1 && fm.stringWidth(s + "...") > max) s = s.substring(0, s.length() - 1);
            return s + "...";
        }
    }

    private JPanel buildCentre() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);

        // store page header: poster + details
        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setOpaque(false);
        top.add(poster, BorderLayout.WEST);
        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(SteamTheme.font(Font.PLAIN, 24f));
        venueLabel.setForeground(DIM);
        tagsPanel.setOpaque(false);
        pricesLabel.setForeground(TEXT);
        showBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        showBox.addActionListener(e -> { if (!updating) onShowChanged(); });

        JPanel buyBox = new JPanel();
        buyBox.setLayout(new BoxLayout(buyBox, BoxLayout.Y_AXIS));
        buyBox.setBackground(new Color(0, 0, 0, 0));
        buyBox.setOpaque(false);
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        legend.setOpaque(false);
        legend.add(swatch(new Color(0x2A475E), new Color(0x3D6C8D), "Available"));
        legend.add(swatch(new Color(0x66C0F4), new Color(0xA8DCF8), "Selected"));
        legend.add(swatch(new Color(0x75B022), new Color(0xA4D007), "In basket"));
        legend.add(swatch(new Color(0x5E2A31), new Color(0xD95353), "Booked"));

        for (Component c : new Component[]{titleLabel, venueLabel, Box.createVerticalStrut(8), tagsPanel, Box.createVerticalStrut(10),
                label("CHOOSE A SHOW", DIM, 11f, Font.BOLD), Box.createVerticalStrut(4), showBox, Box.createVerticalStrut(10), pricesLabel,
                Box.createVerticalStrut(6), legend}) {
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            details.add(c);
        }
        top.add(details, BorderLayout.CENTER);
        p.add(top, BorderLayout.NORTH);

        seatMap.setListener(this::seatClicked);
        seatMap.setDragListener(this::seatsDragged);
        seatMap.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent e) { phoebe.watch(); }
            @Override public void mouseDragged(java.awt.event.MouseEvent e) { phoebe.watch(); }
        });
        JPanel seatSection = section("SELECT YOUR SEATS", null, seatMap);
        seatHint.setForeground(DIM);
        seatHint.setFont(SteamTheme.font(Font.PLAIN, 11f));
        ((JPanel) seatSection.getComponent(0)).add(seatHint, BorderLayout.EAST);
        p.add(seatSection, BorderLayout.CENTER);

        // purchase bar
        JPanel buy = new JPanel(new GridBagLayout());
        buy.setBackground(PANEL_LIGHT);
        buy.setBorder(new CompoundBorder(new LineBorder(LINE, 1), new EmptyBorder(8, 10, 8, 10)));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 4, 3, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.gridy = 0;
        gc.gridx = 0; buy.add(label("Seat", DIM, 12f, Font.BOLD), gc);
        gc.gridx = 1; buy.add(seatField, gc);
        gc.gridx = 2; buy.add(label("Ticket", DIM, 12f, Font.BOLD), gc);
        typeSeg.setMinimumSize(new Dimension(190, 30));
        gc.gridx = 3; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; buy.add(typeSeg, gc);

        priceLabel.setForeground(SteamTheme.LIME);
        priceLabel.setFont(SteamTheme.font(Font.BOLD, 14f));
        SteamButton minus = new SteamButton("-", SteamButton.Kind.SECONDARY), plus = new SteamButton("+", SteamButton.Kind.SECONDARY);
        minus.setPreferredSize(new Dimension(28, 30));
        plus.setPreferredSize(new Dimension(28, 30));
        qtyLabel.setForeground(Color.WHITE);
        qtyLabel.setFont(SteamTheme.font(Font.BOLD, 14f));
        minus.addActionListener(e -> { bestQty = Math.max(1, bestQty - 1); qtyLabel.setText("" + bestQty); });
        plus.addActionListener(e -> { bestQty = Math.min(8, bestQty + 1); qtyLabel.setText("" + bestQty); });
        bestBtn.addActionListener(e -> bestSeats());
        JPanel left2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left2.setOpaque(false);
        left2.add(priceLabel);
        left2.add(minus);
        left2.add(qtyLabel);
        left2.add(plus);
        left2.add(bestBtn);
        addBtn.addActionListener(e -> addToBasket());
        JPanel row2 = new JPanel(new BorderLayout(8, 0));
        row2.setOpaque(false);
        row2.add(left2, BorderLayout.WEST);
        row2.add(addBtn, BorderLayout.EAST);
        gc.gridy = 1; gc.gridx = 0; gc.gridwidth = 4; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        buy.add(row2, gc);
        p.add(buy, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildRight() {
        JPanel inner = new JPanel(new BorderLayout(0, 8));
        inner.setBackground(PANEL);
        inner.setBorder(new EmptyBorder(8, 8, 8, 8));
        basketTitle.setForeground(DIM);
        inner.add(basketTitle, BorderLayout.NORTH);
        styleTable(basketTable);
        inner.add(scroll(basketTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(0, 1, 0, 4));
        bottom.setOpaque(false);
        totalLabel.setForeground(Color.WHITE);
        totalLabel.setFont(SteamTheme.font(Font.BOLD, 16f));
        bottom.add(totalLabel);
        JPanel rm = new JPanel(new GridLayout(1, 2, 6, 0));
        rm.setOpaque(false);
        SteamButton remove = new SteamButton("Remove selected", SteamButton.Kind.SECONDARY);
        SteamButton clear = new SteamButton("Clear basket", SteamButton.Kind.SECONDARY);
        remove.addActionListener(e -> removeSelected());
        clear.addActionListener(e -> clearBasket());
        rm.add(remove);
        rm.add(clear);
        bottom.add(rm);
        bottom.add(label("CUSTOMER NAME", DIM, 11f, Font.BOLD));
        bottom.add(nameField);
        bottom.add(label("EMAIL ADDRESS", DIM, 11f, Font.BOLD));
        bottom.add(emailField);
        bookButton.addActionListener(e -> confirm());
        SteamButton exit = new SteamButton("Exit", SteamButton.Kind.SECONDARY);
        exit.addActionListener(e -> dispose());
        bottom.add(bookButton);
        bottom.add(exit);
        inner.add(bottom, BorderLayout.SOUTH);
        JPanel p = section("YOUR SHOPPING CART", null, inner);
        p.setPreferredSize(new Dimension(300, 0));
        return p;
    }

    private JPanel swatch(Color fill, Color edge, String text) {
        JPanel s = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        s.setOpaque(false);
        JLabel box = new JLabel("   ");
        box.setOpaque(true);
        box.setBackground(fill);
        box.setBorder(new LineBorder(edge, 1));
        s.add(box);
        s.add(label(text, DIM, 11f, Font.PLAIN));
        return s;
    }

    private static void styleTable(JTable t) {
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setRowHeight(28);
        t.setFillsViewportHeight(true);
        t.setFont(SteamTheme.font(Font.PLAIN, 12.5f));
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tb, v, sel, false, row, col);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                setBackground(sel ? BLUE_MID : row % 2 == 0 ? PANEL : new Color(0x1A2A3A));
                setForeground(sel ? Color.WHITE : TEXT);
                return this;
            }
        };
        t.setDefaultRenderer(Object.class, r);
        JTableHeader hd = t.getTableHeader();
        hd.setReorderingAllowed(false);
        hd.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int row, int col) {
                super.getTableCellRendererComponent(tb, v, false, false, row, col);
                setBackground(BLUE_DARK);
                setForeground(ACCENT);
                setFont(SteamTheme.font(Font.BOLD, 11.5f));
                setBorder(new EmptyBorder(5, 8, 5, 8));
                return this;
            }
        });
    }

    private static DocumentListener simpleListener(Runnable r) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    // ================= reactive helpers =================
    private void wireLiveFeedback() {
        Runnable live = () -> { refreshFieldBorders(); syncSeatSelection(); updateReady(); };
        seatField.getDocument().addDocumentListener(simpleListener(live));
        nameField.getDocument().addDocumentListener(simpleListener(live));
        emailField.getDocument().addDocumentListener(simpleListener(live));
        typeSeg.addChangeListener(() -> {
            updatePriceLabel();
            TicketType t = typeSeg.getSelected();
            if (t == TicketType.SENIOR) phoebe.say("Senior tickets are 20% off the adult price.", 3000);
            else if (t == TicketType.STUDENT) phoebe.say("Student tickets are 30% off the adult price.", 3000);
        });
    }

    private void setState(JTextField f, int state) {
        f.setBorder(state == 0 ? SteamTheme.fieldBorder() : new CompoundBorder(
                new LineBorder(state == 1 ? GOOD : BAD, 2), new EmptyBorder(1, 5, 1, 5)));
    }

    private void refreshFieldBorders() {
        Show s = (Show) showBox.getSelectedItem();
        String seat = seatField.getText().trim().toUpperCase();
        int ss;
        if (seat.isEmpty()) ss = 0;
        else if (Validator.isValidSeat(seat)) ss = (s != null && s.isBooked(seat)) ? 2 : 1;
        else ss = (seat.length() >= 2 || "ABCDE".indexOf(seat.charAt(0)) < 0) ? 2 : 0;
        setState(seatField, ss);
        String n = nameField.getText().trim(), em = emailField.getText().trim();
        setState(nameField, n.isEmpty() ? 0 : Validator.isValidName(n) ? 1 : n.length() >= 2 ? 2 : 0);
        setState(emailField, em.isEmpty() ? 0 : Validator.isValidEmail(em) ? 1 : em.length() >= 6 ? 2 : 0);
    }

    private void syncSeatSelection() {
        Show s = (Show) showBox.getSelectedItem();
        String seat = seatField.getText().trim().toUpperCase();
        seatMap.setSelected(s != null && Validator.isValidSeat(seat) && !s.isBooked(seat) ? seat : null);
    }

    private void updateReady() {
        boolean ready = !basket.isEmpty() && Validator.isValidName(nameField.getText().trim())
                && Validator.isValidEmail(emailField.getText().trim());
        bookButton.setKind(ready ? SteamButton.Kind.PRIMARY : SteamButton.Kind.SECONDARY);
        bookButton.setText(ready ? "Book Ticket  \u2713" : "Book Ticket");
    }

    private void updatePriceLabel() {
        Musical m = musicalList.getSelectedValue();
        TicketType t = typeSeg.getSelected();
        priceLabel.setText(m == null ? " " : String.format("\u00a3%.2f", t.price(m.getAdultPrice())));
    }

    private void updateCartLabel() {
        cartLabel.setText(String.format("CART (%d)  \u00a3%.2f", basket.size(), totalShown));
    }

    private void animateTotal() {
        totalShown += (totalTarget - totalShown) * 0.22;
        if (Math.abs(totalTarget - totalShown) < 0.005) { totalShown = totalTarget; totalTimer.stop(); }
        totalLabel.setText(String.format("Total: \u00a3%.2f (%d %s)", totalShown, basket.size(), basket.size() == 1 ? "ticket" : "tickets"));
        updateCartLabel();
    }

    private void shakeWindow() {
        if (shaking) return;
        shaking = true;
        Point origin = getLocation();
        int[] k = {0};
        javax.swing.Timer t = new javax.swing.Timer(25, null);
        t.addActionListener(e -> {
            if (k[0] >= 12) { setLocation(origin); shaking = false; t.stop(); return; }
            setLocation(origin.x + (int) (Math.sin(k[0]++ * 1.7) * 9 * (1 - k[0] / 12.0)), origin.y);
        });
        t.start();
    }

    private void flash(JComponent c) {
        if (!(c instanceof JTextField f)) return;
        f.setBorder(new LineBorder(BAD, 3));
        javax.swing.Timer t = new javax.swing.Timer(800, e -> refreshFieldBorders());
        t.setRepeats(false);
        t.start();
    }

    /** Problems are shown by Phoebe (she turns her back and sulks), with a shake and a buzz. */
    private void error(String msg, JComponent field) {
        phoebe.oops(msg);
        Sfx.buzz();
        shakeWindow();
        flash(field);
    }

    // ================= behaviour =================
    private void filter() {
        String q = searchField.getText().trim().toLowerCase();
        String genre = (String) genreBox.getSelectedItem();
        Musical keep = musicalList.getSelectedValue();
        listModel.clear();
        for (Musical m : store.getMusicals())
            if (m.getTitle().toLowerCase().contains(q) && ("All genres".equals(genre) || m.getGenre().equals(genre)))
                listModel.addElement(m);
        if (keep != null && listModel.contains(keep)) musicalList.setSelectedValue(keep, true);
        else onMusicalSelected();
        if (listModel.isEmpty()) { phoebe.emote(PhoebePanel.Emote.QUESTION); phoebe.say("No musicals match that. Try fewer letters or 'All genres'.", 3500); }
    }

    private void onMusicalSelected() {
        Musical m = musicalList.getSelectedValue();
        poster.setMusical(m);
        updating = true;
        showBox.removeAllItems();
        tagsPanel.removeAll();
        if (m == null) {
            titleLabel.setText(" ");
            venueLabel.setText(" ");
            pricesLabel.setText(" ");
        } else {
            titleLabel.setText(m.getTitle());
            venueLabel.setText(m.getVenue() + ", London");
            tagsPanel.add(new Chip(m.getGenre()));
            tagsPanel.add(new Chip(m.getDuration() + " min"));
            tagsPanel.add(new Chip(m.getTimes().size() + " shows a day"));
            pricesLabel.setText(String.format("<html>Adult <b>\u00a3%.2f</b> &nbsp;|&nbsp; Senior <b>\u00a3%.2f</b> &nbsp;|&nbsp; Student <b>\u00a3%.2f</b></html>",
                    m.getAdultPrice(), TicketType.SENIOR.price(m.getAdultPrice()), TicketType.STUDENT.price(m.getAdultPrice())));
            for (Show s : store.getShows(m)) showBox.addItem(s);
        }
        tagsPanel.revalidate();
        tagsPanel.repaint();
        updating = false;
        updatePriceLabel();
        refreshSeats();
        if (m != null) {
            Sfx.blip();
            phoebe.hop();
            phoebe.say(m.getTitle() + "? Lovely choice! Now pick a show time and a seat.", 4200);
        }
    }

    private void onShowChanged() {
        refreshSeats();
        Show s = (Show) showBox.getSelectedItem();
        if (s != null) phoebe.say(s.seatsLeft() + " seats left for that show.", 2600);
    }

    private void refreshSeats() {
        Show s = (Show) showBox.getSelectedItem();
        seatMap.setShow(s);
        seatMap.setHeld(s != null && s == basketShow
                ? basket.stream().map(BasketItem::seat).collect(Collectors.toList()) : List.of());
        syncSeatSelection();
        refreshFieldBorders();
    }

    private void seatClicked(String code, int clicks) {
        Show s = (Show) showBox.getSelectedItem();
        if (s == null) { error("Pick a musical and a show time first.", null); return; }
        if (s.isBooked(code)) {
            seatMap.shake(code);
            error("Seat " + code + " is already booked. Please choose another.", null);
            return;
        }
        if (s == basketShow) { // clicking a green (in-basket) seat takes it out of the basket
            for (int i = 0; i < basket.size(); i++)
                if (basket.get(i).seat().equals(code)) {
                    basket.remove(i);
                    if (basket.isEmpty()) basketShow = null;
                    refreshBasket();
                    refreshSeats();
                    Sfx.blip();
                    phoebe.say("Seat " + code + " removed from your basket.", 2600);
                    return;
                }
        }
        seatField.setText(code);
        seatMap.pop(code);
        Sfx.blip();
        double a = s.getMusical().getAdultPrice();
        phoebe.hop();
        phoebe.say(String.format("%s: Adult \u00a3%.2f, Senior \u00a3%.2f, Student \u00a3%.2f", code, a,
                TicketType.SENIOR.price(a), TicketType.STUDENT.price(a)), 3600);
        if (clicks >= 2) addToBasket();
    }

    private void addToBasket() {
        Show s = (Show) showBox.getSelectedItem();
        if (s == null) { error("Please select a musical and a show time first.", null); return; }
        String seat = seatField.getText().trim().toUpperCase();
        if (!Validator.isValidSeat(seat)) {
            error("Invalid seat \"" + seatField.getText().trim() + "\". Use a row letter A-E and a number 1-10, e.g. B7.", seatField);
            return;
        }
        if (!basket.isEmpty() && basketShow != s) {
            error("Your basket holds tickets for another show. Book them or clear the basket first.", null);
            return;
        }
        if (s.isBooked(seat)) { error("Seat " + seat + " is already booked for this show.", seatField); return; }
        if (basket.stream().anyMatch(i -> i.seat().equals(seat))) { error("Seat " + seat + " is already in your basket.", seatField); return; }
        TicketType t = typeSeg.getSelected();
        BasketItem item = new BasketItem(seat, t, t.price(s.getMusical().getAdultPrice()));
        basket.add(item);
        basketShow = s;
        seatField.setText("");
        refreshBasket();
        refreshSeats();
        seatMap.pop(seat);
        flySeat(seat, 0);
        basketTable.setRowSelectionInterval(basket.size() - 1, basket.size() - 1);
        Sfx.chime();
        phoebe.hop();
        phoebe.emote(PhoebePanel.Emote.NOTE);
        double total = basket.stream().mapToDouble(BasketItem::price).sum();
        if (basket.size() == 4) phoebe.cheer("Four tickets! A proper night out.");
        else if (basket.size() == 1) phoebe.say(String.format("Added %s (%s) for \u00a3%.2f. Add more or fill in your details!", seat, t, item.price()), 4000);
        else phoebe.say(String.format("Added %s. %d tickets so far, \u00a3%.2f.", seat, basket.size(), total), 3500);
    }

    // ================= multi-seat actions and effects =================
    /** Adds several seats at once (drag-select or Best seats). */
    private int addMany(List<String> seats, String what) {
        Show s = (Show) showBox.getSelectedItem();
        if (s == null) { error("Pick a musical and a show time first.", null); return 0; }
        if (!basket.isEmpty() && basketShow != s) {
            error("Your basket holds tickets for another show. Book them or clear the basket first.", null);
            return 0;
        }
        TicketType t = typeSeg.getSelected();
        List<String> added = new ArrayList<>();
        for (String seat : seats) {
            if (!Validator.isValidSeat(seat) || s.isBooked(seat) || basket.stream().anyMatch(i -> i.seat().equals(seat))) continue;
            basket.add(new BasketItem(seat, t, t.price(s.getMusical().getAdultPrice())));
            basketShow = s;
            added.add(seat);
        }
        if (added.isEmpty()) { error("None of those seats are free to add.", null); return 0; }
        seatField.setText("");
        refreshBasket();
        refreshSeats();
        for (int i = 0; i < added.size(); i++) { seatMap.pop(added.get(i)); flySeat(added.get(i), i * 90); }
        basketTable.setRowSelectionInterval(basket.size() - 1, basket.size() - 1);
        Sfx.chime();
        phoebe.hop();
        double total = basket.stream().mapToDouble(BasketItem::price).sum();
        String msg = String.format("%s %d seat%s (%s): %s. Total \u00a3%.2f.", what, added.size(), added.size() == 1 ? "" : "s", t,
                String.join(", ", added), total);
        if (added.size() >= 4) phoebe.cheer(msg + " A proper night out!"); else phoebe.say(msg, 4500);
        return added.size();
    }

    private void seatsDragged(List<String> seats) { addMany(seats, "Added"); }

    /** Finds the best block of seats together (middle rows, centred) and adds them. */
    private void bestSeats() {
        Show s = (Show) showBox.getSelectedItem();
        if (s == null) { error("Pick a musical and a show time first.", null); return; }
        int cols = DataStore.SEATS_PER_ROW;
        List<String> bestRun = null;
        double bestScore = Double.MAX_VALUE;
        for (int r = 0; r < DataStore.ROWS.length(); r++)
            for (int c = 0; c + bestQty <= cols; c++) {
                List<String> run = new ArrayList<>();
                boolean ok = true;
                for (int k = 0; k < bestQty && ok; k++) {
                    String code = "" + DataStore.ROWS.charAt(r) + (c + k + 1);
                    if (s.isBooked(code) || basket.stream().anyMatch(i -> i.seat().equals(code))) ok = false; else run.add(code);
                }
                if (!ok) continue;
                double score = Math.abs(r - 1.5) * 3 + Math.abs(c + (bestQty - 1) / 2.0 - (cols - 1) / 2.0);
                if (score < bestScore) { bestScore = score; bestRun = run; }
            }
        if (bestRun == null) { error("No block of " + bestQty + " seats together is free. Try fewer seats.", null); return; }
        addMany(bestRun, "Best");
    }

    private void flySeat(String seat, int delayMs) {
        javax.swing.Timer t = new javax.swing.Timer(delayMs, e -> {
            if (!seatMap.isShowing() || !cartLabel.isShowing()) { pulseCart(); return; }
            Point from = SwingUtilities.convertPoint(seatMap, seatMap.seatCentre(seat), confetti);
            Point to = SwingUtilities.convertPoint(cartLabel, cartLabel.getWidth() / 2, cartLabel.getHeight() / 2, confetti);
            confetti.fly(from, to, this::pulseCart);
        });
        t.setRepeats(false);
        t.start();
    }

    private static Color lerp(Color a, Color b, double u) {
        u = Math.max(0, Math.min(1, u));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * u), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * u),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * u));
    }

    private void pulseCart() {
        if (cartPulse != null) cartPulse.stop();
        int[] k = {0};
        cartPulse = new javax.swing.Timer(20, e -> {
            double u = k[0]++ / 20.0;
            cartLabel.setForeground(lerp(Color.WHITE, SteamTheme.LIME, u));
            cartLabel.setFont(SteamTheme.font(Font.BOLD, (float) (12.5 + 3.5 * (1 - u))));
            if (u >= 1) ((javax.swing.Timer) e.getSource()).stop();
        });
        cartPulse.start();
    }

    /** Keyboard: 1/2/3 ticket type, B best seats, Ctrl+F search, Esc clears the text field you are in. */
    private void installShortcuts() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(ev -> {
            if (ev.getID() != KeyEvent.KEY_PRESSED || !isActive()) return false;
            Component f = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            boolean typing = f instanceof javax.swing.text.JTextComponent;
            int k = ev.getKeyCode();
            if (ev.isControlDown() && k == KeyEvent.VK_F) { searchField.requestFocusInWindow(); searchField.selectAll(); return true; }
            if (k == KeyEvent.VK_ESCAPE && typing) { ((javax.swing.text.JTextComponent) f).setText(""); return false; }
            if (!typing && k >= KeyEvent.VK_1 && k <= KeyEvent.VK_3) { typeSeg.setSelectedIndex(k - KeyEvent.VK_1); return true; }
            if (!typing && k == KeyEvent.VK_B) { bestSeats(); return true; }
            return false;
        });
    }

    /** Narrow windows hide the poster so the seat map keeps its room. */
    private void applyLayoutMode() {
        boolean compact = getWidth() < 1160;
        seatHint.setVisible(getWidth() >= 1060);
        bestBtn.setText(compact ? "Best" : "Best seats");
        addBtn.setText(compact ? "Add" : "Add to basket");
        if (poster.isVisible() == compact) { poster.setVisible(!compact); }
        revalidate();
        repaint();
    }

    private void removeSelected() {
        int row = basketTable.getSelectedRow();
        if (row < 0) { error("Select a ticket in the basket to remove.", null); return; }
        String seat = basket.get(row).seat();
        basket.remove(row);
        if (basket.isEmpty()) basketShow = null;
        refreshBasket();
        refreshSeats();
        Sfx.blip();
        phoebe.say("Removed " + seat + ".", 2200);
    }

    private void clearBasket() {
        boolean had = !basket.isEmpty();
        basket.clear();
        basketShow = null;
        refreshBasket();
        refreshSeats();
        if (had) { Sfx.blip(); phoebe.say("Basket cleared. Fresh start!", 2400); }
    }

    private void refreshBasket() {
        basketModel.setRowCount(0);
        for (BasketItem i : basket) basketModel.addRow(new Object[]{i.seat(), i.type(), String.format("\u00a3%.2f", i.price())});
        totalTarget = basket.stream().mapToDouble(BasketItem::price).sum();
        totalTimer.start();
        basketTitle.setText(basketShow == null ? "Your basket is empty"
                : "<html>" + basketShow.getMusical().getTitle() + "<br>" + basketShow + "</html>");
        updateReady();
    }

    private void confirm() {
        if (basket.isEmpty()) { error("Your basket is empty. Add at least one ticket.", null); return; }
        String name = nameField.getText().trim(), email = emailField.getText().trim();
        if (!Validator.isValidName(name)) {
            error("Please enter a valid name (letters, spaces, hyphens or apostrophes, 2-50 characters).", nameField);
            return;
        }
        if (!Validator.isValidEmail(email)) { error("Please enter a valid email address, e.g. name@example.com.", emailField); return; }
        try {
            Path receipt = store.saveBooking(basketShow, name, email, new ArrayList<>(basket));
            basket.clear();
            basketShow = null;
            nameField.setText("");
            emailField.setText("");
            refreshBasket();
            refreshSeats();
            Sfx.fanfare();
            confetti.celebrate();
            phoebe.cheer("Booked! Enjoy the show, " + name.split(" ")[0] + "!");
            javax.swing.Timer later = new javax.swing.Timer(1600, e -> {
                try { showReceipt(receipt); } catch (IOException ex) { error("Could not open the receipt: " + ex.getMessage(), null); }
            });
            later.setRepeats(false);
            later.start();
        } catch (IOException ex) {
            error("The booking could not be completed: " + ex.getMessage(), null);
            refreshSeats();
        }
    }

    // ================= dialogs =================
    private JDialog dialog(String title, JComponent head, JComponent body, JComponent... buttons) {
        JDialog d = new JDialog(this, title, true);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(14, 14, 12, 14));
        if (head != null) root.add(head, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        south.setOpaque(false);
        for (JComponent b : buttons) south.add(b);
        root.add(south, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.pack();
        d.setLocationRelativeTo(this);
        return d;
    }

    private void showReceipt(Path file) throws IOException {
        JTextArea area = new JTextArea(Files.readString(file, StandardCharsets.UTF_8), 20, 48);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setEditable(false);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel head = new JPanel(new GridLayout(0, 1, 0, 2));
        head.setOpaque(false);
        head.add(label("Thank you for your purchase!", SteamTheme.LIME, 17f, Font.PLAIN));
        head.add(label("Saved to " + file.toAbsolutePath(), DIM, 11f, Font.PLAIN));
        SteamButton print = new SteamButton("Print receipt", SteamButton.Kind.SECONDARY);
        SteamButton close = new SteamButton("Close", SteamButton.Kind.PRIMARY);
        JDialog d = dialog("Your receipt", head, scroll(area), print, close);
        print.addActionListener(e -> {
            try { area.print(); } catch (PrinterException ex) { error("Printing failed: " + ex.getMessage(), null); }
        });
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
        phoebe.twirl();
        phoebe.say("Bring your receipt to the theatre. See you there!", 4000);
    }

    private void showSchedule() {
        Musical m = musicalList.getSelectedValue();
        if (m == null) { error("Select a musical first.", null); return; }
        DefaultTableModel tm = new DefaultTableModel(new String[]{"Date and time", "Seats left"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Show s : store.getShows(m)) tm.addRow(new Object[]{s, s.seatsLeft() + " / " + (DataStore.ROWS.length() * DataStore.SEATS_PER_ROW)});
        JTable table = new JTable(tm);
        styleTable(table);
        JScrollPane sp = scroll(table);
        sp.setPreferredSize(new Dimension(380, 320));
        SteamButton close = new SteamButton("Close", SteamButton.Kind.PRIMARY);
        JDialog d = dialog("Schedule: " + m.getTitle(), label(m.getTitle() + " - schedule", Color.WHITE, 17f, Font.PLAIN), sp, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DataStore ds = new DataStore(Path.of("data/musicals.csv"), Path.of("data/bookings.csv"),
                        Path.of("receipts"), LocalDate.now());
                new MainApp(ds).setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, "Could not load data: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
