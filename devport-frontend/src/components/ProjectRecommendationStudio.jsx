import React, { useState } from 'react';

const PROJECT_FOCUSES = [
  'Full Stack & System Engineering',
  'Backend Distributed Systems & APIs',
  'Frontend Interactive SaaS & UI',
  'AI-Powered Developer Tools',
  'Cloud, DevOps & Microservices',
];

export default function ProjectRecommendationStudio({ username, onProjectAdded }) {
  const [focus, setFocus] = useState('Full Stack & System Engineering');
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [addedTitles, setAddedTitles] = useState({});

  const handleRecommend = async () => {
    if (!username) return;
    setLoading(true);
    try {
      const url = `http://localhost:8086/api/v1/career/capstone/projects/recommend/${username}?focus=${encodeURIComponent(focus)}`;
      const res = await fetch(url, { method: 'POST' });
      const json = await res.json();
      if (res.ok) setData(json);
    } finally {
      setLoading(false);
    }
  };

  const handleTrackProject = async (proj) => {
    if (!username) return;
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/capstone/progress/${username}/project`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: proj.title,
          techStack: (proj.technologies || []).join(', '),
        }),
      });
      if (res.ok) {
        const updatedProgress = await res.json();
        setAddedTitles((prev) => ({ ...prev, [proj.title]: true }));
        if (onProjectAdded) onProjectAdded(updatedProgress);
      }
    } catch (e) {
      console.error('Track project error:', e);
    }
  };

  const getDiffColor = (diff) => {
    const d = (diff || '').toLowerCase();
    if (d.includes('advanced')) return 'text-rose-400 bg-rose-500/10 border-rose-500/30';
    if (d.includes('beginner')) return 'text-emerald-400 bg-emerald-500/10 border-emerald-500/30';
    return 'text-amber-400 bg-amber-500/10 border-amber-500/30';
  };

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-indigo-500/20 text-indigo-400 border border-indigo-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Portfolio Builder Ideas
            </span>
            <h2 className="text-2xl font-extrabold text-white">AI Project Recommendation Engine</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            High-impact capstone project blueprints tailored to bridge your missing skill gaps
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <select
            value={focus}
            onChange={(e) => setFocus(e.target.value)}
            className="bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-xs text-slate-100 font-semibold outline-none"
          >
            {PROJECT_FOCUSES.map((f) => (
              <option key={f} value={f}>🎯 {f}</option>
            ))}
          </select>

          <button
            onClick={handleRecommend}
            disabled={loading}
            className="bg-gradient-to-r from-indigo-500 to-purple-500 hover:opacity-90 text-white font-extrabold text-xs px-5 py-2.5 rounded-xl shadow-lg cursor-pointer"
          >
            {loading ? '💡 Designing Blueprints...' : '✨ Recommend Projects'}
          </button>
        </div>
      </div>

      {data && data.recommendedProjects && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {data.recommendedProjects.map((proj, idx) => {
            const isAdded = addedTitles[proj.title];
            return (
              <div key={idx} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 flex flex-col justify-between space-y-4">
                <div className="space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="text-base font-extrabold text-white">{idx + 1}. {proj.title}</h3>
                    <span className={`text-[10px] font-bold px-2.5 py-0.5 rounded border shrink-0 ${getDiffColor(proj.difficulty)}`}>
                      {proj.difficulty}
                    </span>
                  </div>

                  <p className="text-xs text-slate-300 leading-relaxed">
                    <strong className="text-indigo-400">Objective:</strong> {proj.learningObjectives}
                  </p>

                  <div className="flex flex-wrap gap-1.5">
                    {proj.technologies?.map((tech, tIdx) => (
                      <span key={tIdx} className="text-[11px] font-mono bg-slate-900 border border-slate-700 px-2.5 py-0.5 rounded-lg text-cyan-300">
                        {tech}
                      </span>
                    ))}
                  </div>

                  <div className="space-y-1.5 pt-1">
                    <div className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Suggested Milestones</div>
                    <ul className="space-y-1 text-xs text-slate-300">
                      {proj.milestones?.map((m, mIdx) => (
                        <li key={mIdx} className="flex items-start gap-2">
                          <span className="text-indigo-400 font-bold">•</span>
                          <span>{m}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                </div>

                <div className="pt-3 border-t border-slate-800 flex justify-end">
                  <button
                    type="button"
                    onClick={() => handleTrackProject(proj)}
                    disabled={isAdded}
                    className={`px-4 py-2 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                      isAdded
                        ? 'bg-emerald-500/20 text-emerald-400 border border-emerald-500/40'
                        : 'bg-indigo-500 hover:bg-indigo-400 text-white'
                    }`}
                  >
                    {isAdded ? '✅ Added to Progress Tracker' : '➕ Add to Progress Tracker'}
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}
