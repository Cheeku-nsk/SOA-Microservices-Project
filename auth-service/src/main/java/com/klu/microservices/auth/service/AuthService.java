package com.klu.microservices.auth.service;

import com.klu.microservices.auth.dto.*;
import com.klu.microservices.auth.entity.ApprovalStatus;
import com.klu.microservices.auth.entity.Role;
import com.klu.microservices.auth.entity.User;
import com.klu.microservices.auth.exception.*;
import com.klu.microservices.auth.repository.UserRepository;
import com.klu.microservices.auth.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail().trim().toLowerCase())) {
            throw new BadRequestException("Registration Failed", "Email is already in use");
        }
        if (userRepository.existsByEmail(request.getEmail().trim())) {
            throw new BadRequestException("Registration Failed", "Email is already in use");
        }

        Role assignedRole = Role.CUSTOMER;
        if (request.getRole() != null && !request.getRole().isBlank()) {
            String roleUpper = request.getRole().trim().toUpperCase();
            if (roleUpper.equals("ADMIN")) {
                throw new BadRequestException("Registration Failed", "Public registration as ADMIN is not permitted");
            } else if (roleUpper.equals("TECHNICIAN")) {
                assignedRole = Role.TECHNICIAN;
            } else if (roleUpper.equals("CUSTOMER")) {
                assignedRole = Role.CUSTOMER;
            } else {
                throw new BadRequestException("Registration Failed", "Invalid role specified: " + request.getRole());
            }
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(request.getEmail().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(assignedRole);

        if (assignedRole == Role.TECHNICIAN) {
            user.setStatus(ApprovalStatus.PENDING_APPROVAL);
            User savedUser = userRepository.save(user);
            log.info("Registered technician pending approval: {}", savedUser.getEmail());
            return new AuthResponse(
                    null,
                    savedUser.getId(),
                    savedUser.getName(),
                    savedUser.getEmail(),
                    savedUser.getRole().name(),
                    savedUser.getStatus().name(),
                    "Your technician registration request has been submitted. Please wait for administrator approval."
            );
        } else {
            user.setStatus(ApprovalStatus.APPROVED);
            User savedUser = userRepository.save(user);
            String token = jwtUtil.generateToken(savedUser.getEmail(), savedUser.getId(), savedUser.getRole().name());
            log.info("Registered customer: {}", savedUser.getEmail());
            return new AuthResponse(
                    token,
                    savedUser.getId(),
                    savedUser.getName(),
                    savedUser.getEmail(),
                    savedUser.getRole().name(),
                    savedUser.getStatus().name(),
                    "Customer registration successful"
            );
        }
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Authentication Failed", "Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("Authentication Failed", "Invalid email or password");
        }

        if (request.getRole() != null && !request.getRole().isBlank()) {
            String requestedRole = request.getRole().trim().toUpperCase();
            if (!requestedRole.equalsIgnoreCase(user.getRole().name())) {
                throw new UnauthorizedException("Authentication Failed",
                        "Role mismatch: This account is registered as " + user.getRole().name() + ", not " + requestedRole + ".");
            }
        }

        if (user.getRole() == Role.TECHNICIAN) {
            if (user.getStatus() == ApprovalStatus.PENDING_APPROVAL) {
                throw new UnauthorizedException("Authentication Failed", "Your technician registration is pending administrator approval.");
            } else if (user.getStatus() == ApprovalStatus.REJECTED) {
                throw new UnauthorizedException("Authentication Failed", "Your technician registration request was rejected by an administrator.");
            }
        }

        String token = jwtUtil.generateToken(user.getEmail(), user.getId(), user.getRole().name());
        log.info("User logged in: {} ({})", user.getEmail(), user.getRole());

        return new AuthResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name(),
                "Login successful"
        );
    }

    public UserResponse getProfile(String email) {
        if (email == null || email.isBlank()) {
            throw new UnauthorizedException("Unauthorized", "Missing authenticated user email");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found for email: " + email));
        return UserResponse.fromUser(user);
    }

    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest request) {
        if (email == null || email.isBlank()) {
            throw new UnauthorizedException("Unauthorized", "Missing authenticated user email");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found for email: " + email));

        user.setName(request.getName().trim());
        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }
        User saved = userRepository.save(user);
        log.info("Updated profile for user: {}", saved.getEmail());
        return UserResponse.fromUser(saved);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponse::fromUser)
                .toList();
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
        return UserResponse.fromUser(user);
    }

    @Transactional
    public UserResponse updateUserByAdmin(Long id, AdminUpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));

        if (request.getName() != null && !request.getName().isBlank()) {
            user.setName(request.getName().trim());
        }
        if (request.getRole() != null && !request.getRole().isBlank()) {
            try {
                user.setRole(Role.valueOf(request.getRole().trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Validation Error", "Invalid role: " + request.getRole());
            }
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            try {
                user.setStatus(ApprovalStatus.valueOf(request.getStatus().trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Validation Error", "Invalid status: " + request.getStatus());
            }
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        User saved = userRepository.save(user);
        log.info("Admin updated user ID {}: {}", id, saved.getEmail());
        return UserResponse.fromUser(saved);
    }

    @Transactional
    public void deleteUserByAdmin(Long id, String adminEmail) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
        if (adminEmail != null && adminEmail.equalsIgnoreCase(user.getEmail())) {
            throw new BadRequestException("Bad Request", "Administrators cannot delete their own active account");
        }
        userRepository.delete(user);
        log.info("Admin deleted user ID {}: {}", id, user.getEmail());
    }

    public List<UserResponse> getPendingTechnicians() {
        return userRepository.findByRoleAndStatus(Role.TECHNICIAN, ApprovalStatus.PENDING_APPROVAL)
                .stream()
                .map(UserResponse::fromUser)
                .toList();
    }

    public List<UserResponse> getAllTechnicians() {
        return userRepository.findByRole(Role.TECHNICIAN)
                .stream()
                .map(UserResponse::fromUser)
                .toList();
    }

    @Transactional
    public UserResponse approveTechnician(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found with ID: " + id));
        if (user.getRole() != Role.TECHNICIAN) {
            throw new BadRequestException("Approval Failed", "User is not a technician");
        }
        user.setStatus(ApprovalStatus.APPROVED);
        User saved = userRepository.save(user);
        log.info("Approved technician ID {}: {}", id, saved.getEmail());
        return UserResponse.fromUser(saved);
    }

    @Transactional
    public UserResponse rejectTechnician(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found with ID: " + id));
        if (user.getRole() != Role.TECHNICIAN) {
            throw new BadRequestException("Rejection Failed", "User is not a technician");
        }
        user.setStatus(ApprovalStatus.REJECTED);
        User saved = userRepository.save(user);
        log.info("Rejected technician ID {}: {}", id, saved.getEmail());
        return UserResponse.fromUser(saved);
    }
}
