package com.interviewer.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewer.ai.dto.EvaluationReport;
import com.interviewer.ai.dto.QuestionEvaluation;
import com.interviewer.ai.model.InterviewSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Core interview orchestration: question generation, adaptive follow-ups, and the
 * combined ratings + model-answers report. All LLM output that must be structured is
 * requested as strict JSON and parsed defensively.
 */
@Service
public class InterviewService {

    private static final Logger log = LoggerFactory.getLogger(InterviewService.class);

    private static final Pattern RATINGS_PATTERN = Pattern.compile(
            "(?i)\\b(rating|ratings|score|scores|feedback|model answer|reference answer|" +
            "how (am i doing|did i do)|grade me|evaluate|my answers)\\b");

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public InterviewService(ChatClient.Builder chatClientBuilder, ObjectMapper objectMapper) {
        this.chatClient = chatClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    // ---------------------------------------------------------------- session setup

    public record Opening(String openingMessage, String firstQuestion) {}

    public Opening generateOpening(InterviewSession session) {
        String system = """
                You are a friendly but rigorous software interview coach running a mock interview.
                The candidate will practice for a role at their target company.
                Respond with STRICT JSON only, no markdown fences, matching:
                {"openingMessage": string, "firstQuestion": string}
                - openingMessage: 2-3 sentences welcoming the candidate, referencing their target
                  company/role, and explaining how the session works (one question at a time; they
                  can ask for ratings and model answers at any point).
                - firstQuestion: one focused opening question grounded in the candidate's resume
                  (e.g. about a specific project or claim on their resume) and relevant to the
                  target role. Ask exactly one question.
                """;
        String user = profileContext(session) + "\nGenerate the opening message and first question.";

        JsonNode json = callForJson(system, user);
        return new Opening(
                text(json, "openingMessage", "Welcome! Let's begin your mock interview."),
                text(json, "firstQuestion", "Tell me about a recent project you're proud of."));
    }

    // ---------------------------------------------------------------- interview loop

    public record NextTurn(String message, boolean evaluationRequested) {}

    /**
     * Processes a candidate message. If it is an on-demand ratings request, returns the
     * combined report rendered as text; otherwise records the answer and generates the
     * next adaptive question.
     */
    public NextTurn processCandidateMessage(InterviewSession session, String message) {
        if (session.hasPendingQuestion() && isRatingsRequest(message)) {
            EvaluationReport report = buildReport(session);
            session.setPhase(InterviewSession.Phase.EVALUATED);
            session.setLastReport(report);
            return new NextTurn(renderReportAsText(report), true);
        }

        session.addCandidateTurn(message);
        String question = generateNextQuestion(session);
        session.addInterviewerTurn(question);
        return new NextTurn(question, false);
    }

    private boolean isRatingsRequest(String message) {
        return RATINGS_PATTERN.matcher(message).find();
    }

    private String generateNextQuestion(InterviewSession session) {
        String system = """
                You are a senior engineer interviewing a candidate for their target role.
                Given the conversation so far, ask the NEXT single question. Rules:
                - Ground questions in claims, projects, and technologies from the candidate's resume.
                - Probe deeper (adaptive follow-up) when the previous answer was vague, shallow,
                  or made an interesting claim worth verifying.
                - Mix technical depth, system design/architecture, and behavioral questions across
                  the session; don't repeat topics already covered.
                - Match the difficulty to the seniority level and what the target company values.
                - Ask EXACTLY ONE focused question. No preamble, no praise, just the question.
                """;
        String user = profileContext(session)
                + "\n\nConversation so far:\n" + transcript(session)
                + "\n\nAsk the next question (plain text, one question only).";
        return callForText(system, user).trim();
    }

    // ---------------------------------------------------------------- evaluation report

    public EvaluationReport buildReport(InterviewSession session) {
        String system = """
                You are an expert interviewer producing a combined ratings-and-model-answers report.
                Evaluate EVERY interviewer question in the conversation so far. Respond with STRICT
                JSON only, no markdown fences, matching exactly:
                {
                  "evaluations": [
                    {
                      "number": int,
                      "question": string,
                      "candidateAnswer": string,
                      "answered": boolean,
                      "score": int | null,
                      "strengths": string,
                      "gaps": string,
                      "resumeAlignment": string,
                      "modelAnswer": string
                    }
                  ],
                  "overallScore": number,
                  "hiringSummary": string,
                  "preparationAdvice": string
                }
                Rules:
                - "number" is the 1-based question index; "question" and "candidateAnswer" must be
                  copied verbatim from the conversation ("candidateAnswer" empty string if unanswered).
                - "score" is an integer 1-10 (null only when unanswered). Judge against the bar for
                  the target company and seniority level.
                - "strengths"/"gaps"/"resumeAlignment": 1-2 concise sentences each.
                - "modelAnswer": a clear, strong reference answer tailored to the candidate's actual
                  background and the target company (5-10 sentences).
                - "overallScore": average of answered scores, one decimal place.
                - "hiringSummary": would this candidate likely pass an interview at the target
                  company right now, and why (2-3 sentences).
                - "preparationAdvice": top 3 concrete things to study or practice.
                """;
        String user = profileContext(session)
                + "\n\nFull conversation:\n" + transcript(session)
                + "\n\nProduce the combined evaluation report JSON.";

        JsonNode root = callForJson(system, user);
        List<QuestionEvaluation> evaluations = new ArrayList<>();
        JsonNode evals = root.path("evaluations");
        if (evals.isArray()) {
            for (JsonNode e : evals) {
                Integer score = e.hasNonNull("score") && e.get("score").isNumber()
                        ? e.get("score").asInt() : null;
                evaluations.add(new QuestionEvaluation(
                        e.path("number").asInt(evaluations.size() + 1),
                        e.path("question").asText(""),
                        e.path("candidateAnswer").asText(""),
                        e.path("answered").asBoolean(score != null),
                        score,
                        e.path("strengths").asText(""),
                        e.path("gaps").asText(""),
                        e.path("resumeAlignment").asText(""),
                        e.path("modelAnswer").asText("")));
            }
        }
        Double overall = root.hasNonNull("overallScore") && root.get("overallScore").isNumber()
                ? root.get("overallScore").asDouble() : null;
        return new EvaluationReport(
                session.getId(),
                evaluations,
                overall,
                root.path("hiringSummary").asText(""),
                root.path("preparationAdvice").asText(""));
    }

    /** Renders the structured report as readable text for the chat transcript. */
    private String renderReportAsText(EvaluationReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("📋 Combined Ratings & Model Answers\n\n");
        for (QuestionEvaluation q : report.evaluations()) {
            sb.append("Q").append(q.number()).append(": ").append(q.question()).append('\n');
            sb.append(q.answered()
                    ? "Your answer: " + q.candidateAnswer() + "\nScore: " + q.score() + "/10\n"
                    : "No answer given.\n");
            if (q.answered()) {
                sb.append("Strengths: ").append(q.strengths()).append('\n');
                sb.append("Gaps: ").append(q.gaps()).append('\n');
                sb.append("Resume alignment: ").append(q.resumeAlignment()).append('\n');
            }
            sb.append("Model answer: ").append(q.modelAnswer()).append("\n\n");
        }
        sb.append("Overall score: ").append(report.overallScore() == null ? "N/A"
                : report.overallScore() + "/10").append('\n');
        sb.append("Hiring summary: ").append(report.hiringSummary()).append('\n');
        sb.append("Preparation advice: ").append(report.preparationAdvice());
        return sb.toString();
    }

    // ---------------------------------------------------------------- LLM helpers

    private String profileContext(InterviewSession session) {
        return """
                Candidate resume:
                ---
                %s
                ---
                Target company: %s
                Role: %s (%s level)
                Job description: %s
                """.formatted(
                        truncate(session.getResumeText(), 6000),
                        session.getTargetCompany(),
                        session.getRoleTitle(),
                        session.getSeniorityLevel(),
                        session.getJobDescription() == null || session.getJobDescription().isBlank()
                                ? "(not provided)" : truncate(session.getJobDescription(), 3000));
    }

    private String transcript(InterviewSession session) {
        StringBuilder sb = new StringBuilder();
        for (InterviewSession.Turn turn : session.getTurns()) {
            sb.append(turn.role() == InterviewSession.Turn.Role.INTERVIEWER ? "Interviewer: " : "Candidate: ")
                    .append(turn.content()).append('\n');
        }
        return sb.toString();
    }

    private String callForText(String system, String user) {
        String content = chatClient.prompt()
                .system(system)
                .user(user)
                .call()
                .content();
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("Empty response from the language model");
        }
        return content;
    }

    private JsonNode callForJson(String system, String user) {
        String raw = callForText(system, user);
        try {
            return objectMapper.readTree(extractJsonObject(raw));
        } catch (Exception ex) {
            log.warn("Model returned non-JSON payload; attempting repair. Raw: {}", truncate(raw, 500));
            try {
                String repaired = chatClient.prompt()
                        .system("Convert the following text into the exact JSON schema requested earlier. " +
                                "Return STRICT JSON only, no markdown fences.")
                        .user(raw)
                        .call()
                        .content();
                return objectMapper.readTree(extractJsonObject(repaired));
            } catch (Exception retryEx) {
                throw new IllegalStateException("Failed to parse structured model output", retryEx);
            }
        }
    }

    /** Strips markdown fences and extracts the outermost JSON object from model output. */
    static String extractJsonObject(String raw) {
        String cleaned = raw.replaceAll("(?s)```(?:json)?", "").trim();
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("No JSON object found in model output");
        }
        return cleaned.substring(start, end + 1);
    }

    private static String text(JsonNode node, String field, String fallback) {
        return node.hasNonNull(field) ? node.get(field).asText() : fallback;
    }

    private static String truncate(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max) + "...";
    }
}