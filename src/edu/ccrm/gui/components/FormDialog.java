package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.Supplier;

/**
 * A form in a {@link StyledDialog}: labelled fields stacked vertically, inline validation errors,
 * and Save / Cancel buttons. The submit action returns {@code null} on success or an error message
 * to show (the dialog then stays open so the user can fix it).
 */
public class FormDialog extends StyledDialog {

    private final JPanel fields;
    private final JLabel error;
    private Supplier<String> submitAction = () -> null;
    private boolean saved;

    public FormDialog(Component parent, String title, String subtitle, Icon icon, String submitText) {
        super(parent, title, subtitle, icon);
        fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));

        error = new JLabel(" ");
        error.setFont(Theme.SMALL_BOLD);
        error.setForeground(Theme.DANGER);
        error.setIcon(null);
        error.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));

        body.add(fields, BorderLayout.CENTER);
        body.add(error, BorderLayout.SOUTH);

        addButton("Cancel", ModernButton.Variant.GHOST, this::dispose);
        addButton(submitText, ModernButton.Variant.PRIMARY, this::submit);
    }

    /** Adds a labelled field and returns it for chaining. */
    public <T extends JComponent> T addField(String label, T field) {
        return addField(label, null, field);
    }

    public <T extends JComponent> T addField(String label, String hint, T field) {
        JLabel l = Ui.label(label, Theme.SMALL_BOLD, Theme.INK);
        l.setLabelFor(field);
        field.setPreferredSize(new Dimension(380, Math.max(40, field.getPreferredSize().height)));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(40, field.getPreferredSize().height)));
        JComponent[] parts = hint == null
                ? new JComponent[]{l, field}
                : new JComponent[]{l, field, Ui.label(hint, Theme.SMALL, Theme.INK_MUTED)};
        JPanel group = Ui.stack(6, parts);
        group.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(group);
        return field;
    }

    /** Adds arbitrary content (for example an info banner) to the form. */
    public void addContent(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(c);
    }

    public void setSubmitAction(Supplier<String> action) {
        this.submitAction = action;
    }

    private void submit() {
        String message;
        try {
            message = submitAction.get();
        } catch (RuntimeException ex) {
            message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        }
        if (message == null) {
            saved = true;
            dispose();
        } else {
            error.setText("\u26A0  " + message);
            pack();
        }
    }

    /** Shows the form and returns true if it was submitted successfully. */
    public boolean open() {
        showAndWait();
        return saved;
    }

    // ---- Validation helpers used by submit actions --------------------------------

    /** Parses a required whole number, throwing a user-friendly message if invalid. */
    public static int requireInt(String fieldName, String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
    }

    /** Returns trimmed text or throws if empty; rejects commas because data is stored as CSV. */
    public static String requireText(String fieldName, String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        if (t.contains(",")) {
            throw new IllegalArgumentException(fieldName + " cannot contain commas.");
        }
        return t;
    }

    public static String requireEmail(String text) {
        String t = requireText("Email", text);
        if (!t.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email doesn't look valid (expected name@domain.com).");
        }
        return t;
    }
}
