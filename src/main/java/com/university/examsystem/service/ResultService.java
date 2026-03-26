package com.university.examsystem.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.examsystem.dto.response.ResultResponse;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.exception.UnauthorizedException;
import com.university.examsystem.model.Exam;
import com.university.examsystem.model.ExamSession;
import com.university.examsystem.model.Result;
import com.university.examsystem.model.User;
import com.university.examsystem.repository.AnswerRepository;
import com.university.examsystem.repository.ExamRepository;
import com.university.examsystem.repository.ExamSessionRepository;
import com.university.examsystem.repository.ResultRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Calculates, stores, and releases exam results.
 *
 * Grade scale:
 * A = 80-100%, B = 70-79%, C = 60-69%, D = 50-59%, F = 0-49%
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ResultService {

    private final ResultRepository resultRepository;
    private final ExamSessionRepository sessionRepository;
    private final AnswerRepository answerRepository;
    private final ExamRepository examRepository;
    private final EmailService emailService;

    /**
     * Calculates and saves result for a submitted session.
     * Called after exam submission.
     */
    @Transactional
    public ResultResponse calculateResult(Long sessionId) {
        ExamSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "ExamSession", "id", sessionId));

        Exam exam = session.getExam();
        User student = session.getStudent();

        // Sum marks from all graded answers using repository
Integer marksObtained = answerRepository
    .sumMarksAwardedBySession(session.getId());
if (marksObtained == null) marksObtained = 0;

        int totalMarks = exam.getTotalMarks();
        double percentage = totalMarks > 0
            ? (marksObtained * 100.0) / totalMarks
            : 0.0;

        String grade = calculateGrade(percentage);
        boolean passed = marksObtained >= exam.getPassingMarks();

        Result result = Result.builder()
            .student(student)
            .exam(exam)
            .session(session)
            .totalMarksObtained(marksObtained)
            .totalMarksAvailable(totalMarks)
            .percentage(percentage)
            .grade(grade)
            .passed(passed)
            .build();

        Result saved = resultRepository.save(result);
        log.info("Result calculated for session {}: {}%", sessionId, percentage);
        return toResponse(saved);
    }

    /**
     * Lecturer releases results — students can now see them.
     */
    @Transactional
    public void releaseResults(Long examId, Long lecturerId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Exam", "id", examId));

        if (!exam.getCreatedBy().getId().equals(lecturerId)) {
            throw new UnauthorizedException(
                "You did not create this exam");
        }

        List<Result> results = resultRepository.findByExamId(examId);
        results.forEach(result -> {
            result.setReleased(true);
            result.setReleasedAt(LocalDateTime.now());
            resultRepository.save(result);

            // Notify student by email
            emailService.sendResultPublishedEmail(
                result.getStudent().getEmail(),
                result.getStudent().getFullName(),
                exam.getTitle(),
                result.getGrade()
            );
        });

        log.info("Results released for exam: {}", examId);
    }

    public List<ResultResponse> getResultsByExam(Long examId) {
        return resultRepository.findByExamId(examId)
            .stream().map(this::toResponse)
            .collect(Collectors.toList());
    }

    public List<ResultResponse> getMyResults(Long studentId) {
        return resultRepository.findByStudentIdAndReleasedTrue(studentId)
            .stream().map(this::toResponse)
            .collect(Collectors.toList());
    }

    public ResultResponse getMyResultForExam(Long studentId, Long examId) {
        Result result = resultRepository
            .findByStudentIdAndExamId(studentId, examId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Result", "examId", examId));

        if (!result.isReleased()) {
            throw new UnauthorizedException(
                "Results have not been released yet");
        }
        return toResponse(result);
    }

    // ── Grade calculation ─────────────────────────────────────
    private String calculateGrade(double percentage) {
        if (percentage >= 80) return "A";
        if (percentage >= 70) return "B";
        if (percentage >= 60) return "C";
        if (percentage >= 50) return "D";
        return "F";
    }

    // ── Entity → DTO ──────────────────────────────────────────
    public ResultResponse toResponse(Result result) {
        return ResultResponse.builder()
            .id(result.getId())
            .studentName(result.getStudent().getFullName())
            .studentEmail(result.getStudent().getEmail())
            .examTitle(result.getExam().getTitle())
            .courseCode(result.getExam().getCourse().getCourseCode())
            .totalMarksObtained(result.getTotalMarksObtained())
            .totalMarksAvailable(result.getTotalMarksAvailable())
            .percentage(result.getPercentage())
            .grade(result.getGrade())
            .passed(result.isPassed())
            .released(result.isReleased())
            .calculatedAt(result.getCalculatedAt())
            .releasedAt(result.getReleasedAt())
            .build();
    }
}