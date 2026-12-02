package edu.ccrm.gui;

import edu.ccrm.config.AppConfig;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Student;
import edu.ccrm.io.BackupService;
import edu.ccrm.io.BackupServiceImpl;
import edu.ccrm.io.ImportExportServiceImpl;
import edu.ccrm.service.CourseService;
import edu.ccrm.service.CourseServiceImpl;
import edu.ccrm.service.EnrollmentService;
import edu.ccrm.service.EnrollmentServiceImpl;
import edu.ccrm.service.InstructorService;
import edu.ccrm.service.InstructorServiceImpl;
import edu.ccrm.service.StudentService;
import edu.ccrm.service.StudentServiceImpl;
import edu.ccrm.service.TranscriptService;
import edu.ccrm.service.TranscriptServiceImpl;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The GUI's application layer. It owns the service objects, knows where the data files live,
 * tracks unsaved changes and notifies the views when data changes.
 *
 * <p>Views must always fetch services through the getters (never cache them), because
 * "Reload from disk" replaces them with fresh instances.</p>
 */
public final class AppContext {

    public static final String STUDENTS_CSV = "students.csv";
    public static final String INSTRUCTORS_CSV = "instructors.csv";
    public static final String COURSES_CSV = "courses.csv";
    public static final String ENROLLMENTS_CSV = "enrollments.csv";

    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    /** Changes the watcher reports within this window after our own save are ignored. */
    private static final long OWN_WRITE_GRACE_MS = 2500;

    private final AppConfig config = AppConfig.getInstance();
    private final BackupService backupService = new BackupServiceImpl();

    private StudentService studentService;
    private InstructorService instructorService;
    private CourseService courseService;
    private EnrollmentService enrollmentService;
    private TranscriptService transcriptService;
    private ImportExportServiceImpl importExportService;

    private final List<Runnable> changeListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<String>> logListeners = new CopyOnWriteArrayList<>();
    private final List<String> logHistory = new ArrayList<>();

    private boolean dirty;
    private volatile long lastOwnWrite;
    private LocalDateTime lastSaved;

    public AppContext() {
        resetServices();
    }

    private void resetServices() {
        studentService = new StudentServiceImpl();
        instructorService = new InstructorServiceImpl();
        courseService = new CourseServiceImpl();
        enrollmentService = new EnrollmentServiceImpl();
        transcriptService = new TranscriptServiceImpl(enrollmentService);
        importExportService = new ImportExportServiceImpl(studentService, courseService, instructorService, enrollmentService);
        importExportService.setMessageSink(msg -> log(msg.trim()));
    }

    // ---- Services ------------------------------------------------------------------

    public StudentService students() {
        return studentService;
    }

    public InstructorService instructors() {
        return instructorService;
    }

    public CourseService courses() {
        return courseService;
    }

    public EnrollmentService enrollments() {
        return enrollmentService;
    }

    public TranscriptService transcripts() {
        return transcriptService;
    }

    public ImportExportServiceImpl importExport() {
        return importExportService;
    }

    public BackupService backups() {
        return backupService;
    }

    // ---- Paths -----------------------------------------------------------------------

    public Path dataDir() {
        return Paths.get(config.getDataFolderPath()).toAbsolutePath().normalize();
    }

    public Path backupDir() {
        return Paths.get(config.getBackupFolderPath()).toAbsolutePath().normalize();
    }

    public Path dataFile(String name) {
        return dataDir().resolve(name);
    }

    // ---- Change tracking -------------------------------------------------------------

    public void addChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    /** Call after any modification made through the UI. */
    public void markChanged() {
        dirty = true;
        fireChanged();
    }

    private void fireChanged() {
        for (Runnable r : changeListeners) {
            r.run();
        }
    }

    public boolean isDirty() {
        return dirty;
    }

    public LocalDateTime getLastSaved() {
        return lastSaved;
    }

    /** Records that the app itself is about to write into the data folder (so the watcher ignores it). */
    public void markOwnWrite() {
        lastOwnWrite = System.currentTimeMillis();
    }

    /** True if a file-system change event is most likely caused by our own save. */
    public boolean isRecentOwnWrite() {
        return System.currentTimeMillis() - lastOwnWrite < OWN_WRITE_GRACE_MS;
    }

    // ---- Activity log ------------------------------------------------------------------

    public void addLogListener(Consumer<String> listener) {
        logListeners.add(listener);
    }

    public List<String> logHistory() {
        return new ArrayList<>(logHistory);
    }

    public void log(String message) {
        String line = LocalTime.now().format(LOG_TIME) + "  " + message;
        logHistory.add(line);
        for (Consumer<String> l : logListeners) {
            l.accept(line);
        }
    }

