<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'

const canvasRef = ref<HTMLCanvasElement | null>(null)
const ready = ref(false)
const failed = ref(false)
let disposeScene: (() => void) | null = null

const CDN_SOURCES = [
  'https://unpkg.com/three@0.160.0/build/three.module.js',
  'https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js',
  'https://esm.sh/three@0.160.0',
]

async function loadThree(): Promise<any> {
  let lastError: unknown
  for (const url of CDN_SOURCES) {
    try {
      // @vite-ignore
      return await import(/* @vite-ignore */ url)
    } catch (error) {
      lastError = error
    }
  }
  throw lastError || new Error('Three.js CDN unavailable')
}

function smoothstep(min: number, max: number, value: number): number {
  const t = Math.min(1, Math.max(0, (value - min) / (max - min)))
  return t * t * (3 - 2 * t)
}

function terrainHeight(x: number, z: number): number {
  const rolling = Math.sin(x * 0.16) * 1.15 + Math.cos(z * 0.14) * 0.75
  const ripple = Math.sin((x + z) * 0.075) * 0.4
  const valley = Math.pow(Math.abs(x) / 38, 2) * 4.2
  return rolling + ripple + valley - 1.5
}

function createScene(THREE: any, canvas: HTMLCanvasElement): () => void {
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const compact = window.innerWidth < 760 || (navigator.hardwareConcurrency || 8) <= 4

  const renderer = new THREE.WebGLRenderer({
    canvas,
    antialias: !compact,
    alpha: false,
    powerPreference: 'high-performance',
  })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, compact ? 1.2 : 1.5))
  renderer.outputColorSpace = THREE.SRGBColorSpace

  const scene = new THREE.Scene()
  const skyColor = new THREE.Color('#a8dce7')
  scene.background = skyColor
  scene.fog = new THREE.Fog(skyColor, 28, 88)

  const camera = new THREE.PerspectiveCamera(compact ? 60 : 54, 1, 0.1, 180)
  const cameraBaseY = compact ? 6.8 : 6.3
  camera.position.set(0, cameraBaseY, compact ? 31 : 24)
  camera.lookAt(0, 4.4, 0)

  const hemi = new THREE.HemisphereLight(0xe3f5ff, 0x6d9657, 1.15)
  scene.add(hemi)
  const sunLight = new THREE.DirectionalLight(0xfff1cb, 1.5)
  sunLight.position.set(14, 20, 8)
  scene.add(sunLight)
  const ambient = new THREE.AmbientLight(0xdff4e9, 0.22)
  scene.add(ambient)

  /* ------------------------------ 远山 ------------------------------ */
  const mountainColors = ['#789f94', '#8baf9d', '#6f978e', '#9ab8a4', '#83a999']
  for (let i = 0; i < 12; i += 1) {
    const height = 8 + ((i * 7) % 13)
    const radius = 6.5 + ((i * 5) % 7)
    const mountain = new THREE.Mesh(
      new THREE.ConeGeometry(radius, height, 5),
      new THREE.MeshLambertMaterial({
        color: mountainColors[i % mountainColors.length],
        flatShading: true,
      }),
    )
    mountain.position.set(-40 + i * 7.2, height / 2 - 2.2, -35 - (i % 3) * 4)
    mountain.rotation.y = i * 0.55
    scene.add(mountain)
  }

  /* ------------------------------ 山谷草地 ------------------------------ */
  const segmentsX = compact ? 26 : 40
  const segmentsZ = compact ? 18 : 28
  const terrainGeometry = new THREE.PlaneGeometry(88, 74, segmentsX, segmentsZ)
  terrainGeometry.rotateX(-Math.PI / 2)
  const positions = terrainGeometry.attributes.position
  const colors: number[] = []
  const lowGrass = new THREE.Color('#5b9f4d')
  const highGrass = new THREE.Color('#8bcb67')
  const color = new THREE.Color()

  for (let i = 0; i < positions.count; i += 1) {
    const x = positions.getX(i)
    const z = positions.getZ(i)
    const height = terrainHeight(x, z)
    positions.setY(i, height)
    const blend = Math.min(1, Math.max(0, (height + 2) / 7))
    color.copy(lowGrass).lerp(highGrass, blend * 0.85 + Math.random() * 0.15)
    colors.push(color.r, color.g, color.b)
  }
  terrainGeometry.setAttribute('color', new THREE.Float32BufferAttribute(colors, 3))
  terrainGeometry.computeVertexNormals()
  const terrain = new THREE.Mesh(
    terrainGeometry,
    new THREE.MeshLambertMaterial({ vertexColors: true, flatShading: true }),
  )
  scene.add(terrain)

  /* ------------------------------ 树 ------------------------------ */
  const tree = new THREE.Group()
  tree.position.set(-10, terrainHeight(-10, -3), -3)
  const trunk = new THREE.Mesh(
    new THREE.CylinderGeometry(0.38, 0.62, 6.6, 6),
    new THREE.MeshLambertMaterial({ color: 0x77533c, flatShading: true }),
  )
  trunk.position.y = 3.2
  trunk.rotation.z = 0.06
  tree.add(trunk)

  const canopy = new THREE.Group()
  canopy.position.y = 5.7
  const leafColors = [0x4e9654, 0x62ad5d, 0x7bc16a, 0x8acb70]
  const leafGeometry = new THREE.IcosahedronGeometry(2.25, 0)
  const leafSpots = [
    [0, 1.2, 0, 1.15],
    [-1.7, 0.3, 0.35, 0.95],
    [1.65, 0.1, -0.2, 0.9],
    [-0.55, 2.1, -0.75, 0.8],
    [0.7, 1.9, 0.8, 0.78],
  ]
  leafSpots.forEach(([x, y, z, scale], index) => {
    const crown = new THREE.Mesh(
      leafGeometry,
      new THREE.MeshLambertMaterial({
        color: leafColors[index % leafColors.length],
        flatShading: true,
      }),
    )
    crown.position.set(x, y, z)
    crown.scale.set(scale, scale * 0.9, scale)
    canopy.add(crown)
  })
  tree.add(canopy)

  const branchMaterial = new THREE.MeshLambertMaterial({ color: 0x6d4a36, flatShading: true })
  const branchA = new THREE.Mesh(new THREE.CylinderGeometry(0.12, 0.18, 3.2, 5), branchMaterial)
  branchA.position.set(1.3, 4.2, 0)
  branchA.rotation.z = -0.72
  tree.add(branchA)
  const branchB = new THREE.Mesh(new THREE.CylinderGeometry(0.1, 0.15, 2.5, 5), branchMaterial)
  branchB.position.set(-1.2, 4.6, 0.2)
  branchB.rotation.z = 0.76
  tree.add(branchB)
  scene.add(tree)

  /* ------------------------------ 树下小猫 ------------------------------ */
  const cat = new THREE.Group()
  const catBaseScale = 1.5
  cat.position.set(-7.2, terrainHeight(-7.2, -1.3) + 0.05, -1.3)
  cat.rotation.y = -0.4
  cat.scale.setScalar(catBaseScale)
  const fur = new THREE.MeshLambertMaterial({ color: 0xc98b52, flatShading: true })
  const furLight = new THREE.MeshLambertMaterial({ color: 0xf2ddbb, flatShading: true })
  const earMaterial = new THREE.MeshLambertMaterial({ color: 0xb47040, flatShading: true })
  const catBody = new THREE.Mesh(new THREE.SphereGeometry(0.62, 7, 5), fur)
  catBody.scale.set(1.55, 0.7, 0.95)
  catBody.position.set(0, 0.55, 0)
  cat.add(catBody)
  const catHead = new THREE.Mesh(new THREE.SphereGeometry(0.42, 7, 5), furLight)
  catHead.position.set(0.78, 0.78, 0.02)
  cat.add(catHead)
  const muzzle = new THREE.Mesh(new THREE.SphereGeometry(0.2, 6, 5), furLight)
  muzzle.position.set(1.05, 0.68, 0.22)
  muzzle.scale.set(0.9, 0.7, 0.75)
  cat.add(muzzle)
  const nose = new THREE.Mesh(
    new THREE.SphereGeometry(0.055, 5, 4),
    new THREE.MeshBasicMaterial({ color: 0x9a6259 }),
  )
  nose.position.set(1.2, 0.7, 0.33)
  cat.add(nose)
  const earGeometry = new THREE.ConeGeometry(0.18, 0.34, 3)
  const earA = new THREE.Mesh(earGeometry, earMaterial)
  earA.position.set(0.63, 1.14, 0)
  earA.rotation.z = 0.22
  cat.add(earA)
  const earB = new THREE.Mesh(earGeometry, earMaterial)
  earB.position.set(0.94, 1.12, 0)
  earB.rotation.z = -0.2
  cat.add(earB)
  const catTail = new THREE.Mesh(new THREE.CylinderGeometry(0.07, 0.09, 1.25, 5), fur)
  catTail.position.set(-0.92, 0.38, 0.1)
  catTail.rotation.z = 1.1
  cat.add(catTail)
  const eyeMaterial = new THREE.MeshBasicMaterial({ color: 0x503d32 })
  for (const side of [-1, 1]) {
    const eye = new THREE.Mesh(new THREE.SphereGeometry(0.035, 5, 4), eyeMaterial)
    eye.scale.y = 0.4
    eye.position.set(0.95, 0.8, side * 0.16)
    cat.add(eye)
  }
  scene.add(cat)

  // 用一个小小的 “z z” 气泡提示树下的小猫正在睡觉。
  const sleepCanvas = document.createElement('canvas')
  sleepCanvas.width = 128
  sleepCanvas.height = 96
  const sleepContext = sleepCanvas.getContext('2d')
  let sleepTexture: any = null
  if (sleepContext) {
    sleepContext.clearRect(0, 0, 128, 96)
    sleepContext.font = 'bold 54px Georgia, serif'
    sleepContext.fillStyle = 'rgba(255, 255, 255, 0.82)'
    sleepContext.fillText('z', 30, 58)
    sleepContext.font = 'bold 38px Georgia, serif'
    sleepContext.fillText('z', 72, 40)
    sleepTexture = new THREE.CanvasTexture(sleepCanvas)
    sleepTexture.colorSpace = THREE.SRGBColorSpace
  }
  let sleepingZzz: any = null
  if (sleepTexture) {
    sleepingZzz = new THREE.Sprite(
      new THREE.SpriteMaterial({
        map: sleepTexture,
        transparent: true,
        opacity: 0.5,
        depthWrite: false,
      }),
    )
    sleepingZzz.position.set(-6.3, terrainHeight(-6.3, -0.8) + 2.05, -0.8)
    sleepingZzz.scale.set(1.25, 0.94, 1)
    scene.add(sleepingZzz)
  }

  /* ------------------------------ 篝火 ------------------------------ */
  const fire = new THREE.Group()
  fire.position.set(-8.15, terrainHeight(-8.15, 0.3) + 0.02, 0.3)
  fire.scale.setScalar(1.25)
  const logMaterial = new THREE.MeshLambertMaterial({ color: 0x684632, flatShading: true })
  for (const rotation of [-0.55, 0.55]) {
    const log = new THREE.Mesh(new THREE.CylinderGeometry(0.13, 0.15, 1.15, 5), logMaterial)
    log.rotation.z = Math.PI / 2
    log.rotation.y = rotation
    log.position.y = 0.16
    fire.add(log)
  }
  const flameColors = [0xffa24d, 0xffc35d, 0xffdf8a]
  const flames: any[] = []
  flameColors.forEach((flameColor, index) => {
    const flame = new THREE.Mesh(
      new THREE.ConeGeometry(0.28 - index * 0.05, 0.9 + index * 0.16, 5),
      new THREE.MeshBasicMaterial({ color: flameColor, transparent: true, opacity: 0.9 - index * 0.14 }),
    )
    flame.position.set(index === 1 ? 0.12 : -0.08, 0.48 + index * 0.06, 0)
    flame.rotation.y = index * 0.8
    fire.add(flame)
    flames.push(flame)
  })
  const fireLight = new THREE.PointLight(0xff9b52, 0, 15, 2)
  fireLight.position.set(0, 1.2, 0)
  fire.add(fireLight)
  fire.visible = false
  scene.add(fire)

  /* ------------------------------ 云朵 ------------------------------ */
  const cloudMaterial = new THREE.MeshLambertMaterial({
    color: 0xffffff,
    flatShading: true,
    transparent: true,
    opacity: 0.62,
  })
  const clouds: any[] = []
  for (let i = 0; i < 4; i += 1) {
    const cloud = new THREE.Group()
    const pieces = 3 + (i % 2)
    for (let j = 0; j < pieces; j += 1) {
      const piece = new THREE.Mesh(new THREE.IcosahedronGeometry(1.65, 1), cloudMaterial)
      piece.position.set(j * 1.45 - pieces * 0.6, Math.sin(j * 1.7) * 0.35, (j % 2) * 0.35)
      piece.scale.set(1, 0.65, 0.8)
      cloud.add(piece)
    }
    cloud.position.set(-28 + i * 18, 14 + (i % 3) * 2.2, -30 - (i % 2) * 5)
    cloud.userData = { baseX: cloud.position.x, speed: 0.18 + i * 0.035 }
    scene.add(cloud)
    clouds.push(cloud)
  }

  /* ------------------------------ 草叶 ------------------------------ */
  const bladeCount = compact ? 90 : 170
  const bladeGeometry = new THREE.ConeGeometry(0.065, 0.78, 3)
  bladeGeometry.translate(0, 0.39, 0)
  const grassMaterial = new THREE.MeshLambertMaterial({ color: 0x6bae55, flatShading: true })
  const grass = new THREE.InstancedMesh(bladeGeometry, grassMaterial, bladeCount)
  grass.instanceMatrix.setUsage(THREE.DynamicDrawUsage)
  grass.frustumCulled = false
  const blades: { x: number; y: number; z: number; phase: number; scale: number }[] = []
  const dummy = new THREE.Object3D()
  for (let i = 0; i < bladeCount; i += 1) {
    const x = -20 + Math.random() * 40
    const z = -9 + Math.random() * 22
    const y = terrainHeight(x, z)
    const scale = 0.55 + Math.random() * 0.7
    blades.push({ x, y, z, phase: Math.random() * Math.PI * 2, scale })
    dummy.position.set(x, y, z)
    dummy.scale.set(1, scale, 1)
    dummy.rotation.y = Math.random() * Math.PI
    dummy.updateMatrix()
    grass.setMatrixAt(i, dummy.matrix)
  }
  scene.add(grass)

  /* ------------------------------ 落叶 ------------------------------ */
  const leaves: any[] = []
  const fallingLeafColors = [0xd6a15e, 0xc8874a, 0x8fb95f, 0xe2b66f]
  for (let i = 0; i < (compact ? 16 : 28); i += 1) {
    const leaf = new THREE.Mesh(
      new THREE.PlaneGeometry(0.12, 0.24),
      new THREE.MeshBasicMaterial({
        color: fallingLeafColors[i % fallingLeafColors.length],
        side: THREE.DoubleSide,
        transparent: true,
        opacity: 0.8,
      }),
    )
    leaf.position.set(-16 + Math.random() * 30, 5 + Math.random() * 9, -6 + Math.random() * 12)
    leaf.rotation.set(Math.random() * Math.PI, Math.random() * Math.PI, Math.random() * Math.PI)
    leaf.userData = {
      fallSpeed: 0.18 + Math.random() * 0.22,
      sway: 0.4 + Math.random() * 0.7,
      phase: Math.random() * Math.PI * 2,
    }
    scene.add(leaf)
    leaves.push(leaf)
  }

  /* ------------------------------ 星星、太阳、月亮 ------------------------------ */
  const starGeometry = new THREE.BufferGeometry()
  const starPositions: number[] = []
  for (let i = 0; i < (compact ? 55 : 95); i += 1) {
    starPositions.push((Math.random() - 0.5) * 110, 12 + Math.random() * 38, -35 - Math.random() * 35)
  }
  starGeometry.setAttribute('position', new THREE.Float32BufferAttribute(starPositions, 3))
  const starMaterial = new THREE.PointsMaterial({
    color: 0xfff4d5,
    size: 0.28,
    transparent: true,
    opacity: 0,
    depthWrite: false,
    sizeAttenuation: true,
  })
  const stars = new THREE.Points(starGeometry, starMaterial)
  scene.add(stars)

  const sunOrb = new THREE.Mesh(
    new THREE.SphereGeometry(2.4, 12, 8),
    new THREE.MeshBasicMaterial({ color: 0xfff1bf, transparent: true, opacity: 0.5 }),
  )
  sunOrb.position.set(18, 22, -47)
  scene.add(sunOrb)

  const moonOrb = new THREE.Mesh(
    new THREE.SphereGeometry(1.7, 12, 8),
    new THREE.MeshBasicMaterial({ color: 0xf1f5dd, transparent: true, opacity: 0 }),
  )
  moonOrb.position.set(-17, 24, -48)
  scene.add(moonOrb)

  /* ------------------------------ 昼夜颜色 ------------------------------ */
  const daySky = new THREE.Color('#a8dce7')
  const duskSky = new THREE.Color('#efb17c')
  const nightSky = new THREE.Color('#293752')
  const nightCloud = new THREE.Color('#9ea9bd')
  const dayCloud = new THREE.Color('#ffffff')
  const tempColor = new THREE.Color()

  function updateDaylight(phase: number) {
    const night =
      smoothstep(0.31, 0.4, phase) * (1 - smoothstep(0.66, 0.77, phase))
    const dusk =
      Math.max(0, 1 - Math.abs(phase - 0.27) / 0.09) +
      Math.max(0, 1 - Math.abs(phase - 0.73) / 0.07)
    const duskMix = Math.min(0.9, dusk)
    tempColor.copy(daySky).lerp(duskSky, duskMix * 0.55).lerp(nightSky, night)
    scene.background.copy(tempColor)
    scene.fog.color.copy(tempColor)
    hemi.intensity = 0.32 + (1 - night) * 0.86
    ambient.intensity = 0.16 + (1 - night) * 0.16
    sunLight.intensity = (1 - night) * 1.45
    sunLight.color.set(dusk > 0.15 ? 0xffc48c : 0xfff1cb)
    starMaterial.opacity = night * 0.9
    sunOrb.material.opacity = (1 - night) * 0.5
    moonOrb.material.opacity = night * 0.8
    cloudMaterial.color.copy(nightCloud).lerp(dayCloud, 1 - night)
    cloudMaterial.opacity = 0.34 + (1 - night) * 0.28
    fire.visible = night > 0.08
    fireLight.intensity = night * 2.2
  }

  /* ------------------------------ 动画 ------------------------------ */
  let raf = 0
  let running = true
  let time = 0
  const clock = new THREE.Clock()
  const cameraTarget = new THREE.Vector3(0, 4.45, 0)

  function updateGrass(wind: number) {
    for (let i = 0; i < blades.length; i += 1) {
      const blade = blades[i]
      const sway = Math.sin(time * 1.4 + blade.phase) * 0.16 * wind
      dummy.position.set(blade.x, blade.y, blade.z)
      dummy.rotation.set(0, blade.phase, sway)
      dummy.scale.set(1, blade.scale, 1)
      dummy.updateMatrix()
      grass.setMatrixAt(i, dummy.matrix)
    }
    grass.instanceMatrix.needsUpdate = true
  }

  function animate() {
    if (!running) return
    raf = requestAnimationFrame(animate)
    const delta = Math.min(clock.getDelta(), 0.05)
    time += delta

    const phase = (time / 120 + 0.1) % 1
    const wind = Math.sin(time * 0.36) * 0.36 + Math.sin(time * 0.13 + 1.8) * 0.26 + 0.55
    updateDaylight(phase)
    updateGrass(wind)

    canopy.rotation.z = Math.sin(time * 0.35) * 0.025 * wind
    canopy.rotation.x = Math.cos(time * 0.28) * 0.012 * wind
    cat.scale.y = catBaseScale * (1 + Math.sin(time * 0.65) * 0.012)
    cat.scale.x = catBaseScale * (1 + Math.sin(time * 0.65 + 0.8) * 0.008)
    if (sleepingZzz) {
      sleepingZzz.position.y = terrainHeight(-6.3, -0.8) + 2.05 + Math.sin(time * 0.7) * 0.05
      sleepingZzz.material.opacity = 0.42 + Math.sin(time * 0.7) * 0.08
    }

    if (fire.visible) {
      const flicker = 0.84 + Math.sin(time * 8.2) * 0.1 + Math.sin(time * 13.4 + 1) * 0.06
      fireLight.intensity = 2.15 * flicker
      flames.forEach((flame, index) => {
        flame.scale.y = (0.8 + Math.sin(time * 7 + index * 1.7) * 0.18) * flicker
        flame.scale.x = 0.9 + Math.sin(time * 6 + index) * 0.08
      })
    }

    clouds.forEach((cloud) => {
      cloud.position.x = cloud.userData.baseX + Math.sin(time * 0.035 * cloud.userData.speed) * 8 + time * cloud.userData.speed * 0.35
      if (cloud.position.x > 48) cloud.position.x = -48
    })

    leaves.forEach((leaf) => {
      leaf.position.y -= delta * leaf.userData.fallSpeed
      leaf.position.x += Math.sin(time * leaf.userData.sway + leaf.userData.phase) * delta * 0.22 + wind * delta * 0.04
      leaf.rotation.x += delta * 0.45
      leaf.rotation.z += delta * 0.3
      if (leaf.position.y < -1.2) {
        leaf.position.y = 6 + Math.random() * 7
        leaf.position.x = -16 + Math.random() * 30
        leaf.position.z = -6 + Math.random() * 12
      }
    })

    camera.position.x = Math.sin(time * 0.055) * 0.7
    camera.position.y = cameraBaseY + Math.sin(time * 0.08) * 0.16
    camera.lookAt(cameraTarget)

    renderer.render(scene, camera)
  }

  function resize() {
    const width = window.innerWidth
    const height = window.innerHeight
    camera.aspect = width / Math.max(1, height)
    camera.updateProjectionMatrix()
    renderer.setSize(width, height, false)
    if (reducedMotion) {
      updateDaylight(0.2)
      renderer.render(scene, camera)
    }
  }

  function onVisibilityChange() {
    if (reducedMotion) return
    if (document.hidden) {
      running = false
      cancelAnimationFrame(raf)
    } else if (!running) {
      running = true
      clock.getDelta()
      animate()
    }
  }

  window.addEventListener('resize', resize)
  document.addEventListener('visibilitychange', onVisibilityChange)
  resize()
  updateDaylight(0.2)
  renderer.render(scene, camera)

  if (!reducedMotion) {
    clock.start()
    animate()
  }

  return () => {
    running = false
    cancelAnimationFrame(raf)
    window.removeEventListener('resize', resize)
    document.removeEventListener('visibilitychange', onVisibilityChange)
    scene.traverse((object: any) => {
      object.geometry?.dispose?.()
      if (object.material) {
        const materials = Array.isArray(object.material) ? object.material : [object.material]
        materials.forEach((item: any) => {
          item.map?.dispose?.()
          item.dispose?.()
        })
      }
    })
    renderer.dispose()
  }
}

