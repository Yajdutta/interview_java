package com.interviewer.ai.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to create a new interview session.
 */
public record CreateSessionRequest(
        @NotBlank(message = "Resume text is required") String resumeText,
        @NotBlank(message = "Target company is required") String targetCompany,
        @NotBlank(message = "Role title is required") String roleTitle,
        @NotBlank(message = "Seniority level is required") String seniorityLevel,
        String jobDescription
) {
}