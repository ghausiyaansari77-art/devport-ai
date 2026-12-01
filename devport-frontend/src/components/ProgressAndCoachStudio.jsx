import React, { useState, useEffect } from 'react';

const QUICK_PROMPTS = [
  'What should I learn next based on my GitHub repos?',
  'How can I improve my backend architecture skills?',
  'How should I prepare for FAANG / product-company interviews?',
  'What improvements do my current GitHub projects need?',
];

export default function ProgressAndCoachStudio({ username, externalProgress }) {
  const [progress, setProgress] = useState(null);
  const [newMilestone, setNewMilestone] = useState('');

  // Feature 20: AI Career Coach States
  const [question, setQuestion] = useState('');
  const [chatHistory, setChatHistory] = useState([]);
  const [askingCoach, setAskingCoach] = useState(false);

  const loadProgress = async () => {
    if (!username) return;
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/capstone/progress/${username}`);
      if (res.ok) {
        const data = await res.json();
        setProgress(data);
      }
    } catch (e) {
      console.error('Progress load error:', e);
    }
  };

  useEffect(() => {
    loadProgress();
  }, [username]);

  useEffect(() => {
    if (externalProgress) {
      setProgress(externalProgress);
    }
  }, [externalProgress]);

  const handleToggleProject = async (idx) => {
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/capstone/progress/${username}/project/${idx}/toggle`, {
        method: 'POST',
      });
      if (res.ok) setProgress(await res.json());
    } catch (e) {
      console.error('Toggle project error:', e);
    }
  };

  const handleAddMilestone = async (e) => {
    e.preventDefault();
    if (!newMilestone.trim()) return;
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/capstone/progress/${username}/milestone`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ milestone: newMilestone }),
      });
      if (res.ok) {
        setProgress(await res.json());
        setNewMilestone('');
      }
    } catch (e) {
      console.error('Add milestone error:', e);
    }
  };

  const handleAskCoach = async (customPrompt) => {
    const qText = (customPrompt || question).trim();
    if (!qText || !username) return;

    setAskingCoach(true);
    if (!customPrompt) setQuestion('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/capstone/coach/${username}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ question: qText }),
      });
      const data = await res.json();
      if (res.ok) {
        setChatHistory((prev) => [...prev, data]);
      }
    } finally {
      setAskingCoach(false);
    }
  };

  return (
    <div className="space-y-8">
      {/* FEATURE 19: Live Developer Progress Tracker */}
      {progress && (
        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
            <div>
              <div className="flex items-center gap-3">
                <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                  Cross-Module Growth Analytics
                </span>
                <h2 className="text-2xl font-extrabold text-white">Developer Progress Tracker</h2>
              </div>
              <p className="text-xs text-slate-400 mt-1">
                Real-time telemetry synced across your Skill Radar, Roadmap Milestones, Projects, and Resume
              </p>
            </div>
            <button
              onClick={loadProgress}
              className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-emerald-400 font-semibold cursor-pointer self-start"
            >
              🔄 Sync Live Progress
            </button>
          </div>

          {/* 4 Headline Metrics */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase tracking-wider">Skills Assessed / Improved</div>
              <div className="text-2xl font-black text-cyan-400 mt-1">
                {progress.totalAssessedSkills} <span className="text-xs font-normal text-emerald-400">(+{progress.skillsImprovedCount} deltas)</span>
              </div>
            </div>
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase tracking-wider">Projects Tracked</div>
              <div className="text-2xl font-black text-indigo-400 mt-1">
                {progress.projectsAddedCount} <span className="text-xs font-normal text-slate-400">({progress.projectsCompletedCount} done)</span>
              </div>
            </div>
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase tracking-wider">Learning Goals Completed</div>
              <div className="text-2xl font-black text-emerald-400 mt-1">{progress.learningGoalsCompleted}</div>
            </div>
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase tracking-wider">Resume Updated</div>
              <div className={`text-2xl font-black mt-1 ${progress.resumeUpdated ? 'text-emerald-400' : 'text-amber-400'}`}>
                {progress.resumeUpdated ? 'Yes ✅' : 'Pending'}
              </div>
            </div>
          </div>

          {/* Project Completion Tracker & Career Milestones */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            {/* Tracked Projects List */}
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <h3 className="text-xs font-bold uppercase tracking-wider text-indigo-400">
                🛠️ Project Completion Tracking ({progress.trackedProjects?.length || 0})
              </h3>
              {progress.trackedProjects && progress.trackedProjects.length !== 0 ? (
                <div className="space-y-2.5 max-h-52 overflow-y-auto pr-1">
                  {progress.trackedProjects.map((entry, idx) => {
                    const parts = entry.split('::').map((s) => s.trim());
                    const title = parts;
                    const status = parts || 'In Progress';
                    const isDone = status.toLowerCase() === 'completed';
                    return (
                      <div key={idx} className="bg-slate-900 border border-slate-800 p-3 rounded-xl flex items-center justify-between gap-2 text-xs">
                        <div>
                          <div className={`font-bold ${isDone ? 'text-emerald-400 line-through' : 'text-white'}`}>{title}</div>
                          <div className="text-[10px] font-mono text-slate-400 mt-0.5">{parts || ''}</div>
                        </div>
                        <button
                          type="button"
                          onClick={() => handleToggleProject(idx)}
                          className={`px-3 py-1 rounded-lg text-[11px] font-bold cursor-pointer border shrink-0 ${
                            isDone
                              ? 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40'
                              : 'bg-amber-500/15 text-amber-300 border-amber-500/40'
                          }`}
                        >
                          {isDone ? '✅ Completed' : '⏳ In Progress'}
                        </button>
                      </div>
                    );
                  })}
                </div>
              ) : (
                <p className="text-xs text-slate-500 italic">
                  Click "Add to Progress Tracker" on any recommended project above to track your build!
                </p>
              )}
            </div>

            {/* Career Milestones & Skill History */}
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <h3 className="text-xs font-bold uppercase tracking-wider text-amber-400">
                🏆 Career Milestones & Monthly Log
              </h3>
              <form onSubmit={handleAddMilestone} className="flex gap-2">
                <input
                  type="text"
                  value={newMilestone}
                  onChange={(e) => setNewMilestone(e.target.value)}
                  placeholder="Log milestone (e.g., Solved 100 DSA problems, Deployed SaaS)..."
                  className="flex-grow bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-xs text-slate-100 outline-none focus:border-amber-500"
                />
                <button
                  type="submit"
                  className="bg-amber-500 hover:bg-amber-400 text-slate-950 font-bold text-xs px-3.5 py-2 rounded-xl cursor-pointer shrink-0"
                >
                  + Add
                </button>
              </form>

                            <div className="space-y-2 max-h-40 overflow-y-auto pr-1">
                {progress.careerMilestones?.map((m, idx) => {
                  const parts = m.split('::').map((s) => s.trim());
                  return (
                    <div key={idx} className="bg-slate-900/80 border border-slate-800 px-3 py-2 rounded-xl flex items-center justify-between text-xs">
                      <span className="text-slate-200">🏅 {parts.at(0)}</span>
                      <span className="text-[10px] font-mono text-slate-500">{parts.at(1) || ''}</span>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        </section>
      )}

      {/* FEATURE 20: Personal Context-Aware AI Career Coach */}
      <section className="bg-slate-900 border-2 border-purple-500/40 rounded-3xl p-7 shadow-2xl space-y-6">
        <div className="border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3">
            <span className="bg-purple-500/20 text-purple-400 border border-purple-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Context-Aware Personal Mentor
            </span>
            <h2 className="text-2xl font-extrabold text-white">AI Career Coach</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Ask anything about your career, backend architecture, FAANG prep, or GitHub improvements—grounded in @{username}'s live data
          </p>
        </div>

        {/* Quick Starter Prompt Chips */}
        <div className="flex flex-wrap gap-2">
          {QUICK_PROMPTS.map((qp) => (
            <button
              key={qp}
              type="button"
              onClick={() => handleAskCoach(qp)}
              disabled={askingCoach}
              className="text-xs bg-slate-950 hover:bg-purple-500/15 border border-slate-800 hover:border-purple-500/40 text-slate-300 hover:text-purple-200 px-3.5 py-1.5 rounded-full transition-all cursor-pointer"
            >
              💬 {qp}
            </button>
          ))}
        </div>

        {/* Chat Conversation Feed */}
        {chatHistory.length !== 0 && (
          <div className="space-y-4 max-h-96 overflow-y-auto pr-1">
            {chatHistory.map((turn, idx) => (
              <div key={idx} className="space-y-2.5">
                <div className="flex justify-end">
                  <div className="bg-purple-600 text-white text-xs font-medium px-4 py-2.5 rounded-2xl rounded-br-sm max-w-xl">
                    {turn.question}
                  </div>
                </div>
                <div className="bg-slate-950 border border-slate-800 rounded-2xl rounded-bl-sm p-4 space-y-2 max-w-3xl">
                  <div className="text-[10px] font-mono text-purple-400">{turn.contextUsed}</div>
                  <p className="text-xs text-slate-200 whitespace-pre-wrap leading-relaxed">{turn.coachResponse}</p>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Question Input Bar */}
        <form
          onSubmit={(e) => {
            e.preventDefault();
            handleAskCoach();
          }}
          className="flex flex-col sm:flex-row gap-3"
        >
          <input
            type="text"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            placeholder="Ask your AI Career Coach (e.g., How can I upgrade my GitHub projects for SDE-1 roles?)..."
            className="flex-grow bg-slate-950 border border-slate-700 focus:border-purple-500 rounded-xl px-4 py-3 text-xs text-slate-100 outline-none"
          />
          <button
            type="submit"
            disabled={askingCoach || !question.trim()}
            className="bg-gradient-to-r from-purple-500 to-indigo-500 hover:opacity-90 disabled:opacity-40 text-white font-extrabold text-xs px-6 py-3 rounded-xl shadow-lg cursor-pointer shrink-0"
          >
            {askingCoach ? '🧠 Thinking...' : '🚀 Ask Career Coach'}
          </button>
        </form>
      </section>
    </div>
  );
}
