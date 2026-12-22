package com.manacommunity.notification.security;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Fail-Closed principal and community-scope helpers for mana-community-notification controllers.
 */
public final class NotificationTenantSupport {

    private NotificationTenantSupport() {
    }

    public static Long resolveUserId(Object principal) {
        Object resolved = resolvePrincipalObject(principal);
        if (resolved instanceof NotificationPrincipal np && np.getUserId() != null) {
            return np.getUserId();
        }
        if (resolved instanceof UserPrincipal up && up.getId() != null) {
            return up.getId();
        }
        throw new UnauthorizedActionException("Authentication required");
    }

    public static String resolveDisplayIdentity(Object principal) {
        Object resolved = resolvePrincipalObject(principal);
        if (resolved instanceof NotificationPrincipal np && np.getEmail() != null) {
            return np.getEmail();
        }
        if (resolved instanceof UserPrincipal up && up.getUsername() != null) {
            return up.getUsername();
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getName() != null) {
            return auth.getName();
        }
        throw new UnauthorizedActionException("Authentication required");
    }

    public static Long resolveUserCommunityId(Object principal) {
        Object resolved = resolvePrincipalObject(principal);
        if (resolved instanceof NotificationPrincipal np) {
            return np.getCommunityId();
        }
        if (resolved instanceof UserPrincipal up) {
            return up.getCommunityId();
        }
        return null;
    }

    public static boolean isSuperOrInternal(Authentication auth, Object principal) {
        return hasAnyRole(auth, principal, "SUPER_ADMIN", "INTERNAL_SERVICE");
    }

    public static boolean isCommunityAdminOrAbove(Authentication auth, Object principal) {
        return hasAnyRole(auth, principal, "SUPER_ADMIN", "INTERNAL_SERVICE", "ADMIN", "COMMUNITY_ADMIN");
    }

    public static boolean hasAnyRole(Authentication auth, Object principal, String... expectedRoles) {
        Authentication effectiveAuth = auth != null ? auth : SecurityContextHolder.getContext().getAuthentication();
        if (effectiveAuth != null && effectiveAuth.getAuthorities() != null) {
            for (GrantedAuthority authority : effectiveAuth.getAuthorities()) {
                if (matchesAny(authority.getAuthority(), expectedRoles)) {
                    return true;
                }
            }
        }
        Object resolved = resolvePrincipalObject(principal);
        if (resolved instanceof NotificationPrincipal np) {
            for (String role : expectedRoles) {
                if (np.hasRole(role)) {
                    return true;
                }
            }
        }
        if (resolved instanceof UserPrincipal up && up.getAuthorities() != null) {
            for (GrantedAuthority authority : up.getAuthorities()) {
                if (matchesAny(authority.getAuthority(), expectedRoles)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Long resolveCommunityId(Authentication auth, Object principal, Long requestedCommunityId) {
        resolveUserId(principal);
        if (isSuperOrInternal(auth, principal)) {
            if (requestedCommunityId != null) {
                return requestedCommunityId;
            }
            Long callerCommunityId = resolveUserCommunityId(principal);
            if (callerCommunityId != null) {
                return callerCommunityId;
            }
            throw new UnauthorizedActionException("Community scope is required");
        }
        Long callerCommunityId = resolveUserCommunityId(principal);
        if (callerCommunityId == null) {
            throw new UnauthorizedActionException("Authenticated user is not bound to a community");
        }
        if (requestedCommunityId != null && !requestedCommunityId.equals(callerCommunityId)) {
            throw new UnauthorizedActionException("Cross-community access denied");
        }
        return callerCommunityId;
    }

    public static void verifySameCommunity(Authentication auth, Object principal, Long entityCommunityId, String resource) {
        resolveUserId(principal);
        if (isSuperOrInternal(auth, principal)) {
            return;
        }
        Long callerCommunityId = resolveUserCommunityId(principal);
        if (callerCommunityId == null || entityCommunityId == null || !callerCommunityId.equals(entityCommunityId)) {
            throw new UnauthorizedActionException("Cross-community access denied for " + resource);
        }
    }

    private static Object resolvePrincipalObject(Object principal) {
        if (principal != null) {
            return principal;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getPrincipal() : null;
    }

    private static boolean matchesAny(String actual, String... expectedRoles) {
        if (actual == null) {
            return false;
        }
        String cleanActual = actual.startsWith("ROLE_") ? actual.substring(5) : actual;
        for (String expected : expectedRoles) {
            String cleanExpected = expected.startsWith("ROLE_") ? expected.substring(5) : expected;
            if (cleanActual.equalsIgnoreCase(cleanExpected)) {
                return true;
            }
        }
        return false;
    }
}
