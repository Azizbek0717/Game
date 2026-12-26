package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsHockey
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.ArenaTheme
import com.example.game.Difficulty
import com.example.game.GameMode
import com.example.game.PlayerStats
import com.example.ui.components.MenuAtmosphere
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeepNavy
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceMist
import com.example.ui.theme.IceWhite
import com.example.ui.theme.RussoOneFamily
import com.example.ui.theme.TrophyGold

@Composable
fun MenuScreen(
    stats: PlayerStats,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSelectArena: (ArenaTheme) -> Unit,
    onSelectTargetScore: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onStartMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arena_hero_1798320876791)
    } else null

    val infinite = rememberInfiniteTransition(label = "menu_pulse")
    val ctaScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.032f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cta_scale"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "title_glow"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid)
    ) {
        // Full-bleed generated championship arena hero art
        AsyncImage(
            model = R.drawable.img_arena_hero_1798320876791,
            contentDescription = stringResource(R.string.cd_hero_arena),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Atmospheric readability gradient over the arena image
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ArenaVoid.copy(alpha = 0.72f),
                            ArenaDeepNavy.copy(alpha = 0.42f),
                            ArenaVoid.copy(alpha = 0.82f),
                            ArenaVoid.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // Sweeping volumetric spotlights & drifting snow/frost
        MenuAtmosphere(modifier = Modifier.fillMaxSize())

        // Foreground Menu Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Row (Sound & Haptic toggles)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArenaSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsHockey,
                            contentDescription = null,
                            tint = IceCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.subtitle_arena),
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhite
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassIconButton(
                        icon = if (stats.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        active = stats.soundEnabled,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        testTag = "menu_sound_toggle",
                        onClick = onToggleSound
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Vibration,
                        active = stats.hapticsEnabled,
                        contentDescription = stringResource(R.string.cd_haptic_toggle),
                        testTag = "menu_haptic_toggle",
                        onClick = onToggleHaptics
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Hero Title Block
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(width = 240.dp, height = 74.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(IceCyan.copy(alpha = glowAlpha * 0.35f), Color.Transparent)
                            )
                        )
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "GLACIER",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = RussoOneFamily,
                            fontSize = 46.sp,
                            letterSpacing = 4.sp,
                            brush = Brush.verticalGradient(
                                colors = listOf(IceWhite, IceCyan)
                            )
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "FURY",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = RussoOneFamily,
                            fontSize = 54.sp,
                            lineHeight = 52.sp,
                            letterSpacing = 8.sp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(BlazeOrange, TrophyGold, BlazeOrange)
                            )
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 0.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact Record Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RecordChip(
                    icon = Icons.Rounded.EmojiEvents,
                    iconTint = TrophyGold,
                    value = stats.totalWins.toString(),
                    label = stringResource(R.string.label_wins),
                    modifier = Modifier.weight(1f)
                )
                RecordChip(
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = BlazeOrange,
                    value = "×${stats.bestStreak}",
                    label = stringResource(R.string.label_streak),
                    modifier = Modifier.weight(1f)
                )
                RecordChip(
                    icon = Icons.Rounded.Bolt,
                    iconTint = IceCyan,
                    value = if (stats.fastestShotKmh > 0) "${stats.fastestShotKmh}" else "—",
                    label = stringResource(R.string.label_max_speed),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main Glass Selector Panel
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ArenaDeepNavy.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.85f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Game Mode Selector
                    SectionHeader(text = stringResource(R.string.label_mode))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeChip(
                            title = stringResource(R.string.mode_vs_ai),
                            icon = Icons.Rounded.SmartToy,
                            selected = stats.selectedMode == GameMode.VS_AI,
                            onClick = { onSelectMode(GameMode.VS_AI) },
                            testTag = "mode_vs_ai",
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            title = stringResource(R.string.mode_two_player),
                            icon = Icons.Rounded.People,
                            selected = stats.selectedMode == GameMode.TWO_PLAYER,
                            onClick = { onSelectMode(GameMode.TWO_PLAYER) },
                            testTag = "mode_two_player",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // AI Difficulty Selector (shown cleanly for 1v1 Bot mode)
                    AnimatedVisibility(
                        visible = stats.selectedMode == GameMode.VS_AI,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(text = stringResource(R.string.label_difficulty))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Difficulty.entries.forEach { diff ->
                                    val label = when (diff) {
                                        Difficulty.EASY -> stringResource(R.string.diff_easy)
                                        Difficulty.MEDIUM -> stringResource(R.string.diff_medium)
                                        Difficulty.HARD -> stringResource(R.string.diff_hard)
                                    }
                                    SegmentOptionChip(
                                        label = label,
                                        selected = stats.selectedDifficulty == diff,
                                        accentColor = when (diff) {
                                            Difficulty.EASY -> IceCyan
                                            Difficulty.MEDIUM -> TrophyGold
                                            Difficulty.HARD -> BlazeOrange
                                        },
                                        onClick = { onSelectDifficulty(diff) },
                                        testTag = "diff_${diff.name.lowercase()}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Ice Arena Style Picker
                    SectionHeader(text = stringResource(R.string.label_arena))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArenaTheme.entries.forEach { arena ->
                            val label = when (arena) {
                                ArenaTheme.OLYMPIC -> stringResource(R.string.arena_olympic)
                                ArenaTheme.NEON -> stringResource(R.string.arena_neon)
                                ArenaTheme.ARCTIC -> stringResource(R.string.arena_arctic)
                            }
                            ArenaSwatchChip(
                                label = label,
                                arena = arena,
                                selected = stats.selectedArena == arena,
                                onClick = { onSelectArena(arena) },
                                testTag = "arena_${arena.name.lowercase()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Target Score Picker
                    SectionHeader(text = stringResource(R.string.label_goals))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 7, 10).forEach { target ->
                            SegmentOptionChip(
                                label = "$target",
                                selected = stats.targetScore == target,
                                accentColor = IceCyan,
                                onClick = { onSelectTargetScore(target) },
                                testTag = "target_$target",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Pulsing CTA Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .scale(ctaScale)
                    .height(64.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(32.dp),
                        ambientColor = IceCyan,
                        spotColor = IceCyan
                    )
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0088EE), IceCyan, Color(0xFF00B4FF))
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        color = IceWhite.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(32.dp)
                    )
                    .clickable(onClick = onStartMatch)
                    .testTag("play_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = ArenaVoid,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_play),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = RussoOneFamily,
                            fontSize = 24.sp,
                            letterSpacing = 2.sp
                        ),
                        color = ArenaVoid
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    active: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) ArenaSurface.copy(alpha = 0.85f) else ArenaVoid.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (active) IceCyan.copy(alpha = 0.5f) else ArenaBorder.copy(alpha = 0.5f))
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) IceCyan else IceMist.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun RecordChip(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArenaDeepNavy.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ChakraPetchFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = IceWhite
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = IceMist.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold
        ),
        color = IceMist.copy(alpha = 0.85f)
    )
}

@Composable
private fun ModeChip(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) IceCyan.copy(alpha = 0.18f) else ArenaSurface.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) IceCyan else ArenaBorder.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) IceCyan else IceMist,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = if (selected) IceWhite else IceMist,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SegmentOptionChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor.copy(alpha = 0.22f) else ArenaSurface.copy(alpha = 0.58f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else ArenaBorder.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) IceWhite else IceMist.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ArenaSwatchChip(
    label: String,
    arena: ArenaTheme,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) arena.p1Glow.copy(alpha = 0.16f) else ArenaSurface.copy(alpha = 0.6f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) arena.p1Glow else ArenaBorder.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(arena.iceCenter, arena.iceEdge)
                        )
                    )
                    .border(1.dp, arena.centerLine, RoundedCornerShape(6.dp))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) IceWhite else IceMist,
                maxLines = 1
            )
        }
    }
}
