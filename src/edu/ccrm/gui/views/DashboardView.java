package edu.ccrm.gui.views;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Grade;
import edu.ccrm.domain.Student;
import edu.ccrm.domain.StudentStatus;
import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.BarChart;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.RoundedPanel;
import edu.ccrm.gui.components.StatCard;
import edu.ccrm.gui.components.Ui;
import edu.ccrm.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** At-a-glance overview: headline numbers, two charts, top performers and quick actions. */
public class DashboardView extends View {

    private final JLabel greeting = Ui.label(" ", Theme.H1, Theme.INK);
    private final StatCard studentsCard = new StatCard("Students", Icons.student(24, Theme.POWDER_BLUE_DEEP), Theme.POWDER_BLUE_LIGHT);
    private final StatCard instructorsCard = new StatCard("Instructors", Icons.instructor(24, Theme.LAVENDER_DEEP), Theme.LAVENDER);
    private final StatCard coursesCard = new StatCard("Courses", Icons.course(24, Theme.PEACH_DEEP), Theme.PEACH_LIGHT);
    private final StatCard enrollmentsCard = new StatCard("Enrollments", Icons.enrollment(24, Theme.SUCCESS), Theme.SUCCESS_LIGHT);
    private final BarChart departmentChart = new BarChart(Theme.PEACH, Theme.PEACH_HOVER);
    private final BarChart gradeChart = new BarChart(Theme.POWDER_BLUE, Theme.POWDER_BLUE_DEEP);
    private final JPanel leaders = new JPanel();

    public DashboardView(AppContext ctx, Navigator nav) {
        super(ctx, nav);
        departmentChart.setEmptyText("Add courses to see the department mix");
        gradeChart.setEmptyText("Grades will appear here once recorded");

        ScrollablePanel content = new ScrollablePanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        content.add(hero());
        content.add(Box.createVerticalStrut(18));

        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(studentsCard);
        stats.add(instructorsCard);
        stats.add(coursesCard);
        stats.add(enrollmentsCard);
        clickable(studentsCard, Navigator.STUDENTS);
        clickable(instructorsCard, Navigator.INSTRUCTORS);
        clickable(coursesCard, Navigator.COURSES);
        clickable(enrollmentsCard, Navigator.ENROLLMENTS);
        content.add(limitHeight(stats));
        content.add(Box.createVerticalStrut(18));

        JPanel charts = new JPanel(new GridLayout(1, 3, 16, 0));
        charts.setOpaque(false);
        charts.add(chartCard("Courses by department", "How the catalogue is spread", departmentChart));
        charts.add(chartCard("Grade distribution", "All recorded grades", gradeChart));
        charts.add(leadersCard());
        content.add(charts);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    /** Welcome banner with a powder-blue to lavender gradient and the main shortcuts. */
    private JComponent hero() {
        JPanel hero = new JPanel(new BorderLayout(20, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setPaint(new GradientPaint(0, 0, Theme.POWDER_BLUE_LIGHT, getWidth(), getHeight(), Theme.LAVENDER));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Theme.RADIUS + 4, Theme.RADIUS + 4);
                // A soft peach "sun" in the corner ties in the accent colour.
                g2.setColor(Theme.withAlpha(Theme.PEACH, 90));
                g2.fillOval(getWidth() - 150, -70, 200, 200);
                g2.setColor(Theme.withAlpha(Theme.PEACH, 60));
                g2.fillOval(getWidth() - 230, 40, 120, 120);
                g2.dispose();
            }
        };
        hero.setOpaque(false);
        hero.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"));
        hero.add(Ui.stack(6,
                Ui.label(date.toUpperCase(), Theme.SMALL_BOLD, Theme.POWDER_BLUE_DEEP.darker()),
                greeting,
                Ui.label("Here's what's happening across your campus records today.", Theme.BODY, Theme.INK_MUTED)),
                BorderLayout.CENTER);

        ModernButton addStudent = new ModernButton("Add student", Icons.plus(16, Theme.INK), ModernButton.Variant.PRIMARY);
        ModernButton addCourse = new ModernButton("New course", Icons.course(16, Theme.INK), ModernButton.Variant.GHOST);
        ModernButton enroll = new ModernButton("Enroll", Icons.enrollment(16, Theme.INK), ModernButton.Variant.GHOST);
        addStudent.addActionListener(e -> nav.addRecord(Navigator.STUDENTS));
        addCourse.addActionListener(e -> nav.addRecord(Navigator.COURSES));
        enroll.addActionListener(e -> nav.show(Navigator.ENROLLMENTS));
        JPanel actions = new JPanel(new java.awt.GridBagLayout());
        actions.setOpaque(false);
        actions.add(Ui.row(10, enroll, addCourse, addStudent));
        hero.add(actions, BorderLayout.EAST);
        return limitHeight(hero);
    }

