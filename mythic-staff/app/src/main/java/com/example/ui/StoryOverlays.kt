package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ChapterRegistry
import com.example.game.CutsceneDef
import com.example.game.CutsceneSlide
import com.example.game.HudSnapshot
import com.example.game.ScrollMotif
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DimGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MistIvory
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.StoneSurface
import com.example.ui.theme.WeatheredSlate
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed ink-wash / painted-scroll cinematic cutscene overlay.
 * Preserves live 3D arena camera swoop underneath during boss intros & Phase 2 cutaways,
 * while painting evocative gilded scroll artwork for Prologue, Relic Finale & Secret Ending.
 */
@Composable
fun PaintedScrollCutsceneOverlay(
    cutscene: CutsceneDef,
    slideIndex: Int,
    collectedRelics: Set<Int>,
    onAdvance: () -> Unit,
    onSkip: () -> Unit,
) {
    val slide = cutscene.slides.getOrElse(slideIndex) { cutscene.slides.first() }
    val isCompactCutaway = cutscene.isPhase2Cutaway || cutscene.isBossIntro

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isCompactCutaway) {
                    Brush.verticalGradient(
                        listOf(
                            ObsidianInk.copy(alpha = 0.72f),
                            Color.Transparent,
                            ObsidianInk.copy(alpha = 0.84f),
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF090705).copy(alpha = 0.88f),
                            Color(0xFF17120C).copy(alpha = 0.80f),
                            Color(0xFF090705).copy(alpha = 0.94f),
                        ),
                    )
                },
            )
            .clickable(onClick = onAdvance),
    ) {
        // Painted-Scroll background artwork (Prologue / Relic Finale / Crown Ending)
        if (!isCompactCutaway) {
            AnimatedContent(
                targetState = slide,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "scroll_motif",
            ) { currentSlide ->
                ScrollMotifCanvas(motif = currentSlide.motif, modifier = Modifier.fillMaxSize())
            }
        }

        // Top & Bottom letterbox cinema bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactCutaway) 38.dp else 48.dp)
                .background(ObsidianInk.copy(alpha = 0.92f))
                .align(Alignment.TopCenter),
        ) {
            // Subtle progress dots for multi-slide cutscenes
            if (cutscene.slides.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    for (i in cutscene.slides.indices) {
                        Box(
                            modifier = Modifier
                                .width(if (i == slideIndex) 26.dp else 10.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (i == slideIndex) RadiantGold else StoneBorder),
                        )
                    }
                }
            }

            // Skip Button (48.dp touch target)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .minimumInteractiveComponentSize()
                    .testTag("cutscene_skip_button")
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.btn_skip),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp, letterSpacing = 1.6.sp),
                    color = MutedParchment,
                )
            }
        }

        // Bottom narrative ribbon + Relic reveal
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            ObsidianInk.copy(alpha = 0.88f),
                            ObsidianInk.copy(alpha = 0.96f),
                        ),
                    ),
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 42.dp, vertical = 18.dp),
        ) {
            // Show granted Sacred Relic badge when unveiling a relic!
            cutscene.grantsRelicId?.let { rid ->
                val relic = ChapterRegistry.allRelics.firstOrNull { it.id == rid }
                if (relic != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(relic.colorHex).copy(alpha = 0.18f))
                            .border(1.dp, Color(relic.colorHex), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color(relic.colorHex),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${relic.name.uppercase()} · ${relic.subtitle.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                            ),
                            color = RadiantGold,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Text(
                text = slide.eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.4.sp),
                color = AntiqueGold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = slide.title,
                style = (if (isCompactCutaway) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displayMedium)
                    .copy(letterSpacing = 3.2.sp),
                color = RadiantGold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = slide.narration,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 20.sp),
                color = MistIvory.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.84f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            // 6 Sacred Relics strip during Prologue / Relic / Finale scrolls
            if (!isCompactCutaway) {
                RelicsMiniStrip(
                    collectedRelics = collectedRelics,
                    highlightId = cutscene.grantsRelicId,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cutscene_next_button")
                    .clickable(onClick = onAdvance)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (slideIndex + 1 < cutscene.slides.size) stringResource(R.string.btn_next_slide) else stringResource(R.string.btn_continue),
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp, fontSize = 10.5.sp),
                    color = RadiantGold,
                )
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = RadiantGold,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ScrollMotifCanvas(motif: ScrollMotif, modifier: Modifier = Modifier) {
    val accent = when (motif) {
        ScrollMotif.CLOUD_WARRIOR, ScrollMotif.SOVEREIGN_CROWN -> Color(0xFFFFD877)
        ScrollMotif.HEAVENLY_SEAL -> Color(0xFFE0F2FE)
        ScrollMotif.BURNING_TEMPLE, ScrollMotif.ASHEN_VOLCANO -> EmberOrange
        ScrollMotif.SANDSTORM_CITADEL -> Color(0xFFE8B84B)
        ScrollMotif.FROZEN_MONASTERY -> Color(0xFF7EC8E3)
        ScrollMotif.SILK_CAVERNS -> Color(0xFFB388FF)
        ScrollMotif.FLOODED_SKY -> Color(0xFFD6E4F0)
        ScrollMotif.SCATTERED_RELICS, ScrollMotif.RELIC_VESSEL -> RadiantGold
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.40f

        // Halo aura behind central scroll silhouette
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(cx, cy),
                radius = h * 0.48f,
            ),
            radius = h * 0.48f,
            center = Offset(cx, cy),
        )

        // Stylized ink-wash mountain peaks silhouette
        val ridge = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.28f, h * 0.58f)
            lineTo(w * 0.46f, h * 0.30f)
            lineTo(w * 0.58f, h * 0.48f)
            lineTo(w * 0.74f, h * 0.26f)
            lineTo(w * 0.89f, h * 0.52f)
            lineTo(w, h * 0.38f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(ridge, color = Color(0xFF0E0B08).copy(alpha = 0.72f))

        // Painted scroll circular glyph + motif centerpiece
        val ringR = h * 0.22f
        drawCircle(color = accent.copy(alpha = 0.45f), radius = ringR, center = Offset(cx, cy), style = Stroke(2.2f))
        drawCircle(color = accent.copy(alpha = 0.18f), radius = ringR * 1.24f, center = Offset(cx, cy), style = Stroke(1.2f))

        when (motif) {
            ScrollMotif.SCATTERED_RELICS, ScrollMotif.RELIC_VESSEL -> {
                for (i in 0 until 6) {
                    val a = i * (Math.PI / 3.0) - Math.PI / 2.0
                    val rx = cx + cos(a).toFloat() * ringR
                    val ry = cy + sin(a).toFloat() * ringR
                    drawCircle(color = accent, radius = 9f, center = Offset(rx, ry))
                    drawCircle(color = accent.copy(alpha = 0.35f), radius = 19f, center = Offset(rx, ry))
                }
            }
            ScrollMotif.HEAVENLY_SEAL -> {
                // Blinding crossed seal beams
                drawLine(accent.copy(alpha = 0.75f), Offset(cx - ringR * 1.6f, cy), Offset(cx + ringR * 1.6f, cy), 3.5f)
                drawLine(accent.copy(alpha = 0.75f), Offset(cx, cy - ringR * 1.5f), Offset(cx, cy + ringR * 1.5f), 3.5f)
            }
            ScrollMotif.SOVEREIGN_CROWN -> {
                val crown = Path().apply {
                    moveTo(cx - 56f, cy + 16f)
                    lineTo(cx - 46f, cy - 28f)
                    lineTo(cx - 16f, cy - 4f)
                    lineTo(cx, cy - 42f)
                    lineTo(cx + 16f, cy - 4f)
                    lineTo(cx + 46f, cy - 28f)
                    lineTo(cx + 56f, cy + 16f)
                    close()
                }
                drawPath(crown, color = accent.copy(alpha = 0.55f), style = Stroke(3.2f))
            }
            else -> {
                // Stylized golden staff vertical motif
                drawLine(accent.copy(alpha = 0.85f), Offset(cx, cy - ringR * 1.1f), Offset(cx, cy + ringR * 1.1f), 5.5f)
                drawCircle(accent, radius = 14f, center = Offset(cx, cy - ringR * 0.82f))
                drawCircle(accent, radius = 14f, center = Offset(cx, cy + ringR * 0.82f))
            }
        }
    }
}

