package edu.ccrm.gui.theme;

import edu.ccrm.gui.components.ModernComboBoxUI;
import edu.ccrm.gui.components.ModernScrollBarUI;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Graphics2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Central design tokens for the CCRM desktop UI.
 *
 * <p>Palette: powder blue (structure / navigation), soft lavender white (canvas),
 * warm sunset peach (primary actions and highlights), deep navy ink for text.</p>
 */
public final class Theme {

    private Theme() {
    }

    // ---- Brand palette -------------------------------------------------------
    public static final Color POWDER_BLUE = new Color(0xB0E0E6);
    public static final Color POWDER_BLUE_LIGHT = new Color(0xDCF1F4);
    public static final Color POWDER_BLUE_SOFT = new Color(0xEDF8FA);
    public static final Color POWDER_BLUE_DEEP = new Color(0x4E8A9C);

    public static final Color LAVENDER_WHITE = new Color(0xF7F5FD);
    public static final Color LAVENDER = new Color(0xE9E4F7);
    public static final Color LAVENDER_DEEP = new Color(0x8C7FC0);

    public static final Color PEACH = new Color(0xFFAD85);
    public static final Color PEACH_HOVER = new Color(0xFF9A6B);
    public static final Color PEACH_PRESSED = new Color(0xF2865A);
    public static final Color PEACH_LIGHT = new Color(0xFFE6D9);
    public static final Color PEACH_DEEP = new Color(0xC2562B);

    // ---- Neutrals ------------------------------------------------------------
    public static final Color SURFACE = Color.WHITE;
    public static final Color INK = new Color(0x2B3552);
    public static final Color INK_MUTED = new Color(0x67708A);
    public static final Color INK_FAINT = new Color(0x9AA1B5);
    public static final Color DIVIDER = new Color(0xECE8F6);

    // ---- Semantic --------------------------------------------------------------
    public static final Color SUCCESS = new Color(0x2E8B6A);
    public static final Color SUCCESS_LIGHT = new Color(0xDDF3EA);
    public static final Color DANGER = new Color(0xC2453F);
    public static final Color DANGER_LIGHT = new Color(0xFBE3E1);
    public static final Color WARNING = new Color(0xA86A12);
    public static final Color WARNING_LIGHT = new Color(0xFFF1D6);

    // ---- Typography ----------------------------------------------------------
    /** System font used only if the bundled Inter files are missing. */
    private static final String FALLBACK_FAMILY = pickFont("Segoe UI", "SF Pro Text", "Helvetica Neue", "Roboto", Font.SANS_SERIF);
    public static final String MONO_FAMILY = pickFont("Cascadia Mono", "JetBrains Mono", "Consolas", "Menlo", Font.MONOSPACED);

    // Inter: SemiBold for emphasis (cleaner than heavy Bold), Bold only for big numbers.
    public static final Font BODY = font(InterFont.Weight.REGULAR, 14f);
    public static final Font BODY_BOLD = font(InterFont.Weight.SEMIBOLD, 14f);
    public static final Font SMALL = font(InterFont.Weight.REGULAR, 12f);
    public static final Font SMALL_BOLD = font(InterFont.Weight.SEMIBOLD, 12f);
    public static final Font H1 = tight(font(InterFont.Weight.BOLD, 24f), -0.02f);
    public static final Font H2 = tight(font(InterFont.Weight.SEMIBOLD, 17f), -0.01f);
    public static final Font H3 = font(InterFont.Weight.SEMIBOLD, 15f);
    public static final Font STAT = tight(font(InterFont.Weight.BOLD, 30f), -0.025f);
    public static final Font MONO = new Font(MONO_FAMILY, Font.PLAIN, 13);

    /** Inter at the given weight and size (falls back to the system UI font if Inter couldn't be loaded). */
    public static Font font(InterFont.Weight weight, float size) {
        Font inter = InterFont.get(weight, size);
        if (inter != null) {
            return inter;
        }
        boolean heavy = weight == InterFont.Weight.SEMIBOLD || weight == InterFont.Weight.BOLD;
        return new Font(FALLBACK_FAMILY, heavy ? Font.BOLD : Font.PLAIN, Math.round(size));
    }

