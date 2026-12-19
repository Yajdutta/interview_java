package com.interviewer.ai.dto;

import java.util.List;

/**
 * Combined per-question ratings + model answers, plus an overall summary.
 */
public record EvaluationReport(
        String sessionId,
        List<QuestionEvaluation> evaluations,
        Double overallScore,     // 1-10 average across answered questions
        String hiringSummary,    // would this candidate pass at the target company?
        String preparationAdvice
) {
}