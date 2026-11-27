package com.rollcall.ui;

import com.rollcall.model.AttendanceStatus;
import com.rollcall.model.Course;
import com.rollcall.model.Student;
import com.rollcall.reporting.ReportGenerator;
import com.rollcall.service.AttendanceService;
import com.rollcall.util.AttendanceException;
import com.rollcall.util.ValidationUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Console-based interactive interface (Unit 1 requirement).
 */
public class ConsoleRunner {
    private final AttendanceService service;

    public ConsoleRunner(AttendanceService service) {
        this.service = service;
    }

    public void runInteractive() {
        Scanner sc = new Scanner(System.in);
        boolean running = true;
        System.out.println("=== RollCall Attendance Management System (CLI) ===");
        while (running) {
            System.out.println("\n1. List Students\n2. Add Student\n3. List Courses\n4. Mark Attendance\n5. View Defaulters (<75%)\n6. Summary Report\n0. Exit");
            System.out.print("Select option: ");
            String choice = sc.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> {
                        for (Student s : service.getAllStudents()) {
                            System.out.println("  " + s.formatSummary());
                        }
                    }
                    case "2" -> {
                        System.out.print("Roll No: ");
                        String roll = sc.nextLine();
                        System.out.print("Name: ");
                        String name = sc.nextLine();
                        System.out.print("Email: ");
                        String email = sc.nextLine();
                        System.out.print("Department: ");
                        String dept = sc.nextLine();
                        service.addStudent(new Student(roll, name, email, dept, 3, "A"), "CLI-User");
                        System.out.println("Student added.");
                    }
                    case "3" -> {
                        for (Course c : service.getAllCourses()) {
                            System.out.println("  " + c.getCode() + " - " + c.getName() + " (" + c.getFacultyName() + ")");
                        }
                    }
                    case "4" -> {
                        System.out.print("Roll No: ");
                        String roll = sc.nextLine();
                        System.out.print("Course Code: ");
                        String code = sc.nextLine();
                        System.out.print("Date (YYYY-MM-DD, blank for today): ");
                        LocalDate date = ValidationUtils.parseDateSafe(sc.nextLine());
                        System.out.print("Status (PRESENT/ABSENT/LATE/EXCUSED): ");
                        AttendanceStatus st = AttendanceStatus.fromString(sc.nextLine());
                        service.markAttendance(roll, code, date, st, "CLI-User", "");
                        System.out.println("Attendance recorded.");
                    }
                    case "5" -> {
                        List<Map<String, Object>> defaulters = service.getDefaulters(75.0);
                        System.out.println("Defaulters (<75%): " + defaulters.size());
                        for (Map<String, Object> d : defaulters) {
                            System.out.println("  " + d.get("rollNo") + " | " + d.get("name") + " | " + d.get("percentage") + "%");
                        }
                    }
                    case "6" -> System.out.println(new ReportGenerator(service).formatSummary());
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option.");
                }
            } catch (AttendanceException | IllegalArgumentException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }
}
