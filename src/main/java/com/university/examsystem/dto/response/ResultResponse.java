package com.university.examsystem.dto.response;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Exam result returned to student or lecturer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultResponse {

    private Long id;
    private String studentName;
    private String studentEmail;
    private String examTitle;
    private String courseCode;
    private Integer totalMarksObtained;
    private Integer totalMarksAvailable;
    private Double percentage;
    private String grade;
    private boolean passed;
    private boolean released;
    private LocalDateTime calculatedAt;
    private LocalDateTime releasedAt;
}