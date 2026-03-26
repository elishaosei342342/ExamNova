package com.university.examsystem.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.university.examsystem.dto.request.ExamRequest;
import com.university.examsystem.dto.response.ExamResponse;
import com.university.examsystem.dto.response.ResultResponse;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.repository.UserRepository;
import com.university.examsystem.service.ExamService;
import com.university.examsystem.service.ResultService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Exam management endpoints.
 *
 * GET    /api/exams                     → all exams (Admin)
 * GET    /api/exams/{id}                → single exam
 * GET    /api/exams/my-exams            → lecturer's exams
 * POST   /api/exams                     → create exam (Lecturer)
 * PUT    /api/exams/{id}/publish        → publish exam (Lecturer)
 * PUT    /api/exams/{id}/cancel         → cancel exam (Lecturer)
 * GET    /api/exams/{id}/results        → exam results (Lecturer)
 * PUT    /api/exams/{id}/release        → release results (Lecturer)
 */
@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;
    private final ResultService resultService;
    private final UserRepository userRepository;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ExamResponse>> getAllExams() {
        return ResponseEntity.ok(examService.getAllExams());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER','STUDENT')")
    public ResponseEntity<ExamResponse> getExamById(@PathVariable Long id) {
        return ResponseEntity.ok(examService.getExamById(id));
    }

    @GetMapping("/my-exams")
    @PreAuthorize("hasRole('LECTURER')")
    public ResponseEntity<List<ExamResponse>> getMyExams(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity.ok(
            examService.getExamsByLecturer(lecturerId));
    }

    @PostMapping
    @PreAuthorize("hasRole('LECTURER')")
    public ResponseEntity<ExamResponse> createExam(
            @Valid @RequestBody ExamRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity
            .status(201)
            .body(examService.createExam(request, lecturerId));
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasRole('LECTURER')")
    public ResponseEntity<ExamResponse> publishExam(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity.ok(examService.publishExam(id, lecturerId));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public ResponseEntity<ExamResponse> cancelExam(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity.ok(examService.cancelExam(id, lecturerId));
    }

    @GetMapping("/{id}/results")
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public ResponseEntity<List<ResultResponse>> getExamResults(
            @PathVariable Long id) {
        return ResponseEntity.ok(resultService.getResultsByExam(id));
    }

    @PutMapping("/{id}/release")
    @PreAuthorize("hasRole('LECTURER')")
    public ResponseEntity<Map<String, String>> releaseResults(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        resultService.releaseResults(id, lecturerId);
        return ResponseEntity.ok(
            Map.of("message", "Results released successfully"));
    }

    private Long getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new ResourceNotFoundException(
                "User", "email", userDetails.getUsername()))
            .getId();
    }
}