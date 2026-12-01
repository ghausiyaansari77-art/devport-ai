import React, { useState, useEffect } from 'react';
import CandidateDiscoveryStudio from './CandidateDiscoveryStudio';
import RecruiterComparisonStudio from './RecruiterComparisonStudio';
import RecruiterShortlistAndCollections from './RecruiterShortlistAndCollections';
import RecruiterJobsAndNotesStudio from './RecruiterJobsAndNotesStudio';

export default function RecruiterPortal({ currentAnalyzedUser, onInspectCandidate }) {
  const [sessionToken, setSessionToken] = useState(() => localStorage.getItem('devport_recruiter_token') || '');
  const [authMode, setAuthMode] = useState('login'); // 'login', 'register', 'verify', 'forgot'

  // Auth Form Fields
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [designation, setDesignation] = useState('');
  const [verificationCode, setVerificationCode] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');

  const [authMsg, setAuthMsg] = useState('');
  const [authErr, setAuthErr] = useState('');
  const [loading, setLoading] = useState(false);

  // Dashboard States
  const [dashboard, setDashboard] = useState(null);
  const [newJobTitle, setNewJobTitle] = useState('');
  const [newJobSkills, setNewJobSkills] = useState('');
  const [newJobExp, setNewJobExp] = useState('SDE-1 / Mid-Level');
  const [editingProfile, setEditingProfile] = useState(false);
  const [editName, setEditName] = useState('');
  const [editCompany, setEditCompany] = useState('');
  const [editDesig, setEditDesig] = useState('');

  const loadDashboard = async (tok) => {
    if (!tok) return;
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/dashboard', {
        headers: { 'X-Recruiter-Token': tok },
      });
      if (res.ok) {
        const data = await res.json();
        setDashboard(data);
        setEditName(data.profile?.fullName || '');
        setEditCompany(data.profile?.companyName || '');
        setEditDesig(data.profile?.designation || '');
      } else {
        localStorage.removeItem('devport_recruiter_token');
        setSessionToken('');
        setDashboard(null);
      }
    } catch (e) {
      console.error('Recruiter dashboard error:', e);
    }
  };

  useEffect(() => {
    if (sessionToken) {
      loadDashboard(sessionToken);
    }
  }, [sessionToken]);

  const handleRegister = async (e) => {
    e.preventDefault();
    setLoading(true);
    setAuthErr('');
    setAuthMsg('');
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/auth/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ fullName, email, password, companyName, designation }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Registration failed.');
      setVerificationCode(data.demoVerificationCode || '');
      setAuthMsg(`✅ Registered! Your 6-digit verification code is: ${data.demoVerificationCode}`);
      setAuthMode('verify');
    } catch (err) {
      setAuthErr(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyEmail = async (e) => {
    e.preventDefault();
    setLoading(true);
    setAuthErr('');
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/auth/verify-email', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, code: verificationCode }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Verification failed.');
      setAuthMsg('✅ Email verified! Please log in with your credentials.');
      setAuthMode('login');
    } catch (err) {
      setAuthErr(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleLogin = async (e) => {
    e.preventDefault();
    setLoading(true);
    setAuthErr('');
    setAuthMsg('');
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Login failed.');
      localStorage.setItem('devport_recruiter_token', data.token);
      setSessionToken(data.token);
    } catch (err) {
      setAuthErr(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleLogout = async () => {
    await fetch('http://localhost:8086/api/v1/recruiter/auth/logout', {
      method: 'POST',
      headers: { 'X-Recruiter-Token': sessionToken },
    }).catch(() => {});
    localStorage.removeItem('devport_recruiter_token');
    setSessionToken('');
    setDashboard(null);
  };

  const handleForgotPassword = async (e) => {
    e.preventDefault();
    setLoading(true);
    setAuthErr('');
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/auth/forgot-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Request failed.');
      setResetToken(data.demoResetToken || '');
      setAuthMsg(`🔑 Reset Token Generated: ${data.demoResetToken}`);
    } catch (err) {
      setAuthErr(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setLoading(true);
    setAuthErr('');
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/auth/reset-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, resetToken, newPassword }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Password reset failed.');
      setAuthMsg('✅ Password reset successful! Please sign in.');
      setAuthMode('login');
    } catch (err) {
      setAuthErr(err.message);
    } finally {
      setLoading(false);
    }
  };
  const handleTrackCurrentCandidate = async (shortlist = false) => {
    if (!currentAnalyzedUser || !sessionToken) return;
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/candidates/track', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Recruiter-Token': sessionToken,
        },
        body: JSON.stringify({
          githubUsername: currentAnalyzedUser.githubUsername,
          candidateName: currentAnalyzedUser.fullName,
          languages: currentAnalyzedUser.languages || 'Verified GitHub Stack',
          healthScore: currentAnalyzedUser.profileHealthScore || 75,
          save: true,
          shortlist,
        }),
      });
      if (res.ok) setDashboard(await res.json());
    } catch (e) {
      console.error('Track candidate error:', e);
    }
  };

  const handleToggleShortlist = async (candidateId) => {
    try {
      const res = await fetch(`http://localhost:8086/api/v1/recruiter/candidates/${candidateId}/toggle-shortlist`, {
        method: 'POST',
        headers: { 'X-Recruiter-Token': sessionToken },
      });
      if (res.ok) setDashboard(await res.json());
    } catch (e) {
      console.error('Toggle shortlist error:', e);
    }
  };

  const handlePostJob = async (e) => {
    e.preventDefault();
    if (!newJobTitle.trim() || !newJobSkills.trim()) return;
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/jobs', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Recruiter-Token': sessionToken,
        },
        body: JSON.stringify({
          roleTitle: newJobTitle,
          requiredSkills: newJobSkills,
          experienceLevel: newJobExp,
        }),
      });
      if (res.ok) {
        setDashboard(await res.json());
        setNewJobTitle('');
        setNewJobSkills('');
      }
    } catch (e) {
      console.error('Post job error:', e);
    }
  };

  const handleSaveRecruiterProfile = async (e) => {
    e.preventDefault();
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/profile', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'X-Recruiter-Token': sessionToken,
        },
        body: JSON.stringify({
          fullName: editName,
          companyName: editCompany,
          designation: editDesig,
        }),
      });
      if (res.ok) {
        setEditingProfile(false);
        loadDashboard(sessionToken);
      }
    } catch (e) {
      console.error('Update recruiter profile error:', e);
    }
  };

  // VIEW A: Recruiter Authentication Portal (If not logged in)
  if (!sessionToken || !dashboard) {
    return (
      <section className="max-w-xl mx-auto bg-slate-900 border border-slate-800 rounded-3xl p-8 shadow-2xl space-y-6">
        <div className="text-center space-y-2">
          <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-3 py-1 rounded-full uppercase">
            Module 3 • Role-Based Recruiter Access
          </span>
          <h2 className="text-2xl font-extrabold text-white">Recruiter Intelligence Portal</h2>
          <p className="text-xs text-slate-400">
            Sign in with a verified Recruiter account to save candidates, shortlist talent, and manage hiring pipelines
          </p>
        </div>

        {/* Auth Mode Switcher */}
        <div className="grid grid-cols-3 gap-2 bg-slate-950 p-1.5 rounded-2xl border border-slate-800 text-xs font-bold">
          <button
            type="button"
            onClick={() => { setAuthMode('login'); setAuthErr(''); }}
            className={`py-2 rounded-xl cursor-pointer ${authMode === 'login' ? 'bg-amber-500 text-slate-950' : 'text-slate-400'}`}
          >
            Login
          </button>
          <button
            type="button"
            onClick={() => { setAuthMode('register'); setAuthErr(''); }}
            className={`py-2 rounded-xl cursor-pointer ${authMode === 'register' ? 'bg-amber-500 text-slate-950' : 'text-slate-400'}`}
          >
            Register
          </button>
          <button
            type="button"
            onClick={() => { setAuthMode('forgot'); setAuthErr(''); }}
            className={`py-2 rounded-xl cursor-pointer ${authMode === 'forgot' ? 'bg-amber-500 text-slate-950' : 'text-slate-400'}`}
          >
            Reset Password
          </button>
        </div>

        {authErr && <div className="bg-rose-950/50 border border-rose-500/40 text-rose-300 text-xs p-3 rounded-xl">⚠️ {authErr}</div>}
        {authMsg && <div className="bg-emerald-950/50 border border-emerald-500/40 text-emerald-300 text-xs p-3 rounded-xl">{authMsg}</div>}

        {authMode === 'login' && (
          <form onSubmit={handleLogin} className="space-y-4 text-xs">
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Work Email (e.g., hiring@company.com)" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none focus:border-amber-500" />
            <input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Password" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none focus:border-amber-500" />
            <button type="submit" disabled={loading} className="w-full bg-amber-500 hover:bg-amber-400 text-slate-950 font-extrabold py-3 rounded-xl cursor-pointer">
              {loading ? 'Authenticating...' : '🔐 Sign In to Recruiter Dashboard'}
            </button>
          </form>
        )}

        {authMode === 'register' && (
          <form onSubmit={handleRegister} className="space-y-3 text-xs">
            <input type="text" required value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Recruiter Full Name" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none focus:border-amber-500" />
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Corporate Email Address" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none focus:border-amber-500" />
            <div className="grid grid-cols-2 gap-3">
              <input type="text" required value={companyName} onChange={(e) => setCompanyName(e.target.value)} placeholder="Company Name" className="bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none focus:border-amber-500" />
              <input type="text" value={designation} onChange={(e) => setDesignation(e.target.value)} placeholder="Role (e.g., Tech Lead / HR)" className="bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none focus:border-amber-500" />
            </div>
            <input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Create Password" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none focus:border-amber-500" />
            <button type="submit" disabled={loading} className="w-full bg-amber-500 hover:bg-amber-400 text-slate-950 font-extrabold py-3 rounded-xl cursor-pointer">
              {loading ? 'Creating Account...' : '✨ Register Recruiter Account'}
            </button>
          </form>
        )}

        {authMode === 'verify' && (
          <form onSubmit={handleVerifyEmail} className="space-y-4 text-xs">
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Email Address" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 outline-none" />
            <input type="text" required value={verificationCode} onChange={(e) => setVerificationCode(e.target.value)} placeholder="6-Digit Verification Code" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-slate-100 font-mono outline-none focus:border-emerald-500" />
            <button type="submit" disabled={loading} className="w-full bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-extrabold py-3 rounded-xl cursor-pointer">
              ✅ Verify Email & Activate Account
            </button>
          </form>
        )}

        {authMode === 'forgot' && (
          <div className="space-y-4 text-xs">
            <form onSubmit={handleForgotPassword} className="flex gap-2">
              <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Registered Recruiter Email" className="flex-grow bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-slate-100 outline-none" />
              <button type="submit" className="bg-amber-500 text-slate-950 font-bold px-4 py-2.5 rounded-xl cursor-pointer shrink-0">Get Token</button>
            </form>
            <form onSubmit={handleResetPassword} className="space-y-3 border-t border-slate-800 pt-3">
              <input type="text" required value={resetToken} onChange={(e) => setResetToken(e.target.value)} placeholder="Enter Reset Token (RST-...)" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-slate-100 font-mono outline-none" />
              <input type="password" required value={newPassword} onChange={(e) => setNewPassword(e.target.value)} placeholder="New Password" className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-slate-100 outline-none" />
              <button type="submit" className="w-full bg-emerald-500 text-slate-950 font-extrabold py-2.5 rounded-xl cursor-pointer">Update Password</button>
            </form>
          </div>
        )}
      </section>
    );
  }

  // VIEW B: Authenticated Recruiter Hiring Dashboard (Feature 22)
  const prof = dashboard.profile || {};

  return (
    <div className="space-y-8">
      {/* Recruiter Profile & Session Header */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-5">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                Role: {prof.role || 'RECRUITER'}
              </span>
              <h2 className="text-2xl font-extrabold text-white">
                {prof.fullName} <span className="text-amber-400 text-base font-semibold">• {prof.designation} @ {prof.companyName}</span>
              </h2>
            </div>
            <p className="text-xs text-slate-400 mt-1">Authenticated Session ({prof.email}) • B2B Talent Evaluation & Shortlisting Workspace</p>
          </div>
          <div className="flex flex-wrap items-center gap-2.5">
            <button
              onClick={() => setEditingProfile(!editingProfile)}
              className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-slate-200 font-semibold cursor-pointer"
            >
              ✏️ Edit Profile
            </button>
            <button
              onClick={handleLogout}
              className="text-xs bg-rose-500/15 hover:bg-rose-500 hover:text-white border border-rose-500/40 px-3.5 py-2 rounded-xl text-rose-300 font-bold cursor-pointer"
            >
              🚪 Logout
            </button>
          </div>
        </div>

        {editingProfile && (
          <form onSubmit={handleSaveRecruiterProfile} className="grid grid-cols-1 sm:grid-cols-4 gap-3 bg-slate-950 p-4 rounded-2xl border border-slate-800 text-xs">
            <input type="text" value={editName} onChange={(e) => setEditName(e.target.value)} placeholder="Full Name" className="bg-slate-900 border border-slate-700 rounded-xl px-3 py-2 text-white" />
            <input type="text" value={editCompany} onChange={(e) => setEditCompany(e.target.value)} placeholder="Company" className="bg-slate-900 border border-slate-700 rounded-xl px-3 py-2 text-white" />
            <input type="text" value={editDesig} onChange={(e) => setEditDesig(e.target.value)} placeholder="Designation" className="bg-slate-900 border border-slate-700 rounded-xl px-3 py-2 text-white" />
            <button type="submit" className="bg-emerald-500 text-slate-950 font-bold rounded-xl py-2 cursor-pointer">Save Profile</button>
          </form>
        )}

        {/* 5 Recruiter Dashboard KPI Cards */}
        <div className="grid grid-cols-2 sm:grid-cols-5 gap-4">
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
            <div className="text-[11px] text-slate-400 uppercase">Saved Candidates</div>
            <div className="text-2xl font-black text-white mt-1">{dashboard.savedCandidatesCount}</div>
          </div>
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
            <div className="text-[11px] text-slate-400 uppercase">Shortlisted</div>
            <div className="text-2xl font-black text-emerald-400 mt-1">{dashboard.shortlistedCount}</div>
          </div>
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
            <div className="text-[11px] text-slate-400 uppercase">Active Jobs</div>
            <div className="text-2xl font-black text-amber-400 mt-1">{dashboard.activeJobsCount}</div>
          </div>
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
            <div className="text-[11px] text-slate-400 uppercase">Recent Profiles</div>
            <div className="text-2xl font-black text-cyan-400 mt-1">{dashboard.recentProfilesCount}</div>
          </div>
          <div className="bg-slate-950 border border-slate-800 rounded-2xl p-4">
            <div className="text-[11px] text-slate-400 uppercase">Candidate Matches</div>
            <div className="text-2xl font-black text-purple-400 mt-1">{dashboard.candidateMatchesCount}</div>
          </div>
        </div>

        {/* Quick Action Banner for Currently Analyzed Developer */}
        {currentAnalyzedUser && (
          <div className="bg-amber-500/10 border border-amber-500/30 rounded-2xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="text-xs">
              <span className="text-amber-300 font-bold">Currently Inspected Candidate: </span>
              <strong className="text-white">{currentAnalyzedUser.fullName} (@{currentAnalyzedUser.githubUsername})</strong>
            </div>
            <div className="flex items-center gap-2">
              <button
                onClick={() => handleTrackCurrentCandidate(false)}
                className="bg-slate-950 hover:bg-slate-800 border border-slate-700 text-amber-300 text-xs font-bold px-3.5 py-2 rounded-xl cursor-pointer"
              >
                🔖 Save Candidate
              </button>
              <button
                onClick={() => handleTrackCurrentCandidate(true)}
                className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-xs font-extrabold px-4 py-2 rounded-xl cursor-pointer"
              >
                ⭐ Shortlist Candidate
              </button>
            </div>
          </div>
        )}
      </section>

      {/* Two-Column Pipeline: Candidate Shortlist Table + Active Job Requirements */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <section className="lg:col-span-7 bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4">
          <h3 className="text-sm font-extrabold uppercase tracking-wider text-emerald-400">
            👥 Candidate Pipeline ({dashboard.candidates?.length || 0})
          </h3>
          {dashboard.candidates && dashboard.candidates.length !== 0 ? (
            <div className="space-y-3">
              {dashboard.candidates.map((cand) => (
                <div key={cand.id} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-sm text-white">{cand.candidateName}</span>
                      <span className="text-xs font-mono text-cyan-400">@{cand.githubUsername}</span>
                      {cand.shortlisted && (
                        <span className="text-[10px] font-bold bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 px-2 py-0.5 rounded">
                          ⭐ Shortlisted
                        </span>
                      )}
                    </div>
                    <div className="text-[11px] text-slate-400 mt-1">Stack: {cand.primaryLanguages}</div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      onClick={() => onInspectCandidate && onInspectCandidate(cand.githubUsername)}
                      className="text-xs bg-slate-900 hover:bg-slate-800 border border-slate-700 px-3 py-1.5 rounded-xl text-cyan-300 font-semibold cursor-pointer"
                    >
                      🔍 Inspect
                    </button>
                    <button
                      onClick={() => handleToggleShortlist(cand.id)}
                      className={`text-xs font-bold px-3 py-1.5 rounded-xl cursor-pointer border ${
                        cand.shortlisted
                          ? 'bg-rose-500/15 text-rose-300 border-rose-500/30'
                          : 'bg-emerald-500 text-slate-950 border-emerald-500'
                      }`}
                    >
                      {cand.shortlisted ? 'Remove Shortlist' : 'Shortlist'}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-xs text-slate-500 italic">No candidates saved yet. Search any developer above and click "Shortlist Candidate".</p>
          )}
        </section>

        <section className="lg:col-span-5 bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-5">
          <div className="space-y-3">
            <h3 className="text-sm font-extrabold uppercase tracking-wider text-amber-400">
              💼 Active Job Requirements ({dashboard.activeJobsCount})
            </h3>
            <form onSubmit={handlePostJob} className="space-y-2.5 bg-slate-950 p-4 rounded-2xl border border-slate-800 text-xs">
              <input type="text" required value={newJobTitle} onChange={(e) => setNewJobTitle(e.target.value)} placeholder="Job Title (e.g., Full Stack Developer)" className="w-full bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none" />
              <input type="text" required value={newJobSkills} onChange={(e) => setNewJobSkills(e.target.value)} placeholder="Required Skills (e.g., Java, Spring Boot, React)" className="w-full bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none" />
              <div className="flex gap-2">
                <input type="text" value={newJobExp} onChange={(e) => setNewJobExp(e.target.value)} placeholder="Experience Level" className="flex-grow bg-slate-900 border border-slate-800 rounded-xl px-3 py-2 text-white outline-none" />
                <button type="submit" className="bg-amber-500 hover:bg-amber-400 text-slate-950 font-extrabold px-4 py-2 rounded-xl cursor-pointer shrink-0">+ Post Job</button>
              </div>
            </form>

            <div className="space-y-2">
              {dashboard.jobs?.map((job) => (
                <div key={job.id} className="bg-slate-950 border border-slate-800 p-3 rounded-xl text-xs">
                  <div className="font-bold text-white">{job.roleTitle} <span className="text-slate-500 font-normal">({job.experienceLevel})</span></div>
                  <div className="text-[11px] font-mono text-amber-400 mt-0.5">Skills: {job.requiredSkillsCsv}</div>
                </div>
              ))}
            </div>
          </div>

          <div className="border-t border-slate-800 pt-4 space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-slate-400">🕒 Recent Recruiter Activity</h4>
            <ul className="space-y-1.5 text-xs text-slate-300">
              {dashboard.recentActivity?.map((act, i) => (
                <li key={i} className="bg-slate-950 border border-slate-800/80 px-3 py-2 rounded-xl">• {act}</li>
              ))}
            </ul>
          </div>
        </section>
        </div>
           {/* FEATURES 23 & 24: Privacy-First Candidate Search Engine & 360° Dossier Viewer */}
   <CandidateDiscoveryStudio
     currentAnalyzedUser={currentAnalyzedUser}
     onShortlistCandidate={async (cand) => {
       const res = await fetch('http://localhost:8086/api/v1/recruiter/candidates/track', {
         method: 'POST',
         headers: {
           'Content-Type': 'application/json',
           'X-Recruiter-Token': sessionToken,
         },
         body: JSON.stringify({
           githubUsername: cand.githubUsername,
           candidateName: cand.fullName,
           languages: cand.technicalSkillsCsv || cand.primaryLanguagesCsv,
           healthScore: 80,
           save: true,
           shortlist: true,
         }),
       });
       if (res.ok) setDashboard(await res.json());
     }}
   />
      {/* FEATURES 25 & 26: Configurable Match Score & Side-by-Side Candidate Comparison */}
   <RecruiterComparisonStudio defaultCandidate={currentAnalyzedUser?.githubUsername || 'torvalds'} />
    
        {/* FEATURES 27 & 28: Categorized Shortlisting & Saved Talent Collections */}
   <RecruiterShortlistAndCollections
     sessionToken={sessionToken}
     candidates={dashboard.candidates || []}
     savedCollections={dashboard.savedCollections || {}}
     onDashboardUpdated={(updatedDash) => setDashboard(updatedDash)}
     onInspectCandidate={onInspectCandidate}
   />

      {/* FEATURES 29 & 30: Job Requirement Manager & Private Recruiter Notes / Activity History */}
   <RecruiterJobsAndNotesStudio
     sessionToken={sessionToken}
     defaultCandidateUsername={currentAnalyzedUser?.githubUsername || 'torvalds'}
   />



      </div>
    
  );
}
