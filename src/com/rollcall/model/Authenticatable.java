package com.rollcall.model;

/**
 * Contract for users who can authenticate into the system.
 */
public interface Authenticatable {
    String getUsername();
    boolean verifyPassword(String rawPassword);
    String getRole();
}
