package com.example.game

import android.content.Context

data class BiomePalette(
    val sunColor: Triple<Float, Float, Float>,
    val fogColor: Triple<Float, Float, Float>,
    val fogDensity: Float,
    val ambientSky: Triple<Float, Float, Float>,
    val ambientGround: Triple<Float, Float, Float>,
    val stoneTint: Triple<Float, Float, Float>,
    val floorTint: Triple<Float, Float, Float>,
    val leafTint: Triple<Float, Float, Float>,
    val rimColor: Triple<Float, Float, Float>,
    val brazierColor: Triple<Float, Float, Float>,
    val bossArmorTint: Triple<Float, Float, Float>,
    val bossMagmaColor: Triple<Float, Float, Float>,
    val godRayColor: Triple<Float, Float, Float>,
    val particleBoostSpeed: Float = 1.0f,
    val skyTint: Triple<Float, Float, Float> = Triple(1f, 0.96f, 0.90f),
)

data class SacredRelic(
    val id: Int, // 1..6
    val name: String,
    val subtitle: String,
    val colorHex: Long,
)

enum class ScrollMotif {
    CLOUD_WARRIOR,
    HEAVENLY_SEAL,
    SCATTERED_RELICS,
    BURNING_TEMPLE,
    RELIC_VESSEL,
    SANDSTORM_CITADEL,
    FROZEN_MONASTERY,
    SILK_CAVERNS,
    ASHEN_VOLCANO,
    FLOODED_SKY,
    SOVEREIGN_CROWN,
}

data class CutsceneSlide(
    val eyebrow: String,
    val title: String,
    val narration: String,
    val motif: ScrollMotif,
    val durationSec: Float = 5.5f,
)

data class CutsceneDef(
    val id: String,
    val slides: List<CutsceneSlide>,
    val grantsRelicId: Int? = null,
    val isPrologue: Boolean = false,
    val isFinale: Boolean = false,
    val isPhase2Cutaway: Boolean = false,
    val isBossIntro: Boolean = false,
)

data class ChapterDef(
    val index: Int, // 0..5 (Ch1..Ch5 + Finale)
    val label: String,
    val title: String,
    val subtitle: String,
    val bossName: String,
    val bossTitle: String,
    val bossHp: Float,
    val bossSpeedMult: Float,
    val relic: SacredRelic,
    val biome: BiomePalette,
    val npcEpigraph: String,
    val introCutscene: CutsceneDef,
    val phase2Cutscene: CutsceneDef,
    val outroCutscene: CutsceneDef,
)

object ChapterRegistry {

    val allRelics: List<SacredRelic> = listOf(
        SacredRelic(1, "Crown of Cinder", "Relic of Sight", 0xFFE87A2A),
        SacredRelic(2, "Heart of the Gale", "Relic of Ear", 0xFFE8B84B),
        SacredRelic(3, "Frostbound Eye", "Relic of Mind", 0xFF7EC8E3),
        SacredRelic(4, "Silken Fang", "Relic of Tongue", 0xFF9F7AEA),
        SacredRelic(5, "Ashen Seal", "Relic of Body", 0xFFEB4E3D),
        SacredRelic(6, "Sovereign Will", "Relic of Roots", 0xFFFFE082),
    )

    val prologueCutscene = CutsceneDef(
        id = "prologue",
        isPrologue = true,
        slides = listOf(
            CutsceneSlide(
                eyebrow = "PROLOGUE · THE LEGEND",
                title = "ABOVE THE GOLDEN CLOUDS",
                narration = "Long before the shrines fell silent, an undefeated sage stood atop the golden peaks against a boundless heavenly host.",
                motif = ScrollMotif.CLOUD_WARRIOR,
                durationSec = 6.0f,
            ),
            CutsceneSlide(
                eyebrow = "PROLOGUE · THE FALL",
                title = "BOUND IN STONE",
                narration = "At the climax of the clash, a blinding celestial seal locked his spirit within cold granite — scattering Six Sacred Relics across distant realms.",
                motif = ScrollMotif.HEAVENLY_SEAL,
                durationSec = 6.2f,
            ),
            CutsceneSlide(
                eyebrow = "PROLOGUE · AWAKENING",
                title = "THE CHOSEN HEIR",
                narration = "Armed only with a forged ironwood staff, a lone heir ascends the silent mountain path to reclaim the Six Relics and shatter the seal.",
                motif = ScrollMotif.SCATTERED_RELICS,
                durationSec = 5.8f,
            ),
        ),
    )

