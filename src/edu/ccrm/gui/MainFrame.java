package edu.ccrm.gui;

import edu.ccrm.domain.Student;
import edu.ccrm.gui.components.Dialogs;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.PillLabel;
import edu.ccrm.gui.components.Toast;
import edu.ccrm.gui.components.Ui;
import edu.ccrm.gui.theme.InterFont;
import edu.ccrm.gui.theme.Theme;
import edu.ccrm.gui.views.CoursesView;
import edu.ccrm.gui.views.DashboardView;
import edu.ccrm.gui.views.DataView;
import edu.ccrm.gui.views.EnrollmentsView;
import edu.ccrm.gui.views.InstructorsView;
import edu.ccrm.gui.views.Navigator;
import edu.ccrm.gui.views.StudentsView;
import edu.ccrm.gui.views.TranscriptsView;
import edu.ccrm.gui.views.View;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Application window: sidebar navigation, top bar, swappable content area and status bar. */
public final class MainFrame extends JFrame implements Navigator {

    private final AppContext ctx;
    private final Map<String, View> views = new LinkedHashMap<>();
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private View current;

    private final JLabel pageTitle = Ui.label(" ", Theme.H1, Theme.INK);
    private final JLabel pageSubtitle = Ui.label(" ", Theme.BODY, Theme.INK_MUTED);
    private final PillLabel saveState = new PillLabel();
    private final JLabel statusLeft = Ui.label(" ", Theme.SMALL, Theme.INK_MUTED);
    private final JLabel statusRight = Ui.label(" ", Theme.SMALL, Theme.INK_MUTED);
    private final JPanel banner = new JPanel(new BorderLayout(12, 0));
    private final JLabel bannerText = Ui.label(" ", Theme.BODY, Theme.INK);

    private DataFolderWatcher watcher;

