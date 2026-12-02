package edu.ccrm.gui.views;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Instructor;
import edu.ccrm.domain.Semester;
import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.FormDialog;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ListTableModel;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.ModernComboBoxUI;
import edu.ccrm.gui.components.ModernTextField;
import edu.ccrm.gui.components.Tables;
import edu.ccrm.gui.components.Toast;
import edu.ccrm.gui.theme.Theme;

import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JList;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;

import static edu.ccrm.gui.components.ListTableModel.col;

/** Course catalogue: search and filter by department/semester, add, edit and assign instructors. */
public class CoursesView extends RecordsView<Course> {

    private static final String ALL_DEPARTMENTS = "All departments";
    private static final String ALL_SEMESTERS = "All semesters";

    private final JComboBox<String> departmentFilter = new JComboBox<>();
    private final JComboBox<String> semesterFilter = new JComboBox<>();

    public CoursesView(AppContext ctx, Navigator nav) {
        super(ctx, nav, new ListTableModel<Course>(
                        col("Code", String.class, Course::getCode),
                        col("Title", String.class, Course::getTitle),
                        col("Credits", Integer.class, Course::getCredits),
                        col("Instructor", String.class, c -> c.getInstructor() == null ? "Unassigned" : c.getInstructor().getFullName()),
                        col("Semester", String.class, c -> c.getSemester().name()),
                        col("Department", String.class, Course::getDepartment),
                        col("Enrolled", Integer.class, c -> enrolledIn(ctx, c))),
                "Search by code or title",
                Icons.course(40, Theme.POWDER_BLUE_DEEP),
                "No courses yet",
                "Create a course or import courses.csv from Data & Backups.");

        Tables.width(table, 0, 100);
        Tables.width(table, 2, 90);
        Tables.width(table, 4, 120);
        Tables.width(table, 6, 110);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        Tables.pill(table, 4, Badges::semester);
        Tables.onDoubleClick(table, () -> {
            if (selected() != null) {
                edit(selected());
            }
        });

        departmentFilter.setPreferredSize(new Dimension(190, 40));
        semesterFilter.setPreferredSize(new Dimension(160, 40));
        semesterFilter.addItem(ALL_SEMESTERS);
        for (Semester s : Semester.values()) {
            semesterFilter.addItem(s.name());
        }
        departmentFilter.addActionListener(e -> applyFilter());
        semesterFilter.addActionListener(e -> applyFilter());
        filters.add(Box.createHorizontalStrut(10));
        filters.add(departmentFilter);
        filters.add(Box.createHorizontalStrut(10));
        filters.add(semesterFilter);

        selectionAction("Assign instructor", Icons.instructor(16, Theme.INK), ModernButton.Variant.GHOST, this::assignInstructor);
        selectionAction("Edit", Icons.edit(16, Theme.INK), ModernButton.Variant.SECONDARY, this::edit);
        action("New course", Icons.plus(16, Theme.INK), ModernButton.Variant.PRIMARY, this::add);
    }

    private static int enrolledIn(AppContext ctx, Course c) {
        int n = 0;
        for (Enrollment e : ctx.enrollments().getAllEnrollments()) {
            if (e.getCourse() == c) {
                n++;
            }
        }
        return n;
    }

    @Override
    public String id() {
        return Navigator.COURSES;
    }

    @Override
    public String title() {
        return "Courses";
    }

    @Override
    public String subtitle() {
        return "The course catalogue across departments and semesters";
    }

    @Override
    public Icon icon(int size, Color color) {
        return Icons.course(size, color);
    }

    @Override
    protected String noun() {
        return "course";
    }

    @Override
    protected List<Course> load() {
        return ctx.courses().getAllCourses();
    }

    @Override
    protected boolean matches(Course c, String q) {
        return contains(c.getCode(), q) || contains(c.getTitle(), q);
    }

    @Override
    protected boolean passesFilters(Course c) {
        Object dept = departmentFilter.getSelectedItem();
        Object sem = semesterFilter.getSelectedItem();
        return (dept == null || ALL_DEPARTMENTS.equals(dept) || c.getDepartment().equalsIgnoreCase(dept.toString()))
                && (sem == null || ALL_SEMESTERS.equals(sem) || c.getSemester().name().equals(sem));
    }

    @Override
    public void refresh() {
        // Rebuild the department filter from the current data, keeping the selection.
        Object current = departmentFilter.getSelectedItem();
        DefaultComboBoxModel<String> m = new DefaultComboBoxModel<>();
        m.addElement(ALL_DEPARTMENTS);
        for (String d : departments()) {
            m.addElement(d);
        }
        departmentFilter.setModel(m);
        if (current != null && m.getIndexOf(current) >= 0) {
            departmentFilter.setSelectedItem(current);
        }
        super.refresh();
    }

