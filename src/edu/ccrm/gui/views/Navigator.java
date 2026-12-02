package edu.ccrm.gui.views;

import edu.ccrm.domain.Student;

/** Lets a view move the user to another screen without knowing about the main frame. */
public interface Navigator {
    String DASHBOARD = "dashboard";
    String STUDENTS = "students";
    String INSTRUCTORS = "instructors";
    String COURSES = "courses";
    String ENROLLMENTS = "enrollments";
    String TRANSCRIPTS = "transcripts";
    String DATA = "data";

    void show(String viewId);

    void showEnrollments(Student student);

    void showTranscript(Student student);

    /** Opens the "add" dialog of a view, e.g. {@code addRecord(STUDENTS)}. */
    void addRecord(String viewId);

    /** Saves everything (shows a toast with the result). */
    void saveAll();
}
