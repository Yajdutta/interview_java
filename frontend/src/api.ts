import type {
  CreateSessionRequest,
  EvaluationReport,
  NextTurn,
  SessionResponse,
  SessionStateResponse,
} from './types';

const BASE = '/api/sessions';

async function handle<T>(res: Response): Promise<T> {
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      if (body.message) message = body.message;
    } catch {
      /* non-JSON error body */
    }
    throw new Error(message);
  }
  return res.json() as Promise<T>;
}

export async function createSession(req: CreateSessionRequest): Promise<SessionResponse> {
  const res = await fetch(BASE, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(req),
  });
  return handle<SessionResponse>(res);
}

export async function createSessionWithFile(
  file: File,
  targetCompany: string,
  roleTitle: string,
  seniorityLevel: string,
  jobDescription?: string,
): Promise<SessionResponse> {
  const form = new FormData();
  form.append('file', file);
  form.append('targetCompany', targetCompany);
  form.append('roleTitle', roleTitle);
  form.append('seniorityLevel', seniorityLevel);
  if (jobDescription) form.append('jobDescription', jobDescription);
  const res = await fetch(BASE, { method: 'POST', body: form });
  return handle<SessionResponse>(res);
}

export async function submitTurn(sessionId: string, message: string): Promise<NextTurn> {
  const res = await fetch(`${BASE}/${sessionId}/turns`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ message }),
  });
  return handle<NextTurn>(res);
}

export async function requestEvaluation(sessionId: string): Promise<EvaluationReport> {
  const res = await fetch(`${BASE}/${sessionId}/evaluation`, { method: 'POST' });
  return handle<EvaluationReport>(res);
}

export async function getSession(sessionId: string): Promise<SessionStateResponse> {
  const res = await fetch(`${BASE}/${sessionId}`);
  return handle<SessionStateResponse>(res);
}