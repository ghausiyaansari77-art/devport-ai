import React, { useState } from 'react';

export default function ReadmeAnalyzerPanel({ report, onRefresh, onClose, refreshing }) {
  const [copied, setCopied] = useState(false);

  if (!report) return null;

  const handleCopyDraft = () => {
    if (!report.generatedImprovedDraft) return;
    navigator.clipboard.writeText(report.generatedImprovedDraft);
    setCopied(true);
    setTimeout(() => setCopied(false), 2500);
  };

  const getScoreBadge = (score) => {
    if (score >= 75) return 'text-emerald-400 border-emerald-500/40 bg-emerald-500/10';
    if (score >= 50) return 'text-amber-400 border-amber-500/40 bg-amber-500/10';
    return 'text-rose-400 border-rose-500/40 bg-rose-500/10';
  };

  const checklist = [
    { label: 'Project Description', ok: report.hasProjectDescription },
    { label: 'Installation Guide', ok: report.hasInstallationGuide },
    { label: 'Technology Stack', ok: report.hasTechStack },
    { label: 'Screenshots / Demo', ok: report.hasScreenshots },
    { label: 'Key Features List', ok: report.hasFeaturesList },
    { label: 'Usage Instructions', ok: report.hasUsageInstructions },
    { label: 'API Documentation', ok: report.hasApiDocumentation },
    { label: 'Contribution Guide', ok: report.hasContributionGuidelines },
  ];

  return (
    <section
      id="readme-audit-report"
      className="bg-slate-900 border-2 border-teal-500/40 rounded-3xl p-7 shadow-2xl space-y-6"
    >
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-teal-500/20 text-teal-400 border border-teal-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Documentation Audit & Generator
            </span>
            <h3 className="text-2xl font-extrabold text-white">
              README Analyzer: <span className="text-teal-400">{report.repoName}</span>
            </h3>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            {report.readmeExists
              ? 'README.md found — evaluated against 8 recruiter & open-source documentation standards'
              : 'No README.md found in repository — generated a complete starter draft from source tree'}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className={`px-4 py-1.5 rounded-xl border font-extrabold text-sm ${getScoreBadge(report.readmeQualityScore)}`}>
            README Quality: {report.readmeQualityScore}/100
          </div>
          <button
            onClick={onRefresh}
            disabled={refreshing}
            className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-teal-400 font-semibold cursor-pointer"
          >
            {refreshing ? 'Re-Checking...' : '🔄 Re-Check README'}
          </button>
          <button
            onClick={onClose}
            className="text-xs bg-slate-950 hover:bg-rose-950/40 border border-slate-800 px-3 py-2 rounded-xl text-slate-400 hover:text-rose-400 cursor-pointer"
          >
            Close ✕
          </button>
        </div>
      </div>

      {/* 8-Section Checklist Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
        {checklist.map((item) => (
          <div
            key={item.label}
            className={`px-3.5 py-2.5 rounded-xl border text-xs font-semibold flex items-center gap-2 ${
              item.ok
                ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300'
                : 'bg-rose-500/10 border-rose-500/30 text-rose-300'
            }`}
          >
            <span>{item.ok ? '✅' : '❌'}</span>
            <span>{item.label}</span>
          </div>
        ))}
      </div>

      {/* Missing Sections & Suggestions */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div className="bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-rose-400">
            ⚠️ Missing Documentation Sections ({report.missingSections?.length || 0})
          </h4>
          {report.missingSections && report.missingSections.length > 0 ? (
            <ul className="space-y-2 text-xs text-slate-300">
              {report.missingSections.map((m, idx) => (
                <li key={idx} className="flex items-center gap-2">
                  <span className="text-rose-400 font-bold">✖</span>
                  <span>{m}</span>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-xs text-emerald-400">All 8 essential README sections are present!</p>
          )}
        </div>

        <div className="bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-amber-400">
            💡 Documentation Improvement Suggestions
          </h4>
          <ul className="space-y-2 text-xs text-slate-300">
            {report.improvementSuggestions?.map((s, idx) => (
              <li key={idx} className="flex items-start gap-2.5">
                <span className="text-amber-400 font-bold">➔</span>
                <span>{s}</span>
              </li>
            ))}
          </ul>
        </div>
      </div>

      {/* AI-Generated Improved README.md Markdown Draft */}
      <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h4 className="text-xs font-bold uppercase tracking-wider text-teal-400">
            ✨ AI-Generated Improved README.md Draft (Ready to Review)
          </h4>
          <button
            onClick={handleCopyDraft}
            className="bg-teal-500 hover:bg-teal-400 text-slate-950 font-bold text-xs px-3.5 py-1.5 rounded-xl transition-all cursor-pointer"
          >
            {copied ? '✅ Copied Markdown!' : '📋 Copy README.md Draft'}
          </button>
        </div>

        <pre className="bg-slate-900 border border-slate-800 rounded-xl p-4 text-xs text-slate-300 font-mono overflow-x-auto max-h-72 whitespace-pre-wrap leading-relaxed">
          {report.generatedImprovedDraft}
        </pre>
      </div>

      {/* Human-in-the-Loop Safety Notice */}
      <div className="bg-teal-950/20 border border-teal-500/30 rounded-2xl p-4 text-xs text-teal-300/90 flex items-start gap-3">
        <span className="text-base">🔐</span>
        <p>{report.safetyNotice}</p>
      </div>
    </section>
  );
}
