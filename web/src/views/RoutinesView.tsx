import { useState } from 'react'
import { Check, Copy, Play, Sparkles } from 'lucide-react'
import { ROUTINES, type RoutineTemplate, type SplitTag } from '../data/ascendData'

interface RoutinesViewProps {
  lightMode: boolean
  onStartRoutine: (routine: RoutineTemplate) => void
}

export function RoutinesView({ lightMode, onStartRoutine }: RoutinesViewProps) {
  const [splitFilter, setSplitFilter] = useState<'All' | SplitTag>('All')
  const [goal, setGoal] = useState('Hypertrophy & Strength')
  const [days, setDays] = useState(4)
  const [copied, setCopied] = useState(false)

  const filtered =
    splitFilter === 'All' ? ROUTINES : ROUTINES.filter((r) => r.split === splitFilter)

  const aiPrompt = `Create an Ascend JSON workout split (${days} days/week) focused on ${goal}. Include barbell & dumbbell compounds with target sets, rep ranges, RPE (7.5–9), and form cues.`

  const handleCopyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(aiPrompt)
      setCopied(true)
      setTimeout(() => setCopied(false), 1800)
    } catch {
      // ignore
    }
  }

  const cardBg = lightMode
    ? 'bg-white border-slate-200 text-slate-900'
    : 'bg-[#13151A] border-[#23262F] text-[#F4F5F7]'

  return (
    <div className="space-y-6 pb-12">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs font-semibold uppercase tracking-widest text-[#C8FF2E]">
            Training Templates
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight mt-1">
            Routines &amp; AI Builder
          </h1>
        </div>

        <div className="flex gap-1.5">
          {(['All', 'PPL', 'Upper / Lower'] as const).map((sp) => (
            <button
              key={sp}
              type="button"
              onClick={() => setSplitFilter(sp)}
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold border transition ${
                splitFilter === sp
                  ? 'border-[#C8FF2E] bg-[#C8FF2E] text-[#0B0C0E]'
                  : 'border-current/15 opacity-70 hover:opacity-100'
              }`}
            >
              {sp}
            </button>
          ))}
        </div>
      </div>

      {/* Interactive AI Routine Builder Card (Ascend's signature tool) */}
      <div className={`rounded-3xl border p-6 space-y-4 ${cardBg}`}>
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <span className="h-10 w-10 rounded-2xl bg-[#C8FF2E]/15 text-[#C8FF2E] flex items-center justify-center">
              <Sparkles className="h-5 w-5" />
            </span>
            <div>
              <h2 className="font-display text-lg font-bold">AI Routine Prompt Builder</h2>
              <p className="text-xs opacity-60">
                Configure your training parameters and copy a structured Ascend JSON prompt
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={handleCopyPrompt}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] text-xs font-bold hover:brightness-105 transition"
          >
            {copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
            {copied ? 'Prompt Copied' : 'Copy AI Prompt'}
          </button>
        </div>

        <div className="flex flex-wrap items-center gap-3 pt-1">
          {['Hypertrophy & Strength', 'Powerlifting Peak', 'Athletic Conditioning'].map((g) => (
            <button
              key={g}
              type="button"
              onClick={() => setGoal(g)}
              className={`px-3 py-1.5 rounded-xl text-xs font-semibold border transition ${
                goal === g
                  ? 'border-[#C8FF2E] bg-[#C8FF2E]/15 text-[#C8FF2E]'
                  : 'border-current/12 opacity-65 hover:opacity-100'
              }`}
            >
              {g}
            </button>
          ))}
          <div className="flex items-center gap-1.5 ml-auto">
            <span className="text-xs opacity-60">Days/wk:</span>
            {[3, 4, 5, 6].map((d) => (
              <button
                key={d}
                type="button"
                onClick={() => setDays(d)}
                className={`h-8 w-8 rounded-xl font-mono-num text-xs font-bold border transition ${
                  days === d
                    ? 'border-[#C8FF2E] bg-[#C8FF2E] text-[#0B0C0E]'
                    : 'border-current/12 opacity-65 hover:opacity-100'
                }`}
              >
                {d}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Routine Cards Grid */}
      <div className="grid md:grid-cols-2 gap-4">
        {filtered.map((rt) => (
          <div
            key={rt.id}
            className={`rounded-3xl border p-6 flex flex-col justify-between gap-5 ${cardBg}`}
          >
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <span className="px-2.5 py-1 rounded-lg bg-current/8 text-[11px] font-semibold">
                  {rt.split}
                </span>
                <span className="font-mono-num text-xs opacity-60">
                  {rt.exercises.length} exercises · ~{rt.durationMin} min
                </span>
              </div>
              <h3 className="font-display text-xl font-bold">{rt.name}</h3>
              <p className="text-xs opacity-65 leading-relaxed">{rt.focus}</p>
              <div className="space-y-1.5 pt-2 border-t border-current/10">
                {rt.exercises.map((ex) => (
                  <div key={ex.exerciseId} className="flex items-center justify-between text-xs">
                    <span className="opacity-85">{ex.name}</span>
                    <span className="font-mono-num opacity-55">{ex.sets.length} sets</span>
                  </div>
                ))}
              </div>
            </div>

            <button
              type="button"
              onClick={() => onStartRoutine(rt)}
              className="w-full py-3 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] text-sm font-bold inline-flex items-center justify-center gap-2 hover:brightness-105 transition"
            >
              <Play className="h-4 w-4 fill-current" />
              Launch Session
            </button>
          </div>
        ))}
      </div>
    </div>
  )
}
