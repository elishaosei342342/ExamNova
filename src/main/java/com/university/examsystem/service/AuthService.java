package com.university.examsystem.service;

import java.util.HashSet;
import java.util.Set;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.examsystem.dto.request.LoginRequest;
import com.university.examsystem.dto.request.RegisterRequest;
import com.university.examsystem.dto.response.AuthResponse;
import com.university.examsystem.enums.RoleType;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.model.Role;
import com.university.examsystem.model.User;
import com.university.examsystem.repository.RoleRepository;
import com.university.examsystem.repository.UserRepository;
import com.university.examsystem.security.JwtTokenProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Handles user authentication and registration.
 *
 * Login flow:
 * 1. AuthenticationManager verifies email + password
 * 2. JwtTokenProvider generates a signed token
 * 3. Return token + user info to client
 *
 * Register flow:
 * 1. Validate email not already taken
 * 2. Hash password with BCrypt
 * 3. Assign role
 * 4. Save user
 * 5. Send welcome email
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final EmailService emailService;

    /**
     * Authenticates user and returns JWT token.
     */
    public AuthResponse login(LoginRequest request) {
        // Triggers UserDetailsServiceImpl.loadUserByUsername()
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                request.getEmail(),
                request.getPassword()
            )
        );

        // Generate JWT
        String token = jwtTokenProvider.generateToken(authentication);

        // Get primary role
        String role = authentication.getAuthorities()
            .stream()
            .map(GrantedAuthority::getAuthority)
            .findFirst()
            .orElse("ROLE_STUDENT");

        // Get user details
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new ResourceNotFoundException(
                "User", "email", request.getEmail()));

        log.info("User logged in: {}", request.getEmail());

        return AuthResponse.builder()
            .token(token)
            .userId(user.getId())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .email(user.getEmail())
            .role(role)
            .build();
    }

    /**
     * Registers a new user (called by Admin).
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check email not already taken
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException(
                "Email already registered: " + request.getEmail());
        }

        // Parse and validate role
        RoleType roleType;
        try {
            roleType = RoleType.valueOf("ROLE_" + request.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Invalid role: " + request.getRole() +
                ". Must be ADMIN, LECTURER, or STUDENT");
        }

        // Find role in database
        Role role = roleRepository.findByName(roleType)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Role", "name", roleType));

        // Build and save user
        Set<Role> roles = new HashSet<>();
        roles.add(role);

        User user = User.builder()
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .phoneNumber(request.getPhoneNumber())
            .roles(roles)
            .build();

        userRepository.save(user);
        log.info("New user registered: {} with role: {}",
            request.getEmail(), roleType);

        // Send welcome email in background
        emailService.sendWelcomeEmail(
            user.getEmail(),
            user.getFullName(),
            request.getRole()
        );

        return AuthResponse.builder()
            .userId(user.getId())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .email(user.getEmail())
            .role(roleType.name())
            .build();
    }
}