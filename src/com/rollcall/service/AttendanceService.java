package com.rollcall.service;

import com.rollcall.model.ActivityLog;
import com.rollcall.model.AttendanceRecord;
import com.rollcall.model.AttendanceStatus;
import com.rollcall.model.Course;
import com.rollcall.model.Student;
import com.rollcall.util.AttendanceException;
import com.rollcall.util.AttendanceFilter;
import com.rollcall.util.CollectionUtils;
import com.rollcall.util.DuplicateRecordException;
import com.rollcall.util.ValidationUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Core business logic service for managing students, courses, attendance records, and analytics.
 */
public class AttendanceService {
    private final InMemoryRepository<Student, String> studentRepo = new InMemoryRepository<>();
    private final InMemoryRepository<Course, String> courseRepo = new InMemoryRepository<>();
    private final InMemoryRepository<AttendanceRecord, String> recordRepo = new InMemoryRepository<>();

    // Collections Framework: LinkedList for bounded real-time activity queue, HashSet for departments, TreeSet for sorted roll numbers
    private final LinkedList<ActivityLog> activityLogs = new LinkedList<>();
    private final Set<String> departments = new HashSet<>();
    private final TreeSet<String> sortedRollNumbers = new TreeSet<>();

    public synchronized void addStudent(Student student, String actor) throws AttendanceException {
        String roll = ValidationUtils.validateRollNo(student.getRollNo());
        if (studentRepo.findById(roll).isPresent()) {
            throw new DuplicateRecordException("Student with roll number " + roll + " already exists.");
        }
        studentRepo.save(student);
        sortedRollNumbers.add(roll);
        departments.add(student.getDepartment());
        logActivity(actor, "ADD_STUDENT", "Enrolled " + student.getName() + " (" + roll + ")", "INFO");
    }

    public synchronized boolean removeStudent(String rollNo, String actor) {
        String roll = rollNo.trim().toUpperCase();
        boolean removed = studentRepo.deleteById(roll);
        if (removed) {
            sortedRollNumbers.remove(roll);
            // Also clean up records for this student
            List<AttendanceRecord> all = recordRepo.findAll();
            for (AttendanceRecord r : all) {
                if (r.getStudentRollNo().equals(roll)) {
                    recordRepo.deleteById(r.getId());
                }
            }
            logActivity(actor, "REMOVE_STUDENT", "Removed student " + roll, "WARN");
        }
        return removed;
    }

    public synchronized void addCourse(Course course, String actor) throws AttendanceException {
        String code = ValidationUtils.validateCourseCode(course.getCode());
        if (courseRepo.findById(code).isPresent()) {
            throw new DuplicateRecordException("Course " + code + " already exists.");
        }
        courseRepo.save(course);
        departments.add(course.getDepartment());
        logActivity(actor, "ADD_COURSE", "Added course " + code + " - " + course.getName(), "INFO");
    }

    public synchronized boolean removeCourse(String code, String actor) {
        String norm = code.trim().toUpperCase();
        boolean removed = courseRepo.deleteById(norm);
        if (removed) {
            logActivity(actor, "REMOVE_COURSE", "Removed course " + norm, "WARN");
        }
        return removed;
    }

    // Method Overloading #1: Mark single attendance without remarks
    public synchronized AttendanceRecord markAttendance(String rollNo, String courseCode, LocalDate date, AttendanceStatus status)
            throws AttendanceException {
        return markAttendance(rollNo, courseCode, date, status, "System", "");
    }

    // Method Overloading #2: Mark single attendance with actor and remarks
    public synchronized AttendanceRecord markAttendance(String rollNo, String courseCode, LocalDate date,
                                                      AttendanceStatus status, String actor, String remarks)
            throws AttendanceException {
        String roll = ValidationUtils.validateRollNo(rollNo);
        String code = ValidationUtils.validateCourseCode(courseCode);

        Student student = studentRepo.findById(roll)
                .orElseThrow(() -> new AttendanceException("Student not found: " + roll));
        Course course = courseRepo.findById(code)
                .orElseThrow(() -> new AttendanceException("Course not found: " + code));

        student.enrollCourse(code);
        String recordId = code + "::" + date + "::" + roll;
        AttendanceRecord existing = recordRepo.findById(recordId).orElse(null);
        if (existing != null) {
            existing.setStatus(status, actor, remarks);
            return existing;
        }
        AttendanceRecord created = new AttendanceRecord(roll, code, date, status, actor, remarks);
        recordRepo.upsert(created);
        recalculateCourseSessions(course);
        return created;
    }

