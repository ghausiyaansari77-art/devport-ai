
import React, { useState, useEffect } from 'react';
import PlatformJourneyStepper from './components/PlatformJourneyStepper';
  import EnterpriseGovernanceStudio from './components/EnterpriseGovernanceStudio';

import SkillRadarChart from './components/SkillRadarChart';
import LanguageDistributionPanel from './components/LanguageDistributionPanel';
import CodingActivityPanel from './components/CodingActivityPanel';
import RepositoryQualityPanel from './components/RepositoryQualityPanel';
import ReadmeAnalyzerPanel from './components/ReadmeAnalyzerPanel';
import StrengthWeaknessPanel from './components/StrengthWeaknessPanel';
import GitHubHealthPanel from './components/GitHubHealthPanel';
import ExecutiveBioStudio from './components/ExecutiveBioStudio';
import ResumeBuilderStudio from './components/ResumeBuilderStudio';
import ResumeBulletStudio from './components/ResumeBulletStudio';
import CareerRoadmapStudio from './components/CareerRoadmapStudio';
import JobMatcherStudio from './components/JobMatcherStudio';
import InterviewPrepStudio from './components/InterviewPrepStudio';
import ProjectRecommendationStudio from './components/ProjectRecommendationStudio';
 import ProgressAndCoachStudio from './components/ProgressAndCoachStudio';
import RecruiterPortal from './components/RecruiterPortal';
 import PortfolioBuilderStudio from './components/PortfolioBuilderStudio';

function App() {
  const [username, setUsername] = useState('');
  const [profile, setProfile] = useState(null);
  const [repos, setRepos] = useState([]);
  const [selectedRepoAnalysis, setSelectedRepoAnalysis] = useState(null);
  
  const [skillAssessment, setSkillAssessment] = useState(null);
  const [activeSkillCategory, setActiveSkillCategory] = useState('All');
  const [assessingSkills, setAssessingSkills] = useState(false);

  const [loading, setLoading] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [analyzingRepoName, setAnalyzingRepoName] = useState('');
  const [error, setError] = useState('');

  const [languageAnalytics, setLanguageAnalytics] = useState(null);
const [refreshingLangs, setRefreshingLangs] = useState(false);
  // Public Shared Portfolio Route (/u/:slug)
  const pathMatch = window.location.pathname.match(/^\/u\/([^/]+)/);
  const publicSlug = pathMatch ? decodeURIComponent(pathMatch.at(1)) : null;
  const [publicPortfolioData, setPublicPortfolioData] = useState(null);
  const [publicPortfolioErr, setPublicPortfolioErr] = useState('');

  useEffect(() => {
    if (!publicSlug) return;
    fetch(`http://localhost:8086/api/v1/portfolio/public/${publicSlug}`)
      .then(async (res) => {
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Portfolio is private or unavailable.');
        setPublicPortfolioData(data);
      })
      .catch((err) => setPublicPortfolioErr(err.message));
  }, [publicSlug]);

  if (publicSlug) {
    if (publicPortfolioErr) {
      return (
        <div className="min-h-screen bg-slate-950 text-white flex flex-col items-center justify-center p-6 text-center space-y-4">
          <div className="text-4xl">🔒</div>
          <h1 className="text-2xl font-extrabold">{publicPortfolioErr}</h1>
          <a href="/" className="bg-emerald-500 text-slate-950 font-bold text-xs px-5 py-2.5 rounded-xl">
            ← Back to DevPort AI Studio
          </a>
        </div>
      );
    }
    if (!publicPortfolioData) {
      return (
        <div className="min-h-screen bg-slate-950 text-slate-400 flex items-center justify-center text-xs font-mono">
          ⏳ Loading Public Portfolio for @{publicSlug}...
        </div>
      );
    }
    return (
      <div className="min-h-screen bg-slate-950 p-6 md:p-10">
        <div className="max-w-5xl mx-auto space-y-4">
          <div className="flex items-center justify-between text-xs text-slate-400">
            <span>🌐 DevPort Verified Public Portfolio</span>
            <a href="/" className="text-emerald-400 hover:underline font-bold">Open DevPort Studio ↗</a>
          </div>
          <PortfolioBuilderStudio username={publicPortfolioData.hero?.githubUsername || publicSlug} initialPublicMode={true} />
        </div>
      </div>
    );
  }

const fetchLanguageAnalytics = async (targetUser) => {
  try {
    const res = await fetch(`http://localhost:8086/api/v1/languages/analyze/${targetUser}`);
    if (res.ok) {
      const data = await res.json();
      setLanguageAnalytics(data);
    }
  } catch (e) {
    console.error('Language analytics error:', e);
  }
};

const handleRefreshLanguages = async () => {
  if (!profile?.githubUsername) return;
  setRefreshingLangs(true);
  try {
    const res = await fetch(`http://localhost:8086/api/v1/languages/refresh/${profile.githubUsername}`, {
      method: 'POST',
    });
    if (res.ok) {
      const data = await res.json();
      setLanguageAnalytics(data);
    }
  } finally {
    setRefreshingLangs(false);
  }
};
   const [codingActivity, setCodingActivity] = useState(null);
  const [refreshingActivity, setRefreshingActivity] = useState(false);

  const fetchCodingActivity = async (targetUser) => {
    try {
      const res = await fetch(`http://localhost:8086/api/v1/activity/analyze/${targetUser}`);
      if (res.ok) {
        const data = await res.json();
        setCodingActivity(data);
      }
    } catch (e) {
      console.error('Coding activity error:', e);
    }
  };

  const handleRefreshActivity = async () => {
    if (!profile?.githubUsername) return;
    setRefreshingActivity(true);
    try {
      const res = await fetch(`http://localhost:8086/api/v1/activity/refresh/${profile.githubUsername}`, {
        method: 'POST',
      });
      if (res.ok) {
        const data = await res.json();
        setCodingActivity(data);
      }
    } finally {
      setRefreshingActivity(false);
    }
  };

  const [qualityReport, setQualityReport] = useState(null);
const [evaluatingQualityRepo, setEvaluatingQualityRepo] = useState('');

const handleEvaluateQuality = async (repoName, forceRefresh = false) => {
  if (!profile?.githubUsername) return;
  setEvaluatingQualityRepo(repoName);
  setError('');
  try {
    const endpoint = forceRefresh
      ? `http://localhost:8086/api/v1/quality/refresh/${profile.githubUsername}/${repoName}`
      : `http://localhost:8086/api/v1/quality/evaluate/${profile.githubUsername}/${repoName}`;

    const response = await fetch(endpoint, { method: 'POST' });
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || 'Repository quality audit failed.');

    setQualityReport(data);
    setTimeout(() => {
      document.getElementById('repo-quality-report')?.scrollIntoView({ behavior: 'smooth' });
    }, 100);
  } catch (err) {
    setError(err.message);
  } finally {
    setEvaluatingQualityRepo('');
  }
};

 const [readmeReport, setReadmeReport] = useState(null);
