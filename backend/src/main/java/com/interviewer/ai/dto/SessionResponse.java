package com.interviewer.ai.dto;

/**
 * Response returned when a session is created: identity plus the first question.
 */
public record SessionResponse(
        String sessionId,
        String targetCompany,
        String roleTitle,
        String seniorityLevel,
        String openingMessage,
        String firstQuestion
) {
}