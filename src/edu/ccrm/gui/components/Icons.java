package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Resolution-independent line icons drawn with Java2D, so the app ships without image files.
 * Every icon is drawn on a 24x24 grid and scaled to the requested size.
 */
public final class Icons {

    private Icons() {
    }

    /** Draws an icon on a 24x24 grid using the current colour and stroke. */
    private interface Painter {
        void paint(Graphics2D g);
    }

    private static final class VectorIcon implements Icon {
        private final int size;
        private final Color color;
        private final Painter painter;

        VectorIcon(int size, Color color, Painter painter) {
            this.size = size;
            this.color = color;
            this.painter = painter;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.translate(x, y);
            double scale = size / 24.0;
            g2.scale(scale, scale);
            Color paint = color;
            if (c != null && !c.isEnabled()) {
                paint = Theme.withAlpha(color, 110);
            }
            g2.setColor(paint);
            g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            painter.paint(g2);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    public static Icon dashboard(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new RoundRectangle2D.Double(3, 3, 7.5, 9, 3, 3));
            g.draw(new RoundRectangle2D.Double(13.5, 3, 7.5, 5.5, 3, 3));
            g.draw(new RoundRectangle2D.Double(13.5, 11.5, 7.5, 9.5, 3, 3));
            g.draw(new RoundRectangle2D.Double(3, 15, 7.5, 6, 3, 3));
        });
    }

    /** Graduation cap. */
    public static Icon student(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            Path2D cap = new Path2D.Double();
            cap.moveTo(12, 4);
            cap.lineTo(22, 9);
            cap.lineTo(12, 14);
            cap.lineTo(2, 9);
            cap.closePath();
            g.draw(cap);
            Path2D gown = new Path2D.Double();
            gown.moveTo(6, 11);
            gown.lineTo(6, 16);
            gown.curveTo(6, 18.5, 18, 18.5, 18, 16);
            gown.lineTo(18, 11);
            g.draw(gown);
            g.draw(new Line2D.Double(22, 9, 22, 15));
        });
    }

    /** Presenter at a board. */
    public static Icon instructor(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new Ellipse2D.Double(5, 4, 6, 6));
            Path2D body = new Path2D.Double();
            body.moveTo(2.5, 20.5);
            body.curveTo(2.5, 15, 5, 13, 8, 13);
            body.curveTo(11, 13, 13.5, 15, 13.5, 20.5);
            g.draw(body);
            g.draw(new RoundRectangle2D.Double(14.5, 4, 7, 9, 2, 2));
            g.draw(new Line2D.Double(11.5, 15, 15, 12));
        });
    }

    /** Open book. */
    public static Icon course(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            Path2D left = new Path2D.Double();
            left.moveTo(12, 6.5);
            left.curveTo(9.5, 4.5, 6, 4.5, 2.5, 5);
            left.lineTo(2.5, 18.5);
            left.curveTo(6, 18, 9.5, 18, 12, 20);
            left.closePath();
            g.draw(left);
            Path2D right = new Path2D.Double();
            right.moveTo(12, 6.5);
            right.curveTo(14.5, 4.5, 18, 4.5, 21.5, 5);
            right.lineTo(21.5, 18.5);
            right.curveTo(18, 18, 14.5, 18, 12, 20);
            g.draw(right);
        });
    }

    /** Clipboard with a check mark. */
    public static Icon enrollment(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new RoundRectangle2D.Double(4.5, 4.5, 15, 17, 3, 3));
            g.draw(new RoundRectangle2D.Double(8.5, 2.5, 7, 4, 2, 2));
            Path2D check = new Path2D.Double();
            check.moveTo(8.5, 13.5);
            check.lineTo(11, 16);
            check.lineTo(15.5, 11);
            g.draw(check);
        });
    }

    /** Document with text lines. */
    public static Icon transcript(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            Path2D doc = new Path2D.Double();
            doc.moveTo(14, 2.5);
            doc.lineTo(6, 2.5);
            doc.curveTo(5, 2.5, 4.5, 3, 4.5, 4);
            doc.lineTo(4.5, 20);
            doc.curveTo(4.5, 21, 5, 21.5, 6, 21.5);
            doc.lineTo(18, 21.5);
            doc.curveTo(19, 21.5, 19.5, 21, 19.5, 20);
            doc.lineTo(19.5, 8);
            doc.closePath();
            g.draw(doc);
            g.draw(new Line2D.Double(14, 2.5, 14, 8));
            g.draw(new Line2D.Double(14, 8, 19.5, 8));
            g.draw(new Line2D.Double(8, 12.5, 16, 12.5));
            g.draw(new Line2D.Double(8, 16.5, 13.5, 16.5));
        });
    }

    /** Folder. */
    public static Icon folder(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            Path2D f = new Path2D.Double();
            f.moveTo(3, 7);
            f.curveTo(3, 5.5, 3.8, 4.5, 5, 4.5);
            f.lineTo(9.5, 4.5);
            f.lineTo(11.5, 7);
            f.lineTo(19, 7);
            f.curveTo(20.2, 7, 21, 8, 21, 9);
            f.lineTo(21, 18);
            f.curveTo(21, 19.2, 20.2, 20, 19, 20);
            f.lineTo(5, 20);
            f.curveTo(3.8, 20, 3, 19.2, 3, 18);
            f.closePath();
            g.draw(f);
        });
    }

    public static Icon search(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new Ellipse2D.Double(4, 4, 12.5, 12.5));
            g.draw(new Line2D.Double(14.5, 14.5, 20.5, 20.5));
        });
    }

    public static Icon plus(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(12, 5, 12, 19));
            g.draw(new Line2D.Double(5, 12, 19, 12));
        });
    }

    public static Icon save(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new RoundRectangle2D.Double(3.5, 3.5, 17, 17, 4, 4));
            g.draw(new RoundRectangle2D.Double(7.5, 3.5, 9, 5.5, 1.5, 1.5));
            g.draw(new RoundRectangle2D.Double(7, 13, 10, 7.5, 1.5, 1.5));
        });
    }

    public static Icon download(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new Line2D.Double(12, 3.5, 12, 15));
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(7, 10.5);
            arrow.lineTo(12, 15.5);
            arrow.lineTo(17, 10.5);
            g.draw(arrow);
            g.draw(new Line2D.Double(4, 20, 20, 20));
        });
    }

    public static Icon upload(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new Line2D.Double(12, 15.5, 12, 4));
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(7, 8.5);
            arrow.lineTo(12, 3.5);
            arrow.lineTo(17, 8.5);
            g.draw(arrow);
            g.draw(new Line2D.Double(4, 20, 20, 20));
        });
    }

    public static Icon refresh(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new java.awt.geom.Arc2D.Double(4, 4, 16, 16, 60, 280, java.awt.geom.Arc2D.OPEN));
            Path2D head = new Path2D.Double();
            head.moveTo(16.5, 2.5);
            head.lineTo(16.5, 6.5);
            head.lineTo(20.5, 6.5);
            g.draw(head);
        });
    }

    public static Icon edit(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            Path2D pencil = new Path2D.Double();
            pencil.moveTo(4, 20);
            pencil.lineTo(4.8, 15.8);
            pencil.lineTo(15.5, 5.1);
            pencil.curveTo(16.6, 4, 18.2, 4, 19.2, 5);
            pencil.curveTo(20.2, 6, 20.2, 7.6, 19.1, 8.7);
            pencil.lineTo(8.4, 19.4);
            pencil.closePath();
            g.draw(pencil);
            g.draw(new Line2D.Double(13.5, 7, 17.2, 10.7));
        });
    }

    public static Icon printer(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new RoundRectangle2D.Double(3, 8.5, 18, 8.5, 3, 3));
            g.draw(new RoundRectangle2D.Double(7, 3.5, 10, 5, 1.5, 1.5));
            g.draw(new RoundRectangle2D.Double(7, 13.5, 10, 7, 1.5, 1.5));
        });
    }

    public static Icon check(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Double();
            p.moveTo(5, 12.5);
            p.lineTo(10, 17.5);
            p.lineTo(19, 7);
            g.draw(p);
        });
    }

    public static Icon alert(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(12, 7.5, 12, 13));
            g.draw(new Line2D.Double(12, 16.5, 12, 16.6));
        });
    }

    public static Icon chevronDown(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(7, 10);
            p.lineTo(12, 15);
            p.lineTo(17, 10);
            g.draw(p);
        });
    }

    public static Icon close(int size, Color color) {
        return new VectorIcon(size, color, g -> {
            g.draw(new Line2D.Double(6.5, 6.5, 17.5, 17.5));
            g.draw(new Line2D.Double(17.5, 6.5, 6.5, 17.5));
        });
    }
}