    // Method Overloading #3: Bulk mark attendance for a course session
    public synchronized int markAttendance(String courseCode, LocalDate date,
                                           Map<String, AttendanceStatus> studentStatuses, String actor)
            throws AttendanceException {
        String code = ValidationUtils.validateCourseCode(courseCode);
        Course course = courseRepo.findById(code)
                .orElseThrow(() -> new AttendanceException("Course not found: " + code));

        int count = 0;
        for (Map.Entry<String, AttendanceStatus> entry : studentStatuses.entrySet()) {
            markAttendance(entry.getKey(), code, date, entry.getValue(), actor, "");
            count++;
        }
        recalculateCourseSessions(course);
        logActivity(actor, "MARK_ATTENDANCE",
                String.format("Marked %d students for %s on %s", count, code, date), "INFO");
        return count;
    }

    private void recalculateCourseSessions(Course course) {
        Set<LocalDate> dates = new HashSet<>();
        for (AttendanceRecord r : recordRepo.findAll()) {
            if (r.getCourseCode().equals(course.getCode())) {
                dates.add(r.getDate());
            }
        }
        course.setTotalSessions(dates.size());
    }

    public synchronized List<Student> getAllStudents() {
        return CollectionUtils.filterAndSort(
                studentRepo.findAll(),
                null,
                Comparator.comparing(Student::getRollNo)
        );
    }

    public synchronized List<Student> searchStudents(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        return CollectionUtils.filterAndSort(
                studentRepo.findAll(),
                s -> q.isEmpty()
                        || s.getRollNo().toLowerCase().contains(q)
                        || s.getName().toLowerCase().contains(q)
                        || s.getDepartment().toLowerCase().contains(q),
                Comparator.comparing(Student::getRollNo)
        );
    }

    public synchronized List<Course> getAllCourses() {
        return CollectionUtils.filterAndSort(
                courseRepo.findAll(),
                null,
                Comparator.comparing(Course::getCode)
        );
    }

    public synchronized List<AttendanceRecord> filterRecords(AttendanceFilter filter) {
        List<AttendanceRecord> all = recordRepo.findAll();
        List<AttendanceRecord> out = new ArrayList<>();
        for (AttendanceRecord r : all) {
            if (filter == null || filter.test(r)) {
                out.add(r);
            }
        }
        out.sort(Comparator.comparing(AttendanceRecord::getDate).reversed()
                .thenComparing(AttendanceRecord::getCourseCode)
                .thenComparing(AttendanceRecord::getStudentRollNo));
        return out;
    }

    public synchronized Map<String, Object> getStudentAttendanceSummary(String rollNo) {
        String roll = rollNo.trim().toUpperCase();
        List<AttendanceRecord> records = filterRecords(r -> r.getStudentRollNo().equals(roll));
        long total = records.size();
        long present = records.stream().filter(r -> r.getStatus().countsAsPresent()).count();
        double percentage = total == 0 ? 100.0 : Math.round((present * 1000.0) / total) / 10.0;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("rollNo", roll);
        summary.put("totalSessions", total);
        summary.put("presentSessions", present);
        summary.put("absentSessions", total - present);
        summary.put("percentage", percentage);
        summary.put("status", percentage < 75.0 ? "LOW" : "GOOD");
        return summary;
    }

