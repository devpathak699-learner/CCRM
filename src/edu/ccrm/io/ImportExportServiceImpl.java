package edu.ccrm.io;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Grade;
import edu.ccrm.domain.Student;
import edu.ccrm.domain.StudentStatus;
import edu.ccrm.domain.Semester;
import edu.ccrm.domain.Instructor;
import edu.ccrm.service.EnrollmentService;
import edu.ccrm.service.StudentService;
import edu.ccrm.service.CourseService;
import edu.ccrm.service.InstructorService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.function.Consumer;

/**
 * CSV import/export built on NIO.2 ({@link Files}). Files are read and written as UTF-8;
 * a UTF-8 byte-order mark (as written by Excel) is ignored.
 */
public class ImportExportServiceImpl implements ImportExportService {

    private final StudentService studentService;
    private final CourseService courseService;
    private final InstructorService instructorService;
    private final EnrollmentService enrollmentService;

    /** Where skip warnings and notes go. Defaults to the console; the GUI redirects it to its activity log. */
    private Consumer<String> messageSink = System.out::println;

    public ImportExportServiceImpl(StudentService studentService, CourseService courseService, InstructorService instructorService) {
        this(studentService, courseService, instructorService, null);
    }

    public ImportExportServiceImpl(StudentService studentService, CourseService courseService,
                                   InstructorService instructorService, EnrollmentService enrollmentService) {
        this.studentService = studentService;
        this.courseService = courseService;
        this.instructorService = instructorService;
        this.enrollmentService = enrollmentService;
    }

    public void setMessageSink(Consumer<String> messageSink) {
        this.messageSink = (messageSink == null) ? System.out::println : messageSink;
    }

    private void warn(String filePath, int lineNo, String message) {
        messageSink.accept("  Skipping " + filePath + " line " + lineNo + ": " + message);
    }

    /** Opens a UTF-8 reader. Malformed bytes are replaced instead of aborting the import. */
    private static BufferedReader openReader(String filePath) throws IOException {
        return new BufferedReader(new InputStreamReader(Files.newInputStream(Paths.get(filePath)), StandardCharsets.UTF_8));
    }

    /** Opens a UTF-8 writer, creating the parent folder if needed. */
    private static BufferedWriter openWriter(String filePath) throws IOException {
        Path path = Paths.get(filePath).toAbsolutePath();
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        return Files.newBufferedWriter(path, StandardCharsets.UTF_8);
    }

    /** Reads the next line, dropping a leading byte-order mark on the first line. */
    private static String nextLine(BufferedReader br, int lineNo) throws IOException {
        String line = br.readLine();
        if (line != null && lineNo == 0 && !line.isEmpty() && line.charAt(0) == '\uFEFF') {
            line = line.substring(1);
        }
        return line;
    }

    @Override
    public int importStudents(String filePath) throws IOException {
        int added = 0;
        int lineNo = 0;
        try (BufferedReader br = openReader(filePath)) {
            String line;
            while ((line = nextLine(br, lineNo)) != null) {
                lineNo++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                // id,fullName,email,regNo,status
                String[] data = line.split(",", -1);
                if (data.length != 5) {
                    warn(filePath, lineNo, "expected 5 fields (id,fullName,email,regNo,status)");
                    continue;
                }
                try {
                    int id = Integer.parseInt(data[0].trim());
                    StudentStatus status = StudentStatus.valueOf(data[4].trim().toUpperCase());
                    Student student = new Student(id, data[1].trim(), data[2].trim(), data[3].trim());
                    student.setStatus(status);
                    if (studentService.addStudent(student)) {
                        added++;
                    } else {
                        warn(filePath, lineNo, "a student with ID " + id + " already exists");
                    }
                } catch (IllegalArgumentException e) { // also covers NumberFormatException
                    warn(filePath, lineNo, "invalid value (" + e.getMessage() + ")");
                }
            }
        }
        return added;
    }

    @Override
    public void exportStudents(String filePath, List<Student> students) throws IOException {
        try (BufferedWriter bw = openWriter(filePath)) {
            for (Student student : students) {
                String line = String.format("%d,%s,%s,%s,%s",
                        student.getId(),
                        student.getFullName(),
                        student.getEmail(),
                        student.getRegNo(),
                        student.getStatus().name());
                bw.write(line);
                bw.newLine();
            }
        }
    }

    @Override
    public int importInstructors(String filePath) throws IOException {
        int added = 0;
        int lineNo = 0;
        try (BufferedReader br = openReader(filePath)) {
            String line;
            while ((line = nextLine(br, lineNo)) != null) {
                lineNo++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                // id,fullName,email
                String[] data = line.split(",", -1);
                if (data.length != 3) {
                    warn(filePath, lineNo, "expected 3 fields (id,fullName,email)");
                    continue;
                }
                try {
                    int id = Integer.parseInt(data[0].trim());
                    if (instructorService.addInstructor(new Instructor(id, data[1].trim(), data[2].trim()))) {
                        added++;
                    } else {
                        warn(filePath, lineNo, "an instructor with ID " + id + " already exists");
                    }
                } catch (NumberFormatException e) {
                    warn(filePath, lineNo, "invalid ID (" + e.getMessage() + ")");
                }
            }
        }
        return added;
    }

