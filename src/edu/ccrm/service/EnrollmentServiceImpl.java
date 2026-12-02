package edu.ccrm.service;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Enrollment;
import edu.ccrm.domain.Student;
import edu.ccrm.domain.Grade;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class EnrollmentServiceImpl implements EnrollmentService {
    private List<Enrollment> enrollments;

    public EnrollmentServiceImpl() {
        this.enrollments = new ArrayList<>();
    }

    private Enrollment findEnrollment(Student student, Course course) {
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getStudent().equals(student) && enrollment.getCourse().equals(course)) {
                return enrollment;
            }
        }
        return null;
    }

    @Override
    public boolean enrollStudent(Student student, Course course) {
        if (findEnrollment(student, course) != null) {
            return false;
        }
        // A new enrollment has no grade (null) until one is recorded.
        enrollments.add(new Enrollment(student, course, null));
        return true;
    }

    @Override
    public boolean unenrollStudent(Student student, Course course) {
        return enrollments.removeIf(e -> e.getStudent().equals(student) && e.getCourse().equals(course));
    }

    @Override
    public boolean recordGrade(Student student, Course course, Grade grade) {
        Enrollment enrollment = findEnrollment(student, course);
        if (enrollment == null) {
            return false;
        }
        enrollment.setGrade(grade);
        return true;
    }

    @Override
    public double calculateGPA(Student student) {
        double totalGradePoints = 0;
        int totalCredits = 0;

        for (Enrollment enrollment : getEnrollmentsByStudent(student)) {
            if (enrollment.getGrade() == null) {
                continue; // not graded yet
            }
            totalGradePoints += enrollment.getGrade().getGradePoint() * enrollment.getCourse().getCredits();
            totalCredits += enrollment.getCourse().getCredits();
        }

        return totalCredits == 0 ? 0 : totalGradePoints / totalCredits;
    }

    @Override
    public List<Enrollment> getEnrollmentsByStudent(Student student) {
        return enrollments.stream()
                .filter(e -> e.getStudent().equals(student))
                .collect(Collectors.toList());
    }

    @Override
    public List<Enrollment> getAllEnrollments() {
        return new ArrayList<>(enrollments);
    }
}
