package com.klu.microservices.auth.security;

import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;

/**
 * Validates JWT Bearer tokens (or trusted internal service secrets) directly in auth-service
 * so security cannot be bypassed even if port 2004 is accessed directly.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${app.internal.secret:}")
    private String internalSecret;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String providedInternalSecret = request.getHeader("X-Internal-Secret");
        if (internalSecret != null && !internalSecret.isBlank()
                && providedInternalSecret != null && internalSecret.equals(providedInternalSecret)) {
            UsernamePasswordAuthenticationToken internalAuth = new UsernamePasswordAuthenticationToken(
                    "internal-service", null,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_INTERNAL_SERVICE")));
            internalAuth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(internalAuth);
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            // Strip any spoofable X-User-* headers when unauthenticated
            filterChain.doFilter(stripIdentityHeaders(request, null, null, null), response);
            return;
        }

        String token = authHeader.substring(7).trim();
        String email;
        String role;
        Long userId;

        try {
            email = jwtUtil.extractEmail(token);
            role = jwtUtil.extractRole(token);
            userId = jwtUtil.extractUserId(token);
        } catch (ExpiredJwtException e) {
            log.warn("Expired JWT rejected on {} {}", request.getMethod(), request.getRequestURI());
            sendUnauthorized(response, "JWT token has expired");
            return;
        } catch (Exception e) {
            log.warn("Invalid JWT rejected on {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
            sendUnauthorized(response, "Missing or invalid JWT token");
            return;
        }

        if (email != null && role != null) {
            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    email, null, Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
        }

        filterChain.doFilter(stripIdentityHeaders(request, userId, email, role), response);
    }

    private HttpServletRequest stripIdentityHeaders(HttpServletRequest request, Long userId, String email, String role) {
        return new HttpServletRequestWrapper(request) {
            private final Map<String, String> verifiedHeaders = new HashMap<>();

            {
                if (userId != null) verifiedHeaders.put("X-User-Id", String.valueOf(userId));
                if (email != null) verifiedHeaders.put("X-User-Email", email);
                if (role != null) verifiedHeaders.put("X-User-Role", role);
            }

            @Override
            public String getHeader(String name) {
                for (Map.Entry<String, String> entry : verifiedHeaders.entrySet()) {
                    if (entry.getKey().equalsIgnoreCase(name)) {
                        return entry.getValue();
                    }
                }
                if (isSpoofable(name)) {
                    return null;
                }
                return super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                for (Map.Entry<String, String> entry : verifiedHeaders.entrySet()) {
                    if (entry.getKey().equalsIgnoreCase(name)) {
                        return Collections.enumeration(Collections.singletonList(entry.getValue()));
                    }
                }
                if (isSpoofable(name)) {
                    return Collections.emptyEnumeration();
                }
                return super.getHeaders(name);
            }

            @Override
            public Enumeration<String> getHeaderNames() {
                Set<String> names = new HashSet<>();
                Enumeration<String> original = super.getHeaderNames();
                while (original != null && original.hasMoreElements()) {
                    String n = original.nextElement();
                    if (!isSpoofable(n)) {
                        names.add(n);
                    }
                }
                names.addAll(verifiedHeaders.keySet());
                return Collections.enumeration(names);
            }

            private boolean isSpoofable(String name) {
                return name != null && (name.equalsIgnoreCase("X-User-Id")
                        || name.equalsIgnoreCase("X-User-Email")
                        || name.equalsIgnoreCase("X-User-Role"));
            }
        };
    }

    private void sendUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write(String.format("{\"error\":\"Unauthorized\",\"message\":\"%s\"}", message));
    }
}
