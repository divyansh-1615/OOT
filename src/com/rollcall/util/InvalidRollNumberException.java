package com.rollcall.util;

/**
 * Thrown when a student roll number or course code fails format validation.
 */
public class InvalidRollNumberException extends AttendanceException {
    public InvalidRollNumberException(String message) {
        super(message);
    }
}
