package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ArenaTheme
import com.example.game.GameMode
import com.example.game.GameSnapshot
import com.example.game.HockeyEngine
import com.example.game.MatchPhase
import com.example.game.PlayerStats
import com.example.ui.components.RinkCanvas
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
import kotlin.math.ceil

@Composable
fun GameScreen(
    snapshot: GameSnapshot,
    stats: PlayerStats,
    isNewRecordSpeed: Boolean,
    engine: HockeyEngine,
    onStepFrame: (Float) -> Unit,
    onWorldMeasured: (Float, Float) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnToMenu: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnStep by rememberUpdatedState(onStepFrame)

    // Back button behavior: toggle pause during match, return to menu when finished
    BackHandler {
        when (snapshot.phase) {
            MatchPhase.PAUSED -> onResume()
            MatchPhase.FINISHED -> onReturnToMenu()
            else -> onPause()
        }
    }

    // Precision 60-120Hz frame loop synchronized with Android choreographer
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    latestOnStep(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    val arena = stats.selectedArena
    val isTwoPlayer = stats.selectedMode == GameMode.TWO_PLAYER

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Broadcast Scoreboard Header (stays cleanly outside the rink & goals!)
            BroadcastHudBar(
                snapshot = snapshot,
                arena = arena,
                isTwoPlayer = isTwoPlayer,
                soundEnabled = stats.soundEnabled,
                targetScore = stats.targetScore,
                onPause = onPause,
                onToggleSound = onToggleSound,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )

            // Main Interactive Hockey Rink Canvas
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
            ) {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }

                LaunchedEffect(widthPx, heightPx) {
                    val boardPadX = widthPx * 0.042f
                    val netReserveY = heightPx * 0.058f
                    onWorldMeasured(
                        (widthPx - boardPadX * 2f).coerceAtLeast(10f),
                        (heightPx - netReserveY * 2f).coerceAtLeast(10f)
                    )
                }

                // Multi-touch coordinate transformer matching RinkCanvas exactly!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isTwoPlayer, snapshot.phase == MatchPhase.PAUSED || snapshot.phase == MatchPhase.FINISHED) {
                            if (snapshot.phase == MatchPhase.PAUSED || snapshot.phase == MatchPhase.FINISHED) {
                                return@pointerInput
                            }
                            var p1Pointer: PointerId? = null
                            var p2Pointer: PointerId? = null

                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val boardPadX = w * 0.042f
                                    val netReserveY = h * 0.058f
                                    val rinkW = (w - boardPadX * 2f).coerceAtLeast(10f)
                                    val rinkH = (h - netReserveY * 2f).coerceAtLeast(10f)
                                    val worldW = engine.worldWidth
                                    val worldH = engine.worldHeight
                                    val scale = minOf(rinkW / worldW, rinkH / worldH)
                                    val originX = (w - worldW * scale) * 0.5f
                                    val originY = (h - worldH * scale) * 0.5f
                                    val midY = h * 0.5f

                                    for (change in event.changes) {
                                        val id = change.id
                                        val pos = change.position
                                        val wx = (pos.x - originX) / scale
                                        val wy = (pos.y - originY) / scale

                                        if (change.pressed) {
                                            if (id == p1Pointer) {
                                                engine.setPlayer1Target(wx, wy)
                                            } else if (id == p2Pointer) {
                                                engine.setPlayer2Target(wx, wy)
                                            } else {
                                                if (!isTwoPlayer) {
                                                    if (p1Pointer == null) {
                                                        p1Pointer = id
                                                        engine.setPlayer1Target(wx, wy)
                                                    }
                                                } else {
                                                    if (pos.y >= midY && p1Pointer == null) {
                                                        p1Pointer = id
                                                        engine.setPlayer1Target(wx, wy)
                                                    } else if (pos.y < midY && p2Pointer == null) {
                                                        p2Pointer = id
                                                        engine.setPlayer2Target(wx, wy)
                                                    }
                                                }
                                            }
                                            change.consume()
                                        } else {
                                            if (id == p1Pointer) {
                                                p1Pointer = null
                                                engine.setPlayer1Target(null, null)
                                            }
                                            if (id == p2Pointer) {
                                                p2Pointer = null
                                                engine.setPlayer2Target(null, null)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    RinkCanvas(
                        snapshot = snapshot,
                        arena = arena,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle onboarding drag hint until the player moves their mallet
                    if (snapshot.phase == MatchPhase.PLAYING || snapshot.phase == MatchPhase.COUNTDOWN) {
                        if (!snapshot.hasStartedDragP1) {
                            TouchHintPill(
                                text = stringResource(R.string.touch_hint_p1),
                                color = arena.p1Glow,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 86.dp)
                            )
                        }
                        if (isTwoPlayer && !snapshot.hasStartedDragP2) {
                            TouchHintPill(
                                text = stringResource(R.string.touch_hint_p2),
                                color = arena.p2Glow,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 86.dp)
                            )
                        }
                    }

                    // Dramatic Countdown Rings (3... 2... 1...)
                    if (snapshot.phase == MatchPhase.COUNTDOWN) {
                        val number = ceil(snapshot.countdownTimer / 0.72f).toInt().coerceIn(1, 3)
                        CountdownDisplay(
                            number = number,
                            color = arena.p1Glow,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    // Giant Floating Action Callouts (GOL!, OLOVLI ZARBA!, AJOYIB SEYV!)
                    snapshot.callout?.let { callout ->
                        val progress = (callout.age / callout.duration).coerceIn(0f, 1f)
                        val popScale by animateFloatAsState(
                            targetValue = if (progress < 0.2f) 1.18f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "callout_scale"
                        )
                        val alpha = when {
                            progress < 0.12f -> progress / 0.12f
                            progress > 0.72f -> (1f - progress) / 0.28f
                            else -> 1f
                        }.coerceIn(0f, 1f)

                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .scale(popScale)
                                .alpha(alpha)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            ArenaVoid.copy(alpha = 0.72f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(horizontal = 36.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = callout.text,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = RussoOneFamily,
                                    fontSize = if (callout.text == "GOL!") 48.sp else 28.sp,
                                    letterSpacing = 2.sp
                                ),
                                color = callout.color,
                                textAlign = TextAlign.Center
                            )
                            callout.subText?.let { sub ->
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = ChakraPetchFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp
                                    ),
                                    color = IceWhite,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Glass Pause Overlay
        AnimatedVisibility(
            visible = snapshot.phase == MatchPhase.PAUSED,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(140))
        ) {
            PauseOverlay(
                onResume = onResume,
                onRestart = onRestart,
                onMenu = onReturnToMenu
            )
        }

        // Championship Victory / Defeat Overlay
        AnimatedVisibility(
            visible = snapshot.phase == MatchPhase.FINISHED,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.90f),
            exit = fadeOut(tween(160))
        ) {
            VictoryOverlay(
                snapshot = snapshot,
                isTwoPlayer = isTwoPlayer,
                isNewRecordSpeed = isNewRecordSpeed,
                onRematch = onRestart,
                onMenu = onReturnToMenu
            )
        }
    }
}

@Composable
private fun BroadcastHudBar(
    snapshot: GameSnapshot,
    arena: ArenaTheme,
    isTwoPlayer: Boolean,
    soundEnabled: Boolean,
    targetScore: Int,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Pause Button (48dp touch target)
        Surface(
            shape = CircleShape,
            color = ArenaSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.7f))
        ) {
            IconButton(
                onClick = onPause,
                modifier = Modifier.testTag("pause_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    tint = IceWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Center Scoreboard Capsule
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ArenaDeepNavy.copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, ArenaBorder.copy(alpha = 0.9f)),
            tonalElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Player 1 Side (You / Bottom)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(arena.p1Glow)
                    )
                    Text(
                        text = if (isTwoPlayer) "1P" else stringResource(R.string.label_player_you),
                        style = MaterialTheme.typography.labelSmall,
                        color = IceMist
                    )
                    Text(
                        text = snapshot.p1Score.toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = RussoOneFamily,
                            fontSize = 24.sp
                        ),
                        color = arena.p1Glow,
                        modifier = Modifier.testTag("score_p1")
                    )
                }

                // Live Puck Speed / Target Divider
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(58.dp)
                ) {
                    val hotSpeed = snapshot.currentSpeedKmh >= 115
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (hotSpeed) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = BlazeOrange,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = if (snapshot.currentSpeedKmh > 12) "${snapshot.currentSpeedKmh}" else ":$targetScore",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ChakraPetchFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (hotSpeed) BlazeOrange else TrophyGold
                        )
                    }
                    Text(
                        text = if (snapshot.currentSpeedKmh > 12) stringResource(R.string.unit_kmh) else stringResource(R.string.label_goals),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = IceMist.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }

                // Player 2 Side (Bot / Top)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = snapshot.p2Score.toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = RussoOneFamily,
                            fontSize = 24.sp
                        ),
                        color = arena.p2Glow,
                        modifier = Modifier.testTag("score_p2")
                    )
                    Text(
                        text = if (isTwoPlayer) "2P" else stringResource(R.string.label_player_bot),
                        style = MaterialTheme.typography.labelSmall,
                        color = IceMist
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(arena.p2Glow)
                    )
                }
            }
        }

        // Sound Toggle Button (48dp touch target)
        Surface(
            shape = CircleShape,
            color = ArenaSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.7f))
        ) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("hud_sound_toggle")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = stringResource(R.string.cd_sound_toggle),
                    tint = if (soundEnabled) IceCyan else IceMist.copy(alpha = 0.5f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun TouchHintPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "hint_pulse")
    val alpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_alpha"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = ArenaVoid.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
        modifier = modifier.alpha(alpha)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = IceWhite,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CountdownDisplay(
    number: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "countdown_pop"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.scale(scale)
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(ArenaVoid.copy(alpha = 0.62f))
        )
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = RussoOneFamily,
                fontSize = 68.sp
            ),
            color = color
        )
    }
}

