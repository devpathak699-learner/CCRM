package edu.ccrm.service;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Student;
import edu.ccrm.domain.Grade;
import java.util.List;

public interface EnrollmentService {
    /** Enrolls the student. Returns false if the student is already enrolled in the course. */
    boolean enrollStudent(Student student, Course course);
    /** Returns false if the student was not enrolled in the course. */
    boolean unenrollStudent(Student student, Course course);
    /** Returns false if the student is not enrolled in the course. */
    boolean recordGrade(Student student, Course course, Grade grade);
    /** GPA over graded courses only; ungraded enrollments are ignored. */
    double calculateGPA(Student student);
    List<Enrollment> getEnrollmentsByStudent(Student student);
    List<Enrollment> getAllEnrollments();
}
