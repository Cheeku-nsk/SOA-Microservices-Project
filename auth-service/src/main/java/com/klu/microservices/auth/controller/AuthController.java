package com.klu.microservices.auth.controller;

import com.klu.microservices.auth.dto.*;
import com.klu.microservices.auth.exception.ForbiddenException;
import com.klu.microservices.auth.exception.UnauthorizedException;
import com.klu.microservices.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getProfile(
            @RequestHeader(value = "X-User-Email", required = false) String headerEmail) {
        String email = resolveAuthenticatedEmail(headerEmail);
        return ResponseEntity.ok(authService.getProfile(email));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @RequestHeader(value = "X-User-Email", required = false) String headerEmail) {
        String email = resolveAuthenticatedEmail(headerEmail);
        return ResponseEntity.ok(authService.updateProfile(email, request));
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        return ResponseEntity.ok(authService.getAllUsers());
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        return ResponseEntity.ok(authService.getUserById(id));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AdminUpdateUserRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        return ResponseEntity.ok(authService.updateUserByAdmin(id, request));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> deleteUser(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Email", required = false) String headerEmail,
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        authService.deleteUserByAdmin(id, resolveAuthenticatedEmail(headerEmail));
        return ResponseEntity.ok(Map.of("message", "User deleted successfully", "userId", id));
    }

    @GetMapping("/technicians/pending")
    public ResponseEntity<List<UserResponse>> getPendingTechnicians(
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        return ResponseEntity.ok(authService.getPendingTechnicians());
    }

    @GetMapping("/technicians")
    public ResponseEntity<List<UserResponse>> getAllTechnicians(
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        return ResponseEntity.ok(authService.getAllTechnicians());
    }

    @PutMapping("/technicians/{id}/approve")
    public ResponseEntity<UserResponse> approveTechnician(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        return ResponseEntity.ok(authService.approveTechnician(id));
    }

    @PutMapping("/technicians/{id}/reject")
    public ResponseEntity<UserResponse> rejectTechnician(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {
        requireAdmin(headerRole);
        return ResponseEntity.ok(authService.rejectTechnician(id));
    }

    private void requireAdmin(String headerRole) {
        if (!isAdmin(headerRole)) {
            throw new ForbiddenException("Access restricted to administrators");
        }
    }

    private boolean isAdmin(String headerRole) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getAuthorities() != null
                && !auth.getAuthorities().isEmpty()) {
            return auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));
        }
        return "ADMIN".equalsIgnoreCase(headerRole);
    }

    private String resolveAuthenticatedEmail(String headerEmail) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof String principal
                && !"anonymousUser".equals(principal)) {
            return principal;
        }
        if (headerEmail == null || headerEmail.isBlank()) {
            throw new UnauthorizedException("Unauthorized", "Missing authenticated user credentials");
        }
        return headerEmail.trim();
    }
}
