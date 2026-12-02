package edu.ccrm.gui.views;

import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Student;
import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.Dialogs;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ListTableModel;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.PillLabel;
import edu.ccrm.gui.components.RoundedPanel;
import edu.ccrm.gui.components.Tables;
import edu.ccrm.gui.components.Toast;
import edu.ccrm.gui.components.Ui;
import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.print.PrinterException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static edu.ccrm.gui.components.ListTableModel.col;

/** Formatted academic transcript with export to text (NIO.2), copy (AWT clipboard) and print (AWT printing). */
public class TranscriptsView extends View {

    private final StudentPicker picker = new StudentPicker();
    private final ListTableModel<Enrollment> model = new ListTableModel<>(
            col("Code", String.class, e -> e.getCourse().getCode()),
            col("Course title", String.class, e -> e.getCourse().getTitle()),
            col("Semester", String.class, e -> e.getCourse().getSemester().name()),
            col("Credits", Integer.class, e -> e.getCourse().getCredits()),
            col("Grade", String.class, e -> e.getGrade() == null ? "Pending" : e.getGrade().name()));
    private final JTable table = Tables.create(model);

    private final JLabel name = Ui.label(" ", Theme.H1, Theme.INK);
    private final JLabel idLine = Ui.label(" ", Theme.BODY, Theme.INK_MUTED);
    private final PillLabel status = new PillLabel();
    private final JLabel generated = Ui.label(" ", Theme.SMALL, Theme.INK_FAINT);
    private final JLabel gpa = Ui.label("\u2014", Theme.STAT, Theme.PEACH_DEEP);
    private final JLabel attempted = Ui.label("0", Theme.H2, Theme.INK);
    private final JLabel earned = Ui.label("0", Theme.H2, Theme.INK);
    private final PillLabel standing = new PillLabel();

    private final CardLayout cards = new CardLayout();
    private final JPanel detail = new JPanel(cards);

