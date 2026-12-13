package com.scc.model;

public record ActivityLog(
        int id,
        int user_id,
        String username,
        String action,
        String timestamp
) {
    @Override
    public String toString() {
        return String.format("[%d] User '%s' (ID: %d) -> Action: %s (%s)", id, username, user_id, action, timestamp);
    }
}