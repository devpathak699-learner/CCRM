package edu.ccrm.gui.views;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Instructor;
import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.FormDialog;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ListTableModel;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.ModernTextField;
import edu.ccrm.gui.components.Tables;
import edu.ccrm.gui.components.Toast;
import edu.ccrm.gui.theme.Theme;

import javax.swing.Icon;
import java.awt.Color;
import java.util.List;
import java.util.stream.Collectors;

import static edu.ccrm.gui.components.ListTableModel.col;

/** Faculty directory with the courses each instructor teaches. */
public class InstructorsView extends RecordsView<Instructor> {

    public InstructorsView(AppContext ctx, Navigator nav) {
        super(ctx, nav, new ListTableModel<Instructor>(
                        col("ID", Integer.class, Instructor::getId),
                        col("Name", String.class, Instructor::getFullName),
                        col("Email", String.class, Instructor::getEmail),
                        col("Courses", Integer.class, i -> coursesOf(ctx, i).size()),
                        col("Teaching", String.class, i -> {
                            String codes = coursesOf(ctx, i).stream().map(Course::getCode).collect(Collectors.joining(", "));
                            return codes.isEmpty() ? "\u2014" : codes;
                        })),
                "Search by name, email or ID",
                Icons.instructor(40, Theme.POWDER_BLUE_DEEP),
                "No instructors yet",
                "Add an instructor so courses can be assigned to them.");

        Tables.width(table, 0, 70);
        Tables.width(table, 3, 90);
        Tables.onDoubleClick(table, () -> {
            if (selected() != null) {
                edit(selected());
            }
        });
        selectionAction("Edit", Icons.edit(16, Theme.INK), ModernButton.Variant.SECONDARY, this::edit);
        action("Add instructor", Icons.plus(16, Theme.INK), ModernButton.Variant.PRIMARY, this::add);
    }

    private static List<Course> coursesOf(AppContext ctx, Instructor i) {
        return ctx.courses().getAllCourses().stream()
                .filter(c -> c.getInstructor() != null && c.getInstructor().getId() == i.getId())
                .collect(Collectors.toList());
    }

    @Override
    public String id() {
        return Navigator.INSTRUCTORS;
    }

    @Override
    public String title() {
        return "Instructors";
    }

    @Override
    public String subtitle() {
        return "Faculty members and the courses they teach";
    }

    @Override
    public Icon icon(int size, Color color) {
        return Icons.instructor(size, color);
    }

    @Override
    protected String noun() {
        return "instructor";
    }

    @Override
    protected List<Instructor> load() {
        return ctx.instructors().getAllInstructors();
    }

    @Override
    protected boolean matches(Instructor i, String q) {
        return contains(i.getFullName(), q) || contains(i.getEmail(), q) || String.valueOf(i.getId()).equals(q);
    }

    public void add() {
        FormDialog form = new FormDialog(this, "Add instructor", "Create a new faculty record",
                Icons.instructor(22, Theme.PEACH_DEEP), "Add instructor");
        ModernTextField id = form.addField("Instructor ID", new ModernTextField());
        ModernTextField name = form.addField("Full name", new ModernTextField("e.g. Dr. Grace Hopper"));
        ModernTextField email = form.addField("Email", new ModernTextField("name@university.edu"));
        id.setText(String.valueOf(nextId()));
        form.setSubmitAction(() -> {
            int iid = FormDialog.requireInt("Instructor ID", id.getText());
            Instructor i = new Instructor(iid,
                    FormDialog.requireText("Full name", name.getText()),
                    FormDialog.requireEmail(email.getText()));
            if (!ctx.instructors().addInstructor(i)) {
                return "An instructor with ID " + iid + " already exists.";
            }
            ctx.log("Added instructor " + i.getFullName() + " (ID " + iid + ")");
            ctx.markChanged();
            select(i);
            Toast.show(this, "Instructor " + i.getFullName() + " added.", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }

    private int nextId() {
        int max = 100;
        for (Instructor i : ctx.instructors().getAllInstructors()) {
            max = Math.max(max, i.getId());
        }
        return max + 1;
    }

    private void edit(Instructor i) {
        FormDialog form = new FormDialog(this, "Edit instructor", "ID " + i.getId(),
                Icons.edit(22, Theme.PEACH_DEEP), "Save changes");
        ModernTextField name = form.addField("Full name", new ModernTextField());
        ModernTextField email = form.addField("Email", new ModernTextField());
        name.setText(i.getFullName());
        email.setText(i.getEmail());
        form.setSubmitAction(() -> {
            String n = FormDialog.requireText("Full name", name.getText());
            String e = FormDialog.requireEmail(email.getText());
            i.setFullName(n);
            i.setEmail(e);
            ctx.log("Updated instructor " + n + " (ID " + i.getId() + ")");
            ctx.markChanged();
            Toast.show(this, "Changes saved for " + n + ".", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }
}