    val chapters: List<ChapterDef> = listOf(
        // Chapter 1 — The Whispering Forest & Black Wind Peak (preserves exact original mossy temple look!)
        ChapterDef(
            index = 0,
            label = "CH. I",
            title = "BLACK WIND PEAK",
            subtitle = "The Whispering Forest & Burning Courtyard",
            bossName = "ASHEN IRON COLOSSUS",
            bossTitle = "Flame Keeper of Black Wind",
            bossHp = 1000f,
            bossSpeedMult = 1.0f,
            relic = allRelics[0],
            npcEpigraph = "Keeper's Shrine: Rest to restore HP and Gourd, etch your checkpoint, and awaken forgotten spells.",
            biome = BiomePalette(
                sunColor = Triple(2.35f, 1.85f, 1.25f),
                fogColor = Triple(0.21f, 0.18f, 0.14f),
                fogDensity = 0.021f,
                ambientSky = Triple(0.34f, 0.32f, 0.28f),
                ambientGround = Triple(0.16f, 0.14f, 0.10f),
                stoneTint = Triple(0.92f, 0.88f, 0.80f),
                floorTint = Triple(1.0f, 1.0f, 1.0f),
                leafTint = Triple(1.05f, 0.94f, 0.80f),
                rimColor = Triple(1.0f, 0.84f, 0.52f),
                brazierColor = Triple(4.2f, 1.9f, 0.65f),
                bossArmorTint = Triple(0.62f, 0.56f, 0.52f),
                bossMagmaColor = Triple(1.0f, 0.34f, 0.08f),
                godRayColor = Triple(1.0f, 0.88f, 0.62f),
                particleBoostSpeed = 1.0f,
                skyTint = Triple(1.0f, 0.96f, 0.90f),
            ),
            introCutscene = CutsceneDef(
                id = "ch1_intro",
                isBossIntro = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER I · WHISPERING FOREST",
                        title = "BLACK WIND PEAK",
                        narration = "Past the silent patrol stones and the bridge guardian, the burning temple courtyard opens before the Flame Keeper.",
                        motif = ScrollMotif.BURNING_TEMPLE,
                        durationSec = 4.2f,
                    ),
                ),
            ),
            phase2Cutscene = CutsceneDef(
                id = "ch1_p2",
                isPhase2Cutaway = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "FLAME KEEPER AWAKENS",
                        title = "EMBER OVERFLOW",
                        narration = "The corrupted vessel cracks! Molten fury surges through the Keeper's blackened armor.",
                        motif = ScrollMotif.BURNING_TEMPLE,
                        durationSec = 2.4f,
                    ),
                ),
            ),
            outroCutscene = CutsceneDef(
                id = "ch1_outro",
                grantsRelicId = 1,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER I FINALE · PAINTED SCROLL",
                        title = "THE COST OF GREED",
                        narration = "The corrupted vessel shatters to ash. Amid the embers lies the Crown of Cinder — the 1st Sacred Relic — whispering that obsession turns even guardians to smoke.",
                        motif = ScrollMotif.RELIC_VESSEL,
                        durationSec = 6.5f,
                    ),
                ),
            ),
        ),

        // Chapter 2 — The Scorched Dunes & Fallen Citadel
        ChapterDef(
            index = 1,
            label = "CH. II",
            title = "SCORCHED DUNES",
            subtitle = "Sunlit Canyons & Fallen Citadel",
            bossName = "YELLOW WIND MONARCH",
            bossTitle = "Sovereign of the Fallen Citadel",
            bossHp = 1220f,
            bossSpeedMult = 1.18f,
            relic = allRelics[1],
            npcEpigraph = "Headless Storyteller: Hear the wind howl across broken bastions — the storm hides a monarch who traded mercy for sand.",
            biome = BiomePalette(
                sunColor = Triple(2.85f, 2.08f, 1.18f),
                fogColor = Triple(0.42f, 0.30f, 0.16f),
                fogDensity = 0.025f,
                ambientSky = Triple(0.56f, 0.42f, 0.26f),
                ambientGround = Triple(0.28f, 0.20f, 0.11f),
                stoneTint = Triple(1.12f, 0.90f, 0.62f),
                floorTint = Triple(1.18f, 0.96f, 0.68f),
                leafTint = Triple(1.08f, 0.78f, 0.44f),
                rimColor = Triple(1.0f, 0.80f, 0.40f),
                brazierColor = Triple(4.5f, 2.4f, 0.75f),
                bossArmorTint = Triple(0.76f, 0.58f, 0.34f),
                bossMagmaColor = Triple(1.0f, 0.72f, 0.22f),
                godRayColor = Triple(1.0f, 0.82f, 0.44f),
                particleBoostSpeed = 1.9f,
                skyTint = Triple(1.16f, 0.92f, 0.66f),
            ),
            introCutscene = CutsceneDef(
                id = "ch2_intro",
                isBossIntro = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER II · FALLEN CITADEL",
                        title = "THE SCORCHED DUNES",
                        narration = "Blinding amber winds sweep over buried walls. The Dune Monarch rises from the canyon dust wielding tempest and stone.",
                        motif = ScrollMotif.SANDSTORM_CITADEL,
                        durationSec = 4.4f,
                    ),
                ),
            ),
            phase2Cutscene = CutsceneDef(
                id = "ch2_p2",
                isPhase2Cutaway = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "PHASE II · SANDSTORM",
                        title = "TEMPEST UNLEASHED",
                        narration = "Golden dust eclipses the sky — brace for howling shockwave rings!",
                        motif = ScrollMotif.SANDSTORM_CITADEL,
                        durationSec = 2.6f,
                    ),
                ),
            ),
            outroCutscene = CutsceneDef(
                id = "ch2_outro",
                grantsRelicId = 2,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER II FINALE · PAINTED SCROLL",
                        title = "HEART OF THE GALE",
                        narration = "As the sandstorm collapses, the 2nd Sacred Relic sings softly within your palm — guiding your footsteps toward the frozen northern peak.",
                        motif = ScrollMotif.RELIC_VESSEL,
                        durationSec = 6.2f,
                    ),
                ),
            ),
        ),

        // Chapter 3 — Frozen Peak Monastery (Modular Chapter Loader Ready & Playable)
        ChapterDef(
            index = 2,
            label = "CH. III",
            title = "FROZEN PEAK",
            subtitle = "Monastery of the Pale Lotus",
            bossName = "FROSTVEIL ABBOT",
            bossTitle = "Warden of Frozen Prayers",
            bossHp = 1360f,
            bossSpeedMult = 1.22f,
            relic = allRelics[2],
            npcEpigraph = "Monastery Pilgrim: Cold keeps sorrow intact — yet even glacier bells shatter before unwavering focus.",
            biome = BiomePalette(
                sunColor = Triple(1.95f, 2.15f, 2.45f),
                fogColor = Triple(0.24f, 0.30f, 0.38f),
                fogDensity = 0.023f,
                ambientSky = Triple(0.38f, 0.48f, 0.62f),
                ambientGround = Triple(0.18f, 0.22f, 0.28f),
                stoneTint = Triple(0.84f, 0.94f, 1.08f),
                floorTint = Triple(0.88f, 0.96f, 1.08f),
                leafTint = Triple(0.75f, 0.92f, 1.12f),
                rimColor = Triple(0.68f, 0.88f, 1.0f),
                brazierColor = Triple(1.8f, 2.8f, 4.4f),
                bossArmorTint = Triple(0.50f, 0.62f, 0.78f),
                bossMagmaColor = Triple(0.45f, 0.82f, 1.0f),
                godRayColor = Triple(0.78f, 0.92f, 1.0f),
                particleBoostSpeed = 1.15f,
                skyTint = Triple(0.80f, 0.92f, 1.12f),
            ),
            introCutscene = CutsceneDef(
                id = "ch3_intro",
                isBossIntro = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER III · NORTHERN MONASTERY",
                        title = "FROZEN PEAK",
                        narration = "Ice drapes the stone guardians above silent clouds. The Frostveil Abbot awaits in meditative stillness.",
                        motif = ScrollMotif.FROZEN_MONASTERY,
                        durationSec = 4.2f,
                    ),
                ),
            ),
            phase2Cutscene = CutsceneDef(
                id = "ch3_p2",
                isPhase2Cutaway = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "PHASE II · GLACIAL TOLL",
                        title = "SHATTERING BELL",
                        narration = "Frost flares across the courtyard — every strike rings with winter's wrath!",
                        motif = ScrollMotif.FROZEN_MONASTERY,
                        durationSec = 2.4f,
                    ),
                ),
            ),
            outroCutscene = CutsceneDef(
                id = "ch3_outro",
                grantsRelicId = 3,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER III FINALE · PAINTED SCROLL",
                        title = "FROSTBOUND EYE",
                        narration = "Clear as alpine glass, the 3rd Sacred Relic opens your vision to illusions woven deep beneath the earth.",
                        motif = ScrollMotif.RELIC_VESSEL,
                        durationSec = 6.0f,
                    ),
                ),
            ),
        ),

        // Chapter 4 — Underworld Silk Caverns
        ChapterDef(
            index = 3,
            label = "CH. IV",
            title = "SILK CAVERNS",
            subtitle = "Lantern Hollows of the Underworld",
            bossName = "OBSIDIAN WEAVER",
            bossTitle = "Mistress of Tangle & Dusk",
            bossHp = 1480f,
            bossSpeedMult = 1.28f,
            relic = allRelics[3],
            npcEpigraph = "Lantern Keeper: Every thread remembers a promise broken in the dark.",
            biome = BiomePalette(
                sunColor = Triple(1.65f, 1.35f, 2.25f),
                fogColor = Triple(0.16f, 0.12f, 0.22f),
                fogDensity = 0.026f,
                ambientSky = Triple(0.32f, 0.24f, 0.44f),
                ambientGround = Triple(0.12f, 0.10f, 0.16f),
                stoneTint = Triple(0.76f, 0.72f, 0.88f),
                floorTint = Triple(0.78f, 0.74f, 0.86f),
                leafTint = Triple(0.86f, 0.56f, 0.96f),
                rimColor = Triple(0.82f, 0.56f, 1.0f),
                brazierColor = Triple(3.6f, 1.4f, 4.4f),
                bossArmorTint = Triple(0.46f, 0.36f, 0.58f),
                bossMagmaColor = Triple(0.82f, 0.36f, 1.0f),
                godRayColor = Triple(0.82f, 0.62f, 1.0f),
                particleBoostSpeed = 0.9f,
                skyTint = Triple(0.72f, 0.60f, 0.92f),
            ),
            introCutscene = CutsceneDef(
                id = "ch4_intro",
                isBossIntro = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER IV · UNDERWORLD HOLLOW",
                        title = "SILK CAVERNS",
                        narration = "Violet lantern mist coils around ancient roots as the Obsidian Weaver descends through the gloom.",
                        motif = ScrollMotif.SILK_CAVERNS,
                        durationSec = 4.2f,
                    ),
                ),
            ),
            phase2Cutscene = CutsceneDef(
                id = "ch4_p2",
                isPhase2Cutaway = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "PHASE II · CRIMSON THREAD",
                        title = "TANGLED VENOM",
                        narration = "Lanterns flare violet as the cavern awakens in rapid fury!",
                        motif = ScrollMotif.SILK_CAVERNS,
                        durationSec = 2.4f,
                    ),
                ),
            ),
            outroCutscene = CutsceneDef(
                id = "ch4_outro",
                grantsRelicId = 4,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER IV FINALE · PAINTED SCROLL",
                        title = "SILKEN FANG",
                        narration = "Severing the final thread unveils the 4th Sacred Relic — pointing upward to the scorched caldera above.",
                        motif = ScrollMotif.RELIC_VESSEL,
                        durationSec = 6.0f,
                    ),
                ),
            ),
        ),

        // Chapter 5 — Ashen Flame Mountain
        ChapterDef(
            index = 4,
            label = "CH. V",
            title = "FLAME MOUNTAIN",
            subtitle = "Caldera of the Cinder King",
            bossName = "ASHEN WARLORD",
            bossTitle = "Forgemaster of the Caldera",
            bossHp = 1640f,
            bossSpeedMult = 1.32f,
            relic = allRelics[4],
            npcEpigraph = "Old Blacksmith: Five relics burn bright — only iron tempered in fire can stand against the summit mirror.",
            biome = BiomePalette(
                sunColor = Triple(2.65f, 1.32f, 0.72f),
                fogColor = Triple(0.28f, 0.12f, 0.08f),
                fogDensity = 0.025f,
                ambientSky = Triple(0.46f, 0.22f, 0.16f),
                ambientGround = Triple(0.22f, 0.08f, 0.05f),
                stoneTint = Triple(0.78f, 0.64f, 0.58f),
                floorTint = Triple(0.84f, 0.64f, 0.56f),
                leafTint = Triple(1.2f, 0.52f, 0.24f),
                rimColor = Triple(1.0f, 0.45f, 0.16f),
                brazierColor = Triple(5.2f, 1.8f, 0.45f),
                bossArmorTint = Triple(0.44f, 0.34f, 0.32f),
                bossMagmaColor = Triple(1.0f, 0.26f, 0.05f),
                godRayColor = Triple(1.0f, 0.52f, 0.24f),
                particleBoostSpeed = 1.55f,
                skyTint = Triple(1.12f, 0.68f, 0.54f),
            ),
            introCutscene = CutsceneDef(
                id = "ch5_intro",
                isBossIntro = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER V · ASHEN CALDERA",
                        title = "FLAME MOUNTAIN",
                        narration = "Molten embers drift upward across cracked basalt as the Ashen Warlord raises his forge-mace.",
                        motif = ScrollMotif.ASHEN_VOLCANO,
                        durationSec = 4.2f,
                    ),
                ),
            ),
            phase2Cutscene = CutsceneDef(
                id = "ch5_p2",
                isPhase2Cutaway = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "PHASE II · CALDERA WRATH",
                        title = "MOLTEN SOVEREIGN",
                        narration = "The mountain itself erupts beneath the Warlord's heavy boots!",
                        motif = ScrollMotif.ASHEN_VOLCANO,
                        durationSec = 2.4f,
                    ),
                ),
            ),
            outroCutscene = CutsceneDef(
                id = "ch5_outro",
                grantsRelicId = 5,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "CHAPTER V FINALE · PAINTED SCROLL",
                        title = "ASHEN SEAL",
                        narration = "Five Sacred Relics orbit in golden resonance. The tranquil cloud-bridge to the Flooded Sky Arena now opens.",
                        motif = ScrollMotif.RELIC_VESSEL,
                        durationSec = 6.2f,
                    ),
                ),
            ),
        ),

        // Finale — Flooded Sky Arena (Secret Ending Hook)
        ChapterDef(
            index = 5,
            label = "FINALE",
            title = "FLOODED SKY",
            subtitle = "Summit of the Broken Crown",
            bossName = "STONE SENTINEL",
            bossTitle = "Mirror Self of the Sovereign",
            bossHp = 1820f,
            bossSpeedMult = 1.38f,
            relic = allRelics[5],
            npcEpigraph = "Echo of the Peak: To claim freedom, you must defeat the crown you were destined to wear.",
            biome = BiomePalette(
                sunColor = Triple(2.55f, 2.38f, 1.98f),
                fogColor = Triple(0.32f, 0.34f, 0.38f),
                fogDensity = 0.017f,
                ambientSky = Triple(0.54f, 0.56f, 0.62f),
                ambientGround = Triple(0.28f, 0.28f, 0.30f),
                stoneTint = Triple(1.06f, 1.04f, 1.00f),
                floorTint = Triple(0.95f, 0.98f, 1.06f),
                leafTint = Triple(1.12f, 1.04f, 0.82f),
                rimColor = Triple(1.0f, 0.92f, 0.68f),
                brazierColor = Triple(3.8f, 3.2f, 1.8f),
                bossArmorTint = Triple(0.76f, 0.72f, 0.66f),
                bossMagmaColor = Triple(1.0f, 0.84f, 0.32f),
                godRayColor = Triple(1.0f, 0.95f, 0.78f),
                particleBoostSpeed = 0.75f,
                skyTint = Triple(1.10f, 1.06f, 0.98f),
            ),
            introCutscene = CutsceneDef(
                id = "finale_intro",
                isBossIntro = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "FINALE · SUMMIT OF REFLECTIONS",
                        title = "FLOODED SKY ARENA",
                        narration = "Beneath mirror-still clouds, the ancient Stone Sentinel lifts a twin ironwood staff — waiting to test the Chosen Heir.",
                        motif = ScrollMotif.FLOODED_SKY,
                        durationSec = 4.6f,
                    ),
                ),
            ),
            phase2Cutscene = CutsceneDef(
                id = "finale_p2",
                isPhase2Cutaway = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "PHASE II · MIRROR SOVEREIGN",
                        title = "CROWN AWAKENED",
                        narration = "Golden rays pierce the flooded sky as the Sentinel fights with the legend's full fury!",
                        motif = ScrollMotif.SOVEREIGN_CROWN,
                        durationSec = 2.6f,
                    ),
                ),
            ),
            outroCutscene = CutsceneDef(
                id = "finale_outro",
                grantsRelicId = 6,
                isFinale = true,
                slides = listOf(
                    CutsceneSlide(
                        eyebrow = "FINALE · THE CROWN & FREEDOM",
                        title = "SIX RELICS UNITED",
                        narration = "The stone seal shatters into rising golden dawn. All Six Sacred Relics converge — the golden headband glints softly before drifting free into the wind.",
                        motif = ScrollMotif.SOVEREIGN_CROWN,
                        durationSec = 6.8f,
                    ),
                    CutsceneSlide(
                        eyebrow = "SECRET ENDING HOOK",
                        title = "BEYOND THE CLOUDS",
                        narration = "Though the crown falls, a quiet echo lingers across the peaks. New chronicles await those who choose freedom over heaven's throne.",
                        motif = ScrollMotif.CLOUD_WARRIOR,
                        durationSec = 6.5f,
                    ),
                ),
            ),
        ),
    )

    fun getChapter(index: Int): ChapterDef = chapters[index.coerceIn(0, chapters.lastIndex)]
}

