# Ascend Web — Interactive UI Redesign & 3D Muscle Anatomy Companion

An interactive Dribbble-inspired web companion & UI redesign for **Ascend** built with React 19, TypeScript, Tailwind CSS v4, Framer Motion, Three.js / React Three Fiber, and Lucide.

## Key Features
- **Train Dashboard & Live Workout Logger**: Weekly goal progress ring, Mesocycle & Muscle Readiness pills with Deload toggle, live session stopwatch, automatic Rest Timer (`60s` / `90s` / `120s`), inline `KG` / `REPS` / `RPE` logging, and real-time Estimated 1RM PR badges.
- **3D Human Muscle Anatomy (`BodyParts3D`)**: 177 individually selectable skeletal muscles (`public/models/muscles.glb`) with 360° orbit, `FRONT` / `SIDE` / `BACK` camera presets, hover anatomical names, and Primary (Volt Lime) / Secondary (Signal Coral) highlighting per exercise, plus a 2D anatomical map toggle.
- **Sculpted 2D Form Simulator & Form Correction**: Anatomically contoured human movement simulator (no stick figures) with Play/Pause, `0.5×` slow-mo, live Eccentric/Concentric phase readout, and a **Correct Form vs. Mistake & Fix** toggle.
- **Utility Tools & Analytics**: Visual Olympic Barbell Plate Calculator, interactive Hydration Ring tracker, AI Routine Prompt Builder, Weekly Volume chart (`4W`/`8W`/`12W`), 12-Week Consistency Heatmap, Weekly Hard Sets, and Physique & Body Log.

## Run Locally
```bash
cd web
npm install
npm run dev
```

## 3D Anatomy Attribution
`public/models/muscles.glb` and `public/models/manifest.json` are sourced from [BodyParts3D](https://github.com/Kevin-Mattheus-Moerman/BodyParts3D) via [organui/muscles-3d](https://github.com/organui/muscles-3d), © The Database Center for Life Science, licensed under **CC-BY-SA-2.1-JP**.
