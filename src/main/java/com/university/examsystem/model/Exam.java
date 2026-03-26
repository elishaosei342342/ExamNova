package com.university.examsystem.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.university.examsystem.enums.ExamStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a scheduled exam.
 * Created by a Lecturer for a specific Course.
 */
@Entity
@Table(name = "exams", indexes = {
    @Index(name = "idx_exam_course", columnList = "course_id"),
    @Index(name = "idx_exam_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String instructions;
    
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExamStatus status = ExamStatus.DRAFT;

    @Column(nullable = false)
    private LocalDateTime startTime;     // When exam window opens

    @Column(nullable = false)
    private LocalDateTime endTime;       // When exam window closes

    @Column(nullable = false)
    private Integer durationMinutes;     // How long student has once started

    @Column(nullable = false)
    private Integer totalQuestions;      // Number of questions to pull

    @Column(nullable = false)
    private Integer totalMarks;          // Total marks for the exam

    @Column(nullable = false)
    private Integer passingMarks;        // Minimum marks to pass

    @Builder.Default
    @Column(nullable = false)
    private Integer maxAttempts = 1;     // Usually 1 for exams

    @Builder.Default
    @Column(nullable = false)
    private boolean randomizeQuestions = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean randomizeOptions = true;

    // The course this exam is for
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    // The lecturer who created this exam
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    // Questions assigned to this exam
    @Builder.Default
    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExamQuestion> examQuestions = new ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}