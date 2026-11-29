package com.klu.microservices.record.security;

import io.jsonwebtoken.Claims;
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

        String providedInternal = request.getHeader("X-Internal-Secret");
        if (internalSecret != null && !internalSecret.isBlank()
                && providedInternal != null && internalSecret.equals(providedInternal)) {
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
            filterChain.doFilter(wrapRequest(request, null, null, null), response);
            return;
        }

        String token = authHeader.substring(7).trim();
        Claims claims;
        try {
            claims = jwtUtil.parseClaims(token);
        } catch (ExpiredJwtException e) {
            log.warn("Expired JWT rejected in record-service on {}", request.getRequestURI());
            sendUnauthorized(response, "JWT token has expired");
            return;
        } catch (Exception e) {
            log.warn("Invalid JWT rejected in record-service on {}: {}", request.getRequestURI(), e.getMessage());
            sendUnauthorized(response, "Missing or invalid JWT token");
            return;
        }

        String email = claims.getSubject();
        Object userIdObj = claims.get("userId");
        Long userId = (userIdObj instanceof Number) ? ((Number) userIdObj).longValue() : null;
        String role = claims.get("role", String.class);

        if (email != null && role != null) {
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    email, null, Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        filterChain.doFilter(wrapRequest(request, userId, email, role), response);
    }

    private HttpServletRequest wrapRequest(HttpServletRequest request, Long userId, String email, String role) {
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
                    if (entry.getKey().equalsIgnoreCase(name)) return entry.getValue();
                }
                if (isSpoofable(name)) return null;
                return super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                for (Map.Entry<String, String> entry : verifiedHeaders.entrySet()) {
                    if (entry.getKey().equalsIgnoreCase(name)) {
                        return Collections.enumeration(Collections.singletonList(entry.getValue()));
                    }
                }
                if (isSpoofable(name)) return Collections.emptyEnumeration();
                return super.getHeaders(name);
            }

            @Override
            public Enumeration<String> getHeaderNames() {
                Set<String> names = new HashSet<>();
                Enumeration<String> original = super.getHeaderNames();
                while (original != null && original.hasMoreElements()) {
                    String n = original.nextElement();
                    if (!isSpoofable(n)) names.add(n);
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
