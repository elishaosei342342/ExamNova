package com.university.examsystem.enums;

/**
 * Lifecycle states of an exam.
 *
 * DRAFT      → Created but not published yet
 * SCHEDULED  → Published, waiting for start time
 * ONGOING    → Currently active, students can take it
 * COMPLETED  → Time window has passed
 * CANCELLED  → Cancelled by lecturer or admin
 */
public enum ExamStatus {
    DRAFT,
    SCHEDULED,
    ONGOING,
    COMPLETED,
    CANCELLED
}