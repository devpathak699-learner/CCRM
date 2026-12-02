package edu.ccrm.gui.components;

import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Function;

/** Factory and renderers that give every table the same calm, readable style. */
public final class Tables {

    private static final Color ZEBRA = new Color(0xFBFAFE);
    private static final String HOVER_ROW = "ccrm.hoverRow";

    private Tables() {
    }

    /** Creates a sortable, single-selection table with zebra rows, row hover and a styled header. */
    public static JTable create(TableModel model) {
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(40);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(Theme.SURFACE);
        table.setForeground(Theme.INK);
        table.setSelectionBackground(Theme.PEACH_LIGHT);
        table.setSelectionForeground(Theme.INK);
        table.setFont(Theme.BODY);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);

        CellRenderer cell = new CellRenderer();
        table.setDefaultRenderer(Object.class, cell);
        table.setDefaultRenderer(String.class, cell);
        table.setDefaultRenderer(Integer.class, cell);
        table.setDefaultRenderer(Double.class, cell);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(0, 40));
        header.setBackground(Theme.POWDER_BLUE_LIGHT);

        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                Object old = table.getClientProperty(HOVER_ROW);
                if (old == null || (Integer) old != row) {
                    table.putClientProperty(HOVER_ROW, row);
                    table.repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                table.putClientProperty(HOVER_ROW, -1);
                table.repaint();
            }
        };
        table.addMouseMotionListener(hover);
        table.addMouseListener(hover);
        return table;
    }

    /** Runs {@code action} when a row is double-clicked. */
    public static void onDoubleClick(JTable table, Runnable action) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) {
                    action.run();
                }
            }
        });
    }

    /** Gives a column a near-fixed width (useful for IDs, numbers and badges). */
    public static void width(JTable table, int column, int width) {
        javax.swing.table.TableColumn c = table.getColumnModel().getColumn(column);
        c.setPreferredWidth(width);
        c.setMinWidth(width);          // never squeeze badges/IDs; text columns absorb the difference
        c.setMaxWidth(width + 60);
    }

    /** Renders a column's values as coloured pill badges; {@code colors} returns {background, foreground}. */
    public static void pill(JTable table, int column, Function<Object, Color[]> colors) {
        table.getColumnModel().getColumn(column).setCellRenderer(new PillRenderer(colors));
    }

    /**
     * Wraps a table in a scroll pane that swaps to a friendly empty-state message
     * when there are no rows (or a filter hides them all).
     */
    public static JComponent withEmptyState(JTable table, Icon icon, String emptyTitle, String emptyHint) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);

        JPanel empty = new JPanel(new GridBagLayout());
        empty.setBackground(Theme.SURFACE);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new javax.swing.BoxLayout(stack, javax.swing.BoxLayout.Y_AXIS));
        JLabel iconLabel = new JLabel(icon);
        JLabel title = Ui.label(emptyTitle, Theme.H3, Theme.INK);
        JLabel hint = Ui.label(emptyHint, Theme.BODY, Theme.INK_MUTED);
        for (JComponent c : new JComponent[]{iconLabel, title, hint}) {
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
        }
        stack.add(iconLabel);
        stack.add(javax.swing.Box.createVerticalStrut(10));
        stack.add(title);
        stack.add(javax.swing.Box.createVerticalStrut(4));
        stack.add(hint);
        empty.add(stack);

        CardLayout cards = new CardLayout();
        JPanel holder = new JPanel(cards);
        holder.setOpaque(false);
        holder.add(scroll, "table");
        holder.add(empty, "empty");

        Runnable update = () -> {
            boolean noData = table.getModel().getRowCount() == 0;
            boolean noVisible = table.getRowCount() == 0;
            if (noVisible && !noData) {
                title.setText("No matches");
                hint.setText("Try a different search or clear the filters.");
            } else {
                title.setText(emptyTitle);
                hint.setText(emptyHint);
            }
            cards.show(holder, noVisible ? "empty" : "table");
        };
        table.getModel().addTableModelListener(e -> update.run());
        if (table.getRowSorter() != null) {
            table.getRowSorter().addRowSorterListener(e -> update.run());
        }
        update.run();
        return holder;
    }

    private static Color rowBackground(JTable table, int row, boolean selected) {
        if (selected) {
            return Theme.PEACH_LIGHT;
        }
        Object hover = table.getClientProperty(HOVER_ROW);
        if (hover instanceof Integer && (Integer) hover == row) {
            return Theme.POWDER_BLUE_SOFT;
        }
        return row % 2 == 0 ? Theme.SURFACE : ZEBRA;
    }

    /** Plain text cell with padding, zebra striping and hover colour. */
    static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Object display = value;
            if (value instanceof Double) {
                display = String.format("%.2f", (Double) value);
            }
            super.getTableCellRendererComponent(table, display, isSelected, false, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
            setBackground(rowBackground(table, row, isSelected));
            setForeground(Theme.INK);
            setFont(Theme.BODY);
            setHorizontalAlignment(value instanceof Number ? SwingConstants.CENTER : SwingConstants.LEFT);
            return this;
        }
    }

    /** Header with powder-blue background, small caps-style label and a sort indicator. */
    static final class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String text = value == null ? "" : value.toString().toUpperCase();
            RowSorter<?> sorter = table.getRowSorter();
            if (sorter != null) {
                List<? extends RowSorter.SortKey> keys = sorter.getSortKeys();
                if (!keys.isEmpty() && keys.get(0).getColumn() == table.convertColumnIndexToModel(column)) {
                    text += keys.get(0).getSortOrder() == SortOrder.ASCENDING ? "  \u2191" : "  \u2193";
                }
            }
            super.getTableCellRendererComponent(table, text, false, false, row, column);
            setFont(Theme.SMALL_BOLD);
            setForeground(Theme.POWDER_BLUE_DEEP.darker());
            setBackground(Theme.POWDER_BLUE_LIGHT);
            boolean numeric = Number.class.isAssignableFrom(table.getColumnClass(column));
            setHorizontalAlignment(numeric ? SwingConstants.CENTER : SwingConstants.LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.POWDER_BLUE),
                    BorderFactory.createEmptyBorder(0, 16, 0, 16)));
            return this;
        }
    }

    /** Draws the value as a rounded badge. */
    static final class PillRenderer extends JComponent implements TableCellRenderer {
        private final Function<Object, Color[]> colors;
        private String text = "";
        private Color bg;
        private Color fg;
        private Color rowBg;

        PillRenderer(Function<Object, Color[]> colors) {
            this.colors = colors;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            text = value == null ? "" : value.toString();
            Color[] c = colors.apply(value);
            bg = c[0];
            fg = c[1];
            rowBg = rowBackground(table, row, isSelected);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(rowBg);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setFont(Theme.SMALL_BOLD);
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(text) + 22;
            int h = 24;
            int x = 16;
            int y = (getHeight() - h) / 2;
            g2.setColor(bg);
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.setColor(fg);
            g2.drawString(text, x + 11, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Convenience wrapper: table + empty state inside a white card. */
    public static RoundedPanel card(JComponent tableWithEmptyState) {
        RoundedPanel card = new RoundedPanel(new BorderLayout());
        card.setPadding(0);
        // Inner panel clips the square scroll pane corners away from the rounded edge.
        JPanel inner = new JPanel(new BorderLayout());
        inner.setOpaque(false);
        inner.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        inner.add(tableWithEmptyState);
        card.add(inner);
        return card;
    }
}
