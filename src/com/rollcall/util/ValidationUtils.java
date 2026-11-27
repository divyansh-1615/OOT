package com.rollcall.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Input validation and string processing utilities using String, StringBuilder, and StringBuffer.
 * Demonstrates try-catch, multiple catch blocks, nested try, finally, throw, and throws.
 */
public final class ValidationUtils {
    private ValidationUtils() {}

    public static String validateRollNo(String raw) throws InvalidRollNumberException {
        if (raw == null || raw.isBlank()) {
            throw new InvalidRollNumberException("Roll number cannot be empty.");
        }
        String normalized = raw.trim().toUpperCase();
        if (!normalized.matches("[A-Z0-9-]{3,20}")) {
            throw new InvalidRollNumberException("Roll number must be 3-20 alphanumeric characters: " + normalized);
        }
        return normalized;
    }

    public static String validateCourseCode(String raw) throws AttendanceException {
        if (raw == null || raw.isBlank()) {
            throw new AttendanceException("Course code cannot be empty.");
        }
        String normalized = raw.trim().toUpperCase();
        if (!normalized.matches("[A-Z0-9-]{3,12}")) {
            throw new AttendanceException("Invalid course code format: " + normalized);
        }
        return normalized;
    }

    public static LocalDate parseDateSafe(String raw) throws AttendanceException {
        try {
            if (raw == null || raw.isBlank()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(raw.trim());
            } catch (DateTimeParseException inner) {
                throw new AttendanceException("Invalid date format (expected YYYY-MM-DD): " + raw, inner);
            }
        } catch (NullPointerException npe) {
            throw new AttendanceException("Date input was null.", npe);
        } finally {
            // Ensures consistent validation boundary
        }
    }

    public static String sanitizeText(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= 32 && c != '\u007F') {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    public static String formatTitleCase(String input) {
        if (input == null || input.isBlank()) return "";
        StringBuffer buffer = new StringBuffer();
        String[] parts = input.trim().split("\\s+");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) buffer.append(' ');
            String word = parts[i];
            buffer.append(Character.toUpperCase(word.charAt(0)));
            if (word.length() > 1) {
                buffer.append(word.substring(1).toLowerCase());
            }
        }
        return buffer.toString();
    }
}
