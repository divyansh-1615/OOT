package com.rollcall.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Immutable-key attendance record associating Student, Course, and Date (Composition/Association).
 */
public class AttendanceRecord implements Identifiable<String>, Reportable, Persistable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String studentRollNo;
    private final String courseCode;
    private final LocalDate date;
    private AttendanceStatus status;
    private String markedBy;
    private String remarks;
    private LocalDateTime updatedAt;

    public AttendanceRecord(String studentRollNo, String courseCode, LocalDate date,
                            AttendanceStatus status, String markedBy, String remarks) {
        this.studentRollNo = Objects.requireNonNull(studentRollNo).trim().toUpperCase();
        this.courseCode = Objects.requireNonNull(courseCode).trim().toUpperCase();
        this.date = Objects.requireNonNull(date);
        this.status = Objects.requireNonNull(status);
        this.markedBy = markedBy == null ? "System" : markedBy.trim();
        this.remarks = remarks == null ? "" : remarks.trim();
        this.updatedAt = LocalDateTime.now();
        this.id = this.courseCode + "::" + this.date + "::" + this.studentRollNo;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getStudentRollNo() {
        return studentRollNo;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public LocalDate getDate() {
        return date;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status, String markedBy, String remarks) {
        this.status = Objects.requireNonNull(status);
        this.markedBy = markedBy == null ? this.markedBy : markedBy.trim();
        this.remarks = remarks == null ? "" : remarks.trim();
        this.updatedAt = LocalDateTime.now();
    }

    public String getMarkedBy() {
        return markedBy;
    }

    public String getRemarks() {
        return remarks;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public String formatSummary() {
        return String.format("%s | %s | %s | %s (%s)",
                date, courseCode, studentRollNo, status.getLabel(), markedBy);
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                date.toString(),
                courseCode,
                studentRollNo,
                status.name(),
                markedBy,
                remarks.replace(",", ";"));
    }

    @Override
    public String serializeLine() {
        return "RECORD|" + studentRollNo + "|" + courseCode + "|" + date + "|"
                + status.name() + "|" + markedBy + "|" + remarks + "|"
                + updatedAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
}
