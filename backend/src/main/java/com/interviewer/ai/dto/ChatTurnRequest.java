package com.interviewer.ai.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * A candidate's answer to the current question (or a natural-language request such as
 * "give me my ratings and answers").
 */
public record ChatTurnRequest(
        @NotBlank(message = "Message is required") String message
) {
}