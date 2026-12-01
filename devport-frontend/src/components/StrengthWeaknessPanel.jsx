import React from 'react';

export default function StrengthWeaknessPanel({ report, onRefresh, refreshing }) {
  if (!report) return null;

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex flex-wrap items-center gap-3">
            <span className="bg-purple-500/20 text-purple-400 border border-purple-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Holistic Portfolio Mentor
            </span>
            <h3 className="text-xl font-extrabold text-white">
              Developer Strength & Weakness Report
            </h3>
            <span className="bg-slate-950 border border-purple-500/40 text-purple-300 text-xs font-bold px-3 py-1 rounded-full">
              🎯 {report.primaryDeveloperArchetype}
            </span>
          </div>
          <p className="text-xs text-slate-300 mt-2 max-w-3xl leading-relaxed">
            {report.executiveSummary}
          </p>
        </div>

        <button
          onClick={onRefresh}
          disabled={refreshing}
          className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-purple-400 font-semibold cursor-pointer shrink-0"
        >
          {refreshing ? 'Re-Evaluating...' : '🔄 Refresh Insights'}
        </button>
      </div>

      {/* Two-Column Strengths vs Improvement Areas */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Core Strengths */}
        <div className="bg-slate-950 border border-emerald-500/25 rounded-2xl p-5 space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-emerald-400">
            💪 Verified Portfolio Strengths
          </h4>
          <ul className="space-y-2.5 text-xs text-slate-200">
            {report.strengths?.map((item, idx) => (
              <li key={idx} className="bg-slate-900/80 border border-slate-800 px-3.5 py-2.5 rounded-xl flex items-start gap-2.5">
                <span className="text-emerald-400 font-bold">✔</span>
                <span>{item}</span>
              </li>
            ))}
          </ul>
        </div>

        {/* Improvement Areas (Weaknesses) */}
        <div className="bg-slate-950 border border-amber-500/25 rounded-2xl p-5 space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-amber-400">
            🎯 Key Improvement Areas
          </h4>
          <ul className="space-y-2.5 text-xs text-slate-200">
            {report.improvementAreas?.map((item, idx) => (
              <li key={idx} className="bg-slate-900/80 border border-slate-800 px-3.5 py-2.5 rounded-xl flex items-start gap-2.5">
                <span className="text-amber-400 font-bold">▲</span>
                <span>{item}</span>
              </li>
            ))}
          </ul>
        </div>
      </div>

      {/* Personalized Action Plan Roadmap */}
      <div className="bg-slate-950 border border-purple-500/25 rounded-2xl p-5 space-y-3">
        <h4 className="text-xs font-bold uppercase tracking-wider text-purple-400">
          🗺️ Personalized Engineering Growth Roadmap
        </h4>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          {report.personalizedActionPlan?.map((step, idx) => (
            <div key={idx} className="bg-slate-900 border border-slate-800 p-3.5 rounded-xl text-xs text-slate-300 flex items-start gap-2.5">
              <span className="bg-purple-500/20 text-purple-300 font-black px-2 py-0.5 rounded text-[11px]">
                {idx + 1}
              </span>
              <span>{step}</span>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
