import React, { useState, useEffect } from 'react';

const SUPPORTED_PLATFORMS = [
  { id: 'GitHub', icon: '🐙', placeholder: 'https://github.com' },
  { id: 'LinkedIn', icon: '💼', placeholder: 'https://linkedin.com' },
  { id: 'Personal Website', icon: '🌐', placeholder: 'https://yourportfolio.dev' },
  { id: 'LeetCode', icon: '🧩', placeholder: 'https://leetcode.com' },
  { id: 'CodeChef', icon: '👨‍🍳', placeholder: 'https://codechef.com' },
  { id: 'HackerRank', icon: '🟩', placeholder: 'https://hackerrank.com' },
  { id: 'Stack Overflow', icon: '📚', placeholder: 'https://stackoverflow.com' },
  { id: 'Medium', icon: '✍️', placeholder: 'https://medium.com' },
];

export default function PortfolioReposAndSocialsStudio({ username }) {
  // Feature 37 States
  const [managedRepos, setManagedRepos] = useState([]);
  const [availableToAdd, setAvailableToAdd] = useState([]);
  const [repoToAdd, setRepoToAdd] = useState('');
  const [repoStatusMsg, setRepoStatusMsg] = useState('');

  // Feature 38 States
  const [socialLinks, setSocialLinks] = useState([]);
  const [newPlatform, setNewPlatform] = useState('LeetCode');
  const [newLabel, setNewLabel] = useState('');
  const [newUrl, setNewUrl] = useState('');
  const [socialError, setSocialError] = useState('');
  const [socialSuccess, setSocialSuccess] = useState('');

  useEffect(() => {
    if (!username) return;
    fetch(`http://localhost:8086/api/v1/portfolio/assets/${username}`)
      .then((res) => res.json())
      .then((data) => {
        setManagedRepos(data.managedRepos || []);
        setAvailableToAdd(data.availableToAdd || []);
        setSocialLinks(data.socialLinks || []);
        if (data.availableToAdd && data.availableToAdd.length !== 0) {
          setRepoToAdd(data.availableToAdd.at(0).name);
        }
      })
      .catch((err) => console.error('Assets fetch error:', err));
  }, [username]);

  // Feature 37 Actions: Add, Remove, Pin, Hide, Reorder
  const handleAddRepository = () => {
    if (!repoToAdd) return;
    const found = availableToAdd.find((r) => r.name === repoToAdd);
    if (!found) return;
    const nextManaged = [...managedRepos, { ...found, pinned: false, hidden: false }];
    const nextAvail = availableToAdd.filter((r) => r.name !== repoToAdd);
    setManagedRepos(nextManaged);
    setAvailableToAdd(nextAvail);
    setRepoToAdd(nextAvail.length !== 0 ? nextAvail.at(0).name : '');
  };

  const handleRemoveRepository = (repoObj) => {
    setManagedRepos((prev) => prev.filter((r) => r.name !== repoObj.name));
    setAvailableToAdd((prev) => [...prev, repoObj]);
    if (!repoToAdd) setRepoToAdd(repoObj.name);
  };

  const togglePinRepo = (idx) => {
    const updated = [...managedRepos];
    updated[idx] = { ...updated[idx], pinned: !updated[idx].pinned };
    updated.sort((a, b) => Number(Boolean(b.pinned)) - Number(Boolean(a.pinned)));
    setManagedRepos(updated);
  };

  const toggleHideRepo = (idx) => {
    const updated = [...managedRepos];
    updated[idx] = { ...updated[idx], hidden: !updated[idx].hidden };
    setManagedRepos(updated);
  };

  const moveRepo = (idx, direction) => {
    const target = idx + direction;
    if (target < 0 || target >= managedRepos.length) return;
    const updated = [...managedRepos];
    const [moved] = updated.splice(idx, 1);
    updated.splice(target, 0, moved);
    setManagedRepos(updated);
  };

  const handleSaveRepositories = async () => {
    setRepoStatusMsg('');
    const res = await fetch(`http://localhost:8086/api/v1/portfolio/assets/${username}/repositories`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ repositories: managedRepos }),
    });
    if (res.ok) {
      const data = await res.json();
      setManagedRepos(data.managedRepos || []);
      setAvailableToAdd(data.availableToAdd || []);
      setRepoStatusMsg('✅ Featured repositories, pin priority & visibility saved!');
    }
  };

  // Feature 38 Actions: Validate, Add, Toggle Visibility, Save Social Links
  const handleAddSocialLink = (e) => {
    e.preventDefault();
    setSocialError('');
    if (!newUrl.trim()) return;

    const cleanUrl = newUrl.trim().startsWith('http') ? newUrl.trim() : `https://${newUrl.trim()}`;
    try {
      const parsed = new URL(cleanUrl);
      if (!parsed.hostname.includes('.')) throw new Error('Invalid domain');
    } catch {
      setSocialError(`⚠️ Invalid URL for ${newPlatform}. Please enter a valid link (e.g., https://leetcode.com).`);
      return;
    }

    const updated = [
      ...socialLinks,
      {
        platform: newPlatform,
        label: newLabel.trim() || newPlatform,
        url: cleanUrl,
        visible: true,
      },
    ];
    setSocialLinks(updated);
    setNewLabel('');
    setNewUrl('');
  };

  const toggleSocialVisibility = (idx) => {
    const updated = [...socialLinks];
    updated[idx] = { ...updated[idx], visible: !updated[idx].visible };
    setSocialLinks(updated);
  };

  const removeSocialLink = (idx) => {
    setSocialLinks((prev) => prev.filter((_, i) => i !== idx));
  };

  const handleSaveSocialLinks = async () => {
    setSocialError('');
    setSocialSuccess('');
    const res = await fetch(`http://localhost:8086/api/v1/portfolio/assets/${username}/social-links`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ socialLinks }),
    });
    const data = await res.json();
    if (!res.ok) {
      setSocialError('⚠️ ' + (data.error || 'Validation failed.'));
      return;
    }
    setSocialLinks(data.socialLinks || []);
    setSocialSuccess('✅ Social & competitive coding profiles validated and saved!');
  };

  const getPlatformIcon = (platformName) => {
    const found = SUPPORTED_PLATFORMS.find((p) => p.id.toLowerCase() === String(platformName).toLowerCase());
    return found ? found.icon : '🔗';
  };
  const visibleReposCount = managedRepos.filter((r) => !r.hidden).length;

  return (
    <div className="space-y-8">
      {/* FEATURE 37: Featured Repository Manager */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                Curated Showcase ({visibleReposCount} Publicly Visible)
              </span>
              <h2 className="text-2xl font-extrabold text-white">Featured Repository Manager</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Add or remove repositories, pin flagship projects to the top, reorder display priority, and hide incomplete WIP repos
            </p>
          </div>

          <button
            type="button"
            onClick={handleSaveRepositories}
            className="bg-amber-500 hover:bg-amber-400 text-slate-950 font-extrabold text-xs px-5 py-2.5 rounded-xl cursor-pointer self-start"
          >
            💾 Save Repository Showcase
          </button>
        </div>

        {/* Add Repository Selector Bar */}
        {availableToAdd.length !== 0 && (
          <div className="flex flex-col sm:flex-row gap-3 bg-slate-950 border border-slate-800 p-4 rounded-2xl text-xs">
            <select
              value={repoToAdd}
              onChange={(e) => setRepoToAdd(e.target.value)}
              className="flex-grow bg-slate-900 border border-slate-700 rounded-xl px-3.5 py-2.5 text-white outline-none"
            >
              {availableToAdd.map((r) => (
                <option key={r.name} value={r.name}>
                  {r.name} ({r.language} • ⭐ {r.stars})
                </option>
              ))}
            </select>
            <button
              type="button"
              onClick={handleAddRepository}
              className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold px-5 py-2.5 rounded-xl cursor-pointer shrink-0"
            >
              ➕ Add to Showcase
            </button>
          </div>
        )}

        {repoStatusMsg && (
          <div className="bg-slate-950 border border-emerald-500/30 text-emerald-300 text-xs px-4 py-2.5 rounded-xl">
            {repoStatusMsg}
          </div>
        )}

        {/* Managed Repositories List with Pin, Reorder, Hide & Remove */}
        <div className="space-y-2.5">
          {managedRepos.map((repo, idx) => (
            <div
              key={repo.name}
              className={`p-4 rounded-2xl border flex flex-col md:flex-row md:items-center justify-between gap-3 transition-all ${
                repo.hidden
                  ? 'bg-slate-950/50 border-slate-800/60 opacity-60'
                  : repo.pinned
                  ? 'bg-slate-950 border-amber-500/40'
                  : 'bg-slate-950 border-slate-800'
              }`}
            >
              <div className="space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="text-xs font-mono text-slate-500">#{idx + 1}</span>
                  <span className="font-extrabold text-sm text-white">{repo.name}</span>
                  <span className="text-[11px] font-mono text-cyan-400">({repo.language} • ⭐ {repo.stars})</span>
                  {repo.pinned && (
                    <span className="text-[10px] font-bold bg-amber-500/20 text-amber-300 border border-amber-500/40 px-2 py-0.5 rounded">
                      📌 Pinned
                    </span>
                  )}
                  {repo.hidden && (
                    <span className="text-[10px] font-bold bg-rose-500/20 text-rose-300 border border-rose-500/40 px-2 py-0.5 rounded">
                      🙈 Hidden (Incomplete / WIP)
                    </span>
                  )}
                </div>
                <p className="text-xs text-slate-400">{repo.description}</p>
              </div>

              <div className="flex flex-wrap items-center gap-1.5 shrink-0 text-xs">
                <button
                  type="button"
                  onClick={() => moveRepo(idx, -1)}
                  disabled={idx === 0}
                  className="bg-slate-900 hover:bg-slate-800 border border-slate-700 px-2.5 py-1.5 rounded-lg text-slate-300 disabled:opacity-30 cursor-pointer"
                  title="Move Up"
                >
                  ⬆️
                </button>
                <button
                  type="button"
                  onClick={() => moveRepo(idx, 1)}
                  disabled={idx === managedRepos.length - 1}
                  className="bg-slate-900 hover:bg-slate-800 border border-slate-700 px-2.5 py-1.5 rounded-lg text-slate-300 disabled:opacity-30 cursor-pointer"
                  title="Move Down"
                >
                  ⬇️
                </button>
                <button
                  type="button"
                  onClick={() => togglePinRepo(idx)}
                  className={`px-3 py-1.5 rounded-lg font-bold border cursor-pointer ${
                    repo.pinned
                      ? 'bg-amber-500 text-slate-950 border-amber-500'
                      : 'bg-slate-900 text-amber-300 border-slate-700'
                  }`}
                >
                  {repo.pinned ? '📌 Pinned' : 'Pin'}
                </button>
                <button
                  type="button"
                  onClick={() => toggleHideRepo(idx)}
                  className="bg-slate-900 hover:bg-slate-800 border border-slate-700 px-3 py-1.5 rounded-lg text-slate-200 font-semibold cursor-pointer"
                >
                  {repo.hidden ? '👁️ Show' : '🙈 Hide'}
                </button>
                <button
                  type="button"
                  onClick={() => handleRemoveRepository(repo)}
                  className="bg-rose-500/15 hover:bg-rose-500 hover:text-white border border-rose-500/30 px-2.5 py-1.5 rounded-lg text-rose-300 font-bold cursor-pointer"
                >
                  ✕
                </button>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* FEATURE 38: Social & Competitive Coding Profiles Hub */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-cyan-500/20 text-cyan-400 border border-cyan-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                8 Verified Platforms
              </span>
              <h2 className="text-2xl font-extrabold text-white">Social & Professional Coding Links</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Connect GitHub, LinkedIn, Personal Website, LeetCode, CodeChef, HackerRank, Stack Overflow & Medium with custom labels and visibility controls
            </p>
          </div>

          <button
            type="button"
            onClick={handleSaveSocialLinks}
            className="bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-extrabold text-xs px-5 py-2.5 rounded-xl cursor-pointer self-start"
          >
            💾 Validate & Save Links
          </button>
        </div>

        {/* Add New Social / Coding Profile Form */}
        <form onSubmit={handleAddSocialLink} className="grid grid-cols-1 md:grid-cols-12 gap-3 bg-slate-950 border border-slate-800 p-4 rounded-2xl text-xs">
          <select
            value={newPlatform}
            onChange={(e) => setNewPlatform(e.target.value)}
            className="md:col-span-3 bg-slate-900 border border-slate-700 rounded-xl px-3 py-2.5 text-white font-semibold outline-none"
          >
            {SUPPORTED_PLATFORMS.map((p) => (
              <option key={p.id} value={p.id}>
                {p.icon} {p.id}
              </option>
            ))}
          </select>

          <input
            type="text"
            value={newLabel}
            onChange={(e) => setNewLabel(e.target.value)}
            placeholder="Custom Label (e.g., LeetCode Knight • 500+)"
            className="md:col-span-3 bg-slate-900 border border-slate-700 rounded-xl px-3.5 py-2.5 text-white outline-none"
          />

          <input
            type="text"
            required
            value={newUrl}
            onChange={(e) => setNewUrl(e.target.value)}
            placeholder={SUPPORTED_PLATFORMS.find((p) => p.id === newPlatform)?.placeholder || 'https://...'}
            className="md:col-span-4 bg-slate-900 border border-slate-700 rounded-xl px-3.5 py-2.5 text-white outline-none"
          />

          <button
            type="submit"
            className="md:col-span-2 bg-indigo-500 hover:bg-indigo-400 text-white font-extrabold rounded-xl py-2.5 px-4 cursor-pointer"
          >
            ➕ Add Link
          </button>
        </form>

        {socialError && (
          <div className="bg-rose-950/50 border border-rose-500/40 text-rose-300 text-xs px-4 py-2.5 rounded-xl">
            {socialError}
          </div>
        )}
        {socialSuccess && (
          <div className="bg-slate-950 border border-emerald-500/30 text-emerald-300 text-xs px-4 py-2.5 rounded-xl">
            {socialSuccess}
          </div>
        )}

        {/* Active Social & Coding Profile Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3 text-xs">
          {socialLinks.map((item, idx) => (
            <div
              key={idx}
              className={`p-4 rounded-2xl border flex items-center justify-between gap-3 ${
                item.visible ? 'bg-slate-950 border-slate-800' : 'bg-slate-950/40 border-slate-800/50 opacity-60'
              }`}
            >
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <span className="text-base">{getPlatformIcon(item.platform)}</span>
                  <span className="font-extrabold text-white truncate">{item.label}</span>
                </div>
                <a
                  href={item.url}
                  target="_blank"
                  rel="noreferrer"
                  className="text-[11px] font-mono text-cyan-400 hover:underline truncate block mt-1"
                >
                  {item.url} ↗
                </a>
              </div>

              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  onClick={() => toggleSocialVisibility(idx)}
                  className={`px-2.5 py-1 rounded-lg text-[10px] font-bold cursor-pointer border ${
                    item.visible
                      ? 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30'
                      : 'bg-slate-900 text-slate-400 border-slate-700'
                  }`}
                >
                  {item.visible ? '👁️ Public' : '🙈 Hidden'}
                </button>
                <button
                  type="button"
                  onClick={() => removeSocialLink(idx)}
                  className="text-slate-500 hover:text-rose-400 font-bold px-1.5 cursor-pointer"
                >
                  ✕
                </button>
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