const [analyzingReadmeRepo, setAnalyzingReadmeRepo] = useState('');
const [strengthWeaknessReport, setStrengthWeaknessReport] = useState(null);
const [refreshingInsights, setRefreshingInsights] = useState(false);

const fetchStrengthWeakness = async (targetUser) => {
  try {
    const res = await fetch(`http://localhost:8086/api/v1/insights/analyze/${targetUser}`);
    if (res.ok) {
      const data = await res.json();
      setStrengthWeaknessReport(data);
    }
  } catch (e) {
    console.error('Insights error:', e);
  }
};

const handleRefreshInsights = async () => {
  if (!profile?.githubUsername) return;
  setRefreshingInsights(true);
  try {
    const res = await fetch(`http://localhost:8086/api/v1/insights/refresh/${profile.githubUsername}`, {
      method: 'POST',
    });
    if (res.ok) {
      const data = await res.json();
      setStrengthWeaknessReport(data);
    }
  } finally {
    setRefreshingInsights(false);
  }
};

const [activeModule, setActiveModule] = useState('intelligence'); // 'intelligence' or 'career'
const [syncedProgress, setSyncedProgress] = useState(null);
const [githubHealthReport, setGithubHealthReport] = useState(null);
const [refreshingHealth, setRefreshingHealth] = useState(false);

const fetchGitHubHealth = async (targetUser) => {
  try {
    const res = await fetch(`http://localhost:8086/api/v1/health/evaluate/${targetUser}`);
    if (res.ok) {
      const data = await res.json();
      setGithubHealthReport(data);
    }
  } catch (e) {
    console.error('Health evaluation error:', e);
  }
};

const handleRefreshHealth = async () => {
  if (!profile?.githubUsername) return;
  setRefreshingHealth(true);
  try {
    const res = await fetch(`http://localhost:8086/api/v1/health/refresh/${profile.githubUsername}`, {
      method: 'POST',
    });
    if (res.ok) {
      const data = await res.json();
      setGithubHealthReport(data);
    }
  } finally {
    setRefreshingHealth(false);
  }
};


