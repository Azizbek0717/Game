package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.focusable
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ArenaTheme
import com.example.game.TeamHockeyEngine
import com.example.game.TeamMatchPhase
import com.example.game.TeamMatchSnapshot
import com.example.game.TeamSettings
import com.example.ui.components.TeamRinkCanvas
import com.example.ui.components.screenToTeamWorld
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
    snapshot: TeamMatchSnapshot,
    settings: TeamSettings,
    isNewSpeedRecord: Boolean,
    engine: TeamHockeyEngine,
    onStepFrame: (Float) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onNextPeriod: () -> Unit,
    onRestart: () -> Unit,
    onReturnToMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnStep by rememberUpdatedState(onStepFrame)
    val latestSnapshot by rememberUpdatedState(snapshot)
    var isMouseLocked by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val isInteractive = snapshot.phase == TeamMatchPhase.PLAYING ||
        snapshot.phase == TeamMatchPhase.FACE_OFF ||
        snapshot.phase == TeamMatchPhase.GOAL_CELEBRATION

    LaunchedEffect(isInteractive) {
        if (!isInteractive) {
            isMouseLocked = false
            engine.clearUserTarget()
        } else {
            runCatching { focusRequester.requestFocus() }
        }
    }

    BackHandler {
        when {
            isMouseLocked -> {
                isMouseLocked = false
                engine.clearUserTarget()
            }
            snapshot.phase == TeamMatchPhase.PAUSED -> onResume()
            snapshot.phase == TeamMatchPhase.FINISHED -> onReturnToMenu()
            snapshot.phase == TeamMatchPhase.INTERMISSION -> Unit
            else -> onPause()
        }
    }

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

    val arena = settings.selectedArena

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaVoid)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (!isInteractive || ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> {
                        engine.nudgeUserByRemote(0f, -1f)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> {
                        engine.nudgeUserByRemote(0f, 1f)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> {
                        engine.nudgeUserByRemote(-1f, 0f)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> {
                        engine.nudgeUserByRemote(1f, 0f)
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_P -> {
                        if (snapshot.phase == TeamMatchPhase.PAUSED) onResume() else onPause()
                        true
                    }
                    KeyEvent.KEYCODE_ESCAPE -> {
                        if (isMouseLocked) {
                            isMouseLocked = false
                            engine.clearUserTarget()
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BroadcastPeriodHud(
                snapshot = snapshot,
                arena = arena,
                soundEnabled = settings.soundEnabled && (settings.musicVolume > 0 || settings.sfxVolume > 0),
                onPause = onPause,
                onToggleSound = onToggleSound,
                onOpenSettings = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )

            // Exact playfield container: canvas + direct touch + mouse click-to-lock share identical bounds
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("game_rink_surface")
                    .pointerInput(isInteractive) {
                        if (!isInteractive) return@pointerInput
                        awaitPointerEventScope {
                            var activeTouchId: PointerId? = null
                            while (true) {
                                val event = awaitPointerEvent()
                                val primary = event.changes.firstOrNull() ?: continue
                                val isMouse = primary.type == PointerType.Mouse

                                if (isMouse) {
                                    when (event.type) {
                                        PointerEventType.Press -> {
                                            val world = screenToTeamWorld(
                                                sx = primary.position.x,
                                                sy = primary.position.y,
                                                viewW = size.width.toFloat(),
                                                viewH = size.height.toFloat(),
                                                snapshot = latestSnapshot
                                            )
                                            if (event.buttons.isSecondaryPressed) {
                                                // Right-click releases mouse lock
                                                isMouseLocked = false
                                                engine.clearUserTarget()
                                            } else if (!isMouseLocked) {
                                                // Single left-click attaches striker to mouse cursor!
                                                isMouseLocked = true
                                                engine.onTouchDownWorld(world.x, world.y)
                                            } else {
                                                // Already locked: clicking another blue teammate switches; clicking elsewhere unlocks
                                                val hitId = engine.findTeammateAtWorld(world.x, world.y)
                                                if (hitId >= 0 && hitId != engine.getActiveUserId()) {
                                                    engine.onTouchDownWorld(world.x, world.y)
                                                } else {
                                                    isMouseLocked = false
                                                    engine.clearUserTarget()
                                                }
                                            }
                                            primary.consume()
                                        }

                                        PointerEventType.Move -> {
                                            if (isMouseLocked) {
                                                val world = screenToTeamWorld(
                                                    sx = primary.position.x,
                                                    sy = primary.position.y,
                                                    viewW = size.width.toFloat(),
                                                    viewH = size.height.toFloat(),
                                                    snapshot = latestSnapshot
                                                )
                                                engine.setUserTargetWorld(world.x, world.y)
                                                primary.consume()
                                            }
                                        }

                                        else -> Unit
                                    }
                                } else {
                                    // Standard instant touch-and-drag air-hockey control
                                    when (event.type) {
                                        PointerEventType.Press -> {
                                            if (activeTouchId == null) {
                                                isMouseLocked = false
                                                activeTouchId = primary.id
                                                val world = screenToTeamWorld(
                                                    sx = primary.position.x,
                                                    sy = primary.position.y,
                                                    viewW = size.width.toFloat(),
                                                    viewH = size.height.toFloat(),
                                                    snapshot = latestSnapshot
                                                )
                                                engine.onTouchDownWorld(world.x, world.y)
                                                primary.consume()
                                            }
                                        }

                                        PointerEventType.Move -> {
                                            val touchChange = event.changes.firstOrNull { it.id == activeTouchId }
                                            if (touchChange != null && touchChange.pressed) {
                                                val world = screenToTeamWorld(
                                                    sx = touchChange.position.x,
                                                    sy = touchChange.position.y,
                                                    viewW = size.width.toFloat(),
                                                    viewH = size.height.toFloat(),
                                                    snapshot = latestSnapshot
                                                )
                                                engine.setUserTargetWorld(world.x, world.y)
                                                touchChange.consume()
                                            }
                                        }

                                        PointerEventType.Release -> {
                                            val touchChange = event.changes.firstOrNull { it.id == activeTouchId }
                                            if (touchChange != null || event.changes.none { it.pressed }) {
                                                activeTouchId = null
                                                engine.clearUserTarget()
                                            }
                                        }

                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
            ) {
                TeamRinkCanvas(
                    snapshot = snapshot,
                    arena = arena,
                    modifier = Modifier.fillMaxSize()
                )

                // Countdown Face-off Pop
                if (snapshot.phase == TeamMatchPhase.FACE_OFF) {
                    val number = ceil(snapshot.countdownTimer / 0.68f).toInt().coerceIn(1, 3)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .clip(CircleShape)
                                .background(ArenaVoid.copy(alpha = 0.62f))
                        )
                        Text(
                            text = number.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = RussoOneFamily,
                                fontSize = 64.sp
                            ),
                            color = arena.p1Glow
                        )
                    }
                }

                // Giant Floating Action Callout
                snapshot.callout?.let { callout ->
                    val progress = (callout.age / callout.duration).coerceIn(0f, 1f)
                    val popScale by animateFloatAsState(
                        targetValue = if (progress < 0.2f) 1.15f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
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
                                    listOf(Color.Transparent, ArenaVoid.copy(alpha = 0.75f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 36.dp, vertical = 8.dp),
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
                                    fontWeight = FontWeight.Bold
                                ),
                                color = IceWhite
                            )
                        }
                    }
                }

                // Mouse click-lock status chip when locked on TV/Desktop mouse
                androidx.compose.animation.AnimatedVisibility(
                    visible = isMouseLocked && isInteractive,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                ) {
                    StatusHintPill(
                        icon = Icons.Rounded.Mouse,
                        text = stringResource(R.string.mouse_locked_hint),
                        accentColor = arena.p1Glow
                    )
                }

                // Subtle buttonless drag hint until the player starts touching the ice
                val showHint = !isMouseLocked && !snapshot.hasStartedDrag &&
                    (snapshot.phase == TeamMatchPhase.PLAYING || snapshot.phase == TeamMatchPhase.FACE_OFF)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHint,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(260)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp)
                ) {
                    StatusHintPill(
                        icon = Icons.Rounded.TouchApp,
                        text = stringResource(R.string.touch_hint_drag),
                        accentColor = arena.p1Glow
                    )
                }
            }
        }

        // Period Intermission Overlay
        AnimatedVisibility(
            visible = snapshot.phase == TeamMatchPhase.INTERMISSION,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(160))
        ) {
            IntermissionOverlay(
                snapshot = snapshot,
                onNextPeriod = onNextPeriod,
                onMenu = onReturnToMenu
            )
        }

        // Glass Pause Overlay
        AnimatedVisibility(
            visible = snapshot.phase == TeamMatchPhase.PAUSED,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(140))
        ) {
            PauseOverlay(
                onResume = onResume,
                onSettings = onOpenSettings,
                onRestart = onRestart,
                onMenu = onReturnToMenu
            )
        }

        // Victory / Defeat Overlay
        AnimatedVisibility(
            visible = snapshot.phase == TeamMatchPhase.FINISHED,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.90f),
            exit = fadeOut(tween(160))
        ) {
            VictoryOverlay(
                snapshot = snapshot,
                isNewSpeedRecord = isNewSpeedRecord,
                onRematch = onRestart,
                onMenu = onReturnToMenu
            )
        }
    }
}

