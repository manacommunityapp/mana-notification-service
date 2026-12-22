package com.manacommunity.notification.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String INTERNAL_SERVICE_HEADER = "X-Internal-Service-Key";

    private final JwtTokenValidator tokenValidator;

    @Value("${notification.internal.service-key:}")
    private String internalServiceKey;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String providedServiceKey = request.getHeader(INTERNAL_SERVICE_HEADER);
        if (StringUtils.hasText(internalServiceKey) && StringUtils.hasText(providedServiceKey)
                && MessageDigest.isEqual(
                        internalServiceKey.getBytes(StandardCharsets.UTF_8),
                        providedServiceKey.getBytes(StandardCharsets.UTF_8))) {
            NotificationPrincipal principal = new NotificationPrincipal(
                    0L, null, "internal-service", List.of("INTERNAL_SERVICE", "SUPER_ADMIN"));
            List<SimpleGrantedAuthority> authorities = List.of(
                    new SimpleGrantedAuthority("ROLE_INTERNAL_SERVICE"),
                    new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(principal, null, authorities);
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } else {
            extractToken(request)
                    .flatMap(tokenValidator::validateAndExtract)
                    .ifPresent(claims -> authenticate(request, claims));
        }

        filterChain.doFilter(request, response);
    }

    private Optional<String> extractToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return Optional.of(header.substring(7));
        }
        return Optional.empty();
    }

    private void authenticate(HttpServletRequest request, Claims claims) {
        Long userId = extractLongClaim(claims, "userId");
        if (userId == null) {
            userId = extractLongClaim(claims, "uid");
        }
        Long commId = extractLongClaim(claims, "communityId");

        List<String> roleNames = new ArrayList<>();
        Object rolesObj = claims.get("roles");
        if (rolesObj instanceof Collection<?> col) {
            for (Object item : col) {
                if (item != null) {
                    roleNames.add(normalizeRole(String.valueOf(item)));
                }
            }
        }
        String singleRole = claims.get("role", String.class);
        if (StringUtils.hasText(singleRole)) {
            String norm = normalizeRole(singleRole);
            if (!roleNames.contains(norm)) {
                roleNames.add(norm);
            }
        }

        List<SimpleGrantedAuthority> authorities = roleNames.stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toList();

        NotificationPrincipal principal = new NotificationPrincipal(userId, commId, claims.getSubject(), roleNames);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, authorities);
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private String normalizeRole(String raw) {
        String trimmed = raw.trim().toUpperCase();
        return trimmed.startsWith("ROLE_") ? trimmed.substring(5) : trimmed;
    }

    private Long extractLongClaim(Claims claims, String name) {
        Object val = claims.get(name);
        if (val instanceof Number num) {
            return num.longValue();
        }
        if (val instanceof String str && StringUtils.hasText(str)) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