const handleAnalyzeReadme = async (repoName, forceRefresh = false) => {
  if (!profile?.githubUsername) return;
  setAnalyzingReadmeRepo(repoName);
  setError('');
  try {
    const endpoint = forceRefresh
      ? `http://localhost:8086/api/v1/readme/refresh/${profile.githubUsername}/${repoName}`
      : `http://localhost:8086/api/v1/readme/analyze/${profile.githubUsername}/${repoName}`;

    const response = await fetch(endpoint, { method: 'POST' });
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || 'README analysis failed.');

    setReadmeReport(data);
    setTimeout(() => {
      document.getElementById('readme-audit-report')?.scrollIntoView({ behavior: 'smooth' });
    }, 100);
  } catch (err) {
    setError(err.message);
  } finally {
    setAnalyzingReadmeRepo('');
  }
};





  const fetchReposList = async (targetUser) => {
    const reposRes = await fetch(`http://localhost:8086/api/v1/repos/list/${targetUser}`);
    const reposData = await reposRes.json();
    if (!reposRes.ok) {
      throw new Error(reposData.error || 'Failed to load repositories list.');
    }
    setRepos(Array.isArray(reposData) ? reposData : []);
  };

  const handleAnalyze = async (e) => {
    e.preventDefault();
    if (!username.trim()) return;
    setLoading(true);
    setError('');
    setSelectedRepoAnalysis(null);
    setSkillAssessment(null);
    setActiveSkillCategory('All');

    try {
      const targetUser = username.trim();
      const profileRes = await fetch(`http://localhost:8086/api/v1/profile/analyze/${targetUser}`);
      const profileData = await profileRes.json();
      if (!profileRes.ok) throw new Error(profileData.error || 'GitHub profile not found.');
      
      setProfile(profileData);
      await fetchReposList(targetUser);
      await fetchLanguageAnalytics(targetUser);
      await fetchCodingActivity(targetUser);
      await fetchStrengthWeakness(targetUser);
      await fetchGitHubHealth(targetUser);




    } catch (err) {
      setError(err.message);
      setProfile(null);
      setRepos([]);
    } finally {
      setLoading(false);
    }
  };
  const handleRefreshProfile = async () => {
    if (!profile?.githubUsername) return;
    setRefreshing(true);
    setError('');
    try {
      const response = await fetch(`http://localhost:8086/api/v1/profile/refresh/${profile.githubUsername}`, {
        method: 'POST',
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || 'Failed to refresh profile data.');
      setProfile(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setRefreshing(false);
    }
  };

  const handleDeepAnalyzeRepo = async (repoName, forceRefresh = false) => {
    if (!profile?.githubUsername) return;
    setAnalyzingRepoName(repoName);
    setError('');
    try {
      const endpoint = forceRefresh
        ? `http://localhost:8086/api/v1/repos/refresh/${profile.githubUsername}/${repoName}`
        : `http://localhost:8086/api/v1/repos/analyze/${profile.githubUsername}/${repoName}`;

      const response = await fetch(endpoint, { method: 'POST' });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || 'Repository analysis failed.');
      
      setSelectedRepoAnalysis(data);
      await fetchReposList(profile.githubUsername);

      setTimeout(() => {
        document.getElementById('repo-audit-report')?.scrollIntoView({ behavior: 'smooth' });
      }, 100);
    } catch (err) {
      setError(err.message);
    } finally {
      setAnalyzingRepoName('');
    }
  };

  const handleAssessSkills = async (forceRefresh = false) => {
    if (!profile?.githubUsername) return;
    setAssessingSkills(true);
    setError('');
    try {
      const endpoint = forceRefresh
        ? `http://localhost:8086/api/v1/skills/refresh/${profile.githubUsername}`
        : `http://localhost:8086/api/v1/skills/assess/${profile.githubUsername}`;

      const response = await fetch(endpoint, { method: 'POST' });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || 'AI Skill Assessment failed.');

      setSkillAssessment(data);
      setTimeout(() => {
        document.getElementById('skill-assessment-panel')?.scrollIntoView({ behavior: 'smooth' });
      }, 100);
    } catch (err) {
      setError(err.message);
    } finally {
      setAssessingSkills(false);
    }
  };

  const getScoreColor = (score) => {
    if (score >= 80) return 'text-emerald-400 border-emerald-500/40 bg-emerald-500/10';
    if (score >= 50) return 'text-amber-400 border-amber-500/40 bg-amber-500/10';
    return 'text-rose-400 border-rose-500/40 bg-rose-500/10';
  };

  const getProgressBarColor = (score) => {
    if (score >= 80) return 'bg-emerald-500';
    if (score >= 50) return 'bg-amber-500';
    return 'bg-rose-500';
  };

  const getProficiencyBadge = (level) => {
    if (level === 'Advanced') return 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30';
    if (level === 'Intermediate') return 'bg-cyan-500/10 text-cyan-400 border-cyan-500/30';
    return 'bg-amber-500/10 text-amber-400 border-amber-500/30';
  };

  const skillCategories = [
    'All',
    'Frontend Development',
    'Backend Development',
    'Programming',
    'Database',
    'DevOps',
    'Problem Solving',
    'Software Engineering',
  ];

  const filteredSkills = skillAssessment?.skills?.filter((s) =>
    activeSkillCategory === 'All' ? true : s.category?.toLowerCase() === activeSkillCategory.toLowerCase()
  ) || [];
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 font-sans p-6">
      
      {/* Top Navigation & Search Header */}
      <header className="max-w-6xl mx-auto mb-8 bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-2xl">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <div className="flex items-center space-x-2">
              <span className="bg-emerald-500 text-slate-950 text-xs font-extrabold px-2.5 py-1 rounded-md">AI ENGINE</span>
              <h1 className="text-xl font-bold tracking-tight">DevPort <span className="text-emerald-400">AI Architect</span></h1>
            </div>
            <p className="text-xs text-slate-400 mt-1">Developer Intelligence Engine • Profile, Repository & Interactive Skill Radar</p>
          </div>

          <form onSubmit={handleAnalyze} className="flex flex-wrap items-center gap-3">
            <input
              type="text"
              required
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="Enter GitHub username (e.g., torvalds)"
              className="bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-sm text-slate-100 outline-none focus:border-emerald-500 w-72"
            />
            <button
              type="submit"
              disabled={loading}
              className="bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-sm px-6 py-2.5 rounded-xl transition-all cursor-pointer"
            >
              {loading ? 'Analyzing...' : 'Analyze Profile'}
            </button>
          </form>
        </div>

        {error && (
          <div className="mt-4 bg-rose-950/50 border border-rose-500/40 text-rose-300 text-xs p-3 rounded-xl">
            ⚠️ {error}
          </div>
        )}
      </header>

      {loading && (
        <div className="max-w-4xl mx-auto text-center py-20 space-y-3">
          <div className="h-10 w-10 mx-auto rounded-full border-4 border-slate-800 border-t-emerald-500 animate-spin" />
          <p className="text-xs text-slate-400 font-mono">Fetching live GitHub profile data and repositories...</p>
        </div>
      )}
             
      {profile && !loading && (
        <main className="max-w-6xl mx-auto space-y-8">

          {/* Module Navigation Bar */}
     <div className="flex flex-wrap items-center gap-3 bg-slate-900 border border-slate-800 p-2 rounded-2xl">
      <button
       onClick={() => setActiveModule('intelligence')}
      className={`px-5 py-2.5 rounded-xl text-xs font-extrabold transition-all cursor-pointer ${
      activeModule === 'intelligence'
        ? 'bg-emerald-500 text-slate-950 shadow-md'
        : 'text-slate-400 hover:text-white'
    }`}
  >
       📊  GitHub Intelligence
      </button>
       <button
         onClick={() => setActiveModule('career')}
          className={`px-5 py-2.5 rounded-xl text-xs font-extrabold transition-all cursor-pointer ${
          activeModule === 'career'
           ? 'bg-purple-500 text-white shadow-md'
           : 'text-slate-400 hover:text-white'
             }`}
        >
    🚀  AI Career Suite
      </button>

      <button
  onClick={() => setActiveModule('recruiter')}
  className={`px-5 py-2.5 rounded-xl text-xs font-extrabold transition-all cursor-pointer ${
    activeModule === 'recruiter'
      ? 'bg-amber-500 text-slate-950 shadow-md'
      : 'text-slate-400 hover:text-white'
  }`}
>
  🏢 Recruiter Portal
</button>

<button
  onClick={() => setActiveModule('portfolio')}
  className={`px-5 py-2.5 rounded-xl text-xs font-extrabold transition-all cursor-pointer ${
    activeModule === 'portfolio'
      ? 'bg-cyan-500 text-slate-950 shadow-md'
      : 'text-slate-400 hover:text-white'
  }`}
>
  🎨 Portfolio Builder
</button>
  

       <button
  type="button"
  onClick={() => setActiveModule('governance')}
  className={`px-4 py-2 rounded-xl text-xs font-extrabold transition-all cursor-pointer ${
    activeModule === 'governance'
      ? 'bg-amber-500 text-slate-950 shadow-lg'
      : 'bg-slate-900 text-slate-300 hover:text-white border border-slate-800'
  }`}
>
  ⚙️ SaaS & Governance
</button>


       </div>

                <PlatformJourneyStepper
           activeModule={activeModule}
           setActiveModule={setActiveModule}
           username={username}
           hasProfileData={Boolean(profile)}
         />

          {activeModule === 'governance' ? (
            <EnterpriseGovernanceStudio username={username} />
                    ) : activeModule === 'portfolio' ? (
            <div className="space-y-8">
              <PortfolioBuilderStudio username={profile.githubUsername} />
              <PortfolioReposAndSocialsStudio username={profile.githubUsername} />
              <PortfolioConnectAndSeoStudio username={profile.githubUsername} />
              <PortfolioPdfAndAnalyticsStudio username={profile.githubUsername} />
            </div>
          ) : activeModule === 'recruiter' ? (
            <>
              <RecruiterPortal
                currentAnalyzedUser={profile}
                onInspectCandidate={(ghUser) => {
                  setUsername(ghUser);
                  setActiveModule('intelligence');
                }}
              />

              <div className="flex justify-end pt-4">
                <button
                  type="button"
                  onClick={() => { setActiveModule('portfolio'); window.scrollTo({ top: document.body.scrollHeight, behavior: 'smooth' }); }}
                  className="bg-gradient-to-r from-cyan-500 to-indigo-500 text-white font-extrabold text-xs px-6 py-3 rounded-xl shadow-lg cursor-pointer"
                >
                  Next Step (Step 7): Open Candidate Portfolio & Send Recruiter Inquiry →
                </button>
              </div>
            </>

         
          ) : activeModule === 'career' ? (

         <div className="space-y-8">
           <ExecutiveBioStudio username={profile.githubUsername} />
           <ResumeBuilderStudio username={profile.githubUsername} />
           <ResumeBulletStudio username={profile.githubUsername} repos={repos} />
           <CareerRoadmapStudio username={profile.githubUsername} />
            <JobMatcherStudio username={profile.githubUsername} />
           <InterviewPrepStudio username={profile.githubUsername} />
            <ProjectRecommendationStudio
             username={profile.githubUsername}
             onProjectAdded={(updated) => setSyncedProgress(updated)}
           />
           <ProgressAndCoachStudio
             username={profile.githubUsername}
             externalProgress={syncedProgress}
           />

           <div className="flex justify-end pt-4">
  <button
    type="button"
    onClick={() => { setActiveModule('portfolio'); window.scrollTo({ top: 0, behavior: 'smooth' }); }}
    className="bg-gradient-to-r from-purple-500 to-indigo-500 text-white font-extrabold text-xs px-6 py-3 rounded-xl shadow-lg cursor-pointer"
  >
    Next Step (Steps 5–6): Customize & Publish Live Portfolio →
  </button>
</div>

         </div>
       ) : (

        <>
          

          
         
          {/* FEATURE 1: Profile Summary & Health Score */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <section className="lg:col-span-2 bg-slate-900 border border-slate-800 rounded-3xl p-7 flex flex-col justify-between shadow-xl">
              <div className="flex flex-col sm:flex-row items-center sm:items-start gap-6">
                <img
                  src={profile.avatarUrl}
                  alt={profile.fullName}
                  className="w-24 h-24 rounded-2xl border-2 border-emerald-500/40 shadow-lg"
                />
                <div className="space-y-2 text-center sm:text-left flex-grow">
                  <div className="flex flex-wrap items-center justify-center sm:justify-start gap-3">
                    <h2 className="text-2xl font-extrabold">{profile.fullName}</h2>
                    <a
                      href={profile.profileUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="text-xs font-mono bg-slate-950 border border-slate-700 px-3 py-1 rounded-full text-emerald-400 hover:underline"
                    >
                      @{profile.githubUsername} ↗
                    </a>
                  </div>
                  
                  <p className="text-sm text-slate-300 leading-relaxed">
                    {profile.bio || <span className="italic text-slate-500">No bio provided on GitHub profile.</span>}
                  </p>

                  <div className="flex flex-wrap items-center justify-center sm:justify-start gap-4 pt-2 text-xs text-slate-400">
                    <span>📍 {profile.location || 'Location Missing'}</span>
                    <span>⏳ Account Age: <strong className="text-slate-200">{profile.accountAge}</strong></span>
                    <span className={`px-2.5 py-0.5 rounded-full font-semibold ${profile.hasProfileReadme ? 'bg-emerald-500/10 text-emerald-400' : 'bg-rose-500/10 text-rose-400'}`}>
                      {profile.hasProfileReadme ? '✅ Profile README Active' : '❌ Profile README Missing'}
                    </span>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-3 gap-4 mt-6 pt-6 border-t border-slate-800 text-center">
                <div className="bg-slate-950 border border-slate-800/80 p-3 rounded-2xl">
                  <div className="text-xl font-black text-slate-100">{profile.publicReposCount}</div>
                  <div className="text-[11px] text-slate-400 uppercase tracking-wider mt-0.5">Public Repos</div>
                </div>
                <div className="bg-slate-950 border border-slate-800/80 p-3 rounded-2xl">
                  <div className="text-xl font-black text-slate-100">{profile.followersCount}</div>
                  <div className="text-[11px] text-slate-400 uppercase tracking-wider mt-0.5">Followers</div>
                </div>
                <div className="bg-slate-950 border border-slate-800/80 p-3 rounded-2xl">
                  <div className="text-xl font-black text-slate-100">{profile.followingCount}</div>
                  <div className="text-[11px] text-slate-400 uppercase tracking-wider mt-0.5">Following</div>
                </div>
              </div>
            </section>

            <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 flex flex-col justify-between shadow-xl">
              <div>
                <div className="flex items-center justify-between mb-4">
                  <h3 className="text-xs font-bold uppercase tracking-wider text-slate-400">Developer Profile Health</h3>
                  <button
                    onClick={handleRefreshProfile}
                    disabled={refreshing}
                    className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3 py-1.5 rounded-xl text-emerald-400 font-semibold transition-all cursor-pointer"
                  >
                    {refreshing ? 'Refreshing...' : '🔄 Refresh Live'}
                  </button>
                </div>

                <div className={`border rounded-2xl p-6 text-center my-2 ${getScoreColor(profile.profileHealthScore)}`}>
                  <div className="text-5xl font-black">{profile.profileHealthScore}<span className="text-xl opacity-60">/100</span></div>
                  <div className="w-full h-2.5 bg-slate-950 rounded-full overflow-hidden mt-4">
                    <div
                      style={{ width: `${profile.profileHealthScore}%` }}
                      className={`h-full transition-all duration-500 ${getProgressBarColor(profile.profileHealthScore)}`}
                    />
                  </div>
                </div>
              </div>

              <button
                onClick={() => handleAssessSkills(false)}
                disabled={assessingSkills}
                className="w-full mt-4 bg-gradient-to-r from-emerald-500 to-cyan-500 hover:opacity-90 text-slate-950 font-extrabold text-xs py-3 px-4 rounded-xl shadow-lg transition-all cursor-pointer"
              >
                {assessingSkills ? '🧠 Synthesizing Skill Radar...' : '✨ Run AI Skill Assessment & Radar'}
              </button>
            </section>
          </div>
          {/* FEATURE 3 & 4: Interactive Skill Radar Chart & Historical Assessment */}
          {skillAssessment && (
            <section id="skill-assessment-panel" className="bg-slate-900 border-2 border-cyan-500/40 rounded-3xl p-7 shadow-2xl space-y-6">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
                <div>
                  <div className="flex items-center gap-3">
                    <span className="bg-cyan-500/20 text-cyan-400 border border-cyan-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                      Features 3 & 4 • Interactive Skill Radar
                    </span>
                    <h3 className="text-2xl font-extrabold text-white">Skill Radar & Historical Progress</h3>
                  </div>
                  <p className="text-xs text-slate-300 mt-2 max-w-3xl leading-relaxed">
                    {skillAssessment.overallEngineeringSummary}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-3 shrink-0">
                  <span className="text-xs font-mono bg-slate-950 border border-slate-800 px-3 py-1.5 rounded-xl text-cyan-400">
                    Run #{skillAssessment.assessmentRunCount || 1} • 📦 {skillAssessment.repositoriesScannedCount} Repos
                  </span>
                  <button
                    onClick={() => handleAssessSkills(true)}
                    disabled={assessingSkills}
                    className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-cyan-400 font-semibold cursor-pointer"
                  >
                    {assessingSkills ? 'Re-Assessing...' : '🔄 Re-Assess & Compare'}
                  </button>
                </div>
              </div>

              {/* Interactive 7-Axis Radar Visualization Component */}
              <SkillRadarChart
                currentScores={skillAssessment.radarCategoryScores}
                previousScores={skillAssessment.previousRadarScores}
                skills={skillAssessment.skills}
                onSelectCategory={(cat) => setActiveSkillCategory(cat)}
              />

              {/* 7 Domain Filter Tabs */}
              <div className="flex flex-wrap gap-2 pt-2">
                {skillCategories.map((cat) => (
                  <button
                    key={cat}
                    onClick={() => setActiveSkillCategory(cat)}
                    className={`px-3.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer border ${
                      activeSkillCategory === cat
                        ? 'bg-cyan-500 text-slate-950 border-cyan-500'
                        : 'bg-slate-950 text-slate-400 border-slate-800 hover:border-slate-700'
                    }`}
                  >
                    {cat}
                  </button>
                ))}
              </div>

              {/* Individual Assessed Skill Cards with Beginner/Intermediate/Advanced & Delta */}
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                {filteredSkills.map((skill, idx) => (
                  <div key={idx} className="bg-slate-950 border border-slate-800 rounded-2xl p-4 space-y-3">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <span className="text-base font-extrabold text-slate-100">{skill.skillName}</span>
                        <div className="flex flex-wrap items-center gap-1.5 mt-1">
                          <span className={`text-[10px] font-bold px-2 py-0.5 rounded border ${getProficiencyBadge(skill.proficiencyLevel)}`}>
                            {skill.proficiencyLevel || 'Intermediate'}
                          </span>
                          <span className="text-[10px] font-mono text-slate-400">
                            {skill.category}
                          </span>
                        </div>
                      </div>

                      <div className="text-right shrink-0">
                        <span className="text-sm font-black text-emerald-400">{skill.estimatedScore}/100</span>
                        {skill.scoreDelta !== null && skill.scoreDelta !== undefined && (
                          <div className={`text-[10px] font-extrabold ${skill.scoreDelta > 0 ? 'text-emerald-400' : skill.scoreDelta < 0 ? 'text-rose-400' : 'text-slate-500'}`}>
                            {skill.scoreDelta > 0 ? `+${skill.scoreDelta} pts` : skill.scoreDelta < 0 ? `${skill.scoreDelta} pts` : '0 pts'}
                          </div>
                        )}
                      </div>
                    </div>

                    <div className="w-full h-2 bg-slate-900 rounded-full overflow-hidden">
                      <div
                        style={{ width: `${skill.estimatedScore}%` }}
                        className={`h-full ${getProgressBarColor(skill.estimatedScore)}`}
                      />
                    </div>

                    <div className="flex items-center justify-between text-[11px] text-slate-400">
                      <span>Confidence: <strong className="text-slate-200">{skill.confidenceLevel}</strong></span>
                      {skill.previousScore !== null && skill.previousScore !== undefined && (
                        <span>Prev: {skill.previousScore}/100</span>
                      )}
                    </div>
                    <p className="text-[11px] text-slate-400 leading-relaxed border-t border-slate-900 pt-2">
                      🔍 {skill.evidenceSource}
                    </p>
                  </div>
                ))}
              </div>

              <div className="bg-amber-950/20 border border-amber-500/30 rounded-2xl p-4 text-xs text-amber-300/90 flex items-start gap-3">
                <span className="text-base">ℹ️</span>
                <p>{skillAssessment.assessmentDisclaimer}</p>
              </div>
            </section>
          )}     

          {/* FEATURE 5: Advanced Language Distribution & Timeline */}
          <LanguageDistributionPanel
            analytics={languageAnalytics}
            onRefresh={handleRefreshLanguages}
            refreshing={refreshingLangs}
          />
         
          {/* FEATURE 6: Coding Activity & Contribution Trends */}
         <CodingActivityPanel
           activity={codingActivity}
          onRefresh={handleRefreshActivity}
           refreshing={refreshingActivity}
           />

        

          {/* Missing Info & Improvement Suggestions */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-xl">
              <h3 className="text-sm font-bold uppercase tracking-wider text-rose-400 mb-4">⚠️ Missing Profile Information</h3>
              {profile.missingInformation && profile.missingInformation.length > 0 ? (
                <ul className="space-y-2.5">
                  {profile.missingInformation.map((item, index) => (
                    <li key={index} className="bg-slate-950 border border-rose-500/20 px-4 py-3 rounded-xl text-xs text-slate-300 flex items-center gap-3">
                      <span className="text-rose-400 font-bold">✖</span>
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              ) : (
                <div className="bg-emerald-950/20 border border-emerald-500/30 p-4 rounded-xl text-xs text-emerald-400">
                  Excellent! Your profile contains all essential information.
                </div>
              )}
            </section>

            <section className="bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-xl">
              <h3 className="text-sm font-bold uppercase tracking-wider text-amber-400 mb-4">💡 Profile Improvement Suggestions</h3>
              {profile.improvementSuggestions && profile.improvementSuggestions.length > 0 ? (
                <ul className="space-y-2.5">
                  {profile.improvementSuggestions.map((tip, index) => (
                    <li key={index} className="bg-slate-950 border border-amber-500/20 px-4 py-3 rounded-xl text-xs text-slate-300 flex items-start gap-3">
                      <span className="text-amber-400 font-bold">➔</span>
                      <span>{tip}</span>
                    </li>
                  ))}
                </ul>
              ) : (
                <div className="bg-emerald-950/20 border border-emerald-500/30 p-4 rounded-xl text-xs text-emerald-400">
                  Your GitHub profile is fully optimized for recruiters!
                </div>
              )}
            </section>
          </div>

          {/* FEATURE 2: Polished Evidence-Based Deep Repository Audit Panel */}
          {selectedRepoAnalysis && (
            <section id="repo-audit-report" className="bg-slate-900 border-2 border-emerald-500/40 rounded-3xl p-7 shadow-2xl space-y-6">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-800 pb-4">
                <div>
                  <div className="flex items-center gap-3">
                    <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
                      Evidence-Based AI Audit
                    </span>
                    <h3 className="text-2xl font-extrabold text-white">{selectedRepoAnalysis.repoName}</h3>
                  </div>
                  <p className="text-xs text-slate-400 mt-1">
                    Last Updated: {selectedRepoAnalysis.lastUpdated} • ⭐ {selectedRepoAnalysis.starsCount} Stars • 🍴 {selectedRepoAnalysis.forksCount} Forks
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-3">
                  <div className={`px-4 py-1.5 rounded-xl border font-extrabold text-sm ${getScoreColor(selectedRepoAnalysis.engineeringScore)}`}>
                    Engineering Score: {selectedRepoAnalysis.engineeringScore}/100
                  </div>
                  <button
                    onClick={() => handleDeepAnalyzeRepo(selectedRepoAnalysis.repoName, true)}
                    disabled={analyzingRepoName === selectedRepoAnalysis.repoName}
                    className="text-xs bg-slate-950 hover:bg-slate-800 border border-slate-700 px-3.5 py-2 rounded-xl text-emerald-400 font-semibold cursor-pointer"
                  >
                    {analyzingRepoName === selectedRepoAnalysis.repoName ? 'Re-Scanning...' : '🔄 Re-Scan Repo'}
                  </button>
                  <button
                    onClick={() => setSelectedRepoAnalysis(null)}
                    className="text-xs bg-slate-950 hover:bg-rose-950/40 border border-slate-800 px-3 py-2 rounded-xl text-slate-400 hover:text-rose-400 cursor-pointer"
                  >
                    Close ✕
                  </button>
                </div>
              </div>

              <div className="flex flex-wrap gap-3 text-xs">
                <span className={`px-3 py-1.5 rounded-xl border font-semibold ${selectedRepoAnalysis.hasReadme ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400' : 'bg-rose-500/10 border-rose-500/30 text-rose-400'}`}>
                  {selectedRepoAnalysis.hasReadme ? '✅ README.md Verified' : '❌ Missing README.md'}
                </span>
                <span className={`px-3 py-1.5 rounded-xl border font-semibold ${selectedRepoAnalysis.hasTests ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400' : 'bg-amber-500/10 border-amber-500/30 text-amber-400'}`}>
                  {selectedRepoAnalysis.hasTests ? '✅ Automated Tests Found' : '⚠️ No Test Suite Found'}
                </span>
                <span className="px-3 py-1.5 rounded-xl border bg-sky-500/10 border-sky-500/30 text-sky-400 font-mono">
                  📦 Config: {selectedRepoAnalysis.detectedConfigFile}
                </span>
                <span className="px-3 py-1.5 rounded-xl border bg-purple-500/10 border-purple-500/30 text-purple-300 font-mono">
                  💻 Source Inspected: {selectedRepoAnalysis.inspectedSourceFile}
                </span>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                <div className="md:col-span-2 bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-2">
                  <h4 className="text-xs font-bold uppercase tracking-wider text-emerald-400">Project Overview (Grounded in Evidence)</h4>
                  <p className="text-sm text-slate-300 leading-relaxed">{selectedRepoAnalysis.aiProjectOverview}</p>
                </div>

                <div className="bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-3">
                  <h4 className="text-xs font-bold uppercase tracking-wider text-sky-400">Verified Technology Stack</h4>
                  <div className="flex flex-wrap gap-2">
                    {selectedRepoAnalysis.technologyStack?.map((tech, idx) => (
                      <span key={idx} className="text-xs font-mono bg-slate-900 border border-slate-700 px-2.5 py-1 rounded-lg text-slate-200">
                        {tech}
                      </span>
                    ))}
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div className="bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-3">
                  <h4 className="text-xs font-bold uppercase tracking-wider text-purple-400">🏛️ Architecture & Code Quality Observations</h4>
                  <ul className="space-y-2 text-xs text-slate-300">
                    {selectedRepoAnalysis.architectureObservations?.map((obs, idx) => (
                      <li key={idx} className="flex items-start gap-2.5">
                        <span className="text-purple-400 font-bold">•</span>
                        <span>{obs}</span>
                      </li>
                    ))}
                  </ul>
                </div>

                <div className="bg-slate-950 border border-slate-800 p-5 rounded-2xl space-y-3">
                  <h4 className="text-xs font-bold uppercase tracking-wider text-amber-400">🚀 Engineering Improvement Suggestions</h4>
                  <ul className="space-y-2 text-xs text-slate-300">
                    {selectedRepoAnalysis.improvementSuggestions?.map((sug, idx) => (
                      <li key={idx} className="flex items-start gap-2.5">
                        <span className="text-amber-400 font-bold">➔</span>
                        <span>{sug}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            </section>
          )}

                  {/* FEATURE 7: 8-Dimension Repository Quality Report */}
              <RepositoryQualityPanel
             report={qualityReport}
             onRefresh={() => handleEvaluateQuality(qualityReport.repoName, true)}
             onClose={() => setQualityReport(null)}
             refreshing={evaluatingQualityRepo === qualityReport?.repoName}
        />

        <ReadmeAnalyzerPanel
  report={readmeReport}
  onRefresh={() => handleAnalyzeReadme(readmeReport.repoName, true)}
  onClose={() => setReadmeReport(null)}
  refreshing={analyzingReadmeRepo === readmeReport?.repoName}
/>

<StrengthWeaknessPanel
  report={strengthWeaknessReport}
  onRefresh={handleRefreshInsights}
  refreshing={refreshingInsights}
/>
       <GitHubHealthPanel
         healthReport={githubHealthReport}
         onRefresh={handleRefreshHealth}
         refreshing={refreshingHealth}
       />



          {/* Public Repositories Grid */}
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold tracking-tight">Public Repositories ({repos.length})</h3>
              <span className="text-xs text-slate-400">Click "Deep Analyze" to inspect source code, file tree & architecture</span>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
              {repos.map((repo, idx) => (
                <div key={idx} className={`bg-slate-900 border rounded-2xl p-5 flex flex-col justify-between shadow-lg transition-all ${repo.isAudited ? 'border-emerald-500/40' : 'border-slate-800 hover:border-slate-700'}`}>
                  <div className="space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <a href={repo.htmlUrl} target="_blank" rel="noreferrer" className="font-bold text-base text-emerald-400 hover:underline truncate">
                        {repo.name}
                      </a>
                      {repo.isAudited ? (
                        <span className="text-[10px] font-bold bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 px-2 py-0.5 rounded-md shrink-0">
                          ✅ Audited ({repo.engineeringScore}/100)
                        </span>
                      ) : (
                        <span className="text-xs font-mono text-slate-400 shrink-0">⭐ {repo.stars}</span>
                      )}
                    </div>
                    <p className="text-xs text-slate-400 line-clamp-2 leading-relaxed">{repo.description}</p>
                  </div>

                  <div className="pt-4 mt-4 border-t border-slate-800 flex items-center justify-between">
                    <span className="text-[11px] font-mono text-slate-400">{repo.language}</span>
                                       <div className="flex items-center gap-2">
                      <button
                        onClick={() => handleEvaluateQuality(repo.name)}
                        disabled={evaluatingQualityRepo === repo.name}
                        className="px-2.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer border bg-indigo-500/10 hover:bg-indigo-500 hover:text-white text-indigo-400 border-indigo-500/30"
                      >
                        {evaluatingQualityRepo === repo.name ? 'Auditing...' : '🛡️ Quality'}
                      </button>
                                              <button
                        onClick={() => handleAnalyzeReadme(repo.name)}
                        disabled={analyzingReadmeRepo === repo.name}
                        className="px-2.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer border bg-teal-500/10 hover:bg-teal-500 hover:text-slate-950 text-teal-400 border-teal-500/30"
                      >
                        {analyzingReadmeRepo === repo.name ? 'Checking...' : '📄 README'}
                      </button>

                      <button
                        onClick={() => handleDeepAnalyzeRepo(repo.name)}
                        disabled={analyzingRepoName === repo.name}
                        className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer border ${
                          repo.isAudited
                            ? 'bg-emerald-500 text-slate-950 border-emerald-500 hover:bg-emerald-400'
                            : 'bg-emerald-500/10 hover:bg-emerald-500 hover:text-slate-950 text-emerald-400 border-emerald-500/30'
                        }`}
                      >
                        {analyzingRepoName === repo.name ? 'Scanning Code...' : repo.isAudited ? '📄 View Audit' : '🔍 Deep Analyze'}
                      </button>
                    </div>


                  </div>
                </div>
              ))}

              <div className="flex justify-end pt-4">
  <button
    type="button"
    onClick={() => { setActiveModule('career'); window.scrollTo({ top: 0, behavior: 'smooth' }); }}
    className="bg-gradient-to-r from-emerald-500 to-cyan-500 text-slate-950 font-extrabold text-xs px-6 py-3 rounded-xl shadow-lg cursor-pointer"
  >
    Next Step (Step 4): Generate AI Resume, Bio & Career Roadmap →
  </button>
</div>

            </div>
          </section>
                   </>
       )}

        </main>
      )}
    </div>
  );
}

export default App;
