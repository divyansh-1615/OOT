package com.rollcall.service;

import com.rollcall.model.Admin;
import com.rollcall.model.Authenticatable;
import com.rollcall.model.Faculty;
import com.rollcall.model.Person;
import com.rollcall.util.UnauthorizedAccessException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Handles user authentication and active session tokens.
 */
public class AuthService {
    private final Map<String, Authenticatable> users = new HashMap<>();
    private final Map<String, SessionInfo> activeSessions = new HashMap<>();

    public static final class SessionInfo {
        public final String token;
        public final String username;
        public final String displayName;
        public final String role;
        public final String department;

        public SessionInfo(String token, String username, String displayName, String role, String department) {
            this.token = token;
            this.username = username;
            this.displayName = displayName;
            this.role = role;
            this.department = department;
        }
    }

    public AuthService() {
        registerUser(new Admin("ADM01", "Dr. Arvind Mehta", "arvind.mehta@niet.edu", "CSE", "admin", "admin123"));
        registerUser(new Faculty("FAC01", "Prof. Neha Sharma", "neha.sharma@niet.edu", "CSE", "Associate Professor", "faculty", "faculty123"));
        registerUser(new Faculty("FAC02", "Prof. Vikram Rao", "vikram.rao@niet.edu", "AIML", "Assistant Professor", "vikram", "vikram123"));
    }

    public synchronized void registerUser(Authenticatable user) {
        users.put(user.getUsername().toLowerCase(), user);
    }

    public synchronized SessionInfo login(String username, String password) throws UnauthorizedAccessException {
        if (username == null || password == null) {
            throw new UnauthorizedAccessException("Username and password are required.");
        }
        Authenticatable user = users.get(username.trim().toLowerCase());
        if (user == null || !user.verifyPassword(password)) {
            throw new UnauthorizedAccessException("Invalid credentials. Please check your username and password.");
        }
        String token = UUID.randomUUID().toString();
        String displayName = user instanceof Person p ? p.getName() : user.getUsername();
        String dept = user instanceof Person p ? p.getDepartment() : "Administration";
        SessionInfo session = new SessionInfo(token, user.getUsername(), displayName, user.getRole(), dept);
        activeSessions.put(token, session);
        return session;
    }

    public synchronized SessionInfo validateToken(String token) throws UnauthorizedAccessException {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedAccessException("Authentication token is missing.");
        }
        SessionInfo info = activeSessions.get(token);
        if (info == null) {
            throw new UnauthorizedAccessException("Session expired or invalid. Please sign in again.");
        }
        return info;
    }

    public synchronized void logout(String token) {
        if (token != null) {
            activeSessions.remove(token);
        }
    }
}
