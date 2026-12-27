package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeRed
import com.example.ui.theme.IceWhite
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VictoryEmerald
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 6-vs-6 Direct-Touch Air-Hockey Physics Engine.
 * Big 3D striker mallets, zero buttons, true sub-stepped circular collisions,
 * scrolling camera, 3 periods + overtime golden goal, and smart team AI.
 */
class TeamHockeyEngine(
    private val onEvent: (TeamGameEvent) -> Unit
) {
    private val rng = Random(System.currentTimeMillis())

    private var gameMode = GameMode.MODE_6V6
    var worldWidth = gameMode.worldWidth
        private set
    var worldHeight = gameMode.worldHeight
        private set
    private var cornerRadius = gameMode.cornerRadius
    private var goalWidth = gameMode.goalWidth
    private var goalDepth = gameMode.goalDepth
    private val postRadius = 1.9f

    private var arenaTheme = ArenaTheme.OLYMPIC
    private var difficulty = Difficulty.MEDIUM
    private var initialUserPos = PlayerPosition.C
    private var periodDurationSec = 45

    private val players = ArrayList<HockeyPlayer>(12)
    private var activeUserId = 0
    private var puck = PuckState(worldWidth * 0.5f, worldHeight * 0.5f)
    private var net = GoalNetState()

    private var camX = worldWidth * 0.5f
    private var camY = worldHeight * 0.5f

    // Direct touch-and-drag target for active striker mallet!
    private var userTarget: Vec2? = null
    private var hasStartedDrag = false

    // Match state
    private var phase = TeamMatchPhase.FACE_OFF
    private var previousPhase = TeamMatchPhase.PLAYING
    private var period = 1
    private var isOvertime = false
    private var periodTimeLeft = 45f
    private var countdownTimer = 2.0f
    private var lastCountdownInt = 4
    private var celebrationTimer = 0f
    private var lastScorerTeam = 0
    private var winnerTeam = 0

    private var scoreTeam1 = 0
    private var scoreTeam2 = 0
    private var shotsTeam1 = 0
    private var shotsTeam2 = 0
    private var savesTeam1 = 0
    private var passesTeam1 = 0
    private var checksTeam1 = 0
    private var maxSpeedKmh = 0

    // Juice & VFX
    private var hitstopTimer = 0f
    private var shakeIntensity = 0f
    private var shakeX = 0f
    private var shakeY = 0f
    private var goalSirenPhase = 0f
    private var frameTimeSec = 0f
    private var calloutSeq = 0L
    private var callout: FloatingCallout? = null
    private var saveCooldown = 0f
    private var slapshotCalloutCooldown = 0f
    private var aiThinkTimer = 0f
    private var stuckTimer = 0f
    private var cornerBattleTimer = 0f
    private var isCornerBattleActive = false
    private var lastPuckForStuck = Vec2(worldWidth * 0.5f, worldHeight * 0.5f)

    private val trail = ArrayList<TrailPoint>(32)
    private val particles = ArrayList<Particle>(260)
    private val shockwaves = ArrayList<Shockwave>(24)
    private val skateMarks = ArrayList<SkateMark>(140)
    private val ambientFrost = ArrayList<Particle>(32)

    init {
        initAmbientFrost()
        buildFormation(initialUserPos)
    }

    fun configure(
        mode: GameMode,
        arena: ArenaTheme,
        difficulty: Difficulty,
        position: PlayerPosition,
        periodSeconds: Int
    ) {
        val modeChanged = this.gameMode != mode
        this.gameMode = mode
        this.worldWidth = mode.worldWidth
        this.worldHeight = mode.worldHeight
        this.cornerRadius = mode.cornerRadius
        this.goalWidth = mode.goalWidth
        this.goalDepth = mode.goalDepth
        this.arenaTheme = arena
        this.difficulty = difficulty
        this.initialUserPos = position
        this.periodDurationSec = periodSeconds
        if (modeChanged) {
            initAmbientFrost()
        }
    }

    fun startNewMatch() {
        worldWidth = gameMode.worldWidth
        worldHeight = gameMode.worldHeight
        cornerRadius = gameMode.cornerRadius
        goalWidth = gameMode.goalWidth
        goalDepth = gameMode.goalDepth
        scoreTeam1 = 0
        scoreTeam2 = 0
        shotsTeam1 = 0
        shotsTeam2 = 0
        savesTeam1 = 0
        passesTeam1 = 0
        checksTeam1 = 0
        maxSpeedKmh = 0
        period = 1
        isOvertime = false
        periodTimeLeft = periodDurationSec.toFloat()
        lastScorerTeam = 0
        winnerTeam = 0
        goalSirenPhase = 0f
        shakeIntensity = 0f
        userTarget = null
        hasStartedDrag = false
        cornerBattleTimer = 0f
        isCornerBattleActive = false
        trail.clear()
        particles.clear()
        shockwaves.clear()
        skateMarks.clear()
        net = GoalNetState()
        callout = null
        initAmbientFrost()
        resetForFaceOff()
        if (gameMode.usePeriods) {
            pushCallout("1-TAYM", null, arenaTheme.p1Glow, 1.0f)
        } else {
            pushCallout("1×1", "${gameMode.targetGoals} golgacha!", arenaTheme.p1Glow, 1.15f)
        }
    }

    fun startNextPeriod() {
        if (phase != TeamMatchPhase.INTERMISSION) return
        if (period < 3) {
            period++
            periodTimeLeft = periodDurationSec.toFloat()
            isOvertime = false
            resetForFaceOff()
            pushCallout("$period-TAYM", null, arenaTheme.p1Glow, 1.0f)
        } else {
            period = 4
            isOvertime = true
            periodTimeLeft = 0f
            resetForFaceOff()
            pushCallout("OVERTAYM", "Birinchi gol — g‘alaba!", TrophyGold, 1.3f)
        }
    }

    fun pause() {
        if (phase != TeamMatchPhase.PAUSED && phase != TeamMatchPhase.FINISHED && phase != TeamMatchPhase.INTERMISSION) {
            previousPhase = phase
            phase = TeamMatchPhase.PAUSED
            userTarget = null
        }
    }

    fun resume() {
        if (phase == TeamMatchPhase.PAUSED) {
            phase = previousPhase
        }
    }

    /**
     * When the player touches down on the ice: if they tap right on another blue teammate
     * striker mallet, seamlessly switch active control to that teammate!
     */
    fun onTouchDownWorld(wx: Float, wy: Float) {
        hasStartedDrag = true
        if (gameMode != GameMode.MODE_1V1) {
            var bestId = activeUserId
            var bestDist = Float.MAX_VALUE
            for (p in players) {
                if (p.team != 1) continue
                val d = hypot(wx - p.x, wy - p.y)
                if (d <= p.radius * 2.15f && d < bestDist) {
                    bestDist = d
                    bestId = p.id
                }
            }
            if (bestId != activeUserId) {
                updatePlayer(activeUserId) { it.copy(isUserControlled = false) }
                activeUserId = bestId
                updatePlayer(activeUserId) { it.copy(isUserControlled = true) }
                val chosen = players[activeUserId]
                spawnShockwave(chosen.x, chosen.y, 14f, arenaTheme.p1Glow, 1.4f, 0.28f)
            }
        }
        setUserTargetWorld(wx, wy)
    }

    fun setUserTargetWorld(wx: Float, wy: Float) {
        hasStartedDrag = true
        userTarget = Vec2(wx, wy)
    }

    fun clearUserTarget() {
        userTarget = null
    }

    /**
     * Returns the ID of a blue team striker mallet directly under (wx, wy), or -1 if none.
     */
    fun findTeammateAtWorld(wx: Float, wy: Float): Int {
        var bestId = -1
        var bestDist = Float.MAX_VALUE
        for (p in players) {
            if (p.team != 1) continue
            val d = hypot(wx - p.x, wy - p.y)
            if (d <= p.radius * 2.15f && d < bestDist) {
                bestDist = d
                bestId = p.id
            }
        }
        return bestId
    }

    fun getActiveUserId(): Int = activeUserId

    fun nudgeUserByRemote(dx: Float, dy: Float, stepDist: Float = 8.5f) {
        val user = players.getOrNull(activeUserId) ?: return
        hasStartedDrag = true
        val base = userTarget ?: Vec2(user.x, user.y)
        userTarget = Vec2(
            (base.x + dx * stepDist).coerceIn(user.radius + 1f, worldWidth - user.radius - 1f),
            (base.y + dy * stepDist).coerceIn(user.radius + 1f, worldHeight - user.radius - 1f)
        )
    }

    private fun buildFormation(userPos: PlayerPosition) {
        players.clear()
        val cx = worldWidth * 0.5f

        when (gameMode) {
            GameMode.MODE_1V1 -> {
                activeUserId = 0
                players.add(
                    HockeyPlayer(
                        id = 0,
                        team = 1,
                        position = PlayerPosition.C,
                        jersey = 10,
                        x = cx,
                        y = worldHeight - 28f,
                        radius = 7.6f,
                        isUserControlled = true,
                        homeX = cx,
                        homeY = worldHeight - 28f
                    )
                )
                players.add(
                    HockeyPlayer(
                        id = 1,
                        team = 2,
                        position = PlayerPosition.C,
                        jersey = 10,
                        x = cx,
                        y = 28f,
                        radius = 7.6f,
                        isUserControlled = false,
                        homeX = cx,
                        homeY = 28f
                    )
                )
            }

            GameMode.MODE_3V3 -> {
                // Equal rink size to 1v1 (100x168) with 3 big striker mallets per team!
                val t1Specs = listOf(
                    Triple(PlayerPosition.GK, cx, worldHeight - 16f),
                    Triple(PlayerPosition.LD, cx - 22f, worldHeight - 48f),
                    Triple(PlayerPosition.C, cx, worldHeight * 0.5f + 20f)
                )
                activeUserId = 2
                t1Specs.forEachIndexed { idx, (pos, hx, hy) ->
                    val isUser = idx == activeUserId
                    players.add(
                        HockeyPlayer(
                            id = idx,
                            team = 1,
                            position = pos,
                            jersey = pos.jersey,
                            x = hx,
                            y = hy,
                            radius = if (pos == PlayerPosition.GK) 6.9f else 6.4f,
                            isUserControlled = isUser,
                            homeX = hx,
                            homeY = hy
                        )
                    )
                }
                val t2Specs = listOf(
                    Triple(PlayerPosition.GK, cx, 16f),
                    Triple(PlayerPosition.RD, cx + 22f, 48f),
                    Triple(PlayerPosition.C, cx, worldHeight * 0.5f - 20f)
                )
                t2Specs.forEachIndexed { idx, (pos, hx, hy) ->
                    players.add(
                        HockeyPlayer(
                            id = 3 + idx,
                            team = 2,
                            position = pos,
                            jersey = pos.jersey,
                            x = hx,
                            y = hy,
                            radius = if (pos == PlayerPosition.GK) 6.9f else 6.4f,
                            isUserControlled = false,
                            homeX = hx,
                            homeY = hy
                        )
                    )
                }
            }

            GameMode.MODE_6V6 -> {
                // Team 1 (Bottom / User team, attacks UP toward y = 0)
                val t1Specs = listOf(
                    Triple(PlayerPosition.GK, cx, worldHeight - 19f),
                    Triple(PlayerPosition.LD, cx - 32f, worldHeight - 62f),
                    Triple(PlayerPosition.RD, cx + 32f, worldHeight - 62f),
                    Triple(PlayerPosition.LW, cx - 42f, worldHeight - 102f),
                    Triple(PlayerPosition.C, cx, worldHeight * 0.5f + 22f),
                    Triple(PlayerPosition.RW, cx + 42f, worldHeight - 102f)
                )
                t1Specs.forEachIndexed { idx, (pos, hx, hy) ->
                    val isUser = pos == userPos
                    if (isUser) activeUserId = idx
                    players.add(
                        HockeyPlayer(
                            id = idx,
                            team = 1,
                            position = pos,
                            jersey = pos.jersey,
                            x = hx,
                            y = hy,
                            radius = if (pos == PlayerPosition.GK) 8.0f else 7.1f,
                            isUserControlled = isUser,
                            homeX = hx,
                            homeY = hy
                        )
                    )
                }

                // Team 2 (Top / AI team, attacks DOWN toward y = worldHeight)
                val t2Specs = listOf(
                    Triple(PlayerPosition.GK, cx, 19f),
                    Triple(PlayerPosition.LD, cx + 32f, 62f),
                    Triple(PlayerPosition.RD, cx - 32f, 62f),
                    Triple(PlayerPosition.LW, cx + 42f, 102f),
                    Triple(PlayerPosition.C, cx, worldHeight * 0.5f - 22f),
                    Triple(PlayerPosition.RW, cx - 42f, 102f)
                )
                t2Specs.forEachIndexed { idx, (pos, hx, hy) ->
                    players.add(
                        HockeyPlayer(
                            id = 6 + idx,
                            team = 2,
                            position = pos,
                            jersey = pos.jersey,
                            x = hx,
                            y = hy,
                            radius = if (pos == PlayerPosition.GK) 8.0f else 7.1f,
                            isUserControlled = false,
                            homeX = hx,
                            homeY = hy
                        )
                    )
                }
            }
        }
    }

    private fun resetForFaceOff() {
        buildFormation(initialUserPos)
        puck = PuckState(
            x = worldWidth * 0.5f,
            y = worldHeight * 0.5f,
            vx = 0f,
            vy = 0f,
            radius = 3.6f,
            heatLevel = 0f,
            lastTouchTeam = 0,
            lastTouchId = -1
        )
        trail.clear()
        phase = TeamMatchPhase.FACE_OFF
        countdownTimer = 2.0f
        lastCountdownInt = 4
        camX = worldWidth * 0.5f
        camY = worldHeight * 0.5f
        stuckTimer = 0f
        cornerBattleTimer = 0f
        isCornerBattleActive = false
    }

    fun step(rawDt: Float): TeamMatchSnapshot {
        val dt = rawDt.coerceIn(0.001f, 0.033f)
        frameTimeSec += dt

        updateAmbientFrost(dt)
        updateNetSprings(dt)

        if (phase == TeamMatchPhase.PAUSED || phase == TeamMatchPhase.INTERMISSION) {
            updateParticles(dt * 0.2f)
            return snapshot()
        }

        // Decay screen shake
        if (shakeIntensity > 0.02f) {
            shakeX = (rng.nextFloat() * 2f - 1f) * shakeIntensity
            shakeY = (rng.nextFloat() * 2f - 1f) * shakeIntensity
            shakeIntensity *= (1f - dt * 11f).coerceAtLeast(0f)
        } else {
            shakeIntensity = 0f
            shakeX = 0f
            shakeY = 0f
        }

        saveCooldown = (saveCooldown - dt).coerceAtLeast(0f)
        slapshotCalloutCooldown = (slapshotCalloutCooldown - dt).coerceAtLeast(0f)
        callout = callout?.let { c ->
            val nextAge = c.age + dt
            if (nextAge >= c.duration) null else c.copy(age = nextAge)
        }

        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            updateParticles(dt * 0.3f)
            updateShockwaves(dt * 0.45f)
            return snapshot()
        }

        when (phase) {
            TeamMatchPhase.FACE_OFF -> {
                countdownTimer -= dt
                val cInt = ceil(countdownTimer / 0.65f).toInt()
                if (cInt in 1..3 && cInt < lastCountdownInt) {
                    lastCountdownInt = cInt
                    onEvent(TeamGameEvent.CountdownTick(isGo = false))
                    spawnShockwave(puck.x, puck.y, 28f, arenaTheme.p1Glow, 1.4f, 0.45f)
                }
                // Let player smoothly position their striker during countdown!
                updateUserMallet(dt)
                updateCamera(dt)
                updateParticles(dt)
                updateShockwaves(dt)
                if (countdownTimer <= 0f) {
                    phase = TeamMatchPhase.PLAYING
                    onEvent(TeamGameEvent.CountdownTick(isGo = true))
                    spawnShockwave(puck.x, puck.y, 38f, IceWhite, 2.0f, 0.5f)
                    pushCallout("BOSHLADIK!", null, arenaTheme.p1Glow, 0.72f)
                    val vx = (rng.nextFloat() * 2f - 1f) * 26f
                    val vy = if (lastScorerTeam == 1) -28f else 28f
                    puck = puck.copy(vx = vx, vy = vy)
                }
            }

            TeamMatchPhase.PLAYING -> {
                if (gameMode.usePeriods && !isOvertime) {
                    periodTimeLeft = (periodTimeLeft - dt).coerceAtLeast(0f)
                    if (periodTimeLeft <= 0f) {
                        handlePeriodEnd()
                        return snapshot()
                    }
                }

                aiThinkTimer -= dt
                val doThink = aiThinkTimer <= 0f
                if (doThink) aiThinkTimer = difficulty.reactionDelay

                updateCornerBattleDetection(dt)

                // 4 sub-steps per frame so ultra-fast slapshots NEVER tunnel through big mallets!
                val subSteps = 4
                val subDt = dt / subSteps
                val t1Chaser = findClosestFieldPlayer(team = 1, excludeId = activeUserId)
                val t2Chaser = findClosestFieldPlayer(team = 2, excludeId = -1)
                val t1Helper = if (isCornerBattleActive) {
                    findClosestFieldPlayer(team = 1, excludeId = activeUserId, excludeId2 = t1Chaser)
                } else -1
                val t2Helper = if (isCornerBattleActive) {
                    findClosestFieldPlayer(team = 2, excludeId = t2Chaser)
                } else -1

                for (s in 0 until subSteps) {
                    updateUserMallet(subDt)
                    updateAiMallets(subDt, t1Chaser, t2Chaser, t1Helper, t2Helper)
                    resolveMalletMalletCollisions()
                    stepPuckPhysics(subDt)
                    if (phase != TeamMatchPhase.PLAYING) break
                }

                checkCornerStuck(dt)
                updateCamera(dt)
                updatePuckTrail(dt)
                updateParticles(dt)
                updateShockwaves(dt)
                updateSkateMarks(dt)
            }

            TeamMatchPhase.GOAL_CELEBRATION -> {
                celebrationTimer -= dt
                goalSirenPhase += dt * 11f
                stepNetPuckRoll(dt * 0.3f)
                updateCamera(dt)
                updateParticles(dt)
                updateShockwaves(dt)
                updateSkateMarks(dt)
                if (celebrationTimer <= 0f) {
                    goalSirenPhase = 0f
                    if (isOvertime) {
                        finishMatch(lastScorerTeam)
                    } else if (!gameMode.usePeriods && (scoreTeam1 >= gameMode.targetGoals || scoreTeam2 >= gameMode.targetGoals)) {
                        finishMatch(if (scoreTeam1 >= gameMode.targetGoals) 1 else 2)
                    } else {
                        resetForFaceOff()
                    }
                }
            }

            TeamMatchPhase.FINISHED -> {
                goalSirenPhase += dt * 3.5f
                if (rng.nextFloat() < dt * 3.5f) {
                    spawnConfettiBurst(
                        x = camX + (rng.nextFloat() * 2f - 1f) * 48f,
                        y = camY + (rng.nextFloat() * 2f - 1f) * 56f,
                        count = 16
                    )
                }
                updateParticles(dt)
                updateShockwaves(dt)
            }

            TeamMatchPhase.PAUSED, TeamMatchPhase.INTERMISSION -> Unit
        }

        return snapshot()
    }

    private fun handlePeriodEnd() {
        onEvent(TeamGameEvent.PeriodEnded)
        if (period < 3) {
            phase = TeamMatchPhase.INTERMISSION
            pushCallout("$period-TAYM TUGADI", null, TrophyGold, 1.4f)
        } else {
            if (scoreTeam1 != scoreTeam2) {
                finishMatch(if (scoreTeam1 > scoreTeam2) 1 else 2)
            } else {
                phase = TeamMatchPhase.INTERMISSION
                pushCallout("DURRANG!", "Overtaym — birinchi gol!", TrophyGold, 1.6f)
            }
        }
    }

    private fun finishMatch(winTeam: Int) {
        winnerTeam = winTeam
        phase = TeamMatchPhase.FINISHED
        spawnConfettiBurst(camX - 24f, camY - 22f, 32)
        spawnConfettiBurst(camX + 24f, camY - 22f, 32)
        spawnConfettiBurst(camX, camY, 44)
        spawnShockwave(camX, camY, 64f, TrophyGold, 3.0f, 0.9f)
        onEvent(TeamGameEvent.MatchFinished(winnerTeam = winTeam, fastestKmh = maxSpeedKmh))
    }

    private fun updateUserMallet(dt: Float) {
        val user = players.getOrNull(activeUserId) ?: return
        val oldX = user.x
        val oldY = user.y
        val target = userTarget
        var nx: Float
        var ny: Float

        if (target != null) {
            // Instant, crisp 1v1-style air-hockey drag tracking directly beneath finger!
            val follow = (dt * 34f).coerceIn(0f, 1f)
            nx = oldX + (target.x - oldX) * follow
            ny = oldY + (target.y - oldY) * follow
        } else {
            nx = oldX + user.vx * dt
            ny = oldY + user.vy * dt
        }

        val minY = if (gameMode == GameMode.MODE_1V1) worldHeight * 0.5f + user.radius + 0.6f else user.radius + 1.0f
        val clamped = clampInsideRink(nx, ny, user.radius + 1.0f, minY = minY)
        var vx = (clamped.x - oldX) / dt
        var vy = (clamped.y - oldY) / dt

        if (target == null) {
            vx *= (1f - dt * 8.5f).coerceAtLeast(0f)
            vy *= (1f - dt * 8.5f).coerceAtLeast(0f)
        }

        val maxVel = 240f * user.position.speedMult
        val sp = hypot(vx, vy)
        if (sp > maxVel) {
            vx = vx * maxVel / sp
            vy = vy * maxVel / sp
        }

        if (hypot(clamped.x - oldX, clamped.y - oldY) > 0.7f && rng.nextFloat() < 0.45f) {
            skateMarks.add(SkateMark(oldX, oldY, clamped.x, clamped.y, 0.48f))
            if (skateMarks.size > 140) skateMarks.removeAt(0)
            if (sp > 65f && particles.size < 220) {
                spawnIceSpray(clamped.x, clamped.y, -vx / sp, -vy / sp, 1)
            }
        }

        players[activeUserId] = user.copy(
            x = clamped.x,
            y = clamped.y,
            vx = vx,
            vy = vy,
            hitPulse = (user.hitPulse - dt * 4.5f).coerceAtLeast(0f),
            heatAura = (sp / 195f).coerceIn(0f, 1f)
        )
    }

    private fun updateAiMallets(
        dt: Float,
        t1Chaser: Int,
        t2Chaser: Int,
        t1Helper: Int,
        t2Helper: Int
    ) {
        val cx = worldWidth * 0.5f

        for (i in players.indices) {
            val p = players[i]
            if (p.isUserControlled) continue

            val oldX = p.x
            val oldY = p.y
            val isChaser = (p.id == t1Chaser || p.id == t2Chaser)
            val isHelper = (p.id == t1Helper || p.id == t2Helper)
            val skill = if (p.team == 1) 0.90f else difficulty.aiSkill
            val enemyGoalY = if (p.team == 1) 0f else worldHeight

            val target: Vec2 = when {
                // Classic 1v1 AI stays on top half and defends / fires sharp counter-shots!
                gameMode == GameMode.MODE_1V1 -> {
                    val homeY = 26f
                    val inAiHalf = puck.y < worldHeight * 0.5f + 6f
                    if (inAiHalf) {
                        val isPinnedNearWall = (puck.x < 18f || puck.x > worldWidth - 18f || puck.y < 20f) &&
                            hypot(puck.vx, puck.vy) < 28f
                        if (isPinnedNearWall) {
                            // Strike inward toward center ice so puck never gets stuck in corner
                            Vec2(puck.x + if (puck.x < cx) -3.5f else 3.5f, puck.y - 2.5f)
                        } else if (puck.y > p.y - 1.5f) {
                            Vec2(puck.x + puck.vx * 0.06f, (puck.y + puck.vy * 0.06f).coerceAtMost(worldHeight * 0.5f - p.radius - 1f))
                        } else {
                            val side = if (puck.x < cx) (p.radius + 7f) else -(p.radius + 7f)
                            Vec2((puck.x + side).coerceIn(p.radius + 4f, worldWidth - p.radius - 4f), (puck.y - 11f).coerceAtLeast(p.radius + 4f))
                        }
                    } else {
                        val guardX = (cx + (puck.x - cx) * 0.62f).coerceIn(cx - goalWidth * 0.52f, cx + goalWidth * 0.52f)
                        Vec2(guardX, homeY)
                    }
                }

                p.position == PlayerPosition.GK -> {
                    val homeY = if (p.team == 1) worldHeight - 16.5f else 16.5f
                    val tx = (cx + (puck.x - cx) * 0.42f).coerceIn(cx - goalWidth * 0.42f, cx + goalWidth * 0.42f)
                    val ty = if ((p.team == 1 && puck.y > worldHeight - 36f) || (p.team == 2 && puck.y < 36f)) {
                        puck.y.coerceIn(if (p.team == 1) worldHeight - 28f else 9f, if (p.team == 1) worldHeight - 9f else 28f)
                    } else homeY
                    Vec2(tx, ty)
                }

                // Helper AI rushes into corner/wall battles when 2 players get stuck 1v1!
                isHelper -> {
                    val escapeX = (cx - puck.x).coerceIn(-1f, 1f)
                    val approachOffset = if (p.team == 1) 4.5f else -4.5f
                    Vec2(
                        (puck.x - escapeX * 2.5f).coerceIn(p.radius + 2f, worldWidth - p.radius - 2f),
                        (puck.y + approachOffset).coerceIn(p.radius + 2f, worldHeight - p.radius - 2f)
                    )
                }

                isChaser -> {
                    val dx = cx - puck.x
                    val dy = enemyGoalY - puck.y
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val behindDist = p.radius + puck.radius - 0.5f
                    val isBehind = if (p.team == 1) puck.y < p.y + 1.5f else puck.y > p.y - 1.5f
                    val nearSideWall = puck.x < 18f || puck.x > worldWidth - 18f
                    if (isCornerBattleActive && nearSideWall) {
                        // Drive straight through the puck diagonally away from the wall
                        Vec2(puck.x + if (puck.x < cx) -2.2f else 2.2f, puck.y + if (p.team == 1) 2.5f else -2.5f)
                    } else if (isBehind) {
                        Vec2(puck.x + puck.vx * 0.05f, puck.y + puck.vy * 0.05f)
                    } else {
                        val side = if (puck.x < cx) (p.radius + 9f) else -(p.radius + 9f)
                        val offsetBack = if (p.team == 1) 12f else -12f
                        Vec2(puck.x - (dx / len) * behindDist + side * 0.5f, puck.y + offsetBack)
                    }
                }

                else -> {
                    val shiftX = (puck.x - cx) * 0.28f
                    val shiftY = (puck.y - worldHeight * 0.5f) * 0.36f
                    val tx = (p.homeX + shiftX).coerceIn(14f, worldWidth - 14f)
                    val ty = (p.homeY + shiftY).coerceIn(22f, worldHeight - 22f)
                    Vec2(tx, ty)
                }
            }

            val baseSpeed = when {
                isHelper -> 104f
                p.position == PlayerPosition.GK -> 84f
                gameMode == GameMode.MODE_1V1 -> 98f
                else -> 78f
            }
            val maxSpeed = baseSpeed * p.position.speedMult * skill
            val dx = target.x - p.x
            val dy = target.y - p.y
            val dist = hypot(dx, dy)
            val desiredVx: Float
            val desiredVy: Float
            if (dist > 0.6f) {
                val sp = min(maxSpeed, dist * 7.8f)
                desiredVx = (dx / dist) * sp
                desiredVy = (dy / dist) * sp
            } else {
                desiredVx = 0f
                desiredVy = 0f
            }

            val steer = (dt * (if (isHelper) 15f else 12f)).coerceIn(0f, 1f)
            val vx = p.vx + (desiredVx - p.vx) * steer
            val vy = p.vy + (desiredVy - p.vy) * steer
            val maxY = if (gameMode == GameMode.MODE_1V1) worldHeight * 0.5f - p.radius - 0.6f else worldHeight - (p.radius + 1.2f)
            val clamped = clampInsideRink(p.x + vx * dt, p.y + vy * dt, p.radius + 1.2f, maxY = maxY)
            val avx = (clamped.x - oldX) / dt
            val avy = (clamped.y - oldY) / dt

            if (hypot(clamped.x - oldX, clamped.y - oldY) > 0.8f && rng.nextFloat() < 0.28f) {
                skateMarks.add(SkateMark(oldX, oldY, clamped.x, clamped.y, 0.35f))
                if (skateMarks.size > 140) skateMarks.removeAt(0)
            }

            players[i] = p.copy(
                x = clamped.x,
                y = clamped.y,
                vx = avx,
                vy = avy,
                hitPulse = (p.hitPulse - dt * 4.5f).coerceAtLeast(0f),
                heatAura = (hypot(avx, avy) / 105f).coerceIn(0f, 1f)
            )
        }
    }

    private fun resolveMalletMalletCollisions() {
        for (i in 0 until players.size) {
            for (j in i + 1 until players.size) {
                val a = players[i]
                val b = players[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val minDist = a.radius + b.radius + 0.4f
                val d2 = dx * dx + dy * dy
                if (d2 >= minDist * minDist || d2 < 0.0001f) continue

                val d = sqrt(d2)
                val nx = dx / d
                val ny = dy / d
                val overlap = (minDist - d) * 0.5f

                val naPos = clampInsideRink(a.x - nx * overlap, a.y - ny * overlap, a.radius + 1f)
                val nbPos = clampInsideRink(b.x + nx * overlap, b.y + ny * overlap, b.radius + 1f)

                val relVx = b.vx - a.vx
                val relVy = b.vy - a.vy
                val vn = relVx * nx + relVy * ny
                var avx = a.vx
                var avy = a.vy
                var bvx = b.vx
                var bvy = b.vy
                var aPulse = a.hitPulse
                var bPulse = b.hitPulse

                if (vn < 0f) {
                    val bounce = -vn * 0.72f
                    avx -= nx * bounce
                    avy -= ny * bounce
                    bvx += nx * bounce
                    bvy += ny * bounce
                    if (abs(vn) > 65f && a.team != b.team) {
                        if (a.isUserControlled || b.isUserControlled) {
                            checksTeam1++
                            shakeIntensity = max(shakeIntensity, 1.8f)
                            spawnSparks((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f, 8, IceWhite, 55f)
                            onEvent(TeamGameEvent.BodyCheck(isUser = true))
                        }
                        aPulse = 0.7f
                        bPulse = 0.7f
                    }
                }

                players[i] = a.copy(x = naPos.x, y = naPos.y, vx = avx, vy = avy, hitPulse = aPulse)
                players[j] = b.copy(x = nbPos.x, y = nbPos.y, vx = bvx, vy = bvy, hitPulse = bPulse)
            }
        }
    }

    private fun stepPuckPhysics(dt: Float) {
        var px = puck.x
        var py = puck.y
        var vx = puck.vx
        var vy = puck.vy
        var spin = puck.spin
        var angle = puck.angle + spin * dt
        var heat = (puck.heatLevel - dt * 0.68f).coerceAtLeast(0f)
        var lastTeam = puck.lastTouchTeam
        var lastId = puck.lastTouchId

        // Crisp ice glide friction
        val speed = hypot(vx, vy)
        val drag = if (speed > 135f) 0.44f else 0.25f
        vx *= (1f - drag * dt).coerceAtLeast(0f)
        vy *= (1f - drag * dt).coerceAtLeast(0f)
        spin *= (1f - 1.4f * dt).coerceAtLeast(0f)

        // Subtle curve from spin
        if (abs(spin) > 0.5f && speed > 25f) {
            val nx = -vy / speed
            val ny = vx / speed
            vx += nx * spin * 0.08f * dt
            vy += ny * spin * 0.08f * dt
        }

        // Max speed clamp
        val maxPuckSpeed = 232f
        val spAfter = hypot(vx, vy)
        if (spAfter > maxPuckSpeed) {
            vx = vx * maxPuckSpeed / spAfter
            vy = vy * maxPuckSpeed / spAfter
        }

        px += vx * dt
        py += vy * dt

        // Collide puck against all 12 striker mallets!
        for (i in players.indices) {
            val m = players[i]
            val dx = px - m.x
            val dy = py - m.y
            val minDist = puck.radius + m.radius
            val d2 = dx * dx + dy * dy
            if (d2 >= minDist * minDist || d2 < 0.00001f) continue

            val d = sqrt(d2)
            val nx = dx / d
            val ny = dy / d
            px = m.x + nx * (minDist + 0.14f)
            py = m.y + ny * (minDist + 0.14f)

            val oldVy = vy
            val relVx = vx - m.vx
            val relVy = vy - m.vy
            val vn = relVx * nx + relVy * ny
            if (vn >= 0f) continue

            val impulse = -(1f + 0.88f) * vn
            vx += impulse * nx + m.vx * 0.36f
            vy += impulse * ny + m.vy * 0.36f

            // Tangential spin
            val tx = -ny
            val ty = nx
            spin = (spin * 0.4f - (relVx * tx + relVy * ty) * 0.18f).coerceIn(-22f, 22f)

            val impact = abs(vn)
            val newSp = hypot(vx, vy)
            val isSuper = impact > 112f || (newSp > 148f && hypot(m.vx, m.vy) > 78f)
            val isPass = lastTeam == m.team && lastId != m.id && lastId >= 0

            if (isPass && m.team == 1) passesTeam1++
            if (m.team == 1 && impact > 55f) shotsTeam1++
            else if (m.team == 2 && impact > 55f) shotsTeam2++

            // Goalie save detection!
            val towardOurGoal = (m.team == 1 && oldVy > 55f && py > worldHeight - 48f && vy < -20f)
            if (towardOurGoal && saveCooldown <= 0f) {
                savesTeam1++
                saveCooldown = 0.7f
                spawnShockwave(m.x, m.y, 20f, VictoryEmerald, 2.0f, 0.42f)
                spawnSparks(px, py, 14, VictoryEmerald, 68f)
                pushCallout("AJOYIB SEYV!", null, VictoryEmerald, 0.82f)
                onEvent(TeamGameEvent.SaveMade(team = 1))
            }

            val cx = px - nx * puck.radius
            val cy = py - ny * puck.radius
            val glow = if (m.team == 1) arenaTheme.p1Glow else arenaTheme.p2Glow

            if (isSuper) {
                heat = 1f
                hitstopTimer = 0.028f
                shakeIntensity = max(shakeIntensity, 3.2f)
                spawnShockwave(cx, cy, 30f, BlazeOrange, 2.4f, 0.42f)
                spawnSparks(cx, cy, 20, BlazeOrange, 110f)
                val kmh = speedToKmh(newSp)
                if (m.isUserControlled && slapshotCalloutCooldown <= 0f && kmh >= 120) {
                    slapshotCalloutCooldown = 1.4f
                    pushCallout("OLOVLI ZARBA!", "$kmh km/s", BlazeOrange, 0.85f)
                }
                onEvent(TeamGameEvent.ShotFired(power = 1f, isSuper = true))
            } else if (impact > 12f) {
                val intensity = (impact / 112f).coerceIn(0.18f, 0.92f)
                if (impact > 62f) {
                    heat = max(heat, 0.42f)
                    shakeIntensity = max(shakeIntensity, intensity * 1.25f)
                }
                spawnShockwave(cx, cy, 12f + intensity * 10f, glow, 1.4f, 0.28f)
                spawnSparks(cx, cy, (5 + intensity * 8).toInt(), glow, 40f + intensity * 52f)
                if (isPass) onEvent(TeamGameEvent.PassMade(isUser = m.isUserControlled))
                else onEvent(TeamGameEvent.ShotFired(power = intensity, isSuper = false))
            }

            players[i] = m.copy(hitPulse = 1f)
            lastTeam = m.team
            lastId = m.id
        }

        // Goal posts & rounded stadium corners
        val goalLeft = (worldWidth - goalWidth) * 0.5f
        val goalRight = goalLeft + goalWidth
        val inGoalX = px > goalLeft + puck.radius * 0.25f && px < goalRight - puck.radius * 0.25f

        val posts = arrayOf(
            Vec2(goalLeft, 0f),
            Vec2(goalRight, 0f),
            Vec2(goalLeft, worldHeight),
            Vec2(goalRight, worldHeight)
        )
        for (post in posts) {
            val dx = px - post.x
            val dy = py - post.y
            val minDist = puck.radius + postRadius
            val d2 = dx * dx + dy * dy
            if (d2 < minDist * minDist && d2 > 0.0001f) {
                val d = sqrt(d2)
                val nx = dx / d
                val ny = dy / d
                px = post.x + nx * minDist
                py = post.y + ny * minDist
                val vn = vx * nx + vy * ny
                if (vn < 0f) {
                    vx -= 1.88f * vn * nx
                    vy -= 1.88f * vn * ny
                    if (abs(vn) > 18f) {
                        spawnSparks(post.x, post.y, 10, TrophyGold, 62f)
                        onEvent(TeamGameEvent.WallBounce(0.75f))
                    }
                }
            }
        }

        val cr = cornerRadius
        val ccx = when {
            px < cr -> cr
            px > worldWidth - cr -> worldWidth - cr
            else -> null
        }
        val ccy = when {
            py < cr -> cr
            py > worldHeight - cr -> worldHeight - cr
            else -> null
        }
        if (ccx != null && ccy != null) {
            val dx = px - ccx
            val dy = py - ccy
            val dist = hypot(dx, dy)
            val maxD = cr - puck.radius
            if (dist > maxD && dist > 0.0001f) {
                val nx = dx / dist
                val ny = dy / dist
                px = ccx + nx * maxD
                py = ccy + ny * maxD
                val vn = vx * nx + vy * ny
                if (vn > 0f) {
                    vx -= 1.88f * vn * nx
                    vy -= 1.88f * vn * ny
                    if (abs(vn) > 22f) {
                        spawnSparks(px, py, 6, arenaTheme.boardTrim, 40f)
                        onEvent(TeamGameEvent.WallBounce((abs(vn) / 120f).coerceIn(0.22f, 1f)))
                    }
                }
            }
        } else {
            if (px < puck.radius) {
                px = puck.radius
                if (vx < 0f) {
                    if (abs(vx) > 20f) onEvent(TeamGameEvent.WallBounce((abs(vx) / 120f).coerceIn(0.2f, 1f)))
                    vx = -vx * 0.88f
                }
            } else if (px > worldWidth - puck.radius) {
                px = worldWidth - puck.radius
                if (vx > 0f) {
                    if (abs(vx) > 20f) onEvent(TeamGameEvent.WallBounce((abs(vx) / 120f).coerceIn(0.2f, 1f)))
                    vx = -vx * 0.88f
                }
            }
            if (!inGoalX) {
                if (py < puck.radius) {
                    py = puck.radius
                    if (vy < 0f) {
                        if (abs(vy) > 20f) onEvent(TeamGameEvent.WallBounce((abs(vy) / 120f).coerceIn(0.2f, 1f)))
                        vy = -vy * 0.88f
                    }
                } else if (py > worldHeight - puck.radius) {
                    py = worldHeight - puck.radius
                    if (vy > 0f) {
                        if (abs(vy) > 20f) onEvent(TeamGameEvent.WallBounce((abs(vy) / 120f).coerceIn(0.2f, 1f)))
                        vy = -vy * 0.88f
                    }
                }
            }
        }

        val kmh = speedToKmh(hypot(vx, vy))
        if (kmh > maxSpeedKmh) maxSpeedKmh = kmh

        puck = puck.copy(
            x = px,
            y = py,
            vx = vx,
            vy = vy,
            angle = angle,
            spin = spin,
            heatLevel = heat,
            lastTouchTeam = lastTeam,
            lastTouchId = lastId
        )

        if (inGoalX && py < -puck.radius * 0.25f) {
            triggerGoal(scoringTeam = 1, shotSpeedKmh = kmh)
        } else if (inGoalX && py > worldHeight + puck.radius * 0.25f) {
            triggerGoal(scoringTeam = 2, shotSpeedKmh = kmh)
        }
    }

    private fun updateCornerBattleDetection(dt: Float) {
        if (gameMode == GameMode.MODE_1V1) {
            isCornerBattleActive = false
            cornerBattleTimer = 0f
            return
        }
        val nearWall = puck.x < 28f || puck.x > worldWidth - 28f ||
            puck.y < 34f || puck.y > worldHeight - 34f
        val puckSpeed = hypot(puck.vx, puck.vy)
        var t1Near = 0
        var t2Near = 0
        for (p in players) {
            val d = hypot(p.x - puck.x, p.y - puck.y)
            if (d <= 24f) {
                if (p.team == 1) t1Near++ else t2Near++
            }
        }
        val standoff = (t1Near >= 1 && t2Near >= 1 && puckSpeed < 46f) ||
            (nearWall && (t1Near + t2Near) >= 2 && puckSpeed < 64f)

        if (standoff) {
            cornerBattleTimer = (cornerBattleTimer + dt).coerceAtMost(2.5f)
            if (cornerBattleTimer >= 0.26f) {
                isCornerBattleActive = true
            }
        } else {
            cornerBattleTimer = (cornerBattleTimer - dt * 1.4f).coerceAtLeast(0f)
            if (cornerBattleTimer <= 0.05f) {
                isCornerBattleActive = false
            }
        }
    }

    private fun checkCornerStuck(dt: Float) {
        val moved = hypot(puck.x - lastPuckForStuck.x, puck.y - lastPuckForStuck.y)
        if (moved < 2.2f && hypot(puck.vx, puck.vy) < 16f) {
            stuckTimer += dt
            if (stuckTimer > 0.72f) {
                stuckTimer = 0f
                val px = if (puck.x < worldWidth * 0.5f) 56f else -56f
                val py = if (puck.y < worldHeight * 0.5f) 58f else -58f
                puck = puck.copy(vx = px, vy = py)
                spawnShockwave(puck.x, puck.y, 18f, IceWhite, 1.4f, 0.35f)
            }
        } else {
            stuckTimer = 0f
            lastPuckForStuck = Vec2(puck.x, puck.y)
        }
    }

    private fun findClosestFieldPlayer(team: Int, excludeId: Int, excludeId2: Int = -1): Int {
        var bestId = -1
        var bestDist = Float.MAX_VALUE
        for (p in players) {
            if (p.team != team || p.id == excludeId || p.id == excludeId2 || p.position == PlayerPosition.GK) continue
            val d = hypot(p.x - puck.x, p.y - puck.y)
            if (d < bestDist) {
                bestDist = d
                bestId = p.id
            }
        }
        return bestId
    }

    private fun triggerGoal(scoringTeam: Int, shotSpeedKmh: Int) {
        if (phase != TeamMatchPhase.PLAYING) return
        phase = TeamMatchPhase.GOAL_CELEBRATION
        celebrationTimer = 1.6f
        lastScorerTeam = scoringTeam
        goalSirenPhase = 0.01f
        shakeIntensity = 5.6f
        hitstopTimer = 0.05f
        userTarget = null

        if (scoringTeam == 1) {
            scoreTeam1++
            net = net.copy(
                topBulgeVel = 30f,
                topHitX = (puck.x - worldWidth * 0.5f).coerceIn(-goalWidth * 0.4f, goalWidth * 0.4f),
                topLightFlash = 1f
            )
        } else {
            scoreTeam2++
            net = net.copy(
                bottomBulgeVel = 30f,
                bottomHitX = (puck.x - worldWidth * 0.5f).coerceIn(-goalWidth * 0.4f, goalWidth * 0.4f),
                bottomLightFlash = 1f
            )
        }

        val goalY = if (scoringTeam == 1) 1.5f else worldHeight - 1.5f
        val accent = if (scoringTeam == 1) arenaTheme.p1Glow else BlazeRed
        spawnShockwave(puck.x, goalY, 64f, accent, 3.2f, 0.7f)
        spawnSparks(puck.x, goalY, 34, accent, 125f)
        spawnConfettiBurst(puck.x, if (scoringTeam == 1) 16f else worldHeight - 16f, 40)

        pushCallout(
            "GOL!",
            if (shotSpeedKmh >= 95) "$shotSpeedKmh km/s" else null,
            if (scoringTeam == 1) TrophyGold else BlazeRed,
            1.45f
        )
        onEvent(TeamGameEvent.GoalScored(team = scoringTeam, speedKmh = shotSpeedKmh))
    }

    private fun stepNetPuckRoll(dt: Float) {
        val goalLeft = (worldWidth - goalWidth) * 0.5f + puck.radius
        val goalRight = (worldWidth + goalWidth) * 0.5f - puck.radius
        val px = (puck.x + puck.vx * dt).coerceIn(goalLeft, goalRight)
        var py = puck.y + puck.vy * dt
        var vy = puck.vy * (1f - 3.5f * dt).coerceAtLeast(0f)
        if (lastScorerTeam == 1) {
            val back = -goalDepth + puck.radius
            if (py < back) { py = back; vy = 0f }
        } else if (lastScorerTeam == 2) {
            val back = worldHeight + goalDepth - puck.radius
            if (py > back) { py = back; vy = 0f }
        }
        puck = puck.copy(x = px, y = py, vx = puck.vx * (1f - 3.5f * dt).coerceAtLeast(0f), vy = vy)
    }

    private fun updateCamera(dt: Float) {
        val user = players.getOrNull(activeUserId)
        val targetX = if (user != null) puck.x * 0.65f + user.x * 0.35f else puck.x
        val targetY = if (user != null) puck.y * 0.68f + user.y * 0.32f else puck.y
        val smooth = (dt * 6.5f).coerceIn(0f, 1f)
        camX += (targetX - camX) * smooth
        camY += (targetY - camY) * smooth
    }

    private fun clampInsideRink(
        x: Float,
        y: Float,
        margin: Float,
        minY: Float = margin,
        maxY: Float = worldHeight - margin
    ): Vec2 {
        var cx = x.coerceIn(margin, worldWidth - margin)
        var cy = y.coerceIn(minY, maxY)
        val cr = cornerRadius
        val ccx = when {
            cx < cr -> cr
            cx > worldWidth - cr -> worldWidth - cr
            else -> null
        }
        val ccy = when {
            cy < cr -> cr
            cy > worldHeight - cr -> worldHeight - cr
            else -> null
        }
        if (ccx != null && ccy != null) {
            val dx = cx - ccx
            val dy = cy - ccy
            val d = hypot(dx, dy)
            val maxD = (cr - margin).coerceAtLeast(1f)
            if (d > maxD && d > 0.001f) {
                cx = ccx + dx * (maxD / d)
                cy = ccy + dy * (maxD / d)
            }
        }
        return Vec2(cx, cy)
    }

    private fun updateNetSprings(dt: Float) {
        val k = 148f
        val damp = 7.4f
        val topAcc = -k * net.topBulge - damp * net.topBulgeVel
        var tv = net.topBulgeVel + topAcc * dt
        var tb = net.topBulge + tv * dt
        if (abs(tb) < 0.02f && abs(tv) < 0.05f) { tb = 0f; tv = 0f }

        val botAcc = -k * net.bottomBulge - damp * net.bottomBulgeVel
        var bv = net.bottomBulgeVel + botAcc * dt
        var bb = net.bottomBulge + bv * dt
        if (abs(bb) < 0.02f && abs(bv) < 0.05f) { bb = 0f; bv = 0f }

        net = net.copy(
            topBulge = tb.coerceIn(-4f, 6.5f),
            topBulgeVel = tv,
            bottomBulge = bb.coerceIn(-4f, 6.5f),
            bottomBulgeVel = bv,
            topLightFlash = (net.topLightFlash - dt * 0.65f).coerceAtLeast(0f),
            bottomLightFlash = (net.bottomLightFlash - dt * 0.65f).coerceAtLeast(0f)
        )
    }

    private fun updatePuckTrail(dt: Float) {
        val speed = hypot(puck.vx, puck.vy)
        if (speed > 20f) {
            trail.add(
                TrailPoint(
                    x = puck.x,
                    y = puck.y,
                    alpha = ((speed / 120f) * 0.85f).coerceIn(0.22f, 0.94f),
                    isHot = puck.heatLevel > 0.35f,
                    radius = puck.radius * (0.85f + puck.heatLevel * 0.35f)
                )
            )
            if (puck.heatLevel > 0.35f && particles.size < 220 && rng.nextFloat() < 0.8f) {
                particles.add(
                    Particle(
                        x = puck.x + (rng.nextFloat() * 2f - 1f) * 2.4f,
                        y = puck.y + (rng.nextFloat() * 2f - 1f) * 2.4f,
                        vx = -puck.vx * 0.1f + (rng.nextFloat() * 2f - 1f) * 18f,
                        vy = -puck.vy * 0.1f + (rng.nextFloat() * 2f - 1f) * 18f,
                        life = 0.24f + rng.nextFloat() * 0.16f,
                        maxLife = 0.40f,
                        size = 1.2f + rng.nextFloat() * 1.5f,
                        color = if (rng.nextBoolean()) BlazeOrange else TrophyGold,
                        isGlow = true
                    )
                )
            }
        }
        for (i in trail.lastIndex downTo 0) {
            val t = trail[i]
            val na = t.alpha - dt * 3.5f
            if (na <= 0.03f) trail.removeAt(i)
            else trail[i] = t.copy(alpha = na, radius = t.radius * (1f - dt * 1.4f).coerceAtLeast(0.4f))
        }
        while (trail.size > 26) trail.removeAt(0)
    }

    private fun spawnIceSpray(x: Float, y: Float, dirX: Float, dirY: Float, count: Int) {
        repeat(count) {
            if (particles.size >= 240) return
            particles.add(
                Particle(
                    x = x + (rng.nextFloat() * 2f - 1f) * 3.0f,
                    y = y + (rng.nextFloat() * 2f - 1f) * 3.0f,
                    vx = dirX * (18f + rng.nextFloat() * 24f) + (rng.nextFloat() * 2f - 1f) * 16f,
                    vy = dirY * (18f + rng.nextFloat() * 24f) + (rng.nextFloat() * 2f - 1f) * 16f,
                    life = 0.26f + rng.nextFloat() * 0.18f,
                    maxLife = 0.44f,
                    size = 0.8f + rng.nextFloat() * 0.9f,
                    color = IceWhite.copy(alpha = 0.82f)
                )
            )
        }
    }

    private fun spawnSparks(x: Float, y: Float, count: Int, color: Color, baseSpeed: Float) {
        for (i in 0 until count) {
            if (particles.size >= 250) break
            val ang = rng.nextFloat() * (2f * PI.toFloat())
            val sp = baseSpeed * (0.35f + rng.nextFloat() * 0.85f)
            val life = 0.22f + rng.nextFloat() * 0.30f
            particles.add(
                Particle(
                    x = x, y = y,
                    vx = cos(ang) * sp, vy = sin(ang) * sp,
                    life = life, maxLife = life,
                    size = 0.9f + rng.nextFloat() * 1.5f,
                    color = if (i % 4 == 0) IceWhite else color,
                    isGlow = true
                )
            )
        }
    }

    private fun spawnConfettiBurst(x: Float, y: Float, count: Int) {
        val palette = listOf(arenaTheme.p1Glow, TrophyGold, BlazeOrange, VictoryEmerald, IceWhite, BlazeRed)
        for (i in 0 until count) {
            if (particles.size >= 260) break
            val ang = rng.nextFloat() * (2f * PI.toFloat())
            val sp = 28f + rng.nextFloat() * 82f
            val life = 0.9f + rng.nextFloat() * 0.9f
            particles.add(
                Particle(
                    x = x, y = y,
                    vx = cos(ang) * sp, vy = sin(ang) * sp - 14f,
                    life = life, maxLife = life,
                    size = 1.6f + rng.nextFloat() * 2.0f,
                    color = palette[i % palette.size],
                    isConfetti = true,
                    rotation = rng.nextFloat() * 360f,
                    vRot = (rng.nextFloat() * 2f - 1f) * 300f
                )
            )
        }
    }

    private fun spawnShockwave(x: Float, y: Float, maxR: Float, color: Color, stroke: Float, dur: Float) {
        if (shockwaves.size > 18) shockwaves.removeAt(0)
        shockwaves.add(Shockwave(x, y, 2f, maxR, dur, dur, color, stroke))
    }

    private fun updateParticles(dt: Float) {
        for (i in particles.lastIndex downTo 0) {
            val p = particles[i]
            val nl = p.life - dt
            if (nl <= 0f) particles.removeAt(i)
            else {
                val drag = if (p.isConfetti) 1.6f else 3.2f
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vx = p.vx * (1f - drag * dt).coerceAtLeast(0f),
                    vy = p.vy * (1f - drag * dt).coerceAtLeast(0f) + (if (p.isConfetti) 26f * dt else 0f),
                    life = nl,
                    rotation = p.rotation + p.vRot * dt
                )
            }
        }
    }

    private fun updateShockwaves(dt: Float) {
        for (i in shockwaves.lastIndex downTo 0) {
            val s = shockwaves[i]
            val nl = s.life - dt
            if (nl <= 0f) shockwaves.removeAt(i)
            else {
                val prog = 1f - nl / s.maxLife
                val eased = 1f - (1f - prog) * (1f - prog)
                shockwaves[i] = s.copy(life = nl, radius = 2f + (s.maxRadius - 2f) * eased)
            }
        }
    }

    private fun updateSkateMarks(dt: Float) {
        for (i in skateMarks.lastIndex downTo 0) {
            val m = skateMarks[i]
            val na = m.alpha - dt * 0.10f
            if (na <= 0.02f) skateMarks.removeAt(i)
            else skateMarks[i] = m.copy(alpha = na)
        }
    }

    private fun initAmbientFrost() {
        ambientFrost.clear()
        repeat(30) {
            ambientFrost.add(
                Particle(
                    x = rng.nextFloat() * worldWidth,
                    y = rng.nextFloat() * worldHeight,
                    vx = -2f + rng.nextFloat() * 4f,
                    vy = 3f + rng.nextFloat() * 6f,
                    life = 1f, maxLife = 1f,
                    size = 0.5f + rng.nextFloat() * 0.9f,
                    color = IceWhite.copy(alpha = 0.16f + rng.nextFloat() * 0.3f)
                )
            )
        }
    }

    private fun updateAmbientFrost(dt: Float) {
        for (i in ambientFrost.indices) {
            val f = ambientFrost[i]
            var nx = f.x + f.vx * dt
            var ny = f.y + f.vy * dt
            if (nx < 0f) nx = worldWidth
            if (nx > worldWidth) nx = 0f
            if (ny > worldHeight) { ny = 0f; nx = rng.nextFloat() * worldWidth }
            ambientFrost[i] = f.copy(x = nx, y = ny)
        }
    }

    private inline fun updatePlayer(id: Int, transform: (HockeyPlayer) -> HockeyPlayer) {
        if (id in players.indices) players[id] = transform(players[id])
    }

    private fun pushCallout(text: String, subText: String?, color: Color, duration: Float) {
        callout = FloatingCallout(++calloutSeq, text, subText, color, 0f, duration)
    }

    private fun speedToKmh(speed: Float): Int = (speed * 0.88f).toInt().coerceIn(0, 215)

    fun snapshot(): TeamMatchSnapshot {
        val user = players.getOrNull(activeUserId)
        return TeamMatchSnapshot(
            gameMode = gameMode,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            cornerRadius = cornerRadius,
            goalWidth = goalWidth,
            goalDepth = goalDepth,
            camX = camX,
            camY = camY,
            players = players.toList(),
            puck = puck,
            net = net,
            scoreTeam1 = scoreTeam1,
            scoreTeam2 = scoreTeam2,
            shotsTeam1 = shotsTeam1,
            shotsTeam2 = shotsTeam2,
            savesTeam1 = savesTeam1,
            passesTeam1 = passesTeam1,
            checksTeam1 = checksTeam1,
            period = period,
            isOvertime = isOvertime,
            periodTimeLeft = periodTimeLeft,
            periodDuration = periodDurationSec,
            phase = phase,
            countdownTimer = countdownTimer,
            lastScorerTeam = lastScorerTeam,
            winnerTeam = winnerTeam,
            maxSpeedKmh = maxSpeedKmh,
            currentSpeedKmh = speedToKmh(hypot(puck.vx, puck.vy)),
            activePosition = user?.position ?: initialUserPos,
            hasStartedDrag = hasStartedDrag,
            shakeX = shakeX,
            shakeY = shakeY,
            goalSirenPhase = goalSirenPhase,
            trail = trail.toList(),
            particles = particles.toList(),
            shockwaves = shockwaves.toList(),
            skateMarks = skateMarks.toList(),
            ambientFrost = ambientFrost.toList(),
            callout = callout,
            frameTimeSec = frameTimeSec
        )
    }
}
