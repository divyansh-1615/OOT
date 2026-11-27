package com.rollcall.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Student entity extending Person and implementing Identifiable, Reportable, and Persistable.
 */
public class Student extends Person implements Identifiable<String>, Reportable, Persistable {
    private static final long serialVersionUID = 1L;

    private int semester;
    private String section;
    private final Set<String> enrolledCourses;

    public Student(String rollNo, String name, String email, String department, int semester, String section) {
        super(rollNo.toUpperCase(), name, email, department);
        this.semester = semester;
        this.section = section == null ? "A" : section.trim().toUpperCase();
        this.enrolledCourses = new HashSet<>();
    }

    public String getRollNo() {
        return getId();
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        if (section != null && !section.isBlank()) {
            this.section = section.trim().toUpperCase();
        }
    }

    public Set<String> getEnrolledCourses() {
        return Collections.unmodifiableSet(enrolledCourses);
    }

    public void enrollCourse(String courseCode) {
        if (courseCode != null && !courseCode.isBlank()) {
            enrolledCourses.add(courseCode.trim().toUpperCase());
        }
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String formatSummary() {
        return String.format("%s (%s) | Sem %d-%s | %s",
                getName(), getRollNo(), semester, section, getDepartment());
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                getRollNo(),
                escapeCsv(getName()),
                escapeCsv(getEmail()),
                escapeCsv(getDepartment()),
                String.valueOf(semester),
                section);
    }

    @Override
    public String serializeLine() {
        return "STUDENT|" + getRollNo() + "|" + getName() + "|" + getEmail() + "|"
                + getDepartment() + "|" + semester + "|" + section + "|" + String.join(";", enrolledCourses);
    }

    private String escapeCsv(String val) {
        if (val.contains(",") || val.contains("\"")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}
