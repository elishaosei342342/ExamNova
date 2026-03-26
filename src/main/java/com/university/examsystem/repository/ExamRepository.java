package com.university.examsystem.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.university.examsystem.enums.ExamStatus;
import com.university.examsystem.model.Exam;

/**
 * Data access for Exams.
 */
@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {

    // All exams for a course
    List<Exam> findByCourseId(Long courseId);

    // All exams created by a lecturer
    List<Exam> findByCreatedById(Long lecturerId);

    // Exams by status
    List<Exam> findByStatus(ExamStatus status);

    // Exams a student can see (enrolled in the course)
    @Query("SELECT e FROM Exam e " +
           "JOIN e.course c " +
           "JOIN c.enrollments en " +
           "WHERE en.student.id = :studentId " +
           "AND en.active = true " +
           "AND e.status IN ('SCHEDULED', 'ONGOING')")
    List<Exam> findAvailableExamsForStudent(@Param("studentId") Long studentId);

    // Find exams whose window is now open (for auto status update)
    @Query("SELECT e FROM Exam e " +
           "WHERE e.status = 'SCHEDULED' " +
           "AND e.startTime <= :now " +
           "AND e.endTime > :now")
    List<Exam> findExamsThatShouldBeOngoing(@Param("now") LocalDateTime now);

    // Find exams whose window has closed (for auto-complete)
    @Query("SELECT e FROM Exam e " +
           "WHERE e.status = 'ONGOING' " +
           "AND e.endTime <= :now")
    List<Exam> findExamsThatShouldBeCompleted(@Param("now") LocalDateTime now);

    // All exams for a specific course + status
    List<Exam> findByCourseIdAndStatus(Long courseId, ExamStatus status);
}