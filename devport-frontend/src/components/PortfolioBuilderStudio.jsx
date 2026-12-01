import React, { useState, useEffect } from 'react';
 import PortfolioPdfAndAnalyticsStudio from './PortfolioPdfAndAnalyticsStudio';
 import PortfolioReposAndSocialsStudio from './PortfolioReposAndSocialsStudio';
   import PortfolioConnectAndSeoStudio from './PortfolioConnectAndSeoStudio';

const PORTFOLIO_THEMES = [
  { id: 'maang-dark', name: 'MAANG Dark', wrapper: 'bg-slate-950 text-slate-100 border-slate-800', card: 'bg-slate-900/90 border-slate-800', subtext: 'text-slate-400' },
  { id: 'cyberpunk-neon', name: 'Cyberpunk Neon', wrapper: 'bg-zinc-950 text-fuchsia-100 border-fuchsia-500/50', card: 'bg-zinc-900/90 border-cyan-500/40', subtext: 'text-cyan-300' },
  { id: 'minimal-light', name: 'Minimal Light', wrapper: 'bg-white text-slate-900 border-slate-200', card: 'bg-slate-50 border-slate-200', subtext: 'text-slate-600' },
  { id: 'modern-pro', name: 'Modern Professional', wrapper: 'bg-stone-50 text-stone-900 border-stone-300 font-sans', card: 'bg-white border-stone-200 shadow-sm', subtext: 'text-stone-600' },
  { id: 'dev-minimal', name: 'Developer Minimal', wrapper: 'bg-neutral-950 text-emerald-100 border-neutral-800 font-mono', card: 'bg-neutral-900 border-neutral-800', subtext: 'text-neutral-400' },
  { id: 'glassmorphism', name: 'Glassmorphism', wrapper: 'bg-gradient-to-br from-indigo-950 via-slate-900 to-purple-950 text-white border-white/20', card: 'bg-white/10 backdrop-blur-md border-white/20', subtext: 'text-indigo-200' },
  { id: 'corporate-blue', name: 'Corporate Blue', wrapper: 'bg-sky-950 text-sky-50 border-sky-800', card: 'bg-sky-900/60 border-sky-700/60', subtext: 'text-sky-300' },
  { id: 'gradient-portfolio', name: 'Gradient Portfolio', wrapper: 'bg-gradient-to-tr from-slate-950 via-purple-950 to-rose-950 text-white border-rose-500/30', card: 'bg-slate-950/70 border-rose-500/20', subtext: 'text-rose-200' },
];

const SECTION_META = {
  bio: '01. About Me / Professional Bio',
  skills: '02. Verified Technical Skills',
  languages: '03. Language Distribution',
  projects: '04. Featured Engineering Projects',
  resume: '05. Verified Resume & Credentials',
  contact: '06. Contact & Social Footer',
};

const ensureValidUrl = (raw) => {
  if (!raw || !raw.trim()) return '';
  const val = raw.trim();
  if (val.startsWith('http://') || val.startsWith('https://')) return val;
  if (val.startsWith('github.com')) return 'https://' + val.replace('github.com', '://github.com');
  return 'https://' + val;
};

