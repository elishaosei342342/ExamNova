package com.university.examsystem.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * System-wide audit trail.
 * Records every important action for security monitoring.
 *
 * Examples of actions logged:
 * - USER_LOGIN, USER_LOGOUT
 * - EXAM_STARTED, EXAM_SUBMITTED
 * - TAB_SWITCH_DETECTED
 * - RESULT_RELEASED
 * - USER_CREATED, USER_DELETED
 */
@Entity
@Table(name = "audit_logs", indexes = {
    @Index(name = "idx_audit_user", columnList = "user_id"),
    @Index(name = "idx_audit_action", columnList = "action")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 100)
    private String action;            // e.g. "EXAM_SUBMITTED"

    @Column(columnDefinition = "TEXT")
    private String details;           // JSON or plain text details

    @Column(length = 45)
    private String ipAddress;

    @CreationTimestamp
    @Column(updatable = false, nullable = false)
    private LocalDateTime timestamp;
}