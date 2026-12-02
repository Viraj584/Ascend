import { useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import {
  Activity,
  Calculator,
  Droplets,
  Dumbbell,
  Flame,
  LayoutGrid,
  Moon,
  Play,
  Plus,
  Search,
  Sun,
  TrendingUp,
} from 'lucide-react'
import {
  INITIAL_READINESS,
  ROUTINES,
  type RoutineTemplate,
} from './data/ascendData'
import { ActiveWorkoutLogger } from './components/ActiveWorkoutLogger'
import { HydrationModal, PlateCalculatorModal } from './components/UtilityModals'
import { RoutinesView } from './views/RoutinesView'
import { ExercisesView } from './views/ExercisesView'
import { ProgressView } from './views/ProgressView'

type TabId = 'train' | 'routines' | 'exercises' | 'progress'

const TABS: Array<{ id: TabId; label: string; icon: typeof Dumbbell }> = [
  { id: 'train', label: 'Train', icon: Dumbbell },
  { id: 'routines', label: 'Routines', icon: LayoutGrid },
  { id: 'exercises', label: 'Exercises', icon: Search },
  { id: 'progress', label: 'Progress', icon: TrendingUp },
]

export default function App() {
  const [tab, setTab] = useState<TabId>('train')
  const [lightMode, setLightMode] = useState(false)
  const [deloadMode, setDeloadMode] = useState(false)
  const [activeRoutine, setActiveRoutine] = useState<RoutineTemplate | null>(null)
  const [waterMl, setWaterMl] = useState(1950)
  const [hydrationOpen, setHydrationOpen] = useState(false)
  const [plateModal, setPlateModal] = useState<{ open: boolean; weight: number }>({
    open: false,
    weight: 100,
  })
  const [completedWorkouts, setCompletedWorkouts] = useState(42)
  const [weeklyDone, setWeeklyDone] = useState(4)
  const [totalPrs, setTotalPrs] = useState(19)
  const [lifetimeVolumeKg, setLifetimeVolumeKg] = useState(184250)
  const [toast, setToast] = useState<string | null>(null)

  const targetWaterMl = 3000
  const weeklyGoal = 5
  const weeklyPct = Math.min(100, Math.round((weeklyDone / weeklyGoal) * 100))

  const showToast = (msg: string) => {
    setToast(msg)
    setTimeout(() => setToast(null), 3200)
  }

  const handleStartRoutine = (rt: RoutineTemplate) => {
    setActiveRoutine(rt)
    setTab('train')
  }

  const handleFinishSession = (summary: {
    routineName: string
    durationSec: number
    totalVolumeKg: number
    completedSets: number
    prsHit: number
  }) => {
    setActiveRoutine(null)
    setCompletedWorkouts((c) => c + 1)
    setWeeklyDone((w) => w + 1)
    setTotalPrs((p) => p + summary.prsHit)
    setLifetimeVolumeKg((v) => v + summary.totalVolumeKg)
    showToast(
      `Saved ${summary.routineName} · ${summary.totalVolumeKg.toLocaleString()} kg logged`
    )
    setTab('progress')
  }

  const rootTheme = lightMode
    ? 'bg-[#F5F5F2] text-slate-900 telemetry-grid-light'
    : 'bg-[#0B0C0E] text-[#F4F5F7] telemetry-grid'
  const cardBg = lightMode
    ? 'bg-white border-slate-200 text-slate-900'
    : 'bg-[#13151A] border-[#23262F] text-[#F4F5F7]'

  return (
    <div className={`min-h-screen transition-colors duration-300 ${rootTheme}`}>
      {/* Desktop Left Navigation Rail */}
      <aside
        className={`hidden lg:flex fixed left-0 top-0 bottom-0 w-24 flex-col items-center justify-between py-7 border-r z-30 ${
          lightMode ? 'bg-white/90 border-slate-200' : 'bg-[#0E1014]/90 border-[#1E212B]'
        } backdrop-blur-xl`}
      >
        <button
          type="button"
          onClick={() => setTab('train')}
          className="flex flex-col items-center gap-1.5"
        >
          <span className="h-11 w-11 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] flex items-center justify-center font-display font-bold text-xl">
            A
          </span>
          <span className="font-display text-[10px] font-bold tracking-[0.2em] uppercase opacity-70">
            ASCEND
          </span>
        </button>

        <nav className="flex flex-col gap-2">
          {TABS.map((t) => {
            const Icon = t.icon
            const isActive = tab === t.id
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => setTab(t.id)}
                className={`relative h-14 w-16 rounded-2xl flex flex-col items-center justify-center gap-1 transition-colors ${
                  isActive ? 'text-[#0B0C0E]' : 'opacity-55 hover:opacity-100'
                }`}
              >
                {isActive && (
                  <motion.span
                    layoutId="desktop-nav-pill"
                    transition={{ type: 'spring', stiffness: 400, damping: 32 }}
                    className="absolute inset-0 rounded-2xl bg-[#C8FF2E]"
                  />
                )}
                <Icon className="relative z-10 h-4 w-4" />
                <span className="relative z-10 text-[10px] font-bold">{t.label}</span>
              </button>
            )
          })}
        </nav>

        <button
          type="button"
          onClick={() => setLightMode((m) => !m)}
          className="h-11 w-11 rounded-2xl border border-current/15 flex items-center justify-center hover:border-[#C8FF2E] transition"
          aria-label="Toggle dark and light theme"
        >
          {lightMode ? <Moon className="h-4 w-4" /> : <Sun className="h-4 w-4" />}
        </button>
      </aside>

      {/* Main Content Frame */}
      <div className="lg:pl-24 pb-32 lg:pb-10">
        <div className="mx-auto max-w-6xl px-4 sm:px-8 pt-6">
          {/* Top Utility Action Bar */}
          <header className="flex items-center justify-between gap-4 mb-7">
            <div className="flex items-center gap-3 lg:hidden">
              <span className="h-9 w-9 rounded-xl bg-[#C8FF2E] text-[#0B0C0E] flex items-center justify-center font-display font-bold">
                A
              </span>
              <span className="font-display font-bold tracking-wider text-sm">ASCEND</span>
            </div>

            <div className="hidden lg:flex items-center gap-2 text-xs font-medium opacity-60">
              <Activity className="h-3.5 w-3.5 text-[#C8FF2E]" />
              <span>Athletic Strength Tracker · UI Forge Edition</span>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setHydrationOpen(true)}
                className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-2xl border text-xs font-mono-num font-semibold transition hover:border-[#38BDF8] ${cardBg}`}
              >
                <Droplets className="h-4 w-4 text-[#38BDF8]" />
                <span>{waterMl} ml</span>
              </button>

              <button
                type="button"
                onClick={() => setPlateModal({ open: true, weight: 100 })}
                className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-2xl border text-xs font-semibold transition hover:border-[#C8FF2E] ${cardBg}`}
              >
                <Calculator className="h-4 w-4 text-[#C8FF2E]" />
                <span className="hidden sm:inline">Plates</span>
              </button>

              <button
                type="button"
                onClick={() => setLightMode((m) => !m)}
                className={`lg:hidden p-2 rounded-2xl border ${cardBg}`}
                aria-label="Toggle theme"
              >
                {lightMode ? <Moon className="h-4 w-4" /> : <Sun className="h-4 w-4" />}
              </button>
            </div>
          </header>

          {/* Active Tab Content */}
          <AnimatePresence mode="wait">
            {tab === 'train' && (
              <motion.div
                key={activeRoutine ? 'logger' : 'dashboard'}
                initial={{ opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -8 }}
                transition={{ duration: 0.22 }}
              >
                {activeRoutine ? (
                  <ActiveWorkoutLogger
                    routine={activeRoutine}
                    lightMode={lightMode}
                    onOpenPlateCalc={(weight) => setPlateModal({ open: true, weight })}
                    onFinish={handleFinishSession}
                    onCancel={() => setActiveRoutine(null)}
                  />
                ) : (
                  <div className="space-y-6 pb-8">
                    {/* Hero Greeting + Quick Start CTA */}
                    <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
                      <div>
                        <p className="text-xs font-semibold uppercase tracking-widest text-[#C8FF2E]">
                          ASCEND · READY TO TRAIN
                        </p>
                        <h1 className="font-display text-3xl sm:text-5xl font-bold tracking-tight mt-1">
                          Push your baseline.
                        </h1>
                      </div>
                      <motion.button
                        whileTap={{ scale: 0.96 }}
                        type="button"
                        onClick={() => handleStartRoutine(ROUTINES[0])}
                        className="inline-flex items-center justify-center gap-2.5 px-6 py-3.5 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] font-bold text-sm shadow-lg shadow-[#C8FF2E]/15 hover:brightness-105 transition"
                      >
                        <Plus className="h-4 w-4 stroke-[2.75]" />
                        Start Push Day Session
                      </motion.button>
                    </div>

                    {/* Dribbble Bento Row: Weekly Goal Ring + Muscle Readiness + Quick Hydration */}
                    <div className="grid md:grid-cols-12 gap-4">
                      {/* Weekly Goal Ring Card */}
                      <div className={`md:col-span-4 rounded-3xl border p-6 flex items-center gap-5 ${cardBg}`}>
                        <div className="relative h-24 w-24 shrink-0">
                          <svg className="h-full w-full -rotate-90" viewBox="0 0 100 100">
                            <circle
                              cx="50"
                              cy="50"
                              r="40"
                              stroke="currentColor"
                              strokeOpacity="0.1"
                              strokeWidth="10"
                              fill="none"
                            />
                            <motion.circle
                              cx="50"
                              cy="50"
                              r="40"
                              stroke="#C8FF2E"
                              strokeWidth="10"
                              strokeLinecap="round"
                              fill="none"
                              strokeDasharray={251.3}
                              initial={{ strokeDashoffset: 251.3 }}
                              animate={{ strokeDashoffset: 251.3 - (weeklyPct / 100) * 251.3 }}
                              transition={{ type: 'spring', stiffness: 120, damping: 22 }}
                            />
                          </svg>
                          <div className="absolute inset-0 flex flex-col items-center justify-center">
                            <span className="font-mono-num text-xl font-bold">
                              {weeklyDone}/{weeklyGoal}
                            </span>
                          </div>
                        </div>
                        <div className="space-y-1">
                          <div className="text-xs font-semibold uppercase tracking-wider opacity-55">
                            Weekly Goal
                          </div>
                          <div className="font-display text-lg font-bold leading-snug">
                            {weeklyDone >= weeklyGoal
                              ? 'Target Crushed'
                              : `${weeklyGoal - weeklyDone} session left`}
                          </div>
                          <div className="inline-flex items-center gap-1 text-xs text-[#FF5C35] font-semibold">
                            <Flame className="h-3.5 w-3.5" />
                            6-week streak
                          </div>
                        </div>
                      </div>

                      {/* Mesocycle & Muscle Readiness Card */}
                      <div className={`md:col-span-5 rounded-3xl border p-6 space-y-4 ${cardBg}`}>
                        <div className="flex items-center justify-between">
                          <div>
                            <div className="text-xs font-semibold uppercase tracking-wider opacity-55">
                              Mesocycle &amp; Readiness
                            </div>
                            <div className="font-display text-base font-bold mt-0.5">
                              {deloadMode ? 'Deload Week Active (-20%)' : 'Week 12 · Peak Load'}
                            </div>
                          </div>
                          <button
                            type="button"
                            onClick={() => setDeloadMode((d) => !d)}
                            className={`px-3 py-1 rounded-full text-[11px] font-bold border transition ${
                              deloadMode
                                ? 'border-[#38BDF8] bg-[#38BDF8]/15 text-[#38BDF8]'
                                : 'border-current/15 opacity-65 hover:opacity-100'
                            }`}
                          >
                            {deloadMode ? 'Deload ON' : 'Deload'}
                          </button>
                        </div>

                        <div className="flex flex-wrap gap-2">
                          {INITIAL_READINESS.map((r) => {
                            const dot =
                              r.status === 'Ready'
                                ? '#C8FF2E'
                                : r.status === 'Recovering'
                                  ? '#38BDF8'
                                  : '#FF5C35'
                            return (
                              <div
                                key={r.muscle}
                                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-current/12 text-xs font-medium"
                              >
                                <span
                                  className="h-2 w-2 rounded-full"
                                  style={{ backgroundColor: dot }}
                                />
                                <span>{r.muscle}</span>
                                <span className="font-mono-num text-[10px] opacity-55">
                                  {r.recoveryPct}%
                                </span>
                              </div>
                            )
                          })}
                        </div>
                      </div>

                      {/* Quick Hydration Widget */}
                      <div className={`md:col-span-3 rounded-3xl border p-6 flex flex-col justify-between gap-4 ${cardBg}`}>
                        <div className="flex items-center justify-between">
                          <span className="text-xs font-semibold uppercase tracking-wider opacity-55">
                            Hydration
                          </span>
                          <Droplets className="h-4 w-4 text-[#38BDF8]" />
                        </div>
                        <div>
                          <div className="font-mono-num text-2xl font-bold">
                            {waterMl}
                            <span className="text-xs font-normal opacity-55">
                              {' '}
                              / {targetWaterMl}ml
                            </span>
                          </div>
                          <div className="mt-2 h-2 rounded-full bg-current/10 overflow-hidden">
                            <motion.div
                              className="h-full bg-[#38BDF8] rounded-full"
                              animate={{
                                width: `${Math.min(100, (waterMl / targetWaterMl) * 100)}%`,
                              }}
                            />
                          </div>
                        </div>
                        <button
                          type="button"
                          onClick={() => setWaterMl((w) => w + 250)}
                          className="w-full py-2 rounded-xl bg-[#38BDF8]/15 text-[#38BDF8] text-xs font-mono-num font-bold hover:bg-[#38BDF8] hover:text-[#0B0C0E] transition"
                        >
                          +250 ml Quick Log
                        </button>
                      </div>
                    </div>

                    {/* Start From Routine Cards */}
                    <div className="space-y-4">
                      <div className="flex items-center justify-between">
                        <h2 className="font-display text-xl font-bold">Start From Routine</h2>
                        <button
                          type="button"
                          onClick={() => setTab('routines')}
                          className="text-xs font-semibold text-[#C8FF2E] hover:underline"
                        >
                          All routines &amp; AI Builder →
                        </button>
                      </div>

                      <div className="grid md:grid-cols-2 gap-4">
                        {ROUTINES.map((rt) => (
                          <motion.div
                            key={rt.id}
                            whileHover={{ y: -2 }}
                            className={`rounded-3xl border p-6 flex flex-col justify-between gap-5 transition-colors hover:border-[#C8FF2E]/50 ${cardBg}`}
                          >
                            <div className="space-y-2.5">
                              <div className="flex items-center justify-between">
                                <span className="px-2.5 py-0.5 rounded-full bg-[#C8FF2E]/15 text-[#C8FF2E] text-[11px] font-bold">
                                  {rt.split}
                                </span>
                                <span className="font-mono-num text-xs opacity-55">
                                  {rt.exercises.length} exercises · {rt.durationMin}m
                                </span>
                              </div>
                              <h3 className="font-display text-xl font-bold">{rt.name}</h3>
                              <p className="text-xs opacity-65 leading-relaxed">{rt.focus}</p>
                              <div className="text-[11px] opacity-55 truncate pt-1">
                                {rt.exercises.map((e) => e.name).join(' · ')}
                              </div>
                            </div>

                            <button
                              type="button"
                              onClick={() => handleStartRoutine(rt)}
                              className="w-full py-3 rounded-2xl border border-current/15 font-bold text-xs inline-flex items-center justify-center gap-2 hover:bg-[#C8FF2E] hover:text-[#0B0C0E] hover:border-[#C8FF2E] transition"
                            >
                              <Play className="h-3.5 w-3.5 fill-current" />
                              Start Workout
                            </button>
                          </motion.div>
                        ))}
                      </div>
                    </div>
                  </div>
                )}
              </motion.div>
            )}

            {tab === 'routines' && (
              <motion.div
                key="routines"
                initial={{ opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -8 }}
                transition={{ duration: 0.22 }}
              >
                <RoutinesView lightMode={lightMode} onStartRoutine={handleStartRoutine} />
              </motion.div>
            )}

            {tab === 'exercises' && (
              <motion.div
                key="exercises"
                initial={{ opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -8 }}
                transition={{ duration: 0.22 }}
              >
                <ExercisesView
                  lightMode={lightMode}
                  onOpenPlateCalc={(weight) => setPlateModal({ open: true, weight })}
                />
              </motion.div>
            )}

            {tab === 'progress' && (
              <motion.div
                key="progress"
                initial={{ opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -8 }}
                transition={{ duration: 0.22 }}
              >
                <ProgressView
                  lightMode={lightMode}
                  completedWorkouts={completedWorkouts}
                  totalPrs={totalPrs}
                  lifetimeVolumeKg={lifetimeVolumeKg}
                />
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      </div>

      {/* Mobile Floating Pill Bottom Navigation Dock */}
      <nav
        className={`lg:hidden fixed bottom-4 left-4 right-4 z-40 rounded-3xl border p-1.5 flex items-center justify-around shadow-2xl backdrop-blur-xl ${
          lightMode ? 'bg-white/95 border-slate-200' : 'bg-[#13151A]/95 border-[#262A34]'
        }`}
      >
        {TABS.map((t) => {
          const Icon = t.icon
          const isActive = tab === t.id
          return (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id)}
              className={`relative flex-1 py-2.5 rounded-2xl flex flex-col items-center gap-1 transition-colors ${
                isActive ? 'text-[#0B0C0E]' : 'opacity-60'
              }`}
            >
              {isActive && (
                <motion.span
                  layoutId="mobile-nav-pill"
                  transition={{ type: 'spring', stiffness: 400, damping: 32 }}
                  className="absolute inset-0 rounded-2xl bg-[#C8FF2E]"
                />
              )}
              <Icon className="relative z-10 h-4 w-4" />
              <span className="relative z-10 text-[10px] font-bold">{t.label}</span>
            </button>
          )
        })}
      </nav>

      {/* Modals */}
      <PlateCalculatorModal
        open={plateModal.open}
        initialWeight={plateModal.weight}
        lightMode={lightMode}
        onClose={() => setPlateModal((p) => ({ ...p, open: false }))}
      />

      <HydrationModal
        open={hydrationOpen}
        waterMl={waterMl}
        targetMl={targetWaterMl}
        lightMode={lightMode}
        onAdd={(ml) => setWaterMl((w) => w + ml)}
        onReset={() => setWaterMl(0)}
        onClose={() => setHydrationOpen(false)}
      />

      {/* Session Saved Toast */}
      <AnimatePresence>
        {toast && (
          <motion.div
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 24 }}
            className="fixed bottom-24 lg:bottom-8 right-6 z-50 px-5 py-3 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] font-bold text-xs shadow-xl"
          >
            {toast}
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}
