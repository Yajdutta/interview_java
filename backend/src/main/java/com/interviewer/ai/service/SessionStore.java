package com.interviewer.ai.service;

import com.interviewer.ai.dto.CreateSessionRequest;
import com.interviewer.ai.model.InterviewSession;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory session store. Sessions hold profile context and full Q&A history.
 */
@Service
public class SessionStore {

    private final Map<String, InterviewSession> sessions = new ConcurrentHashMap<>();

    public InterviewSession create(CreateSessionRequest request) {
        String id = UUID.randomUUID().toString();
        InterviewSession session = new InterviewSession(
                id,
                request.resumeText(),
                request.targetCompany(),
                request.roleTitle(),
                request.seniorityLevel(),
                request.jobDescription());
        sessions.put(id, session);
        return session;
    }

    public InterviewSession get(String id) {
        InterviewSession session = sessions.get(id);
        if (session == null) {
            throw new SessionNotFoundException(id);
        }
        return session;
    }

    public static class SessionNotFoundException extends RuntimeException {
        public SessionNotFoundException(String id) {
            super("Interview session not found: " + id);
        }
    }
}