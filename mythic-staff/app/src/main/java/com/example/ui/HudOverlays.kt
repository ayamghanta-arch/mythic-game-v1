package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.HudSnapshot
import com.example.game.Stance
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BossCrimson
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.DimGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GourdAmber
import com.example.ui.theme.ManaAzure
import com.example.ui.theme.ManaGlow
import com.example.ui.theme.MistIvory
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.PillarBronze
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.StaminaGlow
import com.example.ui.theme.StaminaJade
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.StoneSurface
import com.example.ui.theme.ThrustJade
import com.example.ui.theme.TrailGoldWhite
import com.example.ui.theme.WeatheredSlate
import kotlin.math.roundToInt

@Composable
fun GameplayHud(
    state: HudSnapshot,
    onPause: () -> Unit,
    onMute: () -> Unit,
    onLight: () -> Unit,
    onHeavy: () -> Unit,
    onDodge: () -> Unit,
    onLockOn: () -> Unit,
    onGourd: () -> Unit,
    onImmobilize: () -> Unit,
    onCloudStep: () -> Unit,
    onStanceSelect: (Stance) -> Unit,
    onShrineRest: () -> Unit,
    onOpenChapters: () -> Unit = {},
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()

        // Screen-space Target Lock-On diamond reticle
        if (state.lockOnScreenVisible) {
            val lx = (state.lockScreenX * screenW).roundToInt()
            val ly = (state.lockScreenY * screenH).roundToInt()
            Canvas(
                modifier = Modifier
                    .offset { IntOffset(lx - 22, ly - 22) }
                    .size(44.dp),
            ) {
                val c = size.width * 0.5f
                val r = size.width * 0.28f
                val stroke = Stroke(width = 3f)
                drawCircle(color = RadiantGold.copy(alpha = 0.85f), radius = r * 0.4f)
                drawLine(RadiantGold, Offset(c, c - r), Offset(c + r, c), 3f)
                drawLine(RadiantGold, Offset(c + r, c), Offset(c, c + r), 3f)
                drawLine(RadiantGold, Offset(c, c + r), Offset(c - r, c), 3f)
                drawLine(RadiantGold, Offset(c - r, c), Offset(c, c - r), 3f)
                drawCircle(color = AntiqueGold.copy(alpha = 0.4f), radius = r * 1.15f, style = stroke)
            }
        }

        // Floating damage numbers
        for (fd in state.floatingDamages) {
            val fx = (fd.screenX * screenW).roundToInt()
            val fy = (fd.screenY * screenH).roundToInt()
            Text(
                text = fd.amount.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (fd.isCrit) 21.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = when {
                    fd.isPlayerDamage -> CrimsonBright.copy(alpha = fd.alpha)
                    fd.isCrit -> RadiantGold.copy(alpha = fd.alpha)
                    else -> MistIvory.copy(alpha = fd.alpha)
                },
                modifier = Modifier.offset { IntOffset(fx - 20, fy - 16) },
            )
        }

        // Main safe-area HUD layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Top-Center Boss Health Bar (ONLY shown during Boss Arena duel)
            AnimatedVisibility(
                visible = state.bossVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                BossHealthBar(state = state)
            }

            // Top-Left compact Chapter & Relic indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianInk.copy(alpha = 0.56f))
                    .border(0.6.dp, StoneBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = state.chapterLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = RadiantGold,
                )
                Text(
                    text = "· ${state.collectedRelics.size}/6",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedParchment,
                )
            }

            // Top-Right Minimal Chapter Select, Audio Mute & Pause icons
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onOpenChapters,
                    modifier = Modifier.testTag("hud_chapters_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = stringResource(R.string.cd_chapters),
                        tint = AntiqueGold,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(
                    onClick = onMute,
                    modifier = Modifier.testTag("mute_button"),
                ) {
                    Icon(
                        imageVector = if (state.audioMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_mute),
                        tint = MistIvory.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onPause,
                    modifier = Modifier.testTag("pause_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = RadiantGold,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Bottom-Left Vitality Cluster + Healing Gourd
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedVisibility(visible = state.nearShrine) {
                    ShrinePromptChip(onClick = onShrineRest)
                }
                VitalityCluster(state = state, onGourd = onGourd)
            }

            // Bottom-Right Focus Orbs, Stance Pill, Spells & Combat Buttons
            RightCombatCluster(
                state = state,
                onLight = onLight,
                onHeavy = onHeavy,
                onDodge = onDodge,
                onLockOn = onLockOn,
                onImmobilize = onImmobilize,
                onCloudStep = onCloudStep,
                onStanceSelect = onStanceSelect,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun BossHealthBar(state: HudSnapshot) {
    val hpFrac = (state.bossHp / state.bossMaxHp).coerceIn(0f, 1f)
    val trailFrac = (state.bossHpTrail / state.bossMaxHp).coerceIn(0f, 1f)
    val poiseFrac = (state.bossPoise / state.bossMaxPoise).coerceIn(0f, 1f)
    val borderColor = if (state.bossPhase == 2) EmberOrange else StoneBorder

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth(0.56f)
            .padding(top = 2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = state.bossDisplayName,
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.0.sp),
                color = if (state.bossPhase == 2) RadiantGold else MistIvory,
            )
            if (state.bossPhase == 2) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(EmberOrange.copy(alpha = 0.25f))
                        .border(0.5.dp, EmberOrange, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "II",
                        style = MaterialTheme.typography.labelSmall,
                        color = RadiantGold,
                    )
                }
            }
        }
        Text(
            text = state.bossDisplayTitle,
            style = MaterialTheme.typography.labelSmall,
            color = MutedParchment,
        )
        Spacer(modifier = Modifier.height(5.dp))

        // Main sleek Boss HP Bar with delayed gold-white drain
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ObsidianInk.copy(alpha = 0.78f))
                .border(1.dp, borderColor, RoundedCornerShape(2.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(trailFrac)
                    .height(10.dp)
                    .background(TrailGoldWhite.copy(alpha = 0.85f)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(hpFrac)
                    .height(10.dp)
                    .background(
                        Brush.horizontalGradient(
                            if (state.bossPhase == 2) listOf(BossCrimson, EmberOrange)
                            else listOf(BossCrimson, CrimsonBright),
                        ),
                    ),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        // Subtle Poise / Stagger meter
        Box(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ObsidianInk.copy(alpha = 0.55f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (state.bossStaggered) 0f else poiseFrac)
                    .height(2.5.dp)
                    .background(if (state.bossImmobilized) RadiantGold else AntiqueGold.copy(alpha = 0.72f)),
            )
        }
    }
}

