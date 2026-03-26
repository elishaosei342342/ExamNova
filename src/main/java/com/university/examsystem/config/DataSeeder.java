package com.university.examsystem.config;

import java.util.HashSet;
import java.util.Set;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.university.examsystem.enums.RoleType;
import com.university.examsystem.model.Role;
import com.university.examsystem.model.User;
import com.university.examsystem.repository.RoleRepository;
import com.university.examsystem.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Runs ONCE on application startup.
 * Seeds the database with:
 * - 3 roles (ADMIN, LECTURER, STUDENT)
 * - 1 default admin account
 *
 * Safe to run multiple times — checks before inserting.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedRoles();
        seedAdminUser();
    }

    private void seedRoles() {
        for (RoleType roleType : RoleType.values()) {
            if (roleRepository.findByName(roleType).isEmpty()) {
                roleRepository.save(new Role(null, roleType));
                log.info("Role created: {}", roleType);
            }
        }
    }

    private void seedAdminUser() {
        String adminEmail = "admin@examnova.com";
        if (userRepository.existsByEmail(adminEmail)) {
            log.info("Admin already exists — skipping seed");
            return;
        }

        Role adminRole = roleRepository
            .findByName(RoleType.ROLE_ADMIN)
            .orElseThrow();

        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);

        User admin = User.builder()
            .firstName("System")
            .lastName("Admin")
            .email(adminEmail)
            .password(passwordEncoder.encode("Admin@1234"))
            .roles(roles)
            .build();

        userRepository.save(admin);
        log.info("Default admin created: {}", adminEmail);
        log.info("Admin password: Admin@1234");
        log.info("*** CHANGE THIS PASSWORD IN PRODUCTION ***");
    }
}