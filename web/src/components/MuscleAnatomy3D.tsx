import { Suspense, useEffect, useMemo, useRef, useState } from 'react'
import { Canvas, useFrame, useThree } from '@react-three/fiber'
import { Center, Environment, OrbitControls } from '@react-three/drei'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import * as THREE from 'three'
import { RotateCw } from 'lucide-react'
import type { AnatomyMuscleId } from '../data/ascendData'

/**
 * Exact mapping from Ascend fitness muscle groups -> BodyParts3D mesh node IDs inside muscles.glb
 */
const MUSCLE_GROUP_TO_GLB_IDS: Record<AnatomyMuscleId, string[]> = {
  pecs: ['pectoralis-major', 'pectoralis-minor', 'serratus-anterior'],
  'front-delts': ['deltoid', 'supraspinatus'],
  'rear-delts': ['deltoid', 'infraspinatus', 'teres-minor', 'teres-major'],
  biceps: ['biceps-brachii', 'brachialis', 'coracobrachialis', 'brachioradialis'],
  triceps: ['triceps-brachii', 'anconeus'],
  traps: ['trapezius', 'rhomboid-major', 'rhomboid-minor', 'levator-scapulae'],
  lats: ['latissimus-dorsi', 'teres-major'],
  abs: ['rectus-abdominis', 'pyramidalis', 'linea-alba'],
  obliques: ['external-oblique', 'internal-oblique', 'transversus-abdominis'],
  'lower-back': ['iliocostalis', 'longissimus', 'spinalis', 'multifidus', 'quadratus-lumborum'],
  glutes: ['gluteus-maximus', 'gluteus-medius', 'gluteus-minimus', 'tensor-fasciae-latae'],
  quads: ['rectus-femoris', 'vastus-lateralis', 'vastus-medialis', 'vastus-intermedius', 'sartorius'],
  hamstrings: ['biceps-femoris', 'semitendinosus', 'semimembranosus'],
  calves: ['gastrocnemius', 'soleus', 'plantaris', 'tibialis-anterior'],
}

function formatMuscleName(raw: string): string {
  return raw
    .replace(/[-_]+/g, ' ')
    .replace(/\b\w/g, (c) => c.toUpperCase())
}

type CameraView = 'front' | 'back' | 'side'

interface HumanMuscleSceneProps {
  primarySet: Set<string>
  secondarySet: Set<string>
  hoveredName: string | null
  onHover: (name: string | null) => void
  autoRotate: boolean
  cameraView: CameraView
}

const camTargetPos = new THREE.Vector3(0, 0.1, 7.6)

