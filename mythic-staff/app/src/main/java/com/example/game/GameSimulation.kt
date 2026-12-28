package com.example.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var size: Float = 0.2f,
    var r: Float = 1f,
    var g: Float = 0.7f,
    var b: Float = 0.2f,
    var kind: Int = 0, // 0 = spark/ember glow, 1 = autumn leaf, 2 = dust/mist, 3 = rune mote
    var rot: Float = 0f,
)

class Shockwave(
    var x: Float = 0f,
    var z: Float = 0f,
    var radius: Float = 0.5f,
    var maxRadius: Float = 12f,
    var speed: Float = 11f,
    var alpha: Float = 0f,
    var active: Boolean = false,
    var isBossAttack: Boolean = false,
    var hasHitPlayer: Boolean = false,
    var r: Float = 1f,
    var g: Float = 0.72f,
    var b: Float = 0.25f,
)

class GhostClone(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var yaw: Float = 0f,
    var alpha: Float = 0f,
    var isMistDecoy: Boolean = false,
    var life: Float = 0f,
    var maxLife: Float = 0.8f,
)

class WeaponTrailEffect(
    var x: Float = 0f,
    var y: Float = 1.2f,
    var z: Float = 0f,
    var yaw: Float = 0f,
    var pitch: Float = 0f,
    var roll: Float = 0f,
    var scale: Float = 1f,
    var alpha: Float = 0f,
    var r: Float = 1f,
    var g: Float = 0.78f,
    var b: Float = 0.26f,
)

private class FloatingDamageInternal(
    val id: Int,
    val amount: Int,
    val isCrit: Boolean,
    val isPlayerDamage: Boolean,
    var wx: Float,
    var wy: Float,
    var wz: Float,
    var life: Float,
    val maxLife: Float = 1.05f,
)

/**
 * Pure simulation engine for Mythic Staff Chronicles.
 * Thread-safe communication with Compose UI via atomic snapshots & synchronized input queue.
 */
