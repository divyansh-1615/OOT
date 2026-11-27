package com.rollcall.util;

/**
 * Thrown when attempting to create a duplicate student, course, or record.
 */
public class DuplicateRecordException extends AttendanceException {
    public DuplicateRecordException(String message) {
        super(message);
    }
}
