package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.BorderLayout;

/** A "card": a rounded surface with an optional soft drop shadow and hairline border. */
public class RoundedPanel extends JPanel {
    private static final int SHADOW = 4;

    private Color fill;
    private Color outline;
    private final int arc;
    private final boolean shadow;

    public RoundedPanel() {
        this(new BorderLayout(), Theme.SURFACE, Theme.RADIUS, true);
    }

    public RoundedPanel(LayoutManager layout) {
        this(layout, Theme.SURFACE, Theme.RADIUS, true);
    }

    public RoundedPanel(LayoutManager layout, Color fill, int arc, boolean shadow) {
        super(layout);
        this.fill = fill;
        this.arc = arc;
        this.shadow = shadow;
        this.outline = Theme.DIVIDER;
        setOpaque(false);
        setPadding(18);
    }

    /** Sets inner padding (the shadow area is added automatically). */
    public final RoundedPanel setPadding(int pad) {
        return setPadding(pad, pad, pad, pad);
    }

    public final RoundedPanel setPadding(int top, int left, int bottom, int right) {
        setBorder(BorderFactory.createEmptyBorder(top, left, bottom + (shadow ? SHADOW : 0), right));
        return this;
    }

    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    public void setOutline(Color outline) {
        this.outline = outline;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight() - (shadow ? SHADOW : 0);
        if (shadow) {
            // Layered translucent strokes produce a soft, lavender-tinted shadow.
            for (int i = SHADOW; i >= 1; i--) {
                g2.setColor(new Color(110, 95, 170, 7 + (SHADOW - i) * 4));
                g2.fillRoundRect(i / 2, i, w - i, h, arc + i, arc + i);
            }
        }
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        if (outline != null) {
            g2.setColor(outline);
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
        }
        g2.dispose();
    }
}
