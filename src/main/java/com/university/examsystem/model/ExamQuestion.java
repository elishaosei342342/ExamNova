package com.university.examsystem.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Junction table linking Exams to their Questions.
 * Stores the order in which questions appear in the exam.
 */
@Entity
@Table(name = "exam_questions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"exam_id", "question_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    // Display order for this question in the exam
    @Column(nullable = false)
    private Integer questionOrder;
}