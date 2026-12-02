package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Flat, rounded button in one of four styles. Draws a peach focus ring for keyboard users. */
public class ModernButton extends JButton {

    public enum Variant {
        /** Sunset peach: the main action on a screen. */
        PRIMARY,
        /** Powder blue: supporting actions. */
        SECONDARY,
        /** Outline only: low-emphasis actions. */
        GHOST,
        /** Soft red: destructive actions. */
        DANGER
    }

    private final Variant variant;

    public ModernButton(String text, Variant variant) {
        this(text, null, variant);
    }

    public ModernButton(String text, Icon icon, Variant variant) {
        super(text, icon);
        this.variant = variant;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Theme.BODY_BOLD);
        setForeground(foreground());
        setIconTextGap(8);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
    }

    private Color foreground() {
        switch (variant) {
            case DANGER:
                return Theme.DANGER;
            default:
                return Theme.INK;
        }
    }

    private Color background(ButtonModel m) {
        boolean pressed = m.isPressed() && m.isArmed();
        boolean hover = m.isRollover();
        switch (variant) {
            case PRIMARY:
                return pressed ? Theme.PEACH_PRESSED : hover ? Theme.PEACH_HOVER : Theme.PEACH;
            case SECONDARY:
                return pressed ? Theme.POWDER_BLUE : hover ? new Color(0xC8E9EE) : Theme.POWDER_BLUE_LIGHT;
            case DANGER:
                return pressed ? new Color(0xF4C7C3) : hover ? new Color(0xF8D3D0) : Theme.DANGER_LIGHT;
            case GHOST:
            default:
                return pressed ? Theme.LAVENDER : hover ? Theme.LAVENDER_WHITE : Theme.SURFACE;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        if (!isEnabled()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        }
        int w = getWidth();
        int h = getHeight();
        int arc = Theme.RADIUS_SMALL + 2;
        g2.setColor(background(getModel()));
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        if (variant == Variant.GHOST) {
            g2.setColor(Theme.LAVENDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
        }
        if (isFocusOwner()) {
            g2.setColor(Theme.withAlpha(Theme.PEACH_PRESSED, 200));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }
}
