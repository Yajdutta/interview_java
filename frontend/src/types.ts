// Mirrors the Java DTOs in com.interviewer.ai.dto

export interface CreateSessionRequest {
  resumeText: string;
  targetCompany: string;
  roleTitle: string;
  seniorityLevel: string;
  jobDescription?: string;
}

export interface SessionResponse {
  sessionId: string;
  targetCompany: string;
  roleTitle: string;
  seniorityLevel: string;
  openingMessage: string;
  firstQuestion: string;
}

export interface TurnDto {
  index: number;
  role: 'interviewer' | 'candidate';
  content: string;
}

export interface QuestionEvaluation {
  number: number;
  question: string;
  candidateAnswer: string;
  answered: boolean;
  score: number | null;
  strengths: string;
  gaps: string;
  resumeAlignment: string;
  modelAnswer: string;
}

export interface EvaluationReport {
  sessionId: string;
  evaluations: QuestionEvaluation[];
  overallScore: number | null;
  hiringSummary: string;
  preparationAdvice: string;
}

export interface NextTurn {
  message: string;
  evaluationRequested: boolean;
}

export interface SessionStateResponse {
  sessionId: string;
  targetCompany: string;
  roleTitle: string;
  seniorityLevel: string;
  turns: TurnDto[];
  lastReport: EvaluationReport | null;
}