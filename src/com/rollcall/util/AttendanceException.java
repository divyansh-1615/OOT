package com.rollcall.util;

/**
 * Base user-defined checked exception for the RollCall attendance system.
 */
public class AttendanceException extends Exception {
    public AttendanceException(String message) {
        super(message);
    }

    public AttendanceException(String message, Throwable cause) {
        super(message, cause);
    }
}
