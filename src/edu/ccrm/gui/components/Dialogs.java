package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.JLabel;
import java.awt.Component;

/** Ready-made confirm / message dialogs in the app style. */
public final class Dialogs {

    private Dialogs() {
    }

    private static JLabel message(String text) {
        return Ui.label("<html><body style='width:340px'>" + Ui.html(text).replace("\n", "<br>") + "</body></html>",
                Theme.BODY, Theme.INK_MUTED);
    }

    /** Asks a yes/no question. {@code danger} styles the confirm button for destructive actions. */
    public static boolean confirm(Component parent, String title, String text, String confirmText, boolean danger) {
        StyledDialog d = new StyledDialog(parent, title, null,
                danger ? Icons.alert(22, Theme.DANGER) : Icons.alert(22, Theme.PEACH_DEEP));
        d.body.add(message(text));
        d.addCloseButton("Cancel", ModernButton.Variant.GHOST, Boolean.FALSE);
        d.addCloseButton(confirmText, danger ? ModernButton.Variant.DANGER : ModernButton.Variant.PRIMARY, Boolean.TRUE);
        if (danger) {
            d.getRootPane().setDefaultButton(null);
        }
        return Boolean.TRUE.equals(d.showAndWait());
    }

    public static void error(Component parent, String title, String text) {
        StyledDialog d = new StyledDialog(parent, title, null, Icons.alert(22, Theme.DANGER));
        d.body.add(message(text));
        d.addCloseButton("OK", ModernButton.Variant.PRIMARY, Boolean.TRUE);
        d.showAndWait();
    }

    /** Three-way choice. Returns 0 for the primary option, 1 for the secondary, -1 for cancel/close. */
    public static int choose(Component parent, String title, String text, String primary, String secondary) {
        StyledDialog d = new StyledDialog(parent, title, null, Icons.save(22, Theme.PEACH_DEEP));
        d.body.add(message(text));
        d.addCloseButton("Cancel", ModernButton.Variant.GHOST, -1);
        d.addCloseButton(secondary, ModernButton.Variant.SECONDARY, 1);
        d.addCloseButton(primary, ModernButton.Variant.PRIMARY, 0);
        Object r = d.showAndWait();
        return r == null ? -1 : (Integer) r;
    }
}
