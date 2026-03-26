package com.university.examsystem.dto.response;

import com.university.examsystem.enums.DifficultyLevel;
import com.university.examsystem.enums.QuestionType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Question data returned by API.
 *
 * NOTE: correctAnswer is EXCLUDED when returning
 * questions to students during an active exam.
 * It is only included for lecturers managing the question bank.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionResponse {

    private Long id;
    private String questionText;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private String topic;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String correctAnswer;   // null when sent to student during exam
    private Integer marks;
    private String courseCode;
}