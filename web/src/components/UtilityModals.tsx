import { useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { Calculator, Droplets, Minus, Plus, RotateCcw, X } from 'lucide-react'
import { calculatePlatesPerSide } from '../data/ascendData'

interface PlateModalProps {
  open: boolean
  initialWeight: number
  lightMode: boolean
  onClose: () => void
}

export function PlateCalculatorModal({
  open,
  initialWeight,
  lightMode,
  onClose,
}: PlateModalProps) {
  const [targetWeight, setTargetWeight] = useState(initialWeight || 100)
  const [barWeight, setBarWeight] = useState(20)

  const { plates, achievedWeight } = calculatePlatesPerSide(targetWeight, barWeight)
  const surface = lightMode
    ? 'bg-white text-slate-900 border-slate-200'
    : 'bg-[#13151A] text-[#F4F5F7] border-[#262A34]'

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          onClick={onClose}
          className="fixed inset-0 z-50 bg-black/70 backdrop-blur-md flex items-center justify-center p-4"
        >
          <motion.div
            initial={{ opacity: 0, scale: 0.94, y: 16 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.94, y: 16 }}
            transition={{ type: 'spring', stiffness: 360, damping: 28 }}
            onClick={(e) => e.stopPropagation()}
            className={`w-full max-w-xl rounded-3xl border p-6 sm:p-7 shadow-2xl space-y-6 ${surface}`}
          >
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <span className="h-10 w-10 rounded-2xl bg-[#C8FF2E] text-[#0B0C0E] flex items-center justify-center">
                  <Calculator className="h-5 w-5" />
                </span>
                <div>
                  <h3 className="font-display text-xl font-bold">Plate Calculator</h3>
                  <p className="text-xs opacity-60">Visual Olympic barbell loader (per side)</p>
                </div>
              </div>
              <button
                type="button"
                onClick={onClose}
                className="p-2 rounded-xl hover:bg-white/10 transition"
                aria-label="Close plate calculator"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Weight Controls */}
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                <button
                  type="button"
                  onClick={() => setTargetWeight((w) => Math.max(barWeight, w - 2.5))}
                  className="h-11 w-11 rounded-2xl border border-current/15 flex items-center justify-center hover:border-[#C8FF2E] transition"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <div className="text-center min-w-[110px]">
                  <div className="font-mono-num text-4xl font-bold tracking-tight">
                    {achievedWeight}
                    <span className="text-base font-normal opacity-55 ml-1">kg</span>
                  </div>
                  <div className="text-[11px] opacity-55">
                    {((achievedWeight - barWeight) / 2).toFixed(2).replace(/\.00$/, '')} kg / side
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setTargetWeight((w) => Math.min(300, w + 2.5))}
                  className="h-11 w-11 rounded-2xl border border-current/15 flex items-center justify-center hover:border-[#C8FF2E] transition"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>

              <div className="flex items-center gap-1.5 rounded-2xl p-1 border border-current/12">
                {[20, 15].map((bw) => (
                  <button
                    key={bw}
                    type="button"
                    onClick={() => setBarWeight(bw)}
                    className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition ${
                      barWeight === bw
                        ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                        : 'opacity-65 hover:opacity-100'
                    }`}
                  >
                    {bw}kg Bar
                  </button>
                ))}
              </div>
            </div>

            {/* Quick Weight Presets */}
            <div className="flex flex-wrap gap-2">
              {[60, 80, 100, 120, 140, 160].map((preset) => (
                <button
                  key={preset}
                  type="button"
                  onClick={() => setTargetWeight(preset)}
                  className={`px-3 py-1.5 rounded-xl text-xs font-mono-num font-semibold border transition ${
                    targetWeight === preset
                      ? 'border-[#C8FF2E] bg-[#C8FF2E]/15 text-[#C8FF2E]'
                      : 'border-current/12 opacity-70 hover:opacity-100'
                  }`}
                >
                  {preset} kg
                </button>
              ))}
            </div>

            {/* Interactive Visual Olympic Barbell Diagram */}
            <div
              className={`rounded-2xl border p-6 flex flex-col items-center justify-center min-h-[168px] ${
                lightMode ? 'bg-slate-50 border-slate-200' : 'bg-[#0B0C0E] border-[#23262F]'
              }`}
            >
              <div className="flex items-center justify-center w-full">
                {/* Left Sleeve + Plates (mirrored) */}
                <div className="flex items-center justify-end gap-1 min-w-[100px]">
                  {[...plates].reverse().map((p, idx) => (
                    <motion.div
                      key={`L-${idx}-${p.weight}`}
                      initial={{ scaleY: 0.4, opacity: 0, x: -12 }}
                      animate={{ scaleY: 1, opacity: 1, x: 0 }}
                      className="w-3.5 rounded-sm flex items-center justify-center shadow-sm"
                      style={{
                        height: `${p.heightPx}px`,
                        backgroundColor: p.color,
                      }}
                      title={`${p.weight} kg`}
                    />
                  ))}
                  <div className="w-2.5 h-10 rounded-sm bg-slate-500" />
                </div>

                {/* Knurled Barbell Shaft */}
                <div className="h-3 flex-1 max-w-[170px] bg-gradient-to-b from-slate-300 via-slate-400 to-slate-500 rounded-full mx-0.5" />

                {/* Right Sleeve + Plates */}
                <div className="flex items-center justify-start gap-1 min-w-[100px]">
                  <div className="w-2.5 h-10 rounded-sm bg-slate-500" />
                  {plates.map((p, idx) => (
                    <motion.div
                      key={`R-${idx}-${p.weight}`}
                      initial={{ scaleY: 0.4, opacity: 0, x: 12 }}
                      animate={{ scaleY: 1, opacity: 1, x: 0 }}
                      className="w-3.5 rounded-sm flex items-center justify-center shadow-sm"
                      style={{
                        height: `${p.heightPx}px`,
                        backgroundColor: p.color,
                      }}
                      title={`${p.weight} kg`}
                    />
                  ))}
                </div>
              </div>

              {/* Per-Side Plate Breakdown Chips */}
              <div className="mt-5 flex flex-wrap justify-center gap-2">
                {plates.length === 0 ? (
                  <span className="text-xs opacity-55">Empty {barWeight}kg barbell</span>
                ) : (
                  plates.map((p, i) => (
                    <span
                      key={i}
                      className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-mono-num font-semibold border border-current/12"
                    >
                      <span
                        className="h-2.5 w-2.5 rounded-full"
                        style={{ backgroundColor: p.color }}
                      />
                      {p.label}kg
                    </span>
                  ))
                )}
              </div>
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  )
}

interface HydrationModalProps {
  open: boolean
  waterMl: number
  targetMl: number
  lightMode: boolean
  onAdd: (ml: number) => void
  onReset: () => void
  onClose: () => void
}

export function HydrationModal({
  open,
  waterMl,
  targetMl,
  lightMode,
  onAdd,
  onReset,
  onClose,
}: HydrationModalProps) {
  const pct = Math.min(100, Math.round((waterMl / targetMl) * 100))
  const radius = 64
  const circ = 2 * Math.PI * radius
  const dashOffset = circ - (pct / 100) * circ

  const surface = lightMode
    ? 'bg-white text-slate-900 border-slate-200'
    : 'bg-[#13151A] text-[#F4F5F7] border-[#262A34]'

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          onClick={onClose}
          className="fixed inset-0 z-50 bg-black/70 backdrop-blur-md flex items-center justify-center p-4"
        >
          <motion.div
            initial={{ opacity: 0, scale: 0.94, y: 16 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.94, y: 16 }}
            transition={{ type: 'spring', stiffness: 360, damping: 28 }}
            onClick={(e) => e.stopPropagation()}
            className={`w-full max-w-md rounded-3xl border p-6 sm:p-7 shadow-2xl space-y-6 ${surface}`}
          >
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <span className="h-10 w-10 rounded-2xl bg-[#38BDF8]/20 text-[#38BDF8] flex items-center justify-center">
                  <Droplets className="h-5 w-5" />
                </span>
                <div>
                  <h3 className="font-display text-xl font-bold">Hydration</h3>
                  <p className="text-xs opacity-60">Daily goal · {targetMl} ml</p>
                </div>
              </div>
              <button
                type="button"
                onClick={onClose}
                className="p-2 rounded-xl hover:bg-white/10 transition"
                aria-label="Close hydration tracker"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Animated SVG Ring */}
            <div className="flex flex-col items-center py-2">
              <div className="relative h-44 w-44 flex items-center justify-center">
                <svg className="h-full w-full -rotate-90" viewBox="0 0 160 160">
                  <circle
                    cx="80"
                    cy="80"
                    r={radius}
                    stroke="currentColor"
                    strokeOpacity="0.1"
                    strokeWidth="12"
                    fill="none"
                  />
                  <motion.circle
                    cx="80"
                    cy="80"
                    r={radius}
                    stroke="#38BDF8"
                    strokeWidth="12"
                    strokeLinecap="round"
                    fill="none"
                    strokeDasharray={circ}
                    animate={{ strokeDashoffset: dashOffset }}
                    transition={{ type: 'spring', stiffness: 120, damping: 20 }}
                  />
                </svg>
                <div className="absolute inset-0 flex flex-col items-center justify-center">
                  <span className="font-mono-num text-3xl font-bold">{waterMl}</span>
                  <span className="text-xs opacity-60">ml · {pct}%</span>
                </div>
              </div>
            </div>

            {/* Quick Add Buttons */}
            <div className="grid grid-cols-3 gap-2.5">
              {[200, 350, 500].map((ml) => (
                <motion.button
                  key={ml}
                  whileTap={{ scale: 0.94 }}
                  type="button"
                  onClick={() => onAdd(ml)}
                  className="py-3 rounded-2xl bg-[#38BDF8]/15 border border-[#38BDF8]/35 text-[#38BDF8] font-mono-num text-sm font-semibold hover:bg-[#38BDF8] hover:text-[#0B0C0E] transition"
                >
                  +{ml} ml
                </motion.button>
              ))}
            </div>

            <div className="flex items-center justify-between pt-2 border-t border-current/10">
              <span className="text-xs opacity-60">
                {waterMl >= targetMl
                  ? 'Daily hydration target reached!'
                  : `${targetMl - waterMl} ml remaining today`}
              </span>
              <button
                type="button"
                onClick={onReset}
                className="inline-flex items-center gap-1.5 text-xs font-medium opacity-65 hover:opacity-100 transition"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Reset
              </button>
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  )
}
