package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BannerType
import com.example.game.GraphicsQuality
import com.example.game.HudSnapshot
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.DimGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MistIvory
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.StoneSurface
import com.example.ui.theme.WeatheredSlate

@Composable
fun TitleOverlay(
    collectedRelics: Set<Int> = emptySet(),
    onBegin: () -> Unit,
    onOpenChapters: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianInk.copy(alpha = 0.50f),
                        Color.Transparent,
                        ObsidianInk.copy(alpha = 0.78f),
                    ),
                ),
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, AntiqueGold, Color.Transparent))),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.game_title),
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                color = RadiantGold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.game_subtitle),
                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.6.sp),
                color = MistIvory.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            RelicsMiniStrip(collectedRelics = collectedRelics)
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, AntiqueGold, Color.Transparent))),
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onBegin,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = ObsidianInk,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("enter_arena_button")
                        .border(1.dp, RadiantGold, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.btn_begin),
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.2.sp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    )
                }
                OutlinedButton(
                    onClick = onOpenChapters,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("title_chapters_button")
                        .border(0.8.dp, AntiqueGold.copy(alpha = 0.7f), RoundedCornerShape(4.dp)),
                ) {
                    Text(
                        text = stringResource(R.string.btn_chapters),
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.8.sp),
                        color = RadiantGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.controls_hint),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = MutedParchment.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp),
        )
    }
}

@Composable
fun CalligraphicBanner(type: BannerType, alpha: Float) {
    if (type == BannerType.NONE || alpha <= 0.02f) return
    val textRes = when (type) {
        BannerType.VANQUISHED -> R.string.banner_vanquished
        BannerType.DEFEATED -> R.string.banner_defeated
        BannerType.PHASE_TWO -> R.string.banner_phase_two
        BannerType.PERFECT_DODGE -> R.string.banner_perfect_dodge
        BannerType.STAGGERED -> R.string.banner_staggered
        BannerType.IMMOBILIZED -> R.string.banner_immobilized
        BannerType.SHRINE_RESTED -> R.string.banner_shrine_rested
        BannerType.NONE -> return
    }
    val textColor = when (type) {
        BannerType.DEFEATED -> CrimsonBright
        BannerType.PHASE_TWO -> EmberOrange
        else -> RadiantGold
    }
    val isMajor = type == BannerType.VANQUISHED || type == BannerType.DEFEATED

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        ObsidianInk.copy(alpha = if (isMajor) 0.82f else 0.52f),
                        ObsidianInk.copy(alpha = if (isMajor) 0.82f else 0.52f),
                        Color.Transparent,
                    ),
                ),
            )
            .padding(vertical = if (isMajor) 22.dp else 10.dp),
    ) {
        Text(
            text = stringResource(textRes),
            style = (if (isMajor) MaterialTheme.typography.displayMedium else MaterialTheme.typography.titleLarge)
                .copy(letterSpacing = if (isMajor) 5.sp else 3.sp),
            color = textColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PauseOverlay(
    state: HudSnapshot,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleQuality: (GraphicsQuality) -> Unit,
    onToggleMute: () -> Unit,
    onOpenChapters: () -> Unit = {},
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianInk.copy(alpha = 0.68f)),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(WeatheredSlate.copy(alpha = 0.96f))
                .border(1.dp, AntiqueGold, RoundedCornerShape(8.dp))
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.pause_title),
                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 3.sp),
                color = RadiantGold,
            )

            // Graphics Quality Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.quality_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedParchment,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        val active = state.quality == q
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("quality_${q.name.lowercase()}_button")
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) DimGold.copy(alpha = 0.45f) else StoneSurface)
                                .border(0.8.dp, if (active) RadiantGold else StoneBorder, RoundedCornerShape(4.dp))
                                .clickable { onToggleQuality(q) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (q == GraphicsQuality.HIGH) "HIGH" else "60 FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) RadiantGold else MutedParchment,
                            )
                        }
                    }
                }
            }

            // Audio Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.audio_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedParchment,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pause_audio_toggle")
                        .clip(RoundedCornerShape(4.dp))
                        .background(StoneSurface)
                        .border(0.8.dp, if (!state.audioMuted) AntiqueGold else StoneBorder, RoundedCornerShape(4.dp))
                        .clickable(onClick = onToggleMute)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(if (state.audioMuted) R.string.audio_off else R.string.audio_on),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!state.audioMuted) RadiantGold else MutedParchment,
                    )
                }
            }

            Text(
                text = "${state.fps} FPS · ${state.quality.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedParchment.copy(alpha = 0.72f),
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onOpenChapters,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pause_chapters_button"),
            ) {
                Text(
                    text = "${stringResource(R.string.btn_chapters)} (${state.collectedRelics.size}/6)",
                    style = MaterialTheme.typography.labelLarge,
                    color = RadiantGold,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pause_restart_button"),
                ) {
                    Text(
                        text = "RESTART",
                        style = MaterialTheme.typography.labelLarge,
                        color = MistIvory,
                    )
                }
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = ObsidianInk),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pause_resume_button"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_resume),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun OutcomeOverlay(
    visible: Boolean,
    isVictory: Boolean,
    hasNextChapter: Boolean = false,
    onRestart: () -> Unit,
    onNextChapter: () -> Unit = {},
    onOpenChapters: () -> Unit = {},
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CalligraphicBanner(
                type = if (isVictory) BannerType.VANQUISHED else BannerType.DEFEATED,
                alpha = 1f,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenChapters,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("outcome_chapters_button"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_chapters),
                        style = MaterialTheme.typography.labelLarge,
                        color = RadiantGold,
                    )
                }
                Button(
                    onClick = if (isVictory && hasNextChapter) onNextChapter else onRestart,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = ObsidianInk),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reface_warden_button")
                        .border(1.dp, RadiantGold, RoundedCornerShape(4.dp)),
                ) {
                    Text(
                        text = stringResource(
                            if (isVictory && hasNextChapter) R.string.btn_next_chapter else R.string.btn_restart,
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
