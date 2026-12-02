import { useEffect, useState } from 'react'
import { AlertTriangle, CheckCircle2, Pause, Play } from 'lucide-react'
import type { FormSimPattern } from '../data/ascendData'

interface ExerciseFormSimProps {
  pattern: FormSimPattern
  exerciseName: string
  tempo: string
  cue: string
  lightMode: boolean
}

function lerp(a: number, b: number, t: number): number {
  return a + (b - a) * t
}

const FORM_CORRECTIONS: Record<FormSimPattern, { mistake: string; fix: string }> = {
  'bench-press': {
    mistake: 'Flaring elbows to 90° and bouncing the bar off the upper chest.',
    fix: 'Tuck elbows ~45°, retract shoulder blades, and touch lower sternum with a 1s control.',
  },
  squat: {
    mistake: 'Caving knees inward and collapsing the chest forward out of the bottom.',
    fix: 'Brace 360°, keep barbell stacked vertically over mid-foot, and drive knees over toes.',
  },
  hinge: {
    mistake: 'Rounding the lumbar spine and letting the bar drift away from the shins.',
    fix: 'Lock lats down, push hips straight back with soft knees, keep bar dragging along thighs.',
  },
  row: {
    mistake: 'Jerking the torso upright with lower-back momentum on every pull.',
    fix: 'Hold a fixed 45° hip hinge and pull elbows cleanly toward your lower ribs.',
  },
  'overhead-press': {
    mistake: 'Hyperextending the lower back and pressing the bar forward around the face.',
    fix: 'Squeeze glutes & ribs down; tuck chin slightly and drive straight up over mid-foot.',
  },
  pulldown: {
    mistake: 'Leaning way back and pulling with biceps instead of depressing the lats.',
    fix: 'Depress shoulders first, drive elbows straight down toward your pockets.',
  },
  curl: {
    mistake: 'Swinging elbows forward and using hip momentum to heave the bar up.',
    fix: 'Pin upper arms to your sides and curl strictly through elbow flexion.',
  },
  pushdown: {
    mistake: 'Letting elbows flare out and shoulders roll forward during lockout.',
    fix: 'Lock elbows tightly at your ribs and extend forearms cleanly to full triceps squeeze.',
  },
  'lateral-raise': {
    mistake: 'Shrugging upper traps and swinging dumbbells above shoulder height.',
    fix: 'Keep traps depressed and raise in the 30° scapular plane just to shoulder height.',
  },
  'leg-raise': {
    mistake: 'Swinging legs with momentum while leaving the pelvis flat.',
    fix: 'Curl the pelvis upward toward the ribs slowly and control the descent.',
  },
  cardio: {
    mistake: 'Holding onto the treadmill rails and slouching the upper back.',
    fix: 'Walk tall with natural arm swing and steady nasal breathing in Zone 2.',
  },
}

/**
 * Draw a sculpted, anatomically tapered human limb segment (instead of a stickman line!)
 */
function MuscleSegment({
  x1,
  y1,
  x2,
  y2,
  r1,
  r2,
  fill,
  stroke,
}: {
  x1: number
  y1: number
  x2: number
  y2: number
  r1: number
  r2: number
  fill: string
  stroke: string
}) {
  const dx = x2 - x1
  const dy = y2 - y1
  const len = Math.hypot(dx, dy) || 1
  const nx = -dy / len
  const ny = dx / len
  const p1x = x1 + nx * r1
  const p1y = y1 + ny * r1
  const p2x = x2 + nx * r2
  const p2y = y2 + ny * r2
  const p3x = x2 - nx * r2
  const p3y = y2 - ny * r2
  const p4x = x1 - nx * r1
  const p4y = y1 - ny * r1

  const midX = (x1 + x2) * 0.5
  const midY = (y1 + y2) * 0.5
  const bulge = Math.max(r1, r2) * 1.18

  const d = `M ${p1x} ${p1y} Q ${midX + nx * bulge} ${midY + ny * bulge} ${p2x} ${p2y} A ${r2} ${r2} 0 0 1 ${p3x} ${p3y} Q ${midX - nx * bulge} ${midY - ny * bulge} ${p4x} ${p4y} A ${r1} ${r1} 0 0 1 ${p1x} ${p1y} Z`
  return <path d={d} fill={fill} stroke={stroke} strokeWidth="1.2" />
}