function HumanMuscleMesh({
  primarySet,
  secondarySet,
  hoveredName,
  onHover,
  autoRotate,
  cameraView,
}: HumanMuscleSceneProps) {
  const [gltfScene, setGltfScene] = useState<THREE.Group | null>(null)
  const groupRef = useRef<THREE.Group>(null)
  const { camera } = useThree()

  // Load BodyParts3D muscles.glb once and clone per mount
  useEffect(() => {
    let active = true
    const loader = new GLTFLoader()
    loader.load(
      './models/muscles.glb',
      (gltf) => {
        if (!active) return
        setGltfScene(gltf.scene.clone(true))
      },
      undefined,
      (err) => {
        console.error('Failed to load muscles.glb:', err)
      }
    )
    return () => {
      active = false
    }
  }, [])

  // Reusable PBR materials (zero per-frame GC allocation)
  const materials = useMemo(() => {
    return {
      resting: new THREE.MeshPhysicalMaterial({
        color: '#8f393d',
        roughness: 0.46,
        metalness: 0.04,
        clearcoat: 0.22,
        clearcoatRoughness: 0.45,
      }),
      tendon: new THREE.MeshStandardMaterial({
        color: '#cfc7ba',
        roughness: 0.62,
        metalness: 0.05,
      }),
      primary: new THREE.MeshPhysicalMaterial({
        color: '#C8FF2E',
        emissive: new THREE.Color('#9BE000'),
        emissiveIntensity: 0.55,
        roughness: 0.3,
        metalness: 0.08,
        clearcoat: 0.35,
      }),
      secondary: new THREE.MeshPhysicalMaterial({
        color: '#FF5C35',
        emissive: new THREE.Color('#E03B18'),
        emissiveIntensity: 0.42,
        roughness: 0.35,
        metalness: 0.06,
        clearcoat: 0.25,
      }),
      hovered: new THREE.MeshPhysicalMaterial({
        color: '#38BDF8',
        emissive: new THREE.Color('#38BDF8'),
        emissiveIntensity: 0.65,
        roughness: 0.25,
        metalness: 0.1,
        clearcoat: 0.4,
      }),
    }
  }, [])

  useEffect(() => {
    return () => {
      Object.values(materials).forEach((m) => m.dispose())
    }
  }, [materials])

  // Apply anatomical materials whenever active muscles or hover state changes
  useEffect(() => {
    if (!gltfScene) return
    gltfScene.traverse((child) => {
      if (!(child as THREE.Mesh).isMesh) return
      const mesh = child as THREE.Mesh
      const id = (mesh.name || mesh.parent?.name || '').toLowerCase()
      const isTendon = id.includes('tendon') || id.includes('aponeurosis') || id.includes('linea-alba')

      if (hoveredName && id === hoveredName) {
        mesh.material = materials.hovered
      } else if (primarySet.has(id)) {
        mesh.material = materials.primary
      } else if (secondarySet.has(id)) {
        mesh.material = materials.secondary
      } else if (isTendon) {
        mesh.material = materials.tendon
      } else {
        mesh.material = materials.resting
      }
    })
  }, [gltfScene, primarySet, secondarySet, hoveredName, materials])

  // Smooth camera preset transitions
  useEffect(() => {
    if (cameraView === 'front') camTargetPos.set(0, 0.1, 7.6)
    else if (cameraView === 'back') camTargetPos.set(0, 0.1, -7.6)
    else camTargetPos.set(7.6, 0.1, 0)
  }, [cameraView])

  const transitioning = useRef(false)
  useEffect(() => {
    transitioning.current = true
    const t = setTimeout(() => {
      transitioning.current = false
    }, 650)
    return () => clearTimeout(t)
  }, [cameraView])

  useFrame((state, rawDelta) => {
    const dt = Math.min(rawDelta, 0.05)
    // Subtle pulse on primary active muscles
    materials.primary.emissiveIntensity = 0.45 + Math.sin(state.clock.elapsedTime * 3.2) * 0.16

    if (transitioning.current) {
      camera.position.lerp(camTargetPos, 1 - Math.exp(-7 * dt))
      camera.lookAt(0, 0, 0)
    }

    if (autoRotate && groupRef.current && !hoveredName) {
      groupRef.current.rotation.y += dt * 0.35
    }
  })

  if (!gltfScene) return null

  return (
    <group ref={groupRef}>
      <Center>
        <primitive
          object={gltfScene}
          onPointerOver={(e: { stopPropagation: () => void; object: THREE.Object3D }) => {
            e.stopPropagation()
            const id = (e.object.name || e.object.parent?.name || '').toLowerCase()
            if (id) onHover(id)
          }}
          onPointerOut={(e: { stopPropagation: () => void }) => {
            e.stopPropagation()
            onHover(null)
          }}
        />
      </Center>
    </group>
  )
}

interface MuscleAnatomy3DProps {
  primaryMuscles: AnatomyMuscleId[]
  secondaryMuscles: AnatomyMuscleId[]
  lightMode: boolean
}

