package edu.ccrm.gui.views;

import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ListTableModel;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.ModernTextField;
import edu.ccrm.gui.components.RoundedPanel;
import edu.ccrm.gui.components.Tables;
import edu.ccrm.gui.components.Ui;
import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Base for list screens: a toolbar card (search, filters, actions), a sortable table and a count label.
 * Subclasses supply the rows, the search match and any extra filters.
 */
abstract class RecordsView<T> extends View {

    protected final ListTableModel<T> model;
    protected final JTable table;
    protected final ModernTextField search;
    protected final JPanel filters;
    protected final JPanel actions;
    /** Footer row for actions that work on the selected record. */
    private final JPanel rowActions;
    private final JLabel count = Ui.label(" ", Theme.SMALL, Theme.INK_MUTED);
    private final List<ModernButton> selectionButtons = new ArrayList<>();

    protected RecordsView(AppContext ctx, Navigator nav, ListTableModel<T> model, String searchHint,
                          Icon emptyIcon, String emptyTitle, String emptyHint) {
        super(ctx, nav);
        this.model = model;
        this.table = Tables.create(model);

        search = new ModernTextField(searchHint, Icons.search(16, Theme.INK_FAINT));
        search.setPreferredSize(new Dimension(280, 40));
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        filters = Ui.row(10, search);
        actions = Ui.rowRight(0);
        ((FlowLayout) actions.getLayout()).setHgap(10);

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(16, 0));
        toolbar.setPadding(12, 14, 12, 14);
        toolbar.add(filters, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        JComponent tableArea = Tables.withEmptyState(table, emptyIcon, emptyTitle, emptyHint);
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(Tables.card(tableArea), BorderLayout.CENTER);
        rowActions = Ui.rowRight(0);
        ((FlowLayout) rowActions.getLayout()).setHgap(10);
        JPanel footer = new JPanel(new BorderLayout(16, 0));
        footer.setOpaque(false);
        footer.add(count, BorderLayout.WEST);
        footer.add(rowActions, BorderLayout.EAST);
        center.add(footer, BorderLayout.SOUTH);
        installContextMenu();

        add(toolbar, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectionButtons();
            }
        });
        updateSelectionButtons();
    }

    protected abstract List<T> load();

    protected abstract boolean matches(T row, String lowerCaseQuery);

    /** Extra filters (combo boxes etc.). Default: show everything. */
    protected boolean passesFilters(T row) {
        return true;
    }

    /** Noun used in the row counter, e.g. "student". */
    protected abstract String noun();

    /** Adds a button that is only enabled when a row is selected; the action receives the selected row. */
    protected ModernButton selectionAction(String text, Icon icon, ModernButton.Variant variant, Consumer<T> action) {
        ModernButton b = new ModernButton(text, icon, variant);
        b.addActionListener(e -> {
            T row = selected();
            if (row != null) {
                action.accept(row);
            }
        });
        selectionButtons.add(b);
        rowActions.add(b);
        b.setEnabled(selected() != null);
        return b;
    }

    /** Right-click a row to get the same actions as the footer buttons. */
    private void installContextMenu() {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShow(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShow(e);
            }

            private void maybeShow(MouseEvent e) {
                if (!e.isPopupTrigger() || selectionButtons.isEmpty()) {
                    return;
                }
                int row = table.rowAtPoint(e.getPoint());
                if (row < 0) {
                    return;
                }
                table.getSelectionModel().setSelectionInterval(row, row);
                JPopupMenu menu = new JPopupMenu();
                for (ModernButton b : selectionButtons) {
                    JMenuItem item = new JMenuItem(b.getText(), b.getIcon());
                    item.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 18));
                    item.setBackground(Theme.SURFACE);
                    item.setForeground(b.getForeground());
                    item.addActionListener(ev -> b.doClick());
                    menu.add(item);
                }
                menu.show(table, e.getX(), e.getY());
            }
        });
    }

    protected ModernButton action(String text, Icon icon, ModernButton.Variant variant, Runnable action) {
        ModernButton b = new ModernButton(text, icon, variant);
        b.addActionListener(e -> action.run());
        actions.add(b);
        return b;
    }

    protected void updateSelectionButtons() {
        boolean has = selected() != null;
        for (ModernButton b : selectionButtons) {
            b.setEnabled(has);
        }
        onSelectionChanged(selected());
    }

    /** Hook for subclasses that change button labels based on the selection. */
    protected void onSelectionChanged(T row) {
    }

    public T selected() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? null : model.getRow(table.convertRowIndexToModel(viewRow));
    }

    protected void select(T row) {
        int modelRow = model.indexOf(row);
        if (modelRow < 0) {
            return;
        }
        int viewRow = table.convertRowIndexToView(modelRow);
        if (viewRow >= 0) {
            table.getSelectionModel().setSelectionInterval(viewRow, viewRow);
            table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
        }
    }

    @SuppressWarnings("unchecked")
    protected void applyFilter() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        TableRowSorter<TableModel> sorter = (TableRowSorter<TableModel>) table.getRowSorter();
        sorter.setRowFilter(new RowFilter<TableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                T row = model.getRow(entry.getIdentifier());
                return passesFilters(row) && (q.isEmpty() || matches(row, q));
            }
        });
        updateCount();
    }

    private void updateCount() {
        int total = model.getRowCount();
        int shown = table.getRowCount();
        String n = noun() + (total == 1 ? "" : "s");
        count.setText(shown == total ? total + " " + n : "Showing " + shown + " of " + total + " " + n);
    }

    @Override
    public void refresh() {
        T selected = selected();
        model.setRows(load());
        applyFilter();
        if (selected != null) {
            select(selected);
        }
        updateSelectionButtons();
    }

    protected static boolean contains(String haystack, String q) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(q);
    }
}
