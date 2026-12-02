package edu.ccrm.gui.theme;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Loads the bundled Inter typeface (SIL Open Font License, https://rsms.me/inter/) so the app looks the
 * same on every machine, whether or not Inter is installed.
 *
 * <p>Font files are looked up first on the classpath ({@code /fonts/}, e.g. inside a jar or an IDE's
 * output folder) and then in {@code assets/fonts/} relative to the working directory (the project root).
 * If they can't be found, {@link #isAvailable()} is false and the theme falls back to a system font.</p>
 */
public final class InterFont {

    public enum Weight {
        REGULAR("Inter-Regular.ttf"),
        MEDIUM("Inter-Medium.ttf"),
        SEMIBOLD("Inter-SemiBold.ttf"),
        BOLD("Inter-Bold.ttf");

        final String file;

        Weight(String file) {
            this.file = file;
        }
    }

    private static final Font[] FACES = new Font[Weight.values().length];
    private static final boolean AVAILABLE;

    static {
        boolean all = true;
        for (Weight w : Weight.values()) {
            FACES[w.ordinal()] = load(w.file);
            all &= FACES[w.ordinal()] != null;
        }
        AVAILABLE = all;
        if (!AVAILABLE) {
            System.err.println("Inter font files not found in assets/fonts/; using the system font instead.");
        }
    }

    private InterFont() {
    }

    public static boolean isAvailable() {
        return AVAILABLE;
    }

    /** Returns the requested Inter face at the given size, or null if Inter isn't available. */
    public static Font get(Weight weight, float size) {
        Font base = FACES[weight.ordinal()];
        return base == null ? null : base.deriveFont(size);
    }

    private static Font load(String file) {
        try (InputStream in = InterFont.class.getResourceAsStream("/fonts/" + file)) {
            if (in != null) {
                return register(Font.createFont(Font.TRUETYPE_FONT, in));
            }
        } catch (IOException | FontFormatException e) {
            // fall through to the file system
        }
        Path path = Paths.get("assets", "fonts", file);
        if (Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                return register(Font.createFont(Font.TRUETYPE_FONT, in));
            } catch (IOException | FontFormatException e) {
                System.err.println("Could not load " + path + ": " + e.getMessage());
            }
        }
        return null;
    }

    private static Font register(Font font) {
        GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
        return font;
    }
}
