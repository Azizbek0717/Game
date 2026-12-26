package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ArcticBoardOuter
import com.example.ui.theme.ArcticIceCenter
import com.example.ui.theme.ArcticIceEdge
import com.example.ui.theme.ArcticLineAccent
import com.example.ui.theme.ArcticLinePrimary
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeRed
import com.example.ui.theme.IceCyan
import com.example.ui.theme.NeonBoardOuter
import com.example.ui.theme.NeonCyanLine
import com.example.ui.theme.NeonIceCenter
import com.example.ui.theme.NeonIceEdge
import com.example.ui.theme.NeonMagentaLine
import com.example.ui.theme.OlympicBlueLine
import com.example.ui.theme.OlympicBoardOuter
import com.example.ui.theme.OlympicBoardTrim
import com.example.ui.theme.OlympicIceCenter
import com.example.ui.theme.OlympicIceEdge
import com.example.ui.theme.OlympicRedLine
import com.example.ui.theme.TrophyGold

enum class GameScreenRoute {
    MENU,
    PLAYING
}

enum class GameMode {
    VS_AI,
    TWO_PLAYER
}

enum class Difficulty(val reactionDelay: Float, val maxSpeedFactor: Float, val attackBias: Float) {
    EASY(0.24f, 0.54f, 0.35f),
    MEDIUM(0.11f, 0.78f, 0.65f),
    HARD(0.03f, 1.05f, 0.90f)
}

enum class ArenaTheme(
    val iceCenter: Color,
    val iceEdge: Color,
    val boardOuter: Color,
    val boardTrim: Color,
    val centerLine: Color,
    val blueLine: Color,
    val creaseFill: Color,
    val creaseStroke: Color,
    val p1Primary: Color,
    val p1Glow: Color,
    val p2Primary: Color,
    val p2Glow: Color,
    val puckBase: Color,
    val puckRim: Color,
    val puckTrail: Color,
    val puckHotTrail: Color,
    val netCord: Color,
    val isDarkIce: Boolean,
    val scratchColor: Color
) {
    OLYMPIC(
        iceCenter = OlympicIceCenter,
        iceEdge = OlympicIceEdge,
        boardOuter = OlympicBoardOuter,
        boardTrim = OlympicBoardTrim,
        centerLine = OlympicRedLine,
        blueLine = OlympicBlueLine,
        creaseFill = Color(0x442196F3),
        creaseStroke = OlympicRedLine,
        p1Primary = Color(0xFF0077E6),
        p1Glow = IceCyan,
        p2Primary = Color(0xFFE02840),
        p2Glow = Color(0xFFFF6E6E),
        puckBase = Color(0xFF101820),
        puckRim = Color(0xFF3E5166),
        puckTrail = Color(0xFF2FA8FF),
        puckHotTrail = BlazeOrange,
        netCord = Color(0xFFDCE8F4),
        isDarkIce = false,
        scratchColor = Color(0x2AFFFFFF)
    ),
    NEON(
        iceCenter = NeonIceCenter,
        iceEdge = NeonIceEdge,
        boardOuter = NeonBoardOuter,
        boardTrim = NeonCyanLine,
        centerLine = NeonMagentaLine,
        blueLine = NeonCyanLine,
        creaseFill = Color(0x2A00F0FF),
        creaseStroke = NeonMagentaLine,
        p1Primary = NeonCyanLine,
        p1Glow = Color(0xFF7BFAFF),
        p2Primary = NeonMagentaLine,
        p2Glow = Color(0xFFFF86C2),
        puckBase = Color(0xFFF6FBFF),
        puckRim = TrophyGold,
        puckTrail = NeonCyanLine,
        puckHotTrail = Color(0xFFFF4081),
        netCord = Color(0xFF91F8FF),
        isDarkIce = true,
        scratchColor = Color(0x1E65F4FF)
    ),
    ARCTIC(
        iceCenter = ArcticIceCenter,
        iceEdge = ArcticIceEdge,
        boardOuter = ArcticBoardOuter,
        boardTrim = Color(0xFF9BE8F5),
        centerLine = ArcticLineAccent,
        blueLine = ArcticLinePrimary,
        creaseFill = Color(0x400E7C99),
        creaseStroke = ArcticLineAccent,
        p1Primary = Color(0xFF00838F),
        p1Glow = Color(0xFF5CF2E6),
        p2Primary = BlazeRed,
        p2Glow = TrophyGold,
        puckBase = Color(0xFF0D202B),
        puckRim = Color(0xFF67E8F9),
        puckTrail = Color(0xFF26C6DA),
        puckHotTrail = TrophyGold,
        netCord = Color(0xFFE0F7FA),
        isDarkIce = false,
        scratchColor = Color(0x30FFFFFF)
    )
}

