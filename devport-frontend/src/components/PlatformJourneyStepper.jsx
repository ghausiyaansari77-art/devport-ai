import React, { useState } from 'react';

const DEVELOPER_STEPS = [
  { step: 1, title: 'GitHub Connect', desc: 'Sign in & link GitHub handle', module: 'intelligence' },
  { step: 2, title: 'Repo & Profile Sync', desc: 'Fetch public repos & activity', module: 'intelligence' },
  { step: 3, title: 'AI Code & Skill Audit', desc: 'Verify skills & health score', module: 'intelligence' },
  { step: 4, title: 'AI Career Suite', desc: 'Build ATS resume, bio & roadmap', module: 'career' },
  { step: 5, title: 'Portfolio Builder', desc: 'Customize theme & featured repos', module: 'portfolio' },
  { step: 6, title: 'Publish Live URL', desc: 'Generate /u/username share link', module: 'portfolio' },
  { step: 7, title: 'Career Opportunities', desc: 'Receive recruiter inquiries', module: 'portfolio' },
];

const RECRUITER_STEPS = [
  { step: 1, title: 'Recruiter Login', desc: 'Access B2B hiring workspace', module: 'recruiter' },
  { step: 2, title: 'Job Requirement', desc: 'Post role & required tech stack', module: 'recruiter' },
  { step: 3, title: 'Candidate Search', desc: 'AI-match consented developers', module: 'recruiter' },
  { step: 4, title: 'Candidate Analysis', desc: 'Inspect verified code & skills', module: 'recruiter' },
  { step: 5, title: 'Candidate Compare', desc: 'Side-by-side matrix evaluation', module: 'recruiter' },
  { step: 6, title: 'Shortlisting', desc: 'Move top talent to shortlist', module: 'recruiter' },
  { step: 7, title: 'Direct Contact', desc: 'Visit portfolio & send inquiry', module: 'portfolio' },
];

export default function PlatformJourneyStepper({
  activeModule,
  setActiveModule,
  username,
  hasProfileData,
}) {
  const [journeyMode, setJourneyMode] = useState(
    activeModule === 'recruiter' ? 'recruiter' : 'developer'
  );
  const [collapsed, setCollapsed] = useState(false);

  const steps = journeyMode === 'developer' ? DEVELOPER_STEPS : RECRUITER_STEPS;

  // Determine current active step dynamically based on user's real progress
  const getCurrentStepNumber = () => {
    if (journeyMode === 'recruiter') {
      if (activeModule === 'portfolio') return 7;
      return activeModule === 'recruiter' ? 3 : 1;
    }
    if (!username || !hasProfileData) return 1;
    if (activeModule === 'intelligence') return 3;
    if (activeModule === 'career') return 4;
    if (activeModule === 'portfolio') return 6;
    return 2;
  };

  const currentStep = getCurrentStepNumber();

  const handleStepClick = (item) => {
    setActiveModule(item.module);
    if (item.step === 6 && username) {
      window.scrollTo({ top: 320, behavior: 'smooth' });
    } else if (item.step === 7) {
      window.scrollTo({ top: document.body.scrollHeight, behavior: 'smooth' });
    }
  };

  return (
    <section className="bg-slate-900/90 border border-slate-800 rounded-2xl p-4 shadow-lg space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <span className="text-[10px] font-extrabold uppercase tracking-wider px-2.5 py-1 rounded-md bg-emerald-500/15 text-emerald-400 border border-emerald-500/30">
            End-to-End Platform Workflow
          </span>

          <div className="flex bg-slate-950 p-1 rounded-xl border border-slate-800 text-xs font-bold">
            <button
              type="button"
              onClick={() => {
                setJourneyMode('developer');
                if (activeModule === 'recruiter') setActiveModule('intelligence');
              }}
              className={`px-3 py-1 rounded-lg cursor-pointer transition-all ${
                journeyMode === 'developer'
                  ? 'bg-emerald-500 text-slate-950'
                  : 'text-slate-400 hover:text-white'
              }`}
            >
              👨‍💻 Developer Journey (7 Steps)
            </button>
            <button
              type="button"
              onClick={() => {
                setJourneyMode('recruiter');
                setActiveModule('recruiter');
              }}
              className={`px-3 py-1 rounded-lg cursor-pointer transition-all ${
                journeyMode === 'recruiter'
                  ? 'bg-indigo-500 text-white'
                  : 'text-slate-400 hover:text-white'
              }`}
            >
              🏢 Recruiter Journey (7 Steps)
            </button>
          </div>
        </div>

        <button
          type="button"
          onClick={() => setCollapsed(!collapsed)}
          className="text-[11px] font-bold text-slate-400 hover:text-white px-2.5 py-1 rounded-lg bg-slate-950 border border-slate-800 cursor-pointer"
        >
          {collapsed ? '▼ Show Workflow Map' : '▲ Minimize'}
        </button>
      </div>

      {!collapsed && (
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-2 pt-1">
          {steps.map((item) => {
            const isCompleted = item.step < currentStep;
            const isCurrent = item.step === currentStep;
            return (
              <button
                key={item.step}
                type="button"
                onClick={() => handleStepClick(item)}
                className={`text-left p-2.5 rounded-xl border transition-all cursor-pointer flex flex-col justify-between ${
                  isCurrent
                    ? 'bg-emerald-500/15 border-emerald-500 text-white shadow-md'
                    : isCompleted
                    ? 'bg-slate-950 border-emerald-500/30 text-slate-200'
                    : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700'
                }`}
              >
                <div className="flex items-center justify-between text-[10px] font-mono mb-1">
                  <span className={isCurrent ? 'text-emerald-400 font-bold' : 'text-slate-500'}>
                    STEP {item.step}
                  </span>
                  <span>{isCompleted ? '✅' : isCurrent ? '🔵' : '→'}</span>
                </div>
                <div className="text-xs font-extrabold leading-tight">{item.title}</div>
                <div className="text-[10px] text-slate-400 mt-1 line-clamp-1">{item.desc}</div>
              </button>
            );
          })}
        </div>
      )}
    </section>
  );
}