    private void clickable(JComponent card, String viewId) {
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setToolTipText("Open " + viewId);
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                nav.show(viewId);
            }
        });
    }

    private static JComponent chartCard(String title, String subtitle, JComponent chart) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 16));
        card.setPadding(18, 20, 18, 20);
        card.add(Ui.heading(title, subtitle), BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JComponent leadersCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setPadding(18, 20, 18, 20);
        card.add(Ui.heading("Top performers", "Highest GPA among graded students"), BorderLayout.NORTH);
        leaders.setOpaque(false);
        leaders.setLayout(new BoxLayout(leaders, BoxLayout.Y_AXIS));
        card.add(leaders, BorderLayout.CENTER);
        return card;
    }

    private static <T extends JComponent> T limitHeight(T c) {
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    @Override
    public String id() {
        return Navigator.DASHBOARD;
    }

    @Override
    public String title() {
        return "Dashboard";
    }

    @Override
    public String subtitle() {
        return "Overview of students, courses and academic performance";
    }

    @Override
    public Icon icon(int size, Color color) {
        return Icons.dashboard(size, color);
    }

    @Override
    public void refresh() {
        int hour = LocalTime.now().getHour();
        greeting.setText(hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening");

        List<Student> students = ctx.students().getAllStudents();
        List<Course> courses = ctx.courses().getAllCourses();
        List<Enrollment> enrollments = ctx.enrollments().getAllEnrollments();

        long active = students.stream().filter(s -> s.getStatus() == StudentStatus.ACTIVE).count();
        long unassigned = courses.stream().filter(c -> c.getInstructor() == null).count();
        int credits = courses.stream().mapToInt(Course::getCredits).sum();
        long graded = enrollments.stream().filter(e -> e.getGrade() != null).count();

        studentsCard.setValue(String.valueOf(students.size()), active + " active");
        instructorsCard.setValue(String.valueOf(ctx.instructors().getAllInstructors().size()),
                unassigned == 0 ? "All courses staffed" : unassigned + " course" + (unassigned == 1 ? "" : "s") + " unassigned");
        coursesCard.setValue(String.valueOf(courses.size()), credits + " credits offered");
        enrollmentsCard.setValue(String.valueOf(enrollments.size()), graded + " graded");

        Map<String, Integer> byDept = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Course c : courses) {
            byDept.merge(c.getDepartment(), 1, Integer::sum);
        }
        departmentChart.setData(byDept);

        Map<String, Integer> byGrade = new LinkedHashMap<>();
        for (Grade g : Grade.values()) {
            byGrade.put(g.name() + "  (" + (int) g.getGradePoint() + ")", 0);
        }
        for (Enrollment e : enrollments) {
            if (e.getGrade() != null) {
                byGrade.merge(e.getGrade().name() + "  (" + (int) e.getGrade().getGradePoint() + ")", 1, Integer::sum);
            }
        }
        gradeChart.setData(byGrade);

        refreshLeaders(students);
        revalidate();
        repaint();
    }

    private void refreshLeaders(List<Student> students) {
        leaders.removeAll();
        List<Object[]> ranked = new ArrayList<>();
        for (Student s : students) {
            Double gpa = ctx.gpaOrNull(s);
            if (gpa != null) {
                ranked.add(new Object[]{s, gpa});
            }
        }
        ranked.sort(Comparator.comparingDouble((Object[] r) -> (Double) r[1]).reversed());
        if (ranked.isEmpty()) {
            JLabel none = Ui.label("No graded students yet", Theme.BODY, Theme.INK_FAINT);
            none.setBorder(BorderFactory.createEmptyBorder(30, 0, 0, 0));
            leaders.add(none);
        }
        int rank = 1;
        for (Object[] r : ranked.subList(0, Math.min(5, ranked.size()))) {
            Student s = (Student) r[0];
            leaders.add(leaderRow(rank++, s, (Double) r[1]));
            leaders.add(Box.createVerticalStrut(6));
        }
    }

    private JComponent leaderRow(int rank, Student s, double gpa) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        row.add(new RankBadge(rank), BorderLayout.WEST);
        row.add(Ui.stack(0, Ui.label(s.getFullName(), Theme.BODY_BOLD, Theme.INK),
                Ui.label(s.getRegNo(), Theme.SMALL, Theme.INK_MUTED)), BorderLayout.CENTER);
        JLabel score = Ui.label(String.format("%.2f", gpa), Theme.H3, Theme.PEACH_DEEP);
        row.add(score, BorderLayout.EAST);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setToolTipText("View transcript");
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                nav.showTranscript(s);
            }
        });
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    /** Numbered circle: the first place gets the peach accent. */
    private static final class RankBadge extends JComponent {
        private final int rank;

        RankBadge(int rank) {
            this.rank = rank;
            setPreferredSize(new Dimension(32, 32));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(rank == 1 ? Theme.PEACH : rank <= 3 ? Theme.POWDER_BLUE_LIGHT : Theme.LAVENDER_WHITE);
            int s = Math.min(getWidth(), getHeight());
            g2.fillOval(0, (getHeight() - s) / 2, s, s);
            g2.setFont(Theme.SMALL_BOLD);
            g2.setColor(Theme.INK);
            FontMetrics fm = g2.getFontMetrics();
            String t = String.valueOf(rank);
            g2.drawString(t, (s - fm.stringWidth(t)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Tracks the viewport width so cards reflow instead of scrolling sideways. */
    private static final class ScrollablePanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return visibleRect.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