    public synchronized List<Map<String, Object>> getDefaulters(double threshold) {
        TreeSet<String> defaulterRolls = new TreeSet<>();
        Map<String, Map<String, Object>> statsMap = new HashMap<>();

        for (Student s : getAllStudents()) {
            Map<String, Object> stats = getStudentAttendanceSummary(s.getRollNo());
            double pct = (double) stats.get("percentage");
            long total = (long) stats.get("totalSessions");
            if (total > 0 && pct < threshold) {
                defaulterRolls.add(s.getRollNo());
                stats.put("name", s.getName());
                stats.put("department", s.getDepartment());
                stats.put("semester", s.getSemester());
                stats.put("section", s.getSection());
                statsMap.put(s.getRollNo(), stats);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (String roll : defaulterRolls) {
            result.add(statsMap.get(roll));
        }
        result.sort(Comparator.comparingDouble(m -> (double) m.get("percentage")));
        return result;
    }

    /**
     * Builds a jagged 2D array where each row corresponds to a course and each column
     * represents the count of present students in each distinct session date of that course.
     */
    public synchronized int[][] buildCourseSessionJaggedMatrix() {
        List<Course> courses = getAllCourses();
        int[][] matrix = new int[courses.size()][];
        List<AttendanceRecord> allRecords = recordRepo.findAll();

        for (int i = 0; i < courses.size(); i++) {
            Course c = courses.get(i);
            TreeSet<LocalDate> sessionDates = new TreeSet<>();
            for (AttendanceRecord r : allRecords) {
                if (r.getCourseCode().equals(c.getCode())) {
                    sessionDates.add(r.getDate());
                }
            }
            matrix[i] = new int[sessionDates.size()];
            int col = 0;
            for (LocalDate d : sessionDates) {
                int presentCount = 0;
                for (AttendanceRecord r : allRecords) {
                    if (r.getCourseCode().equals(c.getCode())
                            && r.getDate().equals(d)
                            && r.getStatus().countsAsPresent()) {
                        presentCount++;
                    }
                }
                matrix[i][col++] = presentCount;
            }
        }
        return matrix;
    }

    public synchronized Map<String, Object> getDashboardMetrics() {
        List<Student> students = getAllStudents();
        List<Course> courses = getAllCourses();
        List<AttendanceRecord> records = recordRepo.findAll();

        long totalRecords = records.size();
        long presentRecords = records.stream().filter(r -> r.getStatus().countsAsPresent()).count();
        double overallPct = totalRecords == 0 ? 0.0 : Math.round((presentRecords * 1000.0) / totalRecords) / 10.0;

        LocalDate today = LocalDate.now();
        long todayCount = records.stream().filter(r -> r.getDate().equals(today)).count();
        long todayPresent = records.stream()
                .filter(r -> r.getDate().equals(today) && r.getStatus().countsAsPresent())
                .count();

        List<Map<String, Object>> defaulters = getDefaulters(75.0);

        List<Map<String, Object>> courseBreakdown = new ArrayList<>();
        for (Course c : courses) {
            List<AttendanceRecord> cRecs = records.stream()
                    .filter(r -> r.getCourseCode().equals(c.getCode()))
                    .toList();
            long cTotal = cRecs.size();
            long cPres = cRecs.stream().filter(r -> r.getStatus().countsAsPresent()).count();
            double cPct = cTotal == 0 ? 0.0 : Math.round((cPres * 1000.0) / cTotal) / 10.0;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", c.getCode());
            item.put("name", c.getName());
            item.put("faculty", c.getFacultyName());
            item.put("sessions", c.getTotalSessions());
            item.put("percentage", cPct);
            courseBreakdown.add(item);
        }

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalStudents", students.size());
        metrics.put("totalCourses", courses.size());
        metrics.put("totalRecords", totalRecords);
        metrics.put("overallAttendanceRate", overallPct);
        metrics.put("todayMarked", todayCount);
        metrics.put("todayPresent", todayPresent);
        metrics.put("defaulterCount", defaulters.size());
        metrics.put("departmentsCount", departments.size());
        metrics.put("courseBreakdown", courseBreakdown);
        metrics.put("recentActivity", getRecentActivity(8));
        return metrics;
    }

    public synchronized void logActivity(String actor, String action, String details, String level) {
        activityLogs.addFirst(new ActivityLog(actor, action, details, level));
        while (activityLogs.size() > 50) {
            activityLogs.removeLast();
        }
    }

    public synchronized List<Map<String, Object>> getRecentActivity(int limit) {
        List<Map<String, Object>> out = new ArrayList<>();
        int count = 0;
        for (ActivityLog log : activityLogs) {
            if (count >= limit) break;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", log.getId());
            m.put("timestamp", log.getTimestamp());
            m.put("actor", log.getActor());
            m.put("action", log.getAction());
            m.put("details", log.getDetails());
            m.put("level", log.getLevel());
            out.add(m);
            count++;
        }
        return out;
    }

    public synchronized InMemoryRepository<Student, String> getStudentRepo() { return studentRepo; }
    public synchronized InMemoryRepository<Course, String> getCourseRepo() { return courseRepo; }
    public synchronized InMemoryRepository<AttendanceRecord, String> getRecordRepo() { return recordRepo; }
    public synchronized Set<String> getDepartments() { return new HashSet<>(departments); }
    public synchronized TreeSet<String> getSortedRollNumbers() { return new TreeSet<>(sortedRollNumbers); }

    public synchronized void rebuildIndexes() {
        departments.clear();
        sortedRollNumbers.clear();
        for (Student s : studentRepo.findAll()) {
            departments.add(s.getDepartment());
            sortedRollNumbers.add(s.getRollNo());
        }
        for (Course c : courseRepo.findAll()) {
            departments.add(c.getDepartment());
            recalculateCourseSessions(c);
        }
    }
}
