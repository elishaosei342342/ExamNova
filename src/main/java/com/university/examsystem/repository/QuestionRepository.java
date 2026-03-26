package com.university.examsystem.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.university.examsystem.enums.DifficultyLevel;
import com.university.examsystem.enums.QuestionType;
import com.university.examsystem.model.Question;

/**
 * Data access for Questions (Question Bank).
 * The randomized selection query is critical for exam generation.
 */
@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {

    // All active questions for a course
    List<Question> findByCourseIdAndActiveTrue(Long courseId);

    // Filter by course + type
    List<Question> findByCourseIdAndQuestionTypeAndActiveTrue(
        Long courseId,
        QuestionType questionType
    );

    // Filter by course + difficulty
    List<Question> findByCourseIdAndDifficultyLevelAndActiveTrue(
        Long courseId,
        DifficultyLevel difficultyLevel
    );

    // Filter by course + topic
    List<Question> findByCourseIdAndTopicAndActiveTrue(
        Long courseId,
        String topic
    );

    // Count questions per course
    long countByCourseIdAndActiveTrue(Long courseId);

    /**
     * Randomly selects N questions from a course's question bank.
     * Used when generating exam question sets.
     * ORDER BY RAND() works in MySQL.
     */
    @Query(value = "SELECT * FROM questions " +
                   "WHERE course_id = :courseId " +
                   "AND active = true " +
                   "ORDER BY RAND() " +
                   "LIMIT :limit",
           nativeQuery = true)
    List<Question> findRandomQuestionsByCourse(
        @Param("courseId") Long courseId,
        @Param("limit") int limit
    );

    // Questions created by a specific lecturer
    List<Question> findByCreatedByIdAndActiveTrue(Long lecturerId);
}