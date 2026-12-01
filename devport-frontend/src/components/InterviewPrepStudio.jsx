import React, { useState } from 'react';

const INTERVIEW_ROLES = [
  'Full Stack Developer',
  'React Frontend Developer',
  'Java & Spring Boot Backend Engineer',
  'Software Development Engineer (SDE-1)',
  'System Design & Cloud Engineer',
];

export default function InterviewPrepStudio({ username }) {
  const [role, setRole] = useState('Full Stack Developer');
  const [difficulty, setDifficulty] = useState('Intermediate');
  const [session, setSession] = useState(null);
  const [generating, setGenerating] = useState(false);

  // Mock Interview Answers & Rubric Evaluations
  const [answersMap, setAnswersMap] = useState({});
  const [evaluationsMap, setEvaluationsMap] = useState({});
  const [evaluatingIdx, setEvaluatingIdx] = useState(null);

  // Interactive MCQ Selections
  const [mcqSelections, setMcqSelections] = useState({});

  const handleGenerateSession = async () => {
    if (!username) return;
    setGenerating(true);
    setAnswersMap({});
    setEvaluationsMap({});
    setMcqSelections({});
    try {
      const url = `http://localhost:8086/api/v1/career/interview/generate/${username}?role=${encodeURIComponent(role)}&difficulty=${encodeURIComponent(difficulty)}`;
      const res = await fetch(url, { method: 'POST' });
      const data = await res.json();
      if (res.ok) setSession(data);
    } finally {
      setGenerating(false);
    }
  };

  const handleEvaluateAnswer = async (idx, qObj) => {
    const candidateAns = answersMap[idx] || '';
    if (!candidateAns.trim()) return;

    setEvaluatingIdx(idx);
    try {
      const res = await fetch('http://localhost:8086/api/v1/career/interview/evaluate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          role,
          question: qObj.question,
          expectedConcepts: qObj.expectedConcepts,
          answer: candidateAns,
        }),
      });
      const data = await res.json();
      if (res.ok) {
        setEvaluationsMap((prev) => ({ ...prev, [idx]: data }));
      }
    } finally {
      setEvaluatingIdx(null);
    }
  };

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header & Controls */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Rubric-Based Mock & Quiz Engine
            </span>
            <h2 className="text-2xl font-extrabold text-white">AI Interview Preparation Studio</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Practice role-specific mock questions with 3-pillar rubric grading and interactive technical MCQs
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <select
            value={role}
            onChange={(e) => setRole(e.target.value)}
            className="bg-slate-950 border border-slate-700 rounded-xl px-3.5 py-2.5 text-xs text-slate-100 font-semibold outline-none"
          >
            {INTERVIEW_ROLES.map((r) => (
              <option key={r} value={r}>{r}</option>
            ))}
          </select>

          <select
            value={difficulty}
            onChange={(e) => setDifficulty(e.target.value)}
            className="bg-slate-950 border border-slate-700 rounded-xl px-3.5 py-2.5 text-xs text-slate-100 font-semibold outline-none"
          >
            <option value="Beginner">🟢 Beginner</option>
            <option value="Intermediate">🟡 Intermediate</option>
            <option value="Advanced">🔴 Advanced</option>
          </select>

          <button
            onClick={handleGenerateSession}
            disabled={generating}
            className="bg-gradient-to-r from-emerald-500 to-teal-500 hover:opacity-90 text-slate-950 font-extrabold text-xs px-5 py-2.5 rounded-xl shadow-lg cursor-pointer"
          >
            {generating ? '🎙️ Preparing Mock Room...' : '✨ Start Mock Interview'}
          </button>
        </div>
      </div>

      {session && (
        <div className="space-y-8">
          {/* Mock Interview Questions with Rubric Evaluation */}
          <div className="space-y-4">
            <h3 className="text-sm font-extrabold uppercase tracking-wider text-emerald-400">
              🎙️ Mock Interview Room ({session.difficulty} • Context: {session.verifiedSkillContext})
            </h3>

            <div className="space-y-4">
              {session.questions?.map((q, idx) => {
                const evalData = evaluationsMap[idx];
                return (
                  <div key={idx} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] font-bold uppercase px-2.5 py-0.5 rounded bg-emerald-500/10 text-emerald-400 border border-emerald-500/30">
                        Q{idx + 1} • {q.topic}
                      </span>
                    </div>

                    <p className="text-sm font-bold text-white leading-relaxed">{q.question}</p>

                    <textarea
                      rows={3}
                      value={answersMap[idx] || ''}
                      onChange={(e) => setAnswersMap((prev) => ({ ...prev, [idx]: e.target.value }))}
                      placeholder="Type your technical answer here for 3-pillar rubric evaluation..."
                      className="w-full bg-slate-900 border border-slate-800 focus:border-emerald-500 rounded-xl p-3 text-xs text-slate-200 outline-none"
                    />

                    <div className="flex justify-end">
                      <button
                        type="button"
                        onClick={() => handleEvaluateAnswer(idx, q)}
                        disabled={evaluatingIdx === idx || !(answersMap[idx] || '').trim()}
                        className="bg-emerald-500 hover:bg-emerald-400 disabled:opacity-40 text-slate-950 font-bold text-xs px-4 py-2 rounded-xl cursor-pointer"
                      >
                        {evaluatingIdx === idx ? 'Grading Rubric...' : '📊 Submit for Rubric Evaluation'}
                      </button>
                    </div>

                    {evalData && (
                      <div className="bg-slate-900 border border-emerald-500/30 rounded-xl p-4 space-y-2.5 text-xs">
                        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-800 pb-2">
                          <span className="font-black text-emerald-400 text-sm">
                            Rubric Score: {evalData.rubricScore}/10 ({evalData.verdict})
                          </span>
                          <span className="font-mono text-[11px] text-cyan-300">{evalData.rubricBreakdown}</span>
                        </div>
                        <p className="text-amber-300"><strong>Mentor Feedback:</strong> {evalData.feedback}</p>
                        <p className="text-slate-300"><strong>Ideal High-Bar Answer:</strong> {evalData.idealAnswer}</p>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </div>

          {/* Interactive Technical MCQ Quiz */}
          <div className="space-y-4 border-t border-slate-800 pt-6">
            <h3 className="text-sm font-extrabold uppercase tracking-wider text-cyan-400">
              🧠 Rapid Technical MCQ Quiz
            </h3>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {session.mcqs?.map((mcq, mIdx) => {
                const chosen = mcqSelections[mIdx];
                const hasAnswered = chosen !== undefined;
                return (
                  <div key={mIdx} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 flex flex-col justify-between space-y-3">
                    <div className="space-y-3">
                      <p className="text-xs font-bold text-white leading-relaxed">{mIdx + 1}. {mcq.question}</p>
                      <div className="space-y-2">
                        {mcq.options?.map((opt, oIdx) => {
                          let btnStyle = 'bg-slate-900 border-slate-800 text-slate-300 hover:border-slate-700';
                          if (hasAnswered) {
                            if (oIdx === mcq.correctIndex) {
                              btnStyle = 'bg-emerald-500/20 border-emerald-500 text-emerald-300 font-bold';
                            } else if (oIdx === chosen) {
                              btnStyle = 'bg-rose-500/20 border-rose-500 text-rose-300';
                            }
                          }
                          return (
                            <button
                              key={oIdx}
                              type="button"
                              onClick={() => setMcqSelections((prev) => ({ ...prev, [mIdx]: oIdx }))}
                              className={`w-full text-left px-3 py-2 rounded-xl border text-xs transition-all cursor-pointer ${btnStyle}`}
                            >
                              {opt}
                            </button>
                          );
                        })}
                      </div>
                    </div>

                    {hasAnswered && (
                      <div className="text-[11px] text-cyan-300 bg-slate-900 border border-slate-800 p-2.5 rounded-xl">
                        💡 {mcq.explanation}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