    public MainFrame(AppContext ctx) {
        super("CCRM \u2014 Campus Course & Records Manager");
        this.ctx = ctx;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setIconImages(appIcons());
        setMinimumSize(new Dimension(1180, 720));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1440, screen.width - 80), Math.min(900, screen.height - 80));
        setLocationRelativeTo(null);

        register(new DashboardView(ctx, this));
        register(new StudentsView(ctx, this));
        register(new InstructorsView(ctx, this));
        register(new CoursesView(ctx, this));
        register(new EnrollmentsView(ctx, this));
        register(new TranscriptsView(ctx, this));
        register(new DataView(ctx, this));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.LAVENDER_WHITE);
        root.add(sidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(topBar(), BorderLayout.NORTH);
        north.add(buildBanner(), BorderLayout.SOUTH);
        main.add(north, BorderLayout.NORTH);
        content.setOpaque(false);
        main.add(content, BorderLayout.CENTER);
        main.add(statusBar(), BorderLayout.SOUTH);
        root.add(main, BorderLayout.CENTER);
        setContentPane(root);

        installShortcuts();
        ctx.addChangeListener(this::onDataChanged);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });

        show(DASHBOARD);
    }

    private void register(View view) {
        views.put(view.id(), view);
        content.add(view, view.id());
    }

    /** Loads the data folder and starts watching it. Called once the window is visible. */
    public void loadInitialData() {
        try {
            String summary = ctx.loadAll();
            Toast.show(this, summary, Toast.Kind.SUCCESS);
        } catch (IOException ex) {
            Dialogs.error(this, "Couldn't load data", ex.getMessage());
        }
        startWatcher();
    }

    // ---- Layout -----------------------------------------------------------------------

    private JComponent sidebar() {
        JPanel side = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, Theme.POWDER_BLUE, 0, getHeight(), Theme.POWDER_BLUE_LIGHT));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        side.setPreferredSize(new Dimension(248, 0));
        side.setBorder(BorderFactory.createEmptyBorder(22, 16, 18, 16));

        // Logo
        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 6, 26, 0));
        JLabel logo = new JLabel(new javax.swing.ImageIcon(logoImage(42)));
        brand.add(logo, BorderLayout.WEST);
        brand.add(Ui.stack(0, Ui.label("CCRM", Theme.font(InterFont.Weight.BOLD, 20f), Theme.INK),
                Ui.label("Campus Records", Theme.SMALL, Theme.INK_MUTED)), BorderLayout.CENTER);
        side.add(brand, BorderLayout.NORTH);

        // Navigation
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.add(sectionLabel("OVERVIEW"));
        ButtonGroup group = new ButtonGroup();
        int index = 1;
        for (View v : views.values()) {
            if (v.id().equals(STUDENTS)) {
                nav.add(Box.createVerticalStrut(14));
                nav.add(sectionLabel("RECORDS"));
            } else if (v.id().equals(ENROLLMENTS)) {
                nav.add(Box.createVerticalStrut(14));
                nav.add(sectionLabel("ACADEMICS"));
            } else if (v.id().equals(DATA)) {
                nav.add(Box.createVerticalStrut(14));
                nav.add(sectionLabel("SYSTEM"));
            }
            NavButton b = new NavButton(v, index++);
            b.addActionListener(e -> show(v.id()));
            group.add(b);
            navButtons.put(v.id(), b);
            nav.add(b);
            nav.add(Box.createVerticalStrut(4));
        }
        side.add(nav, BorderLayout.CENTER);

        JLabel footer = Ui.label("<html>Ctrl+1\u20137 to switch screens<br>Ctrl+S to save</html>", Theme.SMALL, Theme.POWDER_BLUE_DEEP.darker());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        side.add(footer, BorderLayout.SOUTH);
        return side;
    }

    private static JComponent sectionLabel(String text) {
        JLabel l = Ui.label(text, Theme.font(InterFont.Weight.SEMIBOLD, 11f), Theme.POWDER_BLUE_DEEP.darker());
        l.setBorder(BorderFactory.createEmptyBorder(0, 12, 6, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JComponent topBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(24, 28, 18, 28));
        bar.add(Ui.stack(2, pageTitle, pageSubtitle), BorderLayout.CENTER);

        ModernButton save = new ModernButton("Save", Icons.save(16, Theme.INK), ModernButton.Variant.PRIMARY);
        save.setToolTipText("Save all records to the data folder (Ctrl+S)");
        save.addActionListener(e -> saveAll());
        JPanel right = new JPanel(new java.awt.GridBagLayout());
        right.setOpaque(false);
        right.add(Ui.row(12, saveState, save));
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JComponent buildBanner() {
        banner.setBackground(Theme.PEACH_LIGHT);
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.PEACH),
                BorderFactory.createEmptyBorder(10, 28, 10, 28)));
        banner.add(new JLabel(Icons.alert(18, Theme.PEACH_DEEP)), BorderLayout.WEST);
        banner.add(bannerText, BorderLayout.CENTER);
        ModernButton reload = new ModernButton("Reload", Icons.refresh(14, Theme.INK), ModernButton.Variant.PRIMARY);
        ModernButton dismiss = new ModernButton("Dismiss", ModernButton.Variant.GHOST);
        reload.addActionListener(e -> {
            banner.setVisible(false);
            if (ctx.isDirty() && !Dialogs.confirm(this, "Discard unsaved changes?",
                    "Reloading replaces the records in memory with the files on disk.", "Reload", true)) {
                return;
            }
            try {
                Toast.show(this, ctx.loadAll(), Toast.Kind.SUCCESS);
            } catch (IOException ex) {
                Dialogs.error(this, "Couldn't load data", ex.getMessage());
            }
        });
        dismiss.addActionListener(e -> banner.setVisible(false));
        banner.add(Ui.rowRight(8, dismiss, reload), BorderLayout.EAST);
        banner.setVisible(false);
        return banner;
    }

    private JComponent statusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.DIVIDER),
                BorderFactory.createEmptyBorder(7, 28, 7, 28)));
        bar.add(statusLeft, BorderLayout.CENTER);   // truncates with "..." when the path is long
        bar.add(statusRight, BorderLayout.EAST);
        statusRight.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 0));
        return bar;
    }

    private void installShortcuts() {
        JComponent root = getRootPane();
        int menu = Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();
        int i = 0;
        for (String id : views.keySet()) {
            KeyStroke ks = KeyStroke.getKeyStroke(KeyEvent.VK_1 + i++, menu);
            root.registerKeyboardAction(e -> show(id), ks, JComponent.WHEN_IN_FOCUSED_WINDOW);
        }
        root.registerKeyboardAction(e -> saveAll(), KeyStroke.getKeyStroke(KeyEvent.VK_S, menu),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        root.registerKeyboardAction(e -> addRecord(current.id()), KeyStroke.getKeyStroke(KeyEvent.VK_N, menu),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // ---- Navigator ---------------------------------------------------------------------

    @Override
    public void show(String viewId) {
        View v = views.get(viewId);
        if (v == null) {
            return;
        }
        current = v;
        cards.show(content, viewId);
        navButtons.get(viewId).setSelected(true);
        pageTitle.setText(v.title());
        pageSubtitle.setText(v.subtitle());
        v.refresh();
        updateChrome();
    }

    @Override
    public void showEnrollments(Student student) {
        show(ENROLLMENTS);
        ((EnrollmentsView) views.get(ENROLLMENTS)).selectStudent(student);
    }

    @Override
    public void showTranscript(Student student) {
        show(TRANSCRIPTS);
        ((TranscriptsView) views.get(TRANSCRIPTS)).selectStudent(student);
    }

    @Override
    public void addRecord(String viewId) {
        switch (viewId) {
            case STUDENTS:
                show(STUDENTS);
                ((StudentsView) views.get(STUDENTS)).add();
                break;
            case INSTRUCTORS:
                show(INSTRUCTORS);
                ((InstructorsView) views.get(INSTRUCTORS)).add();
                break;
            case COURSES:
                show(COURSES);
                ((CoursesView) views.get(COURSES)).add();
                break;
            default:
                break;
        }
    }

    @Override
    public void saveAll() {
        try {
            ctx.saveAll();
            Toast.show(this, "All changes saved to " + ctx.dataDir().getFileName() + "/", Toast.Kind.SUCCESS);
            startWatcher();
        } catch (IOException ex) {
            ctx.log("Save failed: " + ex.getMessage());
            Dialogs.error(this, "Couldn't save", "Your changes are still in memory. " + ex.getMessage());
        }
    }

    // ---- Data change handling ------------------------------------------------------------

    private void onDataChanged() {
        if (current != null) {
            current.refresh();
        }
        updateChrome();
    }

    private void updateChrome() {
        if (ctx.isDirty()) {
            saveState.set("Unsaved changes", new Color[]{Theme.PEACH_LIGHT, Theme.PEACH_DEEP});
            saveState.setIcon(Icons.alert(13, Theme.PEACH_DEEP));
        } else {
            saveState.set("All changes saved", new Color[]{Theme.SUCCESS_LIGHT, Theme.SUCCESS});
            saveState.setIcon(Icons.check(13, Theme.SUCCESS));
        }
        getRootPane().putClientProperty("Window.documentModified", ctx.isDirty());

        boolean watching = watcher != null && watcher.isRunning();
        statusLeft.setText((watching ? "\u25CF  Watching " : "\u25CB  ") + ctx.dataDir()
                + (watching ? " for outside changes" : "  (file watching off)"));
        statusLeft.setForeground(watching ? Theme.SUCCESS : Theme.INK_MUTED);
        statusRight.setText(ctx.students().getAllStudents().size() + " students   \u00B7   "
                + ctx.instructors().getAllInstructors().size() + " instructors   \u00B7   "
                + ctx.courses().getAllCourses().size() + " courses   \u00B7   "
                + ctx.enrollments().getAllEnrollments().size() + " enrollments");
    }

    /** Starts the NIO.2 watcher once the data folder exists. */
    private void startWatcher() {
        if (watcher != null && watcher.isRunning()) {
            return;
        }
        if (!Files.isDirectory(ctx.dataDir())) {
            updateChrome();
            return;
        }
        try {
            watcher = new DataFolderWatcher(ctx.dataDir(), this::onExternalChange);
            watcher.start();
            ctx.log("Watching " + ctx.dataDir() + " for changes made outside the app");
        } catch (IOException ex) {
            ctx.log("File watching unavailable: " + ex.getMessage());
        }
        updateChrome();
    }

    private void onExternalChange(Set<String> files) {
        if (ctx.isRecentOwnWrite()) {
            return;
        }
        List<String> names = new ArrayList<>(files);
        ctx.log("Detected outside change to " + String.join(", ", names));
        bannerText.setText("<html><b>" + Ui.html(String.join(", ", names)) + "</b> changed outside CCRM. "
                + "Reload to see the latest data" + (ctx.isDirty() ? " (your unsaved changes would be discarded)." : ".")
                + "</html>");
        banner.setVisible(true);
        revalidate();
    }

    private void exit() {
        if (ctx.isDirty()) {
            int choice = Dialogs.choose(this, "Save changes before closing?",
                    "You have changes that haven't been saved to the data folder yet.", "Save & close", "Close without saving");
            if (choice < 0) {
                return;
            }
            if (choice == 0) {
                saveAll();
                if (ctx.isDirty()) {
                    return; // save failed; stay open
                }
            }
        }
        if (watcher != null) {
            watcher.close();
        }
        dispose();
        System.exit(0);
    }

    // ---- Branding ------------------------------------------------------------------------

    /** Peach rounded-square logo with a powder-blue "C" mark, drawn with Java2D. */
    static BufferedImage logoImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Theme.smooth(g);
        g.setPaint(new GradientPaint(0, 0, Theme.PEACH, size, size, Theme.PEACH_PRESSED));
        g.fillRoundRect(0, 0, size, size, size / 2, size / 2);
        float stroke = Math.max(2f, size / 7f);
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.WHITE);
        int pad = Math.round(size * 0.26f);
        g.drawArc(pad, pad, size - pad * 2, size - pad * 2, 45, 270);
        g.setColor(Theme.POWDER_BLUE);
        int dot = Math.max(3, Math.round(size / 6.5f));
        g.fillOval(size - pad - dot / 2 - 1, size / 2 - dot / 2, dot, dot);
        g.dispose();
        return img;
    }

    private static List<Image> appIcons() {
        List<Image> icons = new ArrayList<>();
        for (int s : new int[]{16, 24, 32, 48, 64, 128}) {
            icons.add(logoImage(s));
        }
        return icons;
    }

    /** Sidebar item: white pill with a peach indicator when selected, soft highlight on hover. */
    private static final class NavButton extends JToggleButton {
        NavButton(View view, int index) {
            super(view.title(), view.icon(18, Theme.INK));
            setToolTipText(view.subtitle() + "  (Ctrl+" + index + ")");
            setFont(Theme.BODY);
            setForeground(Theme.INK);
            setHorizontalAlignment(LEFT);
            setIconTextGap(12);
            setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 12));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            addItemListener(e -> setFont(isSelected() ? Theme.BODY_BOLD : Theme.BODY));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            int h = getHeight();
            if (isSelected()) {
                g2.setColor(new Color(255, 255, 255, 235));
                g2.fillRoundRect(0, 0, w, h, 14, 14);
                g2.setColor(Theme.PEACH);
                g2.fillRoundRect(0, 9, 5, h - 18, 5, 5);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(255, 255, 255, 120));
                g2.fillRoundRect(0, 0, w, h, 14, 14);
            }
            if (isFocusOwner()) {
                g2.setColor(Theme.PEACH_PRESSED);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 14, 14);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
