package com.example.game

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-craft OpenGL ES PBR renderer for Mythic Staff Chronicles.
 * Zero flat-box shortcuts: Lathe profiles, CatmullRom TubeGeometry horns/branches,
 * beveled plinths, alpha-cutout swaying autumn leaf cards, ACES Filmic tone mapping,
 * dynamic brazier & combat lights, volumetric god-rays, runes, trails, and contact AO.
 */
class GameRenderer(
    private val sim: GameSimulation,
) : GLSurfaceView.Renderer {

    private lateinit var pbr: Shaders.PbrProgram
    private lateinit var unlit: Shaders.UnlitProgram

    // Procedural Textures
    private var texCourtyard = 0
    private var texStone = 0
    private var texIron = 0
    private var texGold = 0
    private var texBark = 0
    private var texLeaves = 0
    private var texRune = 0
    private var texGlow = 0
    private var texGodRay = 0
    private var texWhite = 0
    private var texSky = 0

    // World Meshes
    private lateinit var meshCourtyard: GpuMesh
    private lateinit var meshOuterGround: GpuMesh
    private lateinit var meshPillar: GpuMesh
    private lateinit var meshPillarBroken: GpuMesh
    private lateinit var meshCurb: GpuMesh
    private lateinit var meshStairStep: GpuMesh
    private lateinit var meshBrazier: GpuMesh
    private lateinit var meshMountainRing: GpuMesh
    private lateinit var meshSkyDome: GpuMesh
    private lateinit var meshLeafCluster: GpuMesh
    private lateinit var meshQuad: GpuMesh
    private lateinit var meshGodRayQuad: GpuMesh
    private lateinit var meshDiscUnit: GpuMesh
    private lateinit var meshRing: GpuMesh
    private lateinit var meshTrailArc: GpuMesh
    private lateinit var meshToriiBeam: GpuMesh

    // Character & Weapon Meshes
    private lateinit var meshSphere: GpuMesh
    private lateinit var meshLimb: GpuMesh
    private lateinit var meshTorsoHero: GpuMesh
    private lateinit var meshTorsoBoss: GpuMesh
    private lateinit var meshPauldron: GpuMesh
    private lateinit var meshStaffShaft: GpuMesh
    private lateinit var meshStaffCap: GpuMesh
    private lateinit var meshBossHornL: GpuMesh
    private lateinit var meshBossHornR: GpuMesh
    private lateinit var meshBossClub: GpuMesh
    private lateinit var meshRibbon: GpuMesh
    private lateinit var meshGuardianBody: GpuMesh
    private lateinit var meshShrineLantern: GpuMesh

    private val treeMeshes = ArrayList<GpuMesh>()
    private val treePlacements = ArrayList<TreePlacement>()
    private val brazierPositions = ArrayList<Vec3>()
    private val pillarPlacements = ArrayList<PillarPlacement>()
    private val godRayPlacements = ArrayList<GodRayPlacement>()

    // Reusable matrices to minimize GC churn at 60 FPS
    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val childMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tmpMatrix = FloatArray(16)

    private var lastFrameNanos = 0L
    private var viewportAspect = 16f / 9f

    private data class PillarPlacement(val x: Float, val z: Float, val rotY: Float, val broken: Boolean, val scale: Float)
    private data class TreePlacement(val x: Float, val z: Float, val rotY: Float, val scale: Float, val meshIdx: Int, val canopyY: Float)
    private data class GodRayPlacement(val x: Float, val y: Float, val z: Float, val rotZ: Float, val w: Float, val h: Float)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.08f, 0.08f, 0.07f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        pbr = Shaders.PbrProgram()
        unlit = Shaders.UnlitProgram()

        // Generate procedural PBR textures (sized for instant first-frame commit on Android & emulators)
        texCourtyard = ProceduralTextures.createCourtyardTexture(256)
        texStone = ProceduralTextures.createStoneTexture(128)
        texIron = ProceduralTextures.createForgedIronTexture(64)
        texGold = ProceduralTextures.createGoldTexture(64)
        texBark = ProceduralTextures.createBarkTexture(64)
        texLeaves = ProceduralTextures.createLeafClusterTexture(128)
        texRune = ProceduralTextures.createRuneCircleTexture(128)
        texGlow = ProceduralTextures.createSoftGlowTexture(64)
        texGodRay = ProceduralTextures.createGodRayTexture(64)
        texWhite = ProceduralTextures.createWhiteTexture()
        texSky = ProceduralTextures.createSkyTexture(64, 128)

        // World Meshes
        meshCourtyard = MeshBuilder.createDisc(18.2f, 64, 0f, false)
        meshOuterGround = MeshBuilder.createDisc(70f, 48, -0.35f, false)
        meshPillar = MeshBuilder.createTemplePillar(9.2f)
        meshPillarBroken = MeshBuilder.createTemplePillar(4.6f)
        meshCurb = MeshBuilder.createBeveledBlock(4.4f, 0.72f, 1.05f, 0.14f)
        meshStairStep = MeshBuilder.createBeveledBlock(5.8f, 0.34f, 1.1f, 0.06f)
        meshBrazier = MeshBuilder.createBrazierBowl()
        meshMountainRing = MeshBuilder.createMountainRing(62f, 72)
        meshSkyDome = MeshBuilder.createSphere(88f, 18, 28, insideOut = true)
        meshLeafCluster = MeshBuilder.createLeafCluster(3.6f)
        meshQuad = MeshBuilder.createQuad(1f, 1f, false)
        meshGodRayQuad = MeshBuilder.createQuad(1f, 1f, false)
        meshDiscUnit = MeshBuilder.createDisc(1f, 32, 0f, true)
        meshRing = MeshBuilder.createRing(0.84f, 1.0f, 48)
        meshTrailArc = MeshBuilder.createArcTrail(1.35f, 3.05f, 2.35f, 24)
        meshToriiBeam = MeshBuilder.createBeveledBlock(9.4f, 0.65f, 0.92f, 0.12f)

        // Character & Boss Rigs
        meshSphere = MeshBuilder.createSphere(1f, 12, 16)
        meshLimb = MeshBuilder.createTaperedCylinder(0.11f, 0.15f, 1f, 12, 2, centeredY = true)
        meshTorsoHero = MeshBuilder.createLathe(
            listOf(
                0f to 0f, 0.22f to 0.04f, 0.20f to 0.24f, 0.28f to 0.50f,
                0.34f to 0.72f, 0.26f to 0.86f, 0f to 0.88f,
            ),
            segments = 16,
        )
        meshTorsoBoss = MeshBuilder.createLathe(
            listOf(
                0f to 0f, 0.62f to 0.12f, 0.56f to 0.58f, 0.84f to 1.15f,
                0.98f to 1.58f, 0.72f to 1.92f, 0f to 2.0f,
            ),
            segments = 16,
        )
        meshPauldron = MeshBuilder.createLathe(
            listOf(0f to 0.26f, 0.22f to 0.24f, 0.36f to 0.12f, 0.42f to -0.05f),
            segments = 14,
        )
        meshStaffShaft = MeshBuilder.createTaperedCylinder(0.042f, 0.042f, 2.55f, 12, 2, centeredY = true)
        meshStaffCap = MeshBuilder.createTaperedCylinder(0.068f, 0.056f, 0.34f, 12, 2, centeredY = true)
        meshBossHornL = MeshBuilder.createCurvedHorn(sideSign = -1f, length = 1.25f)
        meshBossHornR = MeshBuilder.createCurvedHorn(sideSign = 1f, length = 1.25f)
        meshBossClub = MeshBuilder.createGreatclubHead()
        meshRibbon = MeshBuilder.createRibbon(length = 1.55f, widthTop = 0.14f, widthBottom = 0.04f, segs = 10)
        meshGuardianBody = MeshBuilder.createLathe(
            listOf(0f to 0f, 2.1f to 0f, 1.85f to 2.2f, 2.35f to 4.4f, 1.65f to 6.2f, 0f to 6.8f),
            segments = 14,
        )
        meshShrineLantern = MeshBuilder.createLathe(
            listOf(
                0f to 0f, 0.62f to 0f, 0.48f to 0.26f, 0.28f to 0.48f,
                0.24f to 1.28f, 0.56f to 1.48f, 0.50f to 2.02f, 0.88f to 2.18f,
                0.26f to 2.66f, 0f to 2.86f,
            ),
            segments = 12,
        )

        // Gnarled curved autumn trees
        for (i in 0..3) {
            treeMeshes.add(MeshBuilder.createGnarledBranch(seed = i * 1.75f + 0.5f, height = 9.2f, baseRadius = 0.72f))
        }

        buildArenaLayout()
        lastFrameNanos = System.nanoTime()
    }

    private fun buildArenaLayout() {
        pillarPlacements.clear()
        brazierPositions.clear()
        treePlacements.clear()
        godRayPlacements.clear()

        // 12 ancient pillars ringing the courtyard (leaving south shrine & north vista open)
        val pillarCount = 12
        for (i in 0 until pillarCount) {
            val a = (i.toFloat() / pillarCount) * 2f * PI.toFloat() + 0.26f
            val r = 18.0f
            val px = sin(a) * r
            val pz = cos(a) * r
            // Leave front/back vista slightly clearer
            if (kotlin.math.abs(px) < 3.6f) continue
            val broken = (i % 3 == 1)
            pillarPlacements.add(PillarPlacement(px, pz, a, broken, if (broken) 1.0f else 1.05f))
        }

        // 8 flickering iron tripod braziers around the fight circle
        for (i in 0 until 8) {
            val a = (i.toFloat() / 8f) * 2f * PI.toFloat() + 0.39f
            val r = 13.8f
            brazierPositions.add(Vec3(sin(a) * r, 0f, cos(a) * r))
        }

        // 10 mountain autumn trees framing the ruined walls
        val rng = Random(42)
        for (i in 0 until 10) {
            val a = (i.toFloat() / 10f) * 2f * PI.toFloat() + 0.14f
            val r = 23.0f + rng.nextFloat() * 5.5f
            val sc = 0.88f + rng.nextFloat() * 0.48f
            treePlacements.add(
                TreePlacement(
                    x = sin(a) * r,
                    z = cos(a) * r,
                    rotY = rng.nextFloat() * 6.28f,
                    scale = sc,
                    meshIdx = i % treeMeshes.size,
                    canopyY = 8.4f * sc,
                ),
            )
        }

        // Volumetric sunbeams cutting diagonally through the temple fog
        godRayPlacements.add(GodRayPlacement(-6.5f, 9.5f, -5.0f, -0.34f, 6.2f, 22f))
        godRayPlacements.add(GodRayPlacement(3.2f, 10.2f, -3.5f, -0.32f, 7.6f, 24f))
        godRayPlacements.add(GodRayPlacement(-1.2f, 8.8f, 3.8f, -0.36f, 5.4f, 20f))
        godRayPlacements.add(GodRayPlacement(9.0f, 9.8f, 4.5f, -0.33f, 5.8f, 21f))
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportAspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Math3D.perspective(projMatrix, 54f, viewportAspect, 0.35f, 160f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) * 1e-9f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        sim.step(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Camera shake offsets
        val shakeMag = sim.cameraShake * 0.28f
        val sx = if (shakeMag > 0.001f) sin(sim.worldTime * 68f) * shakeMag else 0f
        val sy = if (shakeMag > 0.001f) cos(sim.worldTime * 81f) * shakeMag * 0.7f else 0f

        Math3D.lookAt(
            viewMatrix,
            sim.camX + sx, sim.camY + sy, sim.camZ,
            sim.lookX, sim.lookY, sim.lookZ,
            0f, 1f, 0f,
        )
        Math3D.multiply(vpMatrix, projMatrix, viewMatrix)
        System.arraycopy(vpMatrix, 0, sim.vpMatrix, 0, 16)

        // 1. Sky Dome (depth write disabled)
        drawSkyDome()

        // 2. Setup PBR Lighting & Atmospheric Mist
        setupPbrFrameUniforms()

        // 3. Static Temple Arena & Ruins
        drawArenaWorld()

        // 4. Characters (Hero & Boss) + Weapons + Flowing Ribbons
        drawHero(
            x = sim.playerX, y = sim.playerY, z = sim.playerZ, yaw = sim.playerYaw,
            alpha = if (sim.cloudStepStealthTimer > 0f) 0.48f else 1.0f,
            ghostTint = null,
        )
        drawBoss()

        // 5. Afterimage Ghost Clones (Perfect Dodge gold / Cloud Step mist decoy)
        for (g in sim.ghostClones) {
            if (g.alpha > 0.02f) {
                val tint = if (g.isMistDecoy) Triple(0.55f, 0.78f, 0.96f) else Triple(1.0f, 0.80f, 0.26f)
                drawHero(g.x, g.y, g.z, g.yaw, g.alpha * 0.65f, tint)
            }
        }

        // 6. Swaying Autumn Leaf Canopies (alpha-cutout)
        drawAutumnCanopies()

        // 7. Grounded Contact AO shadows, Immobilize rune, Shockwave rings, Weapon trail, Embers, God-Rays
        drawTransparentEffects()
    }

    private fun setupPbrFrameUniforms() {
        val biome = sim.activeChapter.biome
        GLES20.glUseProgram(pbr.id)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(pbr.uTexture, 0)

        GLES20.glUniform3f(pbr.uCameraPos, sim.camX, sim.camY, sim.camZ)
        GLES20.glUniform3f(pbr.uSunDir, -0.42f, 0.72f, -0.55f)
        // Chapter-driven sun & atmospheric fog palette (Chapter 1 preserves original golden mountain sun)
        GLES20.glUniform3f(pbr.uSunColor, biome.sunColor.first, biome.sunColor.second, biome.sunColor.third)
        GLES20.glUniform3f(pbr.uFogColor, biome.fogColor.first, biome.fogColor.second, biome.fogColor.third)
        GLES20.glUniform1f(pbr.uFogDensity, if (sim.quality == GraphicsQuality.HIGH) biome.fogDensity else biome.fogDensity + 0.002f)
        GLES20.glUniform3f(pbr.uAmbientSky, biome.ambientSky.first, biome.ambientSky.second, biome.ambientSky.third)
        GLES20.glUniform3f(pbr.uAmbientGround, biome.ambientGround.first, biome.ambientGround.second, biome.ambientGround.third)

        // Dynamic flickering point lights (braziers + boss aura + hero focus)
        val f0 = 0.82f + 0.18f * sin(sim.worldTime * 9.5f)
        val f1 = 0.85f + 0.15f * cos(sim.worldTime * 11.2f + 1.3f)
        GLES20.glUniform3f(pbr.uPointPos0, -10.0f, 2.2f, -9.5f)
        GLES20.glUniform3f(pbr.uPointCol0, biome.brazierColor.first * f0, biome.brazierColor.second * f0, biome.brazierColor.third * f0)
        GLES20.glUniform3f(pbr.uPointPos1, 10.0f, 2.2f, -9.5f)
        GLES20.glUniform3f(pbr.uPointCol1, biome.brazierColor.first * f1, biome.brazierColor.second * f1, biome.brazierColor.third * f1)

        // Boss magma/enraged light
        val bossGlow = if (sim.bossPhase == 2) 3.6f + 1.0f * sin(sim.worldTime * 8f) else 1.2f + sim.bossWeaponGlint * 3.8f
        GLES20.glUniform3f(pbr.uPointPos2, sim.bossX, sim.bossY + 2.2f, sim.bossZ)
        GLES20.glUniform3f(
            pbr.uPointCol2,
            bossGlow * biome.bossMagmaColor.first,
            bossGlow * biome.bossMagmaColor.second,
            bossGlow * biome.bossMagmaColor.third,
        )

        // Shrine / Hero focus warm lantern light
        val heroGlow = 0.7f + sim.focusMeter * 0.65f
        GLES20.glUniform3f(pbr.uPointPos3, sim.playerX, sim.playerY + 1.6f, sim.playerZ)
        GLES20.glUniform3f(pbr.uPointCol3, 2.1f * heroGlow, 1.65f * heroGlow, 0.75f * heroGlow)
    }

    private fun bindPbrMaterial(
        texId: Int,
        tintR: Float = 1f, tintG: Float = 1f, tintB: Float = 1f,
        roughness: Float = 0.65f,
        metalness: Float = 0.05f,
        emR: Float = 0f, emG: Float = 0f, emB: Float = 0f,
        rimStrength: Float = 0.25f,
        rimR: Float = 1f, rimG: Float = 0.84f, rimB: Float = 0.52f,
        alpha: Float = 1f,
        alphaCutoff: Float = 0f,
        uvScale: Float = 1f,
    ) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform3f(pbr.uColorTint, tintR, tintG, tintB)
        GLES20.glUniform1f(pbr.uRoughness, roughness)
        GLES20.glUniform1f(pbr.uMetalness, metalness)
        GLES20.glUniform3f(pbr.uEmissive, emR, emG, emB)
        GLES20.glUniform1f(pbr.uRimStrength, rimStrength)
        GLES20.glUniform3f(pbr.uRimColor, rimR, rimG, rimB)
        GLES20.glUniform1f(pbr.uAlpha, alpha)
        GLES20.glUniform1f(pbr.uAlphaCutoff, alphaCutoff)
        GLES20.glUniform1f(pbr.uUvScale, uvScale)
    }

    private fun drawMeshPbr(mesh: GpuMesh, mMat: FloatArray) {
        Math3D.multiply(mvpMatrix, vpMatrix, mMat)
        GLES20.glUniformMatrix4fv(pbr.uModel, 1, false, mMat, 0)
        GLES20.glUniformMatrix4fv(pbr.uMVP, 1, false, mvpMatrix, 0)
        mesh.draw(pbr.aPosition, pbr.aNormal, pbr.aTexCoord)
    }

    private fun drawSkyDome() {
        val biome = sim.activeChapter.biome
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(unlit.id)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSky)
        GLES20.glUniform1i(unlit.uTexture, 0)
        GLES20.glUniform4f(unlit.uColor, biome.skyTint.first, biome.skyTint.second, biome.skyTint.third, 1f)
        GLES20.glUniform1f(unlit.uFogMix, 0f)
        GLES20.glUniform3f(unlit.uFogColor, biome.fogColor.first, biome.fogColor.second, biome.fogColor.third)
        Math3D.setTRS(modelMatrix, sim.camX, sim.camY - 2f, sim.camZ, 0f, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(mvpMatrix, vpMatrix, modelMatrix)
        GLES20.glUniformMatrix4fv(unlit.uMVP, 1, false, mvpMatrix, 0)
        meshSkyDome.draw(unlit.aPosition, -1, unlit.aTexCoord)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawArenaWorld() {
        val biome = sim.activeChapter.biome
        // Courtyard stone floor
        bindPbrMaterial(texCourtyard, biome.floorTint.first, biome.floorTint.second, biome.floorTint.third, roughness = 0.72f, metalness = 0.12f, rimStrength = 0.08f)
        Math3D.setIdentity(modelMatrix)
        drawMeshPbr(meshCourtyard, modelMatrix)

        // Outer dark forest ground
        bindPbrMaterial(texStone, 0.36f, 0.38f, 0.30f, roughness = 0.92f, metalness = 0f, rimStrength = 0f, uvScale = 12f)
        Math3D.setIdentity(modelMatrix)
        drawMeshPbr(meshOuterGround, modelMatrix)

        // Distant mountain ring
        bindPbrMaterial(texStone, 0.42f, 0.39f, 0.36f, roughness = 0.95f, metalness = 0f, rimStrength = 0.35f, rimR = 0.9f, rimG = 0.68f, rimB = 0.38f)
        Math3D.setIdentity(modelMatrix)
        drawMeshPbr(meshMountainRing, modelMatrix)

        // Beveled stone curb blocks encircling the arena
        bindPbrMaterial(texStone, 0.88f, 0.84f, 0.76f, roughness = 0.8f, metalness = 0.05f, rimStrength = 0.22f)
        for (i in 0 until 24) {
            val a = (i.toFloat() / 24f) * 2f * PI.toFloat()
            val px = sin(a) * 18.2f
            val pz = cos(a) * 18.2f
            if (kotlin.math.abs(px) < 2.9f) continue // stair opening
            Math3D.setTRS(modelMatrix, px, 0.28f, pz, 0f, a, 0f, 1f, 1f, 1f)
            drawMeshPbr(meshCurb, modelMatrix)
        }

        // Mossy stepped stairs behind the shrine & north altar
        for (s in 0..3) {
            Math3D.setTRS(modelMatrix, 0f, 0.14f + s * 0.26f, -18.2f - s * 1.0f, 0f, 0f, 0f, 1.35f, 1f, 1f)
            drawMeshPbr(meshStairStep, modelMatrix)
            Math3D.setTRS(modelMatrix, 0f, 0.14f + s * 0.26f, 17.6f + s * 1.0f, 0f, 0f, 0f, 1.15f, 1f, 1f)
            drawMeshPbr(meshStairStep, modelMatrix)
        }

        // Ornate carved temple pillars
        bindPbrMaterial(texStone, biome.stoneTint.first, biome.stoneTint.second, biome.stoneTint.third, roughness = 0.76f, metalness = 0.06f, rimStrength = 0.3f)
        for (p in pillarPlacements) {
            Math3D.setTRS(modelMatrix, p.x, 0f, p.z, 0f, p.rotY, 0f, p.scale, p.scale, p.scale)
            drawMeshPbr(if (p.broken) meshPillarBroken else meshPillar, modelMatrix)
        }

        // Towering ruined Torii / Temple Archway on north overlook
        Math3D.setTRS(modelMatrix, -4.4f, 0.8f, -20.6f, 0f, 0f, -0.04f, 0.95f, 1.05f, 0.95f)
        drawMeshPbr(meshPillar, modelMatrix)
        Math3D.setTRS(modelMatrix, 4.4f, 0.8f, -20.6f, 0f, 0f, 0.04f, 0.95f, 1.05f, 0.95f)
        drawMeshPbr(meshPillar, modelMatrix)
        bindPbrMaterial(texIron, 0.78f, 0.32f, 0.22f, roughness = 0.55f, metalness = 0.35f, rimStrength = 0.3f)
        Math3D.setTRS(modelMatrix, 0f, 10.6f, -20.6f, 0f, 0f, 0f, 1.32f, 1.25f, 1.2f)
        drawMeshPbr(meshToriiBeam, modelMatrix)
        bindPbrMaterial(texGold, 0.92f, 0.80f, 0.55f, roughness = 0.36f, metalness = 0.85f, rimStrength = 0.35f)
        Math3D.setTRS(modelMatrix, 0f, 8.9f, -20.6f, 0f, 0f, 0f, 1.06f, 0.78f, 0.85f)
        drawMeshPbr(meshToriiBeam, modelMatrix)

        // Two towering weathered Guardian Statues flanking the north vista
        bindPbrMaterial(texStone, 0.72f, 0.70f, 0.64f, roughness = 0.84f, metalness = 0.08f, rimStrength = 0.38f, rimR = 1f, rimG = 0.76f, rimB = 0.42f)
        for (side in floatArrayOf(-1f, 1f)) {
            val sx = side * 12.2f
            val sz = -22.5f
            Math3D.setTRS(modelMatrix, sx, 0f, sz, 0f, side * -0.45f, 0f, 1.55f, 1.65f, 1.55f)
            drawMeshPbr(meshGuardianBody, modelMatrix)
            // Statue head
            Math3D.setTRS(modelMatrix, sx, 12.2f, sz, 0f, side * -0.45f, 0f, 1.65f, 1.85f, 1.55f)
            drawMeshPbr(meshSphere, modelMatrix)
            // Statue horns
            Math3D.setTRS(modelMatrix, sx - side * 0.9f, 13.0f, sz + 0.6f, 0f, side * -0.45f, 0f, 2.2f, 2.2f, 2.2f)
            drawMeshPbr(if (side < 0) meshBossHornL else meshBossHornR, modelMatrix)
        }

        // Healing Shrine Lantern at South Courtyard Edge
        bindPbrMaterial(texStone, 0.96f, 0.92f, 0.84f, roughness = 0.7f, metalness = 0.1f, rimStrength = 0.4f)
        Math3D.setTRS(modelMatrix, GameSimulation.SHRINE_X, 0f, GameSimulation.SHRINE_Z, 0f, 0f, 0f, 1f, 1f, 1f)
        drawMeshPbr(meshShrineLantern, modelMatrix)
        bindPbrMaterial(texGold, 1f, 0.85f, 0.42f, roughness = 0.25f, metalness = 0.9f, emR = 1.4f, emG = 0.95f, emB = 0.28f)
        Math3D.setTRS(modelMatrix, GameSimulation.SHRINE_X, 1.72f, GameSimulation.SHRINE_Z, 0f, 0f, 0f, 0.24f, 0.30f, 0.24f)
        drawMeshPbr(meshSphere, modelMatrix)

        // Iron tripod braziers
        bindPbrMaterial(texIron, 0.86f, 0.82f, 0.78f, roughness = 0.42f, metalness = 0.86f, rimStrength = 0.42f)
        for (bp in brazierPositions) {
            Math3D.setTRS(modelMatrix, bp.x, bp.y, bp.z, 0f, 0f, 0f, 1f, 1f, 1f)
            drawMeshPbr(meshBrazier, modelMatrix)
        }

        // Gnarled curved ancient mountain tree trunks
        bindPbrMaterial(texBark, 0.85f, 0.76f, 0.68f, roughness = 0.9f, metalness = 0.0f, rimStrength = 0.22f)
        for (tp in treePlacements) {
            Math3D.setTRS(modelMatrix, tp.x, -0.2f, tp.z, 0f, tp.rotY, 0f, tp.scale, tp.scale, tp.scale)
            drawMeshPbr(treeMeshes[tp.meshIdx], modelMatrix)
        }
    }

    private fun drawAutumnCanopies() {
        GLES20.glUseProgram(pbr.id)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        val biome = sim.activeChapter.biome
        bindPbrMaterial(
            texLeaves,
            tintR = biome.leafTint.first, tintG = biome.leafTint.second, tintB = biome.leafTint.third,
            roughness = 0.78f, metalness = 0f,
            emR = 0.14f, emG = 0.06f, emB = 0.01f,
            rimStrength = 0.48f, rimR = biome.rimColor.first, rimG = biome.rimColor.second, rimB = biome.rimColor.third,
            alphaCutoff = 0.42f,
        )
        for ((idx, tp) in treePlacements.withIndex()) {
            val sway = sin(sim.worldTime * 1.4f + idx * 0.9f) * 0.06f
            val topX = tp.x + sin(idx * 1.75f + 2.7f) * 1.8f * tp.scale
            val topZ = tp.z + cos(idx * 1.75f + 2.4f) * 1.2f * tp.scale
            Math3D.setTRS(modelMatrix, topX, tp.canopyY, topZ, sway, tp.rotY, sway * 0.7f, tp.scale * 1.45f, tp.scale * 1.25f, tp.scale * 1.45f)
            drawMeshPbr(meshLeafCluster, modelMatrix)

            // Secondary lower swaying bough cluster
            Math3D.setTRS(modelMatrix, topX + 1.4f * tp.scale, tp.canopyY - 1.5f * tp.scale, topZ - 1.0f * tp.scale, -sway, tp.rotY + 1.2f, sway, tp.scale * 1.05f, tp.scale * 0.95f, tp.scale * 1.05f)
            drawMeshPbr(meshLeafCluster, modelMatrix)
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawHero(
        x: Float, y: Float, z: Float, yaw: Float,
        alpha: Float,
        ghostTint: Triple<Float, Float, Float>?,
    ) {
        val isGhost = ghostTint != null
        val t = sim.playerActionTime
        val p = if (sim.playerActionDuration > 0f) Math3D.clamp(t / sim.playerActionDuration, 0f, 1f) else 0f
        val walkSwing = if (!isGhost && sim.playerAction == PlayerAction.RUN) sin(sim.walkCycle) * 0.58f else 0f
        val torsoBob = if (!isGhost && sim.playerAction == PlayerAction.RUN) kotlin.math.abs(sin(sim.walkCycle)) * 0.09f else sin(sim.worldTime * 2.6f) * 0.03f
        val bodyPitch = if (!isGhost) when (sim.playerAction) {
            PlayerAction.RUN -> 0.16f
            PlayerAction.DODGE -> 0.72f * sin(p * PI.toFloat())
            PlayerAction.LIGHT_1, PlayerAction.LIGHT_3 -> 0.24f
            PlayerAction.HEAVY_SLAM -> if (p < 0.5f) -0.25f else 0.48f
            PlayerAction.THRUST_COUNTER -> 0.36f
            PlayerAction.DEAD -> 1.45f
            else -> 0f
        } else 0.18f

        Math3D.setTRS(modelMatrix, x, y + torsoBob, z, bodyPitch, yaw, 0f, 1f, 1f, 1f)

        val enableBlend = alpha < 0.99f
        if (enableBlend) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        }

        // Armor torso (layered obsidian-bronze lamellar)
        if (isGhost) {
            bindPbrMaterial(texWhite, ghostTint!!.first, ghostTint.second, ghostTint.third, 0.3f, 0.2f,
                ghostTint.first * 0.9f, ghostTint.second * 0.85f, ghostTint.third * 0.6f, 1.0f, alpha = alpha)
        } else {
            bindPbrMaterial(texIron, 0.76f, 0.68f, 0.54f, roughness = 0.44f, metalness = 0.72f, rimStrength = 0.55f, alpha = alpha)
        }
        drawChild(meshTorsoHero, 0f, 0.82f, 0f, 0f, 0f, 0f, 1f, 1f, 1f)

        // Gilded chestplate trim & shoulder pauldrons
        if (!isGhost) {
            bindPbrMaterial(texGold, 1f, 0.86f, 0.50f, roughness = 0.30f, metalness = 0.88f, rimStrength = 0.62f, alpha = alpha)
        }
        drawChild(meshPauldron, -0.34f, 1.50f, 0f, 0f, 0f, 0.35f, 0.58f, 0.56f, 0.58f)
        drawChild(meshPauldron, 0.34f, 1.50f, 0f, 0f, 0f, -0.35f, 0.58f, 0.56f, 0.58f)

        // Crimson warrior sash skirt / belt
        if (!isGhost) {
            bindPbrMaterial(texWhite, 0.62f, 0.14f, 0.10f, roughness = 0.82f, metalness = 0.05f, rimStrength = 0.28f, alpha = alpha)
        }
        drawChild(meshLimb, 0f, 0.82f, 0f, 0f, 0f, 0f, 2.0f, 0.32f, 1.6f)

        // Hero Head & Gilded Headband Crown
        if (!isGhost) {
            bindPbrMaterial(texWhite, 0.82f, 0.66f, 0.52f, roughness = 0.62f, metalness = 0f, rimStrength = 0.35f, alpha = alpha)
        }
        drawChild(meshSphere, 0f, 1.88f, 0.03f, 0f, 0f, 0f, 0.165f, 0.19f, 0.175f)
        if (!isGhost) {
            bindPbrMaterial(texGold, 1f, 0.84f, 0.36f, roughness = 0.22f, metalness = 0.94f, emR = 0.28f, emG = 0.18f, emB = 0.04f, alpha = alpha)
        }
        drawChild(meshRing, 0f, 1.98f, 0.02f, 0.1f, 0f, 0f, 0.19f, 0.19f, 0.19f)

        // Twin flowing animated crimson headband ribbons (iconic silhouette!)
        val windWave = sin(sim.worldTime * 5.2f) * 0.22f + (if (sim.playerAction == PlayerAction.RUN) 0.65f else 0.18f)
        if (!isGhost) {
            bindPbrMaterial(texWhite, 0.78f, 0.16f, 0.10f, roughness = 0.8f, metalness = 0f, rimStrength = 0.45f, rimR = 1f, rimG = 0.55f, rimB = 0.25f, alpha = alpha)
        }
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        drawChild(meshRibbon, -0.06f, 1.96f, -0.15f, -0.45f - windWave, 0.15f, 0.18f + sin(sim.worldTime * 4.1f) * 0.14f, 0.95f, 0.92f, 0.95f)
        drawChild(meshRibbon, 0.06f, 1.96f, -0.15f, -0.38f - windWave * 1.1f, -0.18f, -0.16f + cos(sim.worldTime * 4.7f) * 0.14f, 0.82f, 0.78f, 0.82f)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // Articulated Legs
        if (!isGhost) {
            bindPbrMaterial(texIron, 0.42f, 0.36f, 0.32f, roughness = 0.62f, metalness = 0.4f, rimStrength = 0.25f, alpha = alpha)
        }
        drawChild(meshLimb, -0.14f, 0.46f, 0f, walkSwing, 0f, 0f, 0.76f, 0.86f, 0.76f)
        drawChild(meshLimb, 0.14f, 0.46f, 0f, -walkSwing, 0f, 0f, 0.76f, 0.86f, 0.76f)

        // Staff & Right Arm attack animation
        var staffRotX = 0.52f
        var staffRotY = 0.22f
        var staffRotZ = 0.88f
        var staffOffX = 0.38f
        var staffOffY = 1.25f
        var staffOffZ = 0.34f

        if (!isGhost) {
            when (sim.playerAction) {
                PlayerAction.LIGHT_1 -> { staffRotY = -1.6f + p * 3.2f; staffRotZ = 1.48f; staffOffZ = 0.6f }
                PlayerAction.LIGHT_2 -> { staffRotY = 1.6f - p * 3.2f; staffRotZ = 1.38f; staffOffZ = 0.62f }
                PlayerAction.LIGHT_3 -> { staffRotX = p * 6.28f; staffRotZ = 0.9f; staffOffY = 1.42f; staffOffZ = 0.68f }
                PlayerAction.LIGHT_4 -> { staffRotY = p * 5.2f; staffRotZ = 1.52f; staffOffZ = 0.72f }
                PlayerAction.LIGHT_5 -> { staffRotX = -1.1f + p * 3.4f; staffRotZ = 0.08f; staffOffX = 0.1f; staffOffY = 1.65f; staffOffZ = 0.75f }
                PlayerAction.HEAVY_SLAM -> { staffRotX = -1.8f + Math3D.smoothstep(p) * 3.6f; staffRotZ = 0f; staffOffX = 0f; staffOffY = 1.85f; staffOffZ = 0.72f }
                PlayerAction.PILLAR_PERCH -> { staffRotX = 0f; staffRotZ = 0f; staffOffX = 0f; staffOffY = -1.15f; staffOffZ = 0.1f }
                PlayerAction.THRUST_COUNTER -> { staffRotX = 1.57f; staffRotZ = 0f; staffOffX = 0.15f; staffOffY = 1.28f; staffOffZ = 1.15f }
                else -> {}
            }
        }

        // Arms
        drawChild(meshLimb, -0.34f, 1.24f, 0.12f, -walkSwing * 0.7f + 0.35f, 0f, 0.2f, 0.62f, 0.64f, 0.62f)
        drawChild(meshLimb, 0.34f, 1.24f, 0.16f, staffRotX * 0.4f - 0.35f, 0f, -0.2f, 0.62f, 0.64f, 0.62f)

        // Ironwood Sovereign Staff (Blackened forged iron shaft + glowing engraved gold bands)
        if (!isGhost) {
            val focusGlow = sim.focusMeter * 0.24f
            bindPbrMaterial(texIron, 0.48f, 0.44f, 0.40f, roughness = 0.35f, metalness = 0.85f, emR = focusGlow * 0.4f, emG = focusGlow * 0.28f, emB = focusGlow * 0.08f, alpha = alpha)
        }
        val staffScaleY = if (!isGhost && sim.playerAction == PlayerAction.PILLAR_PERCH) 2.2f else 1.0f
        drawChild(meshStaffShaft, staffOffX, staffOffY, staffOffZ, staffRotX, staffRotY, staffRotZ, 1f, staffScaleY, 1f)

        // Glowing engraved gold end-caps
        if (!isGhost) {
            val em = 0.25f + sim.focusMeter * 0.55f
            bindPbrMaterial(texGold, 1f, 0.86f, 0.42f, roughness = 0.2f, metalness = 0.96f, emR = em, emG = em * 0.68f, emB = em * 0.18f, alpha = alpha)
        }
        Math3D.setTRS(childMatrix, staffOffX, staffOffY, staffOffZ, staffRotX, staffRotY, staffRotZ, 1f, staffScaleY, 1f)
        Math3D.multiply(tmpMatrix, modelMatrix, childMatrix)
        Math3D.setTRS(childMatrix, 0f, 1.22f, 0f, 0f, 0f, 0f, 1.15f, 1.0f, 1.15f)
        Math3D.multiply(childMatrix, tmpMatrix, childMatrix)
        drawMeshPbr(meshStaffCap, childMatrix)
        Math3D.setTRS(childMatrix, 0f, -1.22f, 0f, 0f, 0f, 0f, 1.15f, 1.0f, 1.15f)
        Math3D.multiply(childMatrix, tmpMatrix, childMatrix)
        drawMeshPbr(meshStaffCap, childMatrix)

        if (enableBlend) {
            GLES20.glDisable(GLES20.GL_BLEND)
        }
    }

    private fun drawBoss() {
        val t = sim.bossActionTime
        val p = if (sim.bossActionDuration > 0f) Math3D.clamp(t / sim.bossActionDuration, 0f, 1f) else 0f
        val isEnraged = sim.bossPhase == 2
        val hitFlash = sim.bossHitFlash * 0.8f
        val walkSwing = if (sim.bossAction == BossAction.APPROACH || sim.bossAction == BossAction.STRAFE) sin(sim.bossWalkCycle) * 0.45f else 0f
        val bob = if (sim.bossAction == BossAction.DEAD) -1.2f else sin(sim.worldTime * 2.1f) * 0.08f
        val deathPitch = if (sim.bossAction == BossAction.DEAD) Math3D.smoothstep(t / 1.4f) * 1.45f else 0f
        val roarPitch = if (sim.bossAction == BossAction.PHASE2_ROAR) -0.32f * sin(p * PI.toFloat()) else 0f
        val staggerPitch = if (sim.bossAction == BossAction.STAGGERED) 0.35f + sin(sim.worldTime * 12f) * 0.04f else 0f

        Math3D.setTRS(
            modelMatrix,
            sim.bossX, sim.bossY + bob, sim.bossZ,
            deathPitch + roarPitch + staggerPitch,
            sim.bossYaw,
            0f,
            1.15f, 1.15f, 1.15f,
        )

        // Towering Iron-and-Granite Torso with chapter-tinted armor & glowing magma seams
        val biome = sim.activeChapter.biome
        val emBase = if (isEnraged) 0.85f + 0.35f * sin(sim.worldTime * 9f) else 0.14f
        bindPbrMaterial(
            texIron,
            tintR = biome.bossArmorTint.first + hitFlash * 0.6f,
            tintG = biome.bossArmorTint.second + hitFlash * 0.5f,
            tintB = biome.bossArmorTint.third + hitFlash * 0.4f,
            roughness = 0.48f,
            metalness = 0.78f,
            emR = emBase * biome.bossMagmaColor.first + hitFlash * 0.5f,
            emG = emBase * biome.bossMagmaColor.second + hitFlash * 0.4f,
            emB = emBase * biome.bossMagmaColor.third,
            rimStrength = if (isEnraged) 0.95f else 0.52f,
            rimR = if (isEnraged) biome.bossMagmaColor.first else biome.rimColor.first,
            rimG = if (isEnraged) biome.bossMagmaColor.second else biome.rimColor.second,
            rimB = if (isEnraged) biome.bossMagmaColor.third else biome.rimColor.third,
        )
        drawChild(meshTorsoBoss, 0f, 1.15f, 0f, 0f, 0f, 0f, 1f, 1f, 1f)

        // Glowing magma core medallion in chest
        bindPbrMaterial(
            texGold, 1f, 0.55f, 0.15f, roughness = 0.2f, metalness = 0.2f,
            emR = if (isEnraged) 2.2f else 0.75f,
            emG = if (isEnraged) 0.68f else 0.28f,
            emB = 0.08f,
        )
        drawChild(meshSphere, 0f, 2.38f, 0.72f, 0f, 0f, 0f, 0.28f, 0.26f, 0.18f)

        // Spiked antique bronze pauldrons
        bindPbrMaterial(texGold, 0.85f, 0.66f, 0.38f, roughness = 0.34f, metalness = 0.88f, rimStrength = 0.65f)
        drawChild(meshPauldron, -0.98f, 2.65f, 0f, 0f, 0f, 0.45f, 1.25f, 1.22f, 1.25f)
        drawChild(meshPauldron, 0.98f, 2.65f, 0f, 0f, 0f, -0.45f, 1.25f, 1.22f, 1.25f)

        // Boss Head + Curved Obsidian/Gold Bull Horns (CatmullRom TubeGeometry)
        bindPbrMaterial(texIron, 0.48f, 0.44f, 0.42f, roughness = 0.4f, metalness = 0.82f, rimStrength = 0.55f)
        drawChild(meshSphere, 0f, 3.38f, 0.14f, 0f, 0f, 0f, 0.42f, 0.48f, 0.44f)
        bindPbrMaterial(texGold, 0.92f, 0.74f, 0.38f, roughness = 0.28f, metalness = 0.92f, emR = if (isEnraged) 0.45f else 0.05f, emG = if (isEnraged) 0.16f else 0.02f, emB = 0f)
        drawChild(meshBossHornL, -0.26f, 3.55f, 0.18f, -0.15f, 0f, 0.1f, 1f, 1f, 1f)
        drawChild(meshBossHornR, 0.26f, 3.55f, 0.18f, -0.15f, 0f, -0.1f, 1f, 1f, 1f)

        // Burning Obsidian Eyes
        val eyeGlow = if (isEnraged) 3.2f else 1.8f
        bindPbrMaterial(texWhite, 1f, 0.65f, 0.2f, 0.1f, 0f, eyeGlow, eyeGlow * 0.42f, 0.08f)
        drawChild(meshSphere, -0.15f, 3.44f, 0.50f, 0f, 0f, 0f, 0.068f, 0.048f, 0.05f)
        drawChild(meshSphere, 0.15f, 3.44f, 0.50f, 0f, 0f, 0f, 0.068f, 0.048f, 0.05f)

        // Hanging tattered war banner loincloth
        bindPbrMaterial(texWhite, 0.36f, 0.11f, 0.09f, roughness = 0.85f, metalness = 0f)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        drawChild(meshRibbon, 0f, 1.35f, 0.52f, -0.15f + sin(sim.worldTime * 3.1f) * 0.1f, 0f, 0f, 3.2f, 0.85f, 1f)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // Massive Boss Legs
        bindPbrMaterial(texStone, 0.55f, 0.52f, 0.48f, roughness = 0.72f, metalness = 0.35f)
        drawChild(meshLimb, -0.44f, 0.68f, 0f, walkSwing, 0f, 0f, 2.25f, 1.35f, 2.25f)
        drawChild(meshLimb, 0.44f, 0.68f, 0f, -walkSwing, 0f, 0f, 2.25f, 1.35f, 2.25f)

        // Weapon wind-up & swing kinematics
        var armPitch = -0.35f
        var armYaw = 0f
        when (sim.bossAction) {
            BossAction.SWEEP_WIDE -> {
                armPitch = -0.2f
                armYaw = if (p < 0.45f) -1.35f else Math3D.lerp(-1.35f, 1.65f, Math3D.smoothstep((p - 0.45f) / 0.25f))
            }
            BossAction.OVERHEAD_SLAM, BossAction.SHOCKWAVE_SLAM, BossAction.LEAP_SMASH -> {
                armPitch = if (p < 0.52f) -2.1f else Math3D.lerp(-2.1f, 0.85f, Math3D.smoothstep((p - 0.52f) / 0.16f))
            }
            BossAction.COMBO_DOUBLE, BossAction.FRENZY_TRIPLE -> {
                armPitch = -0.4f + sin(p * PI.toFloat() * 4f) * 0.8f
                armYaw = sin(p * PI.toFloat() * 3f) * 1.4f
            }
            BossAction.PHASE2_ROAR -> { armPitch = -1.6f; armYaw = -0.6f }
            else -> {}
        }

        // Boss Arms
        bindPbrMaterial(texIron, 0.56f, 0.50f, 0.46f, roughness = 0.48f, metalness = 0.72f)
        drawChild(meshLimb, -1.05f, 2.02f, 0.24f, -0.3f, 0f, 0.28f, 1.65f, 1.32f, 1.65f)
        drawChild(meshLimb, 1.05f, 2.02f, 0.35f, armPitch * 0.65f, armYaw * 0.5f, -0.22f, 1.65f, 1.32f, 1.65f)

        // Colossal Halberd-Mace War Greatclub with telegraphed weapon glint!
        val glint = sim.bossWeaponGlint
        Math3D.setTRS(childMatrix, 1.15f, 2.15f, 0.45f, armPitch + 1.35f, armYaw, -0.15f, 1f, 1f, 1f)
        Math3D.multiply(tmpMatrix, modelMatrix, childMatrix)

        bindPbrMaterial(texIron, 0.44f, 0.40f, 0.38f, roughness = 0.36f, metalness = 0.88f)
        Math3D.setTRS(childMatrix, 0f, 1.3f, 0f, 0f, 0f, 0f, 1.8f, 1.45f, 1.8f)
        Math3D.multiply(childMatrix, tmpMatrix, childMatrix)
        drawMeshPbr(meshStaffShaft, childMatrix)

        bindPbrMaterial(
            texGold, 0.92f, 0.70f, 0.36f, roughness = 0.28f, metalness = 0.86f,
            emR = glint * 2.4f + (if (isEnraged) 0.55f else 0.08f),
            emG = glint * 1.4f + (if (isEnraged) 0.18f else 0.02f),
            emB = glint * 0.38f,
        )
        Math3D.setTRS(childMatrix, 0f, 2.25f, 0f, 0f, 0f, 0f, 1.12f, 1.05f, 1.12f)
        Math3D.multiply(childMatrix, tmpMatrix, childMatrix)
        drawMeshPbr(meshBossClub, childMatrix)
    }

    private fun drawChild(
        mesh: GpuMesh,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float,
    ) {
        Math3D.setTRS(childMatrix, tx, ty, tz, rx, ry, rz, sx, sy, sz)
        Math3D.multiply(tmpMatrix, modelMatrix, childMatrix)
        drawMeshPbr(mesh, tmpMatrix)
    }

    private fun drawTransparentEffects() {
        GLES20.glUseProgram(unlit.id)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(unlit.uTexture, 0)
        GLES20.glUniform1f(unlit.uFogMix, 0f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // 1. Contact AO Shadows (alpha blend dark radial discs under characters, pillars, braziers, shrine)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGlow)
        drawUnlitDisc(sim.playerX, 0.03f, sim.playerZ, (1.1f - sim.playerY * 0.12f).coerceIn(0.45f, 1.15f), 0f, 0f, 0f, 0.62f)
        drawUnlitDisc(sim.bossX, 0.03f, sim.bossZ, (2.5f - sim.bossY * 0.18f).coerceIn(0.9f, 2.5f), 0f, 0f, 0f, 0.70f)
        drawUnlitDisc(GameSimulation.SHRINE_X, 0.03f, GameSimulation.SHRINE_Z, 1.55f, 0f, 0f, 0f, 0.58f)
        for (bp in brazierPositions) {
            drawUnlitDisc(bp.x, 0.03f, bp.z, 1.05f, 0f, 0f, 0f, 0.52f)
        }
        for (p in pillarPlacements) {
            drawUnlitDisc(p.x, 0.03f, p.z, 2.0f, 0f, 0f, 0f, 0.55f)
        }

        // 2. Additive Emissive Bloom Layer
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        // Shrine golden rune halo on ground
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texRune)
        val shrinePulse = 0.55f + 0.18f * sin(sim.worldTime * 3.0f)
        drawUnlitDisc(GameSimulation.SHRINE_X, 0.05f, GameSimulation.SHRINE_Z, 2.35f, 1f, 0.80f, 0.28f, shrinePulse, rotY = sim.worldTime * 0.35f)

        // Immobilize Golden Rune Circle under Boss!
        if (sim.bossImmobilizeTimer > 0f) {
            val alpha = Math3D.clamp(sim.bossImmobilizeTimer * 1.2f, 0f, 0.95f)
            drawUnlitDisc(sim.bossX, 0.08f, sim.bossZ, 3.85f, 1.0f, 0.84f, 0.24f, alpha, rotY = -sim.worldTime * 1.4f)
            drawUnlitDisc(sim.bossX, 2.2f, sim.bossZ, 2.65f, 1.0f, 0.88f, 0.32f, alpha * 0.55f, rotY = sim.worldTime * 2.1f)
        }

        // Expanding Ground Shockwave Rings
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWhite)
        for (sw in sim.shockwaves) {
            if (!sw.active) continue
            Math3D.setTRS(modelMatrix, sw.x, 0.09f, sw.z, 0f, 0f, 0f, sw.radius, 1f, sw.radius)
            Math3D.multiply(mvpMatrix, vpMatrix, modelMatrix)
            GLES20.glUniformMatrix4fv(unlit.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlit.uColor, sw.r, sw.g, sw.b, sw.alpha * 0.92f)
            meshRing.draw(unlit.aPosition, -1, unlit.aTexCoord)
        }

        // Sweeping Golden / Jade Staff Motion Trail Arc
        if (sim.weaponTrail.alpha > 0.03f) {
            val wt = sim.weaponTrail
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGlow)
            Math3D.setTRS(modelMatrix, wt.x, wt.y, wt.z, wt.pitch, wt.yaw, wt.roll, wt.scale, 1f, wt.scale)
            Math3D.multiply(mvpMatrix, vpMatrix, modelMatrix)
            GLES20.glUniformMatrix4fv(unlit.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlit.uColor, wt.r, wt.g, wt.b, wt.alpha)
            meshTrailArc.draw(unlit.aPosition, -1, unlit.aTexCoord)
        }

        // Brazier Flickering Flame Sprites + Boss Enrage Aura / Weapon Glint Star
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGlow)
        for ((idx, bp) in brazierPositions.withIndex()) {
            val flicker = 0.85f + 0.25f * sin(sim.worldTime * 14f + idx * 1.9f)
            drawBillboard(bp.x, 1.85f + flicker * 0.14f, bp.z, 1.15f * flicker, 1.55f * flicker, 1.0f, 0.56f, 0.16f, 0.88f)
            drawBillboard(bp.x, 1.72f, bp.z, 0.58f * flicker, 0.85f * flicker, 1.0f, 0.92f, 0.52f, 0.95f)
        }

        // Boss weapon telegraph glint flash so Perfect Dodge reads unmistakably!
        if (sim.bossWeaponGlint > 0.1f) {
            val gx = sim.bossX + sin(sim.bossYaw) * 1.9f
            val gz = sim.bossZ + cos(sim.bossYaw) * 1.9f
            val s = 1.4f + sim.bossWeaponGlint * 2.2f
            drawBillboard(gx, sim.bossY + 3.2f, gz, s, s, 1.0f, 0.84f, 0.36f, sim.bossWeaponGlint * 0.92f)
        }

        // Boss Phase 2 enraged aura ember glow
        if (sim.bossPhase == 2 && sim.bossAction != BossAction.DEAD) {
            val pulse = 0.55f + 0.2f * sin(sim.worldTime * 7f)
            drawBillboard(sim.bossX, sim.bossY + 2.3f, sim.bossZ, 5.2f * pulse, 5.6f * pulse, 1.0f, 0.34f, 0.08f, 0.32f)
        }

        // Dynamic combat sparks & floating embers
        val maxAmbient = if (sim.quality == GraphicsQuality.HIGH) sim.ambientParticles.size else sim.ambientParticles.size / 2
        for (i in 0 until maxAmbient) {
            val pt = sim.ambientParticles[i]
            if (pt.kind == 0) {
                drawBillboard(pt.x, pt.y, pt.z, pt.size * 1.8f, pt.size * 1.8f, pt.r, pt.g, pt.b, 0.72f)
            }
        }
        for (pt in sim.particles) {
            if (pt.kind == 0) {
                val a = Math3D.clamp(pt.life / pt.maxLife, 0f, 1f)
                drawBillboard(pt.x, pt.y, pt.z, pt.size * (1.2f + a), pt.size * (1.2f + a), pt.r, pt.g, pt.b, a * 0.95f)
            }
        }

        // Volumetric God-Ray Sunbeams (High quality renders all, Balanced renders 2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGodRay)
        val rayCount = if (sim.quality == GraphicsQuality.HIGH) godRayPlacements.size else 2
        for (i in 0 until rayCount) {
            val gr = godRayPlacements[i]
            val shimmer = 0.16f + 0.04f * sin(sim.worldTime * 0.7f + i * 1.3f)
            Math3D.setTRS(modelMatrix, gr.x, gr.y, gr.z, 0f, sim.camYaw * 0.35f, gr.rotZ, gr.w, gr.h, 1f)
            Math3D.multiply(mvpMatrix, vpMatrix, modelMatrix)
            GLES20.glUniformMatrix4fv(unlit.uMVP, 1, false, mvpMatrix, 0)
            val grCol = sim.activeChapter.biome.godRayColor
            GLES20.glUniform4f(unlit.uColor, grCol.first, grCol.second, grCol.third, shimmer)
            meshGodRayQuad.draw(unlit.aPosition, -1, unlit.aTexCoord)
        }

        // Alpha-blended swirling autumn leaves & footstep dust
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWhite)
        for (i in 0 until maxAmbient) {
            val pt = sim.ambientParticles[i]
            if (pt.kind == 1) {
                Math3D.setTRS(modelMatrix, pt.x, pt.y, pt.z, pt.rot, pt.rot * 0.8f, pt.rot * 0.5f, pt.size, pt.size * 0.55f, pt.size)
                Math3D.multiply(mvpMatrix, vpMatrix, modelMatrix)
                GLES20.glUniformMatrix4fv(unlit.uMVP, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(unlit.uColor, pt.r, pt.g, pt.b, 0.90f)
                meshQuad.draw(unlit.aPosition, -1, unlit.aTexCoord)
            }
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGlow)
        for (pt in sim.particles) {
            if (pt.kind == 2) {
                val a = Math3D.clamp(pt.life / pt.maxLife, 0f, 1f)
                drawBillboard(pt.x, pt.y, pt.z, pt.size * 2.2f, pt.size * 2.2f, pt.r, pt.g, pt.b, a * 0.42f)
            }
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawUnlitDisc(
        x: Float, y: Float, z: Float, radius: Float,
        r: Float, g: Float, b: Float, a: Float,
        rotY: Float = 0f,
    ) {
        Math3D.setTRS(modelMatrix, x, y, z, 0f, rotY, 0f, radius, 1f, radius)
        Math3D.multiply(mvpMatrix, vpMatrix, modelMatrix)
        GLES20.glUniformMatrix4fv(unlit.uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlit.uColor, r, g, b, a)
        meshDiscUnit.draw(unlit.aPosition, -1, unlit.aTexCoord)
    }

    private fun drawBillboard(
        x: Float, y: Float, z: Float,
        w: Float, h: Float,
        r: Float, g: Float, b: Float, a: Float,
    ) {
        // Align billboard face cleanly with camera yaw/pitch
        Math3D.setTRS(modelMatrix, x, y, z, 0f, sim.camYaw, 0f, w, h, 1f)
        Math3D.multiply(mvpMatrix, vpMatrix, modelMatrix)
        GLES20.glUniformMatrix4fv(unlit.uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlit.uColor, r, g, b, a)
        meshQuad.draw(unlit.aPosition, -1, unlit.aTexCoord)
    }
}
