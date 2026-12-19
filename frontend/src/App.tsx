import { useCallback, useRef, useState } from 'react';
import { requestEvaluation, submitTurn } from './api';
import type { EvaluationReport, SessionResponse, TurnDto } from './types';
import SetupForm from './components/SetupForm';
import Transcript from './components/Transcript';
import ReportView from './components/ReportView';

type View = 'interview' | 'report';

export default function App() {
  const [session, setSession] = useState<SessionResponse | null>(null);
  const [turns, setTurns] = useState<TurnDto[]>([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [view, setView] = useState<View>('interview');
  const [report, setReport] = useState<EvaluationReport | null>(null);
  const nextIndex = useRef(0);

  const handleStarted = useCallback((started: SessionResponse) => {
    setSession(started);
    nextIndex.current = 1; // opening message is turn 0
    setTurns([
      { index: 0, role: 'interviewer', content: started.openingMessage },
      { index: 1, role: 'interviewer', content: started.firstQuestion },
    ]);
    setView('interview');
    setReport(null);
  }, []);

  async function send(message: string) {
    if (!session || !message.trim() || sending) return;
    setSending(true);
    setError(null);
    const candidateTurn: TurnDto = { index: nextIndex.current++, role: 'candidate', content: message };
    setTurns((prev) => [...prev, candidateTurn]);
    setInput('');
    try {
      const result = await submitTurn(session.sessionId, message);
      if (result.evaluationRequested) {
        // The backend already generated the report; refetch structured state to render cards.
        const state = await fetch(`${'/api/sessions'}/${session.sessionId}`).then((r) => r.json());
        if (state.lastReport) {
          setReport(state.lastReport as EvaluationReport);
          setView('report');
        } else {
          setTurns((prev) => [...prev, { index: nextIndex.current++, role: 'interviewer', content: result.message }]);
        }
      } else {
        setTurns((prev) => [...prev, { index: nextIndex.current++, role: 'interviewer', content: result.message }]);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong');
    } finally {
      setSending(false);
    }
  }

  async function getRatings() {
    if (!session || sending) return;
    setSending(true);
    setError(null);
    try {
      const evaluation = await requestEvaluation(session.sessionId);
      setReport(evaluation);
      setView('report');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to generate ratings');
    } finally {
      setSending(false);
    }
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    void send(input);
  }

  if (!session) {
    return (
      <main className="app">
        <h1>AI Software Interviewer</h1>
        <SetupForm onStarted={handleStarted} />
      </main>
    );
  }

  return (
    <main className="app">
      <header className="topbar">
        <div>
          <h1>AI Software Interviewer</h1>
          <p className="subtitle">
            Practicing for <strong>{session.roleTitle}</strong> at <strong>{session.targetCompany}</strong>{' '}
            ({session.seniorityLevel})
          </p>
        </div>
        <nav className="tabs">
          <button className={view === 'interview' ? 'active' : ''} onClick={() => setView('interview')}>
            Interview
          </button>
          <button
            className={`ratings-btn ${view === 'report' ? 'active' : ''}`}
            onClick={getRatings}
            disabled={sending}
          >
            {sending && view !== 'report' ? 'Generating…' : 'Get Ratings & Answers'}
          </button>
        </nav>
      </header>

      {error && <p className="error">{error}</p>}

      {view === 'report' && report ? (
        <ReportView report={report} />
      ) : (
        <>
          <Transcript turns={turns} />
          <form className="answer-form" onSubmit={handleSubmit}>
            <textarea
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Type your answer… (or ask for 'my ratings and answers')"
              rows={3}
              disabled={sending}
            />
            <button type="submit" disabled={sending || input.trim() === ''}>
              {sending ? 'Thinking…' : 'Send'}
            </button>
          </form>
        </>
      )}
    </main>
  );
}