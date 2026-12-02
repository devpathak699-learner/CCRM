package edu.ccrm.gui.views;

import edu.ccrm.gui.AppContext;
import edu.ccrm.gui.components.Dialogs;
import edu.ccrm.gui.components.Icons;
import edu.ccrm.gui.components.ListTableModel;
import edu.ccrm.gui.components.ModernButton;
import edu.ccrm.gui.components.RoundedPanel;
import edu.ccrm.gui.components.Tables;
import edu.ccrm.gui.components.Toast;
import edu.ccrm.gui.components.Ui;
import edu.ccrm.gui.theme.Theme;
import edu.ccrm.io.BackupInfo;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

import static edu.ccrm.gui.components.ListTableModel.col;

/** Save/reload, CSV import & export, timestamped backups with restore, and an activity log. */
public class DataView extends View {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss");

    private final JLabel dataPath = Ui.label(" ", Theme.BODY_BOLD, Theme.INK);
    private final JLabel saveState = Ui.label(" ", Theme.SMALL, Theme.INK_MUTED);
    private final JTextArea logArea = new JTextArea();
    private final ListTableModel<BackupInfo> backupModel = new ListTableModel<>(
            col("Backup", String.class, BackupInfo::getName),
            col("Created", String.class, b -> b.getCreated().format(WHEN)),
            col("Files", Integer.class, BackupInfo::getFileCount),
            col("Size", String.class, b -> humanSize(b.getTotalBytes())));
    private final JTable backupTable = Tables.create(backupModel);
    private final ModernButton restoreButton = new ModernButton("Restore", Icons.refresh(16, Theme.DANGER), ModernButton.Variant.DANGER);

    public DataView(AppContext ctx, Navigator nav) {
        super(ctx, nav);

        // Two independent columns: compact cards on top, the growing lists (backups, log) fill the rest.
        JPanel left = new JPanel(new BorderLayout(0, 16));
        left.setOpaque(false);
        left.add(workspaceCard(), BorderLayout.NORTH);
        left.add(backupsCard(), BorderLayout.CENTER);
        JPanel right = new JPanel(new BorderLayout(0, 16));
        right.setOpaque(false);
        right.add(importExportCard(), BorderLayout.NORTH);
        right.add(logCard(), BorderLayout.CENTER);
        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);
        grid.add(left);
        grid.add(right);
        add(grid, BorderLayout.CENTER);

        for (String line : ctx.logHistory()) {
            logArea.append(line + "\n");
        }
        ctx.addLogListener(line -> SwingUtilities.invokeLater(() -> {
            logArea.append(line + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        }));
    }

    // ---- Cards ---------------------------------------------------------------------

