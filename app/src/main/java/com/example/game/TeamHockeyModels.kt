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

enum class AppRoute {
    MENU,
    POSITION_SELECT,
    PLAYING
}

enum class GameMode(
    val shortLabel: String,
    val worldWidth: Float,
    val worldHeight: Float,
    val cornerRadius: Float,
    val goalWidth: Float,
    val goalDepth: Float,
    val fitFullRink: Boolean,
    val cameraZoomWidth: Float,
    val showMiniRadar: Boolean,
    val usePeriods: Boolean,
    val targetGoals: Int
) {
    MODE_1V1(
        shortLabel = "1×1",
        worldWidth = 100f,
        worldHeight = 168f,
        cornerRadius = 18f,
        goalWidth = 34f,
        goalDepth = 10f,
        fitFullRink = true,
        cameraZoomWidth = 100f,
        showMiniRadar = false,
        usePeriods = false,
        targetGoals = 7
    ),
    MODE_3V3(
        shortLabel = "3×3",
        worldWidth = 100f,
        worldHeight = 168f,
        cornerRadius = 18f,
        goalWidth = 34f,
        goalDepth = 10f,
        fitFullRink = true,
        cameraZoomWidth = 100f,
        showMiniRadar = false,
        usePeriods = true,
        targetGoals = 0
    ),
    MODE_6V6(
        shortLabel = "6×6",
        worldWidth = 140f,
        worldHeight = 250f,
        cornerRadius = 22f,
        goalWidth = 38f,
        goalDepth = 11f,
        fitFullRink = false,
        cameraZoomWidth = 132f,
        showMiniRadar = true,
        usePeriods = true,
        targetGoals = 0
    )
}

enum class Difficulty(val reactionDelay: Float, val aiSkill: Float) {
    EASY(0.26f, 0.62f),
    MEDIUM(0.12f, 0.82f),
    HARD(0.04f, 1.00f)
}

enum class PlayerPosition(
    val code: String,
    val jersey: Int,
    val speedStat: Float,
    val shotStat: Float,
    val defenseStat: Float,
    val speedMult: Float,
    val shotMult: Float
) {
    GK("GK", 1, 0.86f, 0.72f, 1.00f, 0.96f, 0.94f),
    LD("LD", 4, 0.80f, 0.88f, 0.94f, 0.94f, 1.06f),
    RD("RD", 2, 0.80f, 0.88f, 0.94f, 0.94f, 1.06f),
    LW("LW", 11, 0.96f, 0.86f, 0.64f, 1.08f, 1.02f),
    C("C", 10, 0.92f, 0.96f, 0.76f, 1.04f, 1.12f),
    RW("RW", 9, 0.96f, 0.86f, 0.64f, 1.08f, 1.02f)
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
    val isDarkIce: Boolean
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
        p1Primary = Color(0xFF0072E5),
        p1Glow = IceCyan,
        p2Primary = Color(0xFFD9233B),
        p2Glow = Color(0xFFFF6E6E),
        puckBase = Color(0xFF101820),
        puckRim = Color(0xFF425870),
        puckTrail = Color(0xFF2FA8FF),
        puckHotTrail = BlazeOrange,
        netCord = Color(0xFFDCE8F4),
        isDarkIce = false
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
        p1Glow = Color(0xFF8EFBFF),
        p2Primary = NeonMagentaLine,
        p2Glow = Color(0xFFFF86C2),
        puckBase = Color(0xFFF6FBFF),
        puckRim = TrophyGold,
        puckTrail = NeonCyanLine,
        puckHotTrail = Color(0xFFFF4081),
        netCord = Color(0xFF91F8FF),
        isDarkIce = true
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
        p1Glow = Color(0xFF69F6EB),
        p2Primary = BlazeRed,
        p2Glow = TrophyGold,
        puckBase = Color(0xFF0D202B),
        puckRim = Color(0xFF67E8F9),
        puckTrail = Color(0xFF26C6DA),
        puckHotTrail = TrophyGold,
        netCord = Color(0xFFE0F7FA),
        isDarkIce = false
    )
}

