package com.manacommunity.notification.security;

import lombok.Getter;

import java.util.List;

@Getter
public class NotificationPrincipal {

    private final Long userId;
    private final Long communityId;
    private final String email;
    private final List<String> roles;

    public NotificationPrincipal(Long userId, Long communityId, String email) {
        this(userId, communityId, email, List.of());
    }

    public NotificationPrincipal(Long userId, Long communityId, String email, List<String> roles) {
        this.userId = userId;
        this.communityId = communityId;
        this.email = email;
        this.roles = roles != null ? List.copyOf(roles) : List.of();
    }

    public Long getId() {
        return userId;
    }

    public boolean hasRole(String roleName) {
        if (roleName == null) {
            return false;
        }
        String expected = roleName.startsWith("ROLE_") ? roleName.substring(5) : roleName;
        for (String role : roles) {
            if (role == null) {
                continue;
            }
            String actual = role.startsWith("ROLE_") ? role.substring(5) : role;
            if (actual.equalsIgnoreCase(expected)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "NotificationPrincipal{userId=" + userId + ", communityId=" + communityId + ", email='" + email + "'}";
    }
}
