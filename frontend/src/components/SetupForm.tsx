import { useState } from 'react';
import type { CreateSessionRequest, SessionResponse } from '../types';
import { createSession, createSessionWithFile } from '../api';

const SENIORITY_LEVELS = ['Intern', 'Junior', 'Mid-level', 'Senior', 'Staff', 'Principal'];

interface Props {
  onStarted: (session: SessionResponse) => void;
}

export default function SetupForm({ onStarted }: Props) {
  const [resumeText, setResumeText] = useState('');
  const [targetCompany, setTargetCompany] = useState('');
  const [roleTitle, setRoleTitle] = useState('');
  const [seniorityLevel, setSeniorityLevel] = useState('Mid-level');
  const [jobDescription, setJobDescription] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const canSubmit =
    !loading &&
    targetCompany.trim() !== '' &&
    roleTitle.trim() !== '' &&
    (resumeText.trim() !== '' || file !== null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!canSubmit) return;
    setLoading(true);
    setError(null);
    try {
      let session: SessionResponse;
      if (file) {
        session = await createSessionWithFile(file, targetCompany, roleTitle, seniorityLevel, jobDescription);
      } else {
        const req: CreateSessionRequest = { resumeText, targetCompany, roleTitle, seniorityLevel, jobDescription };
        session = await createSession(req);
      }
      onStarted(session);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to start interview');
    } finally {
      setLoading(false);
    }
  }

  return (
    <form className="setup-form" onSubmit={handleSubmit}>
      <h2>Start your mock interview</h2>

      <label>
        Resume (paste text or upload .txt / .md / .pdf)
        <textarea
          value={resumeText}
          onChange={(e) => setResumeText(e.target.value)}
          placeholder="Paste your resume or profile here..."
          rows={8}
          disabled={file !== null}
        />
      </label>

      <label>
        Or upload a resume file
        <input
          type="file"
          accept=".txt,.md,.pdf"
          onChange={(e) => setFile(e.target.files?.[0] ?? null)}
        />
      </label>
      {file && <p className="hint">Using uploaded file: {file.name}</p>}

      <div className="row">
        <label>
          Target company
          <input value={targetCompany} onChange={(e) => setTargetCompany(e.target.value)} placeholder="e.g. Google" />
        </label>
        <label>
          Role title
          <input value={roleTitle} onChange={(e) => setRoleTitle(e.target.value)} placeholder="e.g. Backend Engineer" />
        </label>
        <label>
          Seniority
          <select value={seniorityLevel} onChange={(e) => setSeniorityLevel(e.target.value)}>
            {SENIORITY_LEVELS.map((level) => (
              <option key={level} value={level}>{level}</option>
            ))}
          </select>
        </label>
      </div>

      <label>
        Job description (optional)
        <textarea
          value={jobDescription}
          onChange={(e) => setJobDescription(e.target.value)}
          placeholder="Paste the job description for better-targeted questions..."
          rows={4}
        />
      </label>

      {error && <p className="error">{error}</p>}

      <button type="submit" disabled={!canSubmit}>
        {loading ? 'Preparing interview…' : 'Start Interview'}
      </button>
    </form>
  );
}