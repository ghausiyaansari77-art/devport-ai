import React from 'react';

export default function CodingActivityPanel({ activity, onRefresh, refreshing }) {
  if (!activity) return null;

  const maxWeeklyCommits = Math.max(
    ...(activity.weeklyActivity?.map((d) => d.commitCount) || [1]),
    1
  );

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-sky-500/20 text-sky-400 border border-sky-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Activity & Consistency
            </span>
            <h3 className="text-xl font-extrabold text-white">Coding Activity Analyzer</h3>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            {activity.commitFrequencySummary} • {activity.repoUpdateFrequency}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="bg-slate-950 border border-sky-500/30 px-3.5 py-1.5 rounded-xl text-xs">
            <span className="text-slate-400">Most Active Repo: </span>
            <strong className="text-sky-400 font-mono">{activity.mostActiveRepository}</strong>
          </div>
          <button
            onClick={onRefresh}
            disabled={refreshing}
            className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-sky-400 font-semibold cursor-pointer"
          >
            {refreshing ? 'Refreshing...' : '🔄 Refresh Activity'}
          </button>
        </div>
      </div>

      {/* 4 Core Activity Metrics Grid */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
          <div className="text-[11px] text-slate-400 uppercase tracking-wider">Total Public Repos</div>
          <div className="text-2xl font-black text-slate-100 mt-1">{activity.totalPublicRepositories}</div>
        </div>
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
          <div className="text-[11px] text-slate-400 uppercase tracking-wider">Active Repos (90d)</div>
          <div className="text-2xl font-black text-emerald-400 mt-1">{activity.activeRepositoriesCount}</div>
        </div>
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
          <div className="text-[11px] text-slate-400 uppercase tracking-wider">Recent Commits</div>
          <div className="text-2xl font-black text-sky-400 mt-1">{activity.recentCommitsCount}</div>
        </div>
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
          <div className="text-[11px] text-slate-400 uppercase tracking-wider">Last Activity</div>
          <div className="text-xl font-extrabold text-amber-400 mt-1.5">{activity.lastActivityRelative}</div>
        </div>
      </div>

      {/* Weekly Activity Graph & Monthly Contribution Trends */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Left: Weekly Activity Bar Graph */}
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 flex flex-col justify-between space-y-4">
          <div className="flex items-center justify-between">
            <h4 className="text-xs font-bold uppercase tracking-wider text-sky-400">
              📊 Weekly Commit Activity (Mon – Sun)
            </h4>
            <span className="text-[11px] text-slate-500 font-mono">Recent Public Window</span>
          </div>

          <div className="grid grid-cols-7 gap-3 items-end h-36 pt-4 px-2">
            {activity.weeklyActivity?.map((day) => {
              const heightPct = Math.max(Math.round((day.commitCount / maxWeeklyCommits) * 100), 8);
              return (
                <div key={day.dayLabel} className="flex flex-col items-center gap-2 h-full justify-end">
                  <span className="text-[10px] font-mono text-slate-400">{day.commitCount}</span>
                  <div className="w-full bg-slate-900 rounded-t-lg h-24 flex items-end overflow-hidden border border-slate-800/80">
                    <div
                      style={{ height: `${heightPct}%` }}
                      className="w-full bg-gradient-to-t from-sky-600 to-cyan-400 rounded-t-md transition-all duration-500"
                    />
                  </div>
                  <span className="text-[11px] font-bold text-slate-400">{day.dayLabel}</span>
                </div>
              );
            })}
          </div>
        </div>

        {/* Right: Monthly Contribution Trends */}
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-emerald-400">
            📈 Monthly Contribution Trends
          </h4>

          {activity.monthlyTrends && activity.monthlyTrends.length > 0 ? (
            <div className="space-y-2.5 max-h-40 overflow-y-auto pr-1">
              {activity.monthlyTrends.map((m, idx) => (
                <div
                  key={idx}
                  className="flex items-center justify-between bg-slate-900/80 border border-slate-800 px-3.5 py-2.5 rounded-xl text-xs"
                >
                  <span className="font-mono font-bold text-emerald-400 bg-emerald-500/10 border border-emerald-500/20 px-2.5 py-0.5 rounded">
                    {m.monthLabel}
                  </span>
                  <div className="flex items-center gap-4 text-[11px]">
                    <span className="text-slate-300">
                      <strong className="text-sky-400">{m.commitCount}</strong> commits
                    </span>
                    <span className="text-slate-500">
                      {m.eventsCount} public events
                    </span>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-xs text-slate-500 italic py-6 text-center">
              No recent public push events recorded in the last 90 days.
            </p>
          )}
        </div>
      </div>

      {/* Scope Transparency Disclaimer */}
      <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 text-xs text-slate-400 flex items-start gap-3">
        <span className="text-base">🕒</span>
        <p>{activity.scopeDisclaimer}</p>
      </div>
    </section>
  );
}
