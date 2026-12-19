package com.interviewer.ai.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Server-side state for one interview session: candidate profile, target role context,
 * and the full Q&A history.
 */
public class InterviewSession {

    public enum Phase { IN_PROGRESS, EVALUATED }

    private final String id;
    private final String resumeText;
    private final String targetCompany;
    private final String roleTitle;
    private final String seniorityLevel;
    private final String jobDescription;
    private final Instant createdAt = Instant.now();

    /** Alternating interviewer/candidate turns. Even indices are questions. */
    private final List<Turn> turns = new ArrayList<>();

    private Phase phase = Phase.IN_PROGRESS;
    private Object lastReport; // EvaluationReport, kept as Object to avoid a model->dto cycle

    public InterviewSession(String id, String resumeText, String targetCompany, String roleTitle,
                            String seniorityLevel, String jobDescription) {
        this.id = id;
        this.resumeText = resumeText;
        this.targetCompany = targetCompany;
        this.roleTitle = roleTitle;
        this.seniorityLevel = seniorityLevel;
        this.jobDescription = jobDescription;
    }

    public void addInterviewerTurn(String content) {
        turns.add(new Turn(Turn.Role.INTERVIEWER, content));
    }

    public void addCandidateTurn(String content) {
        turns.add(new Turn(Turn.Role.CANDIDATE, content));
    }

    /** True when the last turn is an unanswered interviewer question. */
    public boolean hasPendingQuestion() {
        return !turns.isEmpty() && turns.get(turns.size() - 1).role() == Turn.Role.INTERVIEWER;
    }

    public long askedQuestionCount() {
        return turns.stream().filter(t -> t.role() == Turn.Role.INTERVIEWER).count();
    }

    public String getId() { return id; }
    public String getResumeText() { return resumeText; }
    public String getTargetCompany() { return targetCompany; }
    public String getRoleTitle() { return roleTitle; }
    public String getSeniorityLevel() { return seniorityLevel; }
    public String getJobDescription() { return jobDescription; }
    public Instant getCreatedAt() { return createdAt; }
    public List<Turn> getTurns() { return turns; }
    public Phase getPhase() { return phase; }
    public void setPhase(Phase phase) { this.phase = phase; }
    public Object getLastReport() { return lastReport; }
    public void setLastReport(Object lastReport) { this.lastReport = lastReport; }

    public record Turn(Role role, String content) {
        public enum Role { INTERVIEWER, CANDIDATE }
    }
}