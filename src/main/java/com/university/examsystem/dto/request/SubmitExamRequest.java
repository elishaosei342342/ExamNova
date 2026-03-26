package com.university.examsystem.dto.request;

import java.util.Map;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Payload sent when a student submits their exam.
 *
 * answers: Map of questionId → studentAnswer
 * Example: { "1": "A", "2": "TRUE", "3": "Paris" }
 */
@Data
public class SubmitExamRequest {

    @NotNull(message = "Session ID is required")
    private Long sessionId;

    @NotNull(message = "Answers are required")
    private Map<Long, String> answers;  // questionId → answerText
}