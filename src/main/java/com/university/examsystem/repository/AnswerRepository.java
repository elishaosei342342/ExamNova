package com.university.examsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.university.examsystem.model.Answer;

/**
 * Data access for Answers.
 */
@Repository
public interface AnswerRepository extends JpaRepository<Answer, Long> {

    // All answers in a session
    List<Answer> findBySessionId(Long sessionId);

    // A specific answer in a session
    Optional<Answer> findBySessionIdAndQuestionId(
        Long sessionId,
        Long questionId
    );

    // All ungraded essay answers for a specific exam
    @Query("SELECT a FROM Answer a " +
           "JOIN a.question q " +
           "WHERE a.session.exam.id = :examId " +
           "AND q.questionType = 'ESSAY' " +
           "AND a.isCorrect IS NULL")
    List<Answer> findUngradedEssaysByExam(@Param("examId") Long examId);

    // Count correct answers in a session
    @Query("SELECT COUNT(a) FROM Answer a " +
           "WHERE a.session.id = :sessionId " +
           "AND a.isCorrect = true")
    long countCorrectAnswers(@Param("sessionId") Long sessionId);

    // Sum of marks awarded in a session
    @Query("SELECT COALESCE(SUM(a.marksAwarded), 0) FROM Answer a " +
           "WHERE a.session.id = :sessionId")
    Integer sumMarksAwardedBySession(@Param("sessionId") Long sessionId);
}