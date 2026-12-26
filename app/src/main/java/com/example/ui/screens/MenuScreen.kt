package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsHockey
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
import com.example.game.GameMode
import com.example.game.TeamSettings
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
    settings: TeamSettings,
    onSelectMode: (GameMode) -> Unit,
    onSelectArena: (ArenaTheme) -> Unit,
    onToggleSound: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arena_hero_1798320876791)
    } else null

    val infinite = rememberInfiniteTransition(label = "home_pulse")
    val ctaScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.036f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cta_scale"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_glow"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid)
    ) {
        // Full-bleed epic ice hockey arena key art
        AsyncImage(
            model = R.drawable.img_arena_hero_1798320876791,
            contentDescription = stringResource(R.string.cd_hero_arena),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Cinematic dark gradient vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ArenaVoid.copy(alpha = 0.65f),
                            ArenaDeepNavy.copy(alpha = 0.25f),
                            ArenaVoid.copy(alpha = 0.68f),
                            ArenaVoid.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        // Sweeping spotlights & drifting snow
        MenuAtmosphere(modifier = Modifier.fillMaxSize())

        // Ultra-Clean, Zero-Clutter Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal Top Bar: Wins/Speed badge + Music toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArenaDeepNavy.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = TrophyGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = settings.totalWins.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = IceWhite
                            )
                        }
                        if (settings.fastestShotKmh > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, null, tint = IceCyan, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "${settings.fastestShotKmh}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = IceCyan
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (settings.soundEnabled) ArenaSurface.copy(alpha = 0.85f) else ArenaVoid.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, if (settings.soundEnabled) IceCyan.copy(alpha = 0.55f) else ArenaBorder)
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("menu_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (settings.soundEnabled) IceCyan else IceMist.copy(alpha = 0.55f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Center Hero Branding
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArenaSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.SportsHockey, null, tint = IceCyan, modifier = Modifier.size(16.dp))
                        val badgeRes = when (settings.selectedMode) {
                            GameMode.MODE_1V1 -> R.string.badge_1v1
                            GameMode.MODE_3V3 -> R.string.badge_3v3
                            GameMode.MODE_6V6 -> R.string.badge_6v6
                        }
                        Text(
                            text = stringResource(badgeRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ChakraPetchFamily,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = IceWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(width = 270.dp, height = 96.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(IceCyan.copy(alpha = glowAlpha * 0.36f), Color.Transparent)
                                )
                            )
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "GLACIER",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = RussoOneFamily,
                                fontSize = 54.sp,
                                letterSpacing = 5.sp,
                                brush = Brush.verticalGradient(listOf(IceWhite, IceCyan))
                            ),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "FURY",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = RussoOneFamily,
                                fontSize = 62.sp,
                                lineHeight = 58.sp,
                                letterSpacing = 10.sp,
                                brush = Brush.horizontalGradient(listOf(BlazeOrange, TrophyGold, BlazeOrange))
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom Action Zone: Mode Switch + Arena Swatches + Single Bold PLAY CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sleek 3-way Game Mode Selector (1×1 / 3×3 / 6×6)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GameMode.entries.forEach { mode ->
                        val selected = settings.selectedMode == mode
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) IceCyan.copy(alpha = 0.22f) else ArenaDeepNavy.copy(alpha = 0.56f),
                            border = BorderStroke(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) IceCyan else ArenaBorder.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_${mode.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = RussoOneFamily,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = if (selected) IceWhite else IceMist
                                )
                            }
                        }
                    }
                }

                // Sleek visual arena pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArenaTheme.entries.forEach { arena ->
                        val selected = settings.selectedArena == arena
                        val label = when (arena) {
                            ArenaTheme.OLYMPIC -> stringResource(R.string.arena_olympic)
                            ArenaTheme.NEON -> stringResource(R.string.arena_neon)
                            ArenaTheme.ARCTIC -> stringResource(R.string.arena_arctic)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) ArenaSurface.copy(alpha = 0.90f) else ArenaDeepNavy.copy(alpha = 0.56f),
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) arena.p1Glow else ArenaBorder.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectArena(arena) }
                                .testTag("arena_${arena.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(arena.iceCenter, arena.centerLine))
                                        )
                                        .border(1.dp, arena.p1Glow, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) IceWhite else IceMist,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Giant Glowing PLAY Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(ctaScale)
                        .height(68.dp)
                        .shadow(
                            elevation = 22.dp,
                            shape = RoundedCornerShape(34.dp),
                            ambientColor = IceCyan,
                            spotColor = IceCyan
                        )
                        .clip(RoundedCornerShape(34.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0088EE), IceCyan, Color(0xFF00B4FF))
                            )
                        )
                        .border(1.5.dp, IceWhite.copy(alpha = 0.78f), RoundedCornerShape(34.dp))
                        .clickable(onClick = onPlayClick)
                        .testTag("play_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = ArenaVoid, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_play),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = RussoOneFamily,
                                fontSize = 26.sp,
                                letterSpacing = 2.5.sp
                            ),
                            color = ArenaVoid
                        )
                    }
                }
            }
        }
    }
}