/**
 * Lightweight local SharedPreferences store persisting unlocked chapters,
 * the 6 Sacred Relics, spell unlocks, and Keeper's Shrine checkpoint.
 */
class StoryProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("mythic_staff_story", Context.MODE_PRIVATE)

    var prologueSeen: Boolean
        get() = prefs.getBoolean("prologue_seen", false)
        set(value) = prefs.edit().putBoolean("prologue_seen", value).apply()

    var unlockedChapters: Int
        get() = prefs.getInt("unlocked_chapters", 1).coerceIn(1, ChapterRegistry.chapters.size)
        set(value) = prefs.edit().putInt("unlocked_chapters", value.coerceIn(1, ChapterRegistry.chapters.size)).apply()

    var lastChapterIndex: Int
        get() = prefs.getInt("last_chapter", 0).coerceIn(0, ChapterRegistry.chapters.lastIndex)
        set(value) = prefs.edit().putInt("last_chapter", value).apply()

    var cloudStepUnlocked: Boolean
        get() = prefs.getBoolean("cloud_step_unlocked", true)
        set(value) = prefs.edit().putBoolean("cloud_step_unlocked", value).apply()

    fun getCollectedRelics(): Set<Int> {
        val raw = prefs.getString("relics", "") ?: ""
        if (raw.isBlank()) return emptySet()
        return raw.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun addRelic(id: Int) {
        val updated = getCollectedRelics().toMutableSet().apply { add(id) }
        prefs.edit().putString("relics", updated.sorted().joinToString(",")).apply()
    }
}
