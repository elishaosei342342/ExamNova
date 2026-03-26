package com.university.examsystem.enums;

/**
 * Supported question formats in the question bank.
 * - MULTIPLE_CHOICE : One correct answer from options
 * - TRUE_FALSE      : Boolean answer
 * - SHORT_ANSWER    : Brief text response
 * - ESSAY           : Long-form response (manual grading)
 */
public enum QuestionType {
    MULTIPLE_CHOICE,
    TRUE_FALSE,
    SHORT_ANSWER,
    ESSAY
}