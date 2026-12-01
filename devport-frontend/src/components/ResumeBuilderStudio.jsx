import React, { useState, useEffect } from 'react';

const SECTION_LABELS = {
  summary: 'Professional Summary',
  skills: 'Technical Skills',
  projects: 'Projects',
  experience: 'Work Experience',
  education: 'Education',
  certifications: 'Certifications',
  achievements: 'Achievements',
};

export default function ResumeBuilderStudio({ username }) {
  const [resume, setResume] = useState(null);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [statusMsg, setStatusMsg] = useState('');

  // Feature 13: ATS Optimizer States
  const [jobDescription, setJobDescription] = useState('');
  const [atsReport, setAtsReport] = useState(null);
  const [optimizingAts, setOptimizingAts] = useState(false);

  const loadResume = async (regenerate = false) => {
    if (!username) return;
    setLoading(true);
    setStatusMsg('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/resume/${username}?regenerate=${regenerate}`);
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to load resume.');
      setResume(data);
    } catch (err) {
      setStatusMsg('⚠️ ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadResume(false);
  }, [username]);

  const handleFieldChange = (field, value) => {
    setResume((prev) => ({ ...prev, [field]: value }));
  };

  const sectionOrder = resume?.sectionOrderCsv
    ? resume.sectionOrderCsv.split(',').map((s) => s.trim()).filter(Boolean)
    : ['summary', 'skills', 'projects', 'experience', 'education', 'certifications', 'achievements'];

  const moveSection = (index, direction) => {
    const updated = [...sectionOrder];
    const targetIdx = index + direction;
    if (targetIdx < 0 || targetIdx >= updated.length) return;
    const temp = updated[index];
    updated[index] = updated[targetIdx];
    updated[targetIdx] = temp;
    handleFieldChange('sectionOrderCsv', updated.join(','));
  };

  const handleSaveResume = async () => {
    if (!username || !resume) return;
    setSaving(true);
    setStatusMsg('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/resume/save/${username}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(resume),
      });
      if (!res.ok) throw new Error('Failed to save resume.');
      setStatusMsg('✅ Resume & custom section order saved permanently to PostgreSQL!');
    } catch (err) {
      setStatusMsg('⚠️ ' + err.message);
    } finally {
      setSaving(false);
    }
  };

  // Export as Clean Print-to-PDF Window
  const handleExportPdf = () => {
    const previewEl = document.getElementById('live-resume-sheet');
    if (!previewEl) return;
    const printWin = window.open('', '_blank', 'width=850,height=1000');
    printWin.document.write(`
      <html>
        <head>
          <title>${resume.fullName || username} - Resume</title>
          <style>
            body { font-family: Arial, sans-serif; color: #111827; padding: 36px; line-height: 1.5; }
            h1 { margin: 0 0 4px 0; font-size: 24px; }
            h2 { font-size: 13px; text-transform: uppercase; letter-spacing: 1px; border-bottom: 1.5px solid #1f2937; padding-bottom: 3px; margin-top: 18px; }
            p, pre { font-family: inherit; white-space: pre-wrap; font-size: 12.5px; margin: 6px 0; }
            .meta { font-size: 12px; color: #4b5563; margin-bottom: 14px; }
          </style>
        </head>
        <body>${previewEl.innerHTML}</body>
      </html>
    `);
    printWin.document.close();
    printWin.focus();
    printWin.print();
  };

  // Native Word (.doc) Export
  const handleExportDocx = () => {
    const previewEl = document.getElementById('live-resume-sheet');
    if (!previewEl) return;
    const htmlContent = `
      <html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:w='urn:schemas-microsoft-com:office:word' xmlns='http://w3.org'>
      <head><meta charset='utf-8'><title>Resume</title></head>
      <body style="font-family: Calibri, sans-serif; line-height: 1.4;">${previewEl.innerHTML}</body>
      </html>
    `;
    const blob = new Blob(['\ufeff', htmlContent], { type: 'application/msword' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${(resume.fullName || username).replace(/\s+/g, '_')}_Resume.doc`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  // Feature 13: Run ATS Job Description Comparison
  const handleRunAtsOptimizer = async () => {
    if (!jobDescription.trim()) return;
    setOptimizingAts(true);
    setStatusMsg('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/career/resume/ats-optimize/${username}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ jobDescription }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'ATS optimization failed.');
      setAtsReport(data);
    } catch (err) {
      setStatusMsg('⚠️ ' + err.message);
    } finally {
      setOptimizingAts(false);
    }
  };
  if (loading || !resume) {
    return (
      <div className="bg-slate-900 border border-slate-800 rounded-3xl p-10 text-center text-xs text-slate-400 font-mono">
        ⏳ Preparing evidence-grounded Resume Builder & ATS Engine...
      </div>
    );
  }

  const sectionFieldMap = {
    summary: { field: 'professionalSummary', placeholder: 'Write or refine your professional summary...' },
    skills: { field: 'technicalSkills', placeholder: 'Java, Spring Boot, React, PostgreSQL, Redis, Docker...' },
    projects: { field: 'projectsContent', placeholder: 'Project Name - GitHub URL\n• Key technical implementation...' },
    experience: { field: 'workExperience', placeholder: 'Enter your verified Work Experience / Internships (Never assumed from GitHub)...' },
    education: { field: 'education', placeholder: 'Enter your Degree, University, CGPA & Graduation Year...' },
    certifications: { field: 'certifications', placeholder: 'Enter verified Certifications (e.g., AWS Cloud Practitioner)...' },
    achievements: { field: 'achievements', placeholder: 'Enter Hackathons, Open-Source contributions, or Coding contest ranks...' },
  };

  const templateStyles = {
    modern: 'bg-white text-slate-900 border-t-8 border-emerald-600',
    ats: 'bg-white text-black font-serif border border-slate-300',
    architect: 'bg-slate-50 text-slate-900 border-l-8 border-indigo-600',
  };

  return (
    <div className="space-y-8">
      {/* Top Action & Export Header */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-5">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                Resume & ATS Studio
              </span>
              <h2 className="text-2xl font-extrabold text-white">AI Resume Builder & ATS Optimizer</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Edit sections, reorder layout, switch templates, optimize against Job Descriptions, and export PDF / Word
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <select
              value={resume.selectedTemplate || 'modern'}
              onChange={(e) => handleFieldChange('selectedTemplate', e.target.value)}
              className="bg-slate-950 border border-slate-700 rounded-xl px-3 py-2 text-xs text-slate-200 font-semibold outline-none"
            >
              <option value="modern">🎨 Template: Modern Executive</option>
              <option value="ats">📄 Template: Minimalist ATS</option>
              <option value="architect">🏛️ Template: Tech Architect</option>
            </select>

            <button
              onClick={() => loadResume(true)}
              className="bg-slate-950 hover:bg-slate-800 border border-slate-700 text-slate-300 font-bold text-xs px-3.5 py-2 rounded-xl cursor-pointer"
            >
              🔄 Reset from GitHub
            </button>

            <button
              onClick={handleSaveResume}
              disabled={saving}
              className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold text-xs px-4 py-2 rounded-xl cursor-pointer"
            >
              {saving ? 'Saving...' : '💾 Save Resume'}
            </button>

            <button
              onClick={handleExportPdf}
              className="bg-rose-500/20 hover:bg-rose-500 hover:text-white text-rose-300 border border-rose-500/40 font-bold text-xs px-3.5 py-2 rounded-xl cursor-pointer"
            >
              📑 Export PDF
            </button>

            <button
              onClick={handleExportDocx}
              className="bg-sky-500/20 hover:bg-sky-500 hover:text-slate-950 text-sky-300 border border-sky-500/40 font-bold text-xs px-3.5 py-2 rounded-xl cursor-pointer"
            >
              📘 Export DOCX
            </button>
          </div>
        </div>

        {statusMsg && (
          <div className="bg-slate-950 border border-emerald-500/30 text-emerald-300 text-xs px-4 py-2.5 rounded-xl">
            {statusMsg}
          </div>
        )}

        {/* Feature 13: ATS Job Description Optimizer Bar */}
        <div className="bg-slate-950 border border-indigo-500/30 rounded-2xl p-5 space-y-4">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-2">
            <div>
              <h3 className="text-sm font-extrabold text-indigo-400">🎯 ATS Resume Optimizer (Job Description Matcher)</h3>
              <p className="text-[11px] text-slate-400">Paste any target Job Description to evaluate ATS skill match without adding fake skills</p>
            </div>
            <button
              onClick={handleRunAtsOptimizer}
              disabled={optimizingAts || !jobDescription.trim()}
              className="bg-indigo-500 hover:bg-indigo-400 disabled:opacity-50 text-white font-bold text-xs px-5 py-2.5 rounded-xl cursor-pointer shrink-0"
            >
              {optimizingAts ? 'Scanning JD vs Resume...' : '⚡ Analyze ATS Compatibility'}
            </button>
          </div>

          <textarea
            rows={3}
            value={jobDescription}
            onChange={(e) => setJobDescription(e.target.value)}
            placeholder="Paste target Job Description here (e.g., Required Skills: Java, Spring Boot, React, PostgreSQL, Docker, REST APIs...)"
            className="w-full bg-slate-900 border border-slate-800 focus:border-indigo-500 rounded-xl p-3 text-xs text-slate-200 outline-none"
          />

          {atsReport && (
            <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 pb-3">
                <div className="flex items-center gap-3">
                  <span className="text-lg font-black text-indigo-400">ATS Match Score: {atsReport.atsMatchScore}%</span>
                  <span className="text-xs bg-emerald-500/15 text-emerald-400 border border-emerald-500/30 px-2.5 py-0.5 rounded-lg font-bold">
                    ✔ Relevant Skills: {atsReport.relevantSkillsCount}
                  </span>
                  <span className="text-xs bg-rose-500/15 text-rose-400 border border-rose-500/30 px-2.5 py-0.5 rounded-lg font-bold">
                    ✖ Missing Skills: {atsReport.missingSkillsCount}
                  </span>
                </div>
                <button
                  onClick={() => handleFieldChange('professionalSummary', atsReport.tailoredSummarySuggestion)}
                  className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs px-3.5 py-1.5 rounded-xl cursor-pointer"
                >
                  ✨ Apply Tailored Summary to Resume
                </button>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                <div>
                  <div className="font-bold text-emerald-400 mb-1.5">✅ Matching Verified Skills</div>
                  <div className="flex flex-wrap gap-1.5">
                    {atsReport.matchingSkills?.map((s, i) => (
                      <span key={i} className="bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 px-2.5 py-1 rounded-lg">
                        {s}
                      </span>
                    ))}
                  </div>
                </div>
                <div>
                  <div className="font-bold text-rose-400 mb-1.5">⚠️ Missing Skills (Not Fabricated)</div>
                  <div className="flex flex-wrap gap-1.5">
                    {atsReport.missingSkills?.map((s, i) => (
                      <span key={i} className="bg-rose-500/10 border border-rose-500/30 text-rose-300 px-2.5 py-1 rounded-lg">
                        {s}
                      </span>
                    ))}
                  </div>
                </div>
              </div>

              <p className="text-[11px] text-slate-400 italic border-t border-slate-800 pt-2">
                🛡️ {atsReport.honestyDisclaimer}
              </p>
            </div>
          )}
        </div>
      </section>

      {/* Split-Screen Editor (Left) & Live Document Preview (Right) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        
        {/* Left: Section Editor + Reordering */}
        <div className="lg:col-span-6 bg-slate-900 border border-slate-800 rounded-3xl p-6 space-y-5 shadow-xl">
          <h3 className="text-sm font-extrabold uppercase tracking-wider text-emerald-400">
            ✏️ 1. Personal Info, GitHub & Portfolio
          </h3>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
            <input
              type="text"
              value={resume.fullName || ''}
              onChange={(e) => handleFieldChange('fullName', e.target.value)}
              placeholder="Full Name"
              className="bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-slate-100 outline-none focus:border-emerald-500"
            />
            <input
              type="email"
              value={resume.email || ''}
              onChange={(e) => handleFieldChange('email', e.target.value)}
              placeholder="Email Address"
              className="bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-slate-100 outline-none focus:border-emerald-500"
            />
                       <input
              type="text"
              value={resume.phone || ''}
              onChange={(e) => handleFieldChange('phone', e.target.value)}
              placeholder="Phone Number"
              className="bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-slate-100 outline-none focus:border-emerald-500"
            />
            <input
              type="text"
              value={resume.location || ''}
              onChange={(e) => handleFieldChange('location', e.target.value)}
              placeholder="Location (City, Country)"
              className="bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-slate-100 outline-none focus:border-emerald-500"
            />
            <input
              type="text"
              value={resume.githubUrl || ''}
              onChange={(e) => handleFieldChange('githubUrl', e.target.value)}
              placeholder="GitHub Profile URL"
              className="bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-slate-100 outline-none focus:border-emerald-500"
            />
            <input
              type="text"
              value={resume.portfolioUrl || ''}
              onChange={(e) => handleFieldChange('portfolioUrl', e.target.value)}
              placeholder="Portfolio / LinkedIn URL"
              className="bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-slate-100 outline-none focus:border-emerald-500"
            />
          </div>

          <div className="border-t border-slate-800 pt-4 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-extrabold uppercase tracking-wider text-emerald-400">
                📑 Reorderable Resume Sections
              </h3>
              <span className="text-[11px] text-slate-400">Use ⬆️ ⬇️ to reorder sections</span>
            </div>

            {sectionOrder.map((secKey, idx) => {
              const meta = sectionFieldMap[secKey];
              if (!meta) return null;
              return (
                <div key={secKey} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-slate-200">
                      {idx + 2}. {SECTION_LABELS[secKey]}
                    </span>
                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        onClick={() => moveSection(idx, -1)}
                        disabled={idx === 0}
                        className="px-2 py-0.5 text-xs bg-slate-900 border border-slate-700 rounded hover:bg-slate-800 disabled:opacity-30 cursor-pointer"
                      >
                        ⬆️
                      </button>
                      <button
                        type="button"
                        onClick={() => moveSection(idx, 1)}
                        disabled={idx === sectionOrder.length - 1}
                        className="px-2 py-0.5 text-xs bg-slate-900 border border-slate-700 rounded hover:bg-slate-800 disabled:opacity-30 cursor-pointer"
                      >
                        ⬇️
                      </button>
                    </div>
                  </div>
                  <textarea
                    rows={secKey === 'projects' || secKey === 'experience' ? 4 : 3}
                    value={resume[meta.field] || ''}
                    onChange={(e) => handleFieldChange(meta.field, e.target.value)}
                    placeholder={meta.placeholder}
                    className="w-full bg-slate-900 border border-slate-800 focus:border-emerald-500 rounded-xl p-3 text-xs text-slate-200 outline-none resize-y"
                  />
                </div>
              );
            })}
          </div>

          <div className="bg-amber-950/20 border border-amber-500/30 rounded-xl p-3 text-[11px] text-amber-300">
            ℹ️ {resume.dataIntegrityNote}
          </div>
        </div>

        {/* Right: Live Printable Resume Sheet Preview */}
        <div className="lg:col-span-6 sticky top-6">
          <div
            id="live-resume-sheet"
            className={`rounded-2xl p-8 shadow-2xl min-h-[750px] space-y-4 ${templateStyles[resume.selectedTemplate || 'modern']}`}
          >
            <div className="border-b-2 border-slate-300 pb-3">
              <h1 className="text-2xl font-black tracking-tight">{resume.fullName || username}</h1>
              <div className="meta text-xs text-slate-600 flex flex-wrap gap-x-3 gap-y-1 mt-1">
                {resume.email && <span>📧 {resume.email}</span>}
                {resume.phone && <span>📱 {resume.phone}</span>}
                {resume.location && <span>📍 {resume.location}</span>}
                {resume.githubUrl && <span>💻 {resume.githubUrl}</span>}
                {resume.portfolioUrl && <span>🌐 {resume.portfolioUrl}</span>}
              </div>
            </div>

            {sectionOrder.map((secKey) => {
              const meta = sectionFieldMap[secKey];
              const content = meta ? resume[meta.field] : '';
              if (!content || !content.trim()) return null;
              return (
                <div key={secKey} className="space-y-1">
                  <h2 className="text-xs font-extrabold uppercase tracking-wider text-slate-800 border-b border-slate-300 pb-1">
                    {SECTION_LABELS[secKey]}
                  </h2>
                  <p className="text-xs text-slate-800 whitespace-pre-wrap leading-relaxed">
                    {content}
                  </p>
                </div>
              );
            })}
          </div>
        </div>

      </div>
    </div>
  );
}
