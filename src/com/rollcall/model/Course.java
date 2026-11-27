package com.rollcall.model;

/**
 * Represents an academic course/subject.
 */
public class Course implements Identifiable<String>, Persistable {
    private static final long serialVersionUID = 1L;

    private final String code;
    private String name;
    private String department;
    private int semester;
    private String facultyName;
    private int totalSessions;

    public Course(String code, String name, String department, int semester, String facultyName) {
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.department = department == null ? "CSE" : department.trim();
        this.semester = semester;
        this.facultyName = facultyName == null ? "Faculty" : facultyName.trim();
        this.totalSessions = 0;
    }

    @Override
    public String getId() {
        return code;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDepartment() {
        return department;
    }

    public int getSemester() {
        return semester;
    }

    public String getFacultyName() {
        return facultyName;
    }

    public int getTotalSessions() {
        return totalSessions;
    }

    public void incrementSessions() {
        this.totalSessions++;
    }

    public void setTotalSessions(int totalSessions) {
        this.totalSessions = Math.max(0, totalSessions);
    }

    @Override
    public String serializeLine() {
        return "COURSE|" + code + "|" + name + "|" + department + "|" + semester + "|" + facultyName + "|" + totalSessions;
    }
}
