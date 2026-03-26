package com.university.examsystem.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Stores a student's answer to a specific question
 * within an exam session.
 *
 * - answerText    : Student's response
 * - isCorrect     : Auto-graded result (null for essays)
 * - marksAwarded  : Final marks (auto or manual)
 * - gradedBy      : Lecturer who manually graded (essays only)
 */
@Entity
@Table(name = "answers", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"session_id", "question_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private ExamSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(columnDefinition = "TEXT")
    private String answerText;

    // null = not graded yet, true/false = graded
    private Boolean isCorrect;

    private Integer marksAwarded;

    // For essay manual grading
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "graded_by")
    private User gradedBy;

    @Column(columnDefinition = "TEXT")
    private String lecturerFeedback;   // Feedback on essay answers

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime answeredAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}