    private TreeSet<String> departments() {
        TreeSet<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Course c : ctx.courses().getAllCourses()) {
            set.add(c.getDepartment());
        }
        return set;
    }

    /** Instructor picker with a "No instructor" option (null). */
    private JComboBox<Instructor> instructorCombo(Instructor selected) {
        JComboBox<Instructor> combo = new JComboBox<>();
        combo.addItem(null);
        for (Instructor i : ctx.instructors().getAllInstructors()) {
            combo.addItem(i);
        }
        combo.setRenderer(new ModernComboBoxUI.PaddedRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Instructor i = (Instructor) value;
                String text = i == null ? "No instructor (assign later)" : i.getFullName() + "  \u00B7  ID " + i.getId();
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        combo.setSelectedItem(selected);
        return combo;
    }

    private JComboBox<String> departmentCombo(String selected) {
        JComboBox<String> combo = new JComboBox<>();
        for (String d : departments()) {
            combo.addItem(d);
        }
        combo.setEditable(true);
        combo.setSelectedItem(selected == null ? "" : selected);
        return combo;
    }

    public void add() {
        FormDialog form = new FormDialog(this, "New course", "Add a course to the catalogue",
                Icons.course(22, Theme.PEACH_DEEP), "Create course");
        ModernTextField code = form.addField("Course code", new ModernTextField("e.g. CS301"));
        ModernTextField title = form.addField("Title", new ModernTextField("e.g. Operating Systems"));
        ModernTextField credits = form.addField("Credits", "Whole number between 1 and 10", new ModernTextField("e.g. 3"));
        JComboBox<Semester> semester = form.addField("Semester", new JComboBox<>(Semester.values()));
        JComboBox<String> department = form.addField("Department", "Pick an existing department or type a new one", departmentCombo(null));
        JComboBox<Instructor> instructor = form.addField("Instructor", instructorCombo(null));
        form.setSubmitAction(() -> {
            String c = FormDialog.requireText("Course code", code.getText()).toUpperCase(Locale.ROOT);
            String t = FormDialog.requireText("Title", title.getText());
            int cr = requireCredits(credits.getText());
            String d = FormDialog.requireText("Department", Objects.toString(department.getEditor().getItem(), ""));
            Course course = new Course(c, t, cr, (Instructor) instructor.getSelectedItem(),
                    (Semester) semester.getSelectedItem(), d);
            if (!ctx.courses().addCourse(course)) {
                return "A course with code " + c + " already exists.";
            }
            ctx.log("Created course " + c + " \u2013 " + t);
            ctx.markChanged();
            select(course);
            Toast.show(this, "Course " + c + " created.", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }

    private static int requireCredits(String text) {
        int cr = FormDialog.requireInt("Credits", text);
        if (cr < 1 || cr > 10) {
            throw new IllegalArgumentException("Credits must be between 1 and 10.");
        }
        return cr;
    }

    private void edit(Course course) {
        FormDialog form = new FormDialog(this, "Edit course", course.getCode(),
                Icons.edit(22, Theme.PEACH_DEEP), "Save changes");
        ModernTextField title = form.addField("Title", new ModernTextField());
        ModernTextField credits = form.addField("Credits", new ModernTextField());
        JComboBox<Semester> semester = form.addField("Semester", new JComboBox<>(Semester.values()));
        JComboBox<String> department = form.addField("Department", departmentCombo(course.getDepartment()));
        JComboBox<Instructor> instructor = form.addField("Instructor", instructorCombo(course.getInstructor()));
        title.setText(course.getTitle());
        credits.setText(String.valueOf(course.getCredits()));
        semester.setSelectedItem(course.getSemester());
        form.setSubmitAction(() -> {
            String t = FormDialog.requireText("Title", title.getText());
            int cr = requireCredits(credits.getText());
            String d = FormDialog.requireText("Department", Objects.toString(department.getEditor().getItem(), ""));
            course.setTitle(t);
            course.setCredits(cr);
            course.setSemester((Semester) semester.getSelectedItem());
            course.setDepartment(d);
            course.setInstructor((Instructor) instructor.getSelectedItem());
            ctx.courses().updateCourse(course);
            ctx.log("Updated course " + course.getCode());
            ctx.markChanged();
            Toast.show(this, "Course " + course.getCode() + " updated.", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }

    private void assignInstructor(Course course) {
        FormDialog form = new FormDialog(this, "Assign instructor", course.getCode() + " \u2013 " + course.getTitle(),
                Icons.instructor(22, Theme.PEACH_DEEP), "Assign");
        JComboBox<Instructor> instructor = form.addField("Instructor", instructorCombo(course.getInstructor()));
        form.setSubmitAction(() -> {
            Instructor i = (Instructor) instructor.getSelectedItem();
            ctx.courses().assignInstructor(course.getCode(), i);
            ctx.log("Assigned " + (i == null ? "no instructor" : i.getFullName()) + " to " + course.getCode());
            ctx.markChanged();
            Toast.show(this, i == null ? "Instructor removed from " + course.getCode() + "."
                    : i.getFullName() + " now teaches " + course.getCode() + ".", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }
}
