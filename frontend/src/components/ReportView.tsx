import type { EvaluationReport, QuestionEvaluation } from '../types';

function scoreClass(score: number | null): string {
  if (score === null) return 'none';
  if (score >= 7) return 'good';
  if (score >= 4) return 'mid';
  return 'low';
}

function EvaluationCard({ evaluation }: { evaluation: QuestionEvaluation }) {
  return (
    <article className="evaluation-card">
      <header>
        <span className={`score-badge ${scoreClass(evaluation.score)}`}>
          {evaluation.answered ? `${evaluation.score}/10` : 'Unanswered'}
        </span>
        <h4>Q{evaluation.number}. {evaluation.question}</h4>
      </header>

      <section>
        <h5>Your answer</h5>
        <p>{evaluation.answered ? evaluation.candidateAnswer : 'No answer was given for this question.'}</p>
      </section>

      {evaluation.answered && (
        <>
          <section>
            <h5>Strengths</h5>
            <p>{evaluation.strengths}</p>
          </section>
          <section>
            <h5>Gaps</h5>
            <p>{evaluation.gaps}</p>
          </section>
          <section>
            <h5>Resume alignment</h5>
            <p>{evaluation.resumeAlignment}</p>
          </section>
        </>
      )}

      <section className="model-answer">
        <h5>Model answer</h5>
        <p>{evaluation.modelAnswer}</p>
      </section>
    </article>
  );
}

export default function ReportView({ report }: { report: EvaluationReport }) {
  return (
    <div className="report-view">
      <div className="report-summary">
        <h3>Combined Ratings &amp; Model Answers</h3>
        <p className="overall">
          Overall score:{' '}
          <strong>{report.overallScore !== null ? `${report.overallScore}/10` : 'N/A'}</strong>
        </p>
        <p><strong>Hiring summary:</strong> {report.hiringSummary}</p>
        <p><strong>Preparation advice:</strong> {report.preparationAdvice}</p>
      </div>
      {report.evaluations.map((evaluation) => (
        <EvaluationCard key={evaluation.number} evaluation={evaluation} />
      ))}
    </div>
  );
}