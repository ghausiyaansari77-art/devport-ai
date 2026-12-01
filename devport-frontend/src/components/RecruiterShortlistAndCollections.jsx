import React, { useState } from 'react';

const SHORTLIST_CATEGORIES = ['Frontend', 'Backend', 'Full Stack', 'Systems / Low-Level', 'AI / Data', 'Priority Hire'];
const SHORTLIST_STATUSES = ['Under Review', 'Technical Screen', 'Interview Scheduled', 'Final Round', 'Offer Ready'];

export default function RecruiterShortlistAndCollections({
  sessionToken,
  candidates = [],
  savedCollections = {},
  onDashboardUpdated,
  onInspectCandidate,
}) {
  // Feature 27: Shortlist Search & Category Filter
  const [searchTerm, setSearchTerm] = useState('');
  const [filterCategory, setFilterCategory] = useState('ALL');
  const [editingId, setEditingId] = useState(null);

  // Inline CRM Edit Form States
  const [editCategory, setEditCategory] = useState('Full Stack');
  const [editStatus, setEditStatus] = useState('Under Review');
  const [editCollection, setEditCollection] = useState('General Talent Pool');
  const [editNotes, setEditNotes] = useState('');

  // Feature 28: Collection Filter & Custom Collection Creator
  const [selectedCollection, setSelectedCollection] = useState('ALL');
  const [newCollectionName, setNewCollectionName] = useState('');

  const shortlistedList = candidates.filter((c) => {
    if (!c.shortlisted) return false;
    if (filterCategory !== 'ALL' && (c.shortlistCategory || 'Full Stack') !== filterCategory) return false;
    if (searchTerm.trim()) {
      const q = searchTerm.toLowerCase();
      const matchName = (c.candidateName || '').toLowerCase().includes(q);
      const matchUser = (c.githubUsername || '').toLowerCase().includes(q);
      const matchNotes = (c.recruiterNotes || '').toLowerCase().includes(q);
      if (!matchName && !matchUser && !matchNotes) return false;
    }
    return true;
  });

  const openEditor = (cand) => {
    setEditingId(cand.id);
    setEditCategory(cand.shortlistCategory || 'Full Stack');
    setEditStatus(cand.shortlistStatus || 'Under Review');
    setEditCollection(cand.collectionName || 'General Talent Pool');
    setEditNotes(cand.recruiterNotes || '');
  };

  const handleSaveCrm = async (candId) => {
    const targetCollection = newCollectionName.trim() ? newCollectionName.trim() : editCollection;
    const res = await fetch(`http://localhost:8086/api/v1/recruiter/candidates/${candId}/crm`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'X-Recruiter-Token': sessionToken,
      },
      body: JSON.stringify({
        shortlistCategory: editCategory,
        shortlistStatus: editStatus,
        collectionName: targetCollection,
        recruiterNotes: editNotes,
      }),
    });
    if (res.ok) {
      onDashboardUpdated(await res.json());
      setEditingId(null);
      setNewCollectionName('');
    }
  };

  const handleToggleShortlist = async (candId) => {
    const res = await fetch(`http://localhost:8086/api/v1/recruiter/candidates/${candId}/toggle-shortlist`, {
      method: 'POST',
      headers: { 'X-Recruiter-Token': sessionToken },
    });
    if (res.ok) onDashboardUpdated(await res.json());
  };

  const handleRemoveSaved = async (candId) => {
    const res = await fetch(`http://localhost:8086/api/v1/recruiter/candidates/${candId}`, {
      method: 'DELETE',
      headers: { 'X-Recruiter-Token': sessionToken },
    });
    if (res.ok) onDashboardUpdated(await res.json());
  };

  const collectionKeys = Object.keys(savedCollections);
  const savedPool = candidates.filter((c) => {
    if (!c.saved) return false;
    if (selectedCollection !== 'ALL' && (c.collectionName || 'General Talent Pool') !== selectedCollection) return false;
    return true;
  });

  return (
    <div className="space-y-8">
      {/* FEATURE 27: Categorized Shortlisted Candidates & Search */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                Hiring Pipeline CRM
              </span>
              <h2 className="text-2xl font-extrabold text-white">Shortlisted Candidates ({shortlistedList.length})</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Organize shortlisted talent by role category, interview status, and private recruiter notes
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5 text-xs">
            <input
              type="text"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              placeholder="🔍 Search shortlisted by name or note..."
              className="bg-slate-950 border border-slate-700 rounded-xl px-3.5 py-2 text-white outline-none focus:border-emerald-500"
            />
            <select
              value={filterCategory}
              onChange={(e) => setFilterCategory(e.target.value)}
              className="bg-slate-950 border border-slate-700 rounded-xl px-3 py-2 text-slate-200 font-semibold outline-none"
            >
              <option value="ALL">All Categories</option>
              {SHORTLIST_CATEGORIES.map((cat) => (
                <option key={cat} value={cat}>{cat}</option>
              ))}
            </select>
          </div>
        </div>

        {shortlistedList.length !== 0 ? (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {shortlistedList.map((cand, index) => (
              <div key={cand.id} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-xs font-black text-emerald-400">#{index + 1}</span>
                      <span className="text-base font-extrabold text-white">{cand.candidateName}</span>
                      <span className="text-xs font-mono text-cyan-400">@{cand.githubUsername}</span>
                    </div>
                    <div className="flex flex-wrap items-center gap-2 mt-1.5">
                      <span className="text-[10px] font-bold bg-indigo-500/15 text-indigo-300 border border-indigo-500/30 px-2 py-0.5 rounded">
                        📂 {cand.shortlistCategory || 'Full Stack'}
                      </span>
                      <span className="text-[10px] font-bold bg-amber-500/15 text-amber-300 border border-amber-500/30 px-2 py-0.5 rounded">
                        🚦 {cand.shortlistStatus || 'Under Review'}
                      </span>
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      onClick={() => (editingId === cand.id ? setEditingId(null) : openEditor(cand))}
                      className="text-xs bg-slate-900 hover:bg-slate-800 border border-slate-700 px-2.5 py-1.5 rounded-xl text-slate-200 font-semibold cursor-pointer"
                    >
                      ✏️ Manage
                    </button>
                    <button
                      onClick={() => handleToggleShortlist(cand.id)}
                      className="text-xs bg-rose-500/15 hover:bg-rose-500 hover:text-white border border-rose-500/30 px-2.5 py-1.5 rounded-xl text-rose-300 font-semibold cursor-pointer"
                    >
                      Unshortlist
                    </button>
                  </div>
                </div>

                {cand.recruiterNotes && (
                  <div className="bg-slate-900/90 border border-slate-800 p-3 rounded-xl text-xs text-slate-300">
                    <strong className="text-emerald-400">📝 Note:</strong> {cand.recruiterNotes}
                  </div>
                )}

                {editingId === cand.id && (
                  <div className="bg-slate-900 border border-emerald-500/30 p-4 rounded-xl space-y-3 text-xs">
                    <div className="grid grid-cols-2 gap-2">
                      <div>
                        <label className="block text-[10px] text-slate-400 mb-1">Shortlist Category</label>
                        <select value={editCategory} onChange={(e) => setEditCategory(e.target.value)} className="w-full bg-slate-950 border border-slate-700 rounded-lg px-2.5 py-1.5 text-white">
                          {SHORTLIST_CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
                        </select>
                      </div>
                      <div>
                        <label className="block text-[10px] text-slate-400 mb-1">Pipeline Status</label>
                        <select value={editStatus} onChange={(e) => setEditStatus(e.target.value)} className="w-full bg-slate-950 border border-slate-700 rounded-lg px-2.5 py-1.5 text-white">
                          {SHORTLIST_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
                        </select>
                      </div>
                    </div>

                    <div className="grid grid-cols-2 gap-2">
                      <div>
                        <label className="block text-[10px] text-slate-400 mb-1">Assign Collection</label>
                        <select value={editCollection} onChange={(e) => setEditCollection(e.target.value)} className="w-full bg-slate-950 border border-slate-700 rounded-lg px-2.5 py-1.5 text-white">
                          <option value="General Talent Pool">General Talent Pool</option>
                          <option value="Frontend Developers">Frontend Developers</option>
                          <option value="Backend Engineers">Backend Engineers</option>
                          <option value="Full Stack Architects">Full Stack Architects</option>
                          {collectionKeys.map((k) => <option key={k} value={k}>{k}</option>)}
                        </select>
                      </div>
                      <div>
                        <label className="block text-[10px] text-slate-400 mb-1">Or New Collection Name</label>
                        <input type="text" value={newCollectionName} onChange={(e) => setNewCollectionName(e.target.value)} placeholder="e.g., Q4 React Hires" className="w-full bg-slate-950 border border-slate-700 rounded-lg px-2.5 py-1.5 text-white" />
                      </div>
                    </div>

                    <textarea
                      rows={2}
                      value={editNotes}
                      onChange={(e) => setEditNotes(e.target.value)}
                      placeholder="Add private evaluation notes..."
                      className="w-full bg-slate-950 border border-slate-700 rounded-lg p-2.5 text-white outline-none"
                    />

                    <div className="flex justify-end">
                      <button
                        type="button"
                        onClick={() => handleSaveCrm(cand.id)}
                        className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold px-4 py-1.5 rounded-lg cursor-pointer"
                      >
                        💾 Save Changes
                      </button>
                    </div>
                  </div>
                )}
              </div>
            ))}
          </div>
        ) : (
          <p className="text-xs text-slate-500 italic">No shortlisted candidates match this filter.</p>
        )}
      </section>

      {/* FEATURE 28: Saved Candidates & Custom Talent Collections */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex items-center gap-3">
              <span className="bg-cyan-500/20 text-cyan-400 border border-cyan-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                Talent Collections
              </span>
              <h2 className="text-2xl font-extrabold text-white">Saved Candidates & Collections ({savedPool.length})</h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">
              Group saved developer profiles into custom talent collections for upcoming roles
            </p>
          </div>

          <div className="flex flex-wrap gap-2 text-xs">
            <button
              onClick={() => setSelectedCollection('ALL')}
              className={`px-3 py-1.5 rounded-xl font-bold cursor-pointer border ${
                selectedCollection === 'ALL'
                  ? 'bg-cyan-500 text-slate-950 border-cyan-500'
                  : 'bg-slate-950 text-slate-300 border-slate-800'
              }`}
            >
              All Saved ({candidates.filter((c) => c.saved).length})
            </button>
            {collectionKeys.map((colName) => (
              <button
                key={colName}
                onClick={() => setSelectedCollection(colName)}
                className={`px-3 py-1.5 rounded-xl font-bold cursor-pointer border ${
                  selectedCollection === colName
                    ? 'bg-cyan-500 text-slate-950 border-cyan-500'
                    : 'bg-slate-950 text-slate-300 border-slate-800'
                }`}
              >
                📁 {colName} ({savedCollections[colName]?.length || 0})
              </button>
            ))}
          </div>
        </div>

        {savedPool.length !== 0 ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {savedPool.map((cand) => (
              <div key={cand.id} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 flex flex-col justify-between space-y-3">
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[10px] font-bold uppercase px-2 py-0.5 rounded bg-cyan-500/15 text-cyan-300 border border-cyan-500/30">
                      📁 {cand.collectionName || 'General Talent Pool'}
                    </span>
                    <button
                      onClick={() => handleRemoveSaved(cand.id)}
                      className="text-slate-500 hover:text-rose-400 text-xs font-bold cursor-pointer"
                      title="Remove from Saved Profiles"
                    >
                      🗑️ Remove
                    </button>
                  </div>
                  <h4 className="text-sm font-extrabold text-white mt-2">{cand.candidateName}</h4>
                  <div className="text-xs font-mono text-slate-400">@{cand.githubUsername}</div>
                  {cand.recruiterNotes && (
                    <p className="text-[11px] text-slate-300 mt-2 bg-slate-900 p-2 rounded-lg border border-slate-800">
                      📝 {cand.recruiterNotes}
                    </p>
                  )}
                </div>

                <div className="pt-2 border-t border-slate-800 flex items-center justify-between">
                  <button
                    onClick={() => onInspectCandidate && onInspectCandidate(cand.githubUsername)}
                    className="text-xs text-cyan-400 hover:underline font-bold cursor-pointer"
                  >
                    🔍 Inspect Profile
                  </button>
                  <button
                    onClick={() => openEditor(cand)}
                    className="text-xs text-slate-300 hover:text-white font-semibold cursor-pointer"
                  >
                    ✏️ Collection / Note
                  </button>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-xs text-slate-500 italic">No saved candidates in this collection yet.</p>
        )}
      </section>
    </div>
  );
}