class GameSimulation(
    private val audio: AudioEngine,
    private val haptics: HapticManager,
) {
    companion object {
        const val ARENA_RADIUS = 16.5f
        const val SHRINE_X = 0f
        const val SHRINE_Z = 14.0f
    }

    @Volatile var phase: GamePhase = GamePhase.TITLE
    @Volatile var quality: GraphicsQuality = GraphicsQuality.HIGH

    // Global time & cinematic timers
    var worldTime = 0f
    var hitStopTimer = 0f
    var slowMoTimer = 0f
    var slowMoScale = 1f
    var cameraShake = 0f
    var cameraPunch = 0f
    var perfectDodgeFlash = 0f
    var damageVignette = 0f

    // Player state
    var playerX = 0f
    var playerY = 0f
    var playerZ = 8.5f
    var playerYaw = PI.toFloat() // Facing north (-Z) toward Boss
    var playerHp = 120f
    val playerMaxHp = 120f
    var playerHpTrail = 120f
    var playerStamina = 100f
    val playerMaxStamina = 100f
    var staminaRegenDelay = 0f
    var playerMana = 100f
    val playerMaxMana = 100f
    var focusMeter = 0.65f // 0..3f (starts with partial golden glow so player sees ring alive)
    var gourdSips = 4
    val maxGourdSips = 4
    var stance = Stance.SMASH

    var playerAction = PlayerAction.IDLE
    var playerActionTime = 0f
    var playerActionDuration = 0f
    var playerHitDealt = false
    var playerInvulnTimer = 0f
    var comboStep = 0
    var comboBufferTimer = 0f
    var queuedLight = false
    var queuedHeavy = false
    var queuedDodge = false
    var heavyConsumedOrbs = 0
    var walkCycle = 0f
    var dodgeDirX = 0f
    var dodgeDirZ = -1f
    var runVelX = 0f
    var runVelZ = 0f
    var isPlayerAttacking = false

    // Spells
    var immobilizeCooldown = 0f
    val immobilizeMaxCooldown = 9f
    var cloudStepCooldown = 0f
    val cloudStepMaxCooldown = 7.5f
    var cloudStepStealthTimer = 0f

    // Storyline & Chapter Progression
    @Volatile var storyStore: StoryProgressStore? = null
    var chapterIndex: Int = 0
    val activeChapter: ChapterDef get() = ChapterRegistry.getChapter(chapterIndex)
    var collectedRelics: Set<Int> = emptySet()
    var unlockedChapters: Int = 1
    var activeCutscene: CutsceneDef? = null
    var cutsceneSlideIndex: Int = 0
    var cutsceneTimer: Float = 0f
    var cutsceneReturnPhase: GamePhase = GamePhase.PLAYING
    var showChapterSelect: Boolean = false
    var pendingOutroAfterVictory: Boolean = false
    var victoryOutroDelay: Float = 0f

    // Boss state (scales smoothly per Chapter)
    var bossX = 0f
    var bossY = 0f
    var bossZ = -6.2f
    var bossYaw = 0f // Facing south (+Z) toward Player
    var bossMaxHp = 1000f
    var bossHp = 1000f
    var bossHpTrail = 1000f
    var bossPoise = 100f
    val bossMaxPoise = 100f
    var bossPhase = 1
    var bossPhase2Triggered = false
    var bossAction = BossAction.IDLE
    var bossActionTime = 0f
    var bossActionDuration = 1.0f
    var bossIdleCooldown = 1.1f
    var bossHitCount = 0
    var bossHitWindowOpen = false
    var bossWeaponGlint = 0f // Strong bright glint right before strike for Perfect Dodge telegraphing
    var bossImmobilizeTimer = 0f
    var bossWalkCycle = 0f
    var bossEnrageAura = 0f
    var bossShockwaveEmitted = false
    var bossSubHitMask = 0
    var bossStrafeSign = 1f
    var bossAggro = true
    var bossHitFlash = 0f

    // Camera state (smooth over-the-shoulder orbit + Target Lock-On)
    var isLockedOn = true
    var camYaw = 0f // Angle behind player (0 => camera at +Z looking -Z)
    var camPitch = 0.24f
    var camX = 0f
    var camY = 3.8f
    var camZ = 15.2f
    var lookX = 0f
    var lookY = 1.9f
    var lookZ = 0f
    var titleOrbitAngle = 0.45f
    val vpMatrix = FloatArray(16)

    // Banners
    var bannerType = BannerType.NONE
    var bannerTimer = 0f
    var bannerDuration = 1.8f

    // Input (volatile from UI thread)
    @Volatile var moveInputX = 0f
    @Volatile var moveInputY = 0f
    @Volatile var pendingCamDeltaX = 0f
    @Volatile var pendingCamDeltaY = 0f
    @Volatile var btnLightPressed = false
    @Volatile var btnHeavyPressed = false
    @Volatile var btnDodgePressed = false
    @Volatile var btnImmobilizePressed = false
    @Volatile var btnCloudStepPressed = false
    @Volatile var btnGourdPressed = false
    @Volatile var btnLockPressed = false
    @Volatile var btnShrinePressed = false
    @Volatile var requestedStance: Stance? = null

    // Dynamic VFX pools
    val particles = ArrayList<Particle>(260)
    val ambientParticles = ArrayList<Particle>(120)
    val shockwaves = Array(8) { Shockwave() }
    val ghostClones = Array(6) { GhostClone() }
    val weaponTrail = WeaponTrailEffect()
    private val floatingDamages = ArrayList<FloatingDamageInternal>(16)
    private var nextDamageId = 1
    private val projTmp = FloatArray(2)
    private val rng = Random(2026)

    // FPS tracking
    private var fpsAccum = 0f
    private var fpsFrames = 0
    var currentFps = 60

    // Snapshot listener
    var onSnapshot: ((HudSnapshot) -> Unit)? = null
    private var snapshotAccum = 0f

    init {
        initAmbientWorldParticles()
    }

    private fun initAmbientWorldParticles() {
        ambientParticles.clear()
        for (i in 0 until 110) {
            val isLeaf = i < 42
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val radius = 1.5f + rng.nextFloat() * 19f
            ambientParticles.add(
                Particle(
                    x = cos(angle) * radius,
                    y = 0.5f + rng.nextFloat() * 11f,
                    z = sin(angle) * radius,
                    vx = (rng.nextFloat() - 0.5f) * (if (isLeaf) 1.3f else 0.35f),
                    vy = if (isLeaf) -(0.45f + rng.nextFloat() * 0.55f) else (0.18f + rng.nextFloat() * 0.32f),
                    vz = (rng.nextFloat() - 0.5f) * (if (isLeaf) 1.2f else 0.35f),
                    life = rng.nextFloat() * 10f,
                    maxLife = 10f,
                    size = if (isLeaf) 0.16f + rng.nextFloat() * 0.10f else 0.09f + rng.nextFloat() * 0.09f,
                    r = if (isLeaf) 0.88f + rng.nextFloat() * 0.12f else 1.0f,
                    g = if (isLeaf) 0.44f + rng.nextFloat() * 0.34f else 0.68f + rng.nextFloat() * 0.25f,
                    b = if (isLeaf) 0.14f + rng.nextFloat() * 0.12f else 0.22f + rng.nextFloat() * 0.18f,
                    kind = if (isLeaf) 1 else 0,
                    rot = rng.nextFloat() * 6.28f,
                ),
            )
        }
    }

    fun attachStoryStore(store: StoryProgressStore) {
        storyStore = store
        collectedRelics = store.getCollectedRelics()
        unlockedChapters = store.unlockedChapters
        chapterIndex = store.lastChapterIndex
        emitSnapshot(force = true)
    }

    fun startGame() {
        showChapterSelect = false
        val seenPrologue = storyStore?.prologueSeen ?: false
        if (!seenPrologue) {
            // Launch iconic Prologue Cutscene -> transitions cleanly into Chapter 1
            chapterIndex = 0
            resetMatch()
            playCutscene(ChapterRegistry.prologueCutscene, afterPhase = GamePhase.PLAYING, markPrologueSeen = true)
            audio.playVictoryDrum()
        } else {
            startChapter(chapterIndex, showIntro = true)
        }
    }

    fun replayPrologue() {
        showChapterSelect = false
        resetMatch()
        playCutscene(ChapterRegistry.prologueCutscene, afterPhase = GamePhase.PLAYING, markPrologueSeen = true)
        audio.playVictoryDrum()
    }

    fun startChapter(index: Int, showIntro: Boolean = true) {
        chapterIndex = index.coerceIn(0, ChapterRegistry.chapters.lastIndex)
        storyStore?.lastChapterIndex = chapterIndex
        showChapterSelect = false
        resetMatch()
        audio.playVictoryDrum()
        if (showIntro) {
            playCutscene(activeChapter.introCutscene, afterPhase = GamePhase.PLAYING)
        } else {
            phase = GamePhase.PLAYING
            emitSnapshot(force = true)
        }
    }

    fun startNextChapter() {
        val next = (chapterIndex + 1).coerceAtMost(ChapterRegistry.chapters.lastIndex)
        startChapter(next, showIntro = true)
    }

    fun openChapterSelect(open: Boolean) {
        showChapterSelect = open
        if (open && phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
        }
        emitSnapshot(force = true)
    }

    private fun playCutscene(def: CutsceneDef, afterPhase: GamePhase, markPrologueSeen: Boolean = false) {
        activeCutscene = def
        cutsceneSlideIndex = 0
        cutsceneTimer = def.slides.firstOrNull()?.durationSec ?: 4.0f
        cutsceneReturnPhase = afterPhase
        phase = GamePhase.CUTSCENE
        if (markPrologueSeen) {
            storyStore?.prologueSeen = true
        }
        emitSnapshot(force = true)
    }

    fun advanceCutscene() {
        val cs = activeCutscene ?: return
        if (cutsceneSlideIndex + 1 < cs.slides.size) {
            cutsceneSlideIndex++
            cutsceneTimer = cs.slides[cutsceneSlideIndex].durationSec
            audio.playStanceSwitch()
            emitSnapshot(force = true)
        } else {
            finishActiveCutscene(cs)
        }
    }

    fun skipCutscene() {
        val cs = activeCutscene ?: return
        finishActiveCutscene(cs)
    }

    private fun finishActiveCutscene(cs: CutsceneDef) {
        activeCutscene = null
        cutsceneSlideIndex = 0
        cutsceneTimer = 0f

        cs.grantsRelicId?.let { relicId ->
            storyStore?.addRelic(relicId)
            collectedRelics = collectedRelics + relicId
            val nextUnlock = (chapterIndex + 2).coerceAtMost(ChapterRegistry.chapters.size)
            if (nextUnlock > unlockedChapters) {
                unlockedChapters = nextUnlock
                storyStore?.unlockedChapters = unlockedChapters
            }
        }

        if (cs.isPrologue) {
            // Immediately transition from Prologue into Chapter 1 playable intro beat
            playCutscene(activeChapter.introCutscene, afterPhase = GamePhase.PLAYING)
        } else if (cs.isPhase2Cutaway) {
            phase = GamePhase.PLAYING
            audio.playBossRoar()
            emitSnapshot(force = true)
        } else {
            phase = cutsceneReturnPhase
            emitSnapshot(force = true)
        }
    }

    fun togglePause() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            emitSnapshot(force = true)
        } else if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
            emitSnapshot(force = true)
        }
    }

    fun setGraphicsQuality(q: GraphicsQuality) {
        quality = q
        emitSnapshot(force = true)
    }

    fun toggleMute() {
        audio.isMuted = !audio.isMuted
        emitSnapshot(force = true)
    }

    fun resetMatch() {
        playerX = 0f; playerY = 0f; playerZ = 8.6f
        playerYaw = PI.toFloat()
        playerHp = playerMaxHp; playerHpTrail = playerMaxHp
        playerStamina = playerMaxStamina; playerMana = playerMaxMana
        focusMeter = 0.8f
        gourdSips = maxGourdSips
        stance = Stance.SMASH
        playerAction = PlayerAction.IDLE
        playerActionTime = 0f; playerActionDuration = 0f
        playerInvulnTimer = 0f
        comboStep = 0; comboBufferTimer = 0f
        queuedLight = false; queuedHeavy = false; queuedDodge = false
        immobilizeCooldown = 0f; cloudStepCooldown = 0f; cloudStepStealthTimer = 0f
        isLockedOn = true
        camYaw = 0f; camPitch = 0.22f

        bossX = 0f; bossY = 0f; bossZ = -6.2f
        bossYaw = 0f
        bossMaxHp = activeChapter.bossHp
        bossHp = bossMaxHp; bossHpTrail = bossMaxHp
        pendingOutroAfterVictory = false
        victoryOutroDelay = 0f
        bossPoise = bossMaxPoise
        bossPhase = 1; bossPhase2Triggered = false
        bossAction = BossAction.APPROACH
        bossActionTime = 0f; bossActionDuration = 1.4f
        bossIdleCooldown = 0.9f
        bossWeaponGlint = 0f
        bossImmobilizeTimer = 0f
        bossEnrageAura = 0f
        bossHitFlash = 0f
        bossShockwaveEmitted = false

        hitStopTimer = 0f; slowMoTimer = 0f; slowMoScale = 1f
        cameraShake = 0f; cameraPunch = 0f
        perfectDodgeFlash = 0f; damageVignette = 0f
        bannerType = BannerType.NONE; bannerTimer = 0f
        particles.clear()
        floatingDamages.clear()
        shockwaves.forEach { it.active = false }
        ghostClones.forEach { it.alpha = 0f }
        weaponTrail.alpha = 0f
        emitSnapshot(force = true)
    }

    fun step(rawDt: Float) {
        val dtClamped = rawDt.coerceIn(0.001f, 0.05f)
        fpsAccum += dtClamped
        fpsFrames++
        if (fpsAccum >= 0.45f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
            fpsAccum = 0f
            fpsFrames = 0
        }

        if (phase == GamePhase.PAUSED) {
            return
        }

        // Handle slow-motion (Perfect Dodge / final victory blow)
        if (slowMoTimer > 0f) {
            slowMoTimer = (slowMoTimer - dtClamped).coerceAtLeast(0f)
            if (slowMoTimer <= 0f) slowMoScale = 1f
        }

        // Hit-stop micro freeze on heavy impacts
        if (hitStopTimer > 0f) {
            hitStopTimer = (hitStopTimer - dtClamped).coerceAtLeast(0f)
            cameraShake = (cameraShake - dtClamped * 1.4f).coerceAtLeast(0f)
            return
        }

        val dt = dtClamped * slowMoScale
        worldTime += dt

        updateAmbientParticles(dt)
        updateDynamicParticles(dt)
        updateShockwaves(dt)
        updateGhosts(dt)
        updateFloatingDamages(dtClamped)

        // Decay screen feedback flashes
        perfectDodgeFlash = (perfectDodgeFlash - dtClamped * 2.4f).coerceAtLeast(0f)
        damageVignette = (damageVignette - dtClamped * 1.8f).coerceAtLeast(0f)
        cameraShake = (cameraShake - dtClamped * 2.8f).coerceAtLeast(0f)
        cameraPunch = (cameraPunch - dtClamped * 5.0f).coerceAtLeast(0f)
        weaponTrail.alpha = (weaponTrail.alpha - dtClamped * 4.5f).coerceAtLeast(0f)
        bossHitFlash = (bossHitFlash - dtClamped * 5.0f).coerceAtLeast(0f)

        if (bannerTimer > 0f) {
            bannerTimer = (bannerTimer - dtClamped).coerceAtLeast(0f)
            if (bannerTimer <= 0f && phase == GamePhase.PLAYING) {
                bannerType = BannerType.NONE
            }
        }

        if (phase == GamePhase.TITLE) {
            // Sweeping atmospheric hero/boss arena turntable on the live Title screen
            titleOrbitAngle += dt * 0.14f
            camX = sin(titleOrbitAngle) * 14.2f
            camZ = cos(titleOrbitAngle) * 14.2f + 1.5f
            camY = 4.6f + sin(worldTime * 0.35f) * 0.45f
            lookX = 0f; lookY = 2.4f; lookZ = -1.2f
            playerYaw = PI.toFloat()
            bossYaw = atan2(playerX - bossX, playerZ - bossZ)
            bossEnrageAura = 0.25f + 0.15f * sin(worldTime * 2f)
            return
        }

        // Smooth delayed damage bar trails
        playerHpTrail += (playerHp - playerHpTrail) * Math3D.clamp(dtClamped * 3.8f, 0f, 1f)
        bossHpTrail += (bossHp - bossHpTrail) * Math3D.clamp(dtClamped * 3.2f, 0f, 1f)

        if (phase == GamePhase.CUTSCENE) {
            // Cinematic sweeping camera during Prologue / Boss Intro / Phase 2 / Finale cutscenes
            titleOrbitAngle += dt * 0.20f
            val isPhase2Cut = activeCutscene?.isPhase2Cutaway == true
            val orbitR = if (isPhase2Cut) 9.8f else 13.8f
            val focusX = if (isPhase2Cut) bossX else 0f
            val focusZ = if (isPhase2Cut) bossZ else -1.5f
            camX = focusX + sin(titleOrbitAngle) * orbitR
            camZ = focusZ + cos(titleOrbitAngle) * orbitR
            camY = (if (isPhase2Cut) 3.4f else 5.2f) + sin(worldTime * 0.5f) * 0.4f
            lookX = focusX; lookY = if (isPhase2Cut) 2.5f else 2.2f; lookZ = focusZ
            bossEnrageAura = if (isPhase2Cut || bossPhase == 2) 0.9f else 0.25f

            cutsceneTimer -= dtClamped
            if (cutsceneTimer <= 0f) {
                advanceCutscene()
            }
            return
        }

        if (phase == GamePhase.PLAYING) {
            consumeButtons()
            updatePlayer(dt)
            updateBoss(dt)
        } else if (phase == GamePhase.VICTORY || phase == GamePhase.DEFEAT) {
            // Slow heroic orbiting aftermath
            titleOrbitAngle += dtClamped * 0.22f
            camX = playerX + sin(titleOrbitAngle) * 9.5f
            camZ = playerZ + cos(titleOrbitAngle) * 9.5f
            camY = 3.2f
            lookX = playerX * 0.6f + bossX * 0.4f
            lookY = 1.8f
            lookZ = playerZ * 0.6f + bossZ * 0.4f
            if (pendingOutroAfterVictory) {
                victoryOutroDelay -= dtClamped
                if (victoryOutroDelay <= 0f) {
                    pendingOutroAfterVictory = false
                    playCutscene(activeChapter.outroCutscene, afterPhase = GamePhase.VICTORY)
                    return
                }
            }
        }

        if (phase == GamePhase.PLAYING) {
            updateCamera(dtClamped)
        }

        snapshotAccum += dtClamped
        if (snapshotAccum >= 0.045f) {
            snapshotAccum = 0f
            emitSnapshot(force = false)
        }
    }

    private fun consumeButtons() {
        requestedStance?.let { next ->
            if (next != stance) {
                stance = next
                audio.playStanceSwitch()
                haptics.trigger(HapticCue.STANCE_SWITCH)
                spawnRingBurst(playerX, 1.1f, playerZ, 12,
                    r = when (next) { Stance.SMASH -> 1f; Stance.PILLAR -> 0.85f; Stance.THRUST -> 0.4f },
                    g = when (next) { Stance.SMASH -> 0.78f; Stance.PILLAR -> 0.68f; Stance.THRUST -> 0.88f },
                    b = when (next) { Stance.SMASH -> 0.28f; Stance.PILLAR -> 0.35f; Stance.THRUST -> 0.76f },
                )
            }
            requestedStance = null
        }

        if (btnLockPressed) {
            btnLockPressed = false
            isLockedOn = !isLockedOn
            audio.playStanceSwitch()
        }

        if (btnShrinePressed) {
            btnShrinePressed = false
            if (isNearShrine() && playerAction != PlayerAction.DEAD) {
                gourdSips = maxGourdSips
                playerHp = playerMaxHp
                playerStamina = playerMaxStamina
                playerMana = playerMaxMana
                showBanner(BannerType.SHRINE_RESTED, 1.7f)
                storyStore?.lastChapterIndex = chapterIndex
                audio.playImmobilize()
                haptics.trigger(HapticCue.GOURD_SIP)
                spawnRingBurst(SHRINE_X, 0.9f, SHRINE_Z, 26, 1f, 0.82f, 0.35f)
            }
        }

        if (btnDodgePressed) {
            btnDodgePressed = false
            if (canCancelIntoDodge()) {
                startDodge()
            } else {
                queuedDodge = true
            }
        }

        if (btnImmobilizePressed) {
            btnImmobilizePressed = false
            tryCastImmobilize()
        }

        if (btnCloudStepPressed) {
            btnCloudStepPressed = false
            tryCastCloudStep()
        }

        if (btnGourdPressed) {
            btnGourdPressed = false
            tryDrinkGourd()
        }

        if (btnHeavyPressed) {
            btnHeavyPressed = false
            if (canStartAttack()) {
                startHeavyAttack()
            } else if (playerAction != PlayerAction.DEAD) {
                queuedHeavy = true
            }
        }

        if (btnLightPressed) {
            btnLightPressed = false
            if (canStartAttack()) {
                startLightAttack()
            } else if (isPlayerAttacking) {
                queuedLight = true
            }
        }
    }

    private fun isNearShrine(): Boolean = Math3D.distXZ(playerX, playerZ, SHRINE_X, SHRINE_Z) < 3.6f

    private fun canStartAttack(): Boolean =
        playerAction == PlayerAction.IDLE || playerAction == PlayerAction.RUN

    private fun canCancelIntoDodge(): Boolean =
        playerAction != PlayerAction.DEAD &&
            playerAction != PlayerAction.DODGE &&
            playerAction != PlayerAction.CLOUD_STEP &&
            playerAction != PlayerAction.STAGGER

    private fun startLightAttack() {
        if (playerStamina < 10f) return
        playerStamina = (playerStamina - 11f).coerceAtLeast(0f)
        staminaRegenDelay = 0.55f

        val nextStep = if (comboBufferTimer > 0f && comboStep in 1..4) comboStep + 1 else 1
        comboStep = nextStep
        comboBufferTimer = 0.95f
        playerAction = when (nextStep) {
            1 -> PlayerAction.LIGHT_1
            2 -> PlayerAction.LIGHT_2
            3 -> PlayerAction.LIGHT_3
            4 -> PlayerAction.LIGHT_4
            else -> PlayerAction.LIGHT_5
        }
        playerActionTime = 0f
        playerActionDuration = when (nextStep) {
            1 -> 0.40f
            2 -> 0.40f
            3 -> 0.46f
            4 -> 0.48f
            else -> 0.64f
        }
        playerHitDealt = false
        isPlayerAttacking = true
        queuedLight = false
        faceDesiredDirectionOrBoss(snap = true)
        audio.playStaffWhoosh(heavy = nextStep >= 4)
    }

    private fun startHeavyAttack() {
        val orbs = focusMeter.toInt().coerceIn(0, 3)
        if (playerStamina < 18f && orbs == 0) return
        playerStamina = (playerStamina - 20f).coerceAtLeast(0f)
        staminaRegenDelay = 0.85f
        heavyConsumedOrbs = orbs
        if (orbs > 0) focusMeter = (focusMeter - orbs).coerceAtLeast(0f)

        playerAction = when (stance) {
            Stance.SMASH -> PlayerAction.HEAVY_SLAM
            Stance.PILLAR -> PlayerAction.PILLAR_PERCH
            Stance.THRUST -> PlayerAction.THRUST_COUNTER
        }
        playerActionTime = 0f
        playerActionDuration = when (stance) {
            Stance.SMASH -> 0.78f
            Stance.PILLAR -> 0.92f
            Stance.THRUST -> 0.66f
        }
        playerHitDealt = false
        isPlayerAttacking = true
        queuedHeavy = false
        comboStep = 0
        faceDesiredDirectionOrBoss(snap = true)
        audio.playStaffWhoosh(heavy = true)
    }

    private fun startDodge() {
        if (playerStamina < 14f) return
        playerStamina = (playerStamina - 17f).coerceAtLeast(0f)
        staminaRegenDelay = 0.45f

        val moveVec = getCameraRelativeMove()
        if (moveVec.first * moveVec.first + moveVec.second * moveVec.second > 0.04f) {
            val l = sqrt(moveVec.first * moveVec.first + moveVec.second * moveVec.second)
            dodgeDirX = moveVec.first / l
            dodgeDirZ = moveVec.second / l
        } else {
            dodgeDirX = -sin(playerYaw)
            dodgeDirZ = -cos(playerYaw)
        }
        playerYaw = atan2(dodgeDirX, dodgeDirZ)

        // Check Perfect Dodge window!
        val distToBoss = Math3D.distXZ(playerX, playerZ, bossX, bossZ)
        val bossThreat = bossHitWindowOpen || (
            bossWeaponGlint > 0.15f &&
                bossAction in listOf(
                    BossAction.SWEEP_WIDE,
                    BossAction.OVERHEAD_SLAM,
                    BossAction.COMBO_DOUBLE,
                    BossAction.LEAP_SMASH,
                    BossAction.SHOCKWAVE_SLAM,
                    BossAction.FRENZY_TRIPLE,
                )
            )
        if (bossThreat && distToBoss < 8.5f && bossImmobilizeTimer <= 0f) {
            // PERFECT DODGE!
            spawnGhost(playerX, playerY, playerZ, playerYaw, isMistDecoy = false)
            perfectDodgeFlash = 1.0f
            slowMoTimer = 0.42f
            slowMoScale = 0.28f
            playerInvulnTimer = 0.62f
            focusMeter = (focusMeter + 0.92f).coerceAtMost(3f)
            cameraPunch = 0.7f
            showBanner(BannerType.PERFECT_DODGE, 1.05f)
            audio.playPerfectDodge()
            haptics.trigger(HapticCue.PERFECT_DODGE)
            spawnRingBurst(playerX, 1.0f, playerZ, 22, 1f, 0.85f, 0.35f)
        } else {
            playerInvulnTimer = 0.34f
            audio.playStaffWhoosh(heavy = false)
        }

        playerAction = PlayerAction.DODGE
        playerActionTime = 0f
        playerActionDuration = 0.36f
        isPlayerAttacking = false
        queuedDodge = false
        queuedLight = false
        queuedHeavy = false
    }

    private fun tryCastImmobilize() {
        if (immobilizeCooldown > 0f || playerMana < 28f || bossAction == BossAction.DEAD) return
        if (playerAction == PlayerAction.DEAD || playerAction == PlayerAction.STAGGER) return
        playerMana = (playerMana - 28f).coerceAtLeast(0f)
        immobilizeCooldown = immobilizeMaxCooldown
        playerAction = PlayerAction.IMMOBILIZE_CAST
        playerActionTime = 0f
        playerActionDuration = 0.42f
        isPlayerAttacking = false
        bossImmobilizeTimer = 4.2f
        bossAction = BossAction.IMMOBILIZED
        bossActionTime = 0f
        bossWeaponGlint = 0f
        showBanner(BannerType.IMMOBILIZED, 1.25f)
        audio.playImmobilize()
        haptics.trigger(HapticCue.SPELL_CAST)
        spawnRingBurst(bossX, 0.4f, bossZ, 30, 1.0f, 0.84f, 0.28f)
        spawnShockwave(bossX, bossZ, 6.5f, 12f, false, 1f, 0.82f, 0.25f)
    }

    private fun tryCastCloudStep() {
        if (cloudStepCooldown > 0f || playerMana < 24f) return
        if (playerAction == PlayerAction.DEAD || playerAction == PlayerAction.STAGGER) return
        playerMana = (playerMana - 24f).coerceAtLeast(0f)
        cloudStepCooldown = cloudStepMaxCooldown

        // Leave mist decoy behind
        spawnGhost(playerX, playerY, playerZ, playerYaw, isMistDecoy = true)
        spawnRingBurst(playerX, 1.0f, playerZ, 26, 0.72f, 0.86f, 0.96f)

        // Dash swiftly to boss flank/back
        val backX = -sin(bossYaw)
        val backZ = -cos(bossYaw)
        playerX = bossX + backX * 3.8f
        playerZ = bossZ + backZ * 3.8f
        clampToArenaPlayer()
        playerYaw = atan2(bossX - playerX, bossZ - playerZ)
        playerInvulnTimer = 0.65f
        cloudStepStealthTimer = 2.0f
        focusMeter = (focusMeter + 0.35f).coerceAtMost(3f)

        playerAction = PlayerAction.CLOUD_STEP
        playerActionTime = 0f
        playerActionDuration = 0.28f
        isPlayerAttacking = false
        audio.playCloudStep()
        haptics.trigger(HapticCue.SPELL_CAST)
        spawnRingBurst(playerX, 1.0f, playerZ, 18, 0.85f, 0.92f, 1.0f)
    }

    private fun tryDrinkGourd() {
        if (gourdSips <= 0 || playerHp >= playerMaxHp - 1f) return
        if (playerAction == PlayerAction.DEAD || playerAction == PlayerAction.DODGE) return
        gourdSips--
        playerHp = (playerHp + playerMaxHp * 0.48f).coerceAtMost(playerMaxHp)
        playerAction = PlayerAction.DRINK_GOURD
        playerActionTime = 0f
        playerActionDuration = 0.56f
        isPlayerAttacking = false
        audio.playGourdSip()
        haptics.trigger(HapticCue.GOURD_SIP)
        spawnRingBurst(playerX, 1.2f, playerZ, 18, 0.98f, 0.76f, 0.30f)
    }

    private fun getCameraRelativeMove(): Pair<Float, Float> {
        val ix = moveInputX
        val iy = moveInputY
        if (ix * ix + iy * iy < 0.01f) return 0f to 0f
        val fwdX = -sin(camYaw)
        val fwdZ = -cos(camYaw)
        val rightX = cos(camYaw)
        val rightZ = -sin(camYaw)
        val dx = fwdX * (-iy) + rightX * ix
        val dz = fwdZ * (-iy) + rightZ * ix
        return dx to dz
    }

    private fun faceDesiredDirectionOrBoss(snap: Boolean) {
        val targetYaw = if (isLockedOn && bossAction != BossAction.DEAD) {
            atan2(bossX - playerX, bossZ - playerZ)
        } else {
            val mv = getCameraRelativeMove()
            if (mv.first * mv.first + mv.second * mv.second > 0.05f) {
                atan2(mv.first, mv.second)
            } else playerYaw
        }
        playerYaw = if (snap) targetYaw else Math3D.lerpAngle(playerYaw, targetYaw, 0.25f)
    }

    private fun updatePlayer(dt: Float) {
        if (playerInvulnTimer > 0f) playerInvulnTimer = (playerInvulnTimer - dt).coerceAtLeast(0f)
        if (immobilizeCooldown > 0f) immobilizeCooldown = (immobilizeCooldown - dt).coerceAtLeast(0f)
        if (cloudStepCooldown > 0f) cloudStepCooldown = (cloudStepCooldown - dt).coerceAtLeast(0f)
        if (cloudStepStealthTimer > 0f) cloudStepStealthTimer = (cloudStepStealthTimer - dt).coerceAtLeast(0f)
        if (comboBufferTimer > 0f) comboBufferTimer = (comboBufferTimer - dt).coerceAtLeast(0f)

        // Passive mana & stamina regen
        playerMana = (playerMana + dt * 4.2f).coerceAtMost(playerMaxMana)
        if (staminaRegenDelay > 0f) {
            staminaRegenDelay = (staminaRegenDelay - dt).coerceAtLeast(0f)
        } else {
            playerStamina = (playerStamina + dt * 28f).coerceAtMost(playerMaxStamina)
        }

        playerActionTime += dt
        val progress = if (playerActionDuration > 0f) Math3D.clamp(playerActionTime / playerActionDuration, 0f, 1f) else 0f

        when (playerAction) {
            PlayerAction.IDLE, PlayerAction.RUN -> {
                val (dx, dz) = getCameraRelativeMove()
                val mag = sqrt(dx * dx + dz * dz).coerceAtMost(1f)
                if (mag > 0.05f) {
                    val speed = 6.9f
                    runVelX = (dx / mag) * speed
                    runVelZ = (dz / mag) * speed
                    playerX += runVelX * dt
                    playerZ += runVelZ * dt
                    playerYaw = Math3D.lerpAngle(playerYaw, atan2(dx, dz), dt * 14f)
                    playerAction = PlayerAction.RUN
                    walkCycle += dt * 11.5f
                    if (rng.nextFloat() < 0.25f) {
                        spawnParticle(
                            playerX + (rng.nextFloat() - 0.5f) * 0.4f, 0.08f, playerZ + (rng.nextFloat() - 0.5f) * 0.4f,
                            (rng.nextFloat() - 0.5f) * 0.8f, 0.45f, (rng.nextFloat() - 0.5f) * 0.8f,
                            0.45f, 0.25f, 0.62f, 0.55f, 0.40f, 2,
                        )
                    }
                } else {
                    playerAction = PlayerAction.IDLE
                    runVelX *= 0.8f; runVelZ *= 0.8f
                    if (isLockedOn) {
                        playerYaw = Math3D.lerpAngle(playerYaw, atan2(bossX - playerX, bossZ - playerZ), dt * 9f)
                    }
                }
            }

            PlayerAction.DODGE -> {
                val dodgeSpeed = Math3D.lerp(15.5f, 5.5f, Math3D.smoothstep(progress))
                playerX += dodgeDirX * dodgeSpeed * dt
                playerZ += dodgeDirZ * dodgeSpeed * dt
                playerY = sin(progress * PI.toFloat()) * 0.25f
                if (progress >= 1f) {
                    playerY = 0f
                    playerAction = PlayerAction.IDLE
                    if (queuedLight) startLightAttack()
                    else if (queuedHeavy) startHeavyAttack()
                }
            }

            PlayerAction.LIGHT_1, PlayerAction.LIGHT_2, PlayerAction.LIGHT_3,
            PlayerAction.LIGHT_4, PlayerAction.LIGHT_5 -> {
                // Forward combat lunge momentum
                val lunge = if (progress in 0.12f..0.48f) 4.4f else 0.7f
                playerX += sin(playerYaw) * lunge * dt
                playerZ += cos(playerYaw) * lunge * dt

                // Show golden motion trail arc
                if (progress in 0.22f..0.68f) {
                    val isFinisher = playerAction == PlayerAction.LIGHT_5
                    val arcColor = when (stance) {
                        Stance.SMASH -> Triple(1.0f, 0.78f, 0.26f)
                        Stance.PILLAR -> Triple(0.95f, 0.64f, 0.28f)
                        Stance.THRUST -> Triple(0.45f, 0.92f, 0.82f)
                    }
                    weaponTrail.x = playerX + sin(playerYaw) * 0.6f
                    weaponTrail.y = 1.25f
                    weaponTrail.z = playerZ + cos(playerYaw) * 0.6f
                    weaponTrail.yaw = playerYaw + when (playerAction) {
                        PlayerAction.LIGHT_1 -> -0.5f + progress * 1.4f
                        PlayerAction.LIGHT_2 -> 0.5f - progress * 1.4f
                        PlayerAction.LIGHT_3 -> progress * 2.2f
                        PlayerAction.LIGHT_4 -> -progress * 2.2f
                        else -> 0f
                    }
                    weaponTrail.pitch = if (isFinisher) 0.85f else 0.15f
                    weaponTrail.roll = if (playerAction == PlayerAction.LIGHT_2) 0.45f else -0.25f
                    weaponTrail.scale = if (isFinisher) 1.48f else 1.15f
                    weaponTrail.alpha = 0.88f
                    weaponTrail.r = arcColor.first; weaponTrail.g = arcColor.second; weaponTrail.b = arcColor.third
                }

                if (!playerHitDealt && progress >= 0.36f) {
                    playerHitDealt = true
                    val isFinisher = playerAction == PlayerAction.LIGHT_5
                    val reach = if (stance == Stance.THRUST) 5.5f else 4.6f
                    val dmg = when (comboStep) {
                        1 -> 34f
                        2 -> 38f
                        3 -> 46f
                        4 -> 52f
                        else -> 82f
                    } * (if (stance == Stance.THRUST) 1.08f else 1.0f)
                    tryHitBoss(dmg, poiseDmg = if (isFinisher) 26f else 10f, range = reach, heavy = isFinisher)
                }

                if (progress >= 0.72f && queuedDodge) {
                    startDodge()
                } else if (progress >= 0.78f && queuedLight) {
                    startLightAttack()
                } else if (progress >= 0.78f && queuedHeavy) {
                    startHeavyAttack()
                } else if (progress >= 1f) {
                    playerAction = PlayerAction.IDLE
                    isPlayerAttacking = false
                }
            }

            PlayerAction.HEAVY_SLAM -> {
                // Iconic leaping Overhead Staff Slam!
                val mult = 1f + heavyConsumedOrbs * 0.78f
                if (progress < 0.56f) {
                    playerY = sin((progress / 0.56f) * PI.toFloat()) * (1.8f + heavyConsumedOrbs * 0.65f)
                    playerX += sin(playerYaw) * 5.2f * dt
                    playerZ += cos(playerYaw) * 5.2f * dt
                } else {
                    playerY = 0f
                }

                if (!playerHitDealt && progress >= 0.58f) {
                    playerHitDealt = true
                    val impactX = playerX + sin(playerYaw) * 2.1f
                    val impactZ = playerZ + cos(playerYaw) * 2.1f
                    spawnShockwave(impactX, impactZ, 5.2f + heavyConsumedOrbs * 2.2f, 16f, false, 1f, 0.76f, 0.22f)
                    spawnRingBurst(impactX, 0.35f, impactZ, 28 + heavyConsumedOrbs * 10, 1f, 0.78f, 0.26f)
                    cameraShake = 0.65f + heavyConsumedOrbs * 0.22f
                    cameraPunch = 0.9f
                    tryHitBoss(110f * mult, poiseDmg = 28f * mult, range = 5.9f + heavyConsumedOrbs * 0.7f, heavy = true)
                }
                if (progress >= 1f) {
                    playerY = 0f
                    playerAction = PlayerAction.IDLE
                    isPlayerAttacking = false
                }
            }

            PlayerAction.PILLAR_PERCH -> {
                // Rise safely atop extended iron staff (evades ground shockwaves!), then slam down!
                if (progress < 0.52f) {
                    playerY = Math3D.smoothstep(progress / 0.52f) * (2.6f + heavyConsumedOrbs * 0.35f)
                    playerInvulnTimer = 0.15f
                } else if (progress < 0.74f) {
                    val f = (progress - 0.52f) / 0.22f
                    playerY = Math3D.lerp(2.6f + heavyConsumedOrbs * 0.35f, 0f, f * f)
                    playerX += sin(playerYaw) * 7.2f * dt
                    playerZ += cos(playerYaw) * 7.2f * dt
                } else {
                    playerY = 0f
                }

                if (!playerHitDealt && progress >= 0.74f) {
                    playerHitDealt = true
                    val mult = 1f + heavyConsumedOrbs * 0.72f
                    spawnShockwave(playerX + sin(playerYaw) * 1.8f, playerZ + cos(playerYaw) * 1.8f, 6.2f + heavyConsumedOrbs * 1.9f, 15f, false, 0.96f, 0.66f, 0.28f)
                    spawnRingBurst(playerX + sin(playerYaw) * 1.8f, 0.3f, playerZ + cos(playerYaw) * 1.8f, 30, 1f, 0.72f, 0.24f)
                    cameraShake = 0.72f
                    tryHitBoss(98f * mult, poiseDmg = 30f * mult, range = 6.2f, heavy = true)
                }
                if (progress >= 1f) {
                    playerY = 0f
                    playerAction = PlayerAction.IDLE
                    isPlayerAttacking = false
                }
            }

            PlayerAction.THRUST_COUNTER -> {
                // Quick step-back then blinding piercing golden lance strike!
                if (progress < 0.32f) {
                    playerX -= sin(playerYaw) * 5.2f * dt
                    playerZ -= cos(playerYaw) * 5.2f * dt
                } else if (progress < 0.56f) {
                    playerX += sin(playerYaw) * 12.8f * dt
                    playerZ += cos(playerYaw) * 12.8f * dt
                }
                if (progress in 0.35f..0.72f) {
                    weaponTrail.x = playerX + sin(playerYaw) * 1.6f
                    weaponTrail.y = 1.3f
                    weaponTrail.z = playerZ + cos(playerYaw) * 1.6f
                    weaponTrail.yaw = playerYaw
                    weaponTrail.pitch = 0f; weaponTrail.roll = 0f
                    weaponTrail.scale = 1.5f
                    weaponTrail.alpha = 0.92f
                    weaponTrail.r = 0.45f; weaponTrail.g = 0.96f; weaponTrail.b = 0.85f
                }
                if (!playerHitDealt && progress >= 0.48f) {
                    playerHitDealt = true
                    val mult = 1f + heavyConsumedOrbs * 0.76f
                    tryHitBoss(104f * mult, poiseDmg = 24f * mult, range = 7.4f, heavy = true)
                    spawnRingBurst(bossX, 1.8f, bossZ, 22, 0.42f, 0.96f, 0.82f)
                }
                if (progress >= 1f) {
                    playerAction = PlayerAction.IDLE
                    isPlayerAttacking = false
                }
            }

            PlayerAction.CLOUD_STEP, PlayerAction.IMMOBILIZE_CAST,
            PlayerAction.DRINK_GOURD, PlayerAction.STAGGER -> {
                if (progress >= 1f) {
                    playerAction = PlayerAction.IDLE
                    isPlayerAttacking = false
                }
            }

            PlayerAction.SHRINE_REST, PlayerAction.PILLAR_SLAM, PlayerAction.DEAD -> {}
        }

        clampToArenaPlayer()
        resolveCharacterSeparation()
    }

    private fun tryHitBoss(baseDmg: Float, poiseDmg: Float, range: Float, heavy: Boolean) {
        if (bossAction == BossAction.DEAD) return
        val dist = Math3D.distXZ(playerX, playerZ, bossX, bossZ)
        if (dist > range + 1.4f) return

        val critBonus = if (bossImmobilizeTimer > 0f || bossAction == BossAction.STAGGERED) 1.35f else 1.0f
        val finalDmg = baseDmg * critBonus
        bossHp = (bossHp - finalDmg).coerceAtLeast(0f)
        bossPoise = (bossPoise - poiseDmg).coerceAtLeast(0f)
        bossHitFlash = 1.0f
        focusMeter = (focusMeter + if (heavy) 0.42f else 0.28f).coerceAtMost(3f)

        addFloatingDamage(finalDmg.toInt(), isCrit = heavy || critBonus > 1.1f, isPlayer = false, bossX, 3.2f, bossZ)
        spawnRingBurst(bossX, 1.9f, bossZ, if (heavy) 24 else 14, 1.0f, 0.78f, 0.24f)

        if (heavy) {
            hitStopTimer = 0.055f
            cameraShake = maxOf(cameraShake, 0.55f)
            cameraPunch = 0.85f
            audio.playHit(heavy = true)
            haptics.trigger(HapticCue.HEAVY_HIT)
        } else {
            hitStopTimer = 0.032f
            cameraShake = maxOf(cameraShake, 0.22f)
            audio.playHit(heavy = false)
            haptics.trigger(HapticCue.LIGHT_HIT)
        }

        // Check Boss Death
        if (bossHp <= 0f) {
            bossAction = BossAction.DEAD
            bossActionTime = 0f
            bossWeaponGlint = 0f
            slowMoTimer = 1.35f
            slowMoScale = 0.25f
            phase = GamePhase.VICTORY
            showBanner(BannerType.VANQUISHED, 2.2f)
            pendingOutroAfterVictory = true
            victoryOutroDelay = 2.0f
            audio.playVictoryDrum()
            haptics.trigger(HapticCue.BOSS_SLAM)
            spawnRingBurst(bossX, 2.2f, bossZ, 60, 1.0f, 0.80f, 0.30f)
            spawnShockwave(bossX, bossZ, 18f, 14f, false, 1f, 0.82f, 0.30f)
            emitSnapshot(force = true)
            return
        }

        // Phase 2 transition below 50% HP (includes dramatic chapter cutaway cutscene!)
        if (!bossPhase2Triggered && bossHp <= bossMaxHp * 0.5f) {
            bossPhase2Triggered = true
            bossPhase = 2
            bossAction = BossAction.PHASE2_ROAR
            bossActionTime = 0f
            bossActionDuration = 1.65f
            bossImmobilizeTimer = 0f
            bossWeaponGlint = 0f
            cameraShake = 1.0f
            showBanner(BannerType.PHASE_TWO, 2.2f)
            audio.playBossRoar()
            haptics.trigger(HapticCue.BOSS_SLAM)
            spawnShockwave(bossX, bossZ, 15f, 13f, false, 1.0f, 0.38f, 0.14f)
            spawnRingBurst(bossX, 2.4f, bossZ, 42, 1.0f, 0.42f, 0.12f)
            playCutscene(activeChapter.phase2Cutscene, afterPhase = GamePhase.PLAYING)
            return
        }

        // Poise break stagger!
        if (bossPoise <= 0f && bossAction != BossAction.PHASE2_ROAR && bossImmobilizeTimer <= 0f) {
            bossPoise = bossMaxPoise
            bossAction = BossAction.STAGGERED
            bossActionTime = 0f
            bossActionDuration = 2.4f
            bossWeaponGlint = 0f
            showBanner(BannerType.STAGGERED, 1.4f)
            audio.playParry()
            haptics.trigger(HapticCue.HEAVY_HIT)
        }
    }

    private fun updateBoss(dt: Float) {
        if (bossPhase == 2) {
            bossEnrageAura = Math3D.lerp(bossEnrageAura, 1.0f, dt * 2.5f)
        } else {
            bossEnrageAura = 0.2f + 0.08f * sin(worldTime * 3.0f)
        }

        if (bossAction == BossAction.DEAD) {
            bossActionTime += dt
            return
        }

        if (bossImmobilizeTimer > 0f) {
            bossImmobilizeTimer = (bossImmobilizeTimer - dt).coerceAtLeast(0f)
            bossWeaponGlint = 0f
            if (bossImmobilizeTimer <= 0f && bossAction == BossAction.IMMOBILIZED) {
                bossAction = BossAction.IDLE
                bossIdleCooldown = 0.4f
            }
            return
        }

        bossActionTime += dt
        val progress = if (bossActionDuration > 0f) Math3D.clamp(bossActionTime / bossActionDuration, 0f, 1f) else 0f
        val dist = Math3D.distXZ(bossX, bossZ, playerX, playerZ)
        val angleToPlayer = atan2(playerX - bossX, playerZ - bossZ)

        // Boss slowly regenerates poise when left undisturbed
        if (bossAction != BossAction.STAGGERED) {
            bossPoise = (bossPoise + dt * 4.0f).coerceAtMost(bossMaxPoise)
        }

        val speedMul = activeChapter.bossSpeedMult * (if (bossPhase == 2) 1.24f else 1.0f)

        when (bossAction) {
            BossAction.IDLE -> {
                bossWeaponGlint = 0f
                bossHitWindowOpen = false
                bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 4.0f)
                bossIdleCooldown -= dt
                if (bossIdleCooldown <= 0f) {
                    pickNextBossAction(dist)
                }
            }

            BossAction.APPROACH -> {
                bossWeaponGlint = 0f
                bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 5.2f)
                val moveSpeed = 3.8f * speedMul
                bossX += sin(bossYaw) * moveSpeed * dt
                bossZ += cos(bossYaw) * moveSpeed * dt
                bossWalkCycle += dt * 5.5f * speedMul
                if (dist < 5.2f || bossActionTime >= bossActionDuration) {
                    pickNextBossAction(dist)
                }
            }

            BossAction.STRAFE -> {
                bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 5.5f)
                val strafeSpeed = 2.8f * bossStrafeSign
                bossX += cos(bossYaw) * strafeSpeed * dt
                bossZ -= sin(bossYaw) * strafeSpeed * dt
                bossWalkCycle += dt * 4.2f
                if (bossActionTime >= bossActionDuration) {
                    pickNextBossAction(dist)
                }
            }

            BossAction.SWEEP_WIDE -> {
                if (progress < 0.45f) {
                    bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 3.5f)
                    bossWeaponGlint = Math3D.smoothstep((progress - 0.18f) / 0.27f)
                    bossHitWindowOpen = progress > 0.30f
                } else if (progress < 0.65f) {
                    bossWeaponGlint = 0.2f
                    bossHitWindowOpen = true
                    bossX += sin(bossYaw) * 4.5f * dt
                    bossZ += cos(bossYaw) * 4.5f * dt
                    if (bossSubHitMask == 0 && progress >= 0.52f) {
                        bossSubHitMask = 1
                        audio.playStaffWhoosh(heavy = true)
                        tryHitPlayer(24f, range = 5.4f, heavy = false)
                    }
                } else {
                    bossHitWindowOpen = false
                    bossWeaponGlint = 0f
                }
                if (progress >= 1f) finishBossAction(0.75f)
            }

            BossAction.OVERHEAD_SLAM -> {
                if (progress < 0.52f) {
                    bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 2.8f)
                    bossWeaponGlint = Math3D.smoothstep((progress - 0.22f) / 0.30f)
                    bossHitWindowOpen = progress > 0.38f
                } else if (progress < 0.66f) {
                    bossWeaponGlint = 0.1f
                    if (bossSubHitMask == 0 && progress >= 0.58f) {
                        bossSubHitMask = 1
                        val impactX = bossX + sin(bossYaw) * 3.2f
                        val impactZ = bossZ + cos(bossYaw) * 3.2f
                        spawnShockwave(impactX, impactZ, 6.4f, 14f, false, 1f, 0.48f, 0.15f)
                        spawnRingBurst(impactX, 0.25f, impactZ, 26, 1f, 0.52f, 0.16f)
                        cameraShake = maxOf(cameraShake, 0.65f)
                        audio.playHit(heavy = true)
                        haptics.trigger(HapticCue.BOSS_SLAM)
                        tryHitPlayer(32f, range = 5.6f, heavy = true)
                    }
                } else {
                    bossHitWindowOpen = false
                    bossWeaponGlint = 0f
                }
                if (progress >= 1f) finishBossAction(0.95f)
            }

            BossAction.COMBO_DOUBLE -> {
                if (progress < 0.32f) {
                    bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 4.0f)
                    bossWeaponGlint = Math3D.smoothstep(progress / 0.32f)
                    bossHitWindowOpen = progress > 0.20f
                } else if (progress < 0.50f) {
                    bossX += sin(bossYaw) * 5.2f * dt
                    bossZ += cos(bossYaw) * 5.2f * dt
                    if (bossSubHitMask == 0 && progress >= 0.36f) {
                        bossSubHitMask = 1
                        audio.playStaffWhoosh(heavy = true)
                        tryHitPlayer(20f, range = 5.2f, heavy = false)
                    }
                } else if (progress < 0.68f) {
                    bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 4.5f)
                    bossWeaponGlint = 0.9f
                    bossHitWindowOpen = true
                } else if (progress < 0.85f) {
                    bossX += sin(bossYaw) * 4.8f * dt
                    bossZ += cos(bossYaw) * 4.8f * dt
                    if (bossSubHitMask == 1 && progress >= 0.72f) {
                        bossSubHitMask = 2
                        audio.playHit(heavy = true)
                        tryHitPlayer(28f, range = 5.5f, heavy = true)
                        spawnRingBurst(bossX + sin(bossYaw) * 2.5f, 0.3f, bossZ + cos(bossYaw) * 2.5f, 20, 1f, 0.5f, 0.15f)
                    }
                } else {
                    bossHitWindowOpen = false
                    bossWeaponGlint = 0f
                }
                if (progress >= 1f) finishBossAction(0.85f)
            }

            BossAction.LEAP_SMASH -> {
                if (progress < 0.28f) {
                    bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 5f)
                    bossWeaponGlint = Math3D.smoothstep(progress / 0.28f)
                    bossHitWindowOpen = progress > 0.18f
                } else if (progress < 0.68f) {
                    val lf = (progress - 0.28f) / 0.40f
                    bossY = sin(lf * PI.toFloat()) * 4.6f
                    val stepSpeed = (dist * 1.45f).coerceIn(5f, 12.5f)
                    bossX += sin(bossYaw) * stepSpeed * dt
                    bossZ += cos(bossYaw) * stepSpeed * dt
                    bossHitWindowOpen = progress > 0.52f
                } else {
                    bossY = 0f
                    if (bossSubHitMask == 0) {
                        bossSubHitMask = 1
                        spawnShockwave(bossX, bossZ, 11.5f, 12.5f, isBossAttack = true, 1f, 0.42f, 0.12f)
                        spawnRingBurst(bossX, 0.3f, bossZ, 34, 1f, 0.46f, 0.14f)
                        cameraShake = maxOf(cameraShake, 0.85f)
                        audio.playHit(heavy = true)
                        haptics.trigger(HapticCue.BOSS_SLAM)
                        tryHitPlayer(36f, range = 4.9f, heavy = true)
                    }
                    bossHitWindowOpen = false
                    bossWeaponGlint = 0f
                }
                if (progress >= 1f) {
                    bossY = 0f
                    finishBossAction(1.05f)
                }
            }

            BossAction.SHOCKWAVE_SLAM -> {
                if (progress < 0.50f) {
                    bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 3f)
                    bossWeaponGlint = Math3D.smoothstep(progress / 0.50f)
                    bossHitWindowOpen = progress > 0.34f
                } else {
                    if (!bossShockwaveEmitted) {
                        bossShockwaveEmitted = true
                        spawnShockwave(bossX, bossZ, 15.5f, 11.5f, isBossAttack = true, 1f, 0.32f, 0.10f)
                        spawnRingBurst(bossX, 0.4f, bossZ, 40, 1f, 0.35f, 0.10f)
                        cameraShake = maxOf(cameraShake, 0.9f)
                        audio.playBossRoar()
                        haptics.trigger(HapticCue.BOSS_SLAM)
                    }
                    bossHitWindowOpen = false
                    bossWeaponGlint = 0f
                }
                if (progress >= 1f) finishBossAction(0.85f)
            }

            BossAction.FRENZY_TRIPLE -> {
                bossWeaponGlint = if (progress in 0.15f..0.75f) 0.85f else 0f
                bossHitWindowOpen = progress in 0.2f..0.78f
                bossX += sin(bossYaw) * 6.0f * dt
                bossZ += cos(bossYaw) * 6.0f * dt
                bossYaw = Math3D.lerpAngle(bossYaw, angleToPlayer, dt * 5f)
                if (bossSubHitMask == 0 && progress >= 0.28f) {
                    bossSubHitMask = 1; audio.playStaffWhoosh(true); tryHitPlayer(18f, 5.2f, false)
                } else if (bossSubHitMask == 1 && progress >= 0.52f) {
                    bossSubHitMask = 2; audio.playStaffWhoosh(true); tryHitPlayer(20f, 5.4f, false)
                } else if (bossSubHitMask == 2 && progress >= 0.78f) {
                    bossSubHitMask = 3; audio.playHit(true)
                    spawnShockwave(bossX, bossZ, 9.5f, 13f, isBossAttack = true, 1f, 0.35f, 0.12f)
                    tryHitPlayer(26f, 5.8f, true)
                }
                if (progress >= 1f) finishBossAction(0.95f)
            }

            BossAction.PHASE2_ROAR -> {
                bossWeaponGlint = 0f
                bossHitWindowOpen = false
                if (progress < 0.8f && rng.nextFloat() < 0.45f) {
                    spawnParticle(
                        bossX + (rng.nextFloat() - 0.5f) * 2.5f, 1.5f + rng.nextFloat() * 2.8f,
                        bossZ + (rng.nextFloat() - 0.5f) * 2.5f,
                        (rng.nextFloat() - 0.5f) * 3f, 2.5f + rng.nextFloat() * 2f, (rng.nextFloat() - 0.5f) * 3f,
                        0.65f, 0.24f, 1f, 0.36f, 0.10f, 0,
                    )
                }
                if (progress >= 1f) finishBossAction(0.35f)
            }

            BossAction.STAGGERED -> {
                bossWeaponGlint = 0f
                bossHitWindowOpen = false
                if (progress >= 1f) finishBossAction(0.45f)
            }

            BossAction.IMMOBILIZED, BossAction.DEAD -> {}
        }

        // Clamp boss inside circular temple courtyard
        val br = sqrt(bossX * bossX + bossZ * bossZ)
        if (br > ARENA_RADIUS - 1.2f) {
            val s = (ARENA_RADIUS - 1.2f) / br
            bossX *= s; bossZ *= s
        }
    }

    private fun finishBossAction(cooldown: Float) {
        bossAction = BossAction.IDLE
        bossActionTime = 0f
        bossIdleCooldown = if (bossPhase == 2) cooldown * 0.72f else cooldown
        bossSubHitMask = 0
        bossShockwaveEmitted = false
        bossHitWindowOpen = false
        bossWeaponGlint = 0f
    }

    private fun pickNextBossAction(dist: Float) {
        bossActionTime = 0f
        bossSubHitMask = 0
        bossShockwaveEmitted = false
        val roll = rng.nextFloat()
        if (dist > 8.0f) {
            if (roll < 0.55f) {
                bossAction = BossAction.LEAP_SMASH
                bossActionDuration = if (bossPhase == 2) 1.35f else 1.65f
            } else {
                bossAction = BossAction.APPROACH
                bossActionDuration = 1.8f
            }
        } else if (dist < 5.6f) {
            if (bossPhase == 2 && roll < 0.32f) {
                bossAction = BossAction.FRENZY_TRIPLE
                bossActionDuration = 1.85f
            } else if (bossPhase == 2 && roll < 0.58f) {
                bossAction = BossAction.SHOCKWAVE_SLAM
                bossActionDuration = 1.55f
            } else if (roll < 0.42f) {
                bossAction = BossAction.SWEEP_WIDE
                bossActionDuration = if (bossPhase == 2) 1.2f else 1.48f
            } else if (roll < 0.72f) {
                bossAction = BossAction.COMBO_DOUBLE
                bossActionDuration = if (bossPhase == 2) 1.55f else 1.9f
            } else {
                bossAction = BossAction.OVERHEAD_SLAM
                bossActionDuration = if (bossPhase == 2) 1.35f else 1.62f
            }
        } else {
            if (roll < 0.38f) {
                bossAction = BossAction.APPROACH
                bossActionDuration = 1.2f
            } else if (roll < 0.65f) {
                bossStrafeSign = if (rng.nextBoolean()) 1f else -1f
                bossAction = BossAction.STRAFE
                bossActionDuration = 1.1f
            } else {
                bossAction = if (bossPhase == 2) BossAction.SHOCKWAVE_SLAM else BossAction.OVERHEAD_SLAM
                bossActionDuration = 1.52f
            }
        }
    }

    private fun tryHitPlayer(dmg: Float, range: Float, heavy: Boolean) {
        if (playerAction == PlayerAction.DEAD) return
        if (cloudStepStealthTimer > 0f && bossAction != BossAction.SHOCKWAVE_SLAM) return
        val dist = Math3D.distXZ(playerX, playerZ, bossX, bossZ)
        if (dist > range) return
        applyDamageToPlayer(dmg, heavy)
    }

    private fun applyDamageToPlayer(dmg: Float, heavy: Boolean) {
        if (playerInvulnTimer > 0f || playerAction == PlayerAction.DEAD) return
        playerHp = (playerHp - dmg).coerceAtLeast(0f)
        damageVignette = if (heavy) 0.95f else 0.65f
        cameraShake = maxOf(cameraShake, if (heavy) 0.75f else 0.42f)
        audio.playPlayerHurt()
        haptics.trigger(HapticCue.PLAYER_HURT)
        addFloatingDamage(dmg.toInt(), isCrit = heavy, isPlayer = true, playerX, 2.2f, playerZ)
        spawnRingBurst(playerX, 1.1f, playerZ, 16, 0.95f, 0.24f, 0.18f)

        if (playerHp <= 0f) {
            playerAction = PlayerAction.DEAD
            phase = GamePhase.DEFEAT
            showBanner(BannerType.DEFEATED, 6.0f)
            audio.playBossRoar()
            emitSnapshot(force = true)
        } else if (heavy) {
            playerAction = PlayerAction.STAGGER
            playerActionTime = 0f
            playerActionDuration = 0.36f
            isPlayerAttacking = false
        }
    }

    private fun clampToArenaPlayer() {
        val r = sqrt(playerX * playerX + playerZ * playerZ)
        if (r > ARENA_RADIUS) {
            val s = ARENA_RADIUS / r
            playerX *= s; playerZ *= s
        }
    }

    private fun resolveCharacterSeparation() {
        val dx = playerX - bossX
        val dz = playerZ - bossZ
        val d = sqrt(dx * dx + dz * dz)
        val minD = 2.05f
        if (d in 0.001f..minD) {
            val push = (minD - d) * 0.65f
            playerX += (dx / d) * push
            playerZ += (dz / d) * push
        }
    }

    private fun updateCamera(dt: Float) {
        if (isLockedOn && bossAction != BossAction.DEAD) {
            // Smooth over-the-shoulder lock-on framing both hero & looming boss
            val desiredYaw = atan2(playerX - bossX, playerZ - bossZ)
            camYaw = Math3D.lerpAngle(camYaw, desiredYaw, dt * 6.5f)
            camPitch = Math3D.lerp(camPitch, 0.22f, dt * 4.5f)
            pendingCamDeltaX = 0f
            pendingCamDeltaY = 0f
        } else {
            camYaw -= pendingCamDeltaX * 0.0055f
            camPitch = Math3D.clamp(camPitch + pendingCamDeltaY * 0.004f, 0.04f, 0.72f)
            pendingCamDeltaX = 0f
            pendingCamDeltaY = 0f
        }

        val camDist = 7.4f - cameraPunch * 0.85f
        val targetCamX = playerX + sin(camYaw) * cos(camPitch) * camDist
        val targetCamY = playerY + 2.35f + sin(camPitch) * camDist * 0.68f
        val targetCamZ = playerZ + cos(camYaw) * cos(camPitch) * camDist

        camX = Math3D.lerp(camX, targetCamX, Math3D.clamp(dt * 9f, 0f, 1f))
        camY = Math3D.lerp(camY, targetCamY, Math3D.clamp(dt * 9f, 0f, 1f))
        camZ = Math3D.lerp(camZ, targetCamZ, Math3D.clamp(dt * 9f, 0f, 1f))

        val targetLookX = if (isLockedOn) Math3D.lerp(playerX, bossX, 0.42f) else playerX
        val targetLookY = if (isLockedOn) 2.0f else playerY + 1.65f
        val targetLookZ = if (isLockedOn) Math3D.lerp(playerZ, bossZ, 0.42f) else playerZ

        lookX = Math3D.lerp(lookX, targetLookX, Math3D.clamp(dt * 11f, 0f, 1f))
        lookY = Math3D.lerp(lookY, targetLookY, Math3D.clamp(dt * 11f, 0f, 1f))
        lookZ = Math3D.lerp(lookZ, targetLookZ, Math3D.clamp(dt * 11f, 0f, 1f))
    }

    private fun updateAmbientParticles(dt: Float) {
        for (p in ambientParticles) {
            p.x += (p.vx + sin(worldTime * 0.8f + p.rot) * (if (p.kind == 1) 0.55f else 0.12f)) * dt
            p.y += p.vy * dt
            p.z += (p.vz + cos(worldTime * 0.6f + p.rot) * (if (p.kind == 1) 0.45f else 0.12f)) * dt
            p.rot += dt * (if (p.kind == 1) 1.6f else 0.4f)
            if (p.y < 0.05f || p.y > 12f) {
                val angle = rng.nextFloat() * 2f * PI.toFloat()
                val rad = 1.5f + rng.nextFloat() * 17.5f
                p.x = cos(angle) * rad
                p.z = sin(angle) * rad
                p.y = if (p.kind == 1) 9.5f + rng.nextFloat() * 2.5f else 0.4f + rng.nextFloat() * 2.0f
            }
        }
    }

    private fun updateDynamicParticles(dt: Float) {
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.life -= dt
            if (p.life <= 0f) {
                particles.removeAt(i)
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                if (p.kind == 0) p.vy -= 6.5f * dt
                if (p.kind == 2) p.vy += 0.35f * dt
            }
            i--
        }
    }

    private fun updateShockwaves(dt: Float) {
        for (sw in shockwaves) {
            if (!sw.active) continue
            sw.radius += sw.speed * dt
            sw.alpha = Math3D.clamp(1f - sw.radius / sw.maxRadius, 0f, 1f)
            if (sw.isBossAttack && !sw.hasHitPlayer) {
                val d = Math3D.distXZ(playerX, playerZ, sw.x, sw.z)
                if (kotlin.math.abs(d - sw.radius) < 1.0f && playerY < 1.15f) {
                    sw.hasHitPlayer = true
                    applyDamageToPlayer(26f, heavy = true)
                }
            }
            if (sw.radius >= sw.maxRadius) sw.active = false
        }
    }

    private fun updateGhosts(dt: Float) {
        for (g in ghostClones) {
            if (g.alpha <= 0f) continue
            g.life -= dt
            g.alpha = Math3D.clamp(g.life / g.maxLife, 0f, 1f)
        }
    }

    private fun updateFloatingDamages(dt: Float) {
        var i = floatingDamages.size - 1
        while (i >= 0) {
            val fd = floatingDamages[i]
            fd.life -= dt
            fd.wy += dt * 1.4f
            if (fd.life <= 0f) floatingDamages.removeAt(i)
            i--
        }
    }

    private fun addFloatingDamage(amount: Int, isCrit: Boolean, isPlayer: Boolean, x: Float, y: Float, z: Float) {
        if (floatingDamages.size > 10) floatingDamages.removeAt(0)
        floatingDamages.add(
            FloatingDamageInternal(
                id = nextDamageId++,
                amount = amount,
                isCrit = isCrit,
                isPlayerDamage = isPlayer,
                wx = x + (rng.nextFloat() - 0.5f) * 0.9f,
                wy = y,
                wz = z + (rng.nextFloat() - 0.5f) * 0.9f,
                life = 1.05f,
            ),
        )
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        life: Float, size: Float,
        r: Float, g: Float, b: Float,
        kind: Int,
    ) {
        val cap = if (quality == GraphicsQuality.HIGH) 240 else 120
        if (particles.size >= cap) return
        particles.add(Particle(x, y, z, vx, vy, vz, life, life, size, r, g, b, kind))
    }

    private fun spawnRingBurst(cx: Float, cy: Float, cz: Float, count: Int, r: Float, g: Float, b: Float) {
        val n = if (quality == GraphicsQuality.HIGH) count else (count * 0.6f).toInt().coerceAtLeast(6)
        for (i in 0 until n) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 2.0f + rng.nextFloat() * 6.5f
            spawnParticle(
                cx, cy, cz,
                cos(a) * spd, 1.5f + rng.nextFloat() * 4.5f, sin(a) * spd,
                0.35f + rng.nextFloat() * 0.35f,
                0.14f + rng.nextFloat() * 0.14f,
                r, g, b, 0,
            )
        }
    }

    private fun spawnShockwave(x: Float, z: Float, maxR: Float, speed: Float, isBossAttack: Boolean, r: Float, g: Float, b: Float) {
        for (sw in shockwaves) {
            if (!sw.active) {
                sw.x = x; sw.z = z; sw.radius = 0.6f; sw.maxRadius = maxR
                sw.speed = speed; sw.alpha = 1f; sw.active = true
                sw.isBossAttack = isBossAttack; sw.hasHitPlayer = false
                sw.r = r; sw.g = g; sw.b = b
                return
            }
        }
    }

    private fun spawnGhost(x: Float, y: Float, z: Float, yaw: Float, isMistDecoy: Boolean) {
        for (g in ghostClones) {
            if (g.alpha <= 0.01f) {
                g.x = x; g.y = y; g.z = z; g.yaw = yaw
                g.isMistDecoy = isMistDecoy
                g.maxLife = if (isMistDecoy) 1.85f else 0.78f
                g.life = g.maxLife
                g.alpha = 0.92f
                return
            }
        }
    }

    private fun showBanner(type: BannerType, duration: Float) {
        bannerType = type
        bannerDuration = duration
        bannerTimer = duration
    }

    private fun emitSnapshot(force: Boolean) {
        val cb = onSnapshot ?: return
        val lockVisible = isLockedOn && phase == GamePhase.PLAYING && bossAction != BossAction.DEAD &&
            Math3D.projectToScreen(vpMatrix, bossX, bossY + 2.9f, bossZ, projTmp)
        val lockX = projTmp[0]
        val lockY = projTmp[1]

        val floats = ArrayList<FloatingDamage>(floatingDamages.size)
        for (fd in floatingDamages) {
            if (Math3D.projectToScreen(vpMatrix, fd.wx, fd.wy, fd.wz, projTmp)) {
                floats.add(
                    FloatingDamage(
                        id = fd.id,
                        amount = fd.amount,
                        isCrit = fd.isCrit,
                        isPlayerDamage = fd.isPlayerDamage,
                        screenX = projTmp[0],
                        screenY = projTmp[1],
                        alpha = Math3D.clamp(fd.life / fd.maxLife * 1.4f, 0f, 1f),
                    ),
                )
            }
        }

        val bannerAlpha = if (bannerTimer > 0f && bannerDuration > 0f) {
            val t = 1f - bannerTimer / bannerDuration
            when {
                t < 0.14f -> Math3D.smoothstep(t / 0.14f)
                t > 0.78f -> Math3D.smoothstep((1f - t) / 0.22f)
                else -> 1f
            }
        } else 0f

        cb(
            HudSnapshot(
                phase = phase,
                playerHp = playerHp,
                playerMaxHp = playerMaxHp,
                playerHpTrail = playerHpTrail,
                playerStamina = playerStamina,
                playerMaxStamina = playerMaxStamina,
                playerMana = playerMana,
                playerMaxMana = playerMaxMana,
                focusMeter = focusMeter,
                focusOrbs = focusMeter.toInt().coerceIn(0, 3),
                gourdSips = gourdSips,
                maxGourdSips = maxGourdSips,
                stance = stance,
                comboStep = comboStep,
                isLockedOn = isLockedOn,
                nearShrine = isNearShrine(),
                immobilizeCooldown = immobilizeCooldown,
                immobilizeMaxCooldown = immobilizeMaxCooldown,
                cloudStepCooldown = cloudStepCooldown,
                cloudStepMaxCooldown = cloudStepMaxCooldown,
                bossVisible = phase == GamePhase.PLAYING || phase == GamePhase.PAUSED,
                bossHp = bossHp,
                bossMaxHp = bossMaxHp,
                bossHpTrail = bossHpTrail,
                bossPoise = bossPoise,
                bossMaxPoise = bossMaxPoise,
                bossPhase = bossPhase,
                bossImmobilized = bossImmobilizeTimer > 0f,
                bossStaggered = bossAction == BossAction.STAGGERED,
                banner = bannerType,
                bannerAlpha = bannerAlpha,
                perfectDodgeFlash = perfectDodgeFlash,
                damageVignette = damageVignette,
                quality = quality,
                audioMuted = audio.isMuted,
                fps = currentFps,
                lockScreenX = lockX,
                lockScreenY = lockY,
                lockOnScreenVisible = lockVisible,
                floatingDamages = floats,
                chapterIndex = chapterIndex,
                chapterLabel = activeChapter.label,
                chapterTitle = activeChapter.title,
                bossDisplayName = activeChapter.bossName,
                bossDisplayTitle = activeChapter.bossTitle,
                collectedRelics = collectedRelics,
                unlockedChapters = unlockedChapters,
                activeCutscene = activeCutscene,
                cutsceneSlideIndex = cutsceneSlideIndex,
                showChapterSelect = showChapterSelect,
                shrineEpigraph = activeChapter.npcEpigraph,
                hasNextChapter = chapterIndex < ChapterRegistry.chapters.lastIndex,
            ),
        )
    }
}
