package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.KeyEvent;

/**
 * Modal dialog shell with the app's look: icon chip + title header, a body area and a button bar.
 * Escape closes it; the first PRIMARY button becomes the Enter-key default.
 */
public class StyledDialog extends JDialog {

    protected final JPanel body;
    private final JPanel buttons;
    private Object result;

    public StyledDialog(Component parent, String title, String subtitle, Icon icon) {
        super(parent == null ? null : javax.swing.SwingUtilities.getWindowAncestor(parent), title,
                ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.SURFACE);

        // Header
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(22, 24, 14, 24));
        if (icon != null) {
            header.add(new IconChip(icon), BorderLayout.WEST);
        }
        header.add(Ui.stack(3,
                Ui.label(title, Theme.H2, Theme.INK),
                Ui.label(subtitle == null ? "" : subtitle, Theme.SMALL, Theme.INK_MUTED)), BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(4, 24, 18, 24));
        root.add(body, BorderLayout.CENTER);

        buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setBackground(Theme.LAVENDER_WHITE);
        buttons.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.DIVIDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 24)));
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Adds a button that closes the dialog with {@code value} as the result. */
    public ModernButton addCloseButton(String text, ModernButton.Variant variant, Object value) {
        return addButton(text, variant, () -> close(value));
    }

    public ModernButton addButton(String text, ModernButton.Variant variant, Runnable action) {
        ModernButton b = new ModernButton(text, variant);
        b.addActionListener(e -> action.run());
        buttons.add(b);
        if (variant == ModernButton.Variant.PRIMARY && getRootPane().getDefaultButton() == null) {
            getRootPane().setDefaultButton(b);
        }
        return b;
    }

    public void close(Object value) {
        this.result = value;
        dispose();
    }

    /** Shows the dialog modally and returns the value passed to {@link #close(Object)} (null if dismissed). */
    public Object showAndWait() {
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return result;
    }

    /** Peach-tinted rounded square holding the dialog icon. */
    static final class IconChip extends JLabel {
        IconChip(Icon icon) {
            super(icon);
            setHorizontalAlignment(CENTER);
            setPreferredSize(new java.awt.Dimension(44, 44));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(Theme.PEACH_LIGHT);
            int s = Math.min(getWidth(), getHeight());
            g2.fillRoundRect((getWidth() - s) / 2, (getHeight() - s) / 2, s, s, 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
