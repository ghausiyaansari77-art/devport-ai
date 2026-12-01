import React, { useState, useEffect } from 'react';

export default function RecruiterJobsAndNotesStudio({ sessionToken, defaultCandidateUsername = '' }) {
  // Feature 29: Job Requirement Manager States
  const [jobs, setJobs] = useState([]);
  const [editingJobId, setEditingJobId] = useState(null);
  const [roleTitle, setRoleTitle] = useState('');
  const [requiredSkills, setRequiredSkills] = useState('');
  const [preferredSkills, setPreferredSkills] = useState('');
  const [jobDescription, setJobDescription] = useState('');
  const [experienceLevel, setExperienceLevel] = useState('SDE-1 / Mid-Level');

  const [jobMatchReport, setJobMatchReport] = useState(null);
  const [matchingJobId, setMatchingJobId] = useState(null);

  // Feature 30: Private Recruiter Notes & Audit History States
  const [noteUsername, setNoteUsername] = useState(defaultCandidateUsername || 'torvalds');
  const [noteCandidateName, setNoteCandidateName] = useState('');
  const [noteStatus, setNoteStatus] = useState('Under Review');
  const [noteText, setNoteText] = useState('');
  const [workspaceData, setWorkspaceData] = useState({ candidatesWithNotes: [], activityLogs: [], privacyGuarantee: '' });

  const loadWorkspace = async () => {
    if (!sessionToken) return;
    try {
      const [jobsRes, notesRes] = await Promise.all([
        fetch('http://localhost:8086/api/v1/recruiter/workspace/jobs', {
          headers: { 'X-Recruiter-Token': sessionToken },
        }),
        fetch('http://localhost:8086/api/v1/recruiter/workspace/notes-history', {
          headers: { 'X-Recruiter-Token': sessionToken },
        }),
      ]);
      if (jobsRes.ok) setJobs(await jobsRes.json());
      if (notesRes.ok) setWorkspaceData(await notesRes.json());
    } catch (e) {
      console.error('Workspace load error:', e);
    }
  };

  useEffect(() => {
    loadWorkspace();
  }, [sessionToken]);

  const resetJobForm = () => {
    setEditingJobId(null);
    setRoleTitle('');
    setRequiredSkills('');
    setPreferredSkills('');
    setJobDescription('');
    setExperienceLevel('SDE-1 / Mid-Level');
  };

  const handleSaveJob = async (e) => {
    e.preventDefault();
    if (!roleTitle.trim() || !requiredSkills.trim()) return;

    const url = editingJobId
      ? `http://localhost:8086/api/v1/recruiter/workspace/jobs/${editingJobId}`
      : 'http://localhost:8086/api/v1/recruiter/workspace/jobs';
    const method = editingJobId ? 'PUT' : 'POST';

    const res = await fetch(url, {
      method,
      headers: {
        'Content-Type': 'application/json',
        'X-Recruiter-Token': sessionToken,
      },
      body: JSON.stringify({
        roleTitle,
        requiredSkills,
        preferredSkills,
        jobDescription,
        experienceLevel,
      }),
    });

    if (res.ok) {
      setJobs(await res.json());
      resetJobForm();
      loadWorkspace();
    }
  };

  const handleEditJobClick = (job) => {
    setEditingJobId(job.id);
    setRoleTitle(job.roleTitle || '');
    setRequiredSkills(job.requiredSkillsCsv || '');
    setPreferredSkills(job.preferredSkillsCsv || '');
    setJobDescription(job.jobDescription || '');
    setExperienceLevel(job.experienceLevel || 'SDE-1 / Mid-Level');
  };

  const handleDeleteJob = async (jobId) => {
    const res = await fetch(`http://localhost:8086/api/v1/recruiter/workspace/jobs/${jobId}`, {
      method: 'DELETE',
      headers: { 'X-Recruiter-Token': sessionToken },
    });
    if (res.ok) {
      setJobs(await res.json());
      if (jobMatchReport?.job?.id === jobId) setJobMatchReport(null);
      loadWorkspace();
    }
  };

  const handleMatchCandidates = async (jobId) => {
    setMatchingJobId(jobId);
    try {
      const res = await fetch(`http://localhost:8086/api/v1/recruiter/workspace/jobs/${jobId}/match`, {
        method: 'POST',
        headers: { 'X-Recruiter-Token': sessionToken },
      });
      if (res.ok) {
        setJobMatchReport(await res.json());
        loadWorkspace();
      }
    } finally {
      setMatchingJobId(null);
    }
  };

  const handleSavePrivateNotes = async (e) => {
    e.preventDefault();
    if (!noteUsername.trim() || !noteText.trim()) return;

    const res = await fetch('http://localhost:8086/api/v1/recruiter/workspace/notes', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Recruiter-Token': sessionToken,
      },
      body: JSON.stringify({
        githubUsername: noteUsername.trim(),
        candidateName: noteCandidateName.trim() || noteUsername.trim(),
        status: noteStatus,
        notes: noteText.trim(),
      }),
    });

    if (res.ok) {
      setWorkspaceData(await res.json());
      setNoteText('');
    }
  };

  return (
    <div className="space-y-8">
      {/* FEATURE 29: Job Requirement Manager & Candidate Matching */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3">
            <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Role Requisition Engine
            </span>
            <h2 className="text-2xl font-extrabold text-white">Job Requirement Manager</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Create, edit, and manage open engineering requisitions with required/preferred skills and automated candidate matching
          </p>
        </div>

        {/* Create / Edit Job Form */}
        <form onSubmit={handleSaveJob} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3 text-xs">
          <div className="flex items-center justify-between">
            <span className="font-bold text-amber-400 uppercase tracking-wider">
              {editingJobId ? `✏️ Editing Job #${editingJobId}` : '➕ Create New Job Requirement'}
            </span>
            {editingJobId && (
              <button type="button" onClick={resetJobForm} className="text-slate-400 hover:text-white underline cursor-pointer">
                Cancel Edit
              </button>
            )}
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            <input
              type="text"
              required
              value={roleTitle}
              onChange={(e) => setRoleTitle(e.target.value)}
              placeholder="Job Title (e.g., Backend Developer)"
              className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-amber-500"
            />
            <input
              type="text"
              required
              value={requiredSkills}
              onChange={(e) => setRequiredSkills(e.target.value)}
              placeholder="Required Skills (Node.js, Express, PostgreSQL, Redis)"
              className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-amber-500"
            />
            <input
              type="text"
              value={preferredSkills}
              onChange={(e) => setPreferredSkills(e.target.value)}
              placeholder="Preferred Skills (Docker, AWS, System Design)"
              className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-amber-500"
            />
          </div>

          <div className="grid grid-cols-1 md:grid-cols-4 gap-3">
            <input
              type="text"
              value={jobDescription}
              onChange={(e) => setJobDescription(e.target.value)}
              placeholder="Role Description & Responsibilities..."
              className="md:col-span-3 bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-amber-500"
            />
            <button
              type="submit"
              className="bg-amber-500 hover:bg-amber-400 text-slate-950 font-extrabold rounded-xl py-2.5 px-4 cursor-pointer"
            >
              {editingJobId ? '💾 Update Job' : '🚀 Publish Job'}
            </button>
          </div>
        </form>

        {/* Active Job Cards List */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {jobs.map((job) => (
            <div key={job.id} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 flex flex-col justify-between space-y-4">
              <div className="space-y-2">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="text-base font-extrabold text-white">{job.roleTitle}</h3>
                    <span className="text-[11px] text-slate-500">{job.experienceLevel}</span>
                  </div>
                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      onClick={() => handleEditJobClick(job)}
                      className="text-xs bg-slate-900 hover:bg-slate-800 border border-slate-700 px-2.5 py-1 rounded-lg text-slate-300 cursor-pointer"
                    >
                      ✏️ Edit
                    </button>
                    <button
                      onClick={() => handleDeleteJob(job.id)}
                      className="text-xs bg-rose-500/15 hover:bg-rose-500 hover:text-white border border-rose-500/30 px-2.5 py-1 rounded-lg text-rose-300 cursor-pointer"
                    >
                      🗑️
                    </button>
                  </div>
                </div>

                {job.jobDescription && <p className="text-xs text-slate-400">{job.jobDescription}</p>}

                <div className="text-xs space-y-1 pt-1">
                  <div><strong className="text-amber-400">Required:</strong> <span className="font-mono text-slate-200">{job.requiredSkillsCsv}</span></div>
                  {job.preferredSkillsCsv && (
                    <div><strong className="text-cyan-400">Preferred:</strong> <span className="font-mono text-slate-300">{job.preferredSkillsCsv}</span></div>
                  )}
                </div>
              </div>

              <div className="pt-3 border-t border-slate-800 flex justify-end">
                <button
                  onClick={() => handleMatchCandidates(job.id)}
                  disabled={matchingJobId === job.id}
                  className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold text-xs px-4 py-2 rounded-xl cursor-pointer"
                >
                  {matchingJobId === job.id ? 'Matching Pool...' : '🎯 Match Candidates'}
                </button>
              </div>
            </div>
          ))}
        </div>

        {/* Ranked Candidate Matches Output for Selected Job */}
        {jobMatchReport && (
          <div className="bg-slate-950 border-2 border-emerald-500/30 rounded-2xl p-5 space-y-4">
            <div className="flex items-center justify-between border-b border-slate-800 pb-3">
              <h3 className="text-sm font-extrabold text-emerald-400">
                🎯 Ranked Candidate Matches for: {jobMatchReport.job?.roleTitle}
              </h3>
              <button onClick={() => setJobMatchReport(null)} className="text-xs text-slate-400 hover:text-white cursor-pointer">
                Close ✕
              </button>
            </div>

            {jobMatchReport.matches && jobMatchReport.matches.length !== 0 ? (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                {jobMatchReport.matches.map((m, idx) => (
                  <div key={idx} className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
                    <div className="flex items-center justify-between">
                      <div>
                        <span className="font-extrabold text-white">{m.candidateName}</span>{' '}
                        <span className="font-mono text-cyan-400">(@{m.githubUsername})</span>
                      </div>
                      <span className="font-black text-emerald-400 bg-emerald-500/15 px-2.5 py-1 rounded-lg border border-emerald-500/30">
                        {m.matchScore}% Fit
                      </span>
                    </div>
                    <div className="text-[11px] text-slate-400">Source: {m.source}</div>
                    {m.matchedRequired?.length !== 0 && (
                      <div className="text-[11px] text-emerald-300">✅ Matched Required: {m.matchedRequired.join(', ')}</div>
                    )}
                    {m.missingRequired?.length !== 0 && (
                      <div className="text-[11px] text-rose-300">⚠️ Missing Required: {m.missingRequired.join(', ')}</div>
                    )}
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-xs text-slate-500">No candidates in pipeline or consented directory yet.</p>
            )}
          </div>
        )}
      </section>

      {/* FEATURE 30: Private Recruiter Notes & Activity Audit History */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3">
            <span className="bg-rose-500/20 text-rose-400 border border-rose-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Confidential Team Workspace
            </span>
            <h2 className="text-2xl font-extrabold text-white">Private Recruiter Notes & Activity History</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Record confidential candidate evaluation notes and inspect your complete recruiter audit trail
          </p>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Left: Private Candidate Notes Form & Saved Notes */}
          <div className="lg:col-span-7 space-y-4">
            <form onSubmit={handleSavePrivateNotes} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3 text-xs">
              <div className="font-bold text-rose-400 uppercase tracking-wider">🔒 Add / Update Private Candidate Note</div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                <input
                  type="text"
                  required
                  value={noteUsername}
                  onChange={(e) => setNoteUsername(e.target.value)}
                  placeholder="GitHub Username"
                  className="bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none"
                />
                <input
                  type="text"
                  value={noteCandidateName}
                  onChange={(e) => setNoteCandidateName(e.target.value)}
                  placeholder="Candidate Name"
                  className="bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none"
                />
                <select
                  value={noteStatus}
                  onChange={(e) => setNoteStatus(e.target.value)}
                  className="bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none"
                >
                  <option value="Under Review">Status: Under Review</option>
                  <option value="Technical Screen">Status: Technical Screen</option>
                  <option value="Final Interview">Status: Final Interview</option>
                  <option value="Offer Extended">Status: Offer Extended</option>
                </select>
              </div>
              <textarea
                rows={3}
                required
                value={noteText}
                onChange={(e) => setNoteText(e.target.value)}
                placeholder="Write private evaluation notes (e.g., Strong frontend projects, good JavaScript experience, review backend knowledge)..."
                className="w-full bg-slate-900 border border-slate-800 rounded-xl p-3 text-white outline-none"
              />
              <div className="flex justify-end">
                <button type="submit" className="bg-rose-500 hover:bg-rose-400 text-white font-extrabold px-5 py-2 rounded-xl cursor-pointer">
                  🔐 Save Private Note
                </button>
              </div>
            </form>

            <div className="space-y-2.5">
              {workspaceData.candidatesWithNotes?.filter((c) => c.recruiterNotes).map((c) => (
                <div key={c.id} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 text-xs space-y-1.5">
                  <div className="flex items-center justify-between">
                    <span className="font-extrabold text-white">{c.candidateName} <span className="font-mono text-cyan-400">(@{c.githubUsername})</span></span>
                    <span className="text-[10px] font-bold bg-amber-500/15 text-amber-300 border border-amber-500/30 px-2 py-0.5 rounded">
                      {c.shortlistStatus || 'Under Review'}
                    </span>
                  </div>
                  <p className="text-slate-300 whitespace-pre-wrap leading-relaxed">{c.recruiterNotes}</p>
                </div>
              ))}
            </div>
          </div>

          {/* Right: Persistent Recruiter Audit Activity History */}
          <div className="lg:col-span-5 bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-3">
            <h3 className="text-xs font-bold uppercase tracking-wider text-cyan-400">
              📜 Recruiter Audit Activity History ({workspaceData.activityLogs?.length || 0})
            </h3>
            <div className="space-y-2 max-h-96 overflow-y-auto pr-1 text-xs">
              {workspaceData.activityLogs?.map((log) => (
                <div key={log.id} className="bg-slate-900 border border-slate-800 p-3 rounded-xl space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded bg-cyan-500/15 text-cyan-300 border border-cyan-500/30">
                      {log.actionType}
                    </span>
                    <span className="text-[10px] font-mono text-slate-500">{log.timestamp}</span>
                  </div>
                  <div className="font-bold text-white">{log.targetSubject}</div>
                  <div className="text-[11px] text-slate-400">{log.details}</div>
                </div>
              ))}
            </div>
          </div>
        </div>

        {workspaceData.privacyGuarantee && (
          <div className="bg-slate-950 border border-slate-800 rounded-xl p-3 text-[11px] text-slate-400">
            🛡️ {workspaceData.privacyGuarantee}
          </div>
        )}
      </section>
    </div>
  );
}
