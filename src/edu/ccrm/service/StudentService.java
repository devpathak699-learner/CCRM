package edu.ccrm.service;

import edu.ccrm.domain.Student;
import java.util.List;

public interface StudentService {
    /** Adds the student. Returns false (and adds nothing) if a student with the same ID already exists. */
    boolean addStudent(Student student);
    Student getStudentById(int id);
    List<Student> getAllStudents();
    void updateStudent(Student student);
    /** Returns false if no student with this ID exists. */
    boolean deactivateStudent(int id);
}
