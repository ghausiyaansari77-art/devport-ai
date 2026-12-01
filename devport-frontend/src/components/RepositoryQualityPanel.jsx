import React from 'react';

export default function RepositoryQualityPanel({ report, onRefresh, onClose, refreshing }) {
  if (!report) return null;

  const getBadgeStyle = (rating) => {
    const r = (rating || '').toLowerCase();
    if (r.includes('good')) return 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30';
    if (r.includes('average')) return 'bg-amber-500/15 text-amber-400 border-amber-500/30';
    return 'bg-rose-500/15 text-rose-400 border-rose-500/30';
  };

  const getScoreBadge = (score) => {
    if (score >= 75) return 'text-emerald-400 border-emerald-500/40 bg-emerald-500/10';
    if (score >= 50) return 'text-amber-400 border-amber-500/40 bg-amber-500/10';
    return 'text-rose-400 border-rose-500/40 bg-rose-500/10';
  };

  const criteriaList = [
    { label: 'Code Structure', value: report.codeStructureRating, icon: '🏗️' },
    { label: 'Documentation', value: report.documentationRating, icon: '📘' },
    { label: 'Maintainability', value: report.maintainabilityRating, icon: '🧩' },
    { label: 'Testing', value: report.testingRating, icon: '🧪' },
    { label: 'Dependencies', value: report.dependenciesRating, icon: '📦' },
    { label: 'Error Handling', value: report.errorHandlingRating, icon: '🧯' },
    { label: 'Security', value: report.securityRating, icon: '🔒' },
    { label: 'Configuration', value: report.configurationRating, icon: '⚙️' },
  ];

  return (
    <section
      id="repo-quality-report"
      className="bg-slate-900 border-2 border-indigo-500/40 rounded-3xl p-7 shadow-2xl space-y-6"
    >
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-indigo-500/20 text-indigo-400 border border-indigo-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Engineering Rigor Audit
            </span>
            <h3 className="text-2xl font-extrabold text-white">
              Repository Quality Report: <span className="text-indigo-400">{report.repoName}</span>
            </h3>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            8-Dimension static architecture, reliability & configuration assessment
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className={`px-4 py-1.5 rounded-xl border font-extrabold text-sm ${getScoreBadge(report.overallQualityScore)}`}>
            Overall Quality: {report.overallQualityScore}/100
          </div>
          <button
            onClick={onRefresh}
            disabled={refreshing}
            className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-indigo-400 font-semibold cursor-pointer"
          >
            {refreshing ? 'Re-Evaluating...' : '🔄 Re-Audit Quality'}
          </button>
          <button
            onClick={onClose}
            className="text-xs bg-slate-950 hover:bg-rose-950/40 border border-slate-800 px-3 py-2 rounded-xl text-slate-400 hover:text-rose-400 cursor-pointer"
          >
            Close ✕
          </button>
        </div>
      </div>

      {/* 8-Criteria Scorecard Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3.5">
        {criteriaList.map((item) => (
          <div
            key={item.label}
            className="bg-slate-950 border border-slate-800 rounded-2xl p-4 flex flex-col justify-between gap-2"
          >
            <div className="flex items-center gap-2 text-xs font-semibold text-slate-400">
              <span>{item.icon}</span>
              <span>{item.label}</span>
            </div>
            <div>
              <span className={`inline-block text-xs font-extrabold px-2.5 py-1 rounded-lg border ${getBadgeStyle(item.value)}`}>
                {item.value}
              </span>
            </div>
          </div>
        ))}
      </div>

      {/* Quality Observations & Remediation Steps */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div className="bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-indigo-400">
            🔍 Static Quality Observations
          </h4>
          <ul className="space-y-2 text-xs text-slate-300">
            {report.qualityObservations?.map((obs, idx) => (
              <li key={idx} className="flex items-start gap-2.5">
                <span className="text-indigo-400 font-bold">•</span>
                <span>{obs}</span>
              </li>
            ))}
          </ul>
        </div>

        <div className="bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-amber-400">
            🛠️ Engineering Remediation Steps
          </h4>
          <ul className="space-y-2 text-xs text-slate-300">
            {report.remediationSteps?.map((step, idx) => (
              <li key={idx} className="flex items-start gap-2.5">
                <span className="text-amber-400 font-bold">➔</span>
                <span>{step}</span>
              </li>
            ))}
          </ul>
        </div>
      </div>

      {/* Security Disclaimer */}
      <div className="bg-amber-950/20 border border-amber-500/30 rounded-2xl p-4 text-xs text-amber-300/90 flex items-start gap-3">
        <span className="text-base">🛡️</span>
        <p>{report.securityDisclaimer}</p>
      </div>
    </section>
  );
}
