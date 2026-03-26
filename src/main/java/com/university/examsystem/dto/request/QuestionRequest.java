package com.university.examsystem.dto.request;

import com.university.examsystem.enums.DifficultyLevel;
import com.university.examsystem.enums.QuestionType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Payload for creating or updating a question.
 */
@Data
public class QuestionRequest {

    @NotBlank(message = "Question text is required")
    private String questionText;

    @NotNull(message = "Question type is required")
    private QuestionType questionType;

    @NotNull(message = "Difficulty level is required")
    private DifficultyLevel difficultyLevel;

    @NotNull(message = "Course ID is required")
    private Long courseId;

    private String topic;

    // For MULTIPLE_CHOICE questions
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;

    // For MCQ: "A","B","C","D" | TRUE_FALSE: "TRUE"/"FALSE" | SHORT_ANSWER: text
    private String correctAnswer;

    @Min(value = 1, message = "Marks must be at least 1")
    private Integer marks = 1;
}