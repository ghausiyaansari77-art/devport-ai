import React, { useState, useEffect } from 'react';

export default function CandidateDiscoveryStudio({ currentAnalyzedUser, onShortlistCandidate }) {
  // Developer Opt-In Consent States
  const [consentOpen, setConsentOpen] = useState(true);
  const [shareLocation, setShareLocation] = useState(true);
  const [devRole, setDevRole] = useState('Full Stack Developer');
  const [devExp, setDevExp] = useState('1-3 Years');
  const [devSkills, setDevSkills] = useState('');
  const [consentMsg, setConsentMsg] = useState('');

  // Feature 23: Recruiter Search Filters
  const [filterLang, setFilterLang] = useState('');
  const [filterSkill, setFilterSkill] = useState('');
  const [filterRole, setFilterRole] = useState('ALL');
  const [filterExp, setFilterExp] = useState('ALL');
  const [filterLocation, setFilterLocation] = useState('');
  const [filterMinRepos, setFilterMinRepos] = useState(0);
  const [portfolioOnly, setPortfolioOnly] = useState(false);

  const [results, setResults] = useState([]);
  const [searching, setSearching] = useState(false);

  // Feature 24: 360° Candidate Profile Viewer State
  const [dossier, setDossier] = useState(null);
  const [loadingDossier, setLoadingDossier] = useState(false);

  const runSearch = async () => {
    setSearching(true);
    try {
      const params = new URLSearchParams();
      if (filterLang.trim()) params.append('language', filterLang.trim());
      if (filterSkill.trim()) params.append('skill', filterSkill.trim());
      if (filterRole !== 'ALL') params.append('role', filterRole);
      if (filterExp !== 'ALL') params.append('experience', filterExp);
      if (filterLocation.trim()) params.append('location', filterLocation.trim());
      if (filterMinRepos > 0) params.append('minRepos', filterMinRepos);
      if (portfolioOnly) params.append('portfolioOnly', 'true');

      const res = await fetch(`http://localhost:8086/api/v1/discovery/search?${params.toString()}`);
      if (res.ok) {
        const list = await res.json();
        setResults(Array.isArray(list) ? list : []);
      }
    } finally {
      setSearching(false);
    }
  };

  useEffect(() => {
    runSearch();
    if (currentAnalyzedUser?.githubUsername) {
      fetch(`http://localhost:8086/api/v1/discovery/consent/${currentAnalyzedUser.githubUsername}`)
        .then((r) => r.json())
        .then((data) => {
          if (data && data.githubUsername) {
            setConsentOpen(Boolean(data.openToRecruiters));
            setShareLocation(Boolean(data.shareLocationConsent));
            if (data.developerRole) setDevRole(data.developerRole);
            if (data.experienceLevel) setDevExp(data.experienceLevel);
            if (data.technicalSkillsCsv) setDevSkills(data.technicalSkillsCsv);
          }
        })
        .catch(() => {});
    }
  }, [currentAnalyzedUser]);

  const handleSaveConsent = async (e) => {
    e.preventDefault();
    if (!currentAnalyzedUser?.githubUsername) return;
    setConsentMsg('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/discovery/consent/${currentAnalyzedUser.githubUsername}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          openToRecruiters: consentOpen,
          shareLocationConsent: shareLocation,
          developerRole: devRole,
          experienceLevel: devExp,
          technicalSkillsCsv: devSkills,
        }),
      });
      if (res.ok) {
        setConsentMsg(
          consentOpen
            ? `✅ @${currentAnalyzedUser.githubUsername} is now opted-in to the Recruiter Search Directory!`
            : `🔒 @${currentAnalyzedUser.githubUsername} is now hidden from Recruiter Search.`
        );
        runSearch();
      }
    } catch (err) {
      setConsentMsg('⚠️ Error updating consent: ' + err.message);
    }
  };

  const handleViewDossier = async (ghUsername) => {
    setLoadingDossier(true);
    try {
      const res = await fetch(`http://localhost:8086/api/v1/discovery/dossier/${ghUsername}`);
      const data = await res.json();
      if (res.ok) {
        setDossier(data);
        setTimeout(() => {
          document.getElementById('candidate-dossier-viewer')?.scrollIntoView({ behavior: 'smooth' });
        }, 100);
      }
    } finally {
      setLoadingDossier(false);
    }
  };
  return (
    <div className="space-y-8">
      {/* Developer Privacy & Explicit Consent Control */}
      {currentAnalyzedUser && (
        <section className="bg-slate-900 border border-emerald-500/30 rounded-3xl p-6 shadow-xl space-y-4">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-2 border-b border-slate-800 pb-3">
            <div>
              <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-0.5 rounded uppercase">
                GDPR & Privacy-First Opt-In
              </span>
              <h3 className="text-lg font-extrabold text-white mt-1">
                Candidate Discovery Consent Control (@{currentAnalyzedUser.githubUsername})
              </h3>
            </div>
            <p className="text-[11px] text-slate-400 max-w-md">
              Public GitHub profiles are NEVER added automatically. Developers control their own recruiter visibility and location sharing.
            </p>
          </div>

          <form onSubmit={handleSaveConsent} className="grid grid-cols-1 md:grid-cols-12 gap-3 items-center text-xs">
            <label className="md:col-span-3 flex items-center gap-2 bg-slate-950 border border-slate-800 px-3.5 py-2.5 rounded-xl cursor-pointer">
              <input
                type="checkbox"
                checked={consentOpen}
                onChange={(e) => setConsentOpen(e.target.checked)}
                className="accent-emerald-500"
              />
              <span className="font-bold text-slate-200">Open to Recruiters</span>
            </label>

            <label className="md:col-span-3 flex items-center gap-2 bg-slate-950 border border-slate-800 px-3.5 py-2.5 rounded-xl cursor-pointer">
              <input
                type="checkbox"
                checked={shareLocation}
                onChange={(e) => setShareLocation(e.target.checked)}
                className="accent-cyan-500"
              />
              <span className="font-bold text-slate-200">Share Location Voluntarily</span>
            </label>

            <input
              type="text"
              value={devRole}
              onChange={(e) => setDevRole(e.target.value)}
              placeholder="Role (e.g., Full Stack Developer)"
              className="md:col-span-2 bg-slate-950 border border-slate-800 rounded-xl px-3 py-2.5 text-white outline-none"
            />

            <input
              type="text"
              value={devSkills}
              onChange={(e) => setDevSkills(e.target.value)}
              placeholder="Skills (React, Node.js, Java)"
              className="md:col-span-2 bg-slate-950 border border-slate-800 rounded-xl px-3 py-2.5 text-white outline-none"
            />

            <button
              type="submit"
              className="md:col-span-2 bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold py-2.5 px-4 rounded-xl cursor-pointer"
            >
              💾 Save Consent
            </button>
          </form>

          {consentMsg && <div className="text-xs text-emerald-300 bg-slate-950 border border-emerald-500/30 px-4 py-2 rounded-xl">{consentMsg}</div>}
        </section>
      )}

      {/* FEATURE 23: Recruiter Multi-Filter Candidate Search Engine */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3">
            <span className="bg-cyan-500/20 text-cyan-400 border border-cyan-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Consented Talent Directory
            </span>
            <h2 className="text-2xl font-extrabold text-white">Candidate Search Engine</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Search opted-in developers by language, stack, role, experience, voluntary location, repo count, and portfolio link
          </p>
        </div>

        {/* 7 Multi-Criteria Search Filters */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 text-xs bg-slate-950 p-5 rounded-2xl border border-slate-800">
          <input
            type="text"
            value={filterLang}
            onChange={(e) => setFilterLang(e.target.value)}
            placeholder="Language (e.g., Java, JavaScript, C)"
            className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-cyan-500"
          />
          <input
            type="text"
            value={filterSkill}
            onChange={(e) => setFilterSkill(e.target.value)}
            placeholder="Skills (e.g., React, Node.js, Spring)"
            className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-cyan-500"
          />
          <input
            type="text"
            value={filterRole === 'ALL' ? '' : filterRole}
            onChange={(e) => setFilterRole(e.target.value || 'ALL')}
            placeholder="Developer Role (e.g., Full Stack)"
            className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-cyan-500"
          />
          <input
            type="text"
            value={filterExp === 'ALL' ? '' : filterExp}
            onChange={(e) => setFilterExp(e.target.value || 'ALL')}
            placeholder="Experience (e.g., 1-3 Years)"
            className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-cyan-500"
          />
          <input
            type="text"
            value={filterLocation}
            onChange={(e) => setFilterLocation(e.target.value)}
            placeholder="Voluntary Location (e.g., India, Portland)"
            className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-cyan-500"
          />
          <input
            type="number"
            min="0"
            value={filterMinRepos || ''}
            onChange={(e) => setFilterMinRepos(Number(e.target.value) || 0)}
            placeholder="Min Public Repos (e.g., 5)"
            className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-cyan-500"
          />
          <label className="flex items-center gap-2 bg-slate-900 border border-slate-800 px-3.5 py-2.5 rounded-xl cursor-pointer">
            <input
              type="checkbox"
              checked={portfolioOnly}
              onChange={(e) => setPortfolioOnly(e.target.checked)}
              className="accent-cyan-500"
            />
            <span className="text-slate-200 font-semibold">Portfolio Link Available</span>
          </label>
          <button
            type="button"
            onClick={runSearch}
            disabled={searching}
            className="bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-extrabold rounded-xl py-2.5 px-4 cursor-pointer"
          >
            {searching ? 'Searching...' : '🔍 Search Consented Talent'}
          </button>
        </div>

        {/* Search Results Grid */}
        {results.length !== 0 ? (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {results.map((cand) => (
              <div key={cand.id} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 flex flex-col justify-between space-y-4">
                <div className="space-y-2">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <h4 className="text-base font-extrabold text-white">{cand.fullName}</h4>
                      <div className="text-xs font-mono text-cyan-400">@{cand.githubUsername} • {cand.developerRole}</div>
                    </div>
                    <span className="text-[11px] bg-slate-900 border border-slate-700 px-2.5 py-1 rounded-lg text-slate-300 font-semibold">
                      📦 {cand.publicRepoCount} repos
                    </span>
                  </div>

                  <p className="text-xs text-slate-400 line-clamp-2">{cand.profileSummary}</p>

                  <div className="flex flex-wrap gap-1.5 pt-1">
                    {(cand.technicalSkillsCsv || cand.primaryLanguagesCsv || '')
                      .split(',')
                      .map((s) => s.trim())
                      .filter(Boolean)
                      .slice(0, 6)
                      .map((skill, idx) => (
                        <span key={idx} className="text-[11px] font-mono bg-cyan-500/10 border border-cyan-500/30 text-cyan-300 px-2 py-0.5 rounded">
                          {skill}
                        </span>
                      ))}
                  </div>

                  <div className="text-[11px] text-slate-500 pt-1">
                    📍 {cand.voluntaryLocation} • 💼 {cand.experienceLevel}
                  </div>
                </div>

                <div className="border-t border-slate-800 pt-3 flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => handleViewDossier(cand.githubUsername)}
                    disabled={loadingDossier}
                    className="bg-indigo-500 hover:bg-indigo-400 text-white font-bold text-xs px-4 py-2 rounded-xl cursor-pointer"
                  >
                   View Full Dossier
                  </button>
                  {onShortlistCandidate && (
                    <button
                      type="button"
                      onClick={() => onShortlistCandidate(cand)}
                      className="bg-emerald-500/15 hover:bg-emerald-500 hover:text-slate-950 border border-emerald-500/40 text-emerald-300 font-bold text-xs px-3.5 py-2 rounded-xl cursor-pointer"
                    >
                      ⭐ Shortlist
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        ) : (
          <div className="text-center py-6 text-xs text-slate-500">
            No consented candidates match these filters yet. Use the "Save Consent" bar above to opt-in a developer!
          </div>
        )}
      </section>

      {/* FEATURE 24: Complete 360° Candidate Profile Viewer */}
      {dossier && dossier.candidate && (
        <section
          id="candidate-dossier-viewer"
          className="bg-slate-900 border-2 border-indigo-500/40 rounded-3xl p-7 shadow-2xl space-y-6"
        >
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
            <div>
              <span className="bg-indigo-500/20 text-indigo-400 border border-indigo-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                Complete 360° Candidate Profile Viewer
              </span>
              <h3 className="text-2xl font-extrabold text-white mt-1">
                {dossier.candidate.fullName} <span className="text-indigo-400 text-base font-mono">(@{dossier.candidate.githubUsername})</span>
              </h3>
              <p className="text-xs text-slate-300 mt-1">{dossier.candidate.profileSummary}</p>
            </div>
            <div className="flex items-center gap-3 shrink-0">
              {dossier.candidate.portfolioUrl && (
                <a
                  href={dossier.candidate.portfolioUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="bg-cyan-500/15 border border-cyan-500/40 text-cyan-300 font-bold text-xs px-3.5 py-2 rounded-xl hover:bg-cyan-500 hover:text-slate-950"
                >
                  🌐 Open Portfolio ↗
                </a>
              )}
              <button
                onClick={() => setDossier(null)}
                className="text-xs bg-slate-950 border border-slate-800 px-3 py-2 rounded-xl text-slate-400 hover:text-rose-400 cursor-pointer"
              >
                Close ✕
              </button>
            </div>
          </div>

          {/* Featured Repositories with Direct Source Links & Quality Scores */}
          <div className="space-y-3">
            <h4 className="text-xs font-bold uppercase tracking-wider text-indigo-400">
              📦 Featured GitHub Repositories & Engineering Quality Reports
            </h4>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {dossier.repositories?.map((repo, idx) => (
                <div key={idx} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 flex flex-col justify-between space-y-3">
                  <div>
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-bold text-sm text-white">{repo.name}</span>
                      <span className="text-[11px] font-mono text-amber-400">⭐ {repo.stars} • {repo.language}</span>
                    </div>
                    <p className="text-xs text-slate-400 mt-1">{repo.description}</p>
                  </div>
                  <div className="flex items-center justify-between pt-2 border-t border-slate-800 text-xs">
                    {repo.qualityScore !== null ? (
                      <span className="text-emerald-400 font-bold">🛡️ Quality Score: {repo.qualityScore}/100</span>
                    ) : (
                      <span className="text-slate-500 text-[11px]">Quality audit pending</span>
                    )}
                    <a
                      href={repo.htmlUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="text-indigo-400 hover:underline font-bold"
                    >
                      View GitHub Source ↗
                    </a>
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* Candidate Resume Snapshot (If Available) */}
          {dossier.resume && (
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-2 text-xs">
              <h4 className="font-bold uppercase tracking-wider text-emerald-400">📄 Candidate Verified Resume Snapshot</h4>
              <p className="text-slate-200 leading-relaxed">{dossier.resume.professionalSummary}</p>
              <div className="text-slate-400"><strong>Skills:</strong> {dossier.resume.technicalSkills}</div>
              {dossier.resume.education && <div className="text-slate-400"><strong>Education:</strong> {dossier.resume.education}</div>}
              {dossier.resume.workExperience && <div className="text-slate-400"><strong>Experience:</strong> {dossier.resume.workExperience}</div>}
            </div>
          )}
        </section>
      )}
    </div>
  );
}
