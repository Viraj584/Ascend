import { useEffect, useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import {
  Activity,
  Calculator,
  Check,
  CheckCircle2,
  Flame,
  Plus,
  Timer,
  Trophy,
  X,
} from 'lucide-react'
import {
  EXERCISES,
  estimate1RM,
  type ExerciseItem,
  type RoutineExercise,
  type RoutineTemplate,
} from '../data/ascendData'
import { ExerciseFormSim } from './ExerciseFormSim'
import { MuscleAnatomy3D } from './MuscleAnatomy3D'

interface ActiveWorkoutLoggerProps {
  routine: RoutineTemplate
  lightMode: boolean
  onOpenPlateCalc: (weight: number) => void
  onFinish: (summary: {
    routineName: string
    durationSec: number
    totalVolumeKg: number
    completedSets: number
    prsHit: number
  }) => void
  onCancel: () => void
}

function formatClock(sec: number): string {
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
}

export function ActiveWorkoutLogger({
  routine,
  lightMode,
  onOpenPlateCalc,
  onFinish,
  onCancel,
}: ActiveWorkoutLoggerProps) {
  const [exercises, setExercises] = useState<RoutineExercise[]>(() =>
    routine.exercises.map((ex) => ({
      ...ex,
      sets: ex.sets.map((s) => ({ ...s })),
    }))
  )
  const [elapsedSec, setElapsedSec] = useState(0)
  const [restSec, setRestSec] = useState(0)
  const [restTarget, setRestTarget] = useState(90)
  const [showFinishModal, setShowFinishModal] = useState(false)
  const [inspectExercise, setInspectExercise] = useState<ExerciseItem | null>(null)

  // Session stopwatch
  useEffect(() => {
    const id = setInterval(() => setElapsedSec((s) => s + 1), 1000)
    return () => clearInterval(id)
  }, [])

  // Active Rest Timer countdown
  useEffect(() => {
    if (restSec <= 0) return
    const id = setInterval(() => setRestSec((s) => Math.max(0, s - 1)), 1000)
    return () => clearInterval(id)
  }, [restSec])

  const totalSets = exercises.reduce((acc, ex) => acc + ex.sets.length, 0)
  const completedSets = exercises.reduce(
    (acc, ex) => acc + ex.sets.filter((s) => s.completed).length,
    0
  )
  const totalVolumeKg = exercises.reduce(
    (acc, ex) =>
      acc +
      ex.sets
        .filter((s) => s.completed)
        .reduce((sum, s) => sum + s.weight * s.reps, 0),
    0
  )
  const prsHit = exercises.reduce((acc, ex) => {
    const hasPr = ex.sets.some(
      (s) => s.completed && !s.isWarmup && estimate1RM(s.weight, s.reps) > ex.previousPr1rm
    )
    return acc + (hasPr ? 1 : 0)
  }, 0)

  const toggleSet = (exIdx: number, setIdx: number) => {
    setExercises((prev) =>
      prev.map((ex, ei) => {
        if (ei !== exIdx) return ex
        return {
          ...ex,
          sets: ex.sets.map((s, si) => {
            if (si !== setIdx) return s
            const nextDone = !s.completed
            if (nextDone) setRestSec(restTarget)
            return { ...s, completed: nextDone }
          }),
        }
      })
    )
  }

  const updateSetField = (
    exIdx: number,
    setIdx: number,
    field: 'weight' | 'reps' | 'rpe',
    val: number
  ) => {
    setExercises((prev) =>
      prev.map((ex, ei) => {
        if (ei !== exIdx) return ex
        return {
          ...ex,
          sets: ex.sets.map((s, si) =>
            si === setIdx ? { ...s, [field]: Math.max(0, val) } : s
          ),
        }
      })
    )
  }

  const addSet = (exIdx: number) => {
    setExercises((prev) =>
      prev.map((ex, ei) => {
        if (ei !== exIdx) return ex
        const last = ex.sets[ex.sets.length - 1]
        return {
          ...ex,
          sets: [
            ...ex.sets,
            {
              id: `${ex.exerciseId}-${Date.now()}`,
              weight: last?.weight ?? 40,
              reps: last?.reps ?? 8,
              rpe: last?.rpe ?? 8,
              completed: false,
            },
          ],
        }
      })
    )
  }

  const cardBg = lightMode
    ? 'bg-white border-slate-200 text-slate-900'
    : 'bg-[#13151A] border-[#23262F] text-[#F4F5F7]'
  const inputBg = lightMode
    ? 'bg-slate-100 text-slate-900 border-slate-200'
    : 'bg-[#1B1E26] text-[#F4F5F7] border-[#2A2E39]'

  return (
    <div className="space-y-6 pb-12">
      {/* Sticky Live Session Telemetry Bar */}
      <div
        className={`sticky top-3 z-30 rounded-3xl border p-4 sm:p-5 backdrop-blur-xl shadow-xl ${
          lightMode
            ? 'bg-white/90 border-slate-200'
            : 'bg-[#13151A]/92 border-[#262A34]'
        }`}
      >
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <span className="h-3 w-3 rounded-full bg-[#C8FF2E] animate-pulse" />
            <div>
              <div className="text-[11px] font-semibold uppercase tracking-wider text-[#C8FF2E]">
                LIVE SESSION
              </div>
              <h2 className="font-display text-lg sm:text-xl font-bold leading-tight">
                {routine.name}
              </h2>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3 sm:gap-5">
            <div className="text-right">
              <div className="text-[10px] uppercase tracking-wider opacity-55">Elapsed</div>
              <div className="font-mono-num text-lg font-bold">{formatClock(elapsedSec)}</div>
            </div>
            <div className="text-right">
              <div className="text-[10px] uppercase tracking-wider opacity-55">Volume</div>
              <div className="font-mono-num text-lg font-bold text-[#C8FF2E]">
                {totalVolumeKg.toLocaleString()} kg
              </div>
            </div>
            <div className="text-right">
              <div className="text-[10px] uppercase tracking-wider opacity-55">Sets</div>
              <div className="font-mono-num text-lg font-bold">
                {completedSets}/{totalSets}
              </div>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onCancel}
                className="px-3.5 py-2.5 rounded-2xl border border-current/15 text-xs font-semibold opacity-75 hover:opacity-100 transition"
              >
                Discard
              </button>
              <motion.button
                whileTap={{ scale: 0.96 }}
                type="button"
                onClick={() => setShowFinishModal(true)}
                className="px-5 py-2.5 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] text-xs font-bold tracking-wide hover:brightness-105 transition"
              >
                Finish Session
              </motion.button>
            </div>
          </div>
        </div>

        {/* Session Progress Bar + Interactive Rest Timer */}
        <div className="mt-4 pt-3.5 border-t border-current/10 flex flex-wrap items-center justify-between gap-4">
          <div className="flex-1 min-w-[180px]">
            <div className="h-2 rounded-full bg-current/10 overflow-hidden">
              <motion.div
                className="h-full bg-[#C8FF2E] rounded-full"
                animate={{ width: `${totalSets ? (completedSets / totalSets) * 100 : 0}%` }}
                transition={{ type: 'spring', stiffness: 160, damping: 24 }}
              />
            </div>
          </div>

          <div className="flex items-center gap-2">
            <Timer className={`h-4 w-4 ${restSec > 0 ? 'text-[#FF5C35]' : 'opacity-50'}`} />
            <span className="font-mono-num text-sm font-bold min-w-[48px]">
              {restSec > 0 ? formatClock(restSec) : 'Rest'}
            </span>
            {[60, 90, 120].map((sec) => (
              <button
                key={sec}
                type="button"
                onClick={() => {
                  setRestTarget(sec)
                  setRestSec(sec)
                }}
                className={`px-2.5 py-1 rounded-xl text-[11px] font-mono-num font-semibold border transition ${
                  restTarget === sec && restSec > 0
                    ? 'border-[#FF5C35] bg-[#FF5C35]/15 text-[#FF5C35]'
                    : 'border-current/12 opacity-65 hover:opacity-100'
                }`}
              >
                {sec}s
              </button>
            ))}
            {restSec > 0 && (
              <button
                type="button"
                onClick={() => setRestSec(0)}
                className="p-1 rounded-lg opacity-60 hover:opacity-100"
                title="Skip rest"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Exercise Cards */}
      <div className="space-y-4">
        {exercises.map((ex, exIdx) => {
          const bestSet1RM = Math.max(
            0,
            ...ex.sets
              .filter((s) => s.completed && !s.isWarmup)
              .map((s) => estimate1RM(s.weight, s.reps))
          )
          const isPr = bestSet1RM > ex.previousPr1rm

          return (
            <motion.div
              key={ex.exerciseId}
              layout
              className={`rounded-3xl border p-5 sm:p-6 space-y-4 ${cardBg}`}
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-current/8 opacity-80">
                      {ex.muscle}
                    </span>
                    <span className="text-xs font-mono-num opacity-55">
                      PR 1RM: {ex.previousPr1rm} kg
                    </span>
                    {isPr && (
                      <motion.span
                        initial={{ scale: 0.7, opacity: 0 }}
                        animate={{ scale: 1, opacity: 1 }}
                        className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-[#FF5C35]/20 text-[#FF5C35] text-[11px] font-bold"
                      >
                        <Flame className="h-3 w-3" />
                        NEW 1RM PR · {bestSet1RM}kg
                      </motion.span>
                    )}
                  </div>
                  <h3 className="font-display text-xl font-bold mt-1.5">{ex.name}</h3>
                  <p className="text-xs opacity-60 mt-1">{ex.cue}</p>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      const found = EXERCISES.find((item) => item.id === ex.exerciseId)
                      if (found) setInspectExercise(found)
                    }}
                    className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-current/15 text-xs font-semibold hover:border-[#C8FF2E] transition"
                  >
                    <Activity className="h-3.5 w-3.5 text-[#38BDF8]" />
                    Form &amp; Muscles
                  </button>
                  <button
                    type="button"
                    onClick={() => onOpenPlateCalc(ex.sets[ex.sets.length - 1]?.weight ?? 80)}
                    className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-current/15 text-xs font-semibold hover:border-[#C8FF2E] transition"
                  >
                    <Calculator className="h-3.5 w-3.5 text-[#C8FF2E]" />
                    Plates
                  </button>
                </div>
              </div>

              {/* Set Table */}
              <div className="space-y-2">
                <div className="grid grid-cols-12 gap-2 px-2 text-[10px] font-semibold uppercase tracking-wider opacity-50">
                  <div className="col-span-2">Set</div>
                  <div className="col-span-3">Weight (kg)</div>
                  <div className="col-span-3">Reps</div>
                  <div className="col-span-2">RPE</div>
                  <div className="col-span-2 text-right">Log</div>
                </div>

                {ex.sets.map((s, setIdx) => (
                  <motion.div
                    key={s.id}
                    layout
                    className={`grid grid-cols-12 gap-2 items-center rounded-2xl p-2 border transition-colors ${
                      s.completed
                        ? 'border-[#C8FF2E]/40 bg-[#C8FF2E]/10'
                        : 'border-current/8 bg-current/[0.02]'
                    }`}
                  >
                    <div className="col-span-2 flex items-center gap-1.5 pl-1">
                      <span
                        className={`h-7 w-7 rounded-xl flex items-center justify-center font-mono-num text-xs font-bold ${
                          s.isWarmup
                            ? 'bg-amber-500/20 text-amber-400'
                            : 'bg-current/10'
                        }`}
                      >
                        {s.isWarmup ? 'W' : setIdx + 1}
                      </span>
                    </div>

                    <div className="col-span-3">
                      <input
                        type="number"
                        step="2.5"
                        value={s.weight}
                        onChange={(e) =>
                          updateSetField(exIdx, setIdx, 'weight', parseFloat(e.target.value) || 0)
                        }
                        className={`w-full rounded-xl border px-2.5 py-2 font-mono-num text-sm font-semibold focus:outline-none focus:border-[#C8FF2E] ${inputBg}`}
                      />
                    </div>

                    <div className="col-span-3">
                      <input
                        type="number"
                        value={s.reps}
                        onChange={(e) =>
                          updateSetField(exIdx, setIdx, 'reps', parseInt(e.target.value, 10) || 0)
                        }
                        className={`w-full rounded-xl border px-2.5 py-2 font-mono-num text-sm font-semibold focus:outline-none focus:border-[#C8FF2E] ${inputBg}`}
                      />
                    </div>

                    <div className="col-span-2">
                      <input
                        type="number"
                        step="0.5"
                        min="5"
                        max="10"
                        value={s.rpe}
                        onChange={(e) =>
                          updateSetField(exIdx, setIdx, 'rpe', parseFloat(e.target.value) || 8)
                        }
                        className={`w-full rounded-xl border px-2 py-2 font-mono-num text-sm font-semibold focus:outline-none focus:border-[#C8FF2E] ${inputBg}`}
                      />
                    </div>

                    <div className="col-span-2 flex justify-end">
                      <motion.button
                        whileTap={{ scale: 0.85 }}
                        type="button"
                        onClick={() => toggleSet(exIdx, setIdx)}
                        className={`h-10 w-10 rounded-xl flex items-center justify-center transition-colors ${
                          s.completed
                            ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                            : 'border border-current/20 hover:border-[#C8FF2E]'
                        }`}
                        aria-label={`Mark set ${setIdx + 1} complete`}
                      >
                        <Check className="h-4 w-4 stroke-[2.75]" />
                      </motion.button>
                    </div>
                  </motion.div>
                ))}
              </div>

              <button
                type="button"
                onClick={() => addSet(exIdx)}
                className="w-full py-2.5 rounded-2xl border border-dashed border-current/18 text-xs font-semibold opacity-70 hover:opacity-100 hover:border-[#C8FF2E] transition inline-flex items-center justify-center gap-1.5"
              >
                <Plus className="h-3.5 w-3.5" />
                Add Set
              </button>
            </motion.div>
          )
        })}
      </div>

      {/* Mid-Workout 2D Form & Muscle Anatomy Modal */}
      <AnimatePresence>
        {inspectExercise && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setInspectExercise(null)}
            className="fixed inset-0 z-50 bg-black/75 backdrop-blur-md flex items-center justify-center p-4 overflow-y-auto"
          >
            <motion.div
              initial={{ scale: 0.94, y: 16 }}
              animate={{ scale: 1, y: 0 }}
              exit={{ scale: 0.94, y: 16 }}
              onClick={(e) => e.stopPropagation()}
              className={`w-full max-w-2xl rounded-3xl border p-6 space-y-5 max-h-[90vh] overflow-y-auto ${cardBg}`}
            >
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-[11px] font-semibold uppercase tracking-wider text-[#C8FF2E]">
                    {inspectExercise.muscle} · {inspectExercise.equipment}
                  </span>
                  <h3 className="font-display text-xl font-bold">{inspectExercise.name}</h3>
                </div>
                <button
                  type="button"
                  onClick={() => setInspectExercise(null)}
                  className="p-2 rounded-xl hover:bg-white/10 transition"
                  aria-label="Close form guide"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>

              <ExerciseFormSim
                pattern={inspectExercise.simPattern}
                exerciseName={inspectExercise.name}
                tempo={inspectExercise.tempo}
                cue={inspectExercise.cue}
                lightMode={lightMode}
              />

              <MuscleAnatomy3D
                primaryMuscles={inspectExercise.primaryMuscles}
                secondaryMuscles={inspectExercise.secondaryMuscles}
                lightMode={lightMode}
              />
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Finish Workout Summary Modal */}
      <AnimatePresence>
        {showFinishModal && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 bg-black/75 backdrop-blur-md flex items-center justify-center p-4"
            onClick={() => setShowFinishModal(false)}
          >
            <motion.div
              initial={{ scale: 0.92, y: 16 }}
              animate={{ scale: 1, y: 0 }}
              exit={{ scale: 0.92, y: 16 }}
              onClick={(e) => e.stopPropagation()}
              className={`w-full max-w-md rounded-3xl border p-7 space-y-6 text-center ${cardBg}`}
            >
              <div className="mx-auto h-14 w-14 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] flex items-center justify-center">
                <Trophy className="h-7 w-7" />
              </div>
              <div>
                <h3 className="font-display text-2xl font-bold">Session Complete</h3>
                <p className="text-sm opacity-65 mt-1">{routine.name}</p>
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div className="rounded-2xl border border-current/12 p-3">
                  <div className="text-[10px] uppercase opacity-55">Time</div>
                  <div className="font-mono-num text-lg font-bold mt-0.5">
                    {formatClock(elapsedSec)}
                  </div>
                </div>
                <div className="rounded-2xl border border-current/12 p-3">
                  <div className="text-[10px] uppercase opacity-55">Volume</div>
                  <div className="font-mono-num text-lg font-bold text-[#C8FF2E] mt-0.5">
                    {totalVolumeKg}kg
                  </div>
                </div>
                <div className="rounded-2xl border border-current/12 p-3">
                  <div className="text-[10px] uppercase opacity-55">PRs</div>
                  <div className="font-mono-num text-lg font-bold text-[#FF5C35] mt-0.5">
                    {prsHit}
                  </div>
                </div>
              </div>

              <button
                type="button"
                onClick={() =>
                  onFinish({
                    routineName: routine.name,
                    durationSec: elapsedSec,
                    totalVolumeKg,
                    completedSets,
                    prsHit,
                  })
                }
                className="w-full py-3.5 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] font-bold text-sm inline-flex items-center justify-center gap-2 hover:brightness-105 transition"
              >
                <CheckCircle2 className="h-4 w-4" />
                Save to Progress &amp; Finish
              </button>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}
