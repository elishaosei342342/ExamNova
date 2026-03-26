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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.university.examsystem.dto.request.SubmitExamRequest;
import com.university.examsystem.dto.response.ExamResponse;
import com.university.examsystem.dto.response.ResultResponse;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.repository.UserRepository;
import com.university.examsystem.service.ExamService;
import com.university.examsystem.service.ExamSessionService;
import com.university.examsystem.service.ResultService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Student-facing endpoints.
 *
 * GET    /api/student/exams              → available exams
 * GET    /api/student/courses            → enrolled courses
 * POST   /api/student/exams/{id}/start  → start exam session
 * POST   /api/student/answers/save       → save single answer
 * POST   /api/student/exams/submit       → submit exam
 * POST   /api/student/violations/tab     → log tab switch
 * POST   /api/student/violations/screen  → log fullscreen exit
 * GET    /api/student/results            → my results
 * GET    /api/student/results/{examId}   → result for one exam
 */
@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentController {

    private final ExamService examService;
    private final ExamSessionService sessionService;
    private final ResultService resultService;
    private final UserRepository userRepository;

    // ── Exams ─────────────────────────────────────────────────

    @GetMapping("/exams")
    public ResponseEntity<List<ExamResponse>> getAvailableExams(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long studentId = getUserId(userDetails);
        return ResponseEntity.ok(
            examService.getAvailableExamsForStudent(studentId));
    }

    @PostMapping("/exams/{examId}/start")
    public ResponseEntity<Map<String, Object>> startExam(
            @PathVariable Long examId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {
        Long studentId = getUserId(userDetails);
        String ip = request.getRemoteAddr();
        String ua = request.getHeader("User-Agent");
        return ResponseEntity.ok(
            sessionService.startExam(examId, studentId, ip, ua));
    }

    // ── Answer saving ─────────────────────────────────────────

    @PostMapping("/answers/save")
    public ResponseEntity<Map<String, String>> saveAnswer(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long studentId = getUserId(userDetails);
        Long sessionId = Long.parseLong(body.get("sessionId").toString());
        Long questionId = Long.parseLong(body.get("questionId").toString());
        String answerText = body.get("answerText").toString();
        sessionService.saveAnswer(sessionId, questionId,
            answerText, studentId);
        return ResponseEntity.ok(Map.of("message", "Answer saved"));
    }

    // ── Exam submission ───────────────────────────────────────

    @PostMapping("/exams/submit")
    public ResponseEntity<Map<String, String>> submitExam(
            @Valid @RequestBody SubmitExamRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long studentId = getUserId(userDetails);
        sessionService.submitExam(request, studentId);

        // Calculate and store result immediately after submission
        resultService.calculateResult(request.getSessionId());

        return ResponseEntity.ok(
            Map.of("message", "Exam submitted successfully"));
    }

    // ── Anti-cheat reporting ──────────────────────────────────

    @PostMapping("/violations/tab")
    public ResponseEntity<Map<String, String>> logTabSwitch(
            @RequestBody Map<String, Long> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long studentId = getUserId(userDetails);
        sessionService.logTabSwitch(body.get("sessionId"), studentId);
        return ResponseEntity.ok(Map.of("message", "Logged"));
    }

    @PostMapping("/violations/screen")
    public ResponseEntity<Map<String, String>> logFullscreenViolation(
            @RequestBody Map<String, Long> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long studentId = getUserId(userDetails);
        sessionService.logFullscreenViolation(
            body.get("sessionId"), studentId);
        return ResponseEntity.ok(Map.of("message", "Logged"));
    }

    // ── Results ───────────────────────────────────────────────

    @GetMapping("/results")
    public ResponseEntity<List<ResultResponse>> getMyResults(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long studentId = getUserId(userDetails);
        return ResponseEntity.ok(resultService.getMyResults(studentId));
    }

    @GetMapping("/results/{examId}")
    public ResponseEntity<ResultResponse> getMyResultForExam(
            @PathVariable Long examId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long studentId = getUserId(userDetails);
        return ResponseEntity.ok(
            resultService.getMyResultForExam(studentId, examId));
    }

    // ── Helper ────────────────────────────────────────────────
    private Long getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new ResourceNotFoundException(
                "User", "email", userDetails.getUsername()))
            .getId();
    }
}