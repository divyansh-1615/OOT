package com.rollcall.reporting;

import com.rollcall.model.AttendanceRecord;
import com.rollcall.model.Reportable;
import com.rollcall.model.Student;
import com.rollcall.service.AttendanceService;

import java.util.List;
import java.util.Map;

/**
 * Generates CSV and formatted text reports using StringBuilder and StringBuffer.
 */
public class ReportGenerator implements Reportable {
    private final AttendanceService service;

    public ReportGenerator(AttendanceService service) {
        this.service = service;
    }

    public String generateCsvReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("Date,CourseCode,RollNo,StudentName,Department,Status,MarkedBy,Remarks\n");
        Map<String, Student> studentMap = new java.util.HashMap<>();
        for (Student s : service.getAllStudents()) {
            studentMap.put(s.getRollNo(), s);
        }
        for (AttendanceRecord r : service.filterRecords(null)) {
            Student s = studentMap.get(r.getStudentRollNo());
            String name = s != null ? s.getName() : "Unknown";
            String dept = s != null ? s.getDepartment() : "-";
            sb.append(r.getDate()).append(',')
              .append(r.getCourseCode()).append(',')
              .append(r.getStudentRollNo()).append(',')
              .append('"').append(name.replace("\"", "\"\"")).append('"').append(',')
              .append(dept).append(',')
              .append(r.getStatus().name()).append(',')
              .append('"').append(r.getMarkedBy()).append('"').append(',')
              .append('"').append(r.getRemarks().replace("\"", "\"\"")).append('"')
              .append('\n');
        }
        return sb.toString();
    }

    @Override
    public String formatSummary() {
        StringBuffer buffer = new StringBuffer();
        Map<String, Object> metrics = service.getDashboardMetrics();
        buffer.append("RollCall Attendance Summary\n");
        buffer.append("Students: ").append(metrics.get("totalStudents"))
              .append(" | Courses: ").append(metrics.get("totalCourses"))
              .append(" | Records: ").append(metrics.get("totalRecords"))
              .append(" | Overall Rate: ").append(metrics.get("overallAttendanceRate")).append("%\n");

        List<Map<String, Object>> defaulters = service.getDefaulters(75.0);
        buffer.append("Defaulters (<75%): ").append(defaulters.size()).append('\n');
        for (Map<String, Object> d : defaulters) {
            buffer.append(" - ").append(d.get("rollNo")).append(" ")
                  .append(d.get("name")).append(" (")
                  .append(d.get("percentage")).append("%)\n");
        }
        return buffer.toString();
    }

    @Override
    public String toCsvRow() {
        Map<String, Object> m = service.getDashboardMetrics();
        return String.join(",",
                String.valueOf(m.get("totalStudents")),
                String.valueOf(m.get("totalCourses")),
                String.valueOf(m.get("totalRecords")),
                String.valueOf(m.get("overallAttendanceRate")));
    }
}
