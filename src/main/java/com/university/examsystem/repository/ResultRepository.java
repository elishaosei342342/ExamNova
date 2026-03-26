package com.university.examsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.university.examsystem.model.Result;

/**
 * Data access for Results.
 */
@Repository
public interface ResultRepository extends JpaRepository<Result, Long> {

    // A student's result for a specific exam
    Optional<Result> findByStudentIdAndExamId(Long studentId, Long examId);

    // All results for an exam (lecturer view)
    List<Result> findByExamId(Long examId);

    // All released results for a student
    List<Result> findByStudentIdAndReleasedTrue(Long studentId);

    // All results for a student (admin/lecturer view)
    List<Result> findByStudentId(Long studentId);

    // Average score for an exam
    @Query("SELECT AVG(r.percentage) FROM Result r " +
           "WHERE r.exam.id = :examId")
    Double findAverageScoreByExam(@Param("examId") Long examId);

    // Pass rate for an exam
    @Query("SELECT COUNT(r) FROM Result r " +
           "WHERE r.exam.id = :examId AND r.passed = true")
    long countPassedByExam(@Param("examId") Long examId);

    // Results for all exams in a course
    @Query("SELECT r FROM Result r " +
           "WHERE r.exam.course.id = :courseId " +
           "AND r.released = true")
    List<Result> findReleasedResultsByCourse(@Param("courseId") Long courseId);
}