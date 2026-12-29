package com.scanin.config;

import com.scanin.dao.entity.User;
import com.scanin.dao.repository.UserRepository;
import com.scanin.util.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import java.time.LocalTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    @Value("${initial-admin.username:}")
    private String initialAdminUsername;
    @Value("${initial-admin.password:}")
    private String initialAdminPassword;

    @Override
    public void run(String... args) {
        if (initialAdminUsername == null || initialAdminUsername.isBlank()
                || !initialAdminUsername.trim().matches("[A-Za-z0-9._-]{3,50}")
                || initialAdminPassword == null || initialAdminPassword.length() < 12) {
            log.info("Initial admin not created; configure initial admin environment variables.");
            return;
        }
        String username = initialAdminUsername.trim().toLowerCase();
        User admin = userRepository.findByEmployeeCode("EMP-000").orElseGet(() -> User.builder()
                .employeeCode("EMP-000")
                .fullName("Sistem Admin (HR)")
                .position("HR Menecer")
                .role(Role.ADMIN)
                .shiftStartTime(LocalTime.of(9, 0))
                .shiftEndTime(LocalTime.of(18, 0))
                .build());
        if (userRepository.findByUsername(username).filter(existing -> !existing.getId().equals(admin.getId())).isPresent()) {
            log.error("Initial admin username is already assigned to another account.");
            return;
        }
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(initialAdminPassword));
        admin.setActive(true);
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        log.info("Initial admin created or rotated; password omitted from logs.");
    }
}
