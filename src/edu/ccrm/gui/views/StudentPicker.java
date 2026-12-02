package edu.ccrm.gui.views;

import edu.ccrm.domain.Student;
import edu.ccrm.domain.StudentStatus;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ModernTextField;
import edu.ccrm.gui.components.RoundedPanel;
import edu.ccrm.gui.components.Ui;
import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Searchable list of students with avatar initials. Used by the Enrollments and Transcripts screens. */
public class StudentPicker extends RoundedPanel {

    private final DefaultListModel<Student> model = new DefaultListModel<>();
    private final JList<Student> list = new JList<>(model);
    private final ModernTextField search = new ModernTextField("Search students", Icons.search(16, Theme.INK_FAINT));
    private List<Student> all = new ArrayList<>();
    private Consumer<Student> onSelect = s -> { };
    private boolean updating;

    public StudentPicker() {
        super(new BorderLayout(0, 12));
        setPadding(16);
        setPreferredSize(new Dimension(260, 400));

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new StudentCell());
        list.setBackground(Theme.SURFACE);
        list.setFixedCellHeight(58);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updating) {
                onSelect.accept(list.getSelectedValue());
            }
        });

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

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);

        add(Ui.stack(10, Ui.label("Students", Theme.H3, Theme.INK), search), BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    public void setOnSelect(Consumer<Student> onSelect) {
        this.onSelect = onSelect;
    }

    public Student getSelected() {
        return list.getSelectedValue();
    }

    /** Replaces the student list, keeping the current selection when possible. */
    public void setStudents(List<Student> students) {
        all = new ArrayList<>(students);
        all.sort(Comparator.comparing(s -> s.getFullName().toLowerCase(Locale.ROOT)));
        applyFilter();
    }

    public void select(Student student) {
        if (student == null) {
            return;
        }
        if (!model.contains(student)) {
            search.setText("");
        }
        list.setSelectedValue(student, true);
    }

    private void applyFilter() {
        Student selected = list.getSelectedValue();
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        updating = true;
        model.clear();
        for (Student s : all) {
            if (q.isEmpty()
                    || s.getFullName().toLowerCase(Locale.ROOT).contains(q)
                    || s.getRegNo().toLowerCase(Locale.ROOT).contains(q)
                    || String.valueOf(s.getId()).equals(q)) {
                model.addElement(s);
            }
        }
        if (selected != null && model.contains(selected)) {
            list.setSelectedValue(selected, true);
        }
        updating = false;
        if (list.getSelectedValue() != selected) {
            onSelect.accept(list.getSelectedValue());
        }
    }

    /** Builds two-letter initials such as "JS" for "Jane Smith". */
    static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }

    /** Circle avatar with initials; colour alternates between powder blue and lavender. */
    public static final class Avatar extends JComponent {
        private String text = "";
        private Color fill = Theme.POWDER_BLUE_LIGHT;

        public Avatar(int size) {
            setPreferredSize(new Dimension(size, size));
        }

        public void setStudent(Student s) {
            text = initials(s.getFullName());
            fill = s.getId() % 2 == 0 ? Theme.LAVENDER : Theme.POWDER_BLUE_LIGHT;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int s = Math.min(getWidth(), getHeight());
            g2.setColor(fill);
            g2.fillOval(0, (getHeight() - s) / 2, s, s);
            g2.setFont(s > 50 ? Theme.H2 : Theme.SMALL_BOLD);
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Theme.INK);
            g2.drawString(text, (s - fm.stringWidth(text)) / 2,
                    (getHeight() - s) / 2 + (s - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private static final class StudentCell extends RoundedPanel implements ListCellRenderer<Student> {
        private final Avatar avatar = new Avatar(36);
        private final javax.swing.JLabel name = Ui.label("", Theme.BODY_BOLD, Theme.INK);
        private final javax.swing.JLabel meta = Ui.label("", Theme.SMALL, Theme.INK_MUTED);

        StudentCell() {
            super(new BorderLayout(12, 0), Theme.SURFACE, 12, false);
            setPadding(8, 10, 8, 10);
            add(avatar, BorderLayout.WEST);
            add(Ui.stack(1, name, meta), BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Student> l, Student s, int index,
                                                      boolean selected, boolean focus) {
            avatar.setStudent(s);
            name.setText(s.getFullName());
            String status = s.getStatus() == StudentStatus.INACTIVE ? "  \u2022  Inactive" : "";
            meta.setText(s.getRegNo() + status);
            setFill(selected ? Theme.PEACH_LIGHT : Theme.SURFACE);
            setOutline(null);
            return this;
        }
    }
}
