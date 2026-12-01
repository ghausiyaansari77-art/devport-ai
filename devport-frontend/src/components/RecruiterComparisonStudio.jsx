import React, { useState } from 'react';

export default function RecruiterComparisonStudio({ defaultCandidate = '' }) {
  // Feature 25: Configurable Candidate Match Score States
  const [candUsername, setCandUsername] = useState(defaultCandidate || 'torvalds');
  const [jobRole, setJobRole] = useState('Full Stack Developer');
  const [requiredSkills, setRequiredSkills] = useState('JavaScript, React, Node.js, C, REST APIs');
  const [skillWeight, setSkillWeight] = useState(40);
  const [projectWeight, setProjectWeight] = useState(25);
  const [evidenceWeight, setEvidenceWeight] = useState(20);
  const [docWeight, setDocWeight] = useState(15);

  const [matchResult, setMatchResult] = useState(null);
  const [evaluatingMatch, setEvaluatingMatch] = useState(false);

  // Feature 26: Side-by-Side Candidate Comparison States
  const [candA, setCandA] = useState(defaultCandidate || 'torvalds');
  const [candB, setCandB] = useState('gaearon');
  const [candC, setCandC] = useState('');
  const [focusSkills, setFocusSkills] = useState('JavaScript, React, C, Backend, Documentation');

  const [comparisonData, setComparisonData] = useState(null);
  const [comparing, setComparing] = useState(false);

  const handleComputeMatch = async (e) => {
    e.preventDefault();
    if (!candUsername.trim()) return;
    setEvaluatingMatch(true);
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/evaluate/match-score', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          githubUsername: candUsername.trim(),
          jobRole,
          requiredSkills,
          skillWeight: Number(skillWeight),
          projectWeight: Number(projectWeight),
          evidenceWeight: Number(evidenceWeight),
          docWeight: Number(docWeight),
        }),
      });
      const data = await res.json();
      if (res.ok) setMatchResult(data);
    } finally {
      setEvaluatingMatch(false);
    }
  };

  const handleCompareCandidates = async (e) => {
    e.preventDefault();
    const list = [candA, candB, candC].map((u) => u.trim()).filter(Boolean);
    if (list.length < 2) return;

    setComparing(true);
    try {
      const res = await fetch('http://localhost:8086/api/v1/recruiter/evaluate/compare', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          usernames: list,
          focusSkills,
        }),
      });
      const data = await res.json();
      if (res.ok) setComparisonData(data);
    } finally {
      setComparing(false);
    }
  };
  return (
    <div className="space-y-8">
      {/* FEATURE 25: Configurable & Explainable Candidate Match Score */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3">
            <span className="bg-amber-500/20 text-amber-400 border border-amber-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Explainable Scoring Engine
            </span>
            <h2 className="text-2xl font-extrabold text-white">Configurable Candidate Match Score</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Customize evaluation weights across 4 engineering pillars and inspect underlying GitHub evidence links
          </p>
        </div>

        <form onSubmit={handleComputeMatch} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-4 text-xs">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            <input
              type="text"
              required
              value={candUsername}
              onChange={(e) => setCandUsername(e.target.value)}
              placeholder="Candidate GitHub Username"
              className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-amber-500"
            />
            <input
              type="text"
              required
              value={jobRole}
              onChange={(e) => setJobRole(e.target.value)}
              placeholder="Target Role (e.g., Full Stack Developer)"
              className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-amber-500"
            />
            <input
              type="text"
              required
              value={requiredSkills}
              onChange={(e) => setRequiredSkills(e.target.value)}
              placeholder="Required Skills (comma-separated)"
              className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-amber-500"
            />
          </div>

          {/* Configurable Weight Controls */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-1">
            <div className="bg-slate-900 border border-slate-800 p-3 rounded-xl">
              <div className="flex justify-between text-[11px] text-slate-400 mb-1">
                <span>Skills Weight</span>
                <strong className="text-emerald-400">{skillWeight}%</strong>
              </div>
              <input type="range" min="10" max="70" value={skillWeight} onChange={(e) => setSkillWeight(e.target.value)} className="w-full accent-emerald-500" />
            </div>

            <div className="bg-slate-900 border border-slate-800 p-3 rounded-xl">
              <div className="flex justify-between text-[11px] text-slate-400 mb-1">
                <span>Projects Weight</span>
                <strong className="text-cyan-400">{projectWeight}%</strong>
              </div>
              <input type="range" min="10" max="70" value={projectWeight} onChange={(e) => setProjectWeight(e.target.value)} className="w-full accent-cyan-500" />
            </div>

            <div className="bg-slate-900 border border-slate-800 p-3 rounded-xl">
              <div className="flex justify-between text-[11px] text-slate-400 mb-1">
                <span>Evidence Weight</span>
                <strong className="text-indigo-400">{evidenceWeight}%</strong>
              </div>
              <input type="range" min="10" max="70" value={evidenceWeight} onChange={(e) => setEvidenceWeight(e.target.value)} className="w-full accent-indigo-500" />
            </div>

            <div className="bg-slate-900 border border-slate-800 p-3 rounded-xl">
              <div className="flex justify-between text-[11px] text-slate-400 mb-1">
                <span>Docs Weight</span>
                <strong className="text-amber-400">{docWeight}%</strong>
              </div>
              <input type="range" min="5" max="60" value={docWeight} onChange={(e) => setDocWeight(e.target.value)} className="w-full accent-amber-500" />
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={evaluatingMatch}
              className="bg-amber-500 hover:bg-amber-400 text-slate-950 font-extrabold px-5 py-2.5 rounded-xl cursor-pointer"
            >
              {evaluatingMatch ? 'Calculating Weighted Fit...' : '⚖️ Calculate Explainable Match Score'}
            </button>
          </div>
        </form>

        {matchResult && (
          <div className="bg-slate-950 border-2 border-amber-500/30 rounded-2xl p-6 space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 pb-4">
              <div>
                <h3 className="text-lg font-extrabold text-white">
                  @{matchResult.githubUsername} • <span className="text-amber-400">{matchResult.jobRole}</span>
                </h3>
                <p className="text-xs text-slate-300 mt-1">{matchResult.matchExplanation}</p>
              </div>
              <div className="px-4 py-2 rounded-xl bg-amber-500/15 border border-amber-500/40 text-amber-300 font-black text-lg">
                Candidate Match: {matchResult.overallMatchScore}%
              </div>
            </div>

            {/* 4 Breakdown Pillars */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
              <div className="bg-slate-900 border border-slate-800 p-3.5 rounded-xl">
                <div className="text-slate-400">Technical Skills ({matchResult.appliedWeights?.skillsPct}%)</div>
                <div className="text-xl font-black text-emerald-400 mt-1">{matchResult.technicalSkillsScore}%</div>
              </div>
              <div className="bg-slate-900 border border-slate-800 p-3.5 rounded-xl">
                <div className="text-slate-400">Project Relevance ({matchResult.appliedWeights?.projectsPct}%)</div>
                <div className="text-xl font-black text-cyan-400 mt-1">{matchResult.projectRelevanceScore}%</div>
              </div>
              <div className="bg-slate-900 border border-slate-800 p-3.5 rounded-xl">
                <div className="text-slate-400">Engineering Evidence ({matchResult.appliedWeights?.evidencePct}%)</div>
                <div className="text-xl font-black text-indigo-400 mt-1">{matchResult.engineeringEvidenceScore}%</div>
              </div>
              <div className="bg-slate-900 border border-slate-800 p-3.5 rounded-xl">
                <div className="text-slate-400">Documentation ({matchResult.appliedWeights?.documentationPct}%)</div>
                <div className="text-xl font-black text-amber-400 mt-1">{matchResult.documentationScore}%</div>
              </div>
            </div>

            {/* Matched vs Missing & Evidence Links */}
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 text-xs">
              <div className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
                <div className="font-bold text-emerald-400">✅ Skill-Wise Matches</div>
                <div className="flex flex-wrap gap-1.5">
                  {matchResult.matchedSkills?.map((s, i) => (
                    <span key={i} className="bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 px-2 py-0.5 rounded">{s}</span>
                  ))}
                </div>
              </div>

              <div className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
                <div className="font-bold text-rose-400">⚠️ Missing Skills</div>
                <div className="flex flex-wrap gap-1.5">
                  {matchResult.missingSkills?.map((s, i) => (
                    <span key={i} className="bg-rose-500/10 border border-rose-500/30 text-rose-300 px-2 py-0.5 rounded">{s}</span>
                  ))}
                </div>
              </div>

              <div className="bg-slate-900 border border-slate-800 p-4 rounded-xl space-y-2">
                <div className="font-bold text-cyan-400">🔗 Underlying Evidence Links</div>
                <ul className="space-y-1 text-[11px] text-slate-300 font-mono">
                  {matchResult.evidenceLinks?.map((ev, i) => (
                    <li key={i} className="truncate">• {ev}</li>
                  ))}
                </ul>
              </div>
            </div>

            <div className="bg-amber-950/20 border border-amber-500/30 rounded-xl p-3 text-[11px] text-amber-300">
              ⚖️ {matchResult.governanceNotice}
            </div>
          </div>
        )}
      </section>

      {/* FEATURE 26: Bias-Free Side-by-Side Candidate Comparison */}
      <section className="bg-slate-900 border border-slate-800 rounded-3xl p-7 shadow-xl space-y-6">
        <div className="border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3">
            <span className="bg-purple-500/20 text-purple-400 border border-purple-500/30 text-[10px] font-bold px-2.5 py-1 rounded-md uppercase">
              Merit-Only Evaluation Matrix
            </span>
            <h2 className="text-2xl font-extrabold text-white">Side-by-Side Candidate Comparison</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1">
            Compare multiple developers side-by-side strictly on verified skills, project output, documentation, and resume credentials
          </p>
        </div>

        <form onSubmit={handleCompareCandidates} className="bg-slate-950 border border-slate-800 rounded-2xl p-5 space-y-4 text-xs">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <input type="text" required value={candA} onChange={(e) => setCandA(e.target.value)} placeholder="Candidate A Username (e.g., torvalds)" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-purple-500" />
            <input type="text" required value={candB} onChange={(e) => setCandB(e.target.value)} placeholder="Candidate B Username (e.g., gaearon)" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-purple-500" />
            <input type="text" value={candC} onChange={(e) => setCandC(e.target.value)} placeholder="Candidate C Username (Optional)" className="bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-purple-500" />
          </div>

          <div className="flex flex-col sm:flex-row gap-3">
            <input
              type="text"
              value={focusSkills}
              onChange={(e) => setFocusSkills(e.target.value)}
              placeholder="Skills to Compare (e.g., JavaScript, React, C, Backend)"
              className="flex-grow bg-slate-900 border border-slate-800 rounded-xl px-3.5 py-2.5 text-white outline-none focus:border-purple-500"
            />
            <button
              type="submit"
              disabled={comparing}
              className="bg-purple-500 hover:bg-purple-400 text-white font-extrabold px-6 py-2.5 rounded-xl cursor-pointer shrink-0"
            >
              {comparing ? 'Comparing Talent...' : '📊 Compare Side-by-Side'}
            </button>
          </div>
        </form>

        {comparisonData && comparisonData.candidates && (
          <div className="space-y-4 overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs bg-slate-950 rounded-2xl overflow-hidden border border-slate-800">
              <thead>
                <tr className="border-b border-slate-800 bg-slate-900/90 text-slate-300">
                  <th className="p-4 font-extrabold uppercase tracking-wider text-purple-400">Evaluation Criteria</th>
                  {comparisonData.candidates.map((c) => (
                    <th key={c.githubUsername} className="p-4">
                      <div className="font-extrabold text-sm text-white">{c.fullName}</div>
                      <a href={c.githubProfileUrl} target="_blank" rel="noreferrer" className="text-[11px] font-mono text-cyan-400 hover:underline">
                        @{c.githubUsername} ↗
                      </a>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/80">
                {comparisonData.evaluatedSkillRows?.map((skillName) => (
                  <tr key={skillName}>
                    <td className="p-3.5 font-bold text-slate-300">Skill: {skillName}</td>
                    {comparisonData.candidates.map((c) => {
                      const val = c.skillScores?.[skillName] ?? 0;
                      return (
                        <td key={c.githubUsername} className="p-3.5 font-mono font-bold">
                          <span className={val >= 75 ? 'text-emerald-400' : val > 0 ? 'text-amber-400' : 'text-slate-500'}>
                            {val}/100
                          </span>
                        </td>
                      );
                    })}
                  </tr>
                ))}

                <tr>
                  <td className="p-3.5 font-bold text-slate-300">Public Projects</td>
                  {comparisonData.candidates.map((c) => (
                    <td key={c.githubUsername} className="p-3.5 font-bold text-cyan-300">{c.publicProjectsCount} Repositories</td>
                  ))}
                </tr>

                <tr>
                  <td className="p-3.5 font-bold text-slate-300">Documentation Score</td>
                  {comparisonData.candidates.map((c) => (
                    <td key={c.githubUsername} className="p-3.5 font-bold text-amber-300">{c.documentationScore}/100</td>
                  ))}
                </tr>

                <tr>
                  <td className="p-3.5 font-bold text-slate-300">Overall GitHub Health</td>
                  {comparisonData.candidates.map((c) => (
                    <td key={c.githubUsername} className="p-3.5 font-bold text-emerald-400">{c.overallHealthScore}/100</td>
                  ))}
                </tr>

                <tr>
                  <td className="p-3.5 font-bold text-slate-300">Resume / Portfolio Summary</td>
                  {comparisonData.candidates.map((c) => (
                    <td key={c.githubUsername} className="p-3.5 text-[11px] text-slate-400 max-w-xs leading-relaxed">
                      {c.resumeSummarySnippet}
                    </td>
                  ))}
                </tr>
              </tbody>
            </table>

            <div className="bg-slate-950 border border-slate-800 rounded-xl p-3 text-[11px] text-slate-400">
              🛡️ {comparisonData.fairnessGuarantee}
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
