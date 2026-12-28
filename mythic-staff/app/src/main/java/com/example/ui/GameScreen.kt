package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameGLSurfaceView
import com.example.game.GamePhase
import com.example.game.GraphicsQuality
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.RadiantGold
import kotlin.math.sqrt

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onSurfaceCreated: (GameGLSurfaceView) -> Unit,
) {
    val state by viewModel.hudState.collectAsStateWithLifecycle()

    // Back button cleanly pauses or resumes
    BackHandler(enabled = state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED) {
        viewModel.togglePause()
    }

    var joyActive by remember { mutableStateOf(false) }
    var joyCenter by remember { mutableStateOf(Offset.Zero) }
    var joyKnob by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianInk)) {
        // 1. Live 60-FPS OpenGL ES PBR 3D World
        AndroidView(
            factory = { ctx ->
                GameGLSurfaceView(ctx, viewModel.simulation).also { onSurfaceCreated(it) }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Multi-Touch Gesture Layer (Left half = Floating Joystick, Right half = Camera Orbit)
        if (state.phase == GamePhase.PLAYING) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Thumb Floating Virtual Joystick
                Box(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            val maxRadiusPx = 120f
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                joyActive = true
                                joyCenter = down.position
                                joyKnob = down.position
                                val pointerId = down.id
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                    if (change == null || !change.pressed) break
                                    val delta = change.position - joyCenter
                                    val dist = sqrt(delta.x * delta.x + delta.y * delta.y)
                                    val clamped = if (dist > maxRadiusPx) {
                                        Offset(delta.x / dist * maxRadiusPx, delta.y / dist * maxRadiusPx)
                                    } else {
                                        delta
                                    }
                                    joyKnob = joyCenter + clamped
                                    viewModel.setMoveInput(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                                } while (true)
                                joyActive = false
                                viewModel.setMoveInput(0f, 0f)
                            }
                        },
                )

                // Right Screen Camera Orbit Drag (automatically ignored while Locked-On)
                Box(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var prev = down.position
                                val pointerId = down.id
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                    if (change == null || !change.pressed) break
                                    val d = change.position - prev
                                    prev = change.position
                                    viewModel.addCameraDrag(d.x, d.y)
                                } while (true)
                            }
                        },
                )
            }

            // Render Floating Joystick Ring
            if (joyActive) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = ObsidianInk.copy(alpha = 0.35f),
                        radius = 52.dp.toPx(),
                        center = joyCenter,
                    )
                    drawCircle(
                        color = AntiqueGold.copy(alpha = 0.65f),
                        radius = 52.dp.toPx(),
                        center = joyCenter,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                    drawCircle(
                        color = RadiantGold.copy(alpha = 0.85f),
                        radius = 22.dp.toPx(),
                        center = joyKnob,
                    )
                }
            }
        }

        // 3. Screen Feedback Flashes (Perfect Dodge Gold Flash / Damage Vignette)
        if (state.perfectDodgeFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.Transparent,
                                RadiantGold.copy(alpha = state.perfectDodgeFlash * 0.42f),
                            ),
                        ),
                    ),
            )
        }
        if (state.damageVignette > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.Transparent,
                                CrimsonBright.copy(alpha = state.damageVignette * 0.48f),
                            ),
                        ),
                    ),
            )
        }

        // 4. Phase-Specific Overlays
        when (state.phase) {
            GamePhase.TITLE -> {
                TitleOverlay(
                    collectedRelics = state.collectedRelics,
                    onBegin = viewModel::startGame,
                    onOpenChapters = { viewModel.openChapterSelect(true) },
                )
            }

            GamePhase.CUTSCENE -> {
                state.activeCutscene?.let { cs ->
                    PaintedScrollCutsceneOverlay(
                        cutscene = cs,
                        slideIndex = state.cutsceneSlideIndex,
                        collectedRelics = state.collectedRelics,
                        onAdvance = viewModel::advanceCutscene,
                        onSkip = viewModel::skipCutscene,
                    )
                }
            }

            GamePhase.PLAYING -> {
                GameplayHud(
                    state = state,
                    onPause = viewModel::togglePause,
                    onMute = viewModel::toggleMute,
                    onLight = viewModel::pressLight,
                    onHeavy = viewModel::pressHeavy,
                    onDodge = viewModel::pressDodge,
                    onLockOn = viewModel::pressLockOn,
                    onGourd = viewModel::pressGourd,
                    onImmobilize = viewModel::pressImmobilize,
                    onCloudStep = viewModel::pressCloudStep,
                    onStanceSelect = viewModel::switchStance,
                    onShrineRest = viewModel::pressShrineRest,
                    onOpenChapters = { viewModel.openChapterSelect(true) },
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = 86.dp),
                ) {
                    CalligraphicBanner(type = state.banner, alpha = state.bannerAlpha)
                }
            }

            GamePhase.PAUSED -> {
                GameplayHud(
                    state = state,
                    onPause = viewModel::togglePause,
                    onMute = viewModel::toggleMute,
                    onLight = {}, onHeavy = {}, onDodge = {}, onLockOn = {},
                    onGourd = {}, onImmobilize = {}, onCloudStep = {},
                    onStanceSelect = {}, onShrineRest = {},
                    onOpenChapters = { viewModel.openChapterSelect(true) },
                )
                if (!state.showChapterSelect) {
                    PauseOverlay(
                        state = state,
                        onResume = viewModel::togglePause,
                        onRestart = viewModel::restartGame,
                        onToggleQuality = { q: GraphicsQuality -> viewModel.setQuality(q) },
                        onToggleMute = viewModel::toggleMute,
                        onOpenChapters = { viewModel.openChapterSelect(true) },
                    )
                }
            }

            GamePhase.VICTORY -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OutcomeOverlay(
                        visible = true,
                        isVictory = true,
                        hasNextChapter = state.hasNextChapter,
                        onRestart = viewModel::restartGame,
                        onNextChapter = viewModel::startNextChapter,
                        onOpenChapters = { viewModel.openChapterSelect(true) },
                    )
                }
            }

            GamePhase.DEFEAT -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OutcomeOverlay(
                        visible = true,
                        isVictory = false,
                        onRestart = viewModel::restartGame,
                        onOpenChapters = { viewModel.openChapterSelect(true) },
                    )
                }
            }
        }

        // 5. Chapter Select & 6 Sacred Relics Vault modal (accessible from Title, HUD, Pause, Outcome)
        if (state.showChapterSelect) {
            ChapterSelectOverlay(
                state = state,
                onSelectChapter = { idx -> viewModel.startChapter(idx) },
                onReplayPrologue = viewModel::replayPrologue,
                onClose = { viewModel.openChapterSelect(false) },
            )
        }
    }
}
