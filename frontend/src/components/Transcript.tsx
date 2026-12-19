import type { TurnDto } from '../types';

export default function Transcript({ turns }: { turns: TurnDto[] }) {
  return (
    <div className="transcript">
      {turns.map((turn) => (
        <div key={turn.index} className={`bubble ${turn.role}`}>
          <span className="speaker">{turn.role === 'interviewer' ? 'Interviewer' : 'You'}</span>
          <p>{turn.content}</p>
        </div>
      ))}
    </div>
  );
}