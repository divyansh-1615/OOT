package com.rollcall;

import com.rollcall.concurrency.BackgroundTaskManager;
import com.rollcall.model.AttendanceStatus;
import com.rollcall.model.Course;
import com.rollcall.model.Student;
import com.rollcall.network.TcpSyncServer;
import com.rollcall.network.WebServer;
import com.rollcall.service.AttendanceService;
import com.rollcall.service.AuthService;
import com.rollcall.storage.DataStorageManager;
import com.rollcall.ui.ConsoleRunner;
import com.rollcall.ui.SwingAppFrame;

import java.io.File;
import java.time.LocalDate;

/**
 * Main entry point for the RollCall Smart Attendance Management System.
 * Supports command-line arguments: --port=<num>, --cli, --gui, --help
 */
public class Main {
    public static void main(String[] args) throws Exception {
        int port = resolvePort(args);
        boolean cliMode = false;
        boolean guiMode = false;

        for (String arg : args) {
            if ("--cli".equalsIgnoreCase(arg)) cliMode = true;
            if ("--gui".equalsIgnoreCase(arg)) guiMode = true;
            if ("--help".equalsIgnoreCase(arg)) {
                System.out.println("Usage: java -cp out com.rollcall.Main [--port=8080] [--cli] [--gui]");
                return;
            }
        }

        AttendanceService attendanceService = new AttendanceService();
        AuthService authService = new AuthService();
        DataStorageManager storage = new DataStorageManager("data");

        if (storage.hasBackup()) {
            try {
                storage.restoreBinaryBackup(attendanceService);
            } catch (Exception ignored) {
            }
        }
        if (attendanceService.getAllStudents().isEmpty()) {
            seedInitialData(attendanceService);
            storage.saveBinaryBackup(attendanceService);
        }

        if (cliMode) {
            new ConsoleRunner(attendanceService).runInteractive();
            return;
        }

        if (guiMode) {
            SwingAppFrame.launch(attendanceService, authService);
        }

        TcpSyncServer tcpServer = new TcpSyncServer(port + 1000, attendanceService);
        tcpServer.startAsync();

        BackgroundTaskManager taskManager = new BackgroundTaskManager(attendanceService, storage);
        taskManager.startAll();

        File webRoot = new File("web");
        WebServer webServer = new WebServer(port, webRoot, attendanceService, authService, storage, taskManager, tcpServer);
        webServer.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                storage.saveBinaryBackup(attendanceService);
            } catch (Exception ignored) {}
            taskManager.stopAll();
            tcpServer.stop();
            webServer.stop();
        }));
    }

    private static int resolvePort(String[] args) {
        String envPort = System.getenv("PORT");
        int port = 8080;
        if (envPort != null && !envPort.isBlank()) {
            try {
                port = Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {}
        }
        for (String arg : args) {
            if (arg.startsWith("--port=")) {
                try {
                    port = Integer.parseInt(arg.substring("--port=".length()).trim());
                } catch (NumberFormatException ignored) {}
            }
        }
        return port;
    }

    private static void seedInitialData(AttendanceService s) throws Exception {
        s.addCourse(new Course("BCSE301", "Object Oriented Techniques using Java", "CSE", 3, "Prof. Neha Sharma"), "System");
        s.addCourse(new Course("BCSE302", "Data Structures & Algorithms", "CSE", 3, "Dr. Arvind Mehta"), "System");
        s.addCourse(new Course("BCSE303", "Database Management Systems", "CSE", 3, "Prof. Vikram Rao"), "System");
        s.addCourse(new Course("BAIM304", "Foundations of Machine Learning", "AIML", 3, "Prof. Vikram Rao"), "System");

        String[][] roster = {
                {"24CSE001", "Aarav Verma", "aarav.verma@niet.edu", "CSE", "3", "A"},
                {"24CSE002", "Ananya Singh", "ananya.singh@niet.edu", "CSE", "3", "A"},
                {"24CSE003", "Rohan Kulkarni", "rohan.kulkarni@niet.edu", "CSE", "3", "A"},
                {"24CSE004", "Priya Nair", "priya.nair@niet.edu", "CSE", "3", "A"},
                {"24CSE005", "Kabir Malhotra", "kabir.malhotra@niet.edu", "CSE", "3", "A"},
                {"24CSE006", "Ishita Gupta", "ishita.gupta@niet.edu", "CSE", "3", "B"},
                {"24CSE007", "Siddharth Jain", "siddharth.jain@niet.edu", "CSE", "3", "B"},
                {"24AIM008", "Meera Krishnan", "meera.krishnan@niet.edu", "AIML", "3", "A"},
                {"24AIM009", "Devansh Tiwari", "devansh.tiwari@niet.edu", "AIML", "3", "A"},
                {"24AIM010", "Tanya Bansal", "tanya.bansal@niet.edu", "AIML", "3", "A"}
        };

        for (String[] row : roster) {
            s.addStudent(new Student(row[0], row[1], row[2], row[3], Integer.parseInt(row[4]), row[5]), "System");
        }

        LocalDate today = LocalDate.now();
        String[] courses = {"BCSE301", "BCSE302", "BCSE303", "BAIM304"};
        for (int dayOffset = 7; dayOffset >= 1; dayOffset--) {
            LocalDate d = today.minusDays(dayOffset);
            for (String code : courses) {
                for (int i = 0; i < roster.length; i++) {
                    String roll = roster[i][0];
                    // Create realistic attendance distribution including 2-3 defaulters (<75%)
                    AttendanceStatus st;
                    if (roll.equals("24CSE003") || roll.equals("24CSE007")) {
                        st = (dayOffset % 2 == 0) ? AttendanceStatus.ABSENT : AttendanceStatus.PRESENT;
                    } else if (roll.equals("24AIM009")) {
                        st = (dayOffset % 3 == 0) ? AttendanceStatus.PRESENT : AttendanceStatus.ABSENT;
                    } else if ((i + dayOffset) % 9 == 0) {
                        st = AttendanceStatus.LATE;
                    } else if ((i + dayOffset) % 11 == 0) {
                        st = AttendanceStatus.ABSENT;
                    } else {
                        st = AttendanceStatus.PRESENT;
                    }
                    s.markAttendance(roll, code, d, st, "Prof. Neha Sharma", "");
                }
            }
        }
        s.logActivity("System", "INITIALIZE", "Seeded 10 students, 4 courses, and 7-day attendance ledger", "INFO");
    }
}
