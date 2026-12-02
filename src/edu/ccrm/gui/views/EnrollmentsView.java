package edu.ccrm.gui.views;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Grade;
import edu.ccrm.domain.Student;
import edu.ccrm.domain.StudentStatus;
import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.Dialogs;
import edu.ccrm.gui.components.FormDialog;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ListTableModel;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.ModernComboBoxUI;
import edu.ccrm.gui.components.PillLabel;
import edu.ccrm.gui.components.RoundedPanel;
import edu.ccrm.gui.components.Tables;
import edu.ccrm.gui.components.Toast;
import edu.ccrm.gui.components.Ui;
import edu.ccrm.gui.theme.Theme;

import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import static edu.ccrm.gui.components.ListTableModel.col;

/** Pick a student, then enroll them in courses, record grades and watch their GPA update live. */
public class EnrollmentsView extends View {

    private static final String GRADE_HINT = "S = 10, A = 9, B = 8, C = 7, D = 6, F = 0";

    private final StudentPicker picker = new StudentPicker();
    private final ListTableModel<Enrollment> model = new ListTableModel<>(
            col("Code", String.class, e -> e.getCourse().getCode()),
            col("Course", String.class, e -> e.getCourse().getTitle()),
            col("Credits", Integer.class, e -> e.getCourse().getCredits()),
            col("Semester", String.class, e -> e.getCourse().getSemester().name()),
            col("Grade", String.class, e -> e.getGrade() == null ? "Pending" : e.getGrade().name()));
    private final JTable table = Tables.create(model);

    private final StudentPicker.Avatar avatar = new StudentPicker.Avatar(64);
    private final JLabel name = Ui.label(" ", Theme.H1, Theme.INK);
    private final JLabel meta = Ui.label(" ", Theme.BODY, Theme.INK_MUTED);
    private final PillLabel status = new PillLabel();
    private final JLabel gpa = Ui.label("\u2014", Theme.STAT, Theme.PEACH_DEEP);
    private final JLabel courses = Ui.label("0", Theme.STAT, Theme.INK);
    private final JLabel credits = Ui.label("0", Theme.STAT, Theme.INK);
    private final JLabel inactiveNote = Ui.label(" ", Theme.SMALL_BOLD, Theme.WARNING);

    private final ModernButton enrollButton;
    private final ModernButton gradeButton;
    private final ModernButton dropButton;

    private final CardLayout cards = new CardLayout();
    private final JPanel detail = new JPanel(cards);