    private JComponent workspaceCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14));
        card.setPadding(20);
        card.add(Ui.heading("Workspace", "Records are kept in memory and saved as CSV files in the data folder"),
                BorderLayout.NORTH);

        JPanel folder = new RoundedPanel(new BorderLayout(12, 0), Theme.POWDER_BLUE_SOFT, 14, false);
        ((RoundedPanel) folder).setOutline(null);
        ((RoundedPanel) folder).setPadding(14, 16, 14, 16);
        folder.add(new JLabel(Icons.folder(28, Theme.POWDER_BLUE_DEEP)), BorderLayout.WEST);
        folder.add(Ui.stack(3, Ui.label("DATA FOLDER", Theme.SMALL_BOLD, Theme.INK_MUTED), dataPath, saveState),
                BorderLayout.CENTER);

        ModernButton save = new ModernButton("Save all", Icons.save(16, Theme.INK), ModernButton.Variant.PRIMARY);
        ModernButton reload = new ModernButton("Reload", Icons.refresh(16, Theme.INK), ModernButton.Variant.SECONDARY);
        reload.setToolTipText("Discard in-memory data and load the CSV files again");
        ModernButton open = new ModernButton("Open folder", Icons.folder(16, Theme.INK), ModernButton.Variant.GHOST);
        save.addActionListener(e -> nav.saveAll());
        reload.addActionListener(e -> reload());
        open.addActionListener(e -> openFolder(ctx.dataDir()));

        folder.setToolTipText("<html>students.csv, instructors.csv, courses.csv and enrollments.csv.<br>"
                + "Each file is written to a temporary file and then moved into place,<br>"
                + "so a crash never leaves a half-written CSV.</html>");
        card.add(folder, BorderLayout.CENTER);
        card.add(Ui.row(10, save, reload, open), BorderLayout.SOUTH);
        return card;
    }

    private JComponent importExportCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setPadding(20);
        card.add(Ui.heading("Import & export", "Merge records from CSV files or export a copy anywhere"),
                BorderLayout.NORTH);

        JPanel rows = new JPanel(new GridLayout(4, 1, 0, 0));
        rows.setOpaque(false);
        rows.add(transferRow("Students", "id, fullName, email, regNo, status", Icons.student(20, Theme.POWDER_BLUE_DEEP), AppContext.Kind.STUDENTS));
        rows.add(transferRow("Instructors", "id, fullName, email", Icons.instructor(20, Theme.LAVENDER_DEEP), AppContext.Kind.INSTRUCTORS));
        rows.add(transferRow("Courses", "code, title, credits, instructorId, semester, dept", Icons.course(20, Theme.PEACH_DEEP), AppContext.Kind.COURSES));
        rows.add(transferRow("Enrollments", "studentId, courseCode, grade", Icons.enrollment(20, Theme.SUCCESS), AppContext.Kind.ENROLLMENTS));
        card.add(rows, BorderLayout.CENTER);
        card.add(Ui.label("Import instructors before courses, and students & courses before enrollments.",
                Theme.SMALL, Theme.INK_FAINT), BorderLayout.SOUTH);
        return card;
    }

    private JComponent transferRow(String title, String columns, Icon icon, AppContext.Kind kind) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
                BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        row.add(new JLabel(icon), BorderLayout.WEST);
        row.add(Ui.stack(0, Ui.label(title, Theme.BODY_BOLD, Theme.INK), Ui.label(columns, Theme.SMALL, Theme.INK_MUTED)),
                BorderLayout.CENTER);
        ModernButton imp = new ModernButton("Import", Icons.upload(14, Theme.INK), ModernButton.Variant.GHOST);
        ModernButton exp = new ModernButton("Export", Icons.download(14, Theme.INK), ModernButton.Variant.GHOST);
        imp.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        exp.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        imp.addActionListener(e -> importCsv(kind));
        exp.addActionListener(e -> exportCsv(kind));
        row.add(Ui.rowRight(8, imp, exp), BorderLayout.EAST);
        return row;
    }

    private JComponent backupsCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setPadding(20, 20, 14, 20);

        ModernButton create = new ModernButton("Back up now", Icons.save(16, Theme.INK), ModernButton.Variant.PRIMARY);
        ModernButton open = new ModernButton("Open", Icons.folder(16, Theme.INK), ModernButton.Variant.GHOST);
        create.addActionListener(e -> createBackup());
        restoreButton.addActionListener(e -> restoreSelected());
        open.addActionListener(e -> openFolder(ctx.backupDir()));
        restoreButton.setEnabled(false);
        backupTable.getSelectionModel().addListSelectionListener(e -> restoreButton.setEnabled(backupTable.getSelectedRow() >= 0));
        restoreButton.setToolTipText("Overwrite the data folder with the selected backup");
        Tables.width(backupTable, 2, 70);
        Tables.width(backupTable, 3, 90);

        card.add(Ui.heading("Backups", "Timestamped snapshots of the data folder"), BorderLayout.NORTH);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(Ui.row(10, create, open), BorderLayout.WEST);
        footer.add(restoreButton, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        JComponent table = Tables.withEmptyState(backupTable, Icons.folder(36, Theme.POWDER_BLUE_DEEP),
                "No backups yet", "Save your data, then press \u201CBack up now\u201D.");
        JPanel frame = new JPanel(new BorderLayout());
        frame.setOpaque(false);
        frame.setBorder(BorderFactory.createLineBorder(Theme.DIVIDER));
        frame.add(table);
        card.add(frame, BorderLayout.CENTER);
        return card;
    }

    private JComponent logCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setPadding(20, 20, 14, 20);
        ModernButton clear = new ModernButton("Clear", ModernButton.Variant.GHOST);
        clear.addActionListener(e -> logArea.setText(""));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Ui.heading("Activity log", "Imports, saves, backups and skipped CSV lines"), BorderLayout.WEST);
        header.add(Ui.rowRight(0, clear), BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        logArea.setEditable(false);
        logArea.setFont(Theme.MONO);
        logArea.setForeground(Theme.INK);
        logArea.setBackground(Theme.LAVENDER_WHITE);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.DIVIDER));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    // ---- View ------------------------------------------------------------------------

    @Override
    public String id() {
        return Navigator.DATA;
    }

    @Override
    public String title() {
        return "Data & Backups";
    }

    @Override
    public String subtitle() {
        return "Save, import, export and back up your records";
    }

    @Override
    public Icon icon(int size, Color color) {
        return Icons.folder(size, color);
    }

    @Override
    public void refresh() {
        dataPath.setText(ctx.dataDir().toString());
        dataPath.setToolTipText(ctx.dataDir().toString());
        String saved = ctx.getLastSaved() == null ? "Not saved in this session" : "Last saved " + ctx.getLastSaved().format(WHEN);
        saveState.setText((ctx.isDirty() ? "Unsaved changes  \u00B7  " : "Everything saved  \u00B7  ") + saved);
        saveState.setForeground(ctx.isDirty() ? Theme.PEACH_DEEP : Theme.SUCCESS);
        loadBackups();
    }

    // ---- Actions -------------------------------------------------------------------

    private void reload() {
        if (ctx.isDirty() && !Dialogs.confirm(this, "Discard unsaved changes?",
                "Reloading replaces everything in memory with the files in the data folder. "
                        + "Changes you haven't saved will be lost.", "Reload", true)) {
            return;
        }
        try {
            Toast.show(this, ctx.loadAll(), Toast.Kind.SUCCESS);
        } catch (IOException ex) {
            Dialogs.error(this, "Couldn't load data", ex.getMessage());
        }
    }

    private Path chooseFile(String title, int mode, String suggestedName) {
        FileDialog dialog = new FileDialog((Frame) SwingUtilities.getWindowAncestor(this), title, mode);
        dialog.setDirectory(ctx.dataDir().toString());
        dialog.setFile(mode == FileDialog.LOAD ? "*.csv" : suggestedName);
        dialog.setFilenameFilter((dir, name) -> name.toLowerCase().endsWith(".csv"));
        dialog.setVisible(true);
        if (dialog.getFile() == null) {
            return null;
        }
        return Paths.get(dialog.getDirectory(), dialog.getFile());
    }

    private void importCsv(AppContext.Kind kind) {
        String noun = kind.name().toLowerCase();
        Path file = chooseFile("Import " + noun, FileDialog.LOAD, noun + ".csv");
        if (file == null) {
            return;
        }
        try {
            int added = ctx.importFile(file, kind, true);
            Toast.show(this, "Imported " + added + " " + noun + " from " + file.getFileName()
                    + (added == 0 ? ". Check the activity log for skipped lines." : "."),
                    added == 0 ? Toast.Kind.INFO : Toast.Kind.SUCCESS);
        } catch (IOException ex) {
            Dialogs.error(this, "Import failed", "Couldn't read " + file + ".\n" + ex.getMessage());
        }
    }

    private void exportCsv(AppContext.Kind kind) {
        String noun = kind.name().toLowerCase();
        Path file = chooseFile("Export " + noun, FileDialog.SAVE, noun + "_export.csv");
        if (file == null) {
            return;
        }
        if (!file.getFileName().toString().toLowerCase().endsWith(".csv")) {
            file = file.resolveSibling(file.getFileName() + ".csv");
        }
        if (file.toAbsolutePath().normalize().getParent().equals(ctx.dataDir())) {
            ctx.markOwnWrite();
        }
        try {
            ctx.exportFile(file, kind);
            Toast.show(this, "Exported " + noun + " to " + file.getFileName() + ".", Toast.Kind.SUCCESS);
        } catch (IOException ex) {
            Dialogs.error(this, "Export failed", "Couldn't write " + file + ".\n" + ex.getMessage());
        }
    }

    /** Lists backups on a background thread (walking folders can be slow on network drives). */
    private void loadBackups() {
        new SwingWorker<List<BackupInfo>, Void>() {
            @Override
            protected List<BackupInfo> doInBackground() throws IOException {
                return ctx.backups().listBackups(ctx.backupDir().toString());
            }

            @Override
            protected void done() {
                try {
                    backupModel.setRows(get());
                } catch (InterruptedException | ExecutionException ex) {
                    ctx.log("Couldn't list backups: " + rootMessage(ex));
                }
            }
        }.execute();
    }

    private void createBackup() {
        if (ctx.isDirty()) {
            int choice = Dialogs.choose(this, "Save before backing up?",
                    "Backups copy the files in the data folder, so unsaved changes wouldn't be included.",
                    "Save & back up", "Back up files only");
            if (choice < 0) {
                return;
            }
            if (choice == 0) {
                nav.saveAll();
                if (ctx.isDirty()) {
                    return; // save failed; an error was already shown
                }
            }
        }
        new SwingWorker<Path, Void>() {
            @Override
            protected Path doInBackground() throws IOException {
                return ctx.backups().createBackup(ctx.dataDir().toString(), ctx.backupDir().toString());
            }

            @Override
            protected void done() {
                try {
                    Path dir = get();
                    ctx.log("Created backup " + dir);
                    Toast.show(DataView.this, "Backup " + dir.getFileName() + " created.", Toast.Kind.SUCCESS);
                    loadBackups();
                } catch (InterruptedException | ExecutionException ex) {
                    Dialogs.error(DataView.this, "Backup failed", rootMessage(ex));
                }
            }
        }.execute();
    }

    private void restoreSelected() {
        int row = backupTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        BackupInfo backup = backupModel.getRow(backupTable.convertRowIndexToModel(row));
        if (!Dialogs.confirm(this, "Restore " + backup.getName() + "?",
                "The CSV files in the data folder will be overwritten with this backup and reloaded. "
                        + (ctx.isDirty() ? "Your unsaved changes will be lost. " : "")
                        + "Tip: create a fresh backup first if you might want to undo this.", "Restore", true)) {
            return;
        }
        ctx.markOwnWrite();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                ctx.backups().restoreBackup(backup.getPath(), ctx.dataDir().toString());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    ctx.markOwnWrite();
                    ctx.log("Restored backup " + backup.getName());
                    String summary = ctx.loadAll();
                    Toast.show(DataView.this, "Restored " + backup.getName() + ". " + summary, Toast.Kind.SUCCESS);
                } catch (InterruptedException | ExecutionException | IOException ex) {
                    Dialogs.error(DataView.this, "Restore failed", rootMessage(ex));
                }
            }
        }.execute();
    }

    /** Opens a folder in Explorer / Finder via AWT {@link Desktop}. */
    private void openFolder(Path dir) {
        try {
            Files.createDirectories(dir);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(dir.toFile());
            } else {
                Toast.show(this, "Opening folders isn't supported here. Path: " + dir, Toast.Kind.INFO);
            }
        } catch (IOException ex) {
            Dialogs.error(this, "Couldn't open folder", ex.getMessage());
        }
    }

    private static String rootMessage(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null) {
            c = c.getCause();
        }
        return c.getMessage() == null ? c.toString() : c.getMessage();
    }

    static String humanSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }
}
