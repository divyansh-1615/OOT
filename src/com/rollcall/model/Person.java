package com.rollcall.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Abstract base class representing a person in the institution.
 * Demonstrates abstraction, encapsulation, and inheritance hierarchy.
 */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String email;
    private String department;

    protected Person(String id, String name, String email, String department) {
        this.id = Objects.requireNonNull(id, "ID cannot be null").trim();
        this.name = Objects.requireNonNull(name, "Name cannot be null").trim();
        this.email = email == null ? "" : email.trim();
        this.department = department == null ? "General" : department.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim();
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        if (department != null && !department.isBlank()) {
            this.department = department.trim();
        }
    }

    public abstract String getRole();

    public String formatSummary() {
        return String.format("%s [%s] - %s (%s)", name, id, getRole(), department);
    }
}
