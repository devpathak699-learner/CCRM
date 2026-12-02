package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Non-blocking notification that slides into the bottom-right corner of the window and fades out.
 * Drawn in the frame's layered pane, so it needs no OS window translucency support.
 */
public final class Toast extends JPanel {

    public enum Kind { SUCCESS, INFO, ERROR }

    private float alpha = 0f;
    private final Color accent;

    private Toast(String message, Kind kind) {
        super(new BorderLayout(10, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 18));
        switch (kind) {
            case SUCCESS:
                accent = Theme.SUCCESS;
                add(new JLabel(Icons.check(18, Theme.SUCCESS)), BorderLayout.WEST);
                break;
            case ERROR:
                accent = Theme.DANGER;
                add(new JLabel(Icons.alert(18, Theme.DANGER)), BorderLayout.WEST);
                break;
            default:
                accent = Theme.PEACH;
                add(new JLabel(Icons.alert(18, Theme.PEACH_DEEP)), BorderLayout.WEST);
                break;
        }
        JLabel text = Ui.label("<html><body style='width:" + 260 + "px'>" + Ui.html(message) + "</body></html>",
                Theme.BODY, Theme.INK);
        add(text, BorderLayout.CENTER);
    }

    public static void show(Component anyComponentInWindow, String message, Kind kind) {
        JRootPane root = SwingUtilities.getRootPane(anyComponentInWindow);
        if (root == null) {
            return;
        }
        JLayeredPane layers = root.getLayeredPane();
        Toast toast = new Toast(message, kind);
        Dimension size = toast.getPreferredSize();
        int x = layers.getWidth() - size.width - 24;
        int finalY = layers.getHeight() - size.height - 44;
        toast.setBounds(x, finalY + 16, size.width, size.height);
        layers.add(toast, JLayeredPane.POPUP_LAYER);

        final long start = System.currentTimeMillis();
        final int visibleMs = kind == Kind.ERROR ? 5200 : 3200;
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            long t = System.currentTimeMillis() - start;
            if (t < 220) {
                float p = t / 220f;
                toast.alpha = p;
                toast.setLocation(x, finalY + Math.round(16 * (1 - p)));
            } else if (t < visibleMs) {
                toast.alpha = 1f;
                toast.setLocation(x, finalY);
            } else if (t < visibleMs + 400) {
                toast.alpha = 1f - (t - visibleMs) / 400f;
            } else {
                timer.stop();
                layers.remove(toast);
                layers.repaint(toast.getBounds());
                return;
            }
            toast.repaint();
        });
        timer.start();
    }

    @Override
    public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight();
        for (int i = 3; i >= 1; i--) {
            g2.setColor(new Color(60, 50, 110, 10 + (3 - i) * 6));
            g2.fillRoundRect(0, i, w, h - i, 18, 18);
        }
        g2.setColor(Theme.SURFACE);
        g2.fillRoundRect(0, 0, w - 1, h - 4, 16, 16);
        g2.setColor(accent);
        g2.fillRoundRect(0, 0, 6, h - 4, 6, 6);
        g2.setColor(Theme.DIVIDER);
        g2.drawRoundRect(0, 0, w - 1, h - 4, 16, 16);
        super.paint(g2);
        g2.dispose();
    }
}
