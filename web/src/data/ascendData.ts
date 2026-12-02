export type MuscleGroup = 'Chest' | 'Back' | 'Legs' | 'Shoulders' | 'Arms' | 'Core'
export type TrackingType = 'Weight × Reps' | 'Timed' | 'Cardio'
export type ReadinessState = 'Ready' | 'Recovering' | 'Needs Rest'
export type SplitTag = 'PPL' | 'Upper / Lower' | 'Full Body'

export type AnatomyMuscleId =
  | 'pecs'
  | 'front-delts'
  | 'biceps'
  | 'abs'
  | 'obliques'
  | 'quads'
  | 'traps'
  | 'lats'
  | 'rear-delts'
  | 'triceps'
  | 'lower-back'
  | 'glutes'
  | 'hamstrings'
  | 'calves'

export type FormSimPattern =
  | 'bench-press'
  | 'overhead-press'
  | 'lateral-raise'
  | 'row'
  | 'pulldown'
  | 'squat'
  | 'hinge'
  | 'curl'
  | 'pushdown'
  | 'leg-raise'
  | 'cardio'

export interface AnatomyMuscleMeta {
  id: AnatomyMuscleId
  commonName: string
  anatomicalName: string
  group: MuscleGroup
  side: 'front' | 'back'
}

export const ANATOMY_MUSCLES: Record<AnatomyMuscleId, AnatomyMuscleMeta> = {
  pecs: { id: 'pecs', commonName: 'Chest', anatomicalName: 'Pectoralis Major', group: 'Chest', side: 'front' },
  'front-delts': { id: 'front-delts', commonName: 'Front & Side Delts', anatomicalName: 'Deltoideus (Anterior / Lateral)', group: 'Shoulders', side: 'front' },
  biceps: { id: 'biceps', commonName: 'Biceps', anatomicalName: 'Biceps Brachii', group: 'Arms', side: 'front' },
  abs: { id: 'abs', commonName: 'Abs', anatomicalName: 'Rectus Abdominis', group: 'Core', side: 'front' },
  obliques: { id: 'obliques', commonName: 'Obliques', anatomicalName: 'Obliquus Externus', group: 'Core', side: 'front' },
  quads: { id: 'quads', commonName: 'Quads', anatomicalName: 'Quadriceps Femoris', group: 'Legs', side: 'front' },
  traps: { id: 'traps', commonName: 'Traps & Rhomboids', anatomicalName: 'Trapezius / Rhomboideus', group: 'Back', side: 'back' },
  'rear-delts': { id: 'rear-delts', commonName: 'Rear Delts', anatomicalName: 'Deltoideus (Posterior)', group: 'Shoulders', side: 'back' },
  lats: { id: 'lats', commonName: 'Lats', anatomicalName: 'Latissimus Dorsi', group: 'Back', side: 'back' },
  triceps: { id: 'triceps', commonName: 'Triceps', anatomicalName: 'Triceps Brachii', group: 'Arms', side: 'back' },
  'lower-back': { id: 'lower-back', commonName: 'Lower Back', anatomicalName: 'Erector Spinae', group: 'Back', side: 'back' },
  glutes: { id: 'glutes', commonName: 'Glutes', anatomicalName: 'Gluteus Maximus', group: 'Legs', side: 'back' },
  hamstrings: { id: 'hamstrings', commonName: 'Hamstrings', anatomicalName: 'Biceps Femoris / Semitendinosus', group: 'Legs', side: 'back' },
  calves: { id: 'calves', commonName: 'Calves', anatomicalName: 'Gastrocnemius & Soleus', group: 'Legs', side: 'back' },
}

export interface ExerciseItem {
  id: string
  name: string
  muscle: MuscleGroup
  equipment: string
  tracking: TrackingType
  pr1rm: number // kg
  cue: string
  primaryMuscles: AnatomyMuscleId[]
  secondaryMuscles: AnatomyMuscleId[]
  simPattern: FormSimPattern
  tempo: string
}

export interface SetEntry {
  id: string
  weight: number
  reps: number
  rpe: number
  completed: boolean
  isWarmup?: boolean
}

