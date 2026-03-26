package com.university.examsystem.dto.response;

import java.time.LocalDateTime;

import com.university.examsystem.enums.ExamStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Exam details returned by API.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamResponse {

    private Long id;
    private String title;
    private String instructions;
    private ExamStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private Integer totalMarks;
    private Integer passingMarks;
    private Integer maxAttempts;
    private boolean randomizeQuestions;
    private boolean randomizeOptions;
    private String courseCode;
    private String courseName;
    private String lecturerName;
    private LocalDateTime createdAt;
}