    public TranscriptsView(AppContext ctx, Navigator nav) {
        super(ctx, nav);

        Tables.width(table, 0, 80);
        Tables.width(table, 2, 104);
        Tables.width(table, 3, 100);
        Tables.width(table, 4, 104);
        table.getColumnModel().getColumn(1).setPreferredWidth(300);
        Tables.pill(table, 2, Badges::semester);
        Tables.pill(table, 4, Badges::grade);

        ModernButton export = new ModernButton("Export .txt", Icons.download(16, Theme.INK), ModernButton.Variant.PRIMARY);
        ModernButton copy = new ModernButton("Copy", Icons.transcript(16, Theme.INK), ModernButton.Variant.SECONDARY);
        ModernButton print = new ModernButton("Print", Icons.printer(16, Theme.INK), ModernButton.Variant.GHOST);
        for (ModernButton b : new ModernButton[]{export, copy, print}) {
            b.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        }
        export.addActionListener(e -> exportTranscript());
        copy.addActionListener(e -> copyTranscript());
        print.addActionListener(e -> printTranscript());

        // "Paper" card styled like an official document.
        RoundedPanel paper = new RoundedPanel(new BorderLayout(0, 18));
        paper.setPadding(24, 28, 20, 28);

        JPanel letterhead = new JPanel(new BorderLayout());
        letterhead.setOpaque(false);
        letterhead.add(Ui.stack(2,
                Ui.label("ACADEMIC TRANSCRIPT", Theme.SMALL_BOLD, Theme.PEACH_DEEP),
                Ui.label("Official record", Theme.SMALL, Theme.INK_MUTED)), BorderLayout.WEST);
        letterhead.add(Ui.rowRight(10, print, copy, export), BorderLayout.EAST);

        JPanel identity = new JPanel(new BorderLayout());
        identity.setOpaque(false);
        identity.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.DIVIDER),
                BorderFactory.createEmptyBorder(16, 0, 16, 0)));
        identity.add(Ui.stack(4, name, idLine, Ui.row(10, status, standing, generated)), BorderLayout.CENTER);

        JPanel summary = new JPanel(new GridLayout(1, 3, 12, 0));
        summary.setOpaque(false);
        summary.add(summaryTile("Cumulative GPA", gpa, Theme.PEACH_LIGHT));
        summary.add(summaryTile("Credits attempted", attempted, Theme.POWDER_BLUE_SOFT));
        summary.add(summaryTile("Credits graded", earned, Theme.POWDER_BLUE_SOFT));
        identity.add(summary, BorderLayout.SOUTH);
        summary.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        top.add(letterhead, BorderLayout.NORTH);
        top.add(identity, BorderLayout.CENTER);

        paper.add(top, BorderLayout.NORTH);
        paper.add(Tables.withEmptyState(table, Icons.course(40, Theme.POWDER_BLUE_DEEP),
                "No courses on record", "Enroll this student in courses to build their transcript."), BorderLayout.CENTER);
        paper.add(Ui.label("GPA is credit-weighted over graded courses only. S=10, A=9, B=8, C=7, D=6, F=0.",
                Theme.SMALL, Theme.INK_FAINT), BorderLayout.SOUTH);

        detail.setOpaque(false);
        detail.add(placeholder(), "empty");
        detail.add(paper, "student");

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(picker, BorderLayout.WEST);
        body.add(detail, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        picker.setOnSelect(s -> showStudent());
        showStudent();
    }

    private static JComponent summaryTile(String label, JLabel value, Color tint) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(), tint, 14, false);
        p.setOutline(null);
        p.setPadding(10, 16, 10, 16);
        p.add(Ui.stack(2, Ui.label(label.toUpperCase(), Theme.SMALL_BOLD, Theme.INK_MUTED), value));
        return p;
    }

    private static JComponent placeholder() {
        RoundedPanel p = new RoundedPanel(new GridBagLayout());
        JPanel text = Ui.stack(6, new JLabel(Icons.transcript(44, Theme.POWDER_BLUE_DEEP)),
                Ui.label("Select a student", Theme.H2, Theme.INK),
                Ui.label("Their transcript will appear here, ready to export or print.", Theme.BODY, Theme.INK_MUTED));
        for (Component c : text.getComponents()) {
            ((JComponent) c).setAlignmentX(Component.CENTER_ALIGNMENT);
        }
        p.add(text);
        return p;
    }

    @Override
    public String id() {
        return Navigator.TRANSCRIPTS;
    }

    @Override
    public String title() {
        return "Transcripts";
    }

    @Override
    public String subtitle() {
        return "Generate, export and print academic transcripts";
    }

    @Override
    public Icon icon(int size, Color color) {
        return Icons.transcript(size, color);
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
        List<Enrollment> list = ctx.enrollments().getEnrollmentsByStudent(s);
        model.setRows(list);

        name.setText(s.getFullName());
        idLine.setText("Reg. No " + s.getRegNo() + "   \u00B7   Student ID " + s.getId() + "   \u00B7   " + s.getEmail());
        status.set(s.getStatus().name(), Badges.status(s.getStatus().name()));
        generated.setText("Generated " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")));

        int total = 0;
        int graded = 0;
        for (Enrollment e : list) {
            total += e.getCourse().getCredits();
            if (e.getGrade() != null) {
                graded += e.getCourse().getCredits();
            }
        }
        attempted.setText(String.valueOf(total));
        earned.setText(String.valueOf(graded));
        Double g = ctx.gpaOrNull(s);
        gpa.setText(g == null ? "\u2014" : String.format("%.2f", g));
        standing.set(standing(g), g == null ? new Color[]{Theme.LAVENDER, Theme.INK_MUTED}
                : g >= 7.5 ? new Color[]{Theme.PEACH_LIGHT, Theme.PEACH_DEEP}
                : g >= 6.0 ? new Color[]{Theme.POWDER_BLUE_LIGHT, Theme.POWDER_BLUE_DEEP.darker()}
                : new Color[]{Theme.DANGER_LIGHT, Theme.DANGER});
    }

    private static String standing(Double gpa) {
        if (gpa == null) {
            return "Not graded";
        }
        if (gpa >= 9.0) {
            return "Distinction";
        }
        if (gpa >= 7.5) {
            return "First class";
        }
        if (gpa >= 6.0) {
            return "Good standing";
        }
        return "Probation";
    }

    private String transcriptText(Student s) {
        return ctx.transcripts().generateTranscript(s).trim() + System.lineSeparator()
                + "Generated by CCRM on " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                + System.lineSeparator();
    }

    /** Saves the transcript as UTF-8 text using a native file dialog (AWT) and NIO.2 {@link Files#write}. */
    private void exportTranscript() {
        Student s = picker.getSelected();
        if (s == null) {
            return;
        }
        FileDialog dialog = new FileDialog((Frame) javax.swing.SwingUtilities.getWindowAncestor(this),
                "Export transcript", FileDialog.SAVE);
        dialog.setFile(s.getRegNo().replaceAll("[^A-Za-z0-9_-]", "_") + "_transcript.txt");
        dialog.setVisible(true);
        if (dialog.getFile() == null) {
            return;
        }
        Path target = Paths.get(dialog.getDirectory(), dialog.getFile());
        try {
            Files.write(target, transcriptText(s).getBytes(StandardCharsets.UTF_8));
            ctx.log("Exported transcript for " + s.getFullName() + " to " + target);
            Toast.show(this, "Transcript saved to " + target.getFileName() + ".", Toast.Kind.SUCCESS);
        } catch (IOException ex) {
            Dialogs.error(this, "Couldn't save transcript", ex.getMessage());
        }
    }

    /** Puts the plain-text transcript on the system clipboard (AWT datatransfer). */
    private void copyTranscript() {
        Student s = picker.getSelected();
        if (s == null) {
            return;
        }
        StringSelection selection = new StringSelection(transcriptText(s));
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
        Toast.show(this, "Transcript copied to the clipboard.", Toast.Kind.SUCCESS);
    }

    /** Prints the transcript in a monospaced layout via the AWT printing system. */
    private void printTranscript() {
        Student s = picker.getSelected();
        if (s == null) {
            return;
        }
        JTextArea text = new JTextArea(transcriptText(s));
        text.setFont(Theme.MONO.deriveFont(10f));
        try {
            if (text.print()) {
                ctx.log("Printed transcript for " + s.getFullName());
            }
        } catch (PrinterException ex) {
            Dialogs.error(this, "Printing failed", ex.getMessage());
        }
    }
}
