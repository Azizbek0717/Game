package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ArenaTheme
import com.example.game.Difficulty
import com.example.game.PlayerPosition
import com.example.game.TeamSettings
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
import com.example.ui.theme.VictoryEmerald

@Composable
fun PositionSelectScreen(
    settings: TeamSettings,
    onSelectPosition: (PlayerPosition) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSelectPeriodSeconds: (Int) -> Unit,
    onBack: () -> Unit,
    onEnterIce: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val arena = settings.selectedArena
    val selected = settings.selectedPosition

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ArenaDeepNavy, ArenaVoid, Color(0xFF06101E))
                )
            )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            val isWideLandscape = maxWidth > maxHeight && maxWidth >= 600.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideLandscape) 960.dp else 520.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ArenaSurface,
                        border = BorderStroke(1.dp, ArenaBorder)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("pos_back_btn")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = IceWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.pos_title),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = RussoOneFamily,
                            letterSpacing = 1.2.sp
                        ),
                        color = IceWhite
                    )
                }

                if (isWideLandscape) {
                    // Side-by-side TV / Tablet formation layout
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 960.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FormationRinkPicker(
                            arena = arena,
                            selected = selected,
                            onSelectPosition = onSelectPosition,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 430.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PositionStatsCard(arena = arena, selected = selected, modifier = Modifier.fillMaxWidth())
                            MatchSetupRow(
                                settings = settings,
                                onSelectDifficulty = onSelectDifficulty,
                                onSelectPeriodSeconds = onSelectPeriodSeconds,
                                modifier = Modifier.fillMaxWidth()
                            )
                            EnterIceCtaButton(onClick = onEnterIce, modifier = Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    // Vertical Phone / Foldable formation layout
                    FormationRinkPicker(
                        arena = arena,
                        selected = selected,
                        onSelectPosition = onSelectPosition,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                    PositionStatsCard(
                        arena = arena,
                        selected = selected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                    MatchSetupRow(
                        settings = settings,
                        onSelectDifficulty = onSelectDifficulty,
                        onSelectPeriodSeconds = onSelectPeriodSeconds,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                    EnterIceCtaButton(
                        onClick = onEnterIce,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FormationRinkPicker(
    arena: ArenaTheme,
    selected: PlayerPosition,
    onSelectPosition: (PlayerPosition) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ArenaDeepNavy,
        border = BorderStroke(1.5.dp, arena.boardTrim.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            val wDp = maxWidth
            val hDp = maxHeight
            val nodeSize = if (minOf(wDp, hDp) < 280.dp) 52.dp else 64.dp

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(arena.iceEdge.copy(alpha = 0.25f), arena.iceCenter.copy(alpha = 0.14f))
                    ),
                    cornerRadius = CornerRadius(32f, 32f)
                )
                drawRoundRect(
                    color = arena.boardTrim.copy(alpha = 0.5f),
                    cornerRadius = CornerRadius(32f, 32f),
                    style = Stroke(width = 3f)
                )
                drawLine(
                    color = arena.centerLine.copy(alpha = 0.6f),
                    start = Offset(0f, h * 0.18f),
                    end = Offset(w, h * 0.18f),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
                drawLine(
                    color = arena.blueLine.copy(alpha = 0.55f),
                    start = Offset(0f, h * 0.46f),
                    end = Offset(w, h * 0.46f),
                    strokeWidth = 3f
                )
                drawCircle(
                    color = arena.blueLine.copy(alpha = 0.45f),
                    radius = minOf(w, h) * 0.18f,
                    center = Offset(w * 0.5f, h * 0.18f),
                    style = Stroke(width = 2.5f)
                )
                val gW = w * 0.34f
                val gH = h * 0.085f
                drawRoundRect(
                    color = arena.creaseFill,
                    topLeft = Offset((w - gW) * 0.5f, h - gH),
                    size = Size(gW, gH),
                    cornerRadius = CornerRadius(gW * 0.45f, gW * 0.45f)
                )
                drawRoundRect(
                    color = arena.creaseStroke.copy(alpha = 0.8f),
                    topLeft = Offset((w - gW) * 0.5f, h - gH),
                    size = Size(gW, gH),
                    cornerRadius = CornerRadius(gW * 0.45f, gW * 0.45f),
                    style = Stroke(width = 2.5f)
                )
            }

            val slots = listOf(
                Triple(PlayerPosition.LW, 0.20f, 0.24f),
                Triple(PlayerPosition.C, 0.50f, 0.18f),
                Triple(PlayerPosition.RW, 0.80f, 0.24f),
                Triple(PlayerPosition.LD, 0.28f, 0.56f),
                Triple(PlayerPosition.RD, 0.72f, 0.56f),
                Triple(PlayerPosition.GK, 0.50f, 0.82f)
            )

            slots.forEach { (pos, fx, fy) ->
                val isSelected = selected == pos
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.15f else 1f,
                    animationSpec = spring(dampingRatio = 0.58f),
                    label = "slot_scale"
                )
                Box(
                    modifier = Modifier
                        .offset(
                            x = (wDp * fx) - nodeSize * 0.5f,
                            y = (hDp * fy) - nodeSize * 0.5f
                        )
                        .size(nodeSize)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) {
                                Brush.radialGradient(listOf(arena.p1Glow, arena.p1Primary))
                            } else {
                                Brush.radialGradient(listOf(ArenaSurface, ArenaDeepNavy))
                            }
                        )
                        .border(
                            width = if (isSelected) 2.5.dp else 1.5.dp,
                            color = if (isSelected) IceWhite else arena.p1Glow.copy(alpha = 0.65f),
                            shape = CircleShape
                        )
                        .clickable { onSelectPosition(pos) }
                        .testTag("pos_slot_${pos.code.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "#${pos.jersey}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = RussoOneFamily,
                                fontSize = if (nodeSize < 58.dp) 14.sp else 18.sp
                            ),
                            color = if (isSelected) ArenaVoid else IceWhite
                        )
                        Text(
                            text = pos.code,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (isSelected) ArenaVoid else arena.p1Glow
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PositionStatsCard(
    arena: ArenaTheme,
    selected: PlayerPosition,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArenaSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, arena.p1Glow.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val title = when (selected) {
                PlayerPosition.GK -> stringResource(R.string.pos_gk)
                PlayerPosition.LD -> stringResource(R.string.pos_ld)
                PlayerPosition.RD -> stringResource(R.string.pos_rd)
                PlayerPosition.LW -> stringResource(R.string.pos_lw)
                PlayerPosition.RW -> stringResource(R.string.pos_rw)
                PlayerPosition.C -> stringResource(R.string.pos_c)
            }
            val desc = when (selected) {
                PlayerPosition.GK -> stringResource(R.string.pos_gk_desc)
                PlayerPosition.LD, PlayerPosition.RD -> stringResource(R.string.pos_def_desc)
                PlayerPosition.LW, PlayerPosition.RW -> stringResource(R.string.pos_wing_desc)
                PlayerPosition.C -> stringResource(R.string.pos_c_desc)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = RussoOneFamily),
                        color = IceWhite
                    )
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceMist
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = arena.p1Glow.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, arena.p1Glow)
                ) {
                    Text(
                        text = "${selected.code} #${selected.jersey}",
                        style = MaterialTheme.typography.labelLarge,
                        color = arena.p1Glow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatBarMini(stringResource(R.string.stat_speed), selected.speedStat, IceCyan, Modifier.weight(1f))
                StatBarMini(stringResource(R.string.stat_shot), selected.shotStat, BlazeOrange, Modifier.weight(1f))
                StatBarMini(stringResource(R.string.stat_defense), selected.defenseStat, VictoryEmerald, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MatchSetupRow(
    settings: TeamSettings,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSelectPeriodSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1.35f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Difficulty.entries.forEach { diff ->
                val label = when (diff) {
                    Difficulty.EASY -> stringResource(R.string.diff_easy)
                    Difficulty.MEDIUM -> stringResource(R.string.diff_medium)
                    Difficulty.HARD -> stringResource(R.string.diff_hard)
                }
                CompactPill(
                    label = label,
                    selected = settings.selectedDifficulty == diff,
                    accent = when (diff) {
                        Difficulty.EASY -> IceCyan
                        Difficulty.MEDIUM -> TrophyGold
                        Difficulty.HARD -> BlazeOrange
                    },
                    onClick = { onSelectDifficulty(diff) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.weight(0.95f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(45, 60).forEach { sec ->
                CompactPill(
                    label = "3×${sec}s",
                    selected = settings.periodSeconds == sec,
                    accent = IceCyan,
                    onClick = { onSelectPeriodSeconds(sec) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EnterIceCtaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(58.dp)
            .shadow(16.dp, RoundedCornerShape(29.dp), ambientColor = IceCyan, spotColor = IceCyan)
            .clip(RoundedCornerShape(29.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF0088EE), IceCyan)))
            .border(1.5.dp, IceWhite.copy(alpha = 0.72f), RoundedCornerShape(29.dp))
            .clickable(onClick = onClick)
            .testTag("enter_ice_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PlayArrow, null, tint = ArenaVoid, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.btn_enter_ice),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = RussoOneFamily,
                    fontSize = 20.sp,
                    letterSpacing = 1.6.sp
                ),
                color = ArenaVoid
            )
        }
    }
}

@Composable
private fun StatBarMini(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animValue by animateFloatAsState(
        targetValue = value,
        animationSpec = spring(stiffness = 280f),
        label = "stat_bar"
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = IceMist
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ArenaVoid)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animValue.coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun CompactPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else ArenaSurface.copy(alpha = 0.7f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else ArenaBorder),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) IceWhite else IceMist,
                maxLines = 1
            )
        }
    }
}