enum class TeamMatchPhase {
    FACE_OFF,
    PLAYING,
    GOAL_CELEBRATION,
    INTERMISSION,
    PAUSED,
    FINISHED
}

data class Vec2(val x: Float = 0f, val y: Float = 0f)

data class HockeyPlayer(
    val id: Int,
    val team: Int,              // 1 bottom (user team), 2 top (AI team)
    val position: PlayerPosition,
    val jersey: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = 7.0f,   // Big chunky 3D striker mallet!
    val hitPulse: Float = 0f,
    val heatAura: Float = 0f,
    val isUserControlled: Boolean = false,
    val homeX: Float = 0f,
    val homeY: Float = 0f
)

data class PuckState(
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = 3.5f,
    val angle: Float = 0f,
    val spin: Float = 0f,
    val heatLevel: Float = 0f,
    val lastTouchTeam: Int = 0,
    val lastTouchId: Int = -1
)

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

data class TeamMatchSnapshot(
    val gameMode: GameMode = GameMode.MODE_6V6,
    val worldWidth: Float = 140f,
    val worldHeight: Float = 250f,
    val cornerRadius: Float = 22f,
    val goalWidth: Float = 38f,
    val goalDepth: Float = 11f,
    val camX: Float = 70f,
    val camY: Float = 125f,
    val players: List<HockeyPlayer> = emptyList(),
    val puck: PuckState = PuckState(70f, 125f),
    val net: GoalNetState = GoalNetState(),
    val scoreTeam1: Int = 0,
    val scoreTeam2: Int = 0,
    val shotsTeam1: Int = 0,
    val shotsTeam2: Int = 0,
    val savesTeam1: Int = 0,
    val passesTeam1: Int = 0,
    val checksTeam1: Int = 0,
    val period: Int = 1,
    val isOvertime: Boolean = false,
    val periodTimeLeft: Float = 45f,
    val periodDuration: Int = 45,
    val phase: TeamMatchPhase = TeamMatchPhase.FACE_OFF,
    val countdownTimer: Float = 2.1f,
    val lastScorerTeam: Int = 0,
    val winnerTeam: Int = 0,
    val maxSpeedKmh: Int = 0,
    val currentSpeedKmh: Int = 0,
    val activePosition: PlayerPosition = PlayerPosition.C,
    val hasStartedDrag: Boolean = false,
    val shakeX: Float = 0f,
    val shakeY: Float = 0f,
    val goalSirenPhase: Float = 0f,
    val trail: List<TrailPoint> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<Shockwave> = emptyList(),
    val skateMarks: List<SkateMark> = emptyList(),
    val ambientFrost: List<Particle> = emptyList(),
    val callout: FloatingCallout? = null,
    val frameTimeSec: Float = 0f
)

sealed interface TeamGameEvent {
    data class ShotFired(val power: Float, val isSuper: Boolean) : TeamGameEvent
    data class PassMade(val isUser: Boolean) : TeamGameEvent
    data class BodyCheck(val isUser: Boolean) : TeamGameEvent
    data class SaveMade(val team: Int) : TeamGameEvent
    data class WallBounce(val intensity: Float) : TeamGameEvent
    data class GoalScored(val team: Int, val speedKmh: Int) : TeamGameEvent
    data class CountdownTick(val isGo: Boolean) : TeamGameEvent
    data object PeriodEnded : TeamGameEvent
    data class MatchFinished(val winnerTeam: Int, val fastestKmh: Int) : TeamGameEvent
}

data class TeamSettings(
    val selectedMode: GameMode = GameMode.MODE_6V6,
    val selectedArena: ArenaTheme = ArenaTheme.OLYMPIC,
    val selectedDifficulty: Difficulty = Difficulty.MEDIUM,
    val selectedPosition: PlayerPosition = PlayerPosition.C,
    val periodSeconds: Int = 45,
    val soundEnabled: Boolean = true,
    val musicVolume: Int = 50,
    val sfxVolume: Int = 100,
    val hapticsEnabled: Boolean = true,
    val totalWins: Int = 0,
    val fastestShotKmh: Int = 0
)
