package com.rollcall.model;

/**
 * Enumeration of supported attendance states.
 */
public enum AttendanceStatus {
    PRESENT("Present", true),
    LATE("Late", true),
    EXCUSED("Excused", true),
    ABSENT("Absent", false);

    private final String label;
    private final boolean countsAsPresent;

    AttendanceStatus(String label, boolean countsAsPresent) {
        this.label = label;
        this.countsAsPresent = countsAsPresent;
    }

    public String getLabel() {
        return label;
    }

    public boolean countsAsPresent() {
        return countsAsPresent;
    }

    public static AttendanceStatus fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }
        return AttendanceStatus.valueOf(raw.trim().toUpperCase());
    }
}
