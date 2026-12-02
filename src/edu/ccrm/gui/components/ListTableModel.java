package edu.ccrm.gui.components;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Generic, read-only table model backed by a list of domain objects.
 * Columns are declared once with a header, a value type (for sorting) and a getter.
 */
public class ListTableModel<T> extends AbstractTableModel {

    public static final class Column<T> {
        final String name;
        final Class<?> type;
        final Function<T, Object> getter;

        public Column(String name, Class<?> type, Function<T, Object> getter) {
            this.name = name;
            this.type = type;
            this.getter = getter;
        }
    }

    private final List<Column<T>> columns;
    private List<T> rows = Collections.emptyList();

    @SafeVarargs
    public ListTableModel(Column<T>... columns) {
        this.columns = new ArrayList<>();
        Collections.addAll(this.columns, columns);
    }

    public static <T> Column<T> col(String name, Class<?> type, Function<T, Object> getter) {
        return new Column<>(name, type, getter);
    }

    public void setRows(List<T> rows) {
        this.rows = new ArrayList<>(rows);
        fireTableDataChanged();
    }

    public T getRow(int modelRow) {
        return rows.get(modelRow);
    }

    public int indexOf(T row) {
        return rows.indexOf(row);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).name;
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return columns.get(column).type;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return columns.get(columnIndex).getter.apply(rows.get(rowIndex));
    }
}
