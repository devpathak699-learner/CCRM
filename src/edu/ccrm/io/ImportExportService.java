package edu.ccrm.io;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Instructor;
import edu.ccrm.domain.Student;
import java.io.IOException;
import java.util.List;

/**
 * CSV import/export. Import methods return the number of records added;
 * malformed or duplicate lines are skipped with a warning.
 * An IOException means the file itself could not be read or written.
 */
public interface ImportExportService {
    int importStudents(String filePath) throws IOException;
    void exportStudents(String filePath, List<Student> students) throws IOException;
    int importInstructors(String filePath) throws IOException;
    void exportInstructors(String filePath, List<Instructor> instructors) throws IOException;
    int importCourses(String filePath) throws IOException;
    void exportCourses(String filePath, List<Course> courses) throws IOException;

    /** Imports {@code studentId,courseCode,grade} lines (grade may be empty). Students and courses must be loaded first. */
    int importEnrollments(String filePath) throws IOException;
    void exportEnrollments(String filePath, List<Enrollment> enrollments) throws IOException;
}