/**
 * Sculpted Human 2D Biomechanical Form Simulator + Form Correction Mode.
 * Uses anatomically contoured muscular silhouettes (never stickmen!) and lets users
 * compare Correct Form vs. Common Mistake in real time.
 */
export function ExerciseFormSim({
  pattern,
  exerciseName,
  tempo,
  cue,
  lightMode,
}: ExerciseFormSimProps) {
  const [playing, setPlaying] = useState(true)
  const [slowMo, setSlowMo] = useState(false)
  const [showMistake, setShowMistake] = useState(false)
  const [phase, setPhase] = useState(0)

  useEffect(() => {
    if (!playing) return
    let rafId = 0
    let last = performance.now()
    const tick = (now: number) => {
      const dt = Math.min((now - last) / 1000, 0.05)
      last = now
      const speed = slowMo ? 0.19 : 0.36
      setPhase((p) => (p + dt * speed) % 1)
      rafId = requestAnimationFrame(tick)
    }
    rafId = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(rafId)
  }, [playing, slowMo])

  let repT = 0
  let phaseLabel = 'ECCENTRIC · LOWER'
  const pullFirst =
    pattern === 'curl' ||
    pattern === 'row' ||
    pattern === 'pulldown' ||
    pattern === 'pushdown' ||
    pattern === 'lateral-raise' ||
    pattern === 'leg-raise'

  if (phase < 0.45) {
    const k = phase / 0.45
    repT = 0.5 - 0.5 * Math.cos(k * Math.PI)
    phaseLabel = pullFirst ? 'CONCENTRIC · CONTRACT' : 'ECCENTRIC · LOWER'
  } else if (phase < 0.58) {
    repT = 1
    phaseLabel = 'ISOMETRIC · PEAK PAUSE'
  } else {
    const k = (phase - 0.58) / 0.42
    repT = 0.5 + 0.5 * Math.cos(k * Math.PI)
    phaseLabel = pullFirst ? 'ECCENTRIC · CONTROL' : 'CONCENTRIC · DRIVE UP'
  }

  const bodyFill = lightMode ? '#334155' : '#2C3240'
  const activeMuscleFill = showMistake ? '#FF5C35' : '#C8FF2E'
  const bodyStroke = lightMode ? '#0F172A' : '#64748B'
  const equipmentColor = lightMode ? '#94A3B8' : '#333A4A'
  const barColor = showMistake ? '#FF5C35' : '#E2E8F0'
  const guideColor = showMistake ? '#FF5C35' : '#C8FF2E'
  const correction = FORM_CORRECTIONS[pattern]

  const renderHuman = () => {
    switch (pattern) {
      case 'bench-press': {
        const barY = lerp(58, showMistake ? 104 : 112, repT)
        const barX = lerp(136, showMistake ? 124 : 154, repT)
        const elbowX = lerp(138, showMistake ? 116 : 152, repT)
        const elbowY = lerp(92, showMistake ? 124 : 146, repT)
        return (
          <>
            {/* Gym Bench */}
            <rect x="68" y="138" width="166" height="12" rx="5" fill={equipmentColor} />
            <rect x="86" y="150" width="10" height="36" rx="3" fill={equipmentColor} />
            <rect x="208" y="150" width="10" height="36" rx="3" fill={equipmentColor} />
            {/* Ideal vs Mistake Bar Path */}
            <path
              d={showMistake ? 'M136 58 L124 104' : 'M136 58 Q148 86 154 112'}
              stroke={guideColor}
              strokeWidth="2"
              strokeDasharray="4 4"
              fill="none"
              opacity="0.85"
            />
            {/* Sculpted Athlete on Bench */}
            <ellipse cx="94" cy="123" rx="11" ry="12" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            {/* Sculpted Chest & Torso */}
            <MuscleSegment x1={112} y1={126} x2={156} y2={128} r1={13} r2={11} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={154} y1={128} x2={196} y2={130} r1={10} r2={11} fill={bodyFill} stroke={bodyStroke} />
            {/* Sculpted Thigh & Calf */}
            <MuscleSegment x1={196} y1={130} x2={234} y2={144} r1={11} r2={8} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={234} y1={144} x2={240} y2={182} r1={7.5} r2={5.5} fill={bodyFill} stroke={bodyStroke} />
            {/* Sculpted Pressing Arm */}
            <MuscleSegment x1={128} y1={124} x2={elbowX} y2={elbowY} r1={8} r2={6.5} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={elbowX} y1={elbowY} x2={barX} y2={barY} r1={6} r2={4.5} fill={bodyFill} stroke={bodyStroke} />
            {/* Olympic Barbell Plate */}
            <circle cx={barX} cy={barY} r="15" fill="none" stroke={barColor} strokeWidth="4.5" />
            <circle cx={barX} cy={barY} r="3.5" fill={guideColor} />
          </>
        )
      }

      case 'squat': {
        const hipX = lerp(155, showMistake ? 102 : 122, repT)
        const hipY = lerp(108, showMistake ? 138 : 144, repT)
        const shoulderX = lerp(160, showMistake ? 174 : 154, repT)
        const shoulderY = lerp(60, showMistake ? 116 : 98, repT)
        const kneeX = lerp(164, showMistake ? 198 : 186, repT)
        const kneeY = lerp(146, 146, repT)
        return (
          <>
            <line x1="158" y1="36" x2="158" y2="184" stroke={guideColor} strokeWidth="1.8" strokeDasharray="4 4" opacity="0.75" />
            <line x1="80" y1="186" x2="240" y2="186" stroke={equipmentColor} strokeWidth="4" strokeLinecap="round" />
            {/* Sculpted Head */}
            <ellipse cx={shoulderX + 8} cy={shoulderY - 17} rx="10" ry="11.5" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            {/* Sculpted Torso */}
            <MuscleSegment x1={hipX} y1={hipY} x2={shoulderX} y2={shoulderY} r1={11} r2={13} fill={bodyFill} stroke={bodyStroke} />
            {/* Sculpted Quad / Glute (Primary Highlighted) */}
            <MuscleSegment x1={hipX} y1={hipY} x2={kneeX} y2={kneeY} r1={12.5} r2={9} fill={activeMuscleFill} stroke={bodyStroke} />
            {/* Sculpted Calf + Shoe */}
            <MuscleSegment x1={kneeX} y1={kneeY} x2={156} y2={182} r1={8} r2={5.5} fill={bodyFill} stroke={bodyStroke} />
            <rect x="148" y="180" width="22" height="6" rx="3" fill={bodyStroke} />
            {/* Barbell */}
            <circle cx={shoulderX - 4} cy={shoulderY + 2} r="14" fill="none" stroke={barColor} strokeWidth="4.5" />
            <circle cx={shoulderX - 4} cy={shoulderY + 2} r="3.5" fill={guideColor} />
          </>
        )
      }

      case 'hinge': {
        const hipX = lerp(154, showMistake ? 132 : 112, repT)
        const hipY = lerp(106, 114, repT)
        const shoulderX = lerp(158, showMistake ? 192 : 176, repT)
        const shoulderY = lerp(60, showMistake ? 116 : 100, repT)
        const barX = showMistake ? lerp(172, 206, repT) : 172
        const barY = lerp(124, 156, repT)
        return (
          <>
            <line x1="172" y1="84" x2="172" y2="184" stroke={guideColor} strokeWidth="1.8" strokeDasharray="4 4" opacity="0.75" />
            <line x1="80" y1="186" x2="240" y2="186" stroke={equipmentColor} strokeWidth="4" strokeLinecap="round" />
            <ellipse cx={shoulderX + 12} cy={shoulderY - 12} rx="10" ry="11" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={hipX} y1={hipY} x2={shoulderX} y2={shoulderY} r1={11} r2={13} fill={showMistake ? '#FF5C35' : bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={hipX} y1={hipY} x2={158} y2={148} r1={12.5} r2={9} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={158} y1={148} x2={154} y2={182} r1={8} r2={5.5} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={shoulderX} y1={shoulderY} x2={barX} y2={barY} r1={7} r2={5} fill={bodyFill} stroke={bodyStroke} />
            <circle cx={barX} cy={barY} r="13.5" fill="none" stroke={barColor} strokeWidth="4" />
          </>
        )
      }

      case 'row': {
        const torsoLift = showMistake ? repT * 26 : 0
        const shoulderY = 92 - torsoLift
        const barY = lerp(152, 114, repT)
        const elbowX = lerp(176, 144, repT)
        const elbowY = lerp(122, 90 - torsoLift * 0.6, repT)
        return (
          <>
            <line x1="178" y1="104" x2="178" y2="162" stroke={guideColor} strokeWidth="1.8" strokeDasharray="4 4" opacity="0.75" />
            <line x1="80" y1="186" x2="240" y2="186" stroke={equipmentColor} strokeWidth="4" strokeLinecap="round" />
            <ellipse cx="192" cy={shoulderY - 10} rx="10" ry="11" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={120} y1={118} x2={178} y2={shoulderY} r1={11} r2={13.5} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={120} y1={118} x2={148} y2={150} r1={12} r2={9} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={148} y1={150} x2={144} y2={182} r1={8} r2={5.5} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={174} y1={shoulderY + 2} x2={elbowX} y2={elbowY} r1={7.5} r2={6} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={elbowX} y1={elbowY} x2={178} y2={barY} r1={5.5} r2={4.5} fill={bodyFill} stroke={bodyStroke} />
            <circle cx="178" cy={barY} r="13" fill="none" stroke={barColor} strokeWidth="4" />
          </>
        )
      }

      case 'overhead-press': {
        const barY = lerp(70, 26, repT)
        const barX = showMistake ? lerp(164, 186, repT) : 162
        const elbowY = lerp(96, 52, repT)
        return (
          <>
            <line x1="162" y1="20" x2="162" y2="85" stroke={guideColor} strokeWidth="1.8" strokeDasharray="4 4" opacity="0.75" />
            <line x1="80" y1="186" x2="240" y2="186" stroke={equipmentColor} strokeWidth="4" strokeLinecap="round" />
            <ellipse cx="156" cy="46" rx="10" ry="11" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={154} y1={118} x2={showMistake ? 144 : 156} y2={62} r1={11} r2={13} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={154} y1={118} x2={156} y2={182} r1={11} r2={6.5} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={156} y1={66} x2={168} y2={elbowY} r1={8} r2={6} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={168} y1={elbowY} x2={barX} y2={barY} r1={5.5} r2={4.5} fill={bodyFill} stroke={bodyStroke} />
            <circle cx={barX} cy={barY} r="12" fill="none" stroke={barColor} strokeWidth="4" />
          </>
        )
      }

      case 'pulldown': {
        const barY = lerp(28, 84, repT)
        const leanBack = showMistake ? repT * 24 : 4
        const elbowX = lerp(176, 150 - leanBack * 0.4, repT)
        const elbowY = lerp(52, 108, repT)
        return (
          <>
            <line x1="166" y1="8" x2="166" y2={barY} stroke="#38BDF8" strokeWidth="2" />
            <rect x="112" y="138" width="84" height="11" rx="4" fill={equipmentColor} />
            <ellipse cx={150 - leanBack} cy="56" rx="10" ry="11" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={140} y1={134} x2={146 - leanBack} y2={70} r1={11} r2={13.5} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={140} y1={134} x2={184} y2={138} r1={11} r2={8} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={184} y1={138} x2={186} y2={182} r1={7.5} r2={5.5} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={148 - leanBack} y1={74} x2={elbowX} y2={elbowY} r1={7.5} r2={6} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={elbowX} y1={elbowY} x2={166} y2={barY} r1={5.5} r2={4.5} fill={bodyFill} stroke={bodyStroke} />
            <line x1="144" y1={barY} x2="188" y2={barY} stroke={barColor} strokeWidth="4.5" strokeLinecap="round" />
          </>
        )
      }

      case 'curl': {
        const elbowSwing = showMistake ? repT * 20 : 0
        const handX = lerp(176, 180 + elbowSwing * 0.5, repT)
        const handY = lerp(124, 74, repT)
        return (
          <>
            <path d="M176 124 A28 28 0 0 0 180 74" stroke={guideColor} strokeWidth="1.8" strokeDasharray="4 4" fill="none" opacity="0.75" />
            <line x1="80" y1="186" x2="240" y2="186" stroke={equipmentColor} strokeWidth="4" strokeLinecap="round" />
            <ellipse cx="150" cy="46" rx="10" ry="11" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={148} y1={118} x2={148} y2={62} r1={11} r2={13} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={148} y1={118} x2={150} y2={182} r1={11} r2={6.5} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={152} y1={68} x2={158 + elbowSwing} y2={104} r1={8} r2={6.5} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={158 + elbowSwing} y1={104} x2={handX} y2={handY} r1={6} r2={4.5} fill={bodyFill} stroke={bodyStroke} />
            <circle cx={handX} cy={handY} r="8.5" fill={barColor} />
          </>
        )
      }

      case 'pushdown': {
        const handY = lerp(84, 134, repT)
        const elbowFlare = showMistake ? repT * 14 : 0
        return (
          <>
            <line x1="184" y1="8" x2="184" y2={handY} stroke="#38BDF8" strokeWidth="2" />
            <line x1="80" y1="186" x2="240" y2="186" stroke={equipmentColor} strokeWidth="4" strokeLinecap="round" />
            <ellipse cx="144" cy="46" rx="10" ry="11" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={142} y1={118} x2={142} y2={62} r1={11} r2={13} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={142} y1={118} x2={144} y2={182} r1={11} r2={6.5} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={146} y1={68} x2={154 + elbowFlare} y2={104} r1={8} r2={6.5} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={154 + elbowFlare} y1={104} x2={184} y2={handY} r1={6} r2={4.5} fill={bodyFill} stroke={bodyStroke} />
            <circle cx="184" cy={handY} r="7.5" fill={barColor} />
          </>
        )
      }

      case 'lateral-raise': {
        const armAngle = lerp(0.18, showMistake ? 1.85 : 1.48, repT)
        const shrug = showMistake ? repT * 8 : 0
        const lx = 136 - Math.sin(armAngle) * 48
        const ly = 72 - shrug + Math.cos(armAngle) * 48
        const rx = 184 + Math.sin(armAngle) * 48
        const ry = 72 - shrug + Math.cos(armAngle) * 48
        return (
          <>
            <line x1="80" y1="186" x2="240" y2="186" stroke={equipmentColor} strokeWidth="4" strokeLinecap="round" />
            <ellipse cx="160" cy="46" rx="10" ry="11" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={160} y1={120} x2={160} y2={62} r1={12} r2={16} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={152} y1={122} x2={148} y2={182} r1={9} r2={6} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={168} y1={122} x2={172} y2={182} r1={9} r2={6} fill={bodyFill} stroke={bodyStroke} />
            <MuscleSegment x1={144} y1={68 - shrug} x2={lx} y2={ly} r1={7.5} r2={5} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={176} y1={68 - shrug} x2={rx} y2={ry} r1={7.5} r2={5} fill={activeMuscleFill} stroke={bodyStroke} />
            <circle cx={lx} cy={ly} r="6.5" fill={barColor} />
            <circle cx={rx} cy={ry} r="6.5" fill={barColor} />
          </>
        )
      }

      case 'leg-raise':
      case 'cardio':
      default: {
        const footX = lerp(162, 214, repT)
        const footY = lerp(168, showMistake ? 132 : 104, repT)
        return (
          <>
            <line x1="120" y1="20" x2="200" y2="20" stroke={equipmentColor} strokeWidth="5" strokeLinecap="round" />
            <MuscleSegment x1={156} y1={22} x2={156} y2={62} r1={5.5} r2={7} fill={bodyFill} stroke={bodyStroke} />
            <ellipse cx="156" cy="52" rx="9" ry="10" fill={bodyFill} stroke={bodyStroke} strokeWidth="1.2" />
            <MuscleSegment x1={156} y1={64} x2={156} y2={112} r1={12} r2={10} fill={activeMuscleFill} stroke={bodyStroke} />
            <MuscleSegment x1={156} y1={112} x2={footX} y2={footY} r1={10} r2={6} fill={bodyFill} stroke={bodyStroke} />
          </>
        )
      }
    }
  }

  return (
    <div className="space-y-3">
      {/* Mode Switch (Correct Form vs Common Mistake) + Playback Controls */}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-1 rounded-xl p-1 border border-current/12">
          <button
            type="button"
            onClick={() => setShowMistake(false)}
            className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-[11px] font-bold transition ${
              !showMistake
                ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                : 'opacity-65 hover:opacity-100'
            }`}
          >
            <CheckCircle2 className="h-3.5 w-3.5" />
            Correct Form
          </button>
          <button
            type="button"
            onClick={() => setShowMistake(true)}
            className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-[11px] font-bold transition ${
              showMistake
                ? 'bg-[#FF5C35] text-white'
                : 'opacity-65 hover:opacity-100'
            }`}
          >
            <AlertTriangle className="h-3.5 w-3.5" />
            Mistake &amp; Fix
          </button>
        </div>

        <div className="flex items-center gap-1.5">
          <span className="font-mono-num text-[10px] opacity-55 mr-1">Tempo {tempo}</span>
          <button
            type="button"
            onClick={() => setSlowMo((s) => !s)}
            className={`px-2 py-1 rounded-lg font-mono-num text-[11px] font-bold border transition ${
              slowMo
                ? 'border-[#38BDF8] bg-[#38BDF8]/15 text-[#38BDF8]'
                : 'border-current/15 opacity-70 hover:opacity-100'
            }`}
          >
            {slowMo ? '0.5×' : '1.0×'}
          </button>
          <button
            type="button"
            onClick={() => setPlaying((p) => !p)}
            className="h-7 w-7 rounded-lg border border-current/15 flex items-center justify-center hover:border-[#C8FF2E] transition"
            aria-label={playing ? 'Pause form simulation' : 'Play form simulation'}
          >
            {playing ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
          </button>
        </div>
      </div>

      {/* Sculpted Human Biomechanical Stage */}
      <div
        className={`rounded-2xl border p-3 relative overflow-hidden ${
          lightMode
            ? 'bg-slate-50 border-slate-200 telemetry-grid-light'
            : 'bg-[#0B0C0E] border-[#23262F] telemetry-grid'
        }`}
      >
        <div className="flex items-center justify-between px-1 mb-1">
          <span
            className={`font-mono-num text-[10px] font-bold uppercase tracking-wider ${
              showMistake ? 'text-[#FF5C35]' : 'text-[#C8FF2E]'
            }`}
          >
            {showMistake ? 'COMMON MISTAKE SIMULATION' : phaseLabel}
          </span>
        </div>

        <svg
          viewBox="0 0 320 200"
          className="w-full h-44"
          role="img"
          aria-label={`Sculpted human form simulation for ${exerciseName}`}
        >
          {renderHuman()}
        </svg>

        <div className="mt-2 pt-2.5 border-t border-current/10 text-xs leading-relaxed">
          {showMistake ? (
            <div className="space-y-1">
              <div className="text-[#FF5C35] font-semibold">
                Avoid: {correction.mistake}
              </div>
              <div className="text-[#C8FF2E] font-medium">
                Fix: {correction.fix}
              </div>
            </div>
          ) : (
            <span className="opacity-80">{cue}</span>
          )}
        </div>
      </div>
    </div>
  )
}
