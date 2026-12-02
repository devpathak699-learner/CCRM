package edu.ccrm.cli;

import edu.ccrm.config.AppConfig;
import edu.ccrm.domain.*;
import edu.ccrm.io.BackupService;
import edu.ccrm.io.BackupServiceImpl;
import edu.ccrm.io.ImportExportService;
import edu.ccrm.io.ImportExportServiceImpl;
import edu.ccrm.service.*;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Scanner;

public class CliMenu {
    private StudentService studentService;
    private CourseService courseService;
    private InstructorService instructorService;
    private EnrollmentService enrollmentService;
    private TranscriptService transcriptService;
    private ImportExportService importExportService;
    private BackupService backupService;
    private Scanner scanner;
    private AppConfig appConfig;

    /** Thrown when standard input is closed (e.g. Ctrl+Z / Ctrl+D), so the program can exit cleanly. */
    private static class InputClosedException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    public CliMenu() {
        appConfig = AppConfig.getInstance();
        studentService = new StudentServiceImpl();
        instructorService = new InstructorServiceImpl();
        courseService = new CourseServiceImpl();
        enrollmentService = new EnrollmentServiceImpl();
        transcriptService = new TranscriptServiceImpl(enrollmentService);
        importExportService = new ImportExportServiceImpl(studentService, courseService, instructorService);
        backupService = new BackupServiceImpl();
        scanner = new Scanner(System.in);
    }

