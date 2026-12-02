package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Dashboard tile: tinted icon chip, a big number and a caption. */
public class StatCard extends RoundedPanel {
    private final JLabel value;
    private final JLabel caption;

    public StatCard(String title, Icon icon, Color tint) {
        super(new BorderLayout(14, 0));
        setPadding(18, 20, 18, 20);
        value = Ui.label("0", Theme.STAT, Theme.INK);
        caption = Ui.label(" ", Theme.SMALL, Theme.INK_MUTED);

        JLabel chip = new JLabel(icon) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(tint);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        chip.setHorizontalAlignment(JLabel.CENTER);
        chip.setPreferredSize(new Dimension(50, 50));

        JLabel heading = Ui.label(title.toUpperCase(), Theme.SMALL_BOLD, Theme.INK_MUTED);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 2, 0));

        add(Ui.stack(0, heading, value, caption), BorderLayout.CENTER);
        JLabel holder = new JLabel();
        holder.setLayout(new BorderLayout());
        holder.add(chip, BorderLayout.NORTH);
        add(holder, BorderLayout.EAST);
    }

    public void setValue(String v, String captionText) {
        value.setText(v);
        caption.setText(captionText);
    }
}