@Composable
private fun ShrinePromptChip(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("shrine_rest_button")
            .clip(RoundedCornerShape(20.dp))
            .background(WeatheredSlate.copy(alpha = 0.88f))
            .border(1.dp, AntiqueGold, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Spa,
            contentDescription = null,
            tint = RadiantGold,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.btn_shrine),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
            color = RadiantGold,
        )
    }
}

@Composable
private fun VitalityCluster(state: HudSnapshot, onGourd: () -> Unit) {
    val hpFrac = (state.playerHp / state.playerMaxHp).coerceIn(0f, 1f)
    val hpTrailFrac = (state.playerHpTrail / state.playerMaxHp).coerceIn(0f, 1f)
    val stamFrac = (state.playerStamina / state.playerMaxStamina).coerceIn(0f, 1f)
    val manaFrac = (state.playerMana / state.playerMaxMana).coerceIn(0f, 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Healing Gourd Button with Sips Counter (48.dp+ touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .testTag("gourd_button")
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            if (state.gourdSips > 0) GourdAmber.copy(alpha = 0.36f) else StoneSurface.copy(alpha = 0.4f),
                            ObsidianInk.copy(alpha = 0.86f),
                        ),
                    ),
                )
                .border(
                    width = 1.5.dp,
                    color = if (state.gourdSips > 0) AntiqueGold else StoneBorder.copy(alpha = 0.5f),
                    shape = CircleShape,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = RadiantGold),
                    onClick = onGourd,
                ),
        ) {
            Icon(
                imageVector = Icons.Filled.LocalDrink,
                contentDescription = stringResource(R.string.cd_gourd),
                tint = if (state.gourdSips > 0) RadiantGold else MutedParchment.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(ObsidianInk)
                    .border(0.8.dp, AntiqueGold, CircleShape),
            ) {
                Text(
                    text = state.gourdSips.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (state.gourdSips > 0) MistIvory else MutedParchment,
                )
            }
        }

        // Stacked HP, Stamina, Mana bars
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            // HP Bar with smooth delayed white/gold damage drain
            Box(
                modifier = Modifier
                    .width(196.dp)
                    .height(11.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ObsidianInk.copy(alpha = 0.78f))
                    .border(1.dp, StoneBorder, RoundedCornerShape(2.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(hpTrailFrac)
                        .height(11.dp)
                        .background(TrailGoldWhite.copy(alpha = 0.85f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(hpFrac)
                        .height(11.dp)
                        .background(Brush.horizontalGradient(listOf(CrimsonVital, CrimsonBright))),
                )
            }

            // Stamina Bar (golden-green thin strip)
            Box(
                modifier = Modifier
                    .width(166.dp)
                    .height(5.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ObsidianInk.copy(alpha = 0.76f))
                    .border(0.6.dp, StoneBorder.copy(alpha = 0.8f), RoundedCornerShape(2.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(stamFrac)
                        .height(5.5.dp)
                        .background(Brush.horizontalGradient(listOf(StaminaJade, StaminaGlow))),
                )
            }

            // Mana Bar (glowing azure-blue thin strip)
            Box(
                modifier = Modifier
                    .width(142.dp)
                    .height(5.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ObsidianInk.copy(alpha = 0.76f))
                    .border(0.6.dp, StoneBorder.copy(alpha = 0.8f), RoundedCornerShape(2.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(manaFrac)
                        .height(5.5.dp)
                        .background(Brush.horizontalGradient(listOf(ManaAzure, ManaGlow))),
                )
            }
        }
    }
}

@Composable
private fun RightCombatCluster(
    state: HudSnapshot,
    onLight: () -> Unit,
    onHeavy: () -> Unit,
    onDodge: () -> Unit,
    onLockOn: () -> Unit,
    onImmobilize: () -> Unit,
    onCloudStep: () -> Unit,
    onStanceSelect: (Stance) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Spell Bar + Focus Orbs / Stance Pill row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SpellButton(
                label = stringResource(R.string.spell_immobilize),
                icon = Icons.Filled.Lock,
                cooldown = state.immobilizeCooldown,
                maxCooldown = state.immobilizeMaxCooldown,
                ready = state.playerMana >= 28f && state.immobilizeCooldown <= 0f,
                accentColor = RadiantGold,
                contentDesc = stringResource(R.string.cd_immobilize),
                testTag = "spell_immobilize_button",
                onClick = onImmobilize,
            )
            SpellButton(
                label = stringResource(R.string.spell_cloud_step),
                icon = Icons.Filled.Cloud,
                cooldown = state.cloudStepCooldown,
                maxCooldown = state.cloudStepMaxCooldown,
                ready = state.playerMana >= 24f && state.cloudStepCooldown <= 0f,
                accentColor = ManaGlow,
                contentDesc = stringResource(R.string.cd_cloud_step),
                testTag = "spell_cloud_step_button",
                onClick = onCloudStep,
            )

            // Focus Ring + 3 Glowing Orbs
            FocusGauge(focusMeter = state.focusMeter, focusOrbs = state.focusOrbs)
        }

        // Compact 3-Stance Pill Toggle
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianInk.copy(alpha = 0.72f))
                .border(0.8.dp, StoneBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 3.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Stance.entries.forEach { st ->
                val selected = st == state.stance
                val accent = when (st) {
                    Stance.SMASH -> RadiantGold
                    Stance.PILLAR -> PillarBronze
                    Stance.THRUST -> ThrustJade
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stance_${st.name.lowercase()}_button")
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) accent.copy(alpha = 0.26f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) accent else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onStanceSelect(st) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = st.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) accent else MutedParchment,
                    )
                }
            }
        }

        // Main Right-Thumb Action Buttons (Ergonomic arc layout)
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Lock-On toggle
            ActionCircleButton(
                size = 48.dp,
                icon = if (state.isLockedOn) Icons.Filled.CenterFocusStrong else Icons.Outlined.CenterFocusWeak,
                label = stringResource(R.string.btn_lock),
                accent = if (state.isLockedOn) RadiantGold else MutedParchment,
                glow = state.isLockedOn,
                contentDesc = stringResource(R.string.cd_lock_on),
                testTag = "lock_on_button",
                onClick = onLockOn,
            )

            // Dodge button
            ActionCircleButton(
                size = 56.dp,
                icon = Icons.Filled.FastForward,
                label = stringResource(R.string.btn_dodge),
                accent = MistIvory,
                glow = false,
                contentDesc = stringResource(R.string.cd_dodge),
                testTag = "dodge_button",
                onClick = onDodge,
            )

            // Heavy Focus Slam button (lights up golden when Focus Orb ready!)
            ActionCircleButton(
                size = 62.dp,
                icon = Icons.Filled.Whatshot,
                label = if (state.focusOrbs > 0) "${stringResource(R.string.btn_heavy)} ×${state.focusOrbs}" else stringResource(R.string.btn_heavy),
                accent = if (state.focusOrbs > 0) RadiantGold else AntiqueGold,
                glow = state.focusOrbs > 0,
                contentDesc = stringResource(R.string.cd_heavy_attack),
                testTag = "heavy_attack_button",
                onClick = onHeavy,
            )

            // Primary Light Attack button
            ActionCircleButton(
                size = 74.dp,
                icon = Icons.Filled.Bolt,
                label = stringResource(R.string.btn_light),
                accent = TrailGoldWhite,
                glow = true,
                contentDesc = stringResource(R.string.cd_light_attack),
                testTag = "light_attack_button",
                onClick = onLight,
            )
        }
    }
}

