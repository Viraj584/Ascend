import { useState } from 'react'
import {
  ANATOMY_MUSCLES,
  type AnatomyMuscleId,
  type MuscleGroup,
} from '../data/ascendData'

interface MuscleAnatomyMapProps {
  primaryMuscles: AnatomyMuscleId[]
  secondaryMuscles: AnatomyMuscleId[]
  lightMode: boolean
  onSelectMuscleGroup?: (group: MuscleGroup) => void
}

/**
 * Interactive 2D Human Anatomy Muscle Map (Front + Back views).
 * - Highlights Primary movers in Volt Lime (#C8FF2E) and Secondary synergists in Signal Coral (#FF5C35).
 * - Hovering any muscle group displays its exact anatomical name, common name, and training role.
 * - Clicking a muscle optionally filters the Exercise Library to that muscle group.
 */
export function MuscleAnatomyMap({
  primaryMuscles,
  secondaryMuscles,
  lightMode,
  onSelectMuscleGroup,
}: MuscleAnatomyMapProps) {
  const [hovered, setHovered] = useState<AnatomyMuscleId | null>(null)

  const getRole = (id: AnatomyMuscleId): 'Primary' | 'Secondary' | 'Resting' => {
    if (primaryMuscles.includes(id)) return 'Primary'
    if (secondaryMuscles.includes(id)) return 'Secondary'
    return 'Resting'
  }

  const getFill = (id: AnatomyMuscleId) => {
    const isHov = hovered === id
    const role = getRole(id)
    if (role === 'Primary') return isHov ? '#DCFF6B' : '#C8FF2E'
    if (role === 'Secondary') return isHov ? '#FF7A59' : '#FF5C35'
    if (isHov) return lightMode ? '#94A3B8' : '#475569'
    return lightMode ? '#CBD5E1' : '#262A36'
  }

  const getStroke = (id: AnatomyMuscleId) => {
    if (hovered === id) return lightMode ? '#0F172A' : '#FFFFFF'
    return lightMode ? '#64748B' : '#0B0C0E'
  }

  const bindMuscle = (id: AnatomyMuscleId) => ({
    fill: getFill(id),
    stroke: getStroke(id),
    strokeWidth: hovered === id ? 2 : 1.1,
    className: 'cursor-pointer transition-colors duration-200',
    onMouseEnter: () => setHovered(id),
    onMouseLeave: () => setHovered(null),
    onClick: () => onSelectMuscleGroup?.(ANATOMY_MUSCLES[id].group),
  })

  const bodyBase = lightMode ? '#E2E8F0' : '#1A1D26'
  const hoveredMeta = hovered ? ANATOMY_MUSCLES[hovered] : null
  const hoveredRole = hovered ? getRole(hovered) : null

  return (
    <div className="space-y-4">
      {/* Live Hover Anatomical Readout Bar */}
      <div
        className={`rounded-2xl border px-4 py-3 flex items-center justify-between gap-3 min-h-[60px] transition-colors ${
          lightMode
            ? 'bg-slate-50 border-slate-200'
            : 'bg-[#0B0C0E] border-[#23262F]'
        }`}
      >
        {hoveredMeta ? (
          <>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-display font-bold text-sm">
                  {hoveredMeta.commonName}
                </span>
                <span className="text-xs opacity-55">·</span>
                <span className="font-mono-num text-xs opacity-75 italic">
                  {hoveredMeta.anatomicalName}
                </span>
              </div>
              <div className="text-[11px] opacity-55 mt-0.5">
                Group: {hoveredMeta.group} ({hoveredMeta.side === 'front' ? 'Anterior' : 'Posterior'} view)
              </div>
            </div>
            <span
              className={`px-2.5 py-1 rounded-full text-[10px] font-bold uppercase tracking-wider shrink-0 ${
                hoveredRole === 'Primary'
                  ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                  : hoveredRole === 'Secondary'
                    ? 'bg-[#FF5C35] text-white'
                    : 'bg-current/10 opacity-70'
              }`}
            >
              {hoveredRole}
            </span>
          </>
        ) : (
          <div className="flex flex-wrap items-center justify-between w-full gap-2">
            <span className="text-xs opacity-60">
              Hover any muscle on the diagram to inspect its anatomy name &amp; role
            </span>
            <div className="flex items-center gap-3 text-[11px] font-semibold">
              <span className="inline-flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-[#C8FF2E]" />
                Primary
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-[#FF5C35]" />
                Secondary
              </span>
            </div>
          </div>
        )}
      </div>

      {/* Dual Anterior (Front) + Posterior (Back) 2D Anatomy Diagrams */}
      <div className="grid grid-cols-2 gap-3">
        {/* ANTERIOR (FRONT) VIEW */}
        <div
          className={`rounded-2xl border p-3 flex flex-col items-center ${
            lightMode ? 'bg-slate-50/80 border-slate-200' : 'bg-[#0E1015] border-[#23262F]'
          }`}
        >
          <span className="text-[10px] font-mono-num font-semibold uppercase tracking-widest opacity-50 mb-1">
            Anterior · Front
          </span>
          <svg viewBox="0 0 180 340" className="w-full max-w-[165px] h-auto select-none">
            {/* Silhouette Head, Neck, Forearms, Hands, Feet */}
            <circle cx="90" cy="26" r="16" fill={bodyBase} />
            <rect x="82" y="40" width="16" height="14" rx="5" fill={bodyBase} />
            {/* Forearms & Hands */}
            <path d="M35 124 L25 170 L35 173 L45 128 Z" fill={bodyBase} />
            <path d="M145 124 L155 170 L145 173 L135 128 Z" fill={bodyBase} />
            {/* Lower legs */}
            <path d="M64 252 L60 318 L76 318 L79 252 Z" fill={bodyBase} />
            <path d="M116 252 L120 318 L104 318 L101 252 Z" fill={bodyBase} />

            {/* Front & Side Deltoids */}
            <g {...bindMuscle('front-delts')}>
              <path d="M44 58 Q56 50 64 62 L58 84 Q42 82 40 68 Z" />
              <path d="M136 58 Q124 50 116 62 L122 84 Q138 82 140 68 Z" />
            </g>

            {/* Pectoralis Major (Chest) */}
            <g {...bindMuscle('pecs')}>
              <path d="M63 60 L89 63 L89 96 Q70 98 60 84 Z" />
              <path d="M117 60 L91 63 L91 96 Q110 98 120 84 Z" />
            </g>

            {/* Biceps Brachii */}
            <g {...bindMuscle('biceps')}>
              <path d="M41 85 L55 86 L49 125 L35 122 Z" />
              <path d="M139 85 L125 86 L131 125 L145 122 Z" />
            </g>

            {/* Rectus Abdominis (Abs) */}
            <g {...bindMuscle('abs')}>
              <rect x="77" y="99" width="12" height="15" rx="3" />
              <rect x="91" y="99" width="12" height="15" rx="3" />
              <rect x="77" y="117" width="12" height="15" rx="3" />
              <rect x="91" y="117" width="12" height="15" rx="3" />
              <rect x="78" y="135" width="11" height="18" rx="3" />
              <rect x="91" y="135" width="11" height="18" rx="3" />
            </g>

            {/* Obliques */}
            <g {...bindMuscle('obliques')}>
              <path d="M62 96 L75 100 L75 148 L64 142 Z" />
              <path d="M118 96 L105 100 L105 148 L116 142 Z" />
            </g>

            {/* Quadriceps Femoris */}
            <g {...bindMuscle('quads')}>
              <path d="M63 158 L88 162 L85 248 L64 246 Q57 204 63 158 Z" />
              <path d="M117 158 L92 162 L95 248 L116 246 Q123 204 117 158 Z" />
            </g>
          </svg>
        </div>

        {/* POSTERIOR (BACK) VIEW */}
        <div
          className={`rounded-2xl border p-3 flex flex-col items-center ${
            lightMode ? 'bg-slate-50/80 border-slate-200' : 'bg-[#0E1015] border-[#23262F]'
          }`}
        >
          <span className="text-[10px] font-mono-num font-semibold uppercase tracking-widest opacity-50 mb-1">
            Posterior · Back
          </span>
          <svg viewBox="0 0 180 340" className="w-full max-w-[165px] h-auto select-none">
            {/* Silhouette Head, Forearms */}
            <circle cx="90" cy="26" r="16" fill={bodyBase} />
            <path d="M35 124 L25 170 L35 173 L45 128 Z" fill={bodyBase} />
            <path d="M145 124 L155 170 L145 173 L135 128 Z" fill={bodyBase} />

            {/* Trapezius & Rhomboids */}
            <g {...bindMuscle('traps')}>
              <path d="M80 44 L100 44 L120 62 L90 106 L60 62 Z" />
            </g>

            {/* Rear Delts */}
            <g {...bindMuscle('rear-delts')}>
              <path d="M43 59 L60 61 L56 84 L40 74 Z" />
              <path d="M137 59 L120 61 L124 84 L140 74 Z" />
            </g>

            {/* Triceps Brachii */}
            <g {...bindMuscle('triceps')}>
              <path d="M40 84 L55 86 L49 125 L35 122 Z" />
              <path d="M140 84 L125 86 L131 125 L145 122 Z" />
            </g>

            {/* Latissimus Dorsi */}
            <g {...bindMuscle('lats')}>
              <path d="M58 84 L86 106 L78 136 L62 126 Z" />
              <path d="M122 84 L94 106 L102 136 L118 126 Z" />
            </g>

            {/* Erector Spinae (Lower Back) */}
            <g {...bindMuscle('lower-back')}>
              <path d="M78 118 L102 118 L105 152 L75 152 Z" />
            </g>

            {/* Gluteus Maximus */}
            <g {...bindMuscle('glutes')}>
              <path d="M63 154 L89 156 L88 194 Q68 198 60 180 Z" />
              <path d="M117 154 L91 156 L92 194 Q112 198 120 180 Z" />
            </g>

            {/* Hamstrings */}
            <g {...bindMuscle('hamstrings')}>
              <path d="M62 194 L87 196 L84 252 L64 250 Z" />
              <path d="M118 194 L93 196 L96 252 L116 250 Z" />
            </g>

            {/* Calves (Gastrocnemius) */}
            <g {...bindMuscle('calves')}>
              <path d="M64 256 L81 256 L77 314 L63 314 Q58 282 64 256 Z" />
              <path d="M116 256 L99 256 L103 314 L117 314 Q122 282 116 256 Z" />
            </g>
          </svg>
        </div>
      </div>

      {/* Active Target Muscle Chips */}
      <div className="flex flex-wrap gap-1.5">
        {primaryMuscles.map((id) => (
          <span
            key={id}
            onMouseEnter={() => setHovered(id)}
            onMouseLeave={() => setHovered(null)}
            className="px-2.5 py-1 rounded-lg bg-[#C8FF2E]/15 border border-[#C8FF2E]/40 text-[#C8FF2E] text-[11px] font-semibold cursor-pointer"
          >
            {ANATOMY_MUSCLES[id].commonName} · {ANATOMY_MUSCLES[id].anatomicalName}
          </span>
        ))}
        {secondaryMuscles.map((id) => (
          <span
            key={id}
            onMouseEnter={() => setHovered(id)}
            onMouseLeave={() => setHovered(null)}
            className="px-2.5 py-1 rounded-lg bg-[#FF5C35]/15 border border-[#FF5C35]/35 text-[#FF5C35] text-[11px] font-semibold cursor-pointer"
          >
            {ANATOMY_MUSCLES[id].commonName}
          </span>
        ))}
      </div>
    </div>
  )
}
