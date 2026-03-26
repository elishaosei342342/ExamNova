package com.university.examsystem.model;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Final computed result for a student's exam attempt.
 * Calculated after all answers are graded.
 *
 * Grade scale example:
 * A = 80-100, B = 70-79, C = 60-69, D = 50-59, F = below 50
 */
@Entity
@Table(name = "results", indexes = {
    @Index(name = "idx_result_student", columnList = "student_id"),
    @Index(name = "idx_result_exam", columnList = "exam_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Result {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private ExamSession session;

    @Column(nullable = false)
    private Integer totalMarksObtained;

    @Column(nullable = false)
    private Integer totalMarksAvailable;

    @Column(nullable = false)
    private Double percentage;

    @Column(nullable = false, length = 5)
    private String grade;              // A, B, C, D, F

    @Column(nullable = false)
    private boolean passed;

    @Builder.Default
    @Column(nullable = false)
    private boolean released = false;  // Lecturer must release before student sees

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime calculatedAt;

    private LocalDateTime releasedAt;
}