package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Horizontal bar chart painted with Java2D. Each bar is labelled with its category on the left
 * and its value at the end, so no axis or legend is needed.
 */
public class BarChart extends JComponent {
    private final Map<String, Integer> data = new LinkedHashMap<>();
    private final Color barStart;
    private final Color barEnd;
    private String emptyText = "No data yet";

    public BarChart(Color barStart, Color barEnd) {
        this.barStart = barStart;
        this.barEnd = barEnd;
        setOpaque(false);
        setPreferredSize(new Dimension(300, 200));
    }

    public void setEmptyText(String emptyText) {
        this.emptyText = emptyText;
    }

    public void setData(Map<String, Integer> values) {
        data.clear();
        data.putAll(values);
        StringBuilder tip = new StringBuilder("<html>");
        for (Map.Entry<String, Integer> e : values.entrySet()) {
            tip.append(Ui.html(e.getKey())).append(": <b>").append(e.getValue()).append("</b><br>");
        }
        setToolTipText(values.isEmpty() ? null : tip.append("</html>").toString());
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(300, Math.max(120, data.size() * 40 + 8));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight();

        boolean allZero = data.values().stream().allMatch(v -> v == 0);
        if (data.isEmpty() || allZero) {
            g2.setFont(Theme.BODY);
            g2.setColor(Theme.INK_FAINT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(emptyText, (w - fm.stringWidth(emptyText)) / 2, h / 2);
            g2.dispose();
            return;
        }

        g2.setFont(Theme.SMALL_BOLD);
        FontMetrics fm = g2.getFontMetrics();
        int labelWidth = 0;
        for (String k : data.keySet()) {
            labelWidth = Math.max(labelWidth, fm.stringWidth(k));
        }
        labelWidth = Math.min(labelWidth + 14, w / 3);
        int max = 1;
        for (int v : data.values()) {
            max = Math.max(max, v);
        }

        int barHeight = 22;
        int rowHeight = 40;
        int valueSpace = 36;
        int trackWidth = Math.max(10, w - labelWidth - valueSpace);
        int y = 4;
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(data.entrySet());
        for (Map.Entry<String, Integer> e : entries) {
            int barY = y + (rowHeight - barHeight) / 2;
            // Category label (truncated if necessary)
            String label = e.getKey();
            int available = labelWidth - 14;
            if (fm.stringWidth(label) > available) {
                while (label.length() > 1 && fm.stringWidth(label + "\u2026") > available) {
                    label = label.substring(0, label.length() - 1);
                }
                label = label + "\u2026";
            }
            g2.setColor(Theme.INK_MUTED);
            g2.drawString(label, 0, barY + (barHeight - fm.getHeight()) / 2 + fm.getAscent());

            // Track
            g2.setColor(Theme.LAVENDER_WHITE);
            g2.fillRoundRect(labelWidth, barY, trackWidth, barHeight, barHeight, barHeight);

            // Bar
            int barWidth = Math.max(barHeight, (int) Math.round(trackWidth * (e.getValue() / (double) max)));
            if (e.getValue() > 0) {
                g2.setPaint(new GradientPaint(labelWidth, 0, barStart, labelWidth + barWidth, 0, barEnd));
                g2.fillRoundRect(labelWidth, barY, barWidth, barHeight, barHeight, barHeight);
            }

            // Value
            g2.setColor(Theme.INK);
            String value = String.valueOf(e.getValue());
            g2.drawString(value, labelWidth + trackWidth + 10, barY + (barHeight - fm.getHeight()) / 2 + fm.getAscent());
            y += rowHeight;
        }
        g2.dispose();
    }
}