@Composable
private fun StatusHintPill(
    icon: ImageVector,
    text: String,
    accentColor: Color
) {
    val pulse by rememberInfiniteTransition(label = "hint_pulse").animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_alpha"
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ArenaDeepNavy.copy(alpha = 0.86f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f * pulse)),
        modifier = Modifier.alpha(pulse)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ChakraPetchFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = IceWhite
            )
        }
    }
}

@Composable
private fun BroadcastPeriodHud(
    snapshot: TeamMatchSnapshot,
    arena: ArenaTheme,
    soundEnabled: Boolean,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val secsTotal = ceil(snapshot.periodTimeLeft).toInt().coerceAtLeast(0)
    val clockText = when {
        !snapshot.gameMode.usePeriods -> snapshot.gameMode.shortLabel
        snapshot.isOvertime -> "OT"
        else -> "%d:%02d".format(secsTotal / 60, secsTotal % 60)
    }
    val periodLabel = when {
        !snapshot.gameMode.usePeriods -> stringResource(R.string.goal_target_badge, snapshot.gameMode.targetGoals)
        snapshot.isOvertime -> stringResource(R.string.period_ot)
        else -> stringResource(R.string.period_badge, snapshot.period)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = CircleShape,
            color = ArenaSurface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.75f))
        ) {
            IconButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                Icon(Icons.Rounded.Pause, stringResource(R.string.cd_pause), tint = IceWhite, modifier = Modifier.size(20.dp))
            }
        }

        // Broadcast Score & Period Clock Pill
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ArenaDeepNavy.copy(alpha = 0.94f),
            border = BorderStroke(1.2.dp, ArenaBorder),
            tonalElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(arena.p1Glow))
                    Text(stringResource(R.string.label_team_you), style = MaterialTheme.typography.labelSmall, color = IceMist)
                    Text(
                        text = snapshot.scoreTeam1.toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = RussoOneFamily, fontSize = 22.sp),
                        color = arena.p1Glow,
                        modifier = Modifier.testTag("score_team1")
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(64.dp)
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (snapshot.isOvertime || (snapshot.gameMode.usePeriods && secsTotal <= 10)) BlazeOrange else IceWhite
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = TrophyGold,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = snapshot.scoreTeam2.toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = RussoOneFamily, fontSize = 22.sp),
                        color = arena.p2Glow,
                        modifier = Modifier.testTag("score_team2")
                    )
                    Text(stringResource(R.string.label_team_bot), style = MaterialTheme.typography.labelSmall, color = IceMist)
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(arena.p2Glow))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = CircleShape,
                color = ArenaSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.75f))
            ) {
                IconButton(onClick = onToggleSound, modifier = Modifier.testTag("hud_sound_toggle")) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = if (soundEnabled) IceCyan else IceMist.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = ArenaSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.75f))
            ) {
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("hud_settings_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = IceWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun IntermissionOverlay(
    snapshot: TeamMatchSnapshot,
    onNextPeriod: () -> Unit,
    onMenu: () -> Unit
) {
    val goingToOt = snapshot.period >= 3 && snapshot.scoreTeam1 == snapshot.scoreTeam2
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaVoid.copy(alpha = 0.78f))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ArenaDeepNavy.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, TrophyGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 350.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.period_ended, snapshot.period),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = RussoOneFamily,
                        letterSpacing = 1.6.sp
                    ),
                    color = TrophyGold
                )
                if (goingToOt) {
                    Text(
                        text = stringResource(R.string.period_ot_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BlazeOrange
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(snapshot.scoreTeam1.toString(), style = MaterialTheme.typography.displayLarge, color = IceCyan)
                    Text(":", style = MaterialTheme.typography.displayMedium, color = IceMist)
                    Text(snapshot.scoreTeam2.toString(), style = MaterialTheme.typography.displayLarge, color = BlazeOrange)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatChip(stringResource(R.string.stat_shots), snapshot.shotsTeam1.toString(), IceCyan, Modifier.weight(1f))
                    MiniStatChip(stringResource(R.string.stat_passes), snapshot.passesTeam1.toString(), TrophyGold, Modifier.weight(1f))
                    MiniStatChip(stringResource(R.string.stat_saves), snapshot.savesTeam1.toString(), BlazeOrange, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(6.dp))

                OverlayActionButton(
                    text = if (goingToOt) stringResource(R.string.period_ot) else stringResource(R.string.btn_next_period),
                    icon = Icons.Rounded.PlayArrow,
                    primary = true,
                    testTag = "next_period_button",
                    onClick = onNextPeriod
                )
                OverlayActionButton(
                    text = stringResource(R.string.btn_menu),
                    icon = Icons.Rounded.Home,
                    primary = false,
                    testTag = "intermission_menu_button",
                    onClick = onMenu
                )
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurface,
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IceMist, maxLines = 1)
        }
    }
}

@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onSettings: () -> Unit,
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
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = RussoOneFamily,
                        letterSpacing = 3.sp
                    ),
                    color = IceWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                OverlayActionButton(stringResource(R.string.btn_resume), Icons.Rounded.PlayArrow, true, "resume_button", onResume)
                OverlayActionButton(stringResource(R.string.settings_title), Icons.Rounded.Settings, false, "pause_settings_button", onSettings)
                OverlayActionButton(stringResource(R.string.btn_restart), Icons.Rounded.Refresh, false, "pause_restart_button", onRestart)
                OverlayActionButton(stringResource(R.string.btn_menu), Icons.Rounded.Home, false, "pause_menu_button", onMenu)
            }
        }
    }
}

@Composable
fun OverlayActionButton(
    text: String,
    icon: ImageVector,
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
            .height(52.dp)
            .clip(RoundedCornerShape(28.dp))
            .then(
                if (primary) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF0088EE), IceCyan)))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = if (primary) ArenaVoid else IceWhite, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = RussoOneFamily, letterSpacing = 1.2.sp),
                color = if (primary) ArenaVoid else IceWhite
            )
        }
    }
}
