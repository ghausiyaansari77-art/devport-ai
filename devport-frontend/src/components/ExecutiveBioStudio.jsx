import React, { useState, useEffect } from 'react';

const TARGET_ROLES = [
  'Software Engineer',
  'Frontend Developer',
  'Backend Developer',
  'Full Stack Developer',
  'Java Developer',
  'Python Developer',
  'React Developer',
];

const TONE_OPTIONS = [
  'Executive & Confident',
  'Recruiter-Optimized',
  'Technical & Architectural',
  'Concise & Impactful',
];

export default function ExecutiveBioStudio({ username }) {
  const [selectedRole, setSelectedRole] = useState('Full Stack Developer');
  const [selectedTone, setSelectedTone] = useState('Executive & Confident');

  const [shortBio, setShortBio] = useState('');
  const [professionalBio, setProfessionalBio] = useState('');
  const [recruiterBio, setRecruiterBio] = useState('');
  const [linkedinSummary, setLinkedinSummary] = useState('');
  const [evidenceNote, setEvidenceNote] = useState('');

  const [generating, setGenerating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [copiedKey, setCopiedKey] = useState('');
  const [statusMsg, setStatusMsg] = useState('');

  useEffect(() => {
    if (!username) return;
    fetch(`http://localhost:8086/api/v1/career/bio/${username}`)
      .then((res) => res.json())
      .then((data) => {
        if (data && data.shortBio) {
          setShortBio(data.shortBio || '');
          setProfessionalBio(data.professionalBio || '');
          setRecruiterBio(data.recruiterBio || '');
          setLinkedinSummary(data.linkedinSummary || '');
          setEvidenceNote(data.evidenceGroundingNote || '');
          if (data.targetRole) setSelectedRole(data.targetRole);
          if (data.selectedTone) setSelectedTone(data.selectedTone);
        }
      })
      .catch(() => {});
  }, [username]);

  const handleGenerate = async () => {
    if (!username) return;
    setGenerating(true);
    setStatusMsg('');
    try {
      const url = `http://localhost:8086/api/v1/career/bio/generate/${username}?role=${encodeURIComponent(selectedRole)}&tone=${encodeURIComponent(selectedTone)}`;
      const res = await fetch(url, { method: 'POST' });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to generate bios.');

      setShortBio(data.shortBio || '');
      setProfessionalBio(data.professionalBio || '');
      setRecruiterBio(data.recruiterBio || '');
      setLinkedinSummary(data.linkedinSummary || '');
      setEvidenceNote(data.evidenceGroundingNote || '');
      setStatusMsg('✨ Generated 4 evidence-grounded bios! You can edit any text below and save.');
    } catch (err) {
      setStatusMsg('⚠️ ' + err.message);
    } finally {
      setGenerating(false);
    }
  };

  const handleSave = async () => {
    if (!username) return;
    setSaving(true);
    setStatusMsg('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/bio/save/${username}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          targetRole: selectedRole,
          selectedTone: selectedTone,
          shortBio,
          professionalBio,
          recruiterBio,
          linkedinSummary,
        }),
      });
      if (!res.ok) throw new Error('Failed to save changes.');
      setStatusMsg('✅ Edited bios saved permanently to PostgreSQL!');
    } catch (err) {
      setStatusMsg('⚠️ ' + err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleCopy = (key, text) => {
    navigator.clipboard.writeText(text);
    setCopiedKey(key);
    setTimeout(() => setCopiedKey(''), 2000);
  };

  const bioCards = [
    { key: 'short', title: 'Short Bio (2–3 Lines)', value: shortBio, setter: setShortBio, rows: 3 },
    { key: 'prof', title: 'Professional Bio', value: professionalBio, setter: setProfessionalBio, rows: 4 },
    { key: 'recruiter', title: 'Recruiter-Focused Bio', value: recruiterBio, setter: setRecruiterBio, rows: 4 },
    { key: 'linkedin', title: 'LinkedIn About Summary', value: linkedinSummary, setter: setLinkedinSummary, rows: 6 },
  ];

  return (
    <div className="space-y-6">
      {/* Control Bar: Role & Tone Selector */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-5">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-purple-500/20 text-purple-400 border border-purple-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                AI Career Assistant
              </span>
              <h2 className="text-2xl font-extrabold text-white">AI Executive Bio Generator</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Generates role-tailored developer bios grounded strictly in @{username}'s verified GitHub repositories
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <button
              onClick={handleGenerate}
              disabled={generating}
              className="bg-gradient-to-r from-purple-500 to-indigo-500 hover:opacity-90 text-white font-bold text-xs px-5 py-2.5 rounded-xl shadow-lg transition-all cursor-pointer"
            >
              {generating ? '✨ Crafting Bios...' : shortBio ? '🔄 Regenerate Bios' : '✨ Generate Executive Bios'}
            </button>

            {shortBio && (
              <button
                onClick={handleSave}
                disabled={saving}
                className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs px-5 py-2.5 rounded-xl transition-all cursor-pointer"
              >
                {saving ? 'Saving...' : '💾 Save Edited Bios'}
              </button>
            )}
          </div>
        </div>

        {/* Role & Tone Selectors */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label className="block text-[11px] font-bold uppercase tracking-wider text-slate-400 mb-2">
              🎯 Target Engineering Role
            </label>
            <select
              value={selectedRole}
              onChange={(e) => setSelectedRole(e.target.value)}
              className="w-full bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-sm text-slate-100 outline-none focus:border-purple-500"
            >
              {TARGET_ROLES.map((r) => (
                <option key={r} value={r}>{r}</option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-[11px] font-bold uppercase tracking-wider text-slate-400 mb-2">
              🎙️ Communication Tone
            </label>
            <select
              value={selectedTone}
              onChange={(e) => setSelectedTone(e.target.value)}
              className="w-full bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-sm text-slate-100 outline-none focus:border-purple-500"
            >
              {TONE_OPTIONS.map((t) => (
                <option key={t} value={t}>{t}</option>
              ))}
            </select>
          </div>
        </div>

        {statusMsg && (
          <div className="bg-slate-950 border border-purple-500/30 text-purple-300 text-xs px-4 py-3 rounded-xl">
            {statusMsg}
          </div>
        )}
      </section>

      {/* 4 Editable Bio Output Cards */}
      {shortBio && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {bioCards.map((card) => (
            <div key={card.key} className="bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-xl flex flex-col justify-between space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-purple-400">{card.title}</h3>
                <button
                  onClick={() => handleCopy(card.key, card.value)}
                  className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3 py-1 rounded-lg text-slate-300 font-semibold cursor-pointer"
                >
                  {copiedKey === card.key ? '✅ Copied!' : '📋 Copy'}
                </button>
              </div>

              <textarea
                rows={card.rows}
                value={card.value}
                onChange={(e) => card.setter(e.target.value)}
                className="w-full bg-slate-950 border border-slate-800 focus:border-purple-500 rounded-2xl p-4 text-xs text-slate-200 leading-relaxed outline-none resize-y"
              />
            </div>
          ))}
        </div>
      )}

      {evidenceNote && (
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-4 text-xs text-slate-400 flex items-start gap-3">
          <span className="text-base">🔍</span>
          <p>{evidenceNote}</p>
        </div>
      )}
    </div>
  );
}
