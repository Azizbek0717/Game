package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeRed
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IceWhite
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VictoryEmerald
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class HockeyEngine(
    private val onEvent: (GameEvent) -> Unit
) {
    private val rng = Random(System.currentTimeMillis())

    var worldWidth: Float = 100f
        private set
    var worldHeight: Float = 172f
        private set
    private var cornerRadius: Float = 14f
    private var goalWidth: Float = 36f
    private var goalDepth: Float = 9.5f
    private val postRadius = 1.75f

    private var arenaTheme: ArenaTheme = ArenaTheme.OLYMPIC
    private var gameMode: GameMode = GameMode.VS_AI
    private var difficulty: Difficulty = Difficulty.MEDIUM
    private var targetScore: Int = 7

    private var p1 = MalletState(50f, 140f, radius = 8.4f)
    private var p2 = MalletState(50f, 32f, radius = 8.4f)
    private var puck = PuckState(50f, 86f, radius = 5.4f)
    private var net = GoalNetState()

    private var p1Target: Vec2? = null
    private var p2Target: Vec2? = null
    private var hasStartedDragP1 = false
    private var hasStartedDragP2 = false

    private var p1Score = 0
    private var p2Score = 0
    private var phase = MatchPhase.COUNTDOWN
    private var previousPhase = MatchPhase.PLAYING
    private var countdownTimer = 2.6f
    private var lastCountdownInt = 4
    private var celebrationTimer = 0f
    private var lastScorer = 0
    private var winner = 0
    private var streakP1 = 0
    private var streakP2 = 0
    private var maxSpeedKmh = 0
    private var p1Saves = 0
    private var p1Slapshots = 0

    private var hitstopTimer = 0f
    private var shakeIntensity = 0f
    private var shakeX = 0f
    private var shakeY = 0f
    private var goalSirenPhase = 0f
    private var frameTimeSec = 0f
    private var saveCooldown = 0f
    private var slapshotCalloutCooldown = 0f
    private var calloutSeq = 0L
    private var callout: FloatingCallout? = null

    private var aiThinkTimer = 0f
    private var aiPredictedX = 50f
    private var aiAimBias = 0f
    private var aiStuckTimer = 0f
    private var lastPuckPosForStuck = Vec2(50f, 86f)

    private val trail = ArrayList<TrailPoint>(36)
    private val particles = ArrayList<Particle>(240)
    private val shockwaves = ArrayList<Shockwave>(24)
    private val skateMarks = ArrayList<SkateMark>(96)
    private val ambientFrost = ArrayList<Particle>(28)

    private var prevP1X = 50f
    private var prevP1Y = 140f
    private var prevP2X = 50f
    private var prevP2Y = 32f

    init {
        initAmbientFrost()
    }

    fun configure(
        arena: ArenaTheme,
        mode: GameMode,
        difficulty: Difficulty,
        targetScore: Int
    ) {
        this.arenaTheme = arena
        this.gameMode = mode
        this.difficulty = difficulty
        this.targetScore = targetScore
    }

    fun configureWorld(width: Float, height: Float) {
        if (width <= 10f || height <= 10f) return
        val aspect = (height / width).coerceIn(1.42f, 2.08f)
        val newHeight = 100f * aspect
        if (abs(newHeight - worldHeight) < 1.5f) return

        val scaleY = newHeight / worldHeight
        worldWidth = 100f
        worldHeight = newHeight
        cornerRadius = 14.5f
        goalWidth = 37f
        goalDepth = 9.5f

        p1 = p1.copy(y = (p1.y * scaleY).coerceIn(worldHeight * 0.5f + p1.radius, worldHeight - p1.radius - 2f))
        p2 = p2.copy(y = (p2.y * scaleY).coerceIn(p2.radius + 2f, worldHeight * 0.5f - p2.radius))
        puck = puck.copy(y = (puck.y * scaleY).coerceIn(puck.radius + 2f, worldHeight - puck.radius - 2f))
        prevP1Y = p1.y
        prevP2Y = p2.y
    }

    fun startNewMatch() {
        p1Score = 0
        p2Score = 0
        streakP1 = 0
        streakP2 = 0
        maxSpeedKmh = 0
        p1Saves = 0
        p1Slapshots = 0
        winner = 0
        lastScorer = 0
        trail.clear()
        particles.clear()
        shockwaves.clear()
        skateMarks.clear()
        net = GoalNetState()
        callout = null
        hasStartedDragP1 = false
        hasStartedDragP2 = false
        p1Target = null
        p2Target = null
        goalSirenPhase = 0f
        shakeIntensity = 0f
        resetPositions(scorer = 0)
        startCountdown()
    }

    fun pause() {
        if (phase != MatchPhase.PAUSED && phase != MatchPhase.FINISHED) {
            previousPhase = phase
            phase = MatchPhase.PAUSED
        }
    }

    fun resume() {
        if (phase == MatchPhase.PAUSED) {
            phase = previousPhase
        }
    }

    fun setPlayer1Target(x: Float?, y: Float?) {
        if (x != null && y != null) {
            hasStartedDragP1 = true
            val minX = p1.radius + 1.2f
            val maxX = worldWidth - p1.radius - 1.2f
            val minY = worldHeight * 0.5f + p1.radius
            val maxY = worldHeight - p1.radius - 1.5f
            p1Target = Vec2(x.coerceIn(minX, maxX), y.coerceIn(minY, maxY))
        } else {
            p1Target = null
        }
    }

    fun setPlayer2Target(x: Float?, y: Float?) {
        if (gameMode != GameMode.TWO_PLAYER) return
        if (x != null && y != null) {
            hasStartedDragP2 = true
            val minX = p2.radius + 1.2f
            val maxX = worldWidth - p2.radius - 1.2f
            val minY = p2.radius + 1.5f
            val maxY = worldHeight * 0.5f - p2.radius
            p2Target = Vec2(x.coerceIn(minX, maxX), y.coerceIn(minY, maxY))
        } else {
            p2Target = null
        }
    }

    private fun startCountdown() {
        phase = MatchPhase.COUNTDOWN
        countdownTimer = 2.4f
        lastCountdownInt = 4
    }

    private fun resetPositions(scorer: Int) {
        p1 = MalletState(worldWidth * 0.5f, worldHeight - 25f, radius = 8.4f)
        p2 = MalletState(worldWidth * 0.5f, 25f, radius = 8.4f)
        prevP1X = p1.x
        prevP1Y = p1.y
        prevP2X = p2.x
        prevP2Y = p2.y

        // Give serve advantage slightly to the player who was just scored on
        val puckY = when (scorer) {
            1 -> worldHeight * 0.42f
            2 -> worldHeight * 0.58f
            else -> worldHeight * 0.5f
        }
        puck = PuckState(
            x = worldWidth * 0.5f,
            y = puckY,
            vx = 0f,
            vy = 0f,
            radius = 5.4f,
            spin = 0f,
            angle = 0f,
            heatLevel = 0f,
            lastHitter = 0
        )
        trail.clear()
        aiStuckTimer = 0f
    }

    fun step(rawDt: Float): GameSnapshot {
        val dt = rawDt.coerceIn(0.001f, 0.033f)
        frameTimeSec += dt

        // Always animate ambient frost & goal net springs even during brief pause
        updateAmbientFrost(dt)
        updateNetSprings(dt)

        if (phase == MatchPhase.PAUSED) {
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

        // Cooldowns & callouts
        saveCooldown = (saveCooldown - dt).coerceAtLeast(0f)
        slapshotCalloutCooldown = (slapshotCalloutCooldown - dt).coerceAtLeast(0f)
        callout = callout?.let { c ->
            val nextAge = c.age + dt
            if (nextAge >= c.duration) null else c.copy(age = nextAge)
        }

        // Hitstop micro freeze-frame for crunch on super slapshots
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            updateParticles(dt * 0.35f)
            updateShockwaves(dt * 0.45f)
            return snapshot()
        }

        when (phase) {
            MatchPhase.COUNTDOWN -> {
                countdownTimer -= dt
                val currentInt = kotlin.math.ceil(countdownTimer / 0.72f).toInt()
                if (currentInt in 1..3 && currentInt < lastCountdownInt) {
                    lastCountdownInt = currentInt
                    onEvent(GameEvent.CountdownTick(isGo = false))
                    spawnShockwave(puck.x, puck.y, 26f, arenaTheme.p1Glow, 1.4f, 0.45f)
                }
                // Let players position mallets smoothly during countdown
                updatePlayerMallet(dt)
                if (gameMode == GameMode.TWO_PLAYER) {
                    updatePlayer2Mallet(dt)
                } else {
                    updateAiDuringCountdown(dt)
                }
                updateParticles(dt)
                updateShockwaves(dt)
                if (countdownTimer <= 0f) {
                    phase = MatchPhase.PLAYING
                    onEvent(GameEvent.CountdownTick(isGo = true))
                    spawnShockwave(puck.x, puck.y, 38f, IceWhite, 2.0f, 0.5f)
                    pushCallout("KETDIK!", null, arenaTheme.p1Glow, 0.75f)
                    // Subtle initial face-off impulse so action starts immediately if nobody touches
                    val faceOffVx = (rng.nextFloat() * 2f - 1f) * 18f
                    val faceOffVy = if (lastScorer == 1) -20f else 20f
                    puck = puck.copy(vx = faceOffVx, vy = faceOffVy)
                }
            }

            MatchPhase.PLAYING -> {
                val subSteps = 4
                val subDt = dt / subSteps
                for (i in 0 until subSteps) {
                    updatePlayerMallet(subDt)
                    if (gameMode == GameMode.TWO_PLAYER) {
                        updatePlayer2Mallet(subDt)
                    } else {
                        updateAiMallet(subDt)
                    }
                    stepPuckPhysics(subDt)
                }
                // Emit skate ice marks & frost spray once per visual frame
                emitSkateEffects(p1, prevP1X, prevP1Y, dt)
                emitSkateEffects(p2, prevP2X, prevP2Y, dt)
                prevP1X = p1.x
                prevP1Y = p1.y
                prevP2X = p2.x
                prevP2Y = p2.y

                // Anti-stuck safeguard in corners
                checkCornerStuck(dt)

                // Update trail & visuals
                updatePuckTrail(dt)
                updateParticles(dt)
                updateShockwaves(dt)
                updateSkateMarks(dt)
            }

            MatchPhase.GOAL_CELEBRATION -> {
                celebrationTimer -= dt
                goalSirenPhase += dt * 11f
                // Slow-motion puck roll inside the net
                val slowDt = dt * 0.28f
                stepNetPuckRoll(slowDt)
                updateParticles(dt)
                updateShockwaves(dt)
                updateSkateMarks(dt)
                if (celebrationTimer <= 0f) {
                    goalSirenPhase = 0f
                    if (p1Score >= targetScore || p2Score >= targetScore) {
                        winner = if (p1Score >= targetScore) 1 else 2
                        phase = MatchPhase.FINISHED
                        spawnVictoryFireworks()
                        onEvent(
                            GameEvent.MatchFinished(
                                winner = winner,
                                fastestKmh = maxSpeedKmh,
                                bestStreak = max(streakP1, streakP2)
                            )
                        )
                    } else {
                        resetPositions(scorer = lastScorer)
                        startCountdown()
                    }
                }
            }

            MatchPhase.FINISHED -> {
                goalSirenPhase += dt * 3.5f
                if (rng.nextFloat() < dt * 3.2f) {
                    spawnConfettiBurst(
                        x = rng.nextFloat() * worldWidth,
                        y = worldHeight * (0.18f + rng.nextFloat() * 0.35f),
                        count = 16
                    )
                }
                updateParticles(dt)
                updateShockwaves(dt)
            }

            MatchPhase.PAUSED -> Unit
        }

        return snapshot()
    }

    private fun updatePlayerMallet(dt: Float) {
        val target = p1Target
        val oldX = p1.x
        val oldY = p1.y
        var nx = oldX
        var ny = oldY

        if (target != null) {
            val followRate = (dt * 34f).coerceIn(0f, 1f)
            nx = oldX + (target.x - oldX) * followRate
            ny = oldY + (target.y - oldY) * followRate
        } else {
            // Smooth ice glide deceleration when finger lifts
            nx = oldX + p1.vx * dt
            ny = oldY + p1.vy * dt
        }

        val clamped = clampToHalf(nx, ny, p1.radius, isBottomHalf = true)
        var vx = (clamped.x - oldX) / dt
        var vy = (clamped.y - oldY) / dt

        if (target == null) {
            vx *= (1f - dt * 9f).coerceAtLeast(0f)
            vy *= (1f - dt * 9f).coerceAtLeast(0f)
        }

        val maxVel = 245f
        val speed = hypot(vx, vy)
        if (speed > maxVel) {
            vx = vx * maxVel / speed
            vy = vy * maxVel / speed
        }

        val pulse = (p1.hitPulse - dt * 4.5f).coerceAtLeast(0f)
        val aura = (speed / maxVel).coerceIn(0f, 1f)
        p1 = p1.copy(x = clamped.x, y = clamped.y, vx = vx, vy = vy, hitPulse = pulse, heatAura = aura)
    }

    private fun updatePlayer2Mallet(dt: Float) {
        val target = p2Target
        val oldX = p2.x
        val oldY = p2.y
        var nx = oldX
        var ny = oldY

        if (target != null) {
            val followRate = (dt * 34f).coerceIn(0f, 1f)
            nx = oldX + (target.x - oldX) * followRate
            ny = oldY + (target.y - oldY) * followRate
        } else {
            nx = oldX + p2.vx * dt
            ny = oldY + p2.vy * dt
        }

        val clamped = clampToHalf(nx, ny, p2.radius, isBottomHalf = false)
        var vx = (clamped.x - oldX) / dt
        var vy = (clamped.y - oldY) / dt
        if (target == null) {
            vx *= (1f - dt * 9f).coerceAtLeast(0f)
            vy *= (1f - dt * 9f).coerceAtLeast(0f)
        }

        val maxVel = 245f
        val speed = hypot(vx, vy)
        if (speed > maxVel) {
            vx = vx * maxVel / speed
            vy = vy * maxVel / speed
        }

        val pulse = (p2.hitPulse - dt * 4.5f).coerceAtLeast(0f)
        val aura = (speed / maxVel).coerceAtLeast(0f).coerceAtMost(1f)
        p2 = p2.copy(x = clamped.x, y = clamped.y, vx = vx, vy = vy, hitPulse = pulse, heatAura = aura)
    }

    private fun updateAiDuringCountdown(dt: Float) {
        val targetX = worldWidth * 0.5f + sin(frameTimeSec * 2.2f) * 8f
        val targetY = 23f + cos(frameTimeSec * 1.6f) * 2.2f
        val nx = p2.x + (targetX - p2.x) * (dt * 5f).coerceAtMost(1f)
        val ny = p2.y + (targetY - p2.y) * (dt * 5f).coerceAtMost(1f)
        p2 = p2.copy(x = nx, y = ny, vx = 0f, vy = 0f, hitPulse = (p2.hitPulse - dt * 4f).coerceAtLeast(0f))
    }

    private fun updateAiMallet(dt: Float) {
        aiThinkTimer -= dt
        val goalCenterX = worldWidth * 0.5f
        val halfY = worldHeight * 0.5f
        val topHomeY = 18.5f

        if (aiThinkTimer <= 0f) {
            aiThinkTimer = difficulty.reactionDelay
            // Predict puck X with wall bounce when moving toward AI
            if (puck.vy < -8f && puck.y > p2.y) {
                val timeToReach = (puck.y - (p2.y + 2f)) / abs(puck.vy).coerceAtLeast(1f)
                aiPredictedX = reflectWallX(puck.x + puck.vx * timeToReach.coerceAtMost(1.6f))
            } else {
                aiPredictedX = puck.x
            }
            // Slight angled shot bias so AI isn't robotic
            val maxJitter = when (difficulty) {
                Difficulty.EASY -> 11f
                Difficulty.MEDIUM -> 5.5f
                Difficulty.HARD -> 2.2f
            }
            aiAimBias = (rng.nextFloat() * 2f - 1f) * maxJitter
        }

        val puckInAiHalf = puck.y < halfY - 1f
        val puckBehindAi = puck.y < p2.y - 1.5f
        val puckSpeed = hypot(puck.vx, puck.vy)

        var targetX = goalCenterX
        var targetY = topHomeY
        var speedMult = difficulty.maxSpeedFactor

        when {
            puckBehindAi -> {
                // Step to the side and curve back behind puck to avoid own goals!
                val offsetSide = if (puck.x < goalCenterX) p2.radius + 7f else -(p2.radius + 7f)
                targetX = (puck.x + offsetSide).coerceIn(p2.radius + 3f, worldWidth - p2.radius - 3f)
                targetY = (puck.y - 10f).coerceAtLeast(p2.radius + 2.5f)
                speedMult *= 0.92f
            }
            puckInAiHalf -> {
                // Attack or clear aggressively depending on difficulty
                val canStrike = puck.y > p2.radius + 5f && (puckSpeed < 120f || puck.vy >= -25f)
                if (canStrike && rng.nextFloat() < 0.98f) {
                    // Aim shot toward corners of bottom goal
                    val shotTargetX = if (p1.x > goalCenterX) goalCenterX - 16f else goalCenterX + 16f
                    val dx = shotTargetX - puck.x
                    val dy = worldHeight - puck.y
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    targetX = puck.x - (dx / len) * (puck.radius + p2.radius * 0.45f) + aiAimBias * 0.25f
                    targetY = puck.y - (dy / len) * (puck.radius + p2.radius * 0.45f) + 6f * difficulty.attackBias
                    speedMult *= (1.05f + 0.15f * difficulty.attackBias)
                } else {
                    targetX = puck.x + aiAimBias * 0.35f
                    targetY = (puck.y - 7f).coerceAtLeast(topHomeY * 0.72f)
                }
            }
            else -> {
                // Defend goal crease intelligently while shadowing predicted trajectory
                val guardRange = when (difficulty) {
                    Difficulty.EASY -> 14f
                    Difficulty.MEDIUM -> 20f
                    Difficulty.HARD -> 24f
                }
                val lerpFactor = if (puck.vy < 0f) 0.72f else 0.45f
                val idealX = goalCenterX + (aiPredictedX - goalCenterX) * lerpFactor + aiAimBias * 0.45f
                targetX = idealX.coerceIn(goalCenterX - guardRange, goalCenterX + guardRange)
                targetY = if (puck.vy < -45f) {
                    topHomeY + 12f * difficulty.attackBias
                } else {
                    topHomeY + 3f
                }
            }
        }

        val maxAiSpeed = 148f * speedMult
        val dx = targetX - p2.x
        val dy = targetY - p2.y
        val dist = hypot(dx, dy)
        val desiredVx: Float
        val desiredVy: Float
        if (dist > 0.3f) {
            val speed = min(maxAiSpeed, dist * 12f)
            desiredVx = (dx / dist) * speed
            desiredVy = (dy / dist) * speed
        } else {
            desiredVx = 0f
            desiredVy = 0f
        }

        val steer = (dt * 16f).coerceIn(0f, 1f)
        val vx = p2.vx + (desiredVx - p2.vx) * steer
        val vy = p2.vy + (desiredVy - p2.vy) * steer
        val clamped = clampToHalf(p2.x + vx * dt, p2.y + vy * dt, p2.radius, isBottomHalf = false)

        val actualVx = (clamped.x - p2.x) / dt
        val actualVy = (clamped.y - p2.y) / dt
        val pulse = (p2.hitPulse - dt * 4.5f).coerceAtLeast(0f)
        val aura = (hypot(actualVx, actualVy) / 145f).coerceIn(0f, 1f)

        p2 = p2.copy(
            x = clamped.x,
            y = clamped.y,
            vx = actualVx,
            vy = actualVy,
            hitPulse = pulse,
            heatAura = aura
        )
    }

    private fun reflectWallX(rawX: Float): Float {
        val margin = puck.radius + 1f
        val span = (worldWidth - margin * 2f).coerceAtLeast(1f)
        var rel = rawX - margin
        while (rel < 0f || rel > span) {
            rel = if (rel < 0f) -rel else 2f * span - rel
        }
        return rel + margin
    }

    private fun clampToHalf(x: Float, y: Float, radius: Float, isBottomHalf: Boolean): Vec2 {
        val margin = 1.2f
        val minX = radius + margin
        val maxX = worldWidth - radius - margin
        val minY = if (isBottomHalf) worldHeight * 0.5f + radius else radius + margin
        val maxY = if (isBottomHalf) worldHeight - radius - margin else worldHeight * 0.5f - radius

        var cx = x.coerceIn(minX, maxX)
        var cy = y.coerceIn(minY, maxY)

        // Respect rounded stadium corners
        val cr = cornerRadius
        val cornerCenterX = when {
            cx < cr -> cr
            cx > worldWidth - cr -> worldWidth - cr
            else -> null
        }
        val cornerCenterY = when {
            cy < cr -> cr
            cy > worldHeight - cr -> worldHeight - cr
            else -> null
        }
        if (cornerCenterX != null && cornerCenterY != null) {
            val dx = cx - cornerCenterX
            val dy = cy - cornerCenterY
            val dist = hypot(dx, dy)
            val maxDist = (cr - radius - margin).coerceAtLeast(0.5f)
            if (dist > maxDist && dist > 0.001f) {
                cx = cornerCenterX + dx * (maxDist / dist)
                cy = cornerCenterY + dy * (maxDist / dist)
            }
        }
        return Vec2(cx, cy)
    }

    private fun stepPuckPhysics(dt: Float) {
        var px = puck.x
        var py = puck.y
        var vx = puck.vx
        var vy = puck.vy
        var spin = puck.spin
        var angle = puck.angle + spin * dt
        var heat = (puck.heatLevel - dt * 0.72f).coerceAtLeast(0f)
        var lastHitter = puck.lastHitter

        // Low-friction crisp ice glide drag
        val speed = hypot(vx, vy)
        val dragPerSec = if (speed > 135f) 0.42f else 0.24f
        val damp = (1f - dragPerSec * dt).coerceAtLeast(0f)
        vx *= damp
        vy *= damp
        spin *= (1f - 1.4f * dt).coerceAtLeast(0f)

        // Subtle aerodynamic curve from puck spin
        if (abs(spin) > 0.5f && speed > 25f) {
            val nx = -vy / speed
            val ny = vx / speed
            vx += nx * spin * 0.08f * dt
            vy += ny * spin * 0.08f * dt
        }

        // Clamp max puck velocity safely
        val maxPuckSpeed = 232f
        val spAfter = hypot(vx, vy)
        if (spAfter > maxPuckSpeed) {
            vx = vx * maxPuckSpeed / spAfter
            vy = vy * maxPuckSpeed / spAfter
        }

        px += vx * dt
        py += vy * dt

        // Resolve mallet collisions (Player 1 & Player 2)
        val res1 = resolveMalletCollision(px, py, vx, vy, spin, heat, lastHitter, p1, playerNum = 1)
        px = res1.px; py = res1.py; vx = res1.vx; vy = res1.vy; spin = res1.spin; heat = res1.heat; lastHitter = res1.lastHitter
        if (res1.collided) {
            p1 = p1.copy(hitPulse = 1f)
        }

        val res2 = resolveMalletCollision(px, py, vx, vy, spin, heat, lastHitter, p2, playerNum = 2)
        px = res2.px; py = res2.py; vx = res2.vx; vy = res2.vy; spin = res2.spin; heat = res2.heat; lastHitter = res2.lastHitter
        if (res2.collided) {
            p2 = p2.copy(hitPulse = 1f)
        }

        // Goal openings & stadium posts
        val goalLeft = (worldWidth - goalWidth) * 0.5f
        val goalRight = goalLeft + goalWidth
        val inGoalX = px > goalLeft + puck.radius * 0.28f && px < goalRight - puck.radius * 0.28f

        // Check goal post bumpers (crisp metallic ping ricochet!)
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
                    val hitForce = abs(vn)
                    if (hitForce > 18f) {
                        shakeIntensity = max(shakeIntensity, (hitForce / 95f).coerceAtMost(2.2f))
                        spawnSparks(post.x + nx * postRadius, post.y + ny * postRadius, 9, TrophyGold, hitForce * 0.55f)
                        spawnShockwave(post.x, post.y, 12f, TrophyGold, 1.3f, 0.26f)
                        onEvent(GameEvent.WallBounce((hitForce / 120f).coerceIn(0.3f, 1f)))
                    }
                }
            }
        }

        // Rounded corner collisions
        val cr = cornerRadius
        val cornerCenterX = when {
            px < cr -> cr
            px > worldWidth - cr -> worldWidth - cr
            else -> null
        }
        val cornerCenterY = when {
            py < cr -> cr
            py > worldHeight - cr -> worldHeight - cr
            else -> null
        }
        if (cornerCenterX != null && cornerCenterY != null) {
            val dx = px - cornerCenterX
            val dy = py - cornerCenterY
            val dist = hypot(dx, dy)
            val maxDist = cr - puck.radius
            if (dist > maxDist && dist > 0.0001f) {
                val nx = dx / dist
                val ny = dy / dist
                px = cornerCenterX + nx * maxDist
                py = cornerCenterY + ny * maxDist
                val vn = vx * nx + vy * ny
                if (vn > 0f) {
                    val rest = 0.90f
                    vx -= (1f + rest) * vn * nx
                    vy -= (1f + rest) * vn * ny
                    if (abs(vn) > 22f) {
                        spawnWallImpact(px + nx * puck.radius, py + ny * puck.radius, abs(vn))
                    }
                }
            }
        } else {
            // Left / Right side boards
            if (px - puck.radius < 0f) {
                px = puck.radius
                if (vx < 0f) {
                    val impact = abs(vx)
                    vx = -vx * 0.88f
                    if (impact > 20f) spawnWallImpact(0.4f, py, impact)
                }
            } else if (px + puck.radius > worldWidth) {
                px = worldWidth - puck.radius
                if (vx > 0f) {
                    val impact = abs(vx)
                    vx = -vx * 0.88f
                    if (impact > 20f) spawnWallImpact(worldWidth - 0.4f, py, impact)
                }
            }

            // Top / Bottom boards (except inside goal mouth!)
            if (!inGoalX) {
                if (py - puck.radius < 0f) {
                    py = puck.radius
                    if (vy < 0f) {
                        val impact = abs(vy)
                        vy = -vy * 0.88f
                        if (impact > 20f) spawnWallImpact(px, 0.4f, impact)
                    }
                } else if (py + puck.radius > worldHeight) {
                    py = worldHeight - puck.radius
                    if (vy > 0f) {
                        val impact = abs(vy)
                        vy = -vy * 0.88f
                        if (impact > 20f) spawnWallImpact(px, worldHeight - 0.4f, impact)
                    }
                }
            }
        }

        // Track top speed
        val curSpeed = hypot(vx, vy)
        val curKmh = speedToKmh(curSpeed)
        if (curKmh > maxSpeedKmh) {
            maxSpeedKmh = curKmh
        }

        puck = puck.copy(
            x = px,
            y = py,
            vx = vx,
            vy = vy,
            spin = spin,
            angle = angle,
            heatLevel = heat,
            lastHitter = lastHitter
        )

        // Check goal scored!
        if (inGoalX && py < -puck.radius * 0.25f) {
            triggerGoal(scorer = 1, shotSpeedKmh = curKmh)
        } else if (inGoalX && py > worldHeight + puck.radius * 0.25f) {
            triggerGoal(scorer = 2, shotSpeedKmh = curKmh)
        }
    }

    private fun stepNetPuckRoll(dt: Float) {
        var px = puck.x + puck.vx * dt
        var py = puck.y + puck.vy * dt
        var vx = puck.vx * (1f - 3.8f * dt).coerceAtLeast(0f)
        var vy = puck.vy * (1f - 3.8f * dt).coerceAtLeast(0f)
        val goalLeft = (worldWidth - goalWidth) * 0.5f + puck.radius
        val goalRight = (worldWidth + goalWidth) * 0.5f - puck.radius
        px = px.coerceIn(goalLeft, goalRight)
        if (lastScorer == 1) {
            val netBack = -goalDepth + puck.radius * 0.7f
            if (py < netBack) {
                py = netBack
                vy = abs(vy) * 0.25f
            }
        } else if (lastScorer == 2) {
            val netBack = worldHeight + goalDepth - puck.radius * 0.7f
            if (py > netBack) {
                py = netBack
                vy = -abs(vy) * 0.25f
            }
        }
        puck = puck.copy(x = px, y = py, vx = vx, vy = vy, heatLevel = (puck.heatLevel - dt * 0.9f).coerceAtLeast(0f))
    }

    private data class CollisionOutcome(
        val px: Float,
        val py: Float,
        val vx: Float,
        val vy: Float,
        val spin: Float,
        val heat: Float,
        val lastHitter: Int,
        val collided: Boolean
    )

    private fun resolveMalletCollision(
        pxIn: Float,
        pyIn: Float,
        vxIn: Float,
        vyIn: Float,
        spinIn: Float,
        heatIn: Float,
        lastHitterIn: Int,
        mallet: MalletState,
        playerNum: Int
    ): CollisionOutcome {
        var px = pxIn
        var py = pyIn
        var vx = vxIn
        var vy = vyIn
        var spin = spinIn
        var heat = heatIn
        var lastHitter = lastHitterIn

        val dx = px - mallet.x
        val dy = py - mallet.y
        val minDist = puck.radius + mallet.radius
        val d2 = dx * dx + dy * dy
        if (d2 >= minDist * minDist || d2 < 0.00001f) {
            return CollisionOutcome(px, py, vx, vy, spin, heat, lastHitter, false)
        }

        val d = sqrt(d2)
        val nx = dx / d
        val ny = dy / d

        // Separate cleanly so puck never tunnels inside mallet
        px = mallet.x + nx * (minDist + 0.12f)
        py = mallet.y + ny * (minDist + 0.12f)

        val oldVy = vy
        val relVx = vx - mallet.vx
        val relVy = vy - mallet.vy
        val velAlongNormal = relVx * nx + relVy * ny

        if (velAlongNormal > 0f) {
            return CollisionOutcome(px, py, vx, vy, spin, heat, lastHitter, false)
        }

        // Elastic crisp mallet strike + strong mallet velocity transfer
        val restitution = 0.88f
        val impulse = -(1f + restitution) * velAlongNormal
        vx += impulse * nx + mallet.vx * 0.34f
        vy += impulse * ny + mallet.vy * 0.34f

        // Tangential spin (English curve)
        val tx = -ny
        val ty = nx
        val tangentVel = relVx * tx + relVy * ty
        spin = (spin * 0.4f - tangentVel * 0.18f).coerceIn(-22f, 22f)

        val impactStrength = abs(velAlongNormal)
        val newSpeed = hypot(vx, vy)
        val isSuperShot = impactStrength > 118f || (newSpeed > 152f && hypot(mallet.vx, mallet.vy) > 85f)

        // Check if Player 1 made a clutch save!
        if (playerNum == 1 && oldVy > 65f && py > worldHeight * 0.68f && vy < -22f && saveCooldown <= 0f) {
            p1Saves++
            saveCooldown = 0.9f
            spawnShockwave(mallet.x, mallet.y, 26f, VictoryEmerald, 2.0f, 0.42f)
            spawnSparks(px - nx * puck.radius, py - ny * puck.radius, 14, VictoryEmerald, 65f)
            pushCallout("AJOYIB SEYV!", null, VictoryEmerald, 0.85f)
            onEvent(GameEvent.SaveMade(player = 1))
        }

        val contactX = px - nx * puck.radius
        val contactY = py - ny * puck.radius
        val glowColor = if (playerNum == 1) arenaTheme.p1Glow else arenaTheme.p2Glow

        if (isSuperShot) {
            heat = 1f
            hitstopTimer = 0.028f // visceral arcade impact freeze-frame
            shakeIntensity = max(shakeIntensity, 3.2f)
            if (playerNum == 1) p1Slapshots++
            spawnShockwave(contactX, contactY, 34f, BlazeOrange, 2.5f, 0.45f)
            spawnShockwave(contactX, contactY, 20f, IceWhite, 1.5f, 0.28f)
            spawnSparks(contactX, contactY, 22, BlazeOrange, 115f)
            spawnSparks(contactX, contactY, 10, TrophyGold, 80f)
            val kmh = speedToKmh(newSpeed)
            if (slapshotCalloutCooldown <= 0f && kmh >= 125) {
                slapshotCalloutCooldown = 1.4f
                pushCallout("OLOVLI ZARBA!", "$kmh km/s", BlazeOrange, 0.85f)
            }
            onEvent(GameEvent.MalletHit(intensity = 1f, isSuperShot = true))
        } else if (impactStrength > 10f) {
            val intensity = (impactStrength / 115f).coerceIn(0.15f, 0.95f)
            if (impactStrength > 65f) {
                heat = max(heat, 0.42f)
                shakeIntensity = max(shakeIntensity, intensity * 1.4f)
            }
            spawnShockwave(contactX, contactY, 13f + intensity * 12f, glowColor, 1.5f, 0.3f)
            spawnSparks(contactX, contactY, (5 + intensity * 9).toInt(), glowColor, 42f + intensity * 55f)
            onEvent(GameEvent.MalletHit(intensity = intensity, isSuperShot = false))
        }

        lastHitter = playerNum
        return CollisionOutcome(px, py, vx, vy, spin, heat, lastHitter, true)
    }

    private fun triggerGoal(scorer: Int, shotSpeedKmh: Int) {
        if (phase != MatchPhase.PLAYING) return
        phase = MatchPhase.GOAL_CELEBRATION
        celebrationTimer = 1.45f
        lastScorer = scorer
        goalSirenPhase = 0.01f
        shakeIntensity = 5.4f
        hitstopTimer = 0.045f

        if (scorer == 1) {
            p1Score++
            streakP1++
            streakP2 = 0
            net = net.copy(
                topBulgeVel = 28f,
                topHitX = (puck.x - worldWidth * 0.5f).coerceIn(-goalWidth * 0.4f, goalWidth * 0.4f),
                topLightFlash = 1f
            )
        } else {
            p2Score++
            streakP2++
            streakP1 = 0
            net = net.copy(
                bottomBulgeVel = 28f,
                bottomHitX = (puck.x - worldWidth * 0.5f).coerceIn(-goalWidth * 0.4f, goalWidth * 0.4f),
                bottomLightFlash = 1f
            )
        }

        val goalY = if (scorer == 1) 1.5f else worldHeight - 1.5f
        val accent = if (scorer == 1) arenaTheme.p1Glow else arenaTheme.p2Glow
        spawnShockwave(puck.x, goalY, 64f, accent, 3.2f, 0.65f)
        spawnShockwave(puck.x, goalY, 44f, IceWhite, 2.2f, 0.48f)
        spawnSparks(puck.x, goalY, 34, accent, 125f)
        spawnSparks(puck.x, goalY, 22, TrophyGold, 105f)
        spawnConfettiBurst(puck.x, if (scorer == 1) 12f else worldHeight - 12f, 38)

        val currentStreak = if (scorer == 1) streakP1 else streakP2
        val sub = when {
            currentStreak == 3 -> "XET-TRIK! • $shotSpeedKmh km/s"
            currentStreak >= 2 -> "SERIYA ×$currentStreak • $shotSpeedKmh km/s"
            shotSpeedKmh >= 100 -> "$shotSpeedKmh km/s"
            else -> null
        }
        pushCallout("GOL!", sub, if (scorer == 1) TrophyGold else BlazeRed, 1.38f)

        onEvent(GameEvent.GoalScored(scorer = scorer, speedKmh = shotSpeedKmh, streak = currentStreak))
    }

    private fun checkCornerStuck(dt: Float) {
        val distMoved = hypot(puck.x - lastPuckPosForStuck.x, puck.y - lastPuckPosForStuck.y)
        val inTopCorner = puck.y < 14f && (puck.x < 14f || puck.x > worldWidth - 14f)
        val inBottomCorner = puck.y > worldHeight - 14f && (puck.x < 14f || puck.x > worldWidth - 14f)
        if ((inTopCorner || inBottomCorner) && distMoved < 1.8f && hypot(puck.vx, puck.vy) < 12f) {
            aiStuckTimer += dt
            if (aiStuckTimer > 1.25f) {
                aiStuckTimer = 0f
                val pushX = if (puck.x < worldWidth * 0.5f) 42f else -42f
                val pushY = if (puck.y < worldHeight * 0.5f) 46f else -46f
                puck = puck.copy(vx = pushX, vy = pushY)
                spawnShockwave(puck.x, puck.y, 16f, IceWhite, 1.2f, 0.35f)
            }
        } else {
            aiStuckTimer = 0f
            lastPuckPosForStuck = Vec2(puck.x, puck.y)
        }
    }

    private fun spawnWallImpact(x: Float, y: Float, impactSpeed: Float) {
        val intensity = (impactSpeed / 135f).coerceIn(0.18f, 1f)
        shakeIntensity = max(shakeIntensity, intensity * 1.15f)
        spawnSparks(x, y, (4 + intensity * 7).toInt(), arenaTheme.boardTrim, 35f + intensity * 45f)
        spawnShockwave(x, y, 8f + intensity * 9f, IceWhite, 1.1f, 0.24f)
        onEvent(GameEvent.WallBounce(intensity))
    }

    private fun updateNetSprings(dt: Float) {
        // Spring-damper deformation on goal nets when hit
        val k = 155f
        val damp = 7.8f

        val topAcc = -k * net.topBulge - damp * net.topBulgeVel
        var topVel = net.topBulgeVel + topAcc * dt
        var topB = net.topBulge + topVel * dt
        if (abs(topB) < 0.02f && abs(topVel) < 0.05f) { topB = 0f; topVel = 0f }

        val botAcc = -k * net.bottomBulge - damp * net.bottomBulgeVel
        var botVel = net.bottomBulgeVel + botAcc * dt
        var botB = net.bottomBulge + botVel * dt
        if (abs(botB) < 0.02f && abs(botVel) < 0.05f) { botB = 0f; botVel = 0f }

        net = net.copy(
            topBulge = topB.coerceIn(-4f, 6.5f),
            topBulgeVel = topVel,
            bottomBulge = botB.coerceIn(-4f, 6.5f),
            bottomBulgeVel = botVel,
            topLightFlash = (net.topLightFlash - dt * 0.7f).coerceAtLeast(0f),
            bottomLightFlash = (net.bottomLightFlash - dt * 0.7f).coerceAtLeast(0f)
        )
    }

    private fun emitSkateEffects(mallet: MalletState, oldX: Float, oldY: Float, dt: Float) {
        val dist = hypot(mallet.x - oldX, mallet.y - oldY)
        if (dist > 1.3f) {
            skateMarks.add(
                SkateMark(
                    x1 = oldX,
                    y1 = oldY,
                    x2 = mallet.x,
                    y2 = mallet.y,
                    alpha = 0.55f
                )
            )
            if (skateMarks.size > 90) {
                skateMarks.removeAt(0)
            }
            // Spray fine white ice shavings perpendicular to travel direction
            val speed = dist / dt
            if (speed > 42f && particles.size < 200) {
                val count = if (speed > 110f) 2 else 1
                repeat(count) {
                    particles.add(
                        Particle(
                            x = mallet.x + (rng.nextFloat() * 2f - 1f) * mallet.radius * 0.6f,
                            y = mallet.y + (rng.nextFloat() * 2f - 1f) * mallet.radius * 0.6f,
                            vx = -mallet.vx * 0.18f + (rng.nextFloat() * 2f - 1f) * 18f,
                            vy = -mallet.vy * 0.18f + (rng.nextFloat() * 2f - 1f) * 18f,
                            life = 0.34f + rng.nextFloat() * 0.16f,
                            maxLife = 0.5f,
                            size = 0.8f + rng.nextFloat() * 1.1f,
                            color = IceWhite.copy(alpha = 0.8f),
                            isGlow = false
                        )
                    )
                }
            }
        }
    }

    private fun updatePuckTrail(dt: Float) {
        val speed = hypot(puck.vx, puck.vy)
        if (speed > 20f) {
            trail.add(
                TrailPoint(
                    x = puck.x,
                    y = puck.y,
                    alpha = ((speed / 130f) * 0.78f).coerceIn(0.22f, 0.92f),
                    isHot = puck.heatLevel > 0.35f,
                    radius = puck.radius * (0.72f + puck.heatLevel * 0.22f)
                )
            )
            // Flame/plasma embers trailing behind a super slapshot!
            if (puck.heatLevel > 0.35f && particles.size < 220 && rng.nextFloat() < 0.75f) {
                val color = if (rng.nextBoolean()) BlazeOrange else TrophyGold
                particles.add(
                    Particle(
                        x = puck.x + (rng.nextFloat() * 2f - 1f) * 3.2f,
                        y = puck.y + (rng.nextFloat() * 2f - 1f) * 3.2f,
                        vx = -puck.vx * 0.12f + (rng.nextFloat() * 2f - 1f) * 20f,
                        vy = -puck.vy * 0.12f + (rng.nextFloat() * 2f - 1f) * 20f,
                        life = 0.26f + rng.nextFloat() * 0.18f,
                        maxLife = 0.44f,
                        size = 1.2f + rng.nextFloat() * 1.6f,
                        color = color,
                        isGlow = true
                    )
                )
            }
        }
        for (i in trail.lastIndex downTo 0) {
            val t = trail[i]
            val nextAlpha = t.alpha - dt * 3.4f
            if (nextAlpha <= 0.03f) {
                trail.removeAt(i)
            } else {
                trail[i] = t.copy(alpha = nextAlpha, radius = t.radius * (1f - dt * 1.4f).coerceAtLeast(0.4f))
            }
        }
        while (trail.size > 26) {
            trail.removeAt(0)
        }
    }

    private fun spawnSparks(x: Float, y: Float, count: Int, color: Color, baseSpeed: Float) {
        for (i in 0 until count) {
            if (particles.size >= 240) break
            val ang = rng.nextFloat() * (2f * PI.toFloat())
            val sp = baseSpeed * (0.35f + rng.nextFloat() * 0.9f)
            val life = 0.24f + rng.nextFloat() * 0.34f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(ang) * sp,
                    vy = sin(ang) * sp,
                    life = life,
                    maxLife = life,
                    size = 0.9f + rng.nextFloat() * 1.6f,
                    color = if (i % 4 == 0) IceWhite else color,
                    isGlow = true
                )
            )
        }
    }

    private fun spawnConfettiBurst(x: Float, y: Float, count: Int) {
        val palette = listOf(IceCyan, TrophyGold, BlazeOrange, VictoryEmerald, IceWhite, BlazeRed)
        for (i in 0 until count) {
            if (particles.size >= 260) break
            val ang = rng.nextFloat() * (2f * PI.toFloat())
            val sp = 28f + rng.nextFloat() * 88f
            val life = 0.9f + rng.nextFloat() * 0.95f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(ang) * sp,
                    vy = sin(ang) * sp - 12f,
                    life = life,
                    maxLife = life,
                    size = 1.6f + rng.nextFloat() * 2.1f,
                    color = palette[i % palette.size],
                    isGlow = false,
                    isConfetti = true,
                    rotation = rng.nextFloat() * 360f,
                    vRot = (rng.nextFloat() * 2f - 1f) * 320f
                )
            )
        }
    }

    private fun spawnVictoryFireworks() {
        spawnConfettiBurst(worldWidth * 0.3f, worldHeight * 0.32f, 36)
        spawnConfettiBurst(worldWidth * 0.7f, worldHeight * 0.32f, 36)
        spawnConfettiBurst(worldWidth * 0.5f, worldHeight * 0.50f, 44)
        spawnShockwave(worldWidth * 0.5f, worldHeight * 0.5f, 70f, TrophyGold, 3.0f, 0.9f)
    }

    private fun spawnShockwave(
        x: Float,
        y: Float,
        maxRadius: Float,
        color: Color,
        strokeWidth: Float,
        duration: Float
    ) {
        if (shockwaves.size > 20) shockwaves.removeAt(0)
        shockwaves.add(
            Shockwave(
                x = x,
                y = y,
                radius = 2f,
                maxRadius = maxRadius,
                life = duration,
                maxLife = duration,
                color = color,
                strokeWidth = strokeWidth
            )
        )
    }

    private fun updateParticles(dt: Float) {
        for (i in particles.lastIndex downTo 0) {
            val p = particles[i]
            val nextLife = p.life - dt
            if (nextLife <= 0f) {
                particles.removeAt(i)
            } else {
                val drag = if (p.isConfetti) 1.5f else 3.2f
                val grav = if (p.isConfetti) 28f else 0f
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vx = p.vx * (1f - drag * dt).coerceAtLeast(0f),
                    vy = p.vy * (1f - drag * dt).coerceAtLeast(0f) + grav * dt,
                    life = nextLife,
                    rotation = p.rotation + p.vRot * dt
                )
            }
        }
    }

    private fun updateShockwaves(dt: Float) {
        for (i in shockwaves.lastIndex downTo 0) {
            val s = shockwaves[i]
            val nextLife = s.life - dt
            if (nextLife <= 0f) {
                shockwaves.removeAt(i)
            } else {
                val prog = 1f - (nextLife / s.maxLife)
                val eased = 1f - (1f - prog) * (1f - prog)
                shockwaves[i] = s.copy(
                    life = nextLife,
                    radius = 2f + (s.maxRadius - 2f) * eased
                )
            }
        }
    }

    private fun updateSkateMarks(dt: Float) {
        for (i in skateMarks.lastIndex downTo 0) {
            val m = skateMarks[i]
            val na = m.alpha - dt * 0.14f
            if (na <= 0.02f) {
                skateMarks.removeAt(i)
            } else {
                skateMarks[i] = m.copy(alpha = na)
            }
        }
    }

    private fun initAmbientFrost() {
        ambientFrost.clear()
        repeat(24) {
            ambientFrost.add(
                Particle(
                    x = rng.nextFloat() * 100f,
                    y = rng.nextFloat() * 172f,
                    vx = -2f + rng.nextFloat() * 4f,
                    vy = 3f + rng.nextFloat() * 6f,
                    life = 1f,
                    maxLife = 1f,
                    size = 0.45f + rng.nextFloat() * 0.9f,
                    color = IceWhite.copy(alpha = 0.18f + rng.nextFloat() * 0.34f)
                )
            )
        }
    }

    private fun updateAmbientFrost(dt: Float) {
        for (i in ambientFrost.indices) {
            val f = ambientFrost[i]
            var nx = f.x + f.vx * dt
            var ny = f.y + f.vy * dt
            if (nx < -2f) nx = worldWidth + 2f
            if (nx > worldWidth + 2f) nx = -2f
            if (ny > worldHeight + 2f) {
                ny = -2f
                nx = rng.nextFloat() * worldWidth
            }
            ambientFrost[i] = f.copy(x = nx, y = ny)
        }
    }

    private fun pushCallout(text: String, subText: String?, color: Color, duration: Float) {
        callout = FloatingCallout(
            id = ++calloutSeq,
            text = text,
            subText = subText,
            color = color,
            age = 0f,
            duration = duration
        )
    }

    private fun speedToKmh(speed: Float): Int = (speed * 0.88f).toInt().coerceIn(0, 215)

    fun snapshot(): GameSnapshot = GameSnapshot(
        worldWidth = worldWidth,
        worldHeight = worldHeight,
        cornerRadius = cornerRadius,
        goalWidth = goalWidth,
        goalDepth = goalDepth,
        p1 = p1,
        p2 = p2,
        puck = puck,
        net = net,
        p1Score = p1Score,
        p2Score = p2Score,
        phase = phase,
        countdownTimer = countdownTimer,
        lastScorer = lastScorer,
        winner = winner,
        streakP1 = streakP1,
        streakP2 = streakP2,
        maxSpeedKmh = maxSpeedKmh,
        currentSpeedKmh = speedToKmh(hypot(puck.vx, puck.vy)),
        p1Saves = p1Saves,
        p1Slapshots = p1Slapshots,
        shakeX = shakeX,
        shakeY = shakeY,
        goalSirenPhase = goalSirenPhase,
        trail = trail.toList(),
        particles = particles.toList(),
        shockwaves = shockwaves.toList(),
        skateMarks = skateMarks.toList(),
        callout = callout,
        frameTimeSec = frameTimeSec,
        ambientFrost = ambientFrost.toList(),
        hasStartedDragP1 = hasStartedDragP1,
        hasStartedDragP2 = hasStartedDragP2
    )

    // Utility helper for atan2 direction if needed by renderers
    fun puckHeadingRad(): Float = atan2(puck.vy, puck.vx)
}