export default function PortfolioBuilderStudio({ username, initialPublicMode = false }) {

  const [portfolio, setPortfolio] = useState(null);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [statusMsg, setStatusMsg] = useState('');
  const [fetchError, setFetchError] = useState('');
  const [copiedUrl, setCopiedUrl] = useState(false);

  // Theme & Layout States
  const [selectedTheme, setSelectedTheme] = useState('maang-dark');
  const [accentHex, setAccentHex] = useState('#10b981');
  const [profileLayout, setProfileLayout] = useState('classic-split');

  // Editable Profile Content States (Feature 33)
  const [displayName, setDisplayName] = useState('');
  const [tagline, setTagline] = useState('');
  const [customBio, setCustomBio] = useState('');
  const [selectedRepos, setSelectedRepos] = useState([]);
  const [sectionOrder, setSectionOrder] = useState(['bio', 'skills', 'languages', 'projects', 'resume', 'contact']);
  const [hiddenSections, setHiddenSections] = useState([]);
  const [draggedIdx, setDraggedIdx] = useState(null);

  // Contact & Social Links
  const [contactEmail, setContactEmail] = useState('');
  const [linkedinUrl, setLinkedinUrl] = useState('');
  const [twitterUrl, setTwitterUrl] = useState('');
  const [websiteUrl, setWebsiteUrl] = useState('');

  // Public Sharing & SEO States (Feature 34)
  const [customSlug, setCustomSlug] = useState('');
  const [publicVisible, setPublicVisible] = useState(true);
  const [seoTitle, setSeoTitle] = useState('');
  const [seoDescription, setSeoDescription] = useState('');
 const [publicPreviewMode, setPublicPreviewMode] = useState(initialPublicMode);


    useEffect(() => {
    if (!username) return;
    setLoading(true);
    fetch(`http://localhost:8086/api/v1/portfolio/${username}`)
      .then(async (res) => {
        const data = await res.json();
        if (!res.ok || data.error || !data.hero) {
          throw new Error(data.error || 'Failed to fetch portfolio payload');
        }
        setPortfolio(data);
        const cfg = data.config || {};
        setSelectedTheme(cfg.selectedTheme || 'maang-dark');
        setAccentHex(cfg.customAccentHex || '#10b981');
        setProfileLayout(cfg.profileLayout || 'classic-split');
        setDisplayName(cfg.customDisplayName || data.hero?.fullName || username);
        setTagline(cfg.heroTagline || '');
        setCustomBio(cfg.customBio || data.professionalBio || '');

        if (cfg.sectionOrderCsv) {
          setSectionOrder(cfg.sectionOrderCsv.split(',').map((s) => s.trim()).filter(Boolean));
        }
        if (cfg.hiddenSectionsCsv) {
          setHiddenSections(cfg.hiddenSectionsCsv.split(',').map((s) => s.trim()).filter(Boolean));
        }
        if (cfg.featuredReposCsv) {
          setSelectedRepos(cfg.featuredReposCsv.split(',').map((s) => s.trim()).filter(Boolean));
        } else {
          setSelectedRepos((data.featuredProjects || []).map((p) => p.name));
        }

        setContactEmail(cfg.contactEmail || '');
        setLinkedinUrl(cfg.linkedinUrl || '');
        setTwitterUrl(cfg.twitterUrl || '');
        setWebsiteUrl(cfg.websiteUrl || `https://github.com{username}`);
        setCustomSlug(cfg.customSlug || username.toLowerCase());
        setPublicVisible(cfg.publicVisible !== false);
        setSeoTitle(cfg.seoTitle || `${username} — Developer Portfolio`);
        setSeoDescription(cfg.seoDescription || '');
      })
      .catch((err) => {
        console.error('Portfolio fetch error:', err);
        setStatusMsg('⚠️ Backend sync note: ' + err.message + ' — Please ensure Spring Boot server on Port 8086 is running.');
      })
      .finally(() => setLoading(false));
  }, [username]);


  const handleSaveCustomization = async () => {
    if (!username) return;
    setSaving(true);
    setStatusMsg('');
    try {
      const res = await fetch(`http://localhost:8086/api/v1/portfolio/${username}/customize`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          selectedTheme,
          customAccentHex: accentHex,
          profileLayout,
          customDisplayName: displayName,
          heroTagline: tagline,
          customBio,
          featuredReposCsv: selectedRepos.join(','),
          sectionOrderCsv: sectionOrder.join(','),
          hiddenSectionsCsv: hiddenSections.join(','),
          contactEmail,
          linkedinUrl,
          twitterUrl,
          websiteUrl,
          customSlug,
          publicVisible,
          seoTitle,
          seoDescription,
        }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to save portfolio.');
      setPortfolio(data);
      setStatusMsg('✅ Portfolio customization, drag-and-drop layout & public slug saved to PostgreSQL!');
    } catch (err) {
      setStatusMsg('⚠️ ' + err.message);
    } finally {
      setSaving(false);
    }
  };

  // Drag & Drop Handlers (Feature 33)
  const handleDragStart = (idx) => setDraggedIdx(idx);
  const handleDragOver = (e) => e.preventDefault();
  const handleDrop = (targetIdx) => {
    if (draggedIdx === null || draggedIdx === targetIdx) return;
    const updated = [...sectionOrder];
    const [moved] = updated.splice(draggedIdx, 1);
    updated.splice(targetIdx, 0, moved);
    setSectionOrder(updated);
    setDraggedIdx(null);
  };

  const toggleSectionVisibility = (secKey) => {
    setHiddenSections((prev) =>
      prev.includes(secKey) ? prev.filter((k) => k !== secKey) : [...prev, secKey]
    );
  };

  const toggleRepoSelection = (repoName) => {
    setSelectedRepos((prev) =>
      prev.includes(repoName) ? prev.filter((r) => r !== repoName) : [...prev, repoName]
    );
  };

  const publicShareUrl = `${window.location.origin}/u/${customSlug || username}`;

  const handleCopyPublicLink = () => {
    navigator.clipboard.writeText(publicShareUrl);
    setCopiedUrl(true);
    setTimeout(() => setCopiedUrl(false), 2500);
  };
  if (loading) {
  return (
    <div className="bg-slate-900 border border-slate-800 rounded-3xl p-10 text-center text-xs text-slate-400 font-mono">
      ⏳ Loading Portfolio Customization & Publishing Studio...
    </div>
  );
}
if (!portfolio) {
  return (
    <div className="bg-rose-950/30 border border-rose-500/40 rounded-3xl p-8 text-center text-xs text-rose-300 space-y-2">
      <div className="font-bold">⚠️ Could not load portfolio from http://localhost:8086</div>
      <div>{statusMsg || 'Please check that your Spring Boot backend server is running on Port 8086.'}</div>
    </div>
  );
}


  const activeThemeObj = PORTFOLIO_THEMES.find((t) => t.id === selectedTheme) || PORTFOLIO_THEMES.at(0);
  const hero = portfolio.hero || {};
  const langEntries = Object.entries(portfolio.languageDistribution || {});
  const totalRepoLangs = langEntries.reduce((acc, [, count]) => acc + count, 0);

  const displayedProjects = (portfolio.allAvailableProjects || portfolio.featuredProjects || []).filter((p) =>
    selectedRepos.length === 0 ? true : selectedRepos.includes(p.name)
  );

  return (
    <div className="space-y-8">
      {/* Editor Controls (Hidden when viewing clean Public Visitor Preview Mode) */}
      {!publicPreviewMode && (
        <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
          <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
            <div>
              <div className="flex items-center gap-3">
                <span className="bg-cyan-500/20 text-cyan-400 border border-cyan-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                  Features 31–34 Studio
                </span>
                <h2 className="text-2xl font-extrabold text-white">Portfolio Customization & Public Sharing</h2>
              </div>
              <p className="text-xs text-slate-400 mt-1">
                Customize themes, layouts, bio, featured repos, drag-and-drop section order, and public SEO sharing link
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2.5">
              <button
                type="button"
                onClick={() => setPublicPreviewMode(true)}
                className="bg-slate-950 hover:bg-slate-800 border border-slate-700 text-cyan-300 font-bold text-xs px-4 py-2.5 rounded-xl cursor-pointer"
              >
                👁️ Preview as Public Visitor
              </button>
              <button
                type="button"
                onClick={handleSaveCustomization}
                disabled={saving}
                className="bg-gradient-to-r from-cyan-500 to-emerald-500 hover:opacity-90 text-slate-950 font-extrabold text-xs px-6 py-2.5 rounded-xl shadow-lg cursor-pointer"
              >
                {saving ? 'Saving...' : '💾 Save & Publish Portfolio'}
              </button>
            </div>
          </div>

          {statusMsg && (
            <div className="bg-slate-950 border border-emerald-500/30 text-emerald-300 text-xs px-4 py-2.5 rounded-xl">
              {statusMsg}
            </div>
          )}

          {/* 8 Themes & Profile Layout Switcher */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
            <div className="lg:col-span-8 space-y-2">
              <div className="text-[11px] font-bold uppercase tracking-wider text-slate-400">🎨 1. Select Theme (8 Presets)</div>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                {PORTFOLIO_THEMES.map((theme) => (
                  <button
                    key={theme.id}
                    type="button"
                    onClick={() => setSelectedTheme(theme.id)}
                    className={`px-3 py-2 rounded-xl text-xs font-bold border transition-all cursor-pointer ${
                      selectedTheme === theme.id
                        ? 'bg-cyan-500 text-slate-950 border-cyan-400 shadow-md'
                        : 'bg-slate-950 text-slate-300 border-slate-800 hover:border-slate-600'
                    }`}
                  >
                    {theme.name}
                  </button>
                ))}
              </div>
            </div>

            <div className="lg:col-span-4 space-y-2">
              <div className="text-[11px] font-bold uppercase tracking-wider text-slate-400">📐 2. Hero Profile Layout & Accent</div>
              <div className="flex gap-2">
                <select
                  value={profileLayout}
                  onChange={(e) => setProfileLayout(e.target.value)}
                  className="flex-grow bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white outline-none"
                >
                  <option value="classic-split">Layout: Classic Split</option>
                  <option value="centered-hero">Layout: Centered Executive</option>
                  <option value="compact-banner">Layout: Compact Banner</option>
                </select>
                <input
                  type="color"
                  value={accentHex}
                  onChange={(e) => setAccentHex(e.target.value)}
                  className="w-10 h-9 rounded-xl cursor-pointer bg-slate-950 border border-slate-800 p-1"
                  title="Custom Brand Accent"
                />
              </div>
            </div>
          </div>

          {/* Edit Name, Headline, Bio & Social Links (Feature 33) */}
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3 text-xs">
            <div className="font-bold text-cyan-400 uppercase tracking-wider">✏️ 3. Edit Profile Identity, Bio & Social Links</div>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              <input type="text" value={displayName} onChange={(e) => setDisplayName(e.target.value)} placeholder="Display Name" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none" />
              <input type="text" value={tagline} onChange={(e) => setTagline(e.target.value)} placeholder="Professional Headline" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none" />
              <input type="email" value={contactEmail} onChange={(e) => setContactEmail(e.target.value)} placeholder="Public Contact Email" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none" />
            </div>
            <textarea
              rows={2}
              value={customBio}
              onChange={(e) => setCustomBio(e.target.value)}
              placeholder="Edit your portfolio About Me bio..."
              className="w-full bg-slate-900 border border-slate-800 rounded-xl p-3 text-white outline-none"
            />
            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              <input type="text" value={linkedinUrl} onChange={(e) => setLinkedinUrl(e.target.value)} placeholder="LinkedIn URL" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2 text-white outline-none" />
              <input type="text" value={twitterUrl} onChange={(e) => setTwitterUrl(e.target.value)} placeholder="Twitter / X URL" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2 text-white outline-none" />
              <input type="text" value={websiteUrl} onChange={(e) => setWebsiteUrl(e.target.value)} placeholder="Personal Website URL" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2 text-white outline-none" />
            </div>
          </div>

          {/* Drag-and-Drop Section Reordering + Visibility Toggles & Featured Repo Picker */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 text-xs">
            {/* Drag & Drop Section Organizer */}
            <div className="lg:col-span-6 bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <div className="flex items-center justify-between">
                <span className="font-bold text-emerald-400 uppercase tracking-wider">🔀 4. Drag & Drop Section Order</span>
                <span className="text-[10px] text-slate-400">Drag rows to reorder • Toggle visibility</span>
              </div>
              <div className="space-y-2">
                {sectionOrder.map((secKey, idx) => {
                  const isHidden = hiddenSections.includes(secKey);
                  return (
                    <div
                      key={secKey}
                      draggable
                      onDragStart={() => handleDragStart(idx)}
                      onDragOver={handleDragOver}
                      onDrop={() => handleDrop(idx)}
                      className={`p-3 rounded-xl border flex items-center justify-between cursor-move transition-all ${
                        isHidden
                          ? 'bg-slate-900/40 border-slate-800/60 text-slate-500'
                          : 'bg-slate-900 border-slate-700 text-slate-100 hover:border-emerald-500/50'
                      }`}
                    >
                      <div className="flex items-center gap-2.5">
                        <span className="text-slate-500">⠿</span>
                        <span className="font-bold">{SECTION_META[secKey] || secKey}</span>
                      </div>
                      <button
                        type="button"
                        onClick={() => toggleSectionVisibility(secKey)}
                        className={`px-2.5 py-1 rounded-lg text-[10px] font-bold cursor-pointer ${
                          isHidden
                            ? 'bg-rose-500/15 text-rose-400 border border-rose-500/30'
                            : 'bg-emerald-500/15 text-emerald-400 border border-emerald-500/30'
                        }`}
                      >
                        {isHidden ? '🙈 Hidden' : '👁️ Visible'}
                      </button>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* Featured Repository Selector */}
            <div className="lg:col-span-6 bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
              <div className="flex items-center justify-between">
                <span className="font-bold text-purple-400 uppercase tracking-wider">📦 5. Select Featured Repositories</span>
                <span className="text-[10px] text-slate-400">{selectedRepos.length} selected</span>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-64 overflow-y-auto pr-1">
                {(portfolio.allAvailableProjects || []).map((repo) => {
                  const checked = selectedRepos.includes(repo.name);
                  return (
                    <label
                      key={repo.name}
                      className={`p-2.5 rounded-xl border flex items-center gap-2.5 cursor-pointer ${
                        checked ? 'bg-purple-500/15 border-purple-500/40 text-white' : 'bg-slate-900 border-slate-800 text-slate-400'
                      }`}
                    >
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={() => toggleRepoSelection(repo.name)}
                        className="accent-purple-500"
                      />
                      <span className="truncate font-semibold">{repo.name}</span>
                    </label>
                  );
                })}
              </div>
            </div>
          </div>

          {/* FEATURE 34: Public Portfolio Sharing, Custom Slug & SEO Social Card Preview */}
          <div className="bg-slate-950 border border-indigo-500/30 rounded-2xl p-5 space-y-4 text-xs">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-slate-800 pb-3">
              <div>
                <span className="font-bold text-indigo-400 uppercase tracking-wider">🌐 6. Public Portfolio Sharing & SEO Metadata</span>
                <p className="text-[11px] text-slate-400 mt-0.5">Claim your custom portfolio URL, control public/private visibility, and preview social cards</p>
              </div>
              <div className="flex flex-wrap items-center gap-3">
                <label className="flex items-center gap-2 bg-slate-900 border border-slate-700 px-3 py-1.5 rounded-xl cursor-pointer">
                  <input
                    type="checkbox"
                    checked={publicVisible}
                    onChange={(e) => setPublicVisible(e.target.checked)}
                    className="accent-emerald-500"
                  />
                  <span className="font-bold text-slate-200">{publicVisible ? '🟢 Publicly Accessible' : '🔒 Private Mode'}</span>
                </label>

                <button
                  type="button"
                  onClick={handleCopyPublicLink}
                  className="bg-indigo-500 hover:bg-indigo-400 text-white font-extrabold px-4 py-2 rounded-xl cursor-pointer"
                >
                  {copiedUrl ? '✅ Copied Public URL!' : '🔗 Copy Public Link'}
                </button>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              <div className="flex items-center bg-slate-900 border border-slate-800 rounded-xl px-3 py-2">
                <span className="text-slate-500 font-mono">/u/</span>
                <input
                  type="text"
                  value={customSlug}
                  onChange={(e) => setCustomSlug(e.target.value)}
                  placeholder="custom-slug"
                  className="bg-transparent text-cyan-300 font-mono font-bold outline-none w-full ml-1"
                />
              </div>
              <input
                type="text"
                value={seoTitle}
                onChange={(e) => setSeoTitle(e.target.value)}
                placeholder="SEO Page Title"
                className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2 text-white outline-none"
              />
              <input
                type="text"
                value={seoDescription}
                onChange={(e) => setSeoDescription(e.target.value)}
                placeholder="SEO Meta Description for Google / LinkedIn"
                className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2 text-white outline-none"
              />
            </div>

            {/* Social Sharing OpenGraph Preview Card */}
            <div className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex flex-col sm:flex-row items-center gap-4">
              <img src={hero.avatarUrl} alt={displayName} className="w-14 h-14 rounded-xl object-cover border border-slate-700" />
              <div className="space-y-1">
                <div className="text-[10px] font-mono text-indigo-400 uppercase">Social Sharing Link Preview • {publicShareUrl}</div>
                <div className="font-extrabold text-sm text-white">{seoTitle || `${displayName} — Software Engineer`}</div>
                <div className="text-[11px] text-slate-400 line-clamp-1">{seoDescription || customBio}</div>
              </div>
            </div>
          </div>
        </section>
      )}

      {/* Visitor Preview Exit Bar */}
      {publicPreviewMode && (
        <div className="bg-indigo-600 text-white px-5 py-3 rounded-2xl flex items-center justify-between text-xs font-bold shadow-lg">
          <span>👁️ Viewing Live Public Portfolio ({publicShareUrl}) • Visibility: {publicVisible ? 'PUBLIC' : 'PRIVATE'}</span>
          <button
            type="button"
            onClick={() => setPublicPreviewMode(false)}
            className="bg-slate-950 text-white px-4 py-1.5 rounded-xl cursor-pointer"
          >
            ✏️ Back to Customization Editor
          </button>
        </div>
      )}

      {/* LIVE DYNAMIC PORTFOLIO RENDERER */}
      <div className={`rounded-3xl border-2 p-8 md:p-10 shadow-2xl space-y-10 transition-all duration-300 ${activeThemeObj.wrapper}`}>
        <header
          className={`border-b border-current/10 pb-8 flex gap-6 ${
            profileLayout === 'centered-hero'
              ? 'flex-col items-center text-center'
              : 'flex-col md:flex-row items-center justify-between'
          }`}
        >
          <div className={`flex items-center gap-5 ${profileLayout === 'centered-hero' ? 'flex-col text-center' : 'flex-col sm:flex-row text-center sm:text-left'}`}>
            <img
              src={hero.avatarUrl}
              alt={displayName}
              style={{ borderColor: accentHex }}
              className="w-24 h-24 rounded-full border-4 object-cover shadow-lg"
            />
            <div>
              <h1 className="text-3xl font-black tracking-tight">{displayName}</h1>
              <p className="text-sm font-semibold mt-1" style={{ color: accentHex }}>{tagline}</p>
              <p className={`text-xs mt-1 ${activeThemeObj.subtext}`}>📍 {hero.location} • @{hero.githubUsername}</p>
            </div>
          </div>

          <div className="grid grid-cols-3 gap-3 text-center shrink-0">
            <div className={`p-3.5 rounded-2xl border ${activeThemeObj.card}`}>
              <div className="text-xl font-black" style={{ color: accentHex }}>{hero.publicReposCount}</div>
              <div className={`text-[10px] uppercase font-bold ${activeThemeObj.subtext}`}>Repositories</div>
            </div>
            <div className={`p-3.5 rounded-2xl border ${activeThemeObj.card}`}>
              <div className="text-xl font-black" style={{ color: accentHex }}>{hero.totalStars}</div>
              <div className={`text-[10px] uppercase font-bold ${activeThemeObj.subtext}`}>Total Stars</div>
            </div>
            <div className={`p-3.5 rounded-2xl border ${activeThemeObj.card}`}>
              <div className="text-xl font-black" style={{ color: accentHex }}>{hero.healthScore}/100</div>
              <div className={`text-[10px] uppercase font-bold ${activeThemeObj.subtext}`}>Health Score</div>
            </div>
          </div>
        </header>

        {sectionOrder.map((secKey) => {
          if (hiddenSections.includes(secKey)) return null;

          if (secKey === 'bio') {
            return (
              <section key="bio" className="space-y-2">
                <h3 className="text-xs font-extrabold uppercase tracking-widest" style={{ color: accentHex }}>About Me</h3>
                <p className="text-sm leading-relaxed opacity-90">{customBio}</p>
              </section>
            );
          }

          if (secKey === 'skills') {
            return (
              <section key="skills" className={`p-6 rounded-2xl border space-y-4 ${activeThemeObj.card}`}>
                <h3 className="text-xs font-extrabold uppercase tracking-widest" style={{ color: accentHex }}>Verified Technical Skills</h3>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                  {(portfolio.skills || []).map((sk, idx) => (
                    <div key={idx} className="p-3 rounded-xl border border-current/10">
                      <div className="text-xs font-extrabold">{sk.name}</div>
                      <div className="text-[11px] font-mono mt-0.5" style={{ color: accentHex }}>{sk.score}/100 • {sk.level}</div>
                    </div>
                  ))}
                </div>
              </section>
            );
          }

          if (secKey === 'languages') {
            return (
              <section key="languages" className={`p-6 rounded-2xl border space-y-4 ${activeThemeObj.card}`}>
                <h3 className="text-xs font-extrabold uppercase tracking-widest" style={{ color: accentHex }}>Language Distribution</h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  {langEntries.map(([lang, count]) => {
                    const pct = totalRepoLangs !== 0 ? Math.round((count / totalRepoLangs) * 100) : 0;
                    return (
                      <div key={lang} className="space-y-1 text-xs">
                        <div className="flex justify-between font-bold">
                          <span>{lang}</span>
                          <span>{pct}%</span>
                        </div>
                        <div className="w-full h-2 rounded-full bg-current/10 overflow-hidden">
                          <div style={{ width: `${pct}%`, backgroundColor: accentHex }} className="h-full rounded-full" />
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>
            );
          }

          if (secKey === 'projects') {
            return (
              <section key="projects" className="space-y-4">
                <h3 className="text-xs font-extrabold uppercase tracking-widest" style={{ color: accentHex }}>Featured Engineering Projects</h3>
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                  {displayedProjects.map((proj, idx) => (
                    <div key={idx} className={`p-5 rounded-2xl border flex flex-col justify-between space-y-3 ${activeThemeObj.card}`}>
                      <div>
                        <div className="flex items-center justify-between gap-2">
                          <h4 className="font-extrabold text-sm">{proj.name}</h4>
                          <span className="text-[11px] font-mono" style={{ color: accentHex }}>⭐ {proj.stars}</span>
                        </div>
                        <p className={`text-xs mt-1.5 line-clamp-3 ${activeThemeObj.subtext}`}>{proj.description}</p>
                      </div>
                      <div className="pt-2 border-t border-current/10 flex items-center justify-between text-xs">
                        <span className="font-mono text-[11px] opacity-80">{proj.language}</span>
                        <a href={ensureValidUrl(proj.htmlUrl)} target="_blank" rel="noreferrer" style={{ color: accentHex }} className="font-bold hover:underline">
                          Source Code ↗
                        </a>
                      </div>
                    </div>
                  ))}
                </div>
              </section>
            );
          }

          if (secKey === 'resume' && portfolio.resume) {
            return (
              <section key="resume" className={`p-6 rounded-2xl border space-y-3 ${activeThemeObj.card}`}>
                <h3 className="text-xs font-extrabold uppercase tracking-widest" style={{ color: accentHex }}>Verified Resume & Credentials</h3>
                <p className="text-xs leading-relaxed opacity-90">{portfolio.resume.professionalSummary}</p>
              </section>
            );
          }

          if (secKey === 'contact') {
            return (
              <footer key="contact" className="border-t border-current/10 pt-6 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs">
                <div>
                  <span className="font-extrabold">📬 Contact: </span>
                  <span>{contactEmail || `${hero.githubUsername}@github.dev`}</span>
                </div>
                <div className="flex flex-wrap items-center gap-4 font-bold" style={{ color: accentHex }}>
                  <a href={`https://github.com{hero.githubUsername}`} target="_blank" rel="noreferrer" className="hover:underline">GitHub ↗</a>
                  {linkedinUrl && <a href={ensureValidUrl(linkedinUrl)} target="_blank" rel="noreferrer" className="hover:underline">LinkedIn ↗</a>}
                  {twitterUrl && <a href={ensureValidUrl(twitterUrl)} target="_blank" rel="noreferrer" className="hover:underline">Twitter / X ↗</a>}
                  {websiteUrl && <a href={ensureValidUrl(websiteUrl)} target="_blank" rel="noreferrer" className="hover:underline">Website ↗</a>}
                </div>
              </footer>
            );
          }

          return null;
        })}
      </div>
         {/* FEATURES 35 & 36: Vector Selectable-Text ATS PDF Export & Cookieless Analytics */}
   {!publicPreviewMode && (
     <PortfolioPdfAndAnalyticsStudio username={username} portfolioData={portfolio} />
   )}

      {/* FEATURES 37 & 38: Featured Repository Manager & Social/Coding Links Hub */}
   {!publicPreviewMode && (
     <PortfolioReposAndSocialsStudio username={username} />
   )}
 
      {/* FEATURES 39 & 40: Contact & Recruiter Connect + SEO, Sitemap & Performance */}
   {!publicPreviewMode && (
     <PortfolioConnectAndSeoStudio username={username} />
   )}


    </div>
  );
}