    @Override
    public void exportInstructors(String filePath, List<Instructor> instructors) throws IOException {
        try (BufferedWriter bw = openWriter(filePath)) {
            for (Instructor instructor : instructors) {
                bw.write(String.format("%d,%s,%s", instructor.getId(), instructor.getFullName(), instructor.getEmail()));
                bw.newLine();
            }
        }
    }

    @Override
    public int importCourses(String filePath) throws IOException {
        int added = 0;
        int lineNo = 0;
        try (BufferedReader br = openReader(filePath)) {
            String line;
            while ((line = nextLine(br, lineNo)) != null) {
                lineNo++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                // code,title,credits,instructorId,semester,department  (instructorId may be empty)
                String[] data = line.split(",", -1);
                if (data.length != 6) {
                    warn(filePath, lineNo, "expected 6 fields (code,title,credits,instructorId,semester,department)");
                    continue;
                }
                try {
                    String code = data[0].trim();
                    int credits = Integer.parseInt(data[2].trim());
                    Semester semester = Semester.valueOf(data[4].trim().toUpperCase());

                    Instructor instructor = null;
                    String instructorIdText = data[3].trim();
                    if (!instructorIdText.isEmpty()) {
                        int instructorId = Integer.parseInt(instructorIdText);
                        instructor = instructorService.getInstructorById(instructorId);
                        if (instructor == null) {
                            messageSink.accept("  Note: " + filePath + " line " + lineNo + ": instructor " + instructorId
                                    + " is not loaded, course " + code + " imported without an instructor."
                                    + " (Import instructors first.)");
                        }
                    }

                    Course course = new Course(code, data[1].trim(), credits, instructor, semester, data[5].trim());
                    if (courseService.addCourse(course)) {
                        added++;
                    } else {
                        warn(filePath, lineNo, "a course with code " + code + " already exists");
                    }
                } catch (IllegalArgumentException e) { // also covers NumberFormatException
                    warn(filePath, lineNo, "invalid value (" + e.getMessage() + ")");
                }
            }
        }
        return added;
    }

    @Override
    public void exportCourses(String filePath, List<Course> courses) throws IOException {
        try (BufferedWriter bw = openWriter(filePath)) {
            for (Course course : courses) {
                String instructorId = (course.getInstructor() != null) ? String.valueOf(course.getInstructor().getId()) : "";
                String line = String.format("%s,%s,%d,%s,%s,%s",
                        course.getCode(),
                        course.getTitle(),
                        course.getCredits(),
                        instructorId,
                        course.getSemester().name(),
                        course.getDepartment());
                bw.write(line);
                bw.newLine();
            }
        }
    }

    private EnrollmentService requireEnrollmentService() {
        if (enrollmentService == null) {
            throw new IllegalStateException("Enrollment import/export needs the constructor that takes an EnrollmentService");
        }
        return enrollmentService;
    }

    @Override
    public int importEnrollments(String filePath) throws IOException {
        EnrollmentService enrollments = requireEnrollmentService();
        int added = 0;
        int lineNo = 0;
        try (BufferedReader br = openReader(filePath)) {
            String line;
            while ((line = nextLine(br, lineNo)) != null) {
                lineNo++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                // studentId,courseCode,grade  (grade may be empty)
                String[] data = line.split(",", -1);
                if (data.length != 3) {
                    warn(filePath, lineNo, "expected 3 fields (studentId,courseCode,grade)");
                    continue;
                }
                try {
                    int studentId = Integer.parseInt(data[0].trim());
                    Student student = studentService.getStudentById(studentId);
                    Course course = courseService.getCourseByCode(data[1].trim());
                    if (student == null || course == null) {
                        warn(filePath, lineNo, "unknown " + (student == null ? "student " + studentId : "course " + data[1].trim()));
                        continue;
                    }
                    String gradeText = data[2].trim();
                    Grade grade = gradeText.isEmpty() ? null : Grade.valueOf(gradeText.toUpperCase());
                    if (enrollments.enrollStudent(student, course)) {
                        if (grade != null) {
                            enrollments.recordGrade(student, course, grade);
                        }
                        added++;
                    } else {
                        warn(filePath, lineNo, "student " + studentId + " is already enrolled in " + course.getCode());
                    }
                } catch (IllegalArgumentException e) { // also covers NumberFormatException
                    warn(filePath, lineNo, "invalid value (" + e.getMessage() + ")");
                }
            }
        }
        return added;
    }

    @Override
    public void exportEnrollments(String filePath, List<Enrollment> enrollments) throws IOException {
        try (BufferedWriter bw = openWriter(filePath)) {
            for (Enrollment e : enrollments) {
                bw.write(String.format("%d,%s,%s", e.getStudent().getId(), e.getCourse().getCode(),
                        e.getGrade() == null ? "" : e.getGrade().name()));
                bw.newLine();
            }
        }
    }
}
