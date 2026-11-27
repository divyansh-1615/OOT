package com.rollcall.network;

import com.rollcall.concurrency.BackgroundTaskManager;
import com.rollcall.model.AttendanceRecord;
import com.rollcall.model.AttendanceStatus;
import com.rollcall.model.Course;
import com.rollcall.model.Student;
import com.rollcall.reporting.ReportGenerator;
import com.rollcall.service.AttendanceService;
import com.rollcall.service.AuthService;
import com.rollcall.storage.DataStorageManager;
import com.rollcall.util.AttendanceException;
import com.rollcall.util.JsonHelper;
import com.rollcall.util.UnauthorizedAccessException;
import com.rollcall.util.ValidationUtils;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Multi-threaded HTTP web server serving the multi-page RollCall GUI and REST API.
 */
public class WebServer {
    private final int port;
    private final File webRoot;
    private final AttendanceService attendanceService;
    private final AuthService authService;
    private final DataStorageManager storage;
    private final BackgroundTaskManager taskManager;
    private final TcpSyncServer tcpSyncServer;
    private HttpServer server;

    public WebServer(int port, File webRoot, AttendanceService attendanceService, AuthService authService,
                     DataStorageManager storage, BackgroundTaskManager taskManager, TcpSyncServer tcpSyncServer) {
        this.port = port;
        this.webRoot = webRoot;
        this.attendanceService = attendanceService;
        this.authService = authService;
        this.storage = storage;
        this.taskManager = taskManager;
        this.tcpSyncServer = tcpSyncServer;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 128);
        server.setExecutor(Executors.newFixedThreadPool(16));
        server.createContext("/api/", this::handleApi);
        server.createContext("/", this::handleStatic);
        server.start();
        System.out.println("RollCall Web Server listening on http://0.0.0.0:" + port);
    }

    public void stop() {
        if (server != null) {
            server.stop(1);
        }
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendCorsEmpty(exchange);
            return;
        }
        String path = exchange.getRequestURI().getPath();
        if (path == null || path.equals("/")) {
            path = "/index.html";
        }
        // Prevent path traversal
        String cleanPath = path.replace("..", "");
        File target = new File(webRoot, cleanPath);
        if (!target.exists() || target.isDirectory()) {
            File htmlFallback = new File(webRoot, cleanPath + ".html");
            if (htmlFallback.exists() && htmlFallback.isFile()) {
                target = htmlFallback;
            } else {
                sendText(exchange, 404, "text/plain", "Not Found");
                return;
            }
        }
        byte[] bytes = Files.readAllBytes(target.toPath());
        String contentType = detectContentType(target.getName());
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentType);
        headers.set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void handleApi(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendCorsEmpty(exchange);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());

        try {
            if (path.equals("/api/health") && method.equals("GET")) {
                sendJson(exchange, 200, Map.of("status", "ok"));
                return;
            }
            if (path.equals("/api/auth/login") && method.equals("POST")) {
                Map<String, Object> body = readJsonBody(exchange);
                String username = asString(body.get("username"));
                String password = asString(body.get("password"));
                AuthService.SessionInfo session = authService.login(username, password);
                attendanceService.logActivity(session.displayName, "LOGIN", "Signed in as " + session.role, "INFO");
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("token", session.token);
                res.put("username", session.username);
                res.put("displayName", session.displayName);
                res.put("role", session.role);
                res.put("department", session.department);
                sendJson(exchange, 200, res);
                return;
            }
            if (path.equals("/api/auth/logout") && method.equals("POST")) {
                String token = extractToken(exchange);
                authService.logout(token);
                sendJson(exchange, 200, Map.of("ok", true));
                return;
            }

            // Protected API routes
            AuthService.SessionInfo session = authService.validateToken(extractToken(exchange));

            if (path.equals("/api/auth/me") && method.equals("GET")) {
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("username", session.username);
                res.put("displayName", session.displayName);
                res.put("role", session.role);
                res.put("department", session.department);
                sendJson(exchange, 200, res);
                return;
            }

            if (path.equals("/api/dashboard") && method.equals("GET")) {
                sendJson(exchange, 200, attendanceService.getDashboardMetrics());
                return;
            }

            if (path.equals("/api/students")) {
                if (method.equals("GET")) {
                    String q = query.getOrDefault("q", "");
                    List<Student> students = attendanceService.searchStudents(q);
                    List<Map<String, Object>> out = new ArrayList<>();
                    for (Student s : students) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("rollNo", s.getRollNo());
                        m.put("name", s.getName());
                        m.put("email", s.getEmail());
                        m.put("department", s.getDepartment());
                        m.put("semester", s.getSemester());
                        m.put("section", s.getSection());
                        Map<String, Object> summary = attendanceService.getStudentAttendanceSummary(s.getRollNo());
                        m.put("percentage", summary.get("percentage"));
                        m.put("totalSessions", summary.get("totalSessions"));
                        out.add(m);
                    }
                    sendJson(exchange, 200, Map.of("students", out));
                    return;
                }
                if (method.equals("POST")) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String rollNo = ValidationUtils.validateRollNo(asString(body.get("rollNo")));
                    String name = ValidationUtils.formatTitleCase(ValidationUtils.sanitizeText(asString(body.get("name"))));
                    String email = ValidationUtils.sanitizeText(asString(body.get("email")));
                    String dept = ValidationUtils.sanitizeText(asString(body.get("department"))).toUpperCase();
                    int sem = asInt(body.get("semester"), 3);
                    String sec = ValidationUtils.sanitizeText(asString(body.get("section")));
                    if (name.isEmpty()) throw new AttendanceException("Student name is required.");
                    if (dept.isEmpty()) dept = "CSE";
                    if (sec.isEmpty()) sec = "A";
                    Student student = new Student(rollNo, name, email, dept, sem, sec);
                    attendanceService.addStudent(student, session.displayName);
                    sendJson(exchange, 201, Map.of("rollNo", student.getRollNo(), "name", student.getName()));
                    return;
                }
                if (method.equals("DELETE")) {
                    String rollNo = query.get("rollNo");
                    if (rollNo == null || rollNo.isBlank()) {
                        throw new AttendanceException("rollNo query parameter is required.");
                    }
                    boolean deleted = attendanceService.removeStudent(rollNo, session.displayName);
                    sendJson(exchange, deleted ? 200 : 404, Map.of("deleted", deleted));
                    return;
                }
            }

            if (path.equals("/api/courses")) {
                if (method.equals("GET")) {
                    List<Map<String, Object>> out = new ArrayList<>();
                    for (Course c : attendanceService.getAllCourses()) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("code", c.getCode());
                        m.put("name", c.getName());
                        m.put("department", c.getDepartment());
                        m.put("semester", c.getSemester());
                        m.put("facultyName", c.getFacultyName());
                        m.put("totalSessions", c.getTotalSessions());
                        out.add(m);
                    }
                    sendJson(exchange, 200, Map.of("courses", out));
                    return;
                }
                if (method.equals("POST")) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String code = ValidationUtils.validateCourseCode(asString(body.get("code")));
                    String name = ValidationUtils.sanitizeText(asString(body.get("name")));
                    String dept = ValidationUtils.sanitizeText(asString(body.get("department"))).toUpperCase();
                    int sem = asInt(body.get("semester"), 3);
                    String faculty = ValidationUtils.sanitizeText(asString(body.get("facultyName")));
                    if (name.isEmpty()) throw new AttendanceException("Course name is required.");
                    if (dept.isEmpty()) dept = "CSE";
                    if (faculty.isEmpty()) faculty = session.displayName;
                    Course course = new Course(code, name, dept, sem, faculty);
                    attendanceService.addCourse(course, session.displayName);
                    sendJson(exchange, 201, Map.of("code", course.getCode(), "name", course.getName()));
                    return;
                }
                if (method.equals("DELETE")) {
                    String code = query.get("code");
                    if (code == null || code.isBlank()) {
                        throw new AttendanceException("code query parameter is required.");
                    }
                    boolean deleted = attendanceService.removeCourse(code, session.displayName);
                    sendJson(exchange, deleted ? 200 : 404, Map.of("deleted", deleted));
                    return;
                }
            }

            if (path.equals("/api/attendance") && method.equals("GET")) {
                String course = query.getOrDefault("course", "").trim().toUpperCase();
                String dateStr = query.getOrDefault("date", "").trim();
                String rollNo = query.getOrDefault("rollNo", "").trim().toUpperCase();
                LocalDate filterDate = dateStr.isEmpty() ? null : ValidationUtils.parseDateSafe(dateStr);

                List<AttendanceRecord> filtered = attendanceService.filterRecords(r ->
                        (course.isEmpty() || r.getCourseCode().equals(course))
                                && (filterDate == null || r.getDate().equals(filterDate))
                                && (rollNo.isEmpty() || r.getStudentRollNo().equals(rollNo)));

                List<Map<String, Object>> out = new ArrayList<>();
                for (AttendanceRecord r : filtered) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", r.getId());
                    m.put("rollNo", r.getStudentRollNo());
                    m.put("courseCode", r.getCourseCode());
                    m.put("date", r.getDate().toString());
                    m.put("status", r.getStatus().name());
                    m.put("markedBy", r.getMarkedBy());
                    m.put("remarks", r.getRemarks());
                    out.add(m);
                }
                sendJson(exchange, 200, Map.of("records", out));
                return;
            }

            if (path.equals("/api/attendance") && method.equals("POST")) {
                Map<String, Object> body = readJsonBody(exchange);
                String rollNo = asString(body.get("rollNo"));
                String courseCode = asString(body.get("courseCode"));
                LocalDate date = ValidationUtils.parseDateSafe(asString(body.get("date")));
                AttendanceStatus status = AttendanceStatus.fromString(asString(body.get("status")));
                String remarks = ValidationUtils.sanitizeText(asString(body.get("remarks")));
                AttendanceRecord rec = attendanceService.markAttendance(
                        rollNo, courseCode, date, status, session.displayName, remarks);
                sendJson(exchange, 200, Map.of("id", rec.getId(), "status", rec.getStatus().name()));
                return;
            }

            if (path.equals("/api/attendance/bulk") && method.equals("POST")) {
                Map<String, Object> body = readJsonBody(exchange);
                String courseCode = asString(body.get("courseCode"));
                LocalDate date = ValidationUtils.parseDateSafe(asString(body.get("date")));
                Object entriesObj = body.get("entries");
                if (!(entriesObj instanceof List<?> entries)) {
                    throw new AttendanceException("entries array is required.");
                }
                Map<String, AttendanceStatus> statusMap = new LinkedHashMap<>();
                for (Object item : entries) {
                    if (item instanceof Map<?, ?> entry) {
                        String roll = asString(entry.get("rollNo"));
                        String st = asString(entry.get("status"));
                        statusMap.put(roll, AttendanceStatus.fromString(st));
                    }
                }
                int updated = attendanceService.markAttendance(courseCode, date, statusMap, session.displayName);
                sendJson(exchange, 200, Map.of("updated", updated, "courseCode", courseCode, "date", date.toString()));
                return;
            }

            if (path.equals("/api/reports/defaulters") && method.equals("GET")) {
                double threshold = 75.0;
                if (query.containsKey("threshold")) {
                    threshold = Double.parseDouble(query.get("threshold"));
                }
                sendJson(exchange, 200, Map.of("defaulters", attendanceService.getDefaulters(threshold)));
                return;
            }

            if (path.equals("/api/reports/student") && method.equals("GET")) {
                String rollNo = query.getOrDefault("rollNo", "");
                if (rollNo.isBlank()) throw new AttendanceException("rollNo is required.");
                Map<String, Object> summary = attendanceService.getStudentAttendanceSummary(rollNo);
                List<AttendanceRecord> recs = attendanceService.filterRecords(
                        r -> r.getStudentRollNo().equals(rollNo.trim().toUpperCase()));
                List<Map<String, Object>> history = new ArrayList<>();
                for (AttendanceRecord r : recs) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("date", r.getDate().toString());
                    m.put("courseCode", r.getCourseCode());
                    m.put("status", r.getStatus().name());
                    m.put("markedBy", r.getMarkedBy());
                    history.add(m);
                }
                summary.put("history", history);
                sendJson(exchange, 200, summary);
                return;
            }

            if (path.equals("/api/reports/matrix") && method.equals("GET")) {
                int[][] matrix = attendanceService.buildCourseSessionJaggedMatrix();
                List<Course> courses = attendanceService.getAllCourses();
                List<Map<String, Object>> rows = new ArrayList<>();
                for (int i = 0; i < courses.size(); i++) {
                    List<Integer> counts = new ArrayList<>();
                    for (int val : matrix[i]) counts.add(val);
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("courseCode", courses.get(i).getCode());
                    row.put("sessionPresentCounts", counts);
                    rows.add(row);
                }
                sendJson(exchange, 200, Map.of("jaggedMatrix", rows));
                return;
            }

            if (path.equals("/api/reports/export") && method.equals("GET")) {
                ReportGenerator gen = new ReportGenerator(attendanceService);
                String csv = gen.generateCsvReport();
                Headers h = exchange.getResponseHeaders();
                h.set("Content-Type", "text/csv; charset=utf-8");
                h.set("Content-Disposition", "attachment; filename=\"rollcall-attendance-report.csv\"");
                byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            }

            if (path.equals("/api/system/status") && method.equals("GET")) {
                Map<String, Object> status = new LinkedHashMap<>();
                status.put("threads", taskManager.getThreadTelemetry());
                status.put("autoBackupCount", taskManager.getBackupCount());
                status.put("lastAlertCount", taskManager.getLastAlertCount());
                status.put("tcpSyncPort", tcpSyncServer.getPort());
                status.put("tcpSyncRunning", tcpSyncServer.isRunning());
                status.put("hasBackup", storage.hasBackup());
                status.put("backupSizeBytes", storage.getBackupSizeBytes());
                status.put("departments", new ArrayList<>(attendanceService.getDepartments()));
                status.put("sortedRollCount", attendanceService.getSortedRollNumbers().size());
                status.put("logs", attendanceService.getRecentActivity(20));
                sendJson(exchange, 200, status);
                return;
            }

            if (path.equals("/api/system/backup") && method.equals("POST")) {
                String savedPath = storage.saveBinaryBackup(attendanceService);
                storage.writeCharacterCsv(new ReportGenerator(attendanceService).generateCsvReport());
                attendanceService.logActivity(session.displayName, "MANUAL_BACKUP",
                        "Saved binary snapshot & CSV export", "INFO");
                sendJson(exchange, 200, Map.of("ok", true, "path", savedPath, "sizeBytes", storage.getBackupSizeBytes()));
                return;
            }

            if (path.equals("/api/system/restore") && method.equals("POST")) {
                boolean ok = storage.restoreBinaryBackup(attendanceService);
                sendJson(exchange, ok ? 200 : 404, Map.of("restored", ok));
                return;
            }

            sendJson(exchange, 404, Map.of("error", "Endpoint not found"));
        } catch (UnauthorizedAccessException uae) {
            sendJson(exchange, 401, Map.of("error", uae.getMessage()));
        } catch (AttendanceException | IllegalArgumentException ex) {
            sendJson(exchange, 400, Map.of("error", ex.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, 500, Map.of("error", "Internal server error: " + e.getMessage()));
        }
    }

    private void sendCorsEmpty(HttpExchange exchange) throws IOException {
        Headers h = exchange.getResponseHeaders();
        h.set("Access-Control-Allow-Origin", "*");
        h.set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        h.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.sendResponseHeaders(204, -1);
    }

    private void sendJson(HttpExchange exchange, int code, Object payload) throws IOException {
        String json = JsonHelper.toJson(payload);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        Headers h = exchange.getResponseHeaders();
        h.set("Content-Type", "application/json; charset=utf-8");
        h.set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendText(HttpExchange exchange, int code, String contentType, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Map<String, Object> readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            String body = baos.toString(StandardCharsets.UTF_8);
            return JsonHelper.parseObject(body);
        }
    }

    private String extractToken(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7).trim();
        }
        Map<String, String> q = parseQuery(exchange.getRequestURI().getRawQuery());
        return q.getOrDefault("token", "");
    }

    private Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private String detectContentType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".html")) return "text/html; charset=utf-8";
        if (lower.endsWith(".css")) return "text/css; charset=utf-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".json")) return "application/json; charset=utf-8";
        return "application/octet-stream";
    }

    private String asString(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private int asInt(Object o, int fallback) {
        if (o instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(o));
        } catch (Exception e) {
            return fallback;
        }
    }
}
