package edu.ccrm.service;

import edu.ccrm.domain.Instructor;
import java.util.List;

public interface InstructorService {
    /** Adds the instructor. Returns false (and adds nothing) if an instructor with the same ID already exists. */
    boolean addInstructor(Instructor instructor);
    Instructor getInstructorById(int id);
    List<Instructor> getAllInstructors();
}
