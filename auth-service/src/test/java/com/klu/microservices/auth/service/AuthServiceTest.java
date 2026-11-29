package com.klu.microservices.auth.service;

import com.klu.microservices.auth.dto.AuthResponse;
import com.klu.microservices.auth.dto.LoginRequest;
import com.klu.microservices.auth.dto.RegisterRequest;
import com.klu.microservices.auth.dto.UserResponse;
import com.klu.microservices.auth.entity.ApprovalStatus;
import com.klu.microservices.auth.entity.Role;
import com.klu.microservices.auth.entity.User;
import com.klu.microservices.auth.repository.UserRepository;
import com.klu.microservices.auth.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests (JUnit 5 + AssertJ)")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Spy
    private JwtUtil jwtUtil = new JwtUtil();

    @InjectMocks
    private AuthService authService;

    private User savedCustomer;
    private User pendingTech;

    @BeforeEach
    void setUp() {
        savedCustomer = new User();
        savedCustomer.setId(1L);
        savedCustomer.setName("Alice");
        savedCustomer.setEmail("alice@example.com");
        savedCustomer.setPassword(passwordEncoder.encode("Secret@123"));
        savedCustomer.setRole(Role.CUSTOMER);
        savedCustomer.setStatus(ApprovalStatus.APPROVED);

        pendingTech = new User();
        pendingTech.setId(2L);
        pendingTech.setName("Bob Tech");
        pendingTech.setEmail("bob@example.com");
        pendingTech.setPassword(passwordEncoder.encode("Secret@123"));
        pendingTech.setRole(Role.TECHNICIAN);
        pendingTech.setStatus(ApprovalStatus.PENDING_APPROVAL);
    }

    @Test
    @DisplayName("Customer registration issues JWT and sets APPROVED status")
    void registerCustomerIssuesJwt() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Alice");
        req.setEmail("alice@example.com");
        req.setPassword("Secret@123");
        req.setRole("CUSTOMER");

        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(savedCustomer);

        AuthResponse res = authService.register(req);

        assertThat(res.getToken()).isNotBlank();
        assertThat(res.getRole()).isEqualTo("CUSTOMER");
        assertThat(res.getStatus()).isEqualTo("APPROVED");
    }

    @Test
    @DisplayName("Technician registration sets PENDING_APPROVAL without issuing JWT")
    void registerTechnicianRemainsPending() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Bob Tech");
        req.setEmail("bob@example.com");
        req.setPassword("Secret@123");
        req.setRole("TECHNICIAN");

        when(userRepository.existsByEmail("bob@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(pendingTech);

        AuthResponse res = authService.register(req);

        assertThat(res.getToken()).isNull();
        assertThat(res.getRole()).isEqualTo("TECHNICIAN");
        assertThat(res.getStatus()).isEqualTo("PENDING_APPROVAL");
    }

    @Test
    @DisplayName("Public registration as ADMIN is rejected")
    void rejectPublicAdminRegistration() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Hacker");
        req.setEmail("hacker@example.com");
        req.setPassword("Secret@123");
        req.setRole("ADMIN");

        when(userRepository.existsByEmail("hacker@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Public registration as ADMIN is not permitted");
    }

    @Test
    @DisplayName("Pending technician login is blocked until admin approval")
    void rejectPendingTechnicianLogin() {
        LoginRequest req = new LoginRequest();
        req.setEmail("bob@example.com");
        req.setPassword("Secret@123");
        req.setRole("TECHNICIAN");

        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(pendingTech));

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("pending administrator approval");
    }

    @Test
    @DisplayName("Role mismatch on login is rejected")
    void rejectRoleMismatchOnLogin() {
        LoginRequest req = new LoginRequest();
        req.setEmail("alice@example.com");
        req.setPassword("Secret@123");
        req.setRole("ADMIN");

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(savedCustomer));

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Role mismatch");
    }

    @Test
    @DisplayName("Admin approval transitions technician to APPROVED")
    void approveTechnicianSucceeds() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(pendingTech));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = authService.approveTechnician(2L);

        assertThat(res.getStatus()).isEqualTo(ApprovalStatus.APPROVED);
        assertThat(res.getRole()).isEqualTo(Role.TECHNICIAN);
    }

    @Test
    @DisplayName("Admin rejection transitions technician to REJECTED")
    void rejectTechnicianSucceeds() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(pendingTech));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = authService.rejectTechnician(2L);

        assertThat(res.getStatus()).isEqualTo(ApprovalStatus.REJECTED);
    }

    @Test
    @DisplayName("Profile retrieval and update preserve role while hashing new password")
    void profileGetAndUpdate() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(savedCustomer));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse profile = authService.getProfile("alice@example.com");
        assertThat(profile.getEmail()).isEqualTo("alice@example.com");

        com.klu.microservices.auth.dto.UpdateProfileRequest update = new com.klu.microservices.auth.dto.UpdateProfileRequest();
        update.setName("Alice Pro");
        update.setNewPassword("Updated@123");

        UserResponse updated = authService.updateProfile("alice@example.com", update);
        assertThat(updated.getName()).isEqualTo("Alice Pro");
        assertThat(passwordEncoder.matches("Updated@123", savedCustomer.getPassword())).isTrue();
    }

    @Test
    @DisplayName("Login fails with invalid credentials")
    void rejectInvalidCredentials() {
        LoginRequest req = new LoginRequest();
        req.setEmail("alice@example.com");
        req.setPassword("WrongPass");

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(savedCustomer));

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid email or password");
    }
}
