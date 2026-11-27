package com.rollcall.model;

/**
 * Generic interface for entities with a unique identifier.
 */
public interface Identifiable<ID> {
    ID getId();
}
