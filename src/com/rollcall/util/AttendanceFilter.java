package com.rollcall.util;

import com.rollcall.model.AttendanceRecord;

/**
 * Functional interface used with lambda expressions to filter attendance records.
 */
@FunctionalInterface
public interface AttendanceFilter {
    boolean test(AttendanceRecord record);
}
