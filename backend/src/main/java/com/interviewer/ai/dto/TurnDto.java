package com.interviewer.ai.dto;

/**
 * A single conversation turn shown in the UI transcript.
 */
public record TurnDto(
        int index,
        String role,      // "interviewer" or "candidate"
        String content
) {
}