    // ------------------------------------------------------------------
    // Input helpers: never crash on bad input, re-prompt instead.
    // ------------------------------------------------------------------

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new InputClosedException();
        }
        return scanner.nextLine().trim();
    }

    private String readNonEmpty(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    /** Reads a whole number, or returns null if the user leaves it blank. */
    private Integer readOptionalInt(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number, or leave blank.");
            }
        }
    }

    /** Reads a semester; if allowBlank is true, a blank answer returns null. */
    private Semester readSemester(String prompt, boolean allowBlank) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty() && allowBlank) {
                return null;
            }
            try {
                return Semester.valueOf(value.toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid semester. Choose one of: FALL, SPRING, SUMMER.");
            }
        }
    }

    private Grade readGrade(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Grade.valueOf(value.toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid grade. Choose one of: S, A, B, C, D, F.");
            }
        }
    }

    // ------------------------------------------------------------------
    // Main menu
    // ------------------------------------------------------------------

    public void start() {
        try {
            int choice;
            do {
                printMenu();
                choice = readInt("Enter your choice: ");

                switch (choice) {
                    case 1:
                        manageStudents();
                        break;
                    case 2:
                        manageCourses();
                        break;
                    case 3:
                        manageInstructors();
                        break;
                    case 4:
                        manageEnrollmentAndGrades();
                        break;
                    case 5:
                        handleFileOperations();
                        break;
                    case 6:
                        System.out.println("Exiting CCRM. Goodbye!");
                        break;
                    default:
                        System.out.println("Invalid choice. Please try again.");
                }
            } while (choice != 6);
        } catch (InputClosedException e) {
            System.out.println("\nInput closed. Exiting CCRM. Goodbye!");
        }
    }

    private void printMenu() {
        System.out.println("\n--- CCRM Main Menu ---");
        System.out.println("1. Manage Students");
        System.out.println("2. Manage Courses");
        System.out.println("3. Manage Instructors");
        System.out.println("4. Manage Enrollment & Grades");
        System.out.println("5. File Operations (Import/Export/Backup)");
        System.out.println("6. Exit");
    }

    // ------------------------------------------------------------------
    // Students
    // ------------------------------------------------------------------

    private void manageStudents() {
        int choice;
        do {
            System.out.println("\n--- Student Management ---");
            System.out.println("1. Add Student");
            System.out.println("2. List All Students");
            System.out.println("3. Update Student");
            System.out.println("4. Deactivate Student");
            System.out.println("5. Back to Main Menu");
            choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1:
                    addStudent();
                    break;
                case 2:
                    listAllStudents();
                    break;
                case 3:
                    updateStudent();
                    break;
                case 4:
                    deactivateStudent();
                    break;
                case 5:
                    System.out.println("Returning to Main Menu.");
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        } while (choice != 5);
    }

    private void addStudent() {
        int id = readInt("Enter student ID: ");
        if (studentService.getStudentById(id) != null) {
            System.out.println("A student with ID " + id + " already exists.");
            return;
        }
        String fullName = readNonEmpty("Enter student Full Name: ");
        String email = readLine("Enter student Email: ");
        String regNo = readNonEmpty("Enter student Registration Number: ");

        studentService.addStudent(new Student(id, fullName, email, regNo));
        System.out.println("Student added successfully!");
    }

    private void listAllStudents() {
        System.out.println("\n--- All Students ---");
        if (studentService.getAllStudents().isEmpty()) {
            System.out.println("No students registered.");
            return;
        }
        for (Student student : studentService.getAllStudents()) {
            System.out.println("ID: " + student.getId() + ", Name: " + student.getFullName() + ", RegNo: " + student.getRegNo() + ", Status: " + student.getStatus());
        }
    }

    private void updateStudent() {
        int id = readInt("Enter student ID to update: ");
        Student studentToUpdate = studentService.getStudentById(id);

        if (studentToUpdate == null) {
            System.out.println("Student not found.");
            return;
        }

        String newFullName = readLine("Enter new Full Name (current: " + studentToUpdate.getFullName() + ", blank to keep): ");
        if (!newFullName.isEmpty()) {
            studentToUpdate.setFullName(newFullName);
        }

        String newEmail = readLine("Enter new Email (current: " + studentToUpdate.getEmail() + ", blank to keep): ");
        if (!newEmail.isEmpty()) {
            studentToUpdate.setEmail(newEmail);
        }

        String newRegNo = readLine("Enter new Registration Number (current: " + studentToUpdate.getRegNo() + ", blank to keep): ");
        if (!newRegNo.isEmpty()) {
            studentToUpdate.setRegNo(newRegNo);
        }

        studentService.updateStudent(studentToUpdate);
        System.out.println("Student updated successfully!");
    }

    private void deactivateStudent() {
        int id = readInt("Enter student ID to deactivate: ");
        if (studentService.deactivateStudent(id)) {
            System.out.println("Student deactivated successfully!");
        } else {
            System.out.println("Student not found.");
        }
    }

    // ------------------------------------------------------------------
    // Courses
    // ------------------------------------------------------------------

    private void manageCourses() {
        int choice;
        do {
            System.out.println("\n--- Course Management ---");
            System.out.println("1. Add Course");
            System.out.println("2. List All Courses");
            System.out.println("3. Update Course");
            System.out.println("4. Assign Instructor to Course");
            System.out.println("5. Search Courses");
            System.out.println("6. Back to Main Menu");
            choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1:
                    addCourse();
                    break;
                case 2:
                    listAllCourses();
                    break;
                case 3:
                    updateCourse();
                    break;
                case 4:
                    assignInstructorToCourse();
                    break;
                case 5:
                    searchCourses();
                    break;
                case 6:
                    System.out.println("Returning to Main Menu.");
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        } while (choice != 6);
    }

    /**
     * Looks up an instructor by ID. If there is none, offers to add one on the spot.
     * Returns null if the user chooses not to add one.
     */
    private Instructor findOrCreateInstructor(int instructorId) {
        Instructor instructor = instructorService.getInstructorById(instructorId);
        if (instructor != null) {
            return instructor;
        }
        System.out.println("No instructor with ID " + instructorId + " exists.");
        String name = readLine("Enter their Full Name to add them now (blank to skip): ");
        if (name.isEmpty()) {
            return null;
        }
        String email = readLine("Enter their Email: ");
        instructor = new Instructor(instructorId, name, email);
        instructorService.addInstructor(instructor);
        System.out.println("Instructor added.");
        return instructor;
    }

    private void addCourse() {
        String code = readNonEmpty("Enter course Code: ");
        if (courseService.getCourseByCode(code) != null) {
            System.out.println("A course with code " + code + " already exists.");
            return;
        }
        String title = readNonEmpty("Enter course Title: ");
        int credits = readInt("Enter course Credits: ");
        int instructorId = readInt("Enter Instructor ID (0 if none): ");
        Instructor instructor = (instructorId == 0) ? null : findOrCreateInstructor(instructorId);
        Semester semester = readSemester("Enter Semester (FALL, SPRING, SUMMER): ", false);
        String department = readNonEmpty("Enter Department: ");

        courseService.addCourse(new Course(code, title, credits, instructor, semester, department));
        System.out.println("Course added successfully!");
    }

    private void printCourse(Course course) {
        String instructorName = (course.getInstructor() != null) ? course.getInstructor().getFullName() : "N/A";
        System.out.println("Code: " + course.getCode() + ", Title: " + course.getTitle() + ", Credits: " + course.getCredits() + ", Instructor: " + instructorName + ", Semester: " + course.getSemester() + ", Department: " + course.getDepartment());
    }

    private void listAllCourses() {
        System.out.println("\n--- All Courses ---");
        if (courseService.getAllCourses().isEmpty()) {
            System.out.println("No courses available.");
            return;
        }
        for (Course course : courseService.getAllCourses()) {
            printCourse(course);
        }
    }

    private void updateCourse() {
        String code = readLine("Enter course Code to update: ");
        Course courseToUpdate = courseService.getCourseByCode(code);

        if (courseToUpdate == null) {
            System.out.println("Course not found.");
            return;
        }

        String newTitle = readLine("Enter new Title (current: " + courseToUpdate.getTitle() + ", blank to keep): ");
        if (!newTitle.isEmpty()) {
            courseToUpdate.setTitle(newTitle);
        }

        Integer newCredits = readOptionalInt("Enter new Credits (current: " + courseToUpdate.getCredits() + ", blank to keep): ");
        if (newCredits != null) {
            courseToUpdate.setCredits(newCredits);
        }

        String newDepartment = readLine("Enter new Department (current: " + courseToUpdate.getDepartment() + ", blank to keep): ");
        if (!newDepartment.isEmpty()) {
            courseToUpdate.setDepartment(newDepartment);
        }

        courseService.updateCourse(courseToUpdate);
        System.out.println("Course updated successfully!");
    }

    private void assignInstructorToCourse() {
        String courseCode = readLine("Enter course Code: ");
        if (courseService.getCourseByCode(courseCode) == null) {
            System.out.println("Course not found.");
            return;
        }
        int instructorId = readInt("Enter Instructor ID to assign: ");
        Instructor instructor = findOrCreateInstructor(instructorId);
        if (instructor == null) {
            System.out.println("No instructor assigned.");
            return;
        }
        courseService.assignInstructor(courseCode, instructor);
        System.out.println("Instructor " + instructor.getFullName() + " assigned successfully!");
    }

    private void searchCourses() {
        String query = readLine("Enter search query (leave blank for all): ");
        query = query.isEmpty() ? null : query;

        String department = readLine("Enter Department (leave blank for all): ");
        department = department.isEmpty() ? null : department;

        Semester semester = readSemester("Enter Semester (FALL, SPRING, SUMMER, leave blank for all): ", true);

        System.out.println("\n--- Search Results ---");
        List<Course> results = courseService.searchCourses(query, department, semester);
        if (results.isEmpty()) {
            System.out.println("No courses found matching criteria.");
            return;
        }
        for (Course course : results) {
            printCourse(course);
        }
    }

    // ------------------------------------------------------------------
    // Instructors
    // ------------------------------------------------------------------

    private void manageInstructors() {
        int choice;
        do {
            System.out.println("\n--- Instructor Management ---");
            System.out.println("1. Add Instructor");
            System.out.println("2. List All Instructors");
            System.out.println("3. Back to Main Menu");
            choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1:
                    addInstructor();
                    break;
                case 2:
                    listAllInstructors();
                    break;
                case 3:
                    System.out.println("Returning to Main Menu.");
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        } while (choice != 3);
    }

    private void addInstructor() {
        int id = readInt("Enter instructor ID: ");
        if (instructorService.getInstructorById(id) != null) {
            System.out.println("An instructor with ID " + id + " already exists.");
            return;
        }
        String fullName = readNonEmpty("Enter instructor Full Name: ");
        String email = readLine("Enter instructor Email: ");
        instructorService.addInstructor(new Instructor(id, fullName, email));
        System.out.println("Instructor added successfully!");
    }

    private void listAllInstructors() {
        System.out.println("\n--- All Instructors ---");
        if (instructorService.getAllInstructors().isEmpty()) {
            System.out.println("No instructors registered.");
            return;
        }
        for (Instructor instructor : instructorService.getAllInstructors()) {
            System.out.println("ID: " + instructor.getId() + ", Name: " + instructor.getFullName() + ", Email: " + instructor.getEmail());
        }
    }

    // ------------------------------------------------------------------
    // Enrollment & grades
    // ------------------------------------------------------------------

    private void manageEnrollmentAndGrades() {
        int choice;
        do {
            System.out.println("\n--- Enrollment & Grades Management ---");
            System.out.println("1. Enroll Student in Course");
            System.out.println("2. Unenroll Student from Course");
            System.out.println("3. Record Grade");
            System.out.println("4. View Student Transcript");
            System.out.println("5. Back to Main Menu");
            choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1:
                    enrollStudentInCourse();
                    break;
                case 2:
                    unenrollStudentFromCourse();
                    break;
                case 3:
                    recordGrade();
                    break;
                case 4:
                    viewStudentTranscript();
                    break;
                case 5:
                    System.out.println("Returning to Main Menu.");
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        } while (choice != 5);
    }

    private void enrollStudentInCourse() {
        int studentId = readInt("Enter Student ID: ");
        Student student = studentService.getStudentById(studentId);
        if (student == null) {
            System.out.println("Student not found.");
            return;
        }
        if (student.getStatus() == StudentStatus.INACTIVE) {
            System.out.println("Student is INACTIVE and cannot be enrolled.");
            return;
        }
        String courseCode = readLine("Enter Course Code: ");
        Course course = courseService.getCourseByCode(courseCode);
        if (course == null) {
            System.out.println("Course not found.");
            return;
        }

        if (enrollmentService.enrollStudent(student, course)) {
            System.out.println("Student enrolled successfully!");
        } else {
            System.out.println("Student is already enrolled in " + course.getCode() + ".");
        }
    }

    private void unenrollStudentFromCourse() {
        int studentId = readInt("Enter Student ID: ");
        String courseCode = readLine("Enter Course Code: ");

        Student student = studentService.getStudentById(studentId);
        Course course = courseService.getCourseByCode(courseCode);

        if (student == null || course == null) {
            System.out.println("Student or Course not found.");
            return;
        }

        if (enrollmentService.unenrollStudent(student, course)) {
            System.out.println("Student unenrolled successfully!");
        } else {
            System.out.println("Student is not enrolled in " + course.getCode() + ".");
        }
    }

    private void recordGrade() {
        int studentId = readInt("Enter Student ID: ");
        String courseCode = readLine("Enter Course Code: ");

        Student student = studentService.getStudentById(studentId);
        Course course = courseService.getCourseByCode(courseCode);

        if (student == null || course == null) {
            System.out.println("Student or Course not found.");
            return;
        }

        Grade grade = readGrade("Enter Grade (S, A, B, C, D, F): ");
        if (enrollmentService.recordGrade(student, course, grade)) {
            System.out.println("Grade recorded successfully!");
        } else {
            System.out.println("Student is not enrolled in " + course.getCode() + ". Enroll them first.");
        }
    }

    private void viewStudentTranscript() {
        int studentId = readInt("Enter Student ID: ");
        Student student = studentService.getStudentById(studentId);

        if (student == null) {
            System.out.println("Student not found.");
            return;
        }

        System.out.println(transcriptService.generateTranscript(student));
    }

    // ------------------------------------------------------------------
    // File operations
    // ------------------------------------------------------------------

    /** Asks for a file path, using the suggested default when the user leaves it blank. */
    private String readPath(String what, String defaultPath) {
        String path = readLine("Enter file path for " + what + " (blank for " + defaultPath + "): ");
        return path.isEmpty() ? defaultPath : path;
    }

    private void runImport(String what, String path, ImportAction action) {
        try {
            int count = action.run(path);
            System.out.println("Imported " + count + " " + what + " from " + path + ".");
        } catch (IOException e) {
            System.out.println("Could not import " + what + " from " + path + ": " + e.getMessage());
        }
    }

    private void runExport(String what, String path, ExportAction action) {
        try {
            action.run(path);
            System.out.println("Exported " + what + " to " + path + ".");
        } catch (IOException e) {
            System.out.println("Could not export " + what + " to " + path + ": " + e.getMessage());
        }
    }

    private interface ImportAction {
        int run(String path) throws IOException;
    }

    private interface ExportAction {
        void run(String path) throws IOException;
    }

    private void handleFileOperations() {
        int choice;
        do {
            System.out.println("\n--- File Operations ---");
            System.out.println("1. Load All Sample Data (instructors, students, courses)");
            System.out.println("2. Import Students");
            System.out.println("3. Export Students");
            System.out.println("4. Import Instructors");
            System.out.println("5. Export Instructors");
            System.out.println("6. Import Courses");
            System.out.println("7. Export Courses");
            System.out.println("8. Create Backup");
            System.out.println("9. Back to Main Menu");
            choice = readInt("Enter your choice: ");

            String data = appConfig.getDataFolderPath();
            String studentsCsv = data + File.separator + "students.csv";
            String instructorsCsv = data + File.separator + "instructors.csv";
            String coursesCsv = data + File.separator + "courses.csv";

            switch (choice) {
                case 1:
                    // Instructors first, so courses can link to them.
                    runImport("instructors", instructorsCsv, importExportService::importInstructors);
                    runImport("students", studentsCsv, importExportService::importStudents);
                    runImport("courses", coursesCsv, importExportService::importCourses);
                    break;
                case 2:
                    runImport("students", readPath("students import", studentsCsv), importExportService::importStudents);
                    break;
                case 3:
                    runExport("students", readPath("students export", studentsCsv),
                            p -> importExportService.exportStudents(p, studentService.getAllStudents()));
                    break;
                case 4:
                    runImport("instructors", readPath("instructors import", instructorsCsv), importExportService::importInstructors);
                    break;
                case 5:
                    runExport("instructors", readPath("instructors export", instructorsCsv),
                            p -> importExportService.exportInstructors(p, instructorService.getAllInstructors()));
                    break;
                case 6:
                    runImport("courses", readPath("courses import", coursesCsv), importExportService::importCourses);
                    break;
                case 7:
                    runExport("courses", readPath("courses export", coursesCsv),
                            p -> importExportService.exportCourses(p, courseService.getAllCourses()));
                    break;
                case 8:
                    try {
                        backupService.createBackup(data, appConfig.getBackupFolderPath());
                        System.out.println("Backup created successfully!");
                    } catch (IOException e) {
                        System.out.println("Error creating backup: " + e.getMessage());
                    }
                    break;
                case 9:
                    System.out.println("Returning to Main Menu.");
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        } while (choice != 9);
    }
}
