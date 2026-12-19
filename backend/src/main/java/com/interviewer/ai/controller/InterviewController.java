package com.interviewer.ai.controller;

import com.interviewer.ai.dto.ChatTurnRequest;
import com.interviewer.ai.dto.CreateSessionRequest;
import com.interviewer.ai.dto.EvaluationReport;
import com.interviewer.ai.dto.SessionResponse;
import com.interviewer.ai.dto.SessionStateResponse;
import com.interviewer.ai.dto.TurnDto;
import com.interviewer.ai.model.InterviewSession;
import com.interviewer.ai.service.InterviewService;
import com.interviewer.ai.service.ResumeFileParser;
import com.interviewer.ai.service.SessionStore;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/sessions")
public class InterviewController {

    private final SessionStore sessionStore;
    private final InterviewService interviewService;
    private final ResumeFileParser resumeFileParser;

    public InterviewController(SessionStore sessionStore, InterviewService interviewService,
                               ResumeFileParser resumeFileParser) {
        this.sessionStore = sessionStore;
        this.interviewService = interviewService;
        this.resumeFileParser = resumeFileParser;
    }

    /** Create a session from pasted resume text. Returns the first question. */
    @PostMapping
    public SessionResponse createSession(@Valid @RequestBody CreateSessionRequest request) {
        return startSession(request);
    }

    /** Create a session with an uploaded resume file (.txt / .md / .pdf). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SessionResponse createSessionWithFile(
            @RequestPart("file") MultipartFile file,
            @RequestPart("targetCompany") String targetCompany,
            @RequestPart("roleTitle") String roleTitle,
            @RequestPart("seniorityLevel") String seniorityLevel,
            @RequestPart(value = "jobDescription", required = false) String jobDescription) throws IOException {

        String resumeText = resumeFileParser.extractText(file);
        if (resumeText.isBlank()) {
            throw new IllegalArgumentException("Could not extract any text from the uploaded file");
        }
        CreateSessionRequest request = new CreateSessionRequest(
                resumeText, targetCompany, roleTitle, seniorityLevel, jobDescription);
        return startSession(request);
    }

    private SessionResponse startSession(CreateSessionRequest request) {
        InterviewSession session = sessionStore.create(request);
        InterviewService.Opening opening = interviewService.generateOpening(session);
        session.addInterviewerTurn(opening.firstQuestion());
        return new SessionResponse(
                session.getId(),
                session.getTargetCompany(),
                session.getRoleTitle(),
                session.getSeniorityLevel(),
                opening.openingMessage(),
                opening.firstQuestion());
    }

    /** Submit a candidate answer (or a natural-language ratings request). */
    @PostMapping("/{id}/turns")
    public ResponseEntity<InterviewService.NextTurn> submitTurn(
            @PathVariable String id,
            @Valid @RequestBody ChatTurnRequest request) {
        InterviewSession session = sessionStore.get(id);
        InterviewService.NextTurn turn = interviewService.processCandidateMessage(session, request.message());
        return ResponseEntity.ok(turn);
    }

    /** On-demand combined ratings & model-answers report for every question asked so far. */
    @PostMapping("/{id}/evaluation")
    public EvaluationReport evaluate(@PathVariable String id) {
        InterviewSession session = sessionStore.get(id);
        EvaluationReport report = interviewService.buildReport(session);
        session.setPhase(InterviewSession.Phase.EVALUATED);
        session.setLastReport(report);
        return report;
    }

    /** Full session state: transcript plus the latest cached report, if any. */
    @GetMapping("/{id}")
    public SessionStateResponse getSession(@PathVariable String id) {
        InterviewSession session = sessionStore.get(id);
        List<TurnDto> turns = new ArrayList<>();
        for (int i = 0; i < session.getTurns().size(); i++) {
            InterviewSession.Turn t = session.getTurns().get(i);
            turns.add(new TurnDto(i,
                    t.role() == InterviewSession.Turn.Role.INTERVIEWER ? "interviewer" : "candidate",
                    t.content()));
        }
        return new SessionStateResponse(
                session.getId(),
                session.getTargetCompany(),
                session.getRoleTitle(),
                session.getSeniorityLevel(),
                turns,
                session.getLastReport() instanceof EvaluationReport report ? report : null);
    }
}