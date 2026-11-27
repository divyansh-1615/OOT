package com.rollcall.model;

/**
 * Faculty entity extending Person with authentication capabilities.
 */
public class Faculty extends Person implements Identifiable<String>, Authenticatable {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final String password;
    private final String designation;

    public Faculty(String id, String name, String email, String department, String designation, String username, String password) {
        super(id, name, email, department);
        this.designation = designation == null ? "Assistant Professor" : designation;
        this.username = username;
        this.password = password;
    }

    public String getDesignation() {
        return designation;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean verifyPassword(String rawPassword) {
        return rawPassword != null && rawPassword.equals(password);
    }

    @Override
    public String getRole() {
        return "FACULTY";
    }
}
