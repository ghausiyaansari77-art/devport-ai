import React, { useState } from 'react';

const CATEGORIES = [
  'Frontend Development',
  'Backend Development',
  'Programming',
  'Database',
  'DevOps',
  'Problem Solving',
  'Software Engineering',
];

export default function SkillRadarChart({ currentScores = {}, previousScores = {}, skills = [], onSelectCategory }) {
  const [hoveredAxis, setHoveredAxis] = useState(null);

  const size = 380;
  const center = size / 2;
  const radius = 125;
  const levels =[25, 50, 75, 100];
  const angleStep = (Math.PI * 2) / CATEGORIES.length;

  const hasPreviousData = previousScores && Object.keys(previousScores).length > 0;

  // Convert (score, axisIndex) into (x, y) SVG coordinates
  const getCoordinates = (score, index) => {
    const angle = index * angleStep - Math.PI / 2;
    const r = (Math.min(100, Math.max(0, score)) / 100) * radius;
    return {
      x: center + r * Math.cos(angle),
      y: center + r * Math.sin(angle),
    };
  };

  const currentPoints = CATEGORIES.map((cat, idx) => {
    const val = currentScores[cat] ?? 25;
    const pt = getCoordinates(val, idx);
    return `${pt.x},${pt.y}`;
  }).join(' ');

  const previousPoints = hasPreviousData
    ? CATEGORIES.map((cat, idx) => {
        const val = previousScores[cat] ?? 25;
        const pt = getCoordinates(val, idx);
        return `${pt.x},${pt.y}`;
      }).join(' ')
    : '';

  const activeCategory = hoveredAxis || CATEGORIES[0];
  const activeScore = currentScores[activeCategory] ?? 25;
  const prevScore = hasPreviousData ? (previousScores[activeCategory] ?? null) : null;
  const delta = prevScore !== null ? activeScore - prevScore : null;

  const getProficiency = (score) => {
    if (score >= 75) return { label: 'Advanced', color: 'text-emerald-400 bg-emerald-500/10 border-emerald-500/30' };
    if (score >= 50) return { label: 'Intermediate', color: 'text-cyan-400 bg-cyan-500/10 border-cyan-500/30' };
    return { label: 'Beginner', color: 'text-amber-400 bg-amber-500/10 border-amber-500/30' };
  };

  const tier = getProficiency(activeScore);
  const categorySkills = skills.filter((s) => s.category?.toLowerCase() === activeCategory.toLowerCase());

  return (
    <div className="bg-slate-950 border border-slate-800 rounded-2xl p-6 grid grid-cols-1 lg:grid-cols-12 gap-6 items-center">
      
      {/* Left: Interactive 7-Axis SVG Radar Visualization */}
      <div className="lg:col-span-7 flex flex-col items-center">
        <svg viewBox={`0 0 ${size} ${size}`} className="w-full max-w-[380px] overflow-visible">
          {/* Concentric Grid Polygons (25%, 50%, 75%, 100%) */}
          {levels.map((lvl) => {
            const pts = CATEGORIES.map((_, idx) => {
              const p = getCoordinates(lvl, idx);
              return `${p.x},${p.y}`;
            }).join(' ');
            return (
              <polygon
                key={lvl}
                points={pts}
                fill="none"
                stroke="#1e293b"
                strokeWidth="1"
              />
            );
          })}

          {/* Radial Axis Lines & Labels */}
          {CATEGORIES.map((cat, idx) => {
            const outer = getCoordinates(100, idx);
            const labelPos = getCoordinates(122, idx);
            const isSelected = activeCategory === cat;

            return (
              <g
                key={cat}
                onMouseEnter={() => setHoveredAxis(cat)}
                onClick={() => {
                  setHoveredAxis(cat);
                  if (onSelectCategory) onSelectCategory(cat);
                }}
                className="cursor-pointer"
              >
                <line
                  x1={center}
                  y1={center}
                  x2={outer.x}
                  y2={outer.y}
                  stroke={isSelected ? '#06b6d4' : '#334155'}
                  strokeWidth={isSelected ? '1.5' : '1'}
                />
                <text
                  x={labelPos.x}
                  y={labelPos.y}
                  textAnchor="middle"
                  dominantBaseline="middle"
                  fill={isSelected ? '#22d3ee' : '#94a3b8'}
                  fontSize="9.5"
                  fontWeight={isSelected ? '700' : '500'}
                >
                  {cat.replace(' Development', '')}
                </text>
              </g>
            );
          })}

          {/* Previous Assessment Polygon (Historical Comparison Overlay) */}
          {hasPreviousData && (
            <polygon
              points={previousPoints}
              fill="rgba(168, 85, 247, 0.12)"
              stroke="#a855f7"
              strokeWidth="1.5"
              strokeDasharray="4 3"
            />
          )}

          {/* Current Assessment Polygon */}
          <polygon
            points={currentPoints}
            fill="rgba(6, 182, 212, 0.22)"
            stroke="#06b6d4"
            strokeWidth="2.5"
          />

          {/* Interactive Data Nodes */}
          {CATEGORIES.map((cat, idx) => {
            const val = currentScores[cat] ?? 25;
            const pt = getCoordinates(val, idx);
            const isSelected = activeCategory === cat;
            return (
              <circle
                key={cat}
                cx={pt.x}
                cy={pt.y}
                r={isSelected ? 6 : 4}
                fill={isSelected ? '#22d3ee' : '#06b6d4'}
                stroke="#020617"
                strokeWidth="2"
                onMouseEnter={() => setHoveredAxis(cat)}
                onClick={() => {
                  setHoveredAxis(cat);
                  if (onSelectCategory) onSelectCategory(cat);
                }}
                className="cursor-pointer transition-all"
              />
            );
          })}
        </svg>

        {/* Legend */}
        <div className="flex items-center gap-5 text-[11px] text-slate-400 mt-2">
          <span className="flex items-center gap-1.5">
            <span className="w-3 h-3 rounded-sm bg-cyan-500/40 border border-cyan-400 inline-block" />
            Current Assessment
          </span>
          {hasPreviousData && (
            <span className="flex items-center gap-1.5">
              <span className="w-3 h-3 rounded-sm bg-purple-500/30 border border-dashed border-purple-400 inline-block" />
              Previous Assessment
            </span>
          )}
        </div>
      </div>

      {/* Right: Interactive Axis Inspector & Historical Progress Card */}
      <div className="lg:col-span-5 bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-4">
        <div className="flex items-start justify-between gap-2">
          <div>
            <span className="text-[10px] uppercase font-bold tracking-wider text-cyan-400">Radar Axis Inspector</span>
            <h4 className="text-lg font-extrabold text-white mt-0.5">{activeCategory}</h4>
          </div>
          <span className={`text-[11px] font-bold px-2.5 py-1 rounded-lg border ${tier.color}`}>
            {tier.label}
          </span>
        </div>

        {/* Score & Historical Comparison Box */}
        <div className="bg-slate-950 border border-slate-800 rounded-xl p-4 flex items-center justify-between">
          <div>
            <div className="text-[11px] text-slate-400">Current Domain Score</div>
            <div className="text-3xl font-black text-cyan-400">{activeScore}<span className="text-sm text-slate-500">/100</span></div>
          </div>

          {delta !== null ? (
            <div className="text-right">
              <div className="text-[11px] text-slate-400">Previous: {prevScore}/100</div>
              <div className={`text-sm font-extrabold mt-0.5 ${delta > 0 ? 'text-emerald-400' : delta < 0 ? 'text-rose-400' : 'text-slate-400'}`}>
                {delta > 0 ? `+${delta} pts 🚀` : delta < 0 ? `${delta} pts` : 'No change (0)'}
              </div>
            </div>
          ) : (
            <div className="text-right text-[11px] text-slate-500">
              Baseline Run #1<br />Click Re-Assess to track growth
            </div>
          )}
        </div>

        {/* Evidence-Backed Skills in this Axis */}
        <div className="space-y-2">
          <div className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
            Verified Evidence in Domain ({categorySkills.length})
          </div>
          {categorySkills.length > 0 ? (
            <div className="space-y-2 max-h-40 overflow-y-auto pr-1">
              {categorySkills.map((sk, i) => (
                <div key={i} className="bg-slate-950 border border-slate-800/80 p-2.5 rounded-xl text-xs">
                  <div className="flex items-center justify-between font-bold text-slate-200">
                    <span>{sk.skillName} ({sk.estimatedScore}/100)</span>
                    {sk.scoreDelta !== null && sk.scoreDelta !== 0 && (
                      <span className={sk.scoreDelta > 0 ? 'text-emerald-400 text-[11px]' : 'text-rose-400 text-[11px]'}>
                        {sk.scoreDelta > 0 ? `+${sk.scoreDelta}` : sk.scoreDelta}
                      </span>
                    )}
                  </div>
                  <p className="text-[11px] text-slate-400 mt-1">{sk.evidenceSource}</p>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-xs text-slate-500 italic">
              Hover over any radar vertex to inspect skills and repository evidence.
            </p>
          )}
        </div>
      </div>

    </div>
  );
}
