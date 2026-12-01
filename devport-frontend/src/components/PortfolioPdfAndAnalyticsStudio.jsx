import React, { useState, useEffect } from 'react';

const PDF_TEMPLATES = ['FAANG Classic', 'Modern Tech Lead', 'Minimalist Academic'];
const PDF_SECTIONS = [
  { key: 'summary', label: 'Professional Summary' },
  { key: 'skills', label: 'Verified Technical Skills' },
  { key: 'projects', label: 'Featured Engineering Projects' },
  { key: 'experience', label: 'Work Experience' },
  { key: 'education', label: 'Education & Credentials' },
];

export default function PortfolioPdfAndAnalyticsStudio({ username, portfolioData }) {
  // Feature 35: Vector PDF Export States
  const [selectedTemplate, setSelectedTemplate] = useState('FAANG Classic');
  const [selectedSections, setSelectedSections] = useState(['summary', 'skills', 'projects', 'experience', 'education']);
  const [downloadingPdf, setDownloadingPdf] = useState(false);

  // Feature 36: Privacy-Friendly Analytics States
  const [analytics, setAnalytics] = useState(null);
  const [trendRange, setTrendRange] = useState('daily'); // 'daily', 'weekly', 'monthly'

  const loadAnalytics = async () => {
    if (!username) return;
    try {
      const res = await fetch(`http://localhost:8086/api/v1/portfolio/tools/${username}/analytics`);
      if (res.ok) setAnalytics(await res.json());
    } catch (e) {
      console.error('Analytics load error:', e);
    }
  };

  useEffect(() => {
    if (!username) return;
    // Generate cookieless anonymized visitor ID in sessionStorage
    let anonId = sessionStorage.getItem('devport_anon_visitor');
    if (!anonId) {
      anonId = 'anon-' + Math.random().toString(36).substring(2, 10);
      sessionStorage.setItem('devport_anon_visitor', anonId);
    }
    const refSource = document.referrer ? new URL(document.referrer).hostname : 'Direct / Studio';

    fetch(`http://localhost:8086/api/v1/portfolio/tools/${username}/analytics/view`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ anonVisitorToken: anonId, referrer: refSource }),
    })
      .then((r) => r.json())
      .then((data) => setAnalytics(data))
      .catch(() => loadAnalytics());
  }, [username]);

  const togglePdfSection = (key) => {
    setSelectedSections((prev) =>
      prev.includes(key) ? prev.filter((k) => k !== key) : [...prev, key]
    );
  };

  const handleDownloadSelectablePdf = async () => {
    if (!username || selectedSections.length === 0) return;
    setDownloadingPdf(true);
    try {
      const url = `http://localhost:8086/api/v1/portfolio/tools/${username}/export-pdf?template=${encodeURIComponent(
        selectedTemplate
      )}&sections=${encodeURIComponent(selectedSections.join(','))}`;

      const res = await fetch(url);
      if (res.ok) {
        const blob = await res.blob();
        const downloadUrl = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = downloadUrl;
        a.download = `${username}_ATS_Resume.pdf`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        window.URL.revokeObjectURL(downloadUrl);
        loadAnalytics();
      }
    } finally {
      setDownloadingPdf(false);
    }
  };

  const handleSimulateReferralOrClick = async (projectName) => {
    const res = await fetch(`http://localhost:8086/api/v1/portfolio/tools/${username}/analytics/project-click`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ projectName }),
    });
    if (res.ok) setAnalytics(await res.json());
  };

  const hero = portfolioData?.hero || {};
  const skills = portfolioData?.skills || [];
  const projects = portfolioData?.featuredProjects || [];

  return (
    <div className="space-y-8">
      {/* FEATURE 35: Vector Selectable-Text ATS PDF Resume Studio */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                100% Selectable-Text Vector PDF
              </span>
              <h2 className="text-2xl font-extrabold text-white">ATS PDF Resume Export Studio</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Generate a pure vector, ATS-parseable PDF document (zero blurry screenshots) with customizable templates and sections
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={() => window.print()}
              className="bg-slate-950 hover:bg-slate-800 border border-slate-700 text-slate-200 font-bold text-xs px-4 py-2.5 rounded-xl cursor-pointer"
            >
              🖨️ Print-Friendly View
            </button>
            <button
              type="button"
              onClick={handleDownloadSelectablePdf}
              disabled={downloadingPdf || selectedSections.length === 0}
              className="bg-gradient-to-r from-emerald-500 to-cyan-500 hover:opacity-90 text-slate-950 font-extrabold text-xs px-5 py-2.5 rounded-xl shadow-lg cursor-pointer"
            >
              {downloadingPdf ? 'Generating Vector PDF...' : '📄 Download ATS PDF Resume'}
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Left: Template & Section Controls */}
          <div className="lg:col-span-5 space-y-4 text-xs">
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-2.5">
              <div className="font-bold text-emerald-400 uppercase tracking-wider">1. Choose ATS Template</div>
              <div className="grid grid-cols-1 gap-2">
                {PDF_TEMPLATES.map((tpl) => (
                  <button
                    key={tpl}
                    type="button"
                    onClick={() => setSelectedTemplate(tpl)}
                    className={`text-left px-3.5 py-2.5 rounded-xl border font-bold cursor-pointer ${
                      selectedTemplate === tpl
                        ? 'bg-emerald-500/15 border-emerald-500 text-emerald-300'
                        : 'bg-slate-900 border-slate-800 text-slate-400 hover:border-slate-700'
                    }`}
                  >
                    {selectedTemplate === tpl ? '● ' : '○ '} {tpl}
                  </button>
                ))}
              </div>
            </div>

            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-2.5">
              <div className="font-bold text-cyan-400 uppercase tracking-wider">2. Select Included Resume Sections</div>
              <div className="space-y-2">
                {PDF_SECTIONS.map((sec) => (
                  <label
                    key={sec.key}
                    className="flex items-center gap-2.5 bg-slate-900 border border-slate-800 px-3 py-2 rounded-xl cursor-pointer"
                  >
                    <input
                      type="checkbox"
                      checked={selectedSections.includes(sec.key)}
                      onChange={() => togglePdfSection(sec.key)}
                      className="accent-cyan-500"
                    />
                    <span className="text-slate-200 font-semibold">{sec.label}</span>
                  </label>
                ))}
              </div>
            </div>
          </div>

          {/* Right: Live Print-Ready Paper Preview */}
          <div className="lg:col-span-7 bg-white text-slate-900 rounded-2xl p-7 shadow-xl border border-slate-300 space-y-4 font-sans">
            <div className="border-b-2 border-slate-900 pb-3 flex flex-wrap items-baseline justify-between gap-2">
              <div>
                <h3 className="text-xl font-black tracking-tight uppercase">{hero.fullName || username}</h3>
                <p className="text-xs font-semibold text-slate-600">
                  {portfolioData?.config?.heroTagline || 'Software Engineer'} • ://github.com{username}
                </p>
              </div>
              <span className="text-[10px] font-mono bg-slate-100 border border-slate-300 px-2 py-0.5 rounded text-slate-700">
                Template: {selectedTemplate}
              </span>
            </div>

            {selectedSections.includes('summary') && (
              <div className="space-y-1">
                <h4 className="text-[11px] font-black uppercase tracking-wider text-slate-800 border-b border-slate-300 pb-0.5">
                  Professional Summary
                </h4>
                <p className="text-xs text-slate-700 leading-relaxed">
                  {portfolioData?.resume?.professionalSummary || portfolioData?.professionalBio}
                </p>
              </div>
            )}

            {selectedSections.includes('skills') && (
              <div className="space-y-1">
                <h4 className="text-[11px] font-black uppercase tracking-wider text-slate-800 border-b border-slate-300 pb-0.5">
                  Verified Technical Skills
                </h4>
                <p className="text-xs text-slate-700">
                  {skills.length !== 0
                    ? skills.map((s) => `${s.name} (${s.level})`).join(' • ')
                    : 'Java • Spring Boot • React • PostgreSQL • Redis • REST APIs'}
                </p>
              </div>
            )}

            {selectedSections.includes('projects') && (
              <div className="space-y-1.5">
                <h4 className="text-[11px] font-black uppercase tracking-wider text-slate-800 border-b border-slate-300 pb-0.5">
                  Featured Engineering Projects
                </h4>
                <div className="space-y-1.5">
                  {projects.slice(0, 3).map((p, i) => (
                    <div key={i} className="text-xs">
                      <span className="font-bold text-slate-900">{p.name}</span>{' '}
                      <span className="text-[11px] text-slate-500">({p.language})</span> —{' '}
                      <span className="text-slate-700">{p.description}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {selectedSections.includes('education') && (
              <div className="space-y-1">
                <h4 className="text-[11px] font-black uppercase tracking-wider text-slate-800 border-b border-slate-300 pb-0.5">
                  Education & Credentials
                </h4>
                <p className="text-xs text-slate-700">
                  {portfolioData?.resume?.education || 'Computer Science & Software Engineering'}
                </p>
              </div>
            )}
          </div>
        </div>
      </section>

      {/* FEATURE 36: Privacy-Friendly Portfolio Analytics Dashboard */}
      {analytics && (
        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
            <div>
              <div className="flex items-center gap-3">
                <span className="bg-indigo-500/20 text-indigo-400 border border-indigo-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                  Cookieless & GDPR-Safe Telemetry
                </span>
                <h2 className="text-2xl font-extrabold text-white">Portfolio Analytics Dashboard</h2>
              </div>
              <p className="text-xs text-slate-400 mt-1">
                Track portfolio views, unique visitors, resume downloads, project engagement, and referral sources
              </p>
            </div>
            <div className="flex items-center gap-2 bg-slate-950 p-1 rounded-xl border border-slate-800 text-xs font-bold">
              {['daily', 'weekly', 'monthly'].map((range) => (
                <button
                  key={range}
                  onClick={() => setTrendRange(range)}
                  className={`px-3 py-1.5 rounded-lg capitalize cursor-pointer ${
                    trendRange === range ? 'bg-indigo-500 text-white' : 'text-slate-400 hover:text-white'
                  }`}
                >
                  {range}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase">Total Views ({trendRange})</div>
              <div className="text-2xl font-black text-white mt-1">
                {trendRange === 'weekly' ? analytics.weeklyViews : analytics.totalViews}
              </div>
            </div>
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase">Unique Visitors</div>
              <div className="text-2xl font-black text-cyan-400 mt-1">{analytics.uniqueVisitors}</div>
            </div>
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase">Resume Downloads</div>
              <div className="text-2xl font-black text-emerald-400 mt-1">{analytics.resumeDownloads}</div>
            </div>
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
              <div className="text-[11px] text-slate-400 uppercase">Most Viewed Project</div>
              <div className="text-sm font-extrabold text-amber-400 mt-2 truncate">{analytics.mostViewedProject}</div>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 text-xs">
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="font-bold uppercase tracking-wider text-amber-400">🖱️ Project Click Engagement</h3>
                {projects.length !== 0 && (
                  <button
                    type="button"
                    onClick={() => handleSimulateReferralOrClick(projects.at(0).name)}
                    className="text-[11px] bg-slate-900 hover:bg-slate-800 border border-slate-700 px-2.5 py-1 rounded-lg text-amber-300 cursor-pointer"
                  >
                    + Test Project Click
                  </button>
                )}
              </div>
              {analytics.projectClicks && analytics.projectClicks.length !== 0 ? (
                <div className="space-y-2">
                  {analytics.projectClicks.map((pc, i) => (
                    <div key={i} className="bg-slate-900 border border-slate-800 px-3.5 py-2 rounded-xl flex justify-between">
                      <span className="font-bold text-slate-200">{pc.project}</span>
                      <span className="font-mono text-amber-400 font-bold">{pc.clicks} clicks</span>
                    </div>
                  ))}
                </div>
              ) : (
                <p className="text-slate-500 italic">Click any project on your portfolio (or "Test Project Click") to track engagement.</p>
              )}
            </div>

            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <h3 className="font-bold uppercase tracking-wider text-indigo-400">🌐 Referral Traffic Sources</h3>
              <div className="space-y-2">
                {analytics.referralSources?.map((ref, i) => (
                  <div key={i} className="bg-slate-900 border border-slate-800 px-3.5 py-2 rounded-xl flex justify-between">
                    <span className="font-semibold text-slate-200">{ref.source}</span>
                    <span className="font-mono text-indigo-400 font-bold">{ref.count} visits</span>
                  </div>
                ))}
              </div>
            </div>
          </div>

          <div className="bg-slate-950 border border-slate-800 rounded-xl p-3 text-[11px] text-slate-400">
            🔒 {analytics.privacyNote}
          </div>
        </section>
      )}
    </div>
  );
}
