import React, { useState, useEffect } from 'react';

const AVAILABILITY_OPTIONS = [
  'Open to Opportunities',
  'Available for Internships',
  'Available for Freelance',
  'Not Currently Available',
];

export default function PortfolioConnectAndSeoStudio({ username }) {
  const [stateData, setStateData] = useState(null);
  const [saving, setSaving] = useState(false);
  const [toastMsg, setToastMsg] = useState('');

  // Feature 39: Availability & Privacy Governance States
  const [availabilityStatus, setAvailabilityStatus] = useState('Open to Opportunities');
  const [showPublicEmail, setShowPublicEmail] = useState(true);
  const [allowContactForm, setAllowContactForm] = useState(true);
  const [allowResumeDownload, setAllowResumeDownload] = useState(true);
  const [publicEmail, setPublicEmail] = useState('');
  const [linkedinUrl, setLinkedinUrl] = useState('');

  // Recruiter Contact Form States (Live Interactive Tester)
  const [senderName, setSenderName] = useState('');
  const [senderEmail, setSenderEmail] = useState('');
  const [companyOrOrg, setCompanyOrOrg] = useState('');
  const [opportunityType, setOpportunityType] = useState('Full-Time Role');
  const [messageBody, setMessageBody] = useState('');
  const [inquiryError, setInquiryError] = useState('');

  // Feature 40: SEO & Performance States
  const [seoTitle, setSeoTitle] = useState('');
  const [seoDescription, setSeoDescription] = useState('');
  const [ogPreviewImageUrl, setOgPreviewImageUrl] = useState('');
  const [allowSearchIndexing, setAllowSearchIndexing] = useState(true);
  const [pageLoadMs, setPageLoadMs] = useState(0);

  const hydrateFromPayload = (data) => {
    setStateData(data);
    const gov = data.governance || {};
    setAvailabilityStatus(gov.availabilityStatus || 'Open to Opportunities');
    setShowPublicEmail(gov.showPublicEmail !== false);
    setAllowContactForm(gov.allowContactForm !== false);
    setAllowResumeDownload(gov.allowResumeDownload !== false);
    setPublicEmail(gov.publicEmail || '');
    setLinkedinUrl(gov.linkedinUrl || '');
    setSeoTitle(gov.seoTitle || '');
    setSeoDescription(gov.seoDescription || '');
    setOgPreviewImageUrl(gov.ogPreviewImageUrl || '');
    setAllowSearchIndexing(gov.allowSearchIndexing !== false);
  };

  useEffect(() => {
    if (!username) return;
    const t0 = performance.now();
    fetch(`http://localhost:8086/api/v1/portfolio/connect/${username}`)
      .then((res) => res.json())
      .then((data) => {
        hydrateFromPayload(data);
        setPageLoadMs(Math.max(12, Math.round(performance.now() - t0)));
      })
      .catch((err) => console.error('Connect & SEO fetch error:', err));
  }, [username]);

  const handleSaveSettings = async () => {
    setSaving(true);
    setToastMsg('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/portfolio/connect/${username}/settings`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          availabilityStatus,
          showPublicEmail,
          allowContactForm,
          allowResumeDownload,
          publicEmail,
          linkedinUrl,
          seoTitle,
          seoDescription,
          ogPreviewImageUrl,
          allowSearchIndexing,
        }),
      });
      if (res.ok) {
        hydrateFromPayload(await res.json());
        setToastMsg('✅ Availability governance, contact privacy & SEO indexing settings saved!');
      }
    } finally {
      setSaving(false);
    }
  };

  const handleSendInquiry = async (e) => {
    e.preventDefault();
    setInquiryError('');
    if (!senderName.trim() || !messageBody.trim()) return;

    const res = await fetch(`http://localhost:8086/api/v1/portfolio/connect/${username}/inquiry`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        senderName,
        senderEmail,
        companyOrOrg,
        opportunityType,
        messageBody,
      }),
    });
    const data = await res.json();
    if (!res.ok) {
      setInquiryError('⚠️ ' + (data.error || 'Could not send inquiry.'));
      return;
    }
    hydrateFromPayload(data);
    setSenderName('');
    setSenderEmail('');
    setCompanyOrOrg('');
    setMessageBody('');
    setToastMsg('📩 Recruiter inquiry delivered to developer inbox!');
  };

  const handleMarkRead = async (inqId) => {
    const res = await fetch(`http://localhost:8086/api/v1/portfolio/connect/${username}/inquiry/${inqId}/read`, {
      method: 'POST',
    });
    if (res.ok) hydrateFromPayload(await res.json());
  };

  if (!stateData) return null;

  const inquiries = stateData.inquiries || [];
  const sitemapUrl = `http://localhost:8086/api/v1/portfolio/connect/sitemap.xml?origin=${encodeURIComponent(window.location.origin)}`;

  return (
    <div className="space-y-8">
      {/* FEATURE 39: Contact & Recruiter Connect with Availability Governance */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                Availability & Privacy Governance
              </span>
              <h2 className="text-2xl font-extrabold text-white">Contact & Recruiter Connect</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Control your hiring availability badge, public contact privacy toggles, and incoming recruiter inquiries
            </p>
          </div>

          <button
            type="button"
            onClick={handleSaveSettings}
            disabled={saving}
            className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold text-xs px-5 py-2.5 rounded-xl cursor-pointer self-start"
          >
            {saving ? 'Saving...' : '💾 Save Availability & SEO Settings'}
          </button>
        </div>

        {toastMsg && (
          <div className="bg-slate-950 border border-emerald-500/30 text-emerald-300 text-xs px-4 py-2.5 rounded-xl">
            {toastMsg}
          </div>
        )}

        {/* Availability Status & Privacy Controls */}
        <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-4 text-xs">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            <div>
              <label className="block text-[10px] font-bold uppercase text-emerald-400 mb-1">Career Availability Status</label>
              <select
                value={availabilityStatus}
                onChange={(e) => setAvailabilityStatus(e.target.value)}
                className="w-full bg-slate-900 border border-slate-700 rounded-xl px-3.5 py-2.5 text-white font-bold outline-none"
              >
                {AVAILABILITY_OPTIONS.map((opt) => (
                  <option key={opt} value={opt}>{opt}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-400 mb-1">Professional Contact Email</label>
              <input
                type="email"
                value={publicEmail}
                onChange={(e) => setPublicEmail(e.target.value)}
                className="w-full bg-slate-900 border border-slate-700 rounded-xl px-3.5 py-2.5 text-white outline-none"
              />
            </div>
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-400 mb-1">LinkedIn Connect URL</label>
              <input
                type="text"
                value={linkedinUrl}
                onChange={(e) => setLinkedinUrl(e.target.value)}
                className="w-full bg-slate-900 border border-slate-700 rounded-xl px-3.5 py-2.5 text-white outline-none"
              />
            </div>
          </div>

          <div className="flex flex-wrap gap-3 pt-1">
            <label className="flex items-center gap-2 bg-slate-900 border border-slate-800 px-3.5 py-2 rounded-xl cursor-pointer">
              <input type="checkbox" checked={showPublicEmail} onChange={(e) => setShowPublicEmail(e.target.checked)} className="accent-emerald-500" />
              <span className="text-slate-200 font-semibold">Show Public Email on Portfolio</span>
            </label>
            <label className="flex items-center gap-2 bg-slate-900 border border-slate-800 px-3.5 py-2 rounded-xl cursor-pointer">
              <input type="checkbox" checked={allowContactForm} onChange={(e) => setAllowContactForm(e.target.checked)} className="accent-cyan-500" />
              <span className="text-slate-200 font-semibold">Enable Direct Recruiter Contact Form</span>
            </label>
            <label className="flex items-center gap-2 bg-slate-900 border border-slate-800 px-3.5 py-2 rounded-xl cursor-pointer">
              <input type="checkbox" checked={allowResumeDownload} onChange={(e) => setAllowResumeDownload(e.target.checked)} className="accent-indigo-500" />
              <span className="text-slate-200 font-semibold">Allow Public ATS Resume Download</span>
            </label>
          </div>
        </div>

        {/* Split: Public Recruiter Inquiry Form & Developer Private Inbox */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 text-xs">
          {/* Left: Recruiter Inquiry Contact Form */}
          <form onSubmit={handleSendInquiry} className="lg:col-span-6 bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
            <div className="flex items-center justify-between">
              <span className="font-bold text-cyan-400 uppercase tracking-wider">✉️ Public Recruiter Inquiry Form</span>
              <span className="text-[10px] font-bold px-2 py-0.5 rounded bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">
                {availabilityStatus}
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              <input type="text" required value={senderName} onChange={(e) => setSenderName(e.target.value)} placeholder="Recruiter / Sender Name" className="bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none" />
              <input type="email" required value={senderEmail} onChange={(e) => setSenderEmail(e.target.value)} placeholder="Work Email" className="bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none" />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              <input type="text" value={companyOrOrg} onChange={(e) => setCompanyOrOrg(e.target.value)} placeholder="Company / Organization" className="bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none" />
              <select value={opportunityType} onChange={(e) => setOpportunityType(e.target.value)} className="bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none">
                <option value="Full-Time Role">Full-Time Engineering Role</option>
                <option value="Software Internship">Software Engineering Internship</option>
                <option value="Freelance / Consulting">Freelance / Contract Project</option>
                <option value="Technical Collaboration">Technical Collaboration</option>
              </select>
            </div>

            <textarea
              rows={3}
              required
              value={messageBody}
              onChange={(e) => setMessageBody(e.target.value)}
              placeholder="Write your hiring inquiry or role details..."
              className="w-full bg-slate-900 border border-slate-800 rounded-xl p-3 text-white outline-none"
            />

            {inquiryError && <div className="text-rose-400 text-[11px]">{inquiryError}</div>}

            <div className="flex items-center justify-between pt-1">
              <div className="flex items-center gap-3 text-[11px]">
                {showPublicEmail && publicEmail && <span className="text-slate-400">📧 {publicEmail}</span>}
                {linkedinUrl && (
                  <a href={linkedinUrl} target="_blank" rel="noreferrer" className="text-cyan-400 hover:underline font-bold">
                    LinkedIn ↗
                  </a>
                )}
              </div>
              <button type="submit" className="bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-extrabold px-5 py-2 rounded-xl cursor-pointer">
                🚀 Send Recruiter Inquiry
              </button>
            </div>
          </form>

          {/* Right: Developer Recruiter Inquiry Inbox */}
          <div className="lg:col-span-6 bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
            <h3 className="font-bold uppercase tracking-wider text-indigo-400">
              📥 Developer Recruiter Inbox ({inquiries.length})
            </h3>
            {inquiries.length !== 0 ? (
              <div className="space-y-2.5 max-h-72 overflow-y-auto pr-1">
                {inquiries.map((inq) => (
                  <div key={inq.id} className="bg-slate-900 border border-slate-800 p-3.5 rounded-xl space-y-1.5">
                    <div className="flex items-center justify-between gap-2">
                      <div>
                        <span className="font-extrabold text-white">{inq.senderName}</span>{' '}
                        <span className="text-cyan-400">({inq.companyOrOrg})</span>
                      </div>
                      {inq.status === 'NEW' ? (
                        <button
                          onClick={() => handleMarkRead(inq.id)}
                          className="text-[10px] font-bold bg-emerald-500/20 text-emerald-300 border border-emerald-500/40 px-2 py-0.5 rounded cursor-pointer"
                        >
                          NEW • Mark Read
                        </button>
                      ) : (
                        <span className="text-[10px] text-slate-500 font-mono">READ</span>
                      )}
                    </div>
                    <div className="text-[11px] text-amber-300 font-semibold">Role: {inq.opportunityType} • {inq.senderEmail}</div>
                    <p className="text-slate-300 leading-relaxed">{inq.messageBody}</p>
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-slate-500 italic">No recruiter inquiries yet. Test the contact form on the left!</p>
            )}
          </div>
        </div>
      </section>

      {/* FEATURE 40: SEO, OpenGraph Preview, XML Sitemap & Performance Optimization */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-purple-500/20 text-purple-400 border border-purple-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                SEO Score: {stateData.seoReadinessScore}/100
              </span>
              <h2 className="text-2xl font-extrabold text-white">SEO, Sitemap & Portfolio Performance</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Optimize LinkedIn/Twitter Open Graph rich cards, search engine indexing directives, dynamic XML sitemaps, and lazy-loaded assets
            </p>
          </div>
          <a
            href={sitemapUrl}
            target="_blank"
            rel="noreferrer"
            className="bg-purple-500/20 hover:bg-purple-500 hover:text-white border border-purple-500/40 text-purple-300 font-extrabold text-xs px-4 py-2.5 rounded-xl self-start"
          >
            🗺️ Open Live XML Sitemap ↗
          </a>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 text-xs">
          {/* Left: SEO Metadata & Search Indexing Controls */}
          <div className="lg:col-span-6 bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
            <div className="font-bold text-purple-400 uppercase tracking-wider">🔍 Search Engine & Open Graph Metadata</div>
            <input
              type="text"
              value={seoTitle}
              onChange={(e) => setSeoTitle(e.target.value)}
              placeholder="SEO Meta Title (e.g., Ghausiya Ansari — Full Stack Software Engineer)"
              className="w-full bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none"
            />
            <textarea
              rows={2}
              value={seoDescription}
              onChange={(e) => setSeoDescription(e.target.value)}
              placeholder="Meta Description shown on Google & LinkedIn shares..."
              className="w-full bg-slate-900 border border-slate-800 rounded-xl p-3 text-white outline-none"
            />
            <input
              type="text"
              value={ogPreviewImageUrl}
              onChange={(e) => setOgPreviewImageUrl(e.target.value)}
              placeholder="Open Graph Preview Image URL"
              className="w-full bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2 text-white outline-none"
            />
            <div className="flex items-center justify-between pt-1">
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={allowSearchIndexing}
                  onChange={(e) => setAllowSearchIndexing(e.target.checked)}
                  className="accent-purple-500"
                />
                <span className="font-bold text-slate-200">Allow Google / Search Engine Indexing</span>
              </label>
              <span className="font-mono text-[11px] text-cyan-400">robots: {stateData.robotsMetaTag}</span>
            </div>
          </div>

          {/* Right: LinkedIn Social Share Card & Performance Metrics */}
          <div className="lg:col-span-6 space-y-4">
            <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-3">
              <div className="text-[10px] font-bold uppercase tracking-wider text-cyan-400">
                💼 LinkedIn / Social Media Share Rich Preview
              </div>
              <div className="bg-slate-900 border border-slate-700 rounded-xl overflow-hidden flex items-center gap-4 p-3.5">
                <img
                  src={ogPreviewImageUrl || `https://github.com{username}.png`}
                  alt={seoTitle}
                  loading="lazy"
                  decoding="async"
                  className="w-16 h-16 rounded-xl object-cover border border-slate-700 shrink-0"
                />
                <div className="min-w-0 space-y-1">
                  <div className="text-[10px] font-mono text-slate-400 truncate">
                    {window.location.origin}/u/{username.toLowerCase()}
                  </div>
                  <div className="font-extrabold text-sm text-white truncate">{seoTitle || `${username} — Software Engineer`}</div>
                  <div className="text-[11px] text-slate-400 line-clamp-2">{seoDescription}</div>
                </div>
              </div>
            </div>

            {/* Performance & Lazy-Loading Telemetry Strip */}
            <div className="grid grid-cols-3 gap-3 text-center">
              <div className="bg-slate-950 border border-slate-800 p-3 rounded-xl">
                <div className="text-lg font-black text-emerald-400">{pageLoadMs} ms</div>
                <div className="text-[10px] text-slate-400 uppercase">API Load Speed</div>
              </div>
              <div className="bg-slate-950 border border-slate-800 p-3 rounded-xl">
                <div className="text-lg font-black text-cyan-400">Lazy</div>
                <div className="text-[10px] text-slate-400 uppercase">Image Loading</div>
              </div>
              <div className="bg-slate-950 border border-slate-800 p-3 rounded-xl">
                <div className="text-lg font-black text-purple-400">{stateData.seoReadinessScore}/100</div>
                <div className="text-[10px] text-slate-400 uppercase">SEO Audit Score</div>
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
