package edu.ccrm.service;

import edu.ccrm.domain.Course;
import edu.ccrm.domain.Instructor;
import edu.ccrm.domain.Semester;
import java.util.List;

public interface CourseService {
    /** Adds the course. Returns false (and adds nothing) if a course with the same code already exists. */
    boolean addCourse(Course course);
    Course getCourseByCode(String code);
    List<Course> getAllCourses();
    void updateCourse(Course course);
    /** Returns false if no course with this code exists. */
    boolean assignInstructor(String courseCode, Instructor instructor);
    List<Course> searchCourses(String query, String department, Semester semester);
}
