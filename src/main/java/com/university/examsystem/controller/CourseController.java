package com.university.examsystem.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.model.Course;
import com.university.examsystem.repository.UserRepository;
import com.university.examsystem.service.CourseService;

import lombok.RequiredArgsConstructor;

/**
 * Course management endpoints.
 *
 * GET    /api/courses              → all active courses
 * GET    /api/courses/{id}         → single course
 * GET    /api/courses/my-courses   → lecturer's own courses
 * POST   /api/courses              → create course (Lecturer)
 * PUT    /api/courses/{id}         → update course (Lecturer)
 * DELETE /api/courses/{id}         → soft delete (Lecturer)
 * POST   /api/courses/{id}/enroll  → enroll student (Admin/Lecturer)
 */
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<Course>> getAllCourses() {
        return ResponseEntity.ok(courseService.getAllCourses());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Course> getCourseById(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getCourseById(id));
    }

    @GetMapping("/my-courses")
    @PreAuthorize("hasRole('LECTURER')")
    public ResponseEntity<List<Course>> getMyCourses(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity.ok(
            courseService.getCoursesByLecturer(lecturerId));
    }

    @PostMapping
    @PreAuthorize("hasRole('LECTURER')")
    public ResponseEntity<Course> createCourse(
            @RequestBody Course course,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity
            .status(201)
            .body(courseService.createCourse(course, lecturerId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('LECTURER')")
    public ResponseEntity<Course> updateCourse(
            @PathVariable Long id,
            @RequestBody Course course,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity.ok(
            courseService.updateCourse(id, course, lecturerId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<Map<String, String>> deleteCourse(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        courseService.deleteCourse(id, lecturerId);
        return ResponseEntity.ok(
            Map.of("message", "Course deactivated successfully"));
    }

    @PostMapping("/{courseId}/enroll/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<Map<String, String>> enrollStudent(
            @PathVariable Long courseId,
            @PathVariable Long studentId) {
        courseService.enrollStudent(courseId, studentId);
        return ResponseEntity.ok(
            Map.of("message", "Student enrolled successfully"));
    }

    // ── Helper: get user ID from JWT principal ────────────────
    private Long getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new ResourceNotFoundException(
                "User", "email", userDetails.getUsername()))
            .getId();
    }
}