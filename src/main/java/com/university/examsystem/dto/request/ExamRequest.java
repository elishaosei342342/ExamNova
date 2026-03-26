package com.university.examsystem.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Payload for creating or updating an exam.
 */
@Data
public class ExamRequest {

    @NotBlank(message = "Exam title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    private String instructions;

    @NotNull(message = "Course ID is required")
    private Long courseId;

    @NotNull(message = "Start time is required")
    @Future(message = "Start time must be in the future")
    private LocalDateTime startTime;

    @NotNull(message = "End time is required")
    private LocalDateTime endTime;

    @NotNull(message = "Duration is required")
    @Min(value = 1, message = "Duration must be at least 1 minute")
    private Integer durationMinutes;

    @NotNull(message = "Total questions is required")
    @Min(value = 1, message = "Must have at least 1 question")
    private Integer totalQuestions;

    @NotNull(message = "Total marks is required")
    @Min(value = 1, message = "Total marks must be at least 1")
    private Integer totalMarks;

    @NotNull(message = "Passing marks is required")
    @Min(value = 1, message = "Passing marks must be at least 1")
    private Integer passingMarks;

    private Integer maxAttempts = 1;
    private boolean randomizeQuestions = true;
    private boolean randomizeOptions = true;
}