enum class MatchPhase {
    COUNTDOWN,
    PLAYING,
    GOAL_CELEBRATION,
    PAUSED,
    FINISHED
}

data class Vec2(val x: Float = 0f, val y: Float = 0f)

data class TrailPoint(
    val x: Float,
    val y: Float,
    val alpha: Float,
    val isHot: Boolean,
    val radius: Float
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
    val isGlow: Boolean = false,
    val isConfetti: Boolean = false,
    val rotation: Float = 0f,
    val vRot: Float = 0f
)

data class Shockwave(
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color,
    val strokeWidth: Float
)

data class SkateMark(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val alpha: Float
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    val subText: String? = null,
    val color: Color,
    val age: Float,
    val duration: Float
)

data class MalletState(
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float,
    val hitPulse: Float = 0f,
    val heatAura: Float = 0f
)

data class PuckState(
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float,
    val spin: Float = 0f,
    val angle: Float = 0f,
    val heatLevel: Float = 0f, // 0..1 super slapshot glow
    val lastHitter: Int = 0    // 0 none, 1 bottom player, 2 top player/AI
)

data class GoalNetState(
    val topBulge: Float = 0f,
    val topBulgeVel: Float = 0f,
    val topHitX: Float = 0f,
    val bottomBulge: Float = 0f,
    val bottomBulgeVel: Float = 0f,
    val bottomHitX: Float = 0f,
    val topLightFlash: Float = 0f,
    val bottomLightFlash: Float = 0f
)

data class GameSnapshot(
    val worldWidth: Float = 100f,
    val worldHeight: Float = 172f,
    val cornerRadius: Float = 14f,
    val goalWidth: Float = 36f,
    val goalDepth: Float = 9.5f,
    val p1: MalletState = MalletState(50f, 140f, radius = 8.4f),
    val p2: MalletState = MalletState(50f, 32f, radius = 8.4f),
    val puck: PuckState = PuckState(50f, 86f, radius = 5.4f),
    val net: GoalNetState = GoalNetState(),
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val phase: MatchPhase = MatchPhase.COUNTDOWN,
    val countdownTimer: Float = 2.6f,
    val lastScorer: Int = 0,
    val winner: Int = 0,
    val streakP1: Int = 0,
    val streakP2: Int = 0,
    val maxSpeedKmh: Int = 0,
    val currentSpeedKmh: Int = 0,
    val p1Saves: Int = 0,
    val p1Slapshots: Int = 0,
    val shakeX: Float = 0f,
    val shakeY: Float = 0f,
    val goalSirenPhase: Float = 0f,
    val trail: List<TrailPoint> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<Shockwave> = emptyList(),
    val skateMarks: List<SkateMark> = emptyList(),
    val callout: FloatingCallout? = null,
    val frameTimeSec: Float = 0f,
    val ambientFrost: List<Particle> = emptyList(),
    val hasStartedDragP1: Boolean = false,
    val hasStartedDragP2: Boolean = false
)

sealed interface GameEvent {
    data class MalletHit(val intensity: Float, val isSuperShot: Boolean) : GameEvent
    data class WallBounce(val intensity: Float) : GameEvent
    data class GoalScored(val scorer: Int, val speedKmh: Int, val streak: Int) : GameEvent
    data class SaveMade(val player: Int) : GameEvent
    data class CountdownTick(val isGo: Boolean) : GameEvent
    data class MatchFinished(val winner: Int, val fastestKmh: Int, val bestStreak: Int) : GameEvent
}

data class PlayerStats(
    val totalWins: Int = 0,
    val bestStreak: Int = 0,
    val fastestShotKmh: Int = 0,
    val selectedArena: ArenaTheme = ArenaTheme.OLYMPIC,
    val selectedDifficulty: Difficulty = Difficulty.MEDIUM,
    val selectedMode: GameMode = GameMode.VS_AI,
    val targetScore: Int = 7,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)
