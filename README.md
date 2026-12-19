# AI Software Interviewer

A full-stack web app that runs resume-grounded mock software interviews using the OpenAI API.

- **Backend**: Java 21, Spring Boot 3.4, Spring AI 1.0 (OpenAI `ChatClient`), PDFBox for `.pdf` resume parsing.
- **Frontend**: React 18 + TypeScript + Vite.

## Features

1. **Resume & target company setup** — paste a resume or upload `.txt` / `.md` / `.pdf`, plus target company, role title, seniority level, and optional job description. The backend creates a session storing the profile and full Q&A history.
2. **Resume-grounded interview loop** — one focused question at a time, with adaptive follow-ups based on your answers.
3. **On-demand combined ratings & model answers** — click **Get Ratings & Answers** (or type "give me my ratings and answers") to get a per-question report: score (1–10), strengths, gaps, resume alignment, and a tailored model answer, plus an overall score and hiring/preparation summary.

## Project layout

```
backend/    Spring Boot API (com.interviewer.ai)
frontend/   React + Vite client
```

### Backend API

| Method | Path | Description |
|---|---|---|
| POST | `/api/sessions` | Create session (JSON body: `resumeText`, `targetCompany`, `roleTitle`, `seniorityLevel`, `jobDescription`) → returns first question |
| POST | `/api/sessions` (multipart) | Create session with uploaded resume file (`file`, `targetCompany`, `roleTitle`, `seniorityLevel`, `jobDescription`) |
| POST | `/api/sessions/{id}/turns` | Submit an answer `{ "message": "..." }` → next question (or text report if you asked for ratings) |
| POST | `/api/sessions/{id}/evaluation` | Combined ratings & model-answers report (structured JSON) |
| GET | `/api/sessions/{id}` | Full session state: transcript + latest cached report |

CORS is enabled for the Vite dev server (`http://localhost:5173`).

## Running the backend

Requirements: JDK 21+, Maven 3.9+.

```powershell
# Set your OpenAI key
$env:OPENAI_API_KEY = "sk-..."

cd backend
mvn spring-boot:run
```

The API starts on `http://localhost:8080`. Configuration lives in
[application.yml](backend/src/main/resources/application.yml):

```yaml
spring.ai.openai.api-key: ${OPENAI_API_KEY}
```

Optionally change the chat model via `spring.ai.chat.options.model` (default `gpt-4o-mini`).

## Running the frontend

Requirements: Node 18+.

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. The Vite dev server proxies `/api/*` to `http://localhost:8080`.

## Notes

- Sessions are stored in memory (per-process). Restarting the backend clears sessions.
- Natural-language detection of ratings requests covers phrases like *rating*, *score*, *feedback*, *model answer*, *how am I doing*, *grade me*, *evaluate*.