package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;

/** Small layout helpers shared by the views. */
public final class Ui {

    private Ui() {
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    /** A transparent left-aligned horizontal row of components with the given gap. */
    public static JPanel row(int gap, Component... components) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        boolean first = true;
        for (Component c : components) {
            if (!first) {
                p.add(Box.createHorizontalStrut(gap));
            }
            p.add(c);
            first = false;
        }
        return p;
    }

    /** A transparent right-aligned horizontal row. */
    public static JPanel rowRight(int gap, Component... components) {
        JPanel p = row(gap, components);
        ((FlowLayout) p.getLayout()).setAlignment(FlowLayout.RIGHT);
        return p;
    }

    /** A transparent vertical stack with left-aligned children. */
    public static JPanel stack(int gap, JComponent... components) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        boolean first = true;
        for (JComponent c : components) {
            if (!first) {
                p.add(Box.createVerticalStrut(gap));
            }
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(c);
            first = false;
        }
        return p;
    }

    /** Card heading with a muted one-line description underneath. */
    public static JPanel heading(String title, String subtitle) {
        return stack(2, label(title, Theme.H2, Theme.INK), label(subtitle, Theme.SMALL, Theme.INK_MUTED));
    }

    /** Escapes text for use inside an HTML label. */
    public static String html(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
