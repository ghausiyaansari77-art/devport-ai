import React from 'react';

export default function GitHubHealthPanel({ healthReport, onRefresh, refreshing }) {
  if (!healthReport) return null;

  const pillars = [
    { label: 'Profile Completeness', score: healthReport.profileCompletenessScore, color: 'bg-emerald-500' },
    { label: 'Repository Documentation', score: healthReport.repositoryDocumentationScore, color: 'bg-cyan-500' },
    { label: 'Project Organization', score: healthReport.projectOrganizationScore, color: 'bg-indigo-500' },
    { label: 'Development Activity', score: healthReport.developmentActivityScore, color: 'bg-amber-500' },
  ];

  const getScoreBadge = (score) => {
    if (score >= 80) return 'text-emerald-400 border-emerald-500/40 bg-emerald-500/10';
    if (score >= 60) return 'text-cyan-400 border-cyan-500/40 bg-cyan-500/10';
    return 'text-amber-400 border-amber-500/40 bg-amber-500/10';
  };

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex flex-wrap items-center gap-3">
            <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              4-Pillar Composite Audit
            </span>
            <h3 className="text-xl font-extrabold text-white">GitHub Health Score</h3>
            <span className="text-xs font-semibold bg-slate-950 border border-slate-700 px-3 py-1 rounded-full text-emerald-300">
              🏆 {healthReport.healthTier}
            </span>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Holistic evaluation of profile presentation, documentation standards, organization, and activity
          </p>
        </div>

        <div className="flex items-center gap-3 shrink-0">
          <div className={`px-4 py-1.5 rounded-xl border font-black text-base ${getScoreBadge(healthReport.overallHealthScore)}`}>
            Health Score: {healthReport.overallHealthScore}/100
          </div>
          <button
            onClick={onRefresh}
            disabled={refreshing}
            className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-emerald-400 font-semibold cursor-pointer"
          >
            {refreshing ? 'Recalculating...' : '🔄 Refresh Score'}
          </button>
        </div>
      </div>

      {/* 4 Pillars Progress Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {pillars.map((p) => (
          <div key={p.label} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold text-slate-300">{p.label}</span>
              <span className="text-sm font-black text-white">{p.score}/100</span>
            </div>
            <div className="w-full h-2 bg-slate-900 rounded-full overflow-hidden">
              <div
                style={{ width: `${p.score}%` }}
                className={`h-full ${p.color} transition-all duration-500`}
              />
            </div>
          </div>
        ))}
      </div>

      {/* Separation Disclaimer */}
      <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 text-xs text-slate-400 flex items-start gap-3">
        <span className="text-base">⚖️</span>
        <p>{healthReport.separationDisclaimer}</p>
      </div>
    </section>
  );
}
