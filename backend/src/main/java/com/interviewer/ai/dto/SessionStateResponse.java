package com.interviewer.ai.dto;

import java.util.List;

/**
 * Full session state for the React client: profile context, conversation history,
 * and any cached evaluation report.
 */
public record SessionStateResponse(
        String sessionId,
        String targetCompany,
        String roleTitle,
        String seniorityLevel,
        List<TurnDto> turns,
        EvaluationReport lastReport
) {
}