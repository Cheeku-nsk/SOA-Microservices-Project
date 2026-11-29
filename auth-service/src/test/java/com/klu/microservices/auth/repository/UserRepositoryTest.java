package com.klu.microservices.auth.repository;

import com.klu.microservices.auth.entity.ApprovalStatus;
import com.klu.microservices.auth.entity.Role;
import com.klu.microservices.auth.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("UserRepository JPA Integration Tests")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Persists and queries users by email, role, and approval status")
    void savesAndQueriesUsers() {
        User tech = new User();
        tech.setName("Repo Tech");
        tech.setEmail("repo.tech@precisionauto.com");
        tech.setPassword("encoded");
        tech.setRole(Role.TECHNICIAN);
        tech.setStatus(ApprovalStatus.PENDING_APPROVAL);
        userRepository.save(tech);

        Optional<User> found = userRepository.findByEmail("repo.tech@precisionauto.com");
        assertThat(found).isPresent();
        assertThat(userRepository.existsByEmail("repo.tech@precisionauto.com")).isTrue();
        assertThat(userRepository.existsByRole(Role.TECHNICIAN)).isTrue();

        List<User> pending = userRepository.findByRoleAndStatus(Role.TECHNICIAN, ApprovalStatus.PENDING_APPROVAL);
        assertThat(pending).extracting(User::getEmail).contains("repo.tech@precisionauto.com");
    }
}
