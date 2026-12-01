import React, { useState, useEffect } from 'react';

const SAAS_PLANS = [
  { id: 'FREE_STARTER', name: 'Free Starter', price: '$0/mo', desc: 'GitHub Intelligence + Public Portfolio + Basic AI' },
  { id: 'PRO_ENGINEER', name: 'Pro Engineer', price: '$19/mo', desc: 'Unlimited AI Audits + ATS PDF Export + Custom Domain' },
  { id: 'TEAM_RECRUITER', name: 'Team Recruiter', price: '$79/mo', desc: 'B2B Candidate Search + ATS Pipeline + API Access' },
];

export default function EnterpriseGovernanceStudio({ username }) {
  const [govData, setGovData] = useState(null);
  const [syncFreq, setSyncFreq] = useState('EVERY_6_HOURS');
  const [autoSync, setAutoSync] = useState(true);
  const [reportCategory, setReportCategory] = useState('FULL_PROFILE_AUDIT');
  const [reportSummary, setReportSummary] = useState('');
  const [statusBanner, setStatusBanner] = useState('');

  const loadGovernance = async () => {
    if (!username) return;
    try {
      const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}`);
      if (res.ok) {
        const data = await res.json();
        setGovData(data);
        setSyncFreq(data.planAndUsage?.syncFrequency || 'EVERY_6_HOURS');
        setAutoSync(data.planAndUsage?.autoSyncEnabled !== false);
      }
    } catch (e) {
      console.error('Governance load error:', e);
    }
  };

  useEffect(() => {
    loadGovernance();
  }, [username]);

  // Feature 41: Trigger or Save GitHub Sync Scheduler
  const handleSyncAction = async (runNow) => {
    setStatusBanner('');
    const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}/sync-scheduler`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ autoSyncEnabled: autoSync, syncFrequency: syncFreq, runNow }),
    });
    if (res.ok) {
      setGovData(await res.json());
      setStatusBanner(runNow ? '🔄 GitHub profile & repository metrics synced now!' : '⏱️ Sync schedule updated!');
    }
  };

  // Feature 42: Archive AI Report Snapshot
  const handleArchiveReport = async (e) => {
    e.preventDefault();
    if (!reportSummary.trim()) return;
    const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}/ai-history`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ category: reportCategory, summary: reportSummary, score: 88 }),
    });
    if (res.ok) {
      setGovData(await res.json());
      setReportSummary('');
      setStatusBanner('🗂️ AI Analysis snapshot archived to history!');
    }
  };

  // Feature 43: Mark All Notifications Read
  const handleMarkNotificationsRead = async () => {
    const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}/notifications/read-all`, {
      method: 'POST',
    });
    if (res.ok) setGovData(await res.json());
  };

  // Feature 44: Admin Toggle User Active State
  const handleToggleUser = async (userId) => {
    const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}/admin/users/${userId}/toggle`, {
      method: 'POST',
    });
    if (res.ok) setGovData(await res.json());
  };

  // Feature 45: Upgrade / Switch SaaS Plan
  const handleSwitchPlan = async (planTier) => {
    const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}/subscription`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ planTier }),
    });
    if (res.ok) {
      setGovData(await res.json());
      setStatusBanner(`💳 Subscription switched to ${planTier}!`);
    }
  };

  // Feature 47A: Export Full GDPR JSON Archive
  const handleExportJsonBundle = async () => {
    const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}/data-export`);
    if (res.ok) {
      const jsonObj = await res.json();
      const blob = new Blob([JSON.stringify(jsonObj, null, 2)], { type: 'application/json' });
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `${username}_DevPort_GDPR_Export.json`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
      loadGovernance();
      setStatusBanner('📦 Full GDPR JSON personal data archive downloaded!');
    }
  };

  // Feature 47B: Purge Workspace Personal Records
  const handlePurgeWorkspaceData = async () => {
    if (!window.confirm('Erase personal portfolio, resume & AI history records for this username?')) return;
    const res = await fetch(`http://localhost:8086/api/v1/enterprise/governance/${username}/data-purge`, {
      method: 'DELETE',
    });
    if (res.ok) {
      setGovData(await res.json());
      setStatusBanner('🗑️ Personal workspace records erased per GDPR Right-to-Erasure.');
    }
  };
  if (!govData) {
    return (
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-8 text-center text-slate-400 text-sm">
        Loading Commercial SaaS & Enterprise Governance Console...
      </div>
    );
  }

  const plan = govData.planAndUsage || {};
  const history = govData.aiAnalysisHistory || [];
  const notifications = govData.notifications || [];
  const admin = govData.adminOverview || {};
  const auditLogs = govData.auditLogs || [];

  return (
    <div className="space-y-8">
      {/* Top Banner */}
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Features 41–48 • Commercial SaaS Operations
            </span>
            <h2 className="text-2xl font-extrabold text-white">Enterprise Governance & Billing Console</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Automated GitHub sync scheduling, AI report history, notification center, admin operations, subscription billing, AI cost telemetry & GDPR compliance
          </p>
        </div>

        {/* Feature 47: GDPR Export & Deletion Buttons */}
        <div className="flex flex-wrap items-center gap-2.5 text-xs">
          <button
            type="button"
            onClick={handleExportJsonBundle}
            className="bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-extrabold px-4 py-2.5 rounded-xl cursor-pointer"
          >
            📦 Export My Data (JSON)
          </button>
          <button
            type="button"
            onClick={handlePurgeWorkspaceData}
            className="bg-rose-500/15 hover:bg-rose-500 hover:text-white border border-rose-500/40 text-rose-300 font-extrabold px-4 py-2.5 rounded-xl cursor-pointer"
          >
            🗑️ Erase Workspace Data
          </button>
        </div>
      </div>

      {statusBanner && (
        <div className="bg-slate-900 border border-emerald-500/40 text-emerald-300 text-xs px-5 py-3 rounded-2xl">
          {statusBanner}
        </div>
      )}

      {/* FEATURES 41 & 46: GitHub Sync Scheduler + AI Usage & Cost Telemetry */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 text-xs">
        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-extrabold text-white">⏱️ GitHub Sync Scheduler (Feature 41)</h3>
            <span className="text-[10px] font-mono bg-emerald-500/15 text-emerald-400 border border-emerald-500/30 px-2.5 py-1 rounded">
              {autoSync ? 'ACTIVE' : 'PAUSED'}
            </span>
          </div>
          <div className="grid grid-cols-2 gap-3 bg-slate-950 border border-slate-800 p-4 rounded-2xl">
            <div>
              <div className="text-[10px] text-slate-400 uppercase">Last Synced</div>
              <div className="font-mono text-white font-bold mt-1">{plan.lastSyncedAt}</div>
            </div>
            <div>
              <div className="text-[10px] text-slate-400 uppercase">Next Scheduled Run</div>
              <div className="font-mono text-cyan-400 font-bold mt-1">{plan.nextScheduledSync}</div>
            </div>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <select
              value={syncFreq}
              onChange={(e) => setSyncFreq(e.target.value)}
              className="bg-slate-950 border border-slate-700 rounded-xl px-3 py-2 text-white outline-none"
            >
              <option value="EVERY_6_HOURS">Every 6 Hours</option>
              <option value="DAILY">Once Daily</option>
              <option value="WEEKLY">Weekly Digest</option>
            </select>
            <label className="flex items-center gap-2 text-slate-300 cursor-pointer">
              <input type="checkbox" checked={autoSync} onChange={(e) => setAutoSync(e.target.checked)} className="accent-emerald-500" />
              Auto-Refresh
            </label>
            <button
              type="button"
              onClick={() => handleSyncAction(false)}
              className="bg-slate-800 hover:bg-slate-700 text-white font-bold px-3.5 py-2 rounded-xl cursor-pointer"
            >
              Save Schedule
            </button>
            <button
              type="button"
              onClick={() => handleSyncAction(true)}
              className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold px-4 py-2 rounded-xl cursor-pointer"
            >
              🔄 Sync Now
            </button>
          </div>
        </section>

        {/* Feature 46: AI API Usage & Cost Telemetry */}
        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-extrabold text-white">📊 Usage & AI Cost Tracking (Feature 46)</h3>
            <span className="text-[10px] font-mono bg-indigo-500/15 text-indigo-400 border border-indigo-500/30 px-2.5 py-1 rounded">
              GEMINI-2.5-FLASH METERING
            </span>
          </div>
          <div className="grid grid-cols-3 gap-3 text-center">
            <div className="bg-slate-950 border border-slate-800 p-4 rounded-2xl">
              <div className="text-xl font-black text-white">{plan.aiRequestsCount}</div>
              <div className="text-[10px] text-slate-400 uppercase mt-1">AI Invocations</div>
            </div>
            <div className="bg-slate-950 border border-slate-800 p-4 rounded-2xl">
              <div className="text-xl font-black text-cyan-400">{plan.estimatedTokensUsed}</div>
              <div className="text-[10px] text-slate-400 uppercase mt-1">Tokens Metered</div>
            </div>
            <div className="bg-slate-950 border border-slate-800 p-4 rounded-2xl">
              <div className="text-xl font-black text-emerald-400">${plan.estimatedAiCostUsd}</div>
              <div className="text-[10px] text-slate-400 uppercase mt-1">Est. Compute Cost</div>
            </div>
          </div>
        </section>
      </div>

      {/* FEATURE 45: SaaS Subscription & Billing Management */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-4 text-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h3 className="text-base font-extrabold text-white">💳 Subscription Management & SaaS Plans (Feature 45)</h3>
          <span className="text-slate-400">
            Current Plan: <strong className="text-amber-400">{plan.planTier}</strong> • Renewal: {plan.renewalDate}
          </span>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {SAAS_PLANS.map((tier) => {
            const isCurrent = plan.planTier === tier.id;
            return (
              <div
                key={tier.id}
                className={`p-5 rounded-2xl border flex flex-col justify-between gap-4 ${
                  isCurrent ? 'bg-slate-950 border-amber-500' : 'bg-slate-950/60 border-slate-800'
                }`}
              >
                <div>
                  <div className="flex items-center justify-between">
                    <span className="font-extrabold text-sm text-white">{tier.name}</span>
                    <span className="font-black text-amber-400 text-sm">{tier.price}</span>
                  </div>
                  <p className="text-slate-400 mt-2">{tier.desc}</p>
                </div>
                <button
                  type="button"
                  disabled={isCurrent}
                  onClick={() => handleSwitchPlan(tier.id)}
                  className={`w-full py-2 rounded-xl font-extrabold cursor-pointer ${
                    isCurrent
                      ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                      : 'bg-indigo-500 hover:bg-indigo-400 text-white'
                  }`}
                >
                  {isCurrent ? '✓ Active Plan' : `Switch to ${tier.name}`}
                </button>
              </div>
            );
          })}
        </div>
      </section>

      {/* FEATURES 42 & 43: AI Analysis History + Notification Center */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 text-xs">
        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-4">
          <h3 className="text-base font-extrabold text-white">🗂️ AI Analysis History (Feature 42)</h3>
          <form onSubmit={handleArchiveReport} className="flex gap-2">
            <input
              type="text"
              value={reportSummary}
              onChange={(e) => setReportSummary(e.target.value)}
              placeholder="Save a new AI milestone note..."
              className="flex-grow bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none"
            />
            <button type="submit" className="bg-purple-500 hover:bg-purple-400 text-white font-bold px-4 py-2 rounded-xl cursor-pointer">
              + Archive
            </button>
          </form>
          <div className="space-y-2 max-h-56 overflow-y-auto">
            {history.map((item) => (
              <div key={item.id} className="bg-slate-950 border border-slate-800 p-3 rounded-xl flex justify-between gap-3">
                <div>
                  <div className="font-bold text-purple-300">{item.reportCategory}</div>
                  <div className="text-slate-300 mt-0.5">{item.summaryPayload}</div>
                  <div className="text-[10px] text-slate-500 mt-1">{item.generatedAt}</div>
                </div>
                <span className="font-mono font-black text-emerald-400 shrink-0">{item.scoreMetric}/100</span>
              </div>
            ))}
          </div>
        </section>

        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-extrabold text-white">
              🔔 Notification Center ({govData.unreadNotificationsCount || 0} Unread)
            </h3>
            <button
              type="button"
              onClick={handleMarkNotificationsRead}
              className="text-[11px] text-cyan-400 hover:underline font-bold cursor-pointer"
            >
              Mark All Read
            </button>
          </div>
          <div className="space-y-2 max-h-64 overflow-y-auto">
            {notifications.map((n) => (
              <div
                key={n.id}
                className={`p-3 rounded-xl border ${
                  n.readFlag ? 'bg-slate-950/60 border-slate-800/70' : 'bg-slate-950 border-cyan-500/40'
                }`}
              >
                <div className="flex justify-between">
                  <span className="font-bold text-white">{n.title}</span>
                  <span className="text-[10px] text-slate-500">{n.createdAt}</span>
                </div>
                <p className="text-slate-400 mt-0.5">{n.message}</p>
              </div>
            ))}
          </div>
        </section>
      </div>

      {/* FEATURES 44 & 48: Admin Operations Dashboard + Compliance Audit Logs */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 text-xs">
        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-4">
          <h3 className="text-base font-extrabold text-white">🛡️ Admin Platform Operations (Feature 44)</h3>
          <div className="grid grid-cols-3 gap-3 text-center">
            <div className="bg-slate-950 border border-slate-800 p-3 rounded-xl">
              <div className="text-lg font-black text-white">{admin.totalRegisteredUsers || 0}</div>
              <div className="text-[10px] text-slate-400 uppercase">Users</div>
            </div>
            <div className="bg-slate-950 border border-slate-800 p-3 rounded-xl">
              <div className="text-lg font-black text-cyan-400">{admin.totalAnalyzedProfiles || 0}</div>
              <div className="text-[10px] text-slate-400 uppercase">Profiles</div>
            </div>
            <div className="bg-slate-950 border border-slate-800 p-3 rounded-xl">
              <div className="text-lg font-black text-emerald-400">{admin.totalGeneratedPortfolios || 0}</div>
              <div className="text-[10px] text-slate-400 uppercase">Portfolios</div>
            </div>
          </div>
          <div className="space-y-2 max-h-44 overflow-y-auto">
            {(admin.usersList || []).map((u) => (
              <div key={u.id} className="bg-slate-950 border border-slate-800 px-3 py-2 rounded-xl flex items-center justify-between">
                <div>
                  <span className="font-bold text-white">{u.email}</span>{' '}
                  <span className="text-[10px] font-mono text-amber-400">[{u.role}]</span>
                </div>
                <button
                  type="button"
                  onClick={() => handleToggleUser(u.id)}
                  className={`px-2.5 py-1 rounded text-[10px] font-bold cursor-pointer ${
                    u.accountActive ? 'bg-emerald-500/20 text-emerald-300' : 'bg-rose-500/20 text-rose-300'
                  }`}
                >
                  {u.accountActive ? 'Active' : 'Suspended'}
                </button>
              </div>
            ))}
          </div>
        </section>

        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-4">
          <h3 className="text-base font-extrabold text-white">📜 Compliance Audit Logs (Feature 48)</h3>
          <div className="space-y-2 max-h-60 overflow-y-auto font-mono text-[11px]">
            {auditLogs.map((log) => (
              <div key={log.id} className="bg-slate-950 border border-slate-800 p-2.5 rounded-xl">
                <div className="flex justify-between text-cyan-400">
                  <span>[{log.actionType}] {log.resourceTarget}</span>
                  <span className="text-slate-500">{log.timestamp}</span>
                </div>
                <div className="text-slate-300 mt-0.5">{log.details}</div>
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
}
