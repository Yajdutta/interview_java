package com.interviewer.ai.dto;

/**
 * One Q&A item in the combined evaluation report.
 */
public record QuestionEvaluation(
        int number,
        String question,
        String candidateAnswer,
        boolean answered,
        Integer score,          // 1-10, null if unanswered
        String strengths,
        String gaps,
        String resumeAlignment,
        String modelAnswer
) {
}