package com.example.game

enum class Stance(val label: String, val shortDesc: String) {
    SMASH("SMASH", "Wide Sweep"),
    PILLAR("PILLAR", "Staff Perch"),
    THRUST("THRUST", "Piercing Strike"),
}

enum class GamePhase {
    TITLE,
    CUTSCENE,
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT,
}

enum class GraphicsQuality(val label: String) {
    HIGH("HIGH · AAA"),
    BALANCED("BALANCED · 60 FPS"),
}

enum class PlayerAction {
    IDLE,
    RUN,
    LIGHT_1,
    LIGHT_2,
    LIGHT_3,
    LIGHT_4,
    LIGHT_5,
    HEAVY_SLAM,
    PILLAR_PERCH,
    PILLAR_SLAM,
    THRUST_COUNTER,
    DODGE,
    CLOUD_STEP,
    IMMOBILIZE_CAST,
    DRINK_GOURD,
    STAGGER,
    SHRINE_REST,
    DEAD,
}

enum class BossAction {
    IDLE,
    STRAFE,
    APPROACH,
    SWEEP_WIDE,
    OVERHEAD_SLAM,
    COMBO_DOUBLE,
    LEAP_SMASH,
    PHASE2_ROAR,
    SHOCKWAVE_SLAM,
    FRENZY_TRIPLE,
    STAGGERED,
    IMMOBILIZED,
    DEAD,
}

enum class BannerType {
    NONE,
    PERFECT_DODGE,
    PHASE_TWO,
    STAGGERED,
    IMMOBILIZED,
    SHRINE_RESTED,
    VANQUISHED,
    DEFEATED,
}

enum class HapticCue {
    LIGHT_HIT,
    HEAVY_HIT,
    PERFECT_DODGE,
    BOSS_SLAM,
    SPELL_CAST,
    STANCE_SWITCH,
    PLAYER_HURT,
    GOURD_SIP,
}

data class FloatingDamage(
    val id: Int,
    val amount: Int,
    val isCrit: Boolean,
    val isPlayerDamage: Boolean,
    val screenX: Float,
    val screenY: Float,
    val alpha: Float,
)

data class HudSnapshot(
    val phase: GamePhase = GamePhase.TITLE,
    val playerHp: Float = 100f,
    val playerMaxHp: Float = 100f,
    val playerHpTrail: Float = 100f,
    val playerStamina: Float = 100f,
    val playerMaxStamina: Float = 100f,
    val playerMana: Float = 100f,
    val playerMaxMana: Float = 100f,
    val focusMeter: Float = 0f, // 0f..3f (integer part = glowing focus orbs)
    val focusOrbs: Int = 0,
    val gourdSips: Int = 4,
    val maxGourdSips: Int = 4,
    val stance: Stance = Stance.SMASH,
    val comboStep: Int = 0,
    val isLockedOn: Boolean = true,
    val nearShrine: Boolean = false,
    val immobilizeCooldown: Float = 0f,
    val immobilizeMaxCooldown: Float = 9f,
    val cloudStepCooldown: Float = 0f,
    val cloudStepMaxCooldown: Float = 7.5f,
    val bossVisible: Boolean = false,
    val bossHp: Float = 100f,
    val bossMaxHp: Float = 100f,
    val bossHpTrail: Float = 100f,
    val bossPoise: Float = 100f,
    val bossMaxPoise: Float = 100f,
    val bossPhase: Int = 1,
    val bossImmobilized: Boolean = false,
    val bossStaggered: Boolean = false,
    val banner: BannerType = BannerType.NONE,
    val bannerAlpha: Float = 0f,
    val perfectDodgeFlash: Float = 0f,
    val damageVignette: Float = 0f,
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val audioMuted: Boolean = false,
    val fps: Int = 60,
    val lockScreenX: Float = 0.5f,
    val lockScreenY: Float = 0.35f,
    val lockOnScreenVisible: Boolean = false,
    val floatingDamages: List<FloatingDamage> = emptyList(),
    // Storyline, Keeper's Shrine, Chapter Progression & 6 Sacred Relics
    val chapterIndex: Int = 0,
    val chapterLabel: String = "CH. I",
    val chapterTitle: String = "BLACK WIND PEAK",
    val bossDisplayName: String = "ASHEN IRON COLOSSUS",
    val bossDisplayTitle: String = "Flame Keeper of Black Wind",
    val collectedRelics: Set<Int> = emptySet(),
    val unlockedChapters: Int = 1,
    val activeCutscene: CutsceneDef? = null,
    val cutsceneSlideIndex: Int = 0,
    val showChapterSelect: Boolean = false,
    val shrineEpigraph: String = "",
    val hasNextChapter: Boolean = true,
)
