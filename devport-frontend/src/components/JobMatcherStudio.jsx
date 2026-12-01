import React, { useState, useEffect } from 'react';

export default function JobMatcherStudio({ username }) {
  const [jobTitle, setJobTitle] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [jobDescription, setJobDescription] = useState('');

  const [activeReport, setActiveReport] = useState(null);
  const [savedHistory, setSavedHistory] = useState([]);
  const [evaluating, setEvaluating] = useState(false);
  const [error, setError] = useState('');

  const fetchHistory = async () => {
    if (!username) return;
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/jobs/history/${username}`);
      if (res.ok) {
        const list = await res.json();
        setSavedHistory(Array.isArray(list) ? list : []);
        if (!activeReport && list.length !== 0) {
          setActiveReport(list);
        }
      }
    } catch (e) {
      console.error('Job history fetch error:', e);
    }
  };

  useEffect(() => {
    fetchHistory();
  }, [username]);

  const handleEvaluateJob = async (e) => {
    e.preventDefault();
    if (!jobDescription.trim() || !username) return;

    setEvaluating(true);
    setError('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/jobs/evaluate/${username}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          jobTitle: jobTitle.trim() || 'Software Engineer',
          companyName: companyName.trim() || 'Target Company',
          jobDescription,
        }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Job match evaluation failed.');

      setActiveReport(data);
      setJobTitle('');
      setCompanyName('');
      setJobDescription('');
      await fetchHistory();
    } catch (err) {
      setError(err.message);
    } finally {
      setEvaluating(false);
    }
  };

  const handleDeleteJob = async (id) => {
    try {
      await fetch(`http://localhost:8086/api/v1/career/jobs/${id}`, { method: 'DELETE' });
      if (activeReport?.id === id) setActiveReport(null);
      await fetchHistory();
    } catch (e) {
      console.error('Delete job error:', e);
    }
  };

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header */}
      <div className="border-b border-slate-800 pb-4">
        <div className="flex items-center gap-3">
          <span className="bg-rose-500/20 text-rose-400 border border-rose-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
            Holistic Role Fit & History
          </span>
          <h2 className="text-2xl font-extrabold text-white">AI Job Description Matcher</h2>
        </div>
        <p className="text-xs text-slate-400 mt-1">
          Compare your GitHub portfolio against multiple target job descriptions, track match history, and discover bridge projects
        </p>
      </div>

      {/* Input Form to Evaluate & Save New Job */}
      <form onSubmit={handleEvaluateJob} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-4">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
          <input
            type="text"
            value={jobTitle}
            onChange={(e) => setJobTitle(e.target.value)}
            placeholder="Target Job Role (e.g., Frontend Developer, Java Backend Engineer)"
            className="bg-slate-900 border border-slate-800 focus:border-rose-500 rounded-xl px-4 py-2.5 text-slate-100 outline-none"
          />
          <input
            type="text"
            value={companyName}
            onChange={(e) => setCompanyName(e.target.value)}
            placeholder="Company Name (e.g., Google, Razorpay, Startup)"
            className="bg-slate-900 border border-slate-800 focus:border-rose-500 rounded-xl px-4 py-2.5 text-slate-100 outline-none"
          />
        </div>

        <textarea
          rows={3}
          required
          value={jobDescription}
          onChange={(e) => setJobDescription(e.target.value)}
          placeholder="Paste full Job Description & required skills here..."
          className="w-full bg-slate-900 border border-slate-800 focus:border-rose-500 rounded-xl p-3.5 text-xs text-slate-100 outline-none"
        />

        <div className="flex items-center justify-between gap-3">
          <span className="text-[11px] text-slate-500">All evaluations are saved to PostgreSQL for side-by-side comparison</span>
          <button
            type="submit"
            disabled={evaluating}
            className="bg-gradient-to-r from-rose-500 to-pink-500 hover:opacity-90 text-white font-extrabold text-xs px-5 py-2.5 rounded-xl shadow-lg cursor-pointer"
          >
            {evaluating ? '🎯 Evaluating Job Fit...' : '✨ Evaluate & Save Job Match'}
          </button>
        </div>
      </form>

      {error && (
        <div className="bg-rose-950/40 border border-rose-500/40 text-rose-300 text-xs p-3 rounded-xl">
          ⚠️ {error}
        </div>
      )}

      {/* Active Job Match Report */}
      {activeReport && (
        <div className="bg-slate-950 border-2 border-rose-500/30 rounded-2xl p-6 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 pb-4">
            <div>
              <h3 className="text-lg font-extrabold text-white">
                {activeReport.jobTitle} <span className="text-rose-400">@ {activeReport.companyName}</span>
              </h3>
              <p className="text-xs text-slate-300 mt-1">{activeReport.skillGapSummary}</p>
            </div>
            <div className="px-4 py-2 rounded-xl bg-rose-500/15 border border-rose-500/40 text-rose-300 font-black text-base">
              Overall Match: {activeReport.overallMatchScore}%
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-5 text-xs">
            <div className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
              <div className="font-bold text-emerald-400">✅ Matching Skills</div>
              <div className="flex flex-wrap gap-1.5">
                {activeReport.matchingSkills?.map((s, i) => (
                  <span key={i} className="bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 px-2.5 py-1 rounded-lg">
                    {s}
                  </span>
                ))}
              </div>
            </div>

            <div className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
              <div className="font-bold text-amber-400">⚠️ Missing Skills (Skill Gap)</div>
              <div className="flex flex-wrap gap-1.5">
                {activeReport.missingSkills?.map((s, i) => (
                  <span key={i} className="bg-amber-500/10 border border-amber-500/30 text-amber-300 px-2.5 py-1 rounded-lg">
                    {s}
                  </span>
                ))}
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-5 text-xs">
            <div className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
              <div className="font-bold text-cyan-400">🛠️ Recommended Bridge Projects</div>
              <ul className="space-y-1.5 text-slate-300">
                {activeReport.recommendedProjects?.map((p, i) => (
                  <li key={i}>• {p}</li>
                ))}
              </ul>
            </div>

            <div className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
              <div className="font-bold text-purple-400">📄 Resume Optimization Tips</div>
              <ul className="space-y-1.5 text-slate-300">
                {activeReport.resumeOptimizationTips?.map((t, i) => (
                  <li key={i}>➔ {t}</li>
                ))}
              </ul>
            </div>
          </div>
        </div>
      )}

      {/* Saved Job Match History List */}
      {savedHistory.length !== 0 && (
        <div className="space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-slate-400">
            🗂️ Saved Job Match History ({savedHistory.length})
          </h4>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {savedHistory.map((item) => (
              <div
                key={item.id}
                onClick={() => setActiveReport(item)}
                className={`p-4 rounded-2xl border cursor-pointer transition-all flex items-center justify-between ${
                  activeReport?.id === item.id
                    ? 'bg-slate-800 border-rose-500'
                    : 'bg-slate-950 border-slate-800 hover:border-slate-700'
                }`}
              >
                <div className="truncate pr-2">
                  <div className="text-xs font-bold text-white truncate">{item.jobTitle}</div>
                  <div className="text-[11px] text-slate-400 truncate">@ {item.companyName}</div>
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  <span className="text-xs font-black text-rose-400">{item.overallMatchScore}%</span>
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleDeleteJob(item.id);
                    }}
                    className="text-slate-500 hover:text-rose-400 text-xs px-1.5 py-0.5"
                  >
                    ✕
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </section>
  );
}
