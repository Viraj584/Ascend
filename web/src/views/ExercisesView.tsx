import { useState } from 'react'
import { motion } from 'framer-motion'
import { Activity, Box, Dumbbell, Search, Trophy } from 'lucide-react'
import { EXERCISES, type ExerciseItem, type MuscleGroup } from '../data/ascendData'
import { MuscleAnatomyMap } from '../components/MuscleAnatomyMap'
import { MuscleAnatomy3D } from '../components/MuscleAnatomy3D'
import { ExerciseFormSim } from '../components/ExerciseFormSim'

interface ExercisesViewProps {
  lightMode: boolean
  onOpenPlateCalc: (weight: number) => void
}

const MUSCLE_FILTERS: Array<'All' | MuscleGroup> = [
  'All',
  'Chest',
  'Back',
  'Legs',
  'Shoulders',
  'Arms',
  'Core',
]

export function ExercisesView({ lightMode, onOpenPlateCalc }: ExercisesViewProps) {
  const [query, setQuery] = useState('')
  const [muscle, setMuscle] = useState<'All' | MuscleGroup>('All')
  const [selected, setSelected] = useState<ExerciseItem>(EXERCISES[0])
  const [anatomyMode, setAnatomyMode] = useState<'3d' | '2d'>('3d')

  const filtered = EXERCISES.filter((ex) => {
    const matchesMuscle = muscle === 'All' || ex.muscle === muscle
    const matchesQuery =
      !query.trim() ||
      ex.name.toLowerCase().includes(query.toLowerCase()) ||
      ex.equipment.toLowerCase().includes(query.toLowerCase())
    return matchesMuscle && matchesQuery
  })

  const cardBg = lightMode
    ? 'bg-white border-slate-200 text-slate-900'
    : 'bg-[#13151A] border-[#23262F] text-[#F4F5F7]'

  return (
    <div className="space-y-6 pb-12">
      <div>
        <p className="text-xs font-semibold uppercase tracking-widest text-[#C8FF2E]">
          Movement Directory
        </p>
        <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight mt-1">
          Exercise Library
        </h1>
      </div>

      {/* Search + Muscle Filter Chips */}
      <div className="flex flex-col md:flex-row gap-3 md:items-center justify-between">
        <div className="relative flex-1 max-w-md">
          <Search className="h-4 w-4 absolute left-3.5 top-1/2 -translate-y-1/2 opacity-45" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search exercises or equipment..."
            className={`w-full rounded-2xl border pl-10 pr-4 py-2.5 text-sm focus:outline-none focus:border-[#C8FF2E] ${
              lightMode
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#13151A] border-[#23262F] text-[#F4F5F7]'
            }`}
          />
        </div>

        <div className="flex flex-wrap gap-1.5">
          {MUSCLE_FILTERS.map((m) => (
            <button
              key={m}
              type="button"
              onClick={() => setMuscle(m)}
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold border transition ${
                muscle === m
                  ? 'border-[#C8FF2E] bg-[#C8FF2E] text-[#0B0C0E]'
                  : 'border-current/14 opacity-70 hover:opacity-100'
              }`}
            >
              {m}
            </button>
          ))}
        </div>
      </div>

      <div className="grid lg:grid-cols-12 gap-5 items-start">
        {/* Exercise List */}
        <div className="lg:col-span-6 grid sm:grid-cols-2 gap-3">
          {filtered.map((ex) => {
            const isSel = selected.id === ex.id
            return (
              <motion.button
                key={ex.id}
                layout
                type="button"
                onClick={() => setSelected(ex)}
                className={`text-left rounded-2xl border p-4 transition-all ${cardBg} ${
                  isSel ? 'ring-2 ring-[#C8FF2E] border-[#C8FF2E]' : 'hover:border-current/35'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="px-2 py-0.5 rounded-md bg-current/8 text-[10px] font-semibold uppercase tracking-wider">
                    {ex.muscle}
                  </span>
                  <span className="text-[10px] font-mono-num opacity-55">{ex.equipment}</span>
                </div>
                <div className="font-display font-bold text-base mt-2.5">{ex.name}</div>
                <div className="mt-2 flex items-center justify-between text-xs opacity-60">
                  <span>{ex.tracking}</span>
                  {ex.pr1rm > 0 && (
                    <span className="font-mono-num text-[#C8FF2E] font-semibold">
                      PR {ex.pr1rm}kg
                    </span>
                  )}
                </div>
              </motion.button>
            )
          })}
        </div>

        {/* Selected Exercise: 2D Form Simulation + Interactive 2D Human Anatomy Muscle Map */}
        <div className={`lg:col-span-6 rounded-3xl border p-6 space-y-6 sticky top-6 ${cardBg}`}>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#C8FF2E]/15 text-[#C8FF2E] text-xs font-semibold">
                <Dumbbell className="h-3.5 w-3.5" />
                {selected.muscle} · {selected.equipment}
              </span>
              <h2 className="font-display text-2xl font-bold mt-2">{selected.name}</h2>
            </div>

            {selected.pr1rm > 0 && (
              <button
                type="button"
                onClick={() => onOpenPlateCalc(Math.round((selected.pr1rm * 0.8) / 2.5) * 2.5)}
                className="inline-flex items-center gap-2 px-3.5 py-2 rounded-xl bg-[#C8FF2E] text-[#0B0C0E] text-xs font-bold hover:brightness-105 transition"
              >
                <Trophy className="h-3.5 w-3.5" />
                PR {selected.pr1rm}kg · Load 80%
              </button>
            )}
          </div>

          {/* 2D Biomechanical Form Simulation */}
          <div className="space-y-2">
            <div className="flex items-center gap-2 text-[11px] font-semibold uppercase tracking-wider opacity-60">
              <Activity className="h-3.5 w-3.5 text-[#C8FF2E]" />
              2D Correct Form Simulation
            </div>
            <ExerciseFormSim
              pattern={selected.simPattern}
              exerciseName={selected.name}
              tempo={selected.tempo}
              cue={selected.cue}
              lightMode={lightMode}
            />
          </div>

          {/* Interactive 3D Human Muscle Anatomy (BodyParts3D) + 2D Toggle */}
          <div className="space-y-2.5 pt-4 border-t border-current/10">
            <div className="flex items-center justify-between gap-2">
              <div className="inline-flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider opacity-65">
                <Box className="h-3.5 w-3.5 text-[#C8FF2E]" />
                Human Muscle Anatomy · Target Muscles
              </div>
              <div className="flex items-center gap-1 rounded-xl p-0.5 border border-current/12">
                <button
                  type="button"
                  onClick={() => setAnatomyMode('3d')}
                  className={`px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase transition ${
                    anatomyMode === '3d'
                      ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                      : 'opacity-65 hover:opacity-100'
                  }`}
                >
                  3D Real Muscles
                </button>
                <button
                  type="button"
                  onClick={() => setAnatomyMode('2d')}
                  className={`px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase transition ${
                    anatomyMode === '2d'
                      ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                      : 'opacity-65 hover:opacity-100'
                  }`}
                >
                  2D Map
                </button>
              </div>
            </div>

            {anatomyMode === '3d' ? (
              <MuscleAnatomy3D
                primaryMuscles={selected.primaryMuscles}
                secondaryMuscles={selected.secondaryMuscles}
                lightMode={lightMode}
              />
            ) : (
              <MuscleAnatomyMap
                primaryMuscles={selected.primaryMuscles}
                secondaryMuscles={selected.secondaryMuscles}
                lightMode={lightMode}
                onSelectMuscleGroup={(grp) => setMuscle(grp)}
              />
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
