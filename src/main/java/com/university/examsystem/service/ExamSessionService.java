package com.university.examsystem.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.examsystem.dto.request.SubmitExamRequest;
import com.university.examsystem.dto.response.QuestionResponse;
import com.university.examsystem.enums.ExamStatus;
import com.university.examsystem.enums.QuestionType;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.exception.UnauthorizedException;
import com.university.examsystem.model.Answer;
import com.university.examsystem.model.Exam;
import com.university.examsystem.model.ExamSession;
import com.university.examsystem.model.Question;
import com.university.examsystem.model.User;
import com.university.examsystem.repository.AnswerRepository;
import com.university.examsystem.repository.ExamRepository;
import com.university.examsystem.repository.ExamSessionRepository;
import com.university.examsystem.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Manages the live exam experience:
 * - Starting exam sessions
 * - Saving answers in real-time
 * - Submitting exams
 * - Auto-submitting expired sessions
 * - Anti-cheat logging
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExamSessionService {

    private final ExamSessionRepository sessionRepository;
    private final ExamRepository examRepository;
    private final UserRepository userRepository;
    private final AnswerRepository answerRepository;
    private final QuestionService questionService;

    /**
     * Starts a new exam session for a student.
     * Returns the exam questions WITHOUT correct answers.
     */
    @Transactional
    public Map<String, Object> startExam(Long examId, Long studentId,
            String ipAddress, String userAgent) {

        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Exam", "id", examId));

        // Validate exam is currently ongoing
        if (exam.getStatus() != ExamStatus.ONGOING) {
            throw new IllegalStateException(
                "Exam is not currently available. Status: " + exam.getStatus());
        }

        // Check student hasn't exceeded attempt limit
        long attempts = sessionRepository
            .countByStudentIdAndExamId(studentId, examId);
        if (attempts >= exam.getMaxAttempts()) {
            throw new IllegalStateException(
                "Maximum attempts reached for this exam");
        }

        // Check no active session already exists
        if (sessionRepository.existsByStudentIdAndExamIdAndSubmittedFalse(
                studentId, examId)) {
            throw new IllegalStateException(
                "You already have an active session for this exam");
        }

        User student = userRepository.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Student", "id", studentId));

        // Create session
        ExamSession session = ExamSession.builder()
            .student(student)
            .exam(exam)
            .ipAddress(ipAddress)
            .userAgent(userAgent)
            .build();
        ExamSession saved = sessionRepository.save(session);

        // Get questions for this exam (without correct answers)
        List<QuestionResponse> questions = exam.getExamQuestions()
            .stream()
            .map(eq -> questionService.toStudentResponse(eq.getQuestion()))
            .collect(Collectors.toList());

        log.info("Exam session started: student={}, exam={}", studentId, examId);

        return Map.of(
            "sessionId", saved.getId(),
            "examTitle", exam.getTitle(),
            "durationMinutes", exam.getDurationMinutes(),
            "totalQuestions", exam.getTotalQuestions(),
            "questions", questions,
            "startedAt", saved.getStartedAt().toString()
        );
    }

    /**
     * Saves a single answer (called on each answer change).
     * Uses upsert pattern — creates or updates the answer.
     */
    @Transactional
    public void saveAnswer(Long sessionId, Long questionId,
            String answerText, Long studentId) {
        ExamSession session = getValidatedSession(sessionId, studentId);

        // Find existing answer or create new one
        Answer answer = answerRepository
            .findBySessionIdAndQuestionId(sessionId, questionId)
            .orElse(Answer.builder()
                .session(session)
                .question(session.getExam().getExamQuestions()
                    .stream()
                    .filter(eq -> eq.getQuestion().getId().equals(questionId))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException(
                        "Question", "id", questionId))
                    .getQuestion())
                .build());

        answer.setAnswerText(answerText);
        answerRepository.save(answer);
    }

    /**
     * Final exam submission — grades all non-essay questions.
     */
    @Transactional
    public void submitExam(SubmitExamRequest request, Long studentId) {
        ExamSession session = getValidatedSession(
            request.getSessionId(), studentId);

        if (session.isSubmitted()) {
            throw new IllegalStateException("Exam already submitted");
        }

        // Save all answers from the final payload
        request.getAnswers().forEach((questionId, answerText) ->
            saveAnswer(request.getSessionId(), questionId,
                answerText, studentId));

        // Auto-grade non-essay questions
        gradeObjectiveQuestions(session);

        // Mark session as submitted
        session.setSubmitted(true);
        session.setSubmittedAt(LocalDateTime.now());
        sessionRepository.save(session);

        log.info("Exam submitted: session={}, student={}", 
            request.getSessionId(), studentId);
    }

    /**
     * Logs tab switching (anti-cheat).
     */
    @Transactional
    public void logTabSwitch(Long sessionId, Long studentId) {
        ExamSession session = getValidatedSession(sessionId, studentId);
        session.setTabSwitchCount(session.getTabSwitchCount() + 1);
        sessionRepository.save(session);
        log.warn("Tab switch detected: session={}, count={}",
            sessionId, session.getTabSwitchCount());
    }

    /**
     * Logs fullscreen violation (anti-cheat).
     */
    @Transactional
    public void logFullscreenViolation(Long sessionId, Long studentId) {
        ExamSession session = getValidatedSession(sessionId, studentId);
        session.setFullscreenViolation(true);
        sessionRepository.save(session);
        log.warn("Fullscreen violation: session={}", sessionId);
    }

    /**
     * Scheduled job — auto-submits expired sessions every minute.
     */
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void autoSubmitExpiredSessions() {
        List<ExamSession> expired =
            sessionRepository.findExpiredSessions(LocalDateTime.now());

        expired.forEach(session -> {
            gradeObjectiveQuestions(session);
            session.setSubmitted(true);
            session.setAutoSubmitted(true);
            session.setSubmittedAt(LocalDateTime.now());
            sessionRepository.save(session);
            log.info("Auto-submitted session: {}", session.getId());
        });
    }

    // ── Private helpers ───────────────────────────────────────

    private ExamSession getValidatedSession(Long sessionId, Long studentId) {
        ExamSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "ExamSession", "id", sessionId));

        if (!session.getStudent().getId().equals(studentId)) {
            throw new UnauthorizedException(
                "This session does not belong to you");
        }
        return session;
    }

    private void gradeObjectiveQuestions(ExamSession session) {
        List<Answer> answers = answerRepository
            .findBySessionId(session.getId());

        answers.forEach(answer -> {
            Question question = answer.getQuestion();

            // Skip essays — they need manual grading
            if (question.getQuestionType() == QuestionType.ESSAY) {
                return;
            }

            String correct = question.getCorrectAnswer();
            String given = answer.getAnswerText();

            boolean isCorrect = correct != null && given != null &&
                correct.trim().equalsIgnoreCase(given.trim());

            answer.setIsCorrect(isCorrect);
            answer.setMarksAwarded(isCorrect ? question.getMarks() : 0);
            answerRepository.save(answer);
        });
    }
}