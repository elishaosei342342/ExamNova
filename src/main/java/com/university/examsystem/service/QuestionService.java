package com.university.examsystem.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.examsystem.dto.request.QuestionRequest;
import com.university.examsystem.dto.response.QuestionResponse;
import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.exception.UnauthorizedException;
import com.university.examsystem.model.Course;
import com.university.examsystem.model.Question;
import com.university.examsystem.model.User;
import com.university.examsystem.repository.CourseRepository;
import com.university.examsystem.repository.QuestionRepository;
import com.university.examsystem.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Manages the question bank.
 * Key feature: toStudentResponse() hides correctAnswer during exams.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public List<QuestionResponse> getQuestionsByCourse(Long courseId) {
        return questionRepository.findByCourseIdAndActiveTrue(courseId)
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    public QuestionResponse getQuestionById(Long id) {
        Question q = questionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Question", "id", id));
        return toResponse(q);
    }

    @Transactional
    public QuestionResponse createQuestion(
            QuestionRequest request, Long lecturerId) {
        Course course = courseRepository.findById(request.getCourseId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Course", "id", request.getCourseId()));

        User lecturer = userRepository.findById(lecturerId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Lecturer", "id", lecturerId));

        Question question = Question.builder()
            .questionText(request.getQuestionText())
            .questionType(request.getQuestionType())
            .difficultyLevel(request.getDifficultyLevel())
            .topic(request.getTopic())
            .optionA(request.getOptionA())
            .optionB(request.getOptionB())
            .optionC(request.getOptionC())
            .optionD(request.getOptionD())
            .correctAnswer(request.getCorrectAnswer())
            .marks(request.getMarks())
            .course(course)
            .createdBy(lecturer)
            .build();

        Question saved = questionRepository.save(question);
        log.info("Question created in course {}", request.getCourseId());
        return toResponse(saved);
    }

    @Transactional
    public QuestionResponse updateQuestion(
            Long id, QuestionRequest request, Long lecturerId) {
        Question question = questionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Question", "id", id));

        if (!question.getCreatedBy().getId().equals(lecturerId)) {
            throw new UnauthorizedException(
                "You did not create this question");
        }

        question.setQuestionText(request.getQuestionText());
        question.setQuestionType(request.getQuestionType());
        question.setDifficultyLevel(request.getDifficultyLevel());
        question.setTopic(request.getTopic());
        question.setOptionA(request.getOptionA());
        question.setOptionB(request.getOptionB());
        question.setOptionC(request.getOptionC());
        question.setOptionD(request.getOptionD());
        question.setCorrectAnswer(request.getCorrectAnswer());
        question.setMarks(request.getMarks());

        return toResponse(questionRepository.save(question));
    }

    @Transactional
    public void deleteQuestion(Long id, Long lecturerId) {
        Question question = questionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Question", "id", id));

        if (!question.getCreatedBy().getId().equals(lecturerId)) {
            throw new UnauthorizedException(
                "You did not create this question");
        }
        question.setActive(false);
        questionRepository.save(question);
    }

    // ── Full response (for lecturers — includes correctAnswer) ─
    public QuestionResponse toResponse(Question q) {
        return QuestionResponse.builder()
            .id(q.getId())
            .questionText(q.getQuestionText())
            .questionType(q.getQuestionType())
            .difficultyLevel(q.getDifficultyLevel())
            .topic(q.getTopic())
            .optionA(q.getOptionA())
            .optionB(q.getOptionB())
            .optionC(q.getOptionC())
            .optionD(q.getOptionD())
            .correctAnswer(q.getCorrectAnswer())
            .marks(q.getMarks())
            .courseCode(q.getCourse().getCourseCode())
            .build();
    }

    // ── Student response (hides correctAnswer during exam) ─────
    public QuestionResponse toStudentResponse(Question q) {
        return QuestionResponse.builder()
            .id(q.getId())
            .questionText(q.getQuestionText())
            .questionType(q.getQuestionType())
            .optionA(q.getOptionA())
            .optionB(q.getOptionB())
            .optionC(q.getOptionC())
            .optionD(q.getOptionD())
            .marks(q.getMarks())
            .correctAnswer(null)   // ← NEVER sent to student
            .build();
    }
}