    // ---- Loading & saving --------------------------------------------------------------

    /**
     * Discards in-memory data and loads every CSV found in the data folder
     * (instructors first so courses can link to them; enrollments last).
     * Returns a short human-readable summary.
     */
    public String loadAll() throws IOException {
        resetServices();
        Path dir = dataDir();
        if (!Files.isDirectory(dir)) {
            dirty = false;
            fireChanged();
            log("Data folder not found: " + dir + " (it will be created on first save)");
            return "No data folder yet. Start adding records and press Save.";
        }
        int instructors = importIfPresent(INSTRUCTORS_CSV, Kind.INSTRUCTORS);
        int students = importIfPresent(STUDENTS_CSV, Kind.STUDENTS);
        int courses = importIfPresent(COURSES_CSV, Kind.COURSES);
        int enrollments = importIfPresent(ENROLLMENTS_CSV, Kind.ENROLLMENTS);
        dirty = false;
        fireChanged();
        String summary = String.format("Loaded %d students, %d instructors, %d courses and %d enrollments.",
                students, instructors, courses, enrollments);
        log(summary);
        return summary;
    }

    public enum Kind { STUDENTS, INSTRUCTORS, COURSES, ENROLLMENTS }

    private int importIfPresent(String fileName, Kind kind) throws IOException {
        Path file = dataFile(fileName);
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        return importFile(file, kind, false);
    }

    /** Imports one CSV file into the current data set. */
    public int importFile(Path file, Kind kind, boolean markDirty) throws IOException {
        String path = file.toString();
        int added;
        switch (kind) {
            case STUDENTS:
                added = importExportService.importStudents(path);
                break;
            case INSTRUCTORS:
                added = importExportService.importInstructors(path);
                break;
            case COURSES:
                added = importExportService.importCourses(path);
                break;
            default:
                added = importExportService.importEnrollments(path);
                break;
        }
        log("Imported " + added + " " + kind.name().toLowerCase() + " from " + file.getFileName());
        if (markDirty && added > 0) {
            markChanged();
        }
        return added;
    }

    /** Exports one entity type to an arbitrary file. */
    public void exportFile(Path file, Kind kind) throws IOException {
        String path = file.toString();
        switch (kind) {
            case STUDENTS:
                importExportService.exportStudents(path, studentService.getAllStudents());
                break;
            case INSTRUCTORS:
                importExportService.exportInstructors(path, instructorService.getAllInstructors());
                break;
            case COURSES:
                importExportService.exportCourses(path, courseService.getAllCourses());
                break;
            default:
                importExportService.exportEnrollments(path, enrollmentService.getAllEnrollments());
                break;
        }
        log("Exported " + kind.name().toLowerCase() + " to " + file);
    }

    /**
     * Saves everything to the data folder. Each file is written to a temporary file first and then
     * moved over the original, so a crash mid-save never leaves a half-written CSV behind.
     */
    public void saveAll() throws IOException {
        Path dir = dataDir();
        Files.createDirectories(dir);
        lastOwnWrite = System.currentTimeMillis();
        writeAtomically(dir.resolve(INSTRUCTORS_CSV), Kind.INSTRUCTORS);
        writeAtomically(dir.resolve(STUDENTS_CSV), Kind.STUDENTS);
        writeAtomically(dir.resolve(COURSES_CSV), Kind.COURSES);
        writeAtomically(dir.resolve(ENROLLMENTS_CSV), Kind.ENROLLMENTS);
        lastOwnWrite = System.currentTimeMillis();
        dirty = false;
        lastSaved = LocalDateTime.now();
        log("Saved all data to " + dir);
        fireChanged();
    }

    private void writeAtomically(Path target, Kind kind) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), "." + target.getFileName(), ".tmp");
        try {
            String path = temp.toString();
            switch (kind) {
                case STUDENTS:
                    importExportService.exportStudents(path, studentService.getAllStudents());
                    break;
                case INSTRUCTORS:
                    importExportService.exportInstructors(path, instructorService.getAllInstructors());
                    break;
                case COURSES:
                    importExportService.exportCourses(path, courseService.getAllCourses());
                    break;
                default:
                    importExportService.exportEnrollments(path, enrollmentService.getAllEnrollments());
                    break;
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    // ---- Convenience queries used by several views --------------------------------------

    public int enrollmentCount(Student s) {
        return enrollmentService.getEnrollmentsByStudent(s).size();
    }

    /** GPA, or null when the student has no graded courses yet. */
    public Double gpaOrNull(Student s) {
        for (Enrollment e : enrollmentService.getEnrollmentsByStudent(s)) {
            if (e.getGrade() != null) {
                return enrollmentService.calculateGPA(s);
            }
        }
        return null;
    }
}