export function MuscleAnatomy3D({
  primaryMuscles,
  secondaryMuscles,
  lightMode,
}: MuscleAnatomy3DProps) {
  const [hoveredId, setHoveredId] = useState<string | null>(null)
  const [cameraView, setCameraView] = useState<CameraView>('front')
  const [autoRotate, setAutoRotate] = useState(false)

  const { primarySet, secondarySet } = useMemo(() => {
    const p = new Set<string>()
    const s = new Set<string>()
    primaryMuscles.forEach((m) => MUSCLE_GROUP_TO_GLB_IDS[m]?.forEach((id) => p.add(id)))
    secondaryMuscles.forEach((m) =>
      MUSCLE_GROUP_TO_GLB_IDS[m]?.forEach((id) => {
        if (!p.has(id)) s.add(id)
      })
    )
    return { primarySet: p, secondarySet: s }
  }, [primaryMuscles, secondaryMuscles])

  const hoveredRole = hoveredId
    ? primarySet.has(hoveredId)
      ? 'Primary'
      : secondarySet.has(hoveredId)
        ? 'Secondary'
        : 'Anatomical'
    : null

  return (
    <div className="space-y-3">
      {/* Live Hover Anatomical Readout */}
      <div
        className={`rounded-2xl border px-4 py-3 flex items-center justify-between gap-3 min-h-[58px] ${
          lightMode ? 'bg-slate-50 border-slate-200' : 'bg-[#0B0C0E] border-[#23262F]'
        }`}
      >
        {hoveredId ? (
          <>
            <div>
              <div className="font-display font-bold text-sm">
                {formatMuscleName(hoveredId)}
              </div>
              <div className="text-[11px] opacity-55">
                3D BodyParts3D Skeletal Muscle Mesh · Drag to orbit 360°
              </div>
            </div>
            <span
              className={`px-2.5 py-1 rounded-full text-[10px] font-bold uppercase tracking-wider shrink-0 ${
                hoveredRole === 'Primary'
                  ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                  : hoveredRole === 'Secondary'
                    ? 'bg-[#FF5C35] text-white'
                    : 'bg-[#38BDF8]/20 text-[#38BDF8]'
              }`}
            >
              {hoveredRole}
            </span>
          </>
        ) : (
          <div className="flex flex-wrap items-center justify-between w-full gap-2">
            <span className="text-xs opacity-65">
              Hover any 3D muscle for its anatomical name · Drag to rotate 360°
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

      {/* 3D WebGL Human Muscle Anatomy Canvas */}
      <div
        className={`relative h-[380px] w-full rounded-2xl border overflow-hidden ${
          lightMode ? 'bg-slate-100 border-slate-200' : 'bg-[#0B0C0E] border-[#23262F]'
        }`}
      >
        {/* Camera Angle Controls */}
        <div className="absolute top-3 left-3 right-3 z-10 flex items-center justify-between pointer-events-none">
          <div className="pointer-events-auto flex items-center gap-1 rounded-xl p-1 bg-black/55 backdrop-blur-md border border-white/10">
            {(['front', 'side', 'back'] as const).map((v) => (
              <button
                key={v}
                type="button"
                onClick={() => setCameraView(v)}
                className={`px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase tracking-wider transition ${
                  cameraView === v
                    ? 'bg-[#C8FF2E] text-[#0B0C0E]'
                    : 'text-white/75 hover:text-white'
                }`}
              >
                {v}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={() => setAutoRotate((r) => !r)}
            className={`pointer-events-auto inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-xl text-[10px] font-bold uppercase tracking-wider backdrop-blur-md border transition ${
              autoRotate
                ? 'bg-[#C8FF2E] text-[#0B0C0E] border-[#C8FF2E]'
                : 'bg-black/55 text-white/80 border-white/10 hover:text-white'
            }`}
          >
            <RotateCw className="h-3 w-3" />
            Spin
          </button>
        </div>

        <Canvas
          dpr={[1, 2]}
          camera={{ position: [0, 0.1, 7.6], fov: 36, near: 0.1, far: 100 }}
          gl={{ antialias: true, powerPreference: 'high-performance' }}
        >
          <ambientLight intensity={0.65} />
          <directionalLight position={[5, 8, 6]} intensity={1.9} color="#fff7ed" />
          <directionalLight position={[-5, 2, -6]} intensity={1.1} color="#cbd5e1" />
          <pointLight position={[0, -3, 4]} intensity={0.7} color="#38BDF8" />
          <Environment preset="studio" environmentIntensity={0.45} />
          <Suspense fallback={null}>
            <HumanMuscleMesh
              primarySet={primarySet}
              secondarySet={secondarySet}
              hoveredName={hoveredId}
              onHover={setHoveredId}
              autoRotate={autoRotate}
              cameraView={cameraView}
            />
          </Suspense>
          <OrbitControls
            makeDefault
            enablePan={false}
            enableDamping
            dampingFactor={0.08}
            minDistance={3.2}
            maxDistance={12}
          />
        </Canvas>

        <div className="absolute bottom-2.5 right-3 pointer-events-none text-[9px] font-mono-num opacity-45">
          3D Anatomy: BodyParts3D (CC-BY-SA-2.1-JP) · 177 Skeletal Muscles
        </div>
      </div>
    </div>
  )
}
