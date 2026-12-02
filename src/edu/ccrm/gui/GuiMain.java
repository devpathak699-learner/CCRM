package edu.ccrm.gui;

import edu.ccrm.gui.theme.Theme;

import javax.swing.SwingUtilities;

/**
 * Desktop entry point for CCRM.
 *
 * <pre>
 *   javac -encoding UTF-8 -d out -sourcepath src src/edu/ccrm/gui/GuiMain.java
 *   java -cp out edu.ccrm.gui.GuiMain
 * </pre>
 *
 * Run it from the project root so the app finds the {@code data/} and {@code backups/} folders.
 * The console version ({@code edu.ccrm.cli.Main}) is still available and shares the same services.
 */
public final class GuiMain {

    private GuiMain() {
    }

    public static void main(String[] args) {
        // Text rendering hints must be set before the AWT toolkit initialises.
        System.setProperty("awt.useSystemAAFontSettings", "lcd");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            Theme.install();
            AppContext ctx = new AppContext();
            MainFrame frame = new MainFrame(ctx);
            frame.setVisible(true);
            // Load after the window is showing so the "loaded" toast is visible.
            SwingUtilities.invokeLater(frame::loadInitialData);
        });
    }
}
