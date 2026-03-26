package com.university.examsystem.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Handles all outgoing email notifications.
 * @Async means emails are sent in background thread —
 * user doesn't wait for email to be delivered.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    /**
     * Core method — sends a plain text email.
     */
    @Async
    public void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            message.setFrom("noreply@examnova.com");
            mailSender.send(message);
            log.info("Email sent to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    // ── Notification templates ────────────────────────────────

    @Async
    public void sendWelcomeEmail(String to, String fullName, String role) {
        String subject = "Welcome to ExamNova!";
        String body = String.format(
            "Dear %s,\n\n" +
            "Welcome to ExamNova — your secure online examination platform.\n\n" +
            "Your account has been created with role: %s\n" +
            "Login at: http://localhost:8080/pages/login.html\n\n" +
            "Best regards,\nExamNova Team",
            fullName, role
        );
        sendEmail(to, subject, body);
    }

    @Async
    public void sendExamScheduledEmail(
            String to, String studentName,
            String examTitle, String startTime) {
        String subject = "Exam Scheduled: " + examTitle;
        String body = String.format(
            "Dear %s,\n\n" +
            "An exam has been scheduled for you:\n\n" +
            "Exam: %s\n" +
            "Start Time: %s\n\n" +
            "Please log in to ExamNova before the exam begins.\n\n" +
            "Best regards,\nExamNova Team",
            studentName, examTitle, startTime
        );
        sendEmail(to, subject, body);
    }

    @Async
    public void sendExamReminderEmail(
            String to, String studentName,
            String examTitle, String startTime) {
        String subject = "Reminder: " + examTitle + " starts soon!";
        String body = String.format(
            "Dear %s,\n\n" +
            "This is a reminder that your exam begins soon:\n\n" +
            "Exam: %s\n" +
            "Start Time: %s\n\n" +
            "Make sure you are in a quiet environment.\n\n" +
            "Best regards,\nExamNova Team",
            studentName, examTitle, startTime
        );
        sendEmail(to, subject, body);
    }

    @Async
    public void sendResultPublishedEmail(
            String to, String studentName,
            String examTitle, String grade) {
        String subject = "Your Result is Available: " + examTitle;
        String body = String.format(
            "Dear %s,\n\n" +
            "Your result for '%s' has been published.\n\n" +
            "Grade: %s\n\n" +
            "Log in to ExamNova to view your full result.\n\n" +
            "Best regards,\nExamNova Team",
            studentName, examTitle, grade
        );
        sendEmail(to, subject, body);
    }
}