@Composable
fun RelicsMiniStrip(collectedRelics: Set<Int>, highlightId: Int? = null) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChapterRegistry.allRelics.forEach { relic ->
            val owned = collectedRelics.contains(relic.id) || highlightId == relic.id
            val c = Color(relic.colorHex)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (owned) c.copy(alpha = 0.30f) else ObsidianInk.copy(alpha = 0.7f))
                    .border(1.dp, if (owned) c else StoneBorder.copy(alpha = 0.55f), CircleShape),
            ) {
                if (owned) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(c),
                    )
                }
            }
        }
        Text(
            text = "${collectedRelics.size.coerceAtLeast(if (highlightId != null) 1 else 0)}/6 RELICS",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = AntiqueGold,
        )
    }
}

/**
 * Chapter Select & 6 Sacred Relics Vault Overlay.
 * Accessible from Top-Right HUD, Pause menu, and Title screen.
 */
@Composable
fun ChapterSelectOverlay(
    state: HudSnapshot,
    onSelectChapter: (Int) -> Unit,
    onReplayPrologue: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianInk.copy(alpha = 0.82f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(10.dp))
                .background(WeatheredSlate.copy(alpha = 0.96f))
                .border(1.dp, AntiqueGold, RoundedCornerShape(10.dp))
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.chapter_select_title),
                        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.6.sp),
                        color = RadiantGold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    RelicsMiniStrip(collectedRelics = state.collectedRelics)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onReplayPrologue,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("replay_prologue_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_prologue),
                            style = MaterialTheme.typography.labelSmall,
                            color = MistIvory,
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("chapter_select_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = RadiantGold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Scrollable horizontal card strip of Chapters 1..5 + Finale
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                ChapterRegistry.chapters.forEach { ch ->
                    val unlocked = ch.index < state.unlockedChapters || ch.index == 0
                    val isCurrent = ch.index == state.chapterIndex
                    val hasRelic = state.collectedRelics.contains(ch.relic.id)
                    val accent = Color(ch.relic.colorHex)

                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .width(196.dp)
                            .height(152.dp)
                            .testTag("chapter_card_${ch.index}")
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (unlocked) accent.copy(alpha = 0.16f) else StoneSurface.copy(alpha = 0.45f),
                                        ObsidianInk.copy(alpha = 0.92f),
                                    ),
                                ),
                            )
                            .border(
                                width = if (isCurrent) 1.5.dp else 0.8.dp,
                                color = when {
                                    isCurrent -> RadiantGold
                                    unlocked -> accent.copy(alpha = 0.65f)
                                    else -> StoneBorder.copy(alpha = 0.4f)
                                },
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable(enabled = unlocked) { onSelectChapter(ch.index) }
                            .padding(12.dp),
                    ) {
                        Column {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = ch.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                                    color = if (unlocked) accent else MutedParchment.copy(alpha = 0.5f),
                                )
                                if (!unlocked) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = MutedParchment.copy(alpha = 0.5f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else if (hasRelic) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = RadiantGold,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                color = if (unlocked) MistIvory else MutedParchment.copy(alpha = 0.5f),
                            )
                            Text(
                                text = ch.bossName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = if (unlocked) MutedParchment else MutedParchment.copy(alpha = 0.35f),
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (hasRelic) ch.relic.name else ch.relic.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = if (hasRelic) RadiantGold else MutedParchment.copy(alpha = 0.7f),
                            )
                            if (unlocked) {
                                Text(
                                    text = if (isCurrent) "ACTIVE" else "PLAY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (isCurrent) RadiantGold else accent,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = state.shrineEpigraph,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                color = MutedParchment.copy(alpha = 0.85f),
                maxLines = 2,
            )
        }
    }
}
