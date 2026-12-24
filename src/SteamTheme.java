import javax.swing.*;
import javax.swing.plaf.*;
import java.awt.*;
import java.util.*;
import javax.swing.border.*;

/** Dark blue-grey "game store" colour scheme and Swing defaults. */
public final class SteamTheme {
    private SteamTheme() { }

    public static final Color HEADER = new Color(0x171a21), BG = new Color(0x1b2838), PANEL = new Color(0x16202d),
            PANEL_LIGHT = new Color(0x1f3347), BLUE_DARK = new Color(0x2a475e), BLUE_MID = new Color(0x3d6c8d),
            ACCENT = new Color(0x66c0f4), TEXT = new Color(0xc7d5e0), DIM = new Color(0x8f98a0), WHITE = new Color(0xe5f2fc),
            GREEN = new Color(0x75b022), GREEN_DARK = new Color(0x588a1b), LIME = new Color(0xa4d007),
            RED = new Color(0xd95353), LINE = new Color(0x0e1722);

    private static String family = "SansSerif";

    public static Font font(int style, float size) { return new Font(family, style, 1).deriveFont(style, size); }

    public static Border fieldBorder() {
        return new CompoundBorder(new LineBorder(LINE, 1), new EmptyBorder(3, 6, 3, 6));
    }

    public static void install() {
        Set<String> avail = new HashSet<>(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Motiva Sans", "Segoe UI", "Helvetica Neue", "Arial", "DejaVu Sans"})
            if (avail.contains(f)) { family = f; break; }

        Object[][] colours = {
                {"Panel.background", BG}, {"OptionPane.background", BG}, {"Label.foreground", TEXT}, {"Label.background", BG},
                {"Viewport.background", PANEL}, {"ScrollPane.background", PANEL}, {"SplitPane.background", BG},
                {"TextField.background", PANEL_LIGHT}, {"TextField.foreground", WHITE}, {"TextField.caretForeground", WHITE},
                {"TextField.selectionBackground", BLUE_MID}, {"TextField.selectionForeground", Color.WHITE},
                {"TextArea.background", PANEL}, {"TextArea.foreground", TEXT}, {"TextArea.selectionBackground", BLUE_MID},
                {"List.background", PANEL}, {"List.foreground", TEXT}, {"List.selectionBackground", BLUE_MID}, {"List.selectionForeground", Color.WHITE},
                {"Table.background", PANEL}, {"Table.foreground", TEXT}, {"Table.selectionBackground", BLUE_MID},
                {"Table.selectionForeground", Color.WHITE}, {"Table.gridColor", LINE},
                {"TableHeader.background", BLUE_DARK}, {"TableHeader.foreground", ACCENT},
                {"ComboBox.background", PANEL_LIGHT}, {"ComboBox.foreground", WHITE}, {"ComboBox.selectionBackground", BLUE_MID},
                {"ComboBox.selectionForeground", Color.WHITE}, {"ComboBox.buttonBackground", PANEL_LIGHT},
                {"ToolTip.background", new Color(0xc2cdd8)}, {"ToolTip.foreground", new Color(0x1b2838)},
                {"TitledBorder.titleColor", DIM}, {"OptionPane.messageForeground", TEXT}
        };
        for (Object[] c : colours) UIManager.put((String) c[0], new ColorUIResource((Color) c[1]));
        UIManager.put("TextField.border", new BorderUIResource(fieldBorder()));
        UIManager.put("ToolTip.border", new BorderUIResource(new LineBorder(new Color(0x1b2838), 1)));
        UIManager.put("ScrollBarUI", "SteamScrollBarUI");
        UIManager.put("ComboBoxUI", "SteamComboBoxUI");

        java.util.List<Object> keys = Collections.list(UIManager.getDefaults().keys());
        for (Object k : keys)
            if (k instanceof String s && s.endsWith(".font")) UIManager.put(s, new FontUIResource(font(Font.PLAIN, 12.5f)));
    }
}