    /** Slightly tightens letter spacing, as recommended for Inter at display sizes. */
    private static Font tight(Font f, float tracking) {
        java.util.Map<java.awt.font.TextAttribute, Object> attrs = new java.util.HashMap<>();
        attrs.put(java.awt.font.TextAttribute.TRACKING, tracking);
        return f.deriveFont(attrs);
    }

    // ---- Geometry --------------------------------------------------------------
    public static final int RADIUS = 16;
    public static final int RADIUS_SMALL = 10;

    private static String pickFont(String... candidates) {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String c : candidates) {
            if (available.contains(c)) {
                return c;
            }
        }
        return candidates[candidates.length - 1];
    }

    /** Turns on anti-aliasing for shapes and text. */
    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    /** Applies the palette and fonts to the standard Swing components (call before creating any UI). */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Metal is always available; keep the default if anything goes wrong.
        }
        FontUIResource body = new FontUIResource(BODY);
        for (String key : new String[]{
                "Label.font", "Button.font", "TextField.font", "PasswordField.font", "TextArea.font",
                "ComboBox.font", "List.font", "Table.font", "TableHeader.font", "ToolTip.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "CheckBox.font", "RadioButton.font",
                "Menu.font", "MenuItem.font", "PopupMenu.font", "TitledBorder.font", "FileChooser.listFont",
                "Spinner.font", "FormattedTextField.font", "EditorPane.font", "TextPane.font"}) {
            UIManager.put(key, body);
        }

        ColorUIResource canvas = new ColorUIResource(LAVENDER_WHITE);
        ColorUIResource ink = new ColorUIResource(INK);
        UIManager.put("Panel.background", canvas);
        UIManager.put("OptionPane.background", canvas);
        UIManager.put("Label.foreground", ink);
        UIManager.put("OptionPane.messageForeground", ink);
        UIManager.put("Viewport.background", new ColorUIResource(SURFACE));
        UIManager.put("ScrollPane.background", new ColorUIResource(SURFACE));

        UIManager.put("TextField.background", new ColorUIResource(SURFACE));
        UIManager.put("TextField.foreground", ink);
        UIManager.put("TextField.caretForeground", ink);
        UIManager.put("TextField.selectionBackground", new ColorUIResource(PEACH_LIGHT));
        UIManager.put("TextField.selectionForeground", ink);
        UIManager.put("TextArea.selectionBackground", new ColorUIResource(PEACH_LIGHT));
        UIManager.put("TextArea.selectionForeground", ink);

        UIManager.put("ComboBox.background", new ColorUIResource(SURFACE));
        UIManager.put("ComboBox.foreground", ink);
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(PEACH_LIGHT));
        UIManager.put("ComboBox.selectionForeground", ink);
        UIManager.put("ComboBox.buttonBackground", new ColorUIResource(SURFACE));
        UIManager.put("ComboBox.buttonDarkShadow", new ColorUIResource(INK_MUTED));
        UIManager.put("ComboBox.buttonShadow", new ColorUIResource(SURFACE));
        UIManager.put("ComboBox.buttonHighlight", new ColorUIResource(SURFACE));

        UIManager.put("List.selectionBackground", new ColorUIResource(PEACH_LIGHT));
        UIManager.put("List.selectionForeground", ink);
        UIManager.put("Table.selectionBackground", new ColorUIResource(PEACH_LIGHT));
        UIManager.put("Table.selectionForeground", ink);
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder());

        UIManager.put("ToolTip.background", new ColorUIResource(INK));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));

        UIManager.put("ScrollBarUI", ModernScrollBarUI.class.getName());
        UIManager.put("ComboBoxUI", ModernComboBoxUI.class.getName());
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumb", new ColorUIResource(LAVENDER));
        UIManager.put("ScrollBar.track", new ColorUIResource(SURFACE));

        UIManager.put("Button.select", new ColorUIResource(PEACH_LIGHT));
        UIManager.put("Button.focus", new ColorUIResource(PEACH));
        UIManager.put("CheckBox.background", canvas);
        UIManager.put("SplitPane.background", canvas);
        UIManager.put("PopupMenu.background", new ColorUIResource(SURFACE));
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(LAVENDER));
    }
}