export interface RoutineExercise {
  exerciseId: string
  name: string
  muscle: MuscleGroup
  cue: string
  previousPr1rm: number
  sets: SetEntry[]
}

export interface RoutineTemplate {
  id: string
  name: string
  split: SplitTag
  focus: string
  durationMin: number
  targetMuscles: MuscleGroup[]
  exercises: RoutineExercise[]
}

export interface MuscleReadiness {
  muscle: MuscleGroup
  status: ReadinessState
  recoveryPct: number
  lastTrained: string
  weeklySets: number
  targetSets: number
}

export interface WeeklyVolumePoint {
  week: string
  volumeKg: number
  sessions: number
  prs: number
}

export interface HeatmapCell {
  dateLabel: string
  volumeKg: number
  level: 0 | 1 | 2 | 3 | 4
}

export const EXERCISES: ExerciseItem[] = [
  {
    id: 'bench-press',
    name: 'Barbell Bench Press',
    muscle: 'Chest',
    equipment: 'Barbell',
    tracking: 'Weight × Reps',
    pr1rm: 108,
    cue: 'Retract scapulae, drive feet into floor, touch lower sternum cleanly.',
    primaryMuscles: ['pecs'],
    secondaryMuscles: ['front-delts', 'triceps'],
    simPattern: 'bench-press',
    tempo: '2-1-1-0',
  },
  {
    id: 'incline-db-press',
    name: 'Incline Dumbbell Press',
    muscle: 'Chest',
    equipment: 'Dumbbell',
    tracking: 'Weight × Reps',
    pr1rm: 42,
    cue: '30° bench angle; lower dumbbells to full stretch with 45° elbow tuck.',
    primaryMuscles: ['pecs', 'front-delts'],
    secondaryMuscles: ['triceps'],
    simPattern: 'bench-press',
    tempo: '3-1-1-0',
  },
  {
    id: 'ohp',
    name: 'Overhead Barbell Press',
    muscle: 'Shoulders',
    equipment: 'Barbell',
    tracking: 'Weight × Reps',
    pr1rm: 68,
    cue: 'Brace glutes & ribs down; push head through the window at lockout.',
    primaryMuscles: ['front-delts'],
    secondaryMuscles: ['triceps', 'traps', 'abs'],
    simPattern: 'overhead-press',
    tempo: '2-0-1-1',
  },
  {
    id: 'lateral-raise',
    name: 'Cable Lateral Raise',
    muscle: 'Shoulders',
    equipment: 'Cable',
    tracking: 'Weight × Reps',
    pr1rm: 16,
    cue: 'Lead with the elbow in the scapular plane; pause 1s at shoulder height.',
    primaryMuscles: ['front-delts'],
    secondaryMuscles: ['traps'],
    simPattern: 'lateral-raise',
    tempo: '2-1-1-1',
  },
  {
    id: 'tricep-pushdown',
    name: 'Rope Tricep Pushdown',
    muscle: 'Arms',
    equipment: 'Cable',
    tracking: 'Weight × Reps',
    pr1rm: 36,
    cue: 'Pin elbows to ribs and flare the rope apart at full extension.',
    primaryMuscles: ['triceps'],
    secondaryMuscles: ['abs'],
    simPattern: 'pushdown',
    tempo: '2-1-1-1',
  },
  {
    id: 'barbell-row',
    name: 'Barbell Bent-Over Row',
    muscle: 'Back',
    equipment: 'Barbell',
    tracking: 'Weight × Reps',
    pr1rm: 102,
    cue: 'Hinge to 45°, pull bar toward lower ribs, control the eccentric.',
    primaryMuscles: ['lats', 'traps'],
    secondaryMuscles: ['rear-delts', 'biceps', 'lower-back'],
    simPattern: 'row',
    tempo: '2-1-1-0',
  },
  {
    id: 'lat-pulldown',
    name: 'Wide-Grip Lat Pulldown',
    muscle: 'Back',
    equipment: 'Cable',
    tracking: 'Weight × Reps',
    pr1rm: 84,
    cue: 'Depress shoulders first, drive elbows down toward pockets.',
    primaryMuscles: ['lats'],
    secondaryMuscles: ['biceps', 'traps', 'rear-delts'],
    simPattern: 'pulldown',
    tempo: '2-1-1-1',
  },
  {
    id: 'seated-row',
    name: 'Seated Cable Row',
    muscle: 'Back',
    equipment: 'Cable',
    tracking: 'Weight × Reps',
    pr1rm: 80,
    cue: 'Keep torso tall; pause briefly with shoulder blades squeezed together.',
    primaryMuscles: ['lats', 'traps'],
    secondaryMuscles: ['rear-delts', 'biceps'],
    simPattern: 'row',
    tempo: '2-1-1-1',
  },
  {
    id: 'ez-curl',
    name: 'EZ-Bar Preacher Curl',
    muscle: 'Arms',
    equipment: 'EZ-Bar',
    tracking: 'Weight × Reps',
    pr1rm: 44,
    cue: 'Full stretch at bottom without hyperextending; smooth 2s eccentric.',
    primaryMuscles: ['biceps'],
    secondaryMuscles: ['front-delts'],
    simPattern: 'curl',
    tempo: '3-1-1-0',
  },
  {
    id: 'back-squat',
    name: 'Barbell Back Squat',
    muscle: 'Legs',
    equipment: 'Barbell',
    tracking: 'Weight × Reps',
    pr1rm: 145,
    cue: 'Big 360° brace before descent, track knees over toes, drive mid-foot.',
    primaryMuscles: ['quads', 'glutes'],
    secondaryMuscles: ['hamstrings', 'lower-back', 'abs'],
    simPattern: 'squat',
    tempo: '3-1-1-0',
  },
  {
    id: 'rdl',
    name: 'Romanian Deadlift',
    muscle: 'Legs',
    equipment: 'Barbell',
    tracking: 'Weight × Reps',
    pr1rm: 132,
    cue: 'Push hips straight back with soft knees; bar stays glued to thighs.',
    primaryMuscles: ['hamstrings', 'glutes'],
    secondaryMuscles: ['lower-back', 'lats'],
    simPattern: 'hinge',
    tempo: '3-1-1-0',
  },
  {
    id: 'bulgarian-split',
    name: 'Bulgarian Split Squat',
    muscle: 'Legs',
    equipment: 'Dumbbell',
    tracking: 'Weight × Reps',
    pr1rm: 34,
    cue: 'Slight forward torso lean for glutes; drive straight up through front heel.',
    primaryMuscles: ['quads', 'glutes'],
    secondaryMuscles: ['hamstrings', 'calves'],
    simPattern: 'squat',
    tempo: '2-1-1-0',
  },
  {
    id: 'hanging-leg-raise',
    name: 'Hanging Leg Raise',
    muscle: 'Core',
    equipment: 'Bodyweight',
    tracking: 'Timed',
    pr1rm: 0,
    cue: 'Curl pelvis upward toward ribs instead of swinging legs with momentum.',
    primaryMuscles: ['abs', 'obliques'],
    secondaryMuscles: ['quads'],
    simPattern: 'leg-raise',
    tempo: '2-1-2-0',
  },
  {
    id: 'zone2-run',
    name: 'Incline Treadmill Walk',
    muscle: 'Legs',
    equipment: 'Cardio',
    tracking: 'Cardio',
    pr1rm: 0,
    cue: 'Keep heart rate in Zone 2 (130–145 BPM) without holding handrails.',
    primaryMuscles: ['calves', 'glutes'],
    secondaryMuscles: ['quads', 'hamstrings'],
    simPattern: 'cardio',
    tempo: 'Steady',
  },
]

