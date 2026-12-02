package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JTextField;
import java.awt.BasicStroke;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Rounded text field with placeholder text, an optional leading icon and a peach focus outline. */
public class ModernTextField extends JTextField {
    private String placeholder;
    private final Icon leadingIcon;

    public ModernTextField() {
        this("", null);
    }

    public ModernTextField(String placeholder) {
        this(placeholder, null);
    }

    public ModernTextField(String placeholder, Icon leadingIcon) {
        this.placeholder = placeholder;
        this.leadingIcon = leadingIcon;
        setOpaque(false);
        setFont(Theme.BODY);
        setForeground(Theme.INK);
        setCaretColor(Theme.INK);
        setSelectionColor(Theme.PEACH_LIGHT);
        setSelectedTextColor(Theme.INK);
        int left = leadingIcon == null ? 12 : 12 + leadingIcon.getIconWidth() + 8;
        setBorder(BorderFactory.createEmptyBorder(9, left, 9, 12));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight();
        int arc = Theme.RADIUS_SMALL + 2;
        g2.setColor(isEnabled() ? Theme.SURFACE : Theme.LAVENDER_WHITE);
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        if (hasFocus()) {
            g2.setColor(Theme.PEACH);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
        } else {
            g2.setColor(Theme.LAVENDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
        }
        if (leadingIcon != null) {
            leadingIcon.paintIcon(this, g2, 12, (h - leadingIcon.getIconHeight()) / 2);
        }
        g2.dispose();

        super.paintComponent(g);

        if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
            Graphics2D p = (Graphics2D) g.create();
            Theme.smooth(p);
            p.setColor(Theme.INK_FAINT);
            p.setFont(getFont());
            Insets in = getInsets();
            FontMetrics fm = p.getFontMetrics();
            int y = (h - fm.getHeight()) / 2 + fm.getAscent();
            p.drawString(placeholder, in.left, y);
            p.dispose();
        }
    }
}
