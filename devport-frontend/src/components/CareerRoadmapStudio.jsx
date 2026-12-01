import React, { useState, useEffect } from 'react';

const CAREER_TARGETS = [
  'Full Stack Developer',
  'Backend Systems Engineer',
  'Frontend React Architect',
  'Java & Spring Boot Enterprise Developer',
  'DevOps & Cloud Engineer',
  'AI & Data Systems Engineer',
];

export default function CareerRoadmapStudio({ username }) {
  const [targetRole, setTargetRole] = useState('Full Stack Developer');
  const [roadmap, setRoadmap] = useState(null);
  const [generating, setGenerating] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!username) return;
    fetch(`http://localhost:8086/api/v1/career/roadmap/${username}`)
      .then((res) => res.json())
      .then((data) => {
        if (data && data.phases && data.phases.length !== 0) {
          setRoadmap(data);
          if (data.targetCareerRole) setTargetRole(data.targetCareerRole);
        }
      })
      .catch(() => {});
  }, [username]);

  const handleGenerateRoadmap = async () => {
    if (!username) return;
    setGenerating(true);
    setError('');
    try {
      const url = `http://localhost:8086/api/v1/career/roadmap/generate/${username}?targetRole=${encodeURIComponent(targetRole)}`;
      const res = await fetch(url, { method: 'POST' });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to generate career roadmap.');
      setRoadmap(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setGenerating(false);
    }
  };

  const handleToggleTopic = async (topicName) => {
    if (!username) return;
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/roadmap/toggle-topic/${username}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ topic: topicName }),
      });
      if (res.ok) {
        const updated = await res.json();
        setRoadmap(updated);
      }
    } catch (e) {
      console.error('Topic toggle error:', e);
    }
  };

  // Parse structured phase strings into objects
  const parsedPhases = (roadmap?.phases || []).map((raw) => {
    const parts = raw.split('::').map((p) => p.trim());
    return {
      title: parts[0] || 'Learning Phase',
      topics: parts[1] ? parts[1].split(',').map((t) => t.trim()).filter(Boolean) : [],
      project: parts[2] || 'Build a practical portfolio project',
      resourceUrl: parts[3] || 'https://roadmap.sh',
    };
  });

  const allTopicsCount = parsedPhases.reduce((acc, p) => acc + p.topics.length, 0);
  const completedSet = new Set(roadmap?.completedTopics || []);
  const completedCount = completedSet.size;
  const progressPct = allTopicsCount !== 0 ? Math.round((completedCount / allTopicsCount) * 100) : 0;

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-cyan-500/20 text-cyan-400 border border-cyan-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Personalized Growth Tracker
            </span>
            <h2 className="text-2xl font-extrabold text-white">AI Career Roadmap Generator</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Interactive 4-phase learning roadmap tailored from your current GitHub skills toward your target role
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <select
            value={targetRole}
            onChange={(e) => setTargetRole(e.target.value)}
            className="bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-xs text-slate-100 font-semibold outline-none focus:border-cyan-500"
          >
            {CAREER_TARGETS.map((r) => (
              <option key={r} value={r}>🎯 Target: {r}</option>
            ))}
          </select>

          <button
            onClick={handleGenerateRoadmap}
            disabled={generating}
            className="bg-gradient-to-r from-cyan-500 to-blue-500 hover:opacity-90 text-slate-950 font-extrabold text-xs px-5 py-2.5 rounded-xl shadow-lg cursor-pointer"
          >
            {generating ? '🗺️ Building Roadmap...' : roadmap ? '🔄 Regenerate Roadmap' : '✨ Generate Career Roadmap'}
          </button>
        </div>
      </div>

      {error && (
        <div className="bg-rose-950/40 border border-rose-500/40 text-rose-300 text-xs p-3 rounded-xl">
          ⚠️ {error}
        </div>
      )}

      {roadmap && (
        <div className="space-y-6">
          {/* Learning Progress Bar & Current Skill Baseline */}
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
              <div>
                <span className="text-slate-400">Current GitHub Baseline: </span>
                <strong className="text-emerald-400">{roadmap.currentSkillsSummary}</strong>
              </div>
              <div className="font-extrabold text-cyan-400">
                Milestone Progress: {completedCount}/{allTopicsCount} Topics ({progressPct}%)
              </div>
            </div>
            <div className="w-full h-2.5 bg-slate-900 rounded-full overflow-hidden">
              <div
                style={{ width: `${progressPct}%` }}
                className="h-full bg-gradient-to-r from-cyan-500 to-emerald-400 transition-all duration-500"
              />
            </div>
          </div>

          {/* 4-Phase Interactive Checklist Grid */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {parsedPhases.map((phase, pIdx) => (
              <div key={pIdx} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 flex flex-col justify-between space-y-4">
                <div className="space-y-3">
                  <h3 className="text-sm font-extrabold text-cyan-400">{phase.title}</h3>
                  <div className="space-y-2">
                    {phase.topics.map((topic, tIdx) => {
                      const isDone = completedSet.has(topic);
                      return (
                        <button
                          key={tIdx}
                          type="button"
                          onClick={() => handleToggleTopic(topic)}
                          className={`w-full text-left px-3.5 py-2 rounded-xl border text-xs font-medium flex items-center justify-between transition-all cursor-pointer ${
                            isDone
                              ? 'bg-emerald-500/15 border-emerald-500/40 text-emerald-300 line-through'
                              : 'bg-slate-900 border-slate-800 text-slate-200 hover:border-slate-700'
                          }`}
                        >
                          <span>{isDone ? '✅' : '⬜'} {topic}</span>
                          <span className="text-[10px] text-slate-500">{isDone ? 'Completed' : 'Mark Done'}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="border-t border-slate-800 pt-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-[11px]">
                  <span className="text-amber-300 font-semibold">🛠️ {phase.project}</span>
                  <a
                    href={phase.resourceUrl.startsWith('http') ? phase.resourceUrl : `https://${phase.resourceUrl}`}
                    target="_blank"
                    rel="noreferrer"
                    className="text-cyan-400 hover:underline font-bold shrink-0"
                  >
                    Docs & Guide ↗
                  </a>
                </div>
              </div>
            ))}
          </div>

          {/* Weekly Learning Goals */}
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
            <h4 className="text-xs font-bold uppercase tracking-wider text-purple-400">
              📅 Weekly Learning Goals & Milestones
            </h4>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {roadmap.weeklyLearningGoals?.map((goal, idx) => (
                <div key={idx} className="bg-slate-900 border border-slate-800 p-3.5 rounded-xl text-xs text-slate-300 flex items-start gap-2.5">
                  <span className="text-purple-400 font-bold">🎯</span>
                  <span>{goal}</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
