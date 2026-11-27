package com.rollcall.model;

/**
 * Administrator entity extending Person with full system access.
 */
public class Admin extends Person implements Identifiable<String>, Authenticatable {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final String password;

    public Admin(String id, String name, String email, String department, String username, String password) {
        super(id, name, email, department);
        this.username = username;
        this.password = password;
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
        return "ADMIN";
    }
}
