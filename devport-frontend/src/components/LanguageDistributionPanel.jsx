import React, { useState } from 'react';

const BAR_COLORS = [
  'bg-emerald-500',
  'bg-cyan-500',
  'bg-amber-500',
  'bg-purple-500',
  'bg-rose-500',
  'bg-sky-500',
  'bg-indigo-500',
];

export default function LanguageDistributionPanel({ analytics, onRefresh, refreshing }) {
  const [selectedLang, setSelectedLang] = useState(null);

  if (!analytics || !analytics.languageStats || analytics.languageStats.length === 0) {
    return null;
  }

  const activeLangObj =
    analytics.languageStats.find((item) => item.languageName === selectedLang) ||
    analytics.languageStats[0];

  const projectList = activeLangObj?.projectNamesCsv
    ? activeLangObj.projectNamesCsv.split(',').map((p) => p.trim()).filter(Boolean)
    : [];

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Feature 5 • Code Volume Analytics
            </span>
            <h3 className="text-xl font-extrabold text-white">Programming Language Distribution</h3>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Byte-level code distribution across {analytics.totalRepositoriesScanned} primary repositories
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="bg-slate-950 border border-emerald-500/30 px-3.5 py-1.5 rounded-xl text-xs">
            <span className="text-slate-400">Most Used: </span>
            <strong className="text-emerald-400">
              {analytics.mostUsedLanguage} ({analytics.mostUsedPercentage}%)
            </strong>
          </div>
          <button
            onClick={onRefresh}
            disabled={refreshing}
            className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-amber-400 font-semibold cursor-pointer"
          >
            {refreshing ? 'Refreshing...' : '🔄 Refresh Stats'}
          </button>
        </div>
      </div>

      {/* Multi-Color Percentage Progress Bar */}
      <div className="space-y-3">
        <div className="w-full h-4 bg-slate-950 rounded-full overflow-hidden flex border border-slate-800">
          {analytics.languageStats.map((stat, idx) => (
            <div
              key={stat.languageName}
              style={{ width: `${Math.max(stat.percentage, 1)}%` }}
              onClick={() => setSelectedLang(stat.languageName)}
              title={`${stat.languageName}: ${stat.percentage}% (${stat.repositoryCount} repos)`}
              className={`${BAR_COLORS[idx % BAR_COLORS.length]} h-full cursor-pointer hover:opacity-80 transition-all`}
            />
          ))}
        </div>

        {/* Clickable Language Breakdown Pills */}
        <div className="flex flex-wrap gap-2.5 pt-1">
          {analytics.languageStats.map((stat, idx) => {
            const isSelected = activeLangObj?.languageName === stat.languageName;
            return (
              <button
                key={stat.languageName}
                onClick={() => setSelectedLang(stat.languageName)}
                className={`flex items-center gap-2 px-3 py-1.5 rounded-xl text-xs font-mono border transition-all cursor-pointer ${
                  isSelected
                    ? 'bg-slate-800 border-amber-400 text-white shadow-md'
                    : 'bg-slate-950 border-slate-800 text-slate-300 hover:border-slate-700'
                }`}
              >
                <span className={`w-2.5 h-2.5 rounded-full ${BAR_COLORS[idx % BAR_COLORS.length]}`} />
                <span className="font-bold">{stat.languageName}</span>
                <span className="text-amber-400">{stat.percentage}%</span>
                <span className="text-slate-500 text-[10px]">({stat.repositoryCount} repos)</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Two-Column Grid: Selected Language Project List + Yearly Evolution Timeline */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 pt-2">
        {/* Left: Language-Wise Project List */}
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h4 className="text-xs font-bold uppercase tracking-wider text-amber-400">
              📂 Projects Using {activeLangObj?.languageName} ({activeLangObj?.repositoryCount})
            </h4>
            <span className="text-[11px] font-mono text-slate-500">
              {(activeLangObj?.totalBytes / 1024).toFixed(1)} KB code
            </span>
          </div>

          {projectList.length > 0 ? (
            <div className="flex flex-wrap gap-2 pt-1">
              {projectList.map((proj, i) => (
                <span
                  key={i}
                  className="text-xs bg-slate-900 border border-slate-700/80 text-slate-200 px-3 py-1.5 rounded-xl font-medium"
                >
                  📦 {proj}
                </span>
              ))}
            </div>
          ) : (
            <p className="text-xs text-slate-500 italic">No repositories recorded for this language.</p>
          )}
        </div>

        {/* Right: Language Distribution Over Time */}
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-cyan-400">
            📅 Language Distribution Over Time
          </h4>

          {analytics.timeline && analytics.timeline.length > 0 ? (
            <div className="space-y-2.5 max-h-44 overflow-y-auto pr-1">
              {analytics.timeline.map((pt, i) => (
                <div
                  key={i}
                  className="flex items-center justify-between bg-slate-900/80 border border-slate-800 px-3.5 py-2.5 rounded-xl text-xs"
                >
                  <div className="flex items-center gap-3">
                    <span className="font-mono font-black text-cyan-400 bg-cyan-500/10 border border-cyan-500/20 px-2 py-0.5 rounded">
                      {pt.year}
                    </span>
                    <span className="text-slate-300">{pt.breakdownSummary}</span>
                  </div>
                  <span className="text-[11px] text-slate-500 shrink-0">
                    {pt.repositoriesCreated} {pt.repositoriesCreated === 1 ? 'repo' : 'repos'}
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-xs text-slate-500 italic">No timeline history available.</p>
          )}
        </div>
      </div>

      {/* Important Distinction Disclaimer */}
      <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 text-xs text-slate-400 flex items-start gap-3">
        <span className="text-base">📊</span>
        <p>{analytics.codeVolumeDisclaimer}</p>
      </div>
    </section>
  );
}
