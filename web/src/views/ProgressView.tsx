import { useMemo, useState } from 'react'
import { motion } from 'framer-motion'
import { Activity, Flame, Plus, Scale, TrendingUp, Trophy } from 'lucide-react'
import {
  INITIAL_READINESS,
  WEEKLY_VOLUME,
  buildConsistencyHeatmap,
} from '../data/ascendData'

interface ProgressViewProps {
  lightMode: boolean
  completedWorkouts: number
  totalPrs: number
  lifetimeVolumeKg: number
}

export function ProgressView({
  lightMode,
  completedWorkouts,
  totalPrs,
  lifetimeVolumeKg,
}: ProgressViewProps) {
  const [range, setRange] = useState<4 | 8 | 12>(12)
  const [hoveredWeek, setHoveredWeek] = useState<number | null>(null)
  const [hoveredCell, setHoveredCell] = useState<{ dateLabel: string; volumeKg: number } | null>(
    null
  )
  const [bodyWeights, setBodyWeights] = useState([
    { date: 'Nov 10', kg: 76.4 },
    { date: 'Nov 17', kg: 76.0 },
    { date: 'Nov 24', kg: 75.6 },
    { date: 'Dec 01', kg: 75.2 },
  ])
  const [newWeight, setNewWeight] = useState('75.0')

  const heatmap = useMemo(() => buildConsistencyHeatmap(), [])
  const visibleWeeks = WEEKLY_VOLUME.slice(-range)
  const maxVol = Math.max(...visibleWeeks.map((w) => w.volumeKg))

  const latestWeight = bodyWeights[bodyWeights.length - 1]?.kg ?? 75.2
  const deltaWeight = Number((latestWeight - bodyWeights[0].kg).toFixed(1))
  const heightM = 1.78
  const bmi = (latestWeight / (heightM * heightM)).toFixed(1)

  const handleLogWeight = () => {
    const val = parseFloat(newWeight)
    if (!Number.isFinite(val) || val < 30 || val > 250) return
    setBodyWeights((prev) => [...prev, { date: 'Today', kg: Number(val.toFixed(1)) }])
  }

  const cardBg = lightMode
    ? 'bg-white border-slate-200 text-slate-900'
    : 'bg-[#13151A] border-[#23262F] text-[#F4F5F7]'

  const heatColor = (level: 0 | 1 | 2 | 3 | 4) => {
    if (level === 0) return lightMode ? 'bg-slate-100' : 'bg-[#1B1E26]'
    if (level === 1) return 'bg-[#C8FF2E]/25'
    if (level === 2) return 'bg-[#C8FF2E]/50'
    if (level === 3) return 'bg-[#C8FF2E]/75'
    return 'bg-[#C8FF2E]'
  }

  return (
    <div className="space-y-6 pb-12">
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs font-semibold uppercase tracking-widest text-[#C8FF2E]">
            Performance Telemetry
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight mt-1">
            Progress &amp; Analytics
          </h1>
        </div>
        <span className="text-xs font-mono-num opacity-60">
          MESOCYCLE BLOCK 04 · WEEK 12
        </span>
      </div>

      {/* Top KPI Bento Strip */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {[
          {
            label: 'Total Workouts',
            value: String(completedWorkouts),
            sub: '+4 this week',
            icon: Activity,
            accent: '#C8FF2E',
          },
          {
            label: 'Personal Records',
            value: String(totalPrs),
            sub: 'Composite 1RM · Rep · Vol',
            icon: Trophy,
            accent: '#FF5C35',
          },
          {
            label: 'Lifetime Volume',
            value: `${(lifetimeVolumeKg / 1000).toFixed(1)}t`,
            sub: `${lifetimeVolumeKg.toLocaleString()} kg lifted`,
            icon: TrendingUp,
            accent: '#38BDF8',
          },
          {
            label: 'Active Streak',
            value: '6 wks',
            sub: '4+ sessions / week',
            icon: Flame,
            accent: '#C8FF2E',
          },
        ].map((kpi) => {
          const Icon = kpi.icon
          return (
            <div key={kpi.label} className={`rounded-3xl border p-5 space-y-3 ${cardBg}`}>
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium opacity-60">{kpi.label}</span>
                <Icon className="h-4 w-4" style={{ color: kpi.accent }} />
              </div>
              <div className="font-mono-num text-3xl font-bold tracking-tight">{kpi.value}</div>
              <div className="text-[11px] opacity-55">{kpi.sub}</div>
            </div>
          )
        })}
      </div>

      {/* Weekly Volume Interactive Bar Chart + 12-Week Consistency Heatmap */}
      <div className="grid lg:grid-cols-12 gap-5">
        <div className={`lg:col-span-7 rounded-3xl border p-6 space-y-5 ${cardBg}`}>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="font-display text-lg font-bold">Weekly Working Volume (kg)</h2>
              <p className="text-xs opacity-60 mt-0.5">
                {hoveredWeek !== null
                  ? `${visibleWeeks[hoveredWeek].week}: ${visibleWeeks[hoveredWeek].volumeKg.toLocaleString()} kg · ${visibleWeeks[hoveredWeek].sessions} sessions · ${visibleWeeks[hoveredWeek].prs} PRs`
                  : 'Hover any week bar for exact volume & PR breakdown'}
              </p>
            </div>
            <div className="flex items-center gap-1 rounded-xl p-1 border border-current/12">
              {([4, 8, 12] as const).map((r) => (
                <button
                  key={r}
                  type="button"
                  onClick={() => setRange(r)}
                  className={`px-2.5 py-1 rounded-lg text-xs font-mono-num font-semibold transition ${
                    range === r ? 'bg-[#C8FF2E] text-[#0B0C0E]' : 'opacity-60 hover:opacity-100'
                  }`}
                >
                  {r}W
                </button>
              ))}
            </div>
          </div>

          <div className="h-52 flex items-end gap-2 sm:gap-3 pt-4">
            {visibleWeeks.map((pt, idx) => {
              const pct = Math.max(12, Math.round((pt.volumeKg / maxVol) * 100))
              const isHovered = hoveredWeek === idx
              const isPeak = pt.volumeKg === maxVol
              return (
                <div
                  key={pt.week}
                  onMouseEnter={() => setHoveredWeek(idx)}
                  onMouseLeave={() => setHoveredWeek(null)}
                  className="flex-1 flex flex-col items-center gap-2 h-full justify-end group cursor-pointer"
                >
                  <div className="w-full flex-1 flex items-end">
                    <motion.div
                      initial={{ height: 0 }}
                      animate={{ height: `${pct}%` }}
                      transition={{ type: 'spring', stiffness: 220, damping: 24 }}
                      className={`w-full rounded-t-xl transition-colors ${
                        isHovered || isPeak
                          ? 'bg-[#C8FF2E]'
                          : lightMode
                            ? 'bg-slate-200 group-hover:bg-slate-300'
                            : 'bg-[#252935] group-hover:bg-[#353B4C]'
                      }`}
                    />
                  </div>
                  <span className="font-mono-num text-[10px] opacity-55">{pt.week}</span>
                </div>
              )
            })}
          </div>
        </div>

        {/* 12-Week Consistency Heatmap */}
        <div className={`lg:col-span-5 rounded-3xl border p-6 flex flex-col justify-between space-y-5 ${cardBg}`}>
          <div>
            <h2 className="font-display text-lg font-bold">12-Week Consistency</h2>
            <p className="text-xs opacity-60 mt-0.5">
              {hoveredCell
                ? `${hoveredCell.dateLabel} · ${hoveredCell.volumeKg > 0 ? `${hoveredCell.volumeKg.toLocaleString()} kg` : 'Rest day'}`
                : '84-day training adherence grid'}
            </p>
          </div>

          <div className="grid grid-cols-12 gap-1.5">
            {heatmap.map((cell, idx) => (
              <div
                key={idx}
                onMouseEnter={() => setHoveredCell(cell)}
                onMouseLeave={() => setHoveredCell(null)}
                className={`aspect-square rounded-md transition-transform hover:scale-125 ${heatColor(cell.level)}`}
              />
            ))}
          </div>

          <div className="flex items-center justify-between text-[11px] opacity-60 pt-2 border-t border-current/10">
            <span>Less</span>
            <div className="flex items-center gap-1.5">
              {([0, 1, 2, 3, 4] as const).map((lv) => (
                <span key={lv} className={`h-3 w-3 rounded-sm ${heatColor(lv)}`} />
              ))}
            </div>
            <span>Peak</span>
          </div>
        </div>
      </div>

      {/* Weekly Hard Sets + Physique & Body Log */}
      <div className="grid lg:grid-cols-12 gap-5">
        <div className={`lg:col-span-7 rounded-3xl border p-6 space-y-4 ${cardBg}`}>
          <div className="flex items-center justify-between">
            <h2 className="font-display text-lg font-bold">Weekly Hard Sets (Last 7 Days)</h2>
            <span className="text-xs font-mono-num opacity-55">Target hypertrophy range</span>
          </div>
          <div className="space-y-3.5">
            {INITIAL_READINESS.map((item) => {
              const pct = Math.min(100, Math.round((item.weeklySets / item.targetSets) * 100))
              return (
                <div key={item.muscle} className="space-y-1.5">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold">{item.muscle}</span>
                    <span className="font-mono-num opacity-65">
                      {item.weeklySets} / {item.targetSets} sets
                    </span>
                  </div>
                  <div className="h-2.5 rounded-full bg-current/8 overflow-hidden">
                    <motion.div
                      initial={{ width: 0 }}
                      animate={{ width: `${pct}%` }}
                      transition={{ duration: 0.7, ease: 'easeOut' }}
                      className="h-full rounded-full"
                      style={{
                        backgroundColor:
                          item.status === 'Needs Rest'
                            ? '#FF5C35'
                            : item.status === 'Recovering'
                              ? '#38BDF8'
                              : '#C8FF2E',
                      }}
                    />
                  </div>
                </div>
              )
            })}
          </div>
        </div>

        {/* Physique & Body Log */}
        <div className={`lg:col-span-5 rounded-3xl border p-6 space-y-5 ${cardBg}`}>
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2.5">
              <Scale className="h-4 w-4 text-[#C8FF2E]" />
              <h2 className="font-display text-lg font-bold">Physique &amp; Body Log</h2>
            </div>
            <span className="font-mono-num text-xs text-[#C8FF2E] font-semibold">
              {deltaWeight > 0 ? `+${deltaWeight}` : deltaWeight} kg
            </span>
          </div>

          <div className="grid grid-cols-3 gap-2.5">
            <div className="rounded-2xl border border-current/10 p-3">
              <div className="text-[10px] uppercase opacity-55">Current</div>
              <div className="font-mono-num text-xl font-bold mt-0.5">{latestWeight}kg</div>
            </div>
            <div className="rounded-2xl border border-current/10 p-3">
              <div className="text-[10px] uppercase opacity-55">BMI</div>
              <div className="font-mono-num text-xl font-bold mt-0.5">{bmi}</div>
            </div>
            <div className="rounded-2xl border border-current/10 p-3">
              <div className="text-[10px] uppercase opacity-55">Est. BMR</div>
              <div className="font-mono-num text-xl font-bold mt-0.5">1,785</div>
            </div>
          </div>

          {/* Quick Weigh-In Input */}
          <div className="flex gap-2">
            <input
              type="number"
              step="0.1"
              value={newWeight}
              onChange={(e) => setNewWeight(e.target.value)}
              className={`flex-1 rounded-xl border px-3 py-2 font-mono-num text-sm font-semibold focus:outline-none focus:border-[#C8FF2E] ${
                lightMode ? 'bg-slate-100 border-slate-200' : 'bg-[#1B1E26] border-[#2A2E39]'
              }`}
              aria-label="New body weight in kg"
            />
            <button
              type="button"
              onClick={handleLogWeight}
              className="px-4 py-2 rounded-xl bg-[#C8FF2E] text-[#0B0C0E] text-xs font-bold inline-flex items-center gap-1.5 hover:brightness-105 transition"
            >
              <Plus className="h-3.5 w-3.5" />
              Log kg
            </button>
          </div>

          <div className="space-y-1.5 pt-2 border-t border-current/10">
            {bodyWeights.slice(-4).reverse().map((bw, idx) => (
              <div key={idx} className="flex items-center justify-between text-xs py-1">
                <span className="opacity-60">{bw.date}</span>
                <span className="font-mono-num font-semibold">{bw.kg.toFixed(1)} kg</span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
