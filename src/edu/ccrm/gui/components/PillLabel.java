package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A label drawn as a rounded badge. */
public class PillLabel extends JLabel {
    private Color fill = Theme.LAVENDER;

    public PillLabel() {
        setFont(Theme.SMALL_BOLD);
        setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        setOpaque(false);
        setIconTextGap(6);
    }

    public void set(String text, Color[] colors) {
        setText(text);
        fill = colors[0];
        setForeground(colors[1]);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