@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaVoid.copy(alpha = 0.72f))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ArenaDeepNavy.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, IceCyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = RussoOneFamily,
                        letterSpacing = 3.sp
                    ),
                    color = IceWhite
                )

                Spacer(modifier = Modifier.height(6.dp))

                OverlayActionButton(
                    text = stringResource(R.string.btn_resume),
                    icon = Icons.Rounded.PlayArrow,
                    primary = true,
                    testTag = "resume_button",
                    onClick = onResume
                )
                OverlayActionButton(
                    text = stringResource(R.string.btn_restart),
                    icon = Icons.Rounded.Refresh,
                    primary = false,
                    testTag = "pause_restart_button",
                    onClick = onRestart
                )
                OverlayActionButton(
                    text = stringResource(R.string.btn_menu),
                    icon = Icons.Rounded.Home,
                    primary = false,
                    testTag = "pause_menu_button",
                    onClick = onMenu
                )
            }
        }
    }
}

@Composable
fun OverlayActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (primary) Color.Transparent else ArenaSurface,
        border = BorderStroke(
            width = if (primary) 1.5.dp else 1.dp,
            color = if (primary) IceWhite.copy(alpha = 0.65f) else ArenaBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(28.dp))
            .then(
                if (primary) {
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0088EE), IceCyan)
                        )
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primary) ArenaVoid else IceWhite,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = RussoOneFamily,
                    letterSpacing = 1.2.sp
                ),
                color = if (primary) ArenaVoid else IceWhite
            )
        }
    }
}
