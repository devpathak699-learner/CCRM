package edu.ccrm.gui.views;

import edu.ccrm.domain.Student;
import edu.ccrm.domain.StudentStatus;
import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.Dialogs;
import edu.ccrm.gui.components.FormDialog;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ListTableModel;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.ModernTextField;
import edu.ccrm.gui.components.Tables;
import edu.ccrm.gui.components.Toast;
import edu.ccrm.gui.theme.Theme;

import javax.swing.Icon;
import javax.swing.JComboBox;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;

import static edu.ccrm.gui.components.ListTableModel.col;

/** Student directory: search, filter by status, add, edit, (de)activate and jump to enrollments/transcript. */
public class StudentsView extends RecordsView<Student> {

    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All statuses", "Active", "Inactive"});
    private final ModernButton toggleStatus;

    public StudentsView(AppContext ctx, Navigator nav) {
        super(ctx, nav, new ListTableModel<Student>(
                        col("ID", Integer.class, Student::getId),
                        col("Name", String.class, Student::getFullName),
                        col("Email", String.class, Student::getEmail),
                        col("Reg. No", String.class, Student::getRegNo),
                        col("Status", String.class, s -> s.getStatus().name()),
                        col("Courses", Integer.class, ctx::enrollmentCount),
                        col("GPA", String.class, s -> {
                            Double gpa = ctx.gpaOrNull(s);
                            return gpa == null ? "\u2014" : String.format("%.2f", gpa);
                        })),
                "Search by name, email, reg. no or ID",
                Icons.student(40, Theme.POWDER_BLUE_DEEP),
                "No students yet",
                "Add a student or import a CSV from Data & Backups.");

        Tables.width(table, 0, 70);
        Tables.width(table, 4, 120);
        Tables.width(table, 5, 90);
        Tables.width(table, 6, 90);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setMinWidth(110);
        Tables.pill(table, 4, Badges::status);
        Tables.onDoubleClick(table, () -> {
            if (selected() != null) {
                edit(selected());
            }
        });

        statusFilter.setPreferredSize(new Dimension(160, 40));
        statusFilter.addActionListener(e -> applyFilter());
        filters.add(javax.swing.Box.createHorizontalStrut(10));
        filters.add(statusFilter);

        toggleStatus = selectionAction("Deactivate", null, ModernButton.Variant.DANGER, this::toggleStatus);
        selectionAction("Transcript", Icons.transcript(16, Theme.INK), ModernButton.Variant.GHOST, nav::showTranscript);
        selectionAction("Enrollments", Icons.enrollment(16, Theme.INK), ModernButton.Variant.GHOST, nav::showEnrollments);
        selectionAction("Edit", Icons.edit(16, Theme.INK), ModernButton.Variant.SECONDARY, this::edit);
        action("Add student", Icons.plus(16, Theme.INK), ModernButton.Variant.PRIMARY, this::add);
    }

    @Override
    public String id() {
        return Navigator.STUDENTS;
    }

    @Override
    public String title() {
        return "Students";
    }

    @Override
    public String subtitle() {
        return "Manage student profiles, status and academic standing";
    }

    @Override
    public Icon icon(int size, Color color) {
        return Icons.student(size, color);
    }

    @Override
    protected String noun() {
        return "student";
    }

    @Override
    protected List<Student> load() {
        return ctx.students().getAllStudents();
    }

    @Override
    protected boolean matches(Student s, String q) {
        return contains(s.getFullName(), q) || contains(s.getEmail(), q)
                || contains(s.getRegNo(), q) || String.valueOf(s.getId()).equals(q);
    }

    @Override
    protected boolean passesFilters(Student s) {
        int f = statusFilter.getSelectedIndex();
        return f == 0 || (f == 1) == (s.getStatus() == StudentStatus.ACTIVE);
    }

    @Override
    protected void onSelectionChanged(Student s) {
        if (toggleStatus != null) {
            boolean inactive = s != null && s.getStatus() == StudentStatus.INACTIVE;
            toggleStatus.setText(inactive ? "Reactivate" : "Deactivate");
        }
    }

    public void add() {
        FormDialog form = new FormDialog(this, "Add student", "Create a new student record",
                Icons.student(22, Theme.PEACH_DEEP), "Add student");
        ModernTextField id = form.addField("Student ID", new ModernTextField("e.g. " + nextId()));
        ModernTextField name = form.addField("Full name", new ModernTextField("e.g. Priya Sharma"));
        ModernTextField email = form.addField("Email", new ModernTextField("name@university.edu"));
        ModernTextField reg = form.addField("Registration number", new ModernTextField("e.g. 24BCE10001"));
        id.setText(String.valueOf(nextId()));
        form.setSubmitAction(() -> {
            int sid = FormDialog.requireInt("Student ID", id.getText());
            Student s = new Student(sid,
                    FormDialog.requireText("Full name", name.getText()),
                    FormDialog.requireEmail(email.getText()),
                    FormDialog.requireText("Registration number", reg.getText()));
            if (!ctx.students().addStudent(s)) {
                return "A student with ID " + sid + " already exists.";
            }
            ctx.log("Added student " + s.getFullName() + " (ID " + sid + ")");
            ctx.markChanged();
            select(s);
            Toast.show(this, "Student " + s.getFullName() + " added.", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }

    private int nextId() {
        int max = 0;
        for (Student s : ctx.students().getAllStudents()) {
            max = Math.max(max, s.getId());
        }
        return max + 1;
    }

    private void edit(Student s) {
        FormDialog form = new FormDialog(this, "Edit student", "ID " + s.getId() + " \u2022 " + s.getRegNo(),
                Icons.edit(22, Theme.PEACH_DEEP), "Save changes");
        ModernTextField name = form.addField("Full name", new ModernTextField());
        ModernTextField email = form.addField("Email", new ModernTextField());
        ModernTextField reg = form.addField("Registration number", new ModernTextField());
        JComboBox<StudentStatus> status = form.addField("Status", new JComboBox<>(StudentStatus.values()));
        name.setText(s.getFullName());
        email.setText(s.getEmail());
        reg.setText(s.getRegNo());
        status.setSelectedItem(s.getStatus());
        form.setSubmitAction(() -> {
            String n = FormDialog.requireText("Full name", name.getText());
            String e = FormDialog.requireEmail(email.getText());
            String r = FormDialog.requireText("Registration number", reg.getText());
            s.setFullName(n);
            s.setEmail(e);
            s.setRegNo(r);
            s.setStatus((StudentStatus) status.getSelectedItem());
            ctx.students().updateStudent(s);
            ctx.log("Updated student " + n + " (ID " + s.getId() + ")");
            ctx.markChanged();
            Toast.show(this, "Changes saved for " + n + ".", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }

    private void toggleStatus(Student s) {
        if (s.getStatus() == StudentStatus.ACTIVE) {
            if (!Dialogs.confirm(this, "Deactivate " + s.getFullName() + "?",
                    "Inactive students keep their records and grades but can't be enrolled in new courses. "
                            + "You can reactivate them at any time.", "Deactivate", true)) {
                return;
            }
            ctx.students().deactivateStudent(s.getId());
            ctx.log("Deactivated student " + s.getFullName());
            Toast.show(this, s.getFullName() + " is now inactive.", Toast.Kind.INFO);
        } else {
            s.setStatus(StudentStatus.ACTIVE);
            ctx.students().updateStudent(s);
            ctx.log("Reactivated student " + s.getFullName());
            Toast.show(this, s.getFullName() + " is active again.", Toast.Kind.SUCCESS);
        }
        ctx.markChanged();
    }
}
