package com.university.examsystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.university.examsystem.security.JwtAuthenticationFilter;
import com.university.examsystem.security.UserDetailsServiceImpl;

import lombok.RequiredArgsConstructor;

/**
 * Master Security Configuration for ExamNova.
 *
 * Key decisions:
 * - STATELESS sessions (JWT handles state, no server-side sessions)
 * - CSRF disabled (safe for REST APIs using JWT)
 * - BCrypt for password hashing (strength 12)
 * - Public endpoints: login, register, static files
 * - Role-based endpoint protection
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity           // Enables @PreAuthorize on controller methods
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * BCrypt password encoder with strength 12.
     * Strength 12 = ~300ms per hash (good balance of security vs speed).
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * Wires our UserDetailsService + PasswordEncoder together.
     * Spring Security uses this to verify login credentials.
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * Exposes the AuthenticationManager bean.
     * Used by AuthService to programmatically authenticate users.
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * The main security filter chain.
     * Defines which endpoints are public vs protected.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            // Disable CSRF — not needed for stateless JWT REST APIs
            .csrf(AbstractHttpConfigurer::disable)

            // Stateless — no HttpSession created or used
            .sessionManagement(session ->
    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
)

            // Define access rules
            .authorizeHttpRequests(auth -> auth

                // ── Public endpoints (no token required) ──
                .requestMatchers(
                    "/api/auth/**",          // Login, Register
                    "/pages/**",             // HTML pages
                    "/css/**",               // Stylesheets
                    "/js/**",                // JavaScript
                    "/favicon.ico"
                ).permitAll()

                // ── Admin only ──
                .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")

                // ── Lecturer only ──
                .requestMatchers("/api/lecturer/**")
                    .hasRole("LECTURER")

                // ── Student only ──
                .requestMatchers("/api/student/**")
                    .hasRole("STUDENT")

                // ── Shared (Lecturer + Admin) ──
                .requestMatchers("/api/courses/**")
                    .hasAnyRole("ADMIN", "LECTURER")

                // ── All other requests need authentication ──
                .anyRequest().authenticated()
            )

            // Register our authentication provider
            .authenticationProvider(authenticationProvider())

            // Add JWT filter BEFORE Spring's default login filter
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}