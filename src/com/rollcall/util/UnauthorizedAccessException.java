package com.rollcall.util;

/**
 * Thrown when an unauthenticated or unauthorized user attempts a restricted action.
 */
public class UnauthorizedAccessException extends AttendanceException {
    public UnauthorizedAccessException(String message) {
        super(message);
    }
}