    public EnrollmentsView(AppContext ctx, Navigator nav) {
        super(ctx, nav);

        Tables.width(table, 0, 84);
        Tables.width(table, 2, 100);
        Tables.width(table, 3, 108);
        Tables.width(table, 4, 108);
        table.getColumnModel().getColumn(1).setPreferredWidth(300);
        Tables.pill(table, 3, Badges::semester);
        Tables.pill(table, 4, Badges::grade);
        Tables.onDoubleClick(table, this::recordGrade);

        // ---- Profile header -------------------------------------------------------
        RoundedPanel profile = new RoundedPanel(new BorderLayout(18, 16));
        profile.setPadding(20, 22, 20, 22);
        profile.add(avatar, BorderLayout.WEST);
        JLabel transcriptLink = Ui.label("View transcript \u2192", Theme.SMALL_BOLD, Theme.PEACH_DEEP);
        transcriptLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        transcriptLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (picker.getSelected() != null) {
                    nav.showTranscript(picker.getSelected());
                }
            }
        });
        JPanel identity = Ui.stack(4, name, meta, Ui.row(12, status, transcriptLink, inactiveNote));
        profile.add(identity, BorderLayout.CENTER);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 12, 0));
        metrics.setOpaque(false);
        metrics.add(metric("GPA", gpa, Theme.PEACH_LIGHT));
        metrics.add(metric("Courses", courses, Theme.POWDER_BLUE_SOFT));
        metrics.add(metric("Graded credits", credits, Theme.LAVENDER_WHITE));
        profile.add(metrics, BorderLayout.SOUTH);

        // ---- Enrollment table card -------------------------------------------------
        enrollButton = new ModernButton("Enroll in course", Icons.plus(16, Theme.INK), ModernButton.Variant.PRIMARY);
        gradeButton = new ModernButton("Record grade", Icons.edit(16, Theme.INK), ModernButton.Variant.SECONDARY);
        dropButton = new ModernButton("Unenroll", ModernButton.Variant.DANGER);
        enrollButton.addActionListener(e -> enroll());
        gradeButton.addActionListener(e -> recordGrade());
        dropButton.addActionListener(e -> unenroll());

        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 12));
        tableCard.setPadding(16, 18, 12, 18);
        JPanel tableHeader = new JPanel(new BorderLayout(0, 12));
        tableHeader.setOpaque(false);
        tableHeader.add(Ui.heading("Enrolled courses", "Select a course to grade or drop it. Double-click to record a grade quickly."),
                BorderLayout.NORTH);
        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.setOpaque(false);
        buttonRow.add(Ui.row(10, enrollButton, gradeButton), BorderLayout.WEST);
        buttonRow.add(dropButton, BorderLayout.EAST);
        tableHeader.add(buttonRow, BorderLayout.CENTER);
        tableCard.add(tableHeader, BorderLayout.NORTH);
        tableCard.add(Ui.label("Grade points: " + GRADE_HINT + ". GPA is credit-weighted over graded courses.",
                Theme.SMALL, Theme.INK_FAINT), BorderLayout.SOUTH);
        tableCard.add(Tables.withEmptyState(table, Icons.course(40, Theme.POWDER_BLUE_DEEP),
                "Not enrolled in any course", "Use \u201CEnroll in course\u201D to add the first one."), BorderLayout.CENTER);

        JPanel studentDetail = new JPanel(new BorderLayout(0, 16));
        studentDetail.setOpaque(false);
        studentDetail.add(profile, BorderLayout.NORTH);
        studentDetail.add(tableCard, BorderLayout.CENTER);

        detail.setOpaque(false);
        detail.add(placeholder(), "empty");
        detail.add(studentDetail, "student");

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(picker, BorderLayout.WEST);
        body.add(detail, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        picker.setOnSelect(s -> showStudent());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        showStudent();
    }

    private static JComponent metric(String label, JLabel value, Color tint) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(), tint, 14, false);
        p.setOutline(null);
        p.setPadding(10, 16, 10, 16);
        p.add(Ui.stack(0, Ui.label(label.toUpperCase(), Theme.SMALL_BOLD, Theme.INK_MUTED), value));
        return p;
    }

    private static JComponent placeholder() {
        RoundedPanel p = new RoundedPanel(new GridBagLayout());
        JLabel icon = new JLabel(Icons.enrollment(44, Theme.POWDER_BLUE_DEEP));
        JPanel text = Ui.stack(6, icon,
                Ui.label("Select a student", Theme.H2, Theme.INK),
                Ui.label("Choose someone from the list to manage their courses and grades.", Theme.BODY, Theme.INK_MUTED));
        for (Component c : text.getComponents()) {
            ((JComponent) c).setAlignmentX(Component.CENTER_ALIGNMENT);
        }
        p.add(text);
        return p;
    }

    @Override
    public String id() {
        return Navigator.ENROLLMENTS;
    }

    @Override
    public String title() {
        return "Enrollments & Grades";
    }

    @Override
    public String subtitle() {
        return "Enroll students in courses and record their results";
    }

    @Override
    public Icon icon(int size, Color color) {
        return Icons.enrollment(size, color);
    }

    public void selectStudent(Student s) {
        picker.select(s);
    }

    @Override
    public void refresh() {
        picker.setStudents(ctx.students().getAllStudents());
        showStudent();
    }

    private void showStudent() {
        Student s = picker.getSelected();
        if (s == null) {
            cards.show(detail, "empty");
            model.setRows(new ArrayList<>());
            return;
        }
        cards.show(detail, "student");
        Enrollment selectedEnrollment = selectedEnrollment();
        List<Enrollment> list = ctx.enrollments().getEnrollmentsByStudent(s);
        model.setRows(list);
        if (selectedEnrollment != null) {
            int idx = model.indexOf(selectedEnrollment);
            if (idx >= 0) {
                int viewRow = table.convertRowIndexToView(idx);
                table.getSelectionModel().setSelectionInterval(viewRow, viewRow);
            }
        }

        avatar.setStudent(s);
        name.setText(s.getFullName());
        meta.setText(s.getRegNo() + "   \u00B7   " + s.getEmail() + "   \u00B7   ID " + s.getId());
        status.set(s.getStatus().name(), Badges.status(s.getStatus().name()));
        boolean inactive = s.getStatus() == StudentStatus.INACTIVE;
        inactiveNote.setText(inactive ? "Inactive students can't be enrolled in new courses" : " ");

        Double g = ctx.gpaOrNull(s);
        gpa.setText(g == null ? "\u2014" : String.format("%.2f", g));
        courses.setText(String.valueOf(list.size()));
        int graded = 0;
        for (Enrollment e : list) {
            if (e.getGrade() != null) {
                graded += e.getCourse().getCredits();
            }
        }
        credits.setText(String.valueOf(graded));
        updateButtons();
    }

    private Enrollment selectedEnrollment() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.getRow(table.convertRowIndexToModel(row));
    }

    private void updateButtons() {
        Student s = picker.getSelected();
        boolean hasRow = selectedEnrollment() != null;
        enrollButton.setEnabled(s != null && s.getStatus() == StudentStatus.ACTIVE);
        gradeButton.setEnabled(hasRow);
        dropButton.setEnabled(hasRow);
    }

    private void enroll() {
        Student s = picker.getSelected();
        if (s == null) {
            return;
        }
        List<Course> available = new ArrayList<>();
        List<Enrollment> current = ctx.enrollments().getEnrollmentsByStudent(s);
        for (Course c : ctx.courses().getAllCourses()) {
            boolean already = false;
            for (Enrollment e : current) {
                if (e.getCourse() == c) {
                    already = true;
                    break;
                }
            }
            if (!already) {
                available.add(c);
            }
        }
        if (available.isEmpty()) {
            Toast.show(this, ctx.courses().getAllCourses().isEmpty()
                    ? "There are no courses yet. Create one on the Courses screen first."
                    : s.getFullName() + " is already enrolled in every course.", Toast.Kind.INFO);
            return;
        }
        FormDialog form = new FormDialog(this, "Enroll " + s.getFullName(), "Choose a course to add",
                Icons.course(22, Theme.PEACH_DEEP), "Enroll");
        JComboBox<Course> course = form.addField("Course", new JComboBox<>(available.toArray(new Course[0])));
        course.setRenderer(courseRenderer());
        form.setSubmitAction(() -> {
            Course c = (Course) course.getSelectedItem();
            if (c == null) {
                return "Please choose a course.";
            }
            if (!ctx.enrollments().enrollStudent(s, c)) {
                return s.getFullName() + " is already enrolled in " + c.getCode() + ".";
            }
            ctx.log("Enrolled " + s.getFullName() + " in " + c.getCode());
            ctx.markChanged();
            Toast.show(this, s.getFullName() + " enrolled in " + c.getCode() + ".", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }

    private static ModernComboBoxUI.PaddedRenderer courseRenderer() {
        return new ModernComboBoxUI.PaddedRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Course c = (Course) value;
                String text = c == null ? "" : c.getCode() + "  \u00B7  " + c.getTitle() + "  (" + c.getCredits() + " cr, " + c.getSemester() + ")";
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        };
    }

    private void recordGrade() {
        Student s = picker.getSelected();
        Enrollment e = selectedEnrollment();
        if (s == null || e == null) {
            return;
        }
        FormDialog form = new FormDialog(this, "Record grade",
                s.getFullName() + "  \u00B7  " + e.getCourse().getCode() + " " + e.getCourse().getTitle(),
                Icons.edit(22, Theme.PEACH_DEEP), "Save grade");
        JComboBox<Grade> grade = form.addField("Grade", "Grade points: " + GRADE_HINT, new JComboBox<>(Grade.values()));
        grade.setSelectedItem(e.getGrade() == null ? Grade.A : e.getGrade());
        form.setSubmitAction(() -> {
            Grade g = (Grade) grade.getSelectedItem();
            ctx.enrollments().recordGrade(s, e.getCourse(), g);
            ctx.log("Recorded grade " + g + " for " + s.getFullName() + " in " + e.getCourse().getCode());
            ctx.markChanged();
            Double newGpa = ctx.gpaOrNull(s);
            Toast.show(this, "Grade " + g + " saved. GPA is now "
                    + (newGpa == null ? "\u2014" : String.format("%.2f", newGpa)) + ".", Toast.Kind.SUCCESS);
            return null;
        });
        form.open();
    }

    private void unenroll() {
        Student s = picker.getSelected();
        Enrollment e = selectedEnrollment();
        if (s == null || e == null) {
            return;
        }
        String extra = e.getGrade() == null ? "" : " The recorded grade (" + e.getGrade() + ") will be removed too.";
        if (!Dialogs.confirm(this, "Unenroll from " + e.getCourse().getCode() + "?",
                s.getFullName() + " will be removed from " + e.getCourse().getTitle() + "." + extra,
                "Unenroll", true)) {
            return;
        }
        ctx.enrollments().unenrollStudent(s, e.getCourse());
        ctx.log("Unenrolled " + s.getFullName() + " from " + e.getCourse().getCode());
        ctx.markChanged();
        Toast.show(this, s.getFullName() + " unenrolled from " + e.getCourse().getCode() + ".", Toast.Kind.INFO);
    }
}
