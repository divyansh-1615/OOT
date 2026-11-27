package com.rollcall.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Audit and notification event stored in a LinkedList queue.
 */
public class ActivityLog implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String id;
    private final String timestamp;
    private final String actor;
    private final String action;
    private final String details;
    private final String level;

    public ActivityLog(String actor, String action, String details, String level) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.timestamp = LocalDateTime.now().format(FMT);
        this.actor = actor == null ? "System" : actor;
        this.action = action == null ? "EVENT" : action;
        this.details = details == null ? "" : details;
        this.level = level == null ? "INFO" : level;
    }

    public String getId() { return id; }
    public String getTimestamp() { return timestamp; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getDetails() { return details; }
    public String getLevel() { return level; }
}
