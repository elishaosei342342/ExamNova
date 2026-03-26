package com.university.examsystem.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.examsystem.dto.request.ExamRequest;
import com.university.examsystem.dto.response.ExamResponse;
import com.university.examsystem.enums.ExamStatus;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.exception.UnauthorizedException;
import com.university.examsystem.model.Course;
import com.university.examsystem.model.Exam;
import com.university.examsystem.model.ExamQuestion;
import com.university.examsystem.model.Question;
import com.university.examsystem.model.User;
import com.university.examsystem.repository.CourseRepository;
import com.university.examsystem.repository.ExamRepository;
import com.university.examsystem.repository.QuestionRepository;
import com.university.examsystem.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Manages exam lifecycle:
 * - Create, schedule, publish exams
 * - Auto-assign random questions
 * - Scheduled jobs: SCHEDULED → ONGOING → COMPLETED
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExamService {

    private final ExamRepository examRepository;
    private final CourseRepository courseRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public List<ExamResponse> getAllExams() {
        return examRepository.findAll()
            .stream().map(this::toResponse)
            .collect(Collectors.toList());
    }

    public ExamResponse getExamById(Long id) {
        Exam exam = examRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Exam", "id", id));
        return toResponse(exam);
    }

    public List<ExamResponse> getExamsByLecturer(Long lecturerId) {
        return examRepository.findByCreatedById(lecturerId)
            .stream().map(this::toResponse)
            .collect(Collectors.toList());
    }

    public List<ExamResponse> getAvailableExamsForStudent(Long studentId) {
        return examRepository.findAvailableExamsForStudent(studentId)
            .stream().map(this::toResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public ExamResponse createExam(ExamRequest request, Long lecturerId) {
        // Validate end time is after start time
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new IllegalArgumentException(
                "End time must be after start time");
        }

        // Validate passing marks <= total marks
        if (request.getPassingMarks() > request.getTotalMarks()) {
            throw new IllegalArgumentException(
                "Passing marks cannot exceed total marks");
        }

        Course course = courseRepository.findById(request.getCourseId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Course", "id", request.getCourseId()));

        User lecturer = userRepository.findById(lecturerId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Lecturer", "id", lecturerId));

        // Check lecturer owns this course
        if (!course.getLecturer().getId().equals(lecturerId)) {
            throw new UnauthorizedException(
                "You do not own this course");
        }

        // Check enough questions exist in the bank
        long availableQuestions = questionRepository
            .countByCourseIdAndActiveTrue(request.getCourseId());
        if (availableQuestions < request.getTotalQuestions()) {
            throw new IllegalArgumentException(
                "Not enough questions in bank. Available: "
                + availableQuestions
                + ", Required: " + request.getTotalQuestions());
        }

        Exam exam = Exam.builder()
            .title(request.getTitle())
            .instructions(request.getInstructions())
            .course(course)
            .createdBy(lecturer)
            .startTime(request.getStartTime())
            .endTime(request.getEndTime())
            .durationMinutes(request.getDurationMinutes())
            .totalQuestions(request.getTotalQuestions())
            .totalMarks(request.getTotalMarks())
            .passingMarks(request.getPassingMarks())
            .maxAttempts(request.getMaxAttempts())
            .randomizeQuestions(request.isRandomizeQuestions())
            .randomizeOptions(request.isRandomizeOptions())
            .status(ExamStatus.DRAFT)
            .build();

        Exam saved = examRepository.save(exam);

        // Auto-assign random questions from the bank
        assignQuestionsToExam(saved, request.getCourseId(),
            request.getTotalQuestions());

        log.info("Exam created: {} for course: {}",
            saved.getTitle(), course.getCourseCode());
        return toResponse(saved);
    }

    @Transactional
    public ExamResponse publishExam(Long examId, Long lecturerId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Exam", "id", examId));

        if (!exam.getCreatedBy().getId().equals(lecturerId)) {
            throw new UnauthorizedException("You did not create this exam");
        }
        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new IllegalStateException(
                "Only DRAFT exams can be published");
        }

        exam.setStatus(ExamStatus.SCHEDULED);
        Exam saved = examRepository.save(exam);

        // Notify enrolled students
        notifyStudentsOfExam(saved);

        log.info("Exam published: {}", examId);
        return toResponse(saved);
    }

    @Transactional
    public ExamResponse cancelExam(Long examId, Long lecturerId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Exam", "id", examId));

        if (!exam.getCreatedBy().getId().equals(lecturerId)) {
            throw new UnauthorizedException("You did not create this exam");
        }

        exam.setStatus(ExamStatus.CANCELLED);
        return toResponse(examRepository.save(exam));
    }

    /**
     * Scheduled job — runs every minute.
     * Automatically transitions exam statuses based on time.
     */
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void updateExamStatuses() {
        LocalDateTime now = LocalDateTime.now();

        // SCHEDULED → ONGOING
        List<Exam> toStart =
            examRepository.findExamsThatShouldBeOngoing(now);
        toStart.forEach(e -> {
            e.setStatus(ExamStatus.ONGOING);
            examRepository.save(e);
            log.info("Exam {} set to ONGOING", e.getId());
        });

        // ONGOING → COMPLETED
        List<Exam> toComplete =
            examRepository.findExamsThatShouldBeCompleted(now);
        toComplete.forEach(e -> {
            e.setStatus(ExamStatus.COMPLETED);
            examRepository.save(e);
            log.info("Exam {} set to COMPLETED", e.getId());
        });
    }

    // ── Private helpers ───────────────────────────────────────

    private void assignQuestionsToExam(
            Exam exam, Long courseId, int count) {
        List<Question> questions = questionRepository
            .findRandomQuestionsByCourse(courseId, count);

        AtomicInteger order = new AtomicInteger(1);
        questions.forEach(q -> {
            ExamQuestion eq = ExamQuestion.builder()
                .exam(exam)
                .question(q)
                .questionOrder(order.getAndIncrement())
                .build();
            exam.getExamQuestions().add(eq);
        });
        examRepository.save(exam);
    }

    private void notifyStudentsOfExam(Exam exam) {
        exam.getCourse().getEnrollments().forEach(enrollment -> {
            if (enrollment.isActive()) {
                User student = enrollment.getStudent();
                emailService.sendExamScheduledEmail(
                    student.getEmail(),
                    student.getFullName(),
                    exam.getTitle(),
                    exam.getStartTime().toString()
                );
            }
        });
    }

    // ── Entity → DTO ──────────────────────────────────────────
    public ExamResponse toResponse(Exam exam) {
        return ExamResponse.builder()
            .id(exam.getId())
            .title(exam.getTitle())
            .instructions(exam.getInstructions())
            .status(exam.getStatus())
            .startTime(exam.getStartTime())
            .endTime(exam.getEndTime())
            .durationMinutes(exam.getDurationMinutes())
            .totalQuestions(exam.getTotalQuestions())
            .totalMarks(exam.getTotalMarks())
            .passingMarks(exam.getPassingMarks())
            .maxAttempts(exam.getMaxAttempts())
            .randomizeQuestions(exam.isRandomizeQuestions())
            .randomizeOptions(exam.isRandomizeOptions())
            .courseCode(exam.getCourse().getCourseCode())
            .courseName(exam.getCourse().getCourseName())
            .lecturerName(exam.getCreatedBy().getFullName())
            .createdAt(exam.getCreatedAt())
            .build();
    }
}