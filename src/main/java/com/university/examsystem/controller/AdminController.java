package com.university.examsystem.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.university.examsystem.dto.response.UserResponse;
import com.university.examsystem.service.UserService;

import lombok.RequiredArgsConstructor;

/**
 * Admin-only endpoints.
 * All routes protected by @PreAuthorize("hasRole('ADMIN')")
 *
 * GET    /api/admin/users              → all users
 * GET    /api/admin/users/students     → all students
 * GET    /api/admin/users/lecturers    → all lecturers
 * GET    /api/admin/users/{id}         → single user
 * GET    /api/admin/users/search       → search users
 * PUT    /api/admin/users/{id}/toggle  → enable/disable user
 * PUT    /api/admin/users/{id}/reset-password → reset password
 * DELETE /api/admin/users/{id}         → delete user
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/users/students")
    public ResponseEntity<List<UserResponse>> getAllStudents() {
        return ResponseEntity.ok(userService.getAllStudents());
    }

    @GetMapping("/users/lecturers")
    public ResponseEntity<List<UserResponse>> getAllLecturers() {
        return ResponseEntity.ok(userService.getAllLecturers());
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/users/search")
    public ResponseEntity<List<UserResponse>> searchUsers(
            @RequestParam String query) {
        return ResponseEntity.ok(userService.searchUsers(query));
    }

    @PutMapping("/users/{id}/toggle")
    public ResponseEntity<UserResponse> toggleUserStatus(
            @PathVariable Long id) {
        return ResponseEntity.ok(userService.toggleUserStatus(id));
    }

    @PutMapping("/users/{id}/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        userService.resetPassword(id, body.get("newPassword"));
        return ResponseEntity.ok(
            Map.of("message", "Password reset successfully"));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Map<String, String>> deleteUser(
            @PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(
            Map.of("message", "User deleted successfully"));
    }
}