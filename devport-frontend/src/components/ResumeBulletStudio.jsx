import React, { useState } from 'react';

export default function ResumeBulletStudio({ username, repos = [] }) {
  const [selectedRepo, setSelectedRepo] = useState(repos[0]?.name || '');
  const [bulletData, setBulletData] = useState(null);
  const [generating, setGenerating] = useState(false);
  const [copiedType, setCopiedType] = useState('');
  const [error, setError] = useState('');

  const handleGenerateBullets = async () => {
    const targetRepo = selectedRepo || repos[0]?.name;
    if (!username || !targetRepo) return;

    setGenerating(true);
    setError('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/bullets/generate/${username}/${targetRepo}`, {
        method: 'POST',
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to generate resume bullets.');
      setBulletData(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setGenerating(false);
    }
  };

  const handleCopyAll = (type, bulletsList) => {
    if (!bulletsList || bulletsList.length === 0) return;
    const formatted = bulletsList.map((b) => `• ${b}`).join('\n');
    navigator.clipboard.writeText(formatted);
    setCopiedType(type);
    setTimeout(() => setCopiedType(''), 2000);
  };

  return (
    <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
      {/* Header & Repository Selector */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-3">
            <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Project Bullet Studio
            </span>
            <h2 className="text-2xl font-extrabold text-white">AI Resume Bullet Generator</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Generate ATS-ready project bullets, action verbs, and keywords without fabricated metrics
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <select
            value={selectedRepo || repos[0]?.name || ''}
            onChange={(e) => setSelectedRepo(e.target.value)}
            className="bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-xs text-slate-100 font-semibold outline-none focus:border-amber-500"
          >
            {repos.map((r) => (
              <option key={r.name} value={r.name}>
                📦 Repository: {r.name}
              </option>
            ))}
          </select>

          <button
            onClick={handleGenerateBullets}
            disabled={generating || repos.length === 0}
            className="bg-gradient-to-r from-amber-500 to-orange-500 hover:opacity-90 text-slate-950 font-extrabold text-xs px-5 py-2.5 rounded-xl shadow-lg cursor-pointer"
          >
            {generating ? '⚡ Crafting Bullets...' : '✨ Generate Resume Bullets'}
          </button>
        </div>
      </div>

      {error && (
        <div className="bg-rose-950/40 border border-rose-500/40 text-rose-300 text-xs p-3 rounded-xl">
          ⚠️ {error}
        </div>
      )}

      {bulletData && (
        <div className="space-y-6">
          {/* Two Bullet Variations Grid */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {/* Standard Technical Bullets */}
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-bold uppercase tracking-wider text-emerald-400">
                  📌 Standard Technical Bullets
                </h3>
                <button
                  onClick={() => handleCopyAll('standard', bulletData.standardBullets)}
                  className="text-xs bg-slate-900 hover:bg-slate-800 border border-slate-700 px-3 py-1 rounded-lg text-emerald-400 font-semibold cursor-pointer"
                >
                  {copiedType === 'standard' ? '✅ Copied All!' : '📋 Copy All'}
                </button>
              </div>
              <ul className="space-y-2.5 text-xs text-slate-200">
                {bulletData.standardBullets?.map((b, i) => (
                  <li key={i} className="bg-slate-900/90 border border-slate-800 p-3 rounded-xl flex items-start gap-2.5 leading-relaxed">
                    <span className="text-emerald-400 font-bold">•</span>
                    <span>{b}</span>
                  </li>
                ))}
              </ul>
            </div>

            {/* Impact-Focused Architectural Variations */}
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-bold uppercase tracking-wider text-amber-400">
                  🚀 Impact-Focused Variations
                </h3>
                <button
                  onClick={() => handleCopyAll('impact', bulletData.impactVariations)}
                  className="text-xs bg-slate-900 hover:bg-slate-800 border border-slate-700 px-3 py-1 rounded-lg text-amber-400 font-semibold cursor-pointer"
                >
                  {copiedType === 'impact' ? '✅ Copied All!' : '📋 Copy All'}
                </button>
              </div>
              <ul className="space-y-2.5 text-xs text-slate-200">
                {bulletData.impactVariations?.map((b, i) => (
                  <li key={i} className="bg-slate-900/90 border border-slate-800 p-3 rounded-xl flex items-start gap-2.5 leading-relaxed">
                    <span className="text-amber-400 font-bold">➔</span>
                    <span>{b}</span>
                  </li>
                ))}
              </ul>
            </div>
          </div>

          {/* Action Verbs & Technical Keywords */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-2.5">
              <div className="text-[11px] font-bold uppercase tracking-wider text-cyan-400">
                ⚡ Recommended Action Verbs
              </div>
              <div className="flex flex-wrap gap-2">
                {bulletData.suggestedActionVerbs?.map((v, i) => (
                  <span key={i} className="text-xs font-bold bg-cyan-500/10 border border-cyan-500/30 text-cyan-300 px-3 py-1 rounded-lg">
                    {v}
                  </span>
                ))}
              </div>
            </div>

            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-2.5">
              <div className="text-[11px] font-bold uppercase tracking-wider text-purple-400">
                🔑 Extracted ATS Technical Keywords
              </div>
              <div className="flex flex-wrap gap-2">
                {bulletData.technicalKeywords?.map((kw, i) => (
                  <span key={i} className="text-xs font-mono bg-purple-500/10 border border-purple-500/30 text-purple-300 px-3 py-1 rounded-lg">
                    {kw}
                  </span>
                ))}
              </div>
            </div>
          </div>

          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-3.5 text-xs text-slate-400 flex items-center gap-2.5">
            <span>🛡️</span>
            <p>{bulletData.integrityRule}</p>
          </div>
        </div>
      )}
    </section>
  );
}
