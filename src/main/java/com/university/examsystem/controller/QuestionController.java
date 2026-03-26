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

import com.university.examsystem.dto.request.QuestionRequest;
import com.university.examsystem.dto.response.QuestionResponse;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.repository.UserRepository;
import com.university.examsystem.service.QuestionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Question bank endpoints (Lecturer only).
 *
 * GET    /api/questions/course/{courseId} → all questions for course
 * GET    /api/questions/{id}              → single question
 * POST   /api/questions                  → create question
 * PUT    /api/questions/{id}             → update question
 * DELETE /api/questions/{id}             → soft delete
 */
@RestController
@RequestMapping("/api/questions")
@PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;
    private final UserRepository userRepository;

    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<QuestionResponse>> getQuestionsByCourse(
            @PathVariable Long courseId) {
        return ResponseEntity.ok(
            questionService.getQuestionsByCourse(courseId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<QuestionResponse> getQuestionById(
            @PathVariable Long id) {
        return ResponseEntity.ok(questionService.getQuestionById(id));
    }

    @PostMapping
    public ResponseEntity<QuestionResponse> createQuestion(
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity
            .status(201)
            .body(questionService.createQuestion(request, lecturerId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<QuestionResponse> updateQuestion(
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        return ResponseEntity.ok(
            questionService.updateQuestion(id, request, lecturerId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteQuestion(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long lecturerId = getUserId(userDetails);
        questionService.deleteQuestion(id, lecturerId);
        return ResponseEntity.ok(
            Map.of("message", "Question deleted successfully"));
    }

    private Long getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new ResourceNotFoundException(
                "User", "email", userDetails.getUsername()))
            .getId();
    }
}