@Composable
private fun FocusGauge(focusMeter: Float, focusOrbs: Int) {
    val ringProgress = (focusMeter % 1f).let { if (focusOrbs >= 3) 1f else it }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianInk.copy(alpha = 0.72f))
            .border(0.8.dp, DimGold, RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        // Circular Focus Charge Ring
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(30.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = StoneSurface,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawArc(
                    color = if (focusOrbs > 0) RadiantGold else AntiqueGold,
                    startAngle = -90f,
                    sweepAngle = 360f * ringProgress,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Text(
                text = focusOrbs.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = if (focusOrbs > 0) RadiantGold else MutedParchment,
            )
        }
        // 3 Glowing Focus Orbs
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 1..3) {
                val lit = focusOrbs >= i
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .shadow(if (lit) 6.dp else 0.dp, CircleShape, ambientColor = RadiantGold, spotColor = RadiantGold)
                        .clip(CircleShape)
                        .background(
                            if (lit) Brush.radialGradient(listOf(MistIvory, RadiantGold, EmberOrange))
                            else Brush.radialGradient(listOf(StoneSurface, ObsidianInk)),
                        )
                        .border(0.8.dp, if (lit) RadiantGold else StoneBorder, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun SpellButton(
    label: String,
    icon: ImageVector,
    cooldown: Float,
    maxCooldown: Float,
    ready: Boolean,
    accentColor: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val cdFrac = if (maxCooldown > 0f) (cooldown / maxCooldown).coerceIn(0f, 1f) else 0f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .background(ObsidianInk.copy(alpha = 0.80f))
            .border(
                width = 1.2.dp,
                color = if (ready) accentColor else StoneBorder.copy(alpha = 0.55f),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentColor),
                onClick = onClick,
            ),
    ) {
        if (cooldown > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = accentColor.copy(alpha = 0.25f),
                    startAngle = -90f,
                    sweepAngle = 360f * cdFrac,
                    useCenter = true,
                    size = Size(size.width, size.height),
                )
            }
            Text(
                text = "%.0f".format(cooldown),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MistIvory,
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = if (ready) accentColor else MutedParchment.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label.take(3),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                    color = if (ready) MistIvory.copy(alpha = 0.85f) else MutedParchment.copy(alpha = 0.45f),
                )
            }
        }
    }
}

@Composable
private fun ActionCircleButton(
    size: Dp,
    icon: ImageVector,
    label: String,
    accent: Color,
    glow: Boolean,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .testTag(testTag)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        if (glow) accent.copy(alpha = 0.28f) else StoneSurface.copy(alpha = 0.55f),
                        ObsidianInk.copy(alpha = 0.86f),
                    ),
                ),
            )
            .border(
                width = if (glow) 1.6.dp else 1.dp,
                color = if (glow) accent else StoneBorder,
                shape = CircleShape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accent),
                onClick = onClick,
            ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = accent,
                modifier = Modifier.size(if (size >= 70.dp) 26.dp else 20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold),
                color = MistIvory.copy(alpha = 0.90f),
            )
        }
    }
}