export const ROUTINES: RoutineTemplate[] = [
  {
    id: 'push-day',
    name: 'Push Day · Strength & Hypertrophy',
    split: 'PPL',
    focus: 'Chest, front/side delts, and triceps compound + isolation work.',
    durationMin: 55,
    targetMuscles: ['Chest', 'Shoulders', 'Arms'],
    exercises: [
      {
        exerciseId: 'bench-press',
        name: 'Barbell Bench Press',
        muscle: 'Chest',
        cue: 'Retract scapulae, drive feet into floor, touch lower sternum cleanly.',
        previousPr1rm: 108,
        sets: [
          { id: 'bp-1', weight: 60, reps: 8, rpe: 6, completed: false, isWarmup: true },
          { id: 'bp-2', weight: 85, reps: 6, rpe: 8, completed: false },
          { id: 'bp-3', weight: 87.5, reps: 6, rpe: 8.5, completed: false },
          { id: 'bp-4', weight: 90, reps: 5, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'incline-db-press',
        name: 'Incline Dumbbell Press',
        muscle: 'Chest',
        cue: '30° bench angle; full stretch with 45° elbow tuck.',
        previousPr1rm: 42,
        sets: [
          { id: 'idb-1', weight: 32, reps: 10, rpe: 8, completed: false },
          { id: 'idb-2', weight: 32, reps: 9, rpe: 8.5, completed: false },
          { id: 'idb-3', weight: 34, reps: 8, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'ohp',
        name: 'Overhead Barbell Press',
        muscle: 'Shoulders',
        cue: 'Brace glutes & ribs down; push head through at lockout.',
        previousPr1rm: 68,
        sets: [
          { id: 'ohp-1', weight: 50, reps: 8, rpe: 8, completed: false },
          { id: 'ohp-2', weight: 52.5, reps: 7, rpe: 8.5, completed: false },
          { id: 'ohp-3', weight: 52.5, reps: 6, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'tricep-pushdown',
        name: 'Rope Tricep Pushdown',
        muscle: 'Arms',
        cue: 'Pin elbows to ribs and flare the rope apart at full extension.',
        previousPr1rm: 36,
        sets: [
          { id: 'tp-1', weight: 25, reps: 12, rpe: 8, completed: false },
          { id: 'tp-2', weight: 27.5, reps: 11, rpe: 8.5, completed: false },
          { id: 'tp-3', weight: 27.5, reps: 10, rpe: 9, completed: false },
        ],
      },
    ],
  },
  {
    id: 'pull-day',
    name: 'Pull Day · Back & Biceps',
    split: 'PPL',
    focus: 'Vertical and horizontal pulls paired with rear delts and biceps.',
    durationMin: 50,
    targetMuscles: ['Back', 'Arms'],
    exercises: [
      {
        exerciseId: 'barbell-row',
        name: 'Barbell Bent-Over Row',
        muscle: 'Back',
        cue: 'Hinge to 45°, pull bar toward lower ribs, control the eccentric.',
        previousPr1rm: 102,
        sets: [
          { id: 'br-1', weight: 75, reps: 8, rpe: 8, completed: false },
          { id: 'br-2', weight: 80, reps: 8, rpe: 8.5, completed: false },
          { id: 'br-3', weight: 82.5, reps: 7, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'lat-pulldown',
        name: 'Wide-Grip Lat Pulldown',
        muscle: 'Back',
        cue: 'Depress shoulders first, drive elbows down toward pockets.',
        previousPr1rm: 84,
        sets: [
          { id: 'lp-1', weight: 65, reps: 10, rpe: 8, completed: false },
          { id: 'lp-2', weight: 67.5, reps: 9, rpe: 8.5, completed: false },
          { id: 'lp-3', weight: 67.5, reps: 8, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'ez-curl',
        name: 'EZ-Bar Preacher Curl',
        muscle: 'Arms',
        cue: 'Full stretch at bottom; smooth 2s eccentric.',
        previousPr1rm: 44,
        sets: [
          { id: 'ez-1', weight: 30, reps: 10, rpe: 8, completed: false },
          { id: 'ez-2', weight: 32.5, reps: 9, rpe: 9, completed: false },
          { id: 'ez-3', weight: 32.5, reps: 8, rpe: 9.5, completed: false },
        ],
      },
    ],
  },
  {
    id: 'leg-day',
    name: 'Leg Day · Squat & Hinge',
    split: 'PPL',
    focus: 'Heavy quad & posterior-chain compounds with unilateral stability.',
    durationMin: 60,
    targetMuscles: ['Legs', 'Core'],
    exercises: [
      {
        exerciseId: 'back-squat',
        name: 'Barbell Back Squat',
        muscle: 'Legs',
        cue: 'Big 360° brace before descent, track knees over toes.',
        previousPr1rm: 145,
        sets: [
          { id: 'sq-1', weight: 70, reps: 6, rpe: 6, completed: false, isWarmup: true },
          { id: 'sq-2', weight: 110, reps: 5, rpe: 8, completed: false },
          { id: 'sq-3', weight: 115, reps: 5, rpe: 8.5, completed: false },
          { id: 'sq-4', weight: 120, reps: 5, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'rdl',
        name: 'Romanian Deadlift',
        muscle: 'Legs',
        cue: 'Push hips straight back; keep bar glued to thighs.',
        previousPr1rm: 132,
        sets: [
          { id: 'rdl-1', weight: 95, reps: 8, rpe: 8, completed: false },
          { id: 'rdl-2', weight: 100, reps: 8, rpe: 8.5, completed: false },
          { id: 'rdl-3', weight: 102.5, reps: 8, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'bulgarian-split',
        name: 'Bulgarian Split Squat',
        muscle: 'Legs',
        cue: 'Drive straight up through front heel.',
        previousPr1rm: 34,
        sets: [
          { id: 'bss-1', weight: 22, reps: 10, rpe: 8, completed: false },
          { id: 'bss-2', weight: 24, reps: 10, rpe: 9, completed: false },
        ],
      },
    ],
  },
  {
    id: 'upper-power',
    name: 'Upper Power · Compound Focus',
    split: 'Upper / Lower',
    focus: 'Heavy horizontal push/pull supersets for progressive overload.',
    durationMin: 48,
    targetMuscles: ['Chest', 'Back', 'Shoulders'],
    exercises: [
      {
        exerciseId: 'bench-press',
        name: 'Barbell Bench Press',
        muscle: 'Chest',
        cue: 'Explosive drive off chest; pause 1s on final rep.',
        previousPr1rm: 108,
        sets: [
          { id: 'up-1', weight: 87.5, reps: 5, rpe: 8, completed: false },
          { id: 'up-2', weight: 90, reps: 5, rpe: 8.5, completed: false },
          { id: 'up-3', weight: 92.5, reps: 4, rpe: 9, completed: false },
        ],
      },
      {
        exerciseId: 'barbell-row',
        name: 'Barbell Bent-Over Row',
        muscle: 'Back',
        cue: 'Tight lats, zero lower-back rounding.',
        previousPr1rm: 102,
        sets: [
          { id: 'upr-1', weight: 80, reps: 6, rpe: 8, completed: false },
          { id: 'upr-2', weight: 85, reps: 6, rpe: 8.5, completed: false },
          { id: 'upr-3', weight: 85, reps: 6, rpe: 9, completed: false },
        ],
      },
    ],
  },
]

export const INITIAL_READINESS: MuscleReadiness[] = [
  { muscle: 'Chest', status: 'Ready', recoveryPct: 96, lastTrained: '3d ago', weeklySets: 12, targetSets: 14 },
  { muscle: 'Back', status: 'Ready', recoveryPct: 91, lastTrained: '2d ago', weeklySets: 13, targetSets: 15 },
  { muscle: 'Shoulders', status: 'Ready', recoveryPct: 88, lastTrained: '3d ago', weeklySets: 9, targetSets: 12 },
  { muscle: 'Legs', status: 'Recovering', recoveryPct: 68, lastTrained: 'Yesterday', weeklySets: 14, targetSets: 16 },
  { muscle: 'Arms', status: 'Ready', recoveryPct: 94, lastTrained: '2d ago', weeklySets: 10, targetSets: 12 },
  { muscle: 'Core', status: 'Needs Rest', recoveryPct: 44, lastTrained: '18h ago', weeklySets: 8, targetSets: 8 },
]

export const WEEKLY_VOLUME: WeeklyVolumePoint[] = [
  { week: 'W1', volumeKg: 11200, sessions: 3, prs: 1 },
  { week: 'W2', volumeKg: 12850, sessions: 4, prs: 2 },
  { week: 'W3', volumeKg: 13400, sessions: 4, prs: 1 },
  { week: 'W4', volumeKg: 9800, sessions: 3, prs: 0 }, // Deload
  { week: 'W5', volumeKg: 14200, sessions: 4, prs: 2 },
  { week: 'W6', volumeKg: 15150, sessions: 5, prs: 3 },
  { week: 'W7', volumeKg: 15800, sessions: 5, prs: 2 },
  { week: 'W8', volumeKg: 16450, sessions: 5, prs: 2 },
  { week: 'W9', volumeKg: 12100, sessions: 3, prs: 0 }, // Deload
  { week: 'W10', volumeKg: 16900, sessions: 5, prs: 3 },
  { week: 'W11', volumeKg: 17650, sessions: 5, prs: 2 },
  { week: 'W12', volumeKg: 18420, sessions: 4, prs: 3 },
]

/** Generate deterministic 12-week (84-day) consistency heatmap matching Ascend's Progress view */
export function buildConsistencyHeatmap(): HeatmapCell[] {
  const pattern: Array<0 | 1 | 2 | 3 | 4> = [
    3, 0, 4, 2, 0, 3, 0,
    4, 0, 3, 3, 0, 4, 1,
    3, 2, 0, 4, 0, 3, 0,
    2, 0, 2, 0, 1, 2, 0,
    4, 0, 3, 4, 0, 3, 0,
    3, 4, 0, 4, 2, 0, 3,
    4, 0, 4, 3, 0, 4, 0,
    4, 3, 0, 4, 3, 0, 2,
    2, 0, 2, 0, 2, 0, 0,
    4, 0, 4, 3, 0, 4, 2,
    4, 3, 0, 4, 4, 0, 3,
    4, 4, 0, 3, 4, 0, 0,
  ]
  const volumes = [0, 2200, 3450, 4600, 5850]
  return pattern.map((level, i) => ({
    dateLabel: `Day ${i + 1}`,
    volumeKg: volumes[level],
    level,
  }))
}

/** Epley 1RM formula (same standard math as Ascend WorkoutMath.kt) */
export function estimate1RM(weight: number, reps: number): number {
  if (weight <= 0 || reps <= 0) return 0
  if (reps === 1) return Math.round(weight)
  return Math.round(weight * (1 + reps / 30))
}

export interface PlateSpec {
  weight: number
  color: string
  heightPx: number
  label: string
}

const PLATE_CATALOG: PlateSpec[] = [
  { weight: 25, color: '#EF4444', heightPx: 92, label: '25' },
  { weight: 20, color: '#3B82F6', heightPx: 88, label: '20' },
  { weight: 15, color: '#EAB308', heightPx: 80, label: '15' },
  { weight: 10, color: '#22C55E', heightPx: 72, label: '10' },
  { weight: 5, color: '#E2E8F0', heightPx: 58, label: '5' },
  { weight: 2.5, color: '#1E293B', heightPx: 48, label: '2.5' },
  { weight: 1.25, color: '#94A3B8', heightPx: 40, label: '1.25' },
]

/** Compute per-side Olympic plates matching Ascend PlateCalculator.kt */
export function calculatePlatesPerSide(
  totalWeightKg: number,
  barWeightKg = 20
): { plates: PlateSpec[]; achievedWeight: number } {
  let remainingPerSide = Math.max(0, (totalWeightKg - barWeightKg) / 2)
  const plates: PlateSpec[] = []

  for (const plate of PLATE_CATALOG) {
    while (remainingPerSide >= plate.weight - 0.001) {
      plates.push(plate)
      remainingPerSide -= plate.weight
    }
  }

  const perSideSum = plates.reduce((acc, p) => acc + p.weight, 0)
  return {
    plates,
    achievedWeight: barWeightKg + perSideSum * 2,
  }
}
