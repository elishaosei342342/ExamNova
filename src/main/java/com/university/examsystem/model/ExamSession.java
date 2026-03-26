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
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Tracks a student's active or completed exam attempt.
 * One record per student per exam attempt.
 *
 * Used for:
 * - Timer tracking
 * - Auto-submit on timeout
 * - Anti-cheat monitoring
 * - Attempt limit enforcement
 */
@Entity
@Table(name = "exam_sessions", indexes = {
    @Index(name = "idx_session_student", columnList = "student_id"),
    @Index(name = "idx_session_exam", columnList = "exam_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime startedAt;

    private LocalDateTime submittedAt;

    @Builder.Default
    @Column(nullable = false)
    private boolean submitted = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean autoSubmitted = false;  // true if system submitted on timeout

    // Anti-cheat tracking
    @Builder.Default
    @Column(nullable = false)
    private Integer tabSwitchCount = 0;
    
    @Builder.Default
    @Column(nullable = false)
    private boolean fullscreenViolation = false;

    // IP address for audit
    @Column(length = 45)
    private String ipAddress;

    // Browser/device info
    @Column(length = 255)
    private String userAgent;
}