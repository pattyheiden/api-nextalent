package com.nextalent.config;

public record AuthPrincipal(
        String role,
        String identityId,
        String name,
        String jobTitle,
        java.util.Set<String> permissions
) {
    public AuthPrincipal(String role, String identityId) {
        this(role, identityId, "", "", java.util.Set.of());
    }

    public boolean can(String permission) {
        return permissions != null && permissions.contains(permission);
    }

    public boolean isLeader() {
        return "LEADER".equals(role);
    }

    public boolean isParticipant() {
        return "PARTICIPANT".equals(role);
    }
}
