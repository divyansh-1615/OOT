package com.rollcall.model;

/**
 * Contract for entities or modules that can produce formatted reports.
 */
public interface Reportable {
    String formatSummary();
    String toCsvRow();
}