onMounted(async () => {
  if (!canvasRef.value) return
  try {
    const THREE = await loadThree()
    disposeScene = createScene(THREE, canvasRef.value)
    ready.value = true
  } catch (error) {
    console.warn('风吹山谷 3D 场景加载失败，已使用静态背景。', error)
    failed.value = true
  }
})

onUnmounted(() => {
  disposeScene?.()
  disposeScene = null
})
</script>

<template>
  <div class="wind-valley" :class="{ ready, failed }" aria-hidden="true">
    <div class="valley-fallback">
      <span class="fallback-sun"></span>
      <span class="fallback-hill hill-a"></span>
      <span class="fallback-hill hill-b"></span>
      <span class="fallback-hill hill-c"></span>
      <span class="fallback-tree"></span>
      <span class="fallback-cat"></span>
    </div>
    <canvas ref="canvasRef" class="valley-canvas"></canvas>
    <div class="valley-vignette"></div>
    <div class="valley-grain"></div>
  </div>
</template>

<style scoped>
.wind-valley {
  position: fixed;
  inset: 0;
  width: 100vw;
  height: 100vh;
  height: 100dvh;
  z-index: -2;
  overflow: hidden;
  pointer-events: none;
  background: #a8dce7;
}

.valley-fallback {
  position: absolute;
  inset: 0;
  overflow: hidden;
  background:
    radial-gradient(circle at 72% 18%, rgba(255, 246, 200, 0.9), transparent 24%),
    linear-gradient(180deg, #9ed8e6 0%, #c8e9e2 48%, #dff1c7 72%, #8cc46b 100%);
}

.fallback-sun {
  position: absolute;
  right: 16%;
  top: 16%;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  background: rgba(255, 247, 207, 0.82);
  box-shadow: 0 0 80px 26px rgba(255, 241, 183, 0.3);
}

.fallback-hill {
  position: absolute;
  left: -15%;
  width: 130%;
  border-radius: 50% 50% 0 0;
  transform-origin: center bottom;
}

.hill-a {
  bottom: 18%;
  height: 38%;
  background: #8dbf78;
  transform: rotate(-3deg);
}
.hill-b {
  bottom: 6%;
  left: -25%;
  height: 36%;
  background: #70aa5e;
  transform: rotate(3deg);
}
.hill-c {
  bottom: -8%;
  height: 34%;
  background: #5e9850;
}

.fallback-tree {
  position: absolute;
  left: 14%;
  bottom: 22%;
  width: 10px;
  height: 150px;
  border-radius: 4px;
  background: #79523b;
}

.fallback-tree::before {
  content: '';
  position: absolute;
  left: -78px;
  top: -88px;
  width: 165px;
  height: 130px;
  border-radius: 50%;
  background: #5a9b52;
  box-shadow: 45px 22px 0 -18px #6daf5c, -40px 18px 0 -25px #79b965;
}

.fallback-cat {
  position: absolute;
  left: calc(14% + 26px);
  bottom: 21%;
  width: 34px;
  height: 24px;
  border-radius: 50% 50% 40% 40%;
  background: #e6c596;
}

.valley-canvas {
  position: absolute;
  inset: 0;
  width: 100vw;
  height: 100vh;
  height: 100dvh;
  display: block;
  opacity: 0;
  transition: opacity 1.2s ease;
}

.wind-valley.ready .valley-canvas {
  opacity: 1;
}

.wind-valley.failed .valley-canvas {
  display: none;
}

.valley-vignette,
.valley-grain {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.valley-vignette {
  background:
    radial-gradient(ellipse at center, transparent 38%, rgba(16, 63, 60, 0.18) 100%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.08), transparent 22%, transparent 74%, rgba(19, 71, 56, 0.13));
}

.valley-grain {
  opacity: 0.16;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 180 180' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.9' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='.35'/%3E%3C/svg%3E");
  mix-blend-mode: soft-light;
}
</style>
