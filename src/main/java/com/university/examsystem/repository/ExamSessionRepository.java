package com.university.examsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.university.examsystem.model.ExamSession;

/**
 * Data access for Exam Sessions.
 * Tracks active and completed exam attempts.
 */
@Repository
public interface ExamSessionRepository extends JpaRepository<ExamSession, Long> {

    // Find a student's session for a specific exam
    Optional<ExamSession> findByStudentIdAndExamId(
        Long studentId,
        Long examId
    );

    // Count how many attempts a student has made
    long countByStudentIdAndExamId(Long studentId, Long examId);

    // All sessions for an exam (lecturer view)
    List<ExamSession> findByExamId(Long examId);

    // All sessions by a student
    List<ExamSession> findByStudentId(Long studentId);

    // Find active (not submitted) sessions — for auto-submit job
    @Query("SELECT s FROM ExamSession s " +
           "WHERE s.submitted = false " +
           "AND s.exam.endTime <= :now")
    List<ExamSession> findExpiredSessions(
        @Param("now") java.time.LocalDateTime now
    );

    // Check if student already has an active session
    boolean existsByStudentIdAndExamIdAndSubmittedFalse(
        Long studentId,
        Long examId
    );
}