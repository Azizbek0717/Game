package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.ArenaTheme
import com.example.game.HockeyPlayer
import com.example.game.PuckState
import com.example.game.TeamMatchSnapshot
import com.example.game.Vec2
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeRed
import com.example.ui.theme.IceWhite
import com.example.ui.theme.TrophyGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

const val TEAM_RINK_ZOOM_WIDTH = 132f

private data class CameraTransform(
    val scale: Float,
    val camLeft: Float,
    val camTop: Float
)

private fun computeCameraTransform(
    viewW: Float,
    viewH: Float,
    snapshot: TeamMatchSnapshot
): CameraTransform {
    val padX = if (snapshot.gameMode.fitFullRink) 9f else 10f
    val padY = if (snapshot.gameMode.fitFullRink) 16f else 22f
    val scale = if (snapshot.gameMode.fitFullRink || viewW > viewH * 1.15f) {
        minOf(
            viewW / (snapshot.worldWidth + padX * 2f),
            viewH / (snapshot.worldHeight + padY * 2f)
        )
    } else {
        viewW / snapshot.gameMode.cameraZoomWidth
    }
    val halfVisW = viewW / (2f * scale)
    val halfVisH = viewH / (2f * scale)
    val clampedCamX = if (halfVisW * 2f >= snapshot.worldWidth + padX * 2f) {
        snapshot.worldWidth * 0.5f
    } else {
        snapshot.camX.coerceIn(halfVisW - padX, snapshot.worldWidth - halfVisW + padX)
    }
    val clampedCamY = if (halfVisH * 2f >= snapshot.worldHeight + padY * 2f) {
        snapshot.worldHeight * 0.5f
    } else {
        snapshot.camY.coerceIn(halfVisH - padY, snapshot.worldHeight - halfVisH + padY)
    }
    return CameraTransform(
        scale = scale,
        camLeft = clampedCamX - halfVisW,
        camTop = clampedCamY - halfVisH
    )
}

/**
 * Maps screen touch coordinates directly to exact logical rink world coordinates
 * using the exact same camera math used by [TeamRinkCanvas] across 1v1, 3v3, and 6v6.
 */
fun screenToTeamWorld(
    sx: Float,
    sy: Float,
    viewW: Float,
    viewH: Float,
    snapshot: TeamMatchSnapshot
): Vec2 {
    val cam = computeCameraTransform(viewW, viewH, snapshot)
    return Vec2(cam.camLeft + sx / cam.scale, cam.camTop + sy / cam.scale)
}

@Composable
fun TeamRinkCanvas(
    snapshot: TeamMatchSnapshot,
    arena: ArenaTheme,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.argb(180, 0, 0, 0))
        }
    }

    Canvas(modifier = modifier) {
        val vw = size.width
        val vh = size.height
        if (vw <= 20f || vh <= 20f) return@Canvas

        val cam = computeCameraTransform(vw, vh, snapshot)
        val scale = cam.scale
        val camLeft = cam.camLeft + snapshot.shakeX
        val camTop = cam.camTop + snapshot.shakeY

        // Dark arena floor background
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (arena.isDarkIce) arena.p1Primary.copy(alpha = 0.2f) else Color(0xFF102A4A),
                    Color(0xFF040A14)
                ),
                center = Offset(vw * 0.5f, vh * 0.5f),
                radius = maxOf(vw, vh) * 0.72f
            )
        )

        withTransform({
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            translate(left = -camLeft, top = -camTop)
        }) {
            val w = snapshot.worldWidth
            val h = snapshot.worldHeight
            val cr = snapshot.cornerRadius
            val goalW = snapshot.goalWidth
            val goalD = snapshot.goalDepth
            val goalLeft = (w - goalW) * 0.5f
            val goalRight = goalLeft + goalW

            val rinkRect = Rect(0f, 0f, w, h)
            val rinkPath = Path().apply {
                addRoundRect(RoundRect(rinkRect, CornerRadius(cr, cr)))
            }

            // Heavy outer stadium wall frame
            val wallThick = 4.2f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.55f),
                topLeft = Offset(-wallThick, -wallThick + 1.2f),
                size = Size(w + wallThick * 2f, h + wallThick * 2f),
                cornerRadius = CornerRadius(cr + wallThick, cr + wallThick)
            )
            drawRoundRect(
                color = arena.boardOuter,
                topLeft = Offset(-wallThick, -wallThick),
                size = Size(w + wallThick * 2f, h + wallThick * 2f),
                cornerRadius = CornerRadius(cr + wallThick, cr + wallThick)
            )

            // Deformable woven goal nets
            drawGoalNetWorld(goalLeft, goalRight, 0f, goalD, true, snapshot.net.topBulge, snapshot.net.topHitX, snapshot.net.topLightFlash, arena.p1Glow, arena.netCord)
            drawGoalNetWorld(goalLeft, goalRight, h, goalD, false, snapshot.net.bottomBulge, snapshot.net.bottomHitX, snapshot.net.bottomLightFlash, arena.p2Glow, arena.netCord)

            // Clipped Ice Surface & Markings
            clipPath(rinkPath) {
                drawIceSurfaceWorld(rinkRect, arena, snapshot.frameTimeSec)
                drawRinkMarkingsWorld(rinkRect, goalLeft, goalRight, arena)

                // Skate scratch marks
                val scColor = if (arena.isDarkIce) Color(0xFF8EF3FF) else Color.White
                snapshot.skateMarks.forEach { m ->
                    drawLine(
                        color = scColor.copy(alpha = m.alpha * (if (arena.isDarkIce) 0.22f else 0.58f)),
                        start = Offset(m.x1, m.y1),
                        end = Offset(m.x2, m.y2),
                        strokeWidth = 0.8f,
                        cap = StrokeCap.Round
                    )
                }

                // Ambient drifting arena frost
                snapshot.ambientFrost.forEach { f ->
                    drawCircle(f.color, f.size, Offset(f.x, f.y))
                }

                // Goal siren flash inside the ice
                if (snapshot.goalSirenPhase > 0.01f) {
                    val pulse = (0.5f + 0.5f * sin(snapshot.goalSirenPhase)).coerceIn(0f, 1f)
                    val sColor = if (snapshot.lastScorerTeam == 1) arena.p1Glow else BlazeRed
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(sColor.copy(alpha = 0.24f * pulse), Color.Transparent),
                            center = Offset(w * 0.5f, if (snapshot.lastScorerTeam == 1) 0f else h),
                            radius = h * 0.42f
                        ),
                        topLeft = Offset.Zero,
                        size = Size(w, h)
                    )
                }
            }

            // Crisp board trim with open goal mouths
            drawBoardTrimWorld(rinkRect, cr, goalLeft, goalRight, arena, snapshot.goalSirenPhase)

            // Chrome goal posts
            listOf(
                Offset(goalLeft, 0f),
                Offset(goalRight, 0f),
                Offset(goalLeft, h),
                Offset(goalRight, h)
            ).forEach { post ->
                drawCircle(Color.Black.copy(alpha = 0.45f), 2.3f, Offset(post.x, post.y + 0.45f))
                drawCircle(IceWhite, 1.9f, post)
                drawCircle(arena.creaseStroke, 1.9f, post, style = Stroke(width = 0.5f))
            }

            // Expanding shockwaves
            snapshot.shockwaves.forEach { sw ->
                val frac = (sw.life / sw.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = sw.color.copy(alpha = frac * 0.85f),
                    radius = sw.radius,
                    center = Offset(sw.x, sw.y),
                    style = Stroke(width = sw.strokeWidth * (0.4f + frac * 0.6f))
                )
            }

            // Fiery / plasma puck comet trail ribbon
            snapshot.trail.forEach { tp ->
                val color = if (tp.isHot) arena.puckHotTrail else arena.puckTrail
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = tp.alpha * 0.72f), Color.Transparent),
                        center = Offset(tp.x, tp.y),
                        radius = tp.radius * (if (tp.isHot) 2.2f else 1.55f)
                    ),
                    radius = tp.radius * (if (tp.isHot) 2.2f else 1.55f),
                    center = Offset(tp.x, tp.y)
                )
            }

            // Glossy spinning 3D puck
            drawWorldPuck(snapshot.puck, arena, snapshot.frameTimeSec)

            // Draw all 12 BIG glossy 3D metallic striker mallets (classic 1v1 style!)
            // Draw AI / teammates first, active user striker last so it always sits crisply on top!
            snapshot.players
                .filterNot { it.isUserControlled }
                .forEach { drawStrikerMallet(it, arena, snapshot.frameTimeSec, labelPaint) }
            snapshot.players
                .firstOrNull { it.isUserControlled }
                ?.let { drawStrikerMallet(it, arena, snapshot.frameTimeSec, labelPaint) }

            // Particles, sparks, ice shavings & confetti
            snapshot.particles.forEach { p ->
                val lf = (p.life / p.maxLife).coerceIn(0f, 1f)
                if (p.isConfetti) {
                    rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                        drawRect(
                            color = p.color.copy(alpha = lf),
                            topLeft = Offset(p.x - p.size * 1.1f, p.y - p.size * 0.55f),
                            size = Size(p.size * 2.2f, p.size * 1.1f)
                        )
                    }
                } else if (p.isGlow && hypot(p.vx, p.vy) > 22f) {
                    val spd = hypot(p.vx, p.vy)
                    val tail = (spd * 0.038f).coerceIn(1.2f, 5.5f)
                    drawLine(
                        color = p.color.copy(alpha = lf * 0.92f),
                        start = Offset(p.x - p.vx / spd * tail, p.y - p.vy / spd * tail),
                        end = Offset(p.x, p.y),
                        strokeWidth = p.size * 0.85f,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawCircle(p.color.copy(alpha = lf), p.size * (0.4f + lf * 0.6f), Offset(p.x, p.y))
                }
            }
        }

        // Sleek Tactical Mini-Radar (shown on big scrolling 6v6 rink)
        if (snapshot.gameMode.showMiniRadar) {
            drawMiniRadar(snapshot = snapshot, arena = arena, vw = vw)
        }
    }
}

private fun DrawScope.drawStrikerMallet(
    mallet: HockeyPlayer,
    arena: ArenaTheme,
    time: Float,
    labelPaint: android.graphics.Paint
) {
    val cx = mallet.x
    val cy = mallet.y
    val r = mallet.radius * (1f + mallet.hitPulse * 0.09f)
    val primary = if (mallet.team == 1) arena.p1Primary else arena.p2Primary
    val glow = if (mallet.team == 1) arena.p1Glow else arena.p2Glow

    // Pulsing white/gold selection ring under YOUR controlled striker mallet!
    if (mallet.isUserControlled) {
        val pulse = 1f + 0.08f * sin(time * 7.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.9f * pulse
            ),
            radius = r * 1.9f * pulse,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = IceWhite.copy(alpha = 0.92f),
            radius = r * 1.24f,
            center = Offset(cx, cy),
            style = Stroke(width = 0.85f)
        )
    }

    // Speed-reactive kinetic outer aura
    if (mallet.heatAura > 0.16f || mallet.hitPulse > 0.05f) {
        val auraAlpha = (mallet.heatAura * 0.38f + mallet.hitPulse * 0.52f).coerceIn(0f, 0.78f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = auraAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.65f
            ),
            radius = r * 1.65f,
            center = Offset(cx, cy)
        )
    }

    // Soft grounded drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = if (arena.isDarkIce) 0.58f else 0.34f),
        radius = r * 1.07f,
        center = Offset(cx + r * 0.10f, cy + r * 0.24f)
    )

    // Outer beveled 3D metallic anodized flange
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(glow, primary, Color(0xFF0A1424)),
            startY = cy - r,
            endY = cy + r
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Recessed dark matte inner grip ring
    drawCircle(
        color = Color(0xFF081424).copy(alpha = 0.78f),
        radius = r * 0.76f,
        center = Offset(cx, cy)
    )

    // Glowing LED team ring
    drawCircle(
        color = glow.copy(alpha = 0.92f),
        radius = r * 0.67f,
        center = Offset(cx, cy),
        style = Stroke(width = 0.72f)
    )

    // Raised ergonomic glossy center striker knob
    val knobR = r * 0.48f
    drawCircle(
        color = Color.Black.copy(alpha = 0.42f),
        radius = knobR * 1.08f,
        center = Offset(cx, cy + knobR * 0.16f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(IceWhite, primary, Color(0xFF0D1D33)),
            center = Offset(cx - knobR * 0.28f, cy - knobR * 0.30f),
            radius = knobR * 1.38f
        ),
        radius = knobR,
        center = Offset(cx, cy)
    )

    // Crisp rim specular crescent
    drawArc(
        color = Color.White.copy(alpha = 0.65f),
        startAngle = 210f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.9f, cy - r * 0.9f),
        size = Size(r * 1.8f, r * 1.8f),
        style = Stroke(width = 0.45f, cap = StrokeCap.Round)
    )

    // Crisp Jersey Number right on the knob so positions are unmistakable!
    drawContext.canvas.nativeCanvas.apply {
        labelPaint.textSize = r * 0.64f
        drawText(
            mallet.jersey.toString(),
            cx,
            cy + r * 0.22f,
            labelPaint
        )
    }
}

private fun DrawScope.drawIceSurfaceWorld(rect: Rect, arena: ArenaTheme, time: Float) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(arena.iceCenter, arena.iceEdge),
            center = rect.center,
            radius = maxOf(rect.width, rect.height) * 0.62f
        ),
        topLeft = rect.topLeft,
        size = rect.size
    )
    val bands = 14
    val bh = rect.height / bands
    for (i in 0 until bands) {
        if (i % 2 == 0) {
            drawRect(
                color = if (arena.isDarkIce) Color.White.copy(alpha = 0.018f) else Color.White.copy(alpha = 0.14f),
                topLeft = Offset(0f, i * bh),
                size = Size(rect.width, bh)
            )
        }
    }
    val swX = rect.center.x + sin(time * 0.4f) * 18f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = if (arena.isDarkIce) 0.07f else 0.16f), Color.Transparent),
            center = Offset(swX, rect.center.y),
            radius = 78f
        ),
        radius = 78f,
        center = Offset(swX, rect.center.y)
    )
}

private fun DrawScope.drawRinkMarkingsWorld(
    rect: Rect,
    goalLeft: Float,
    goalRight: Float,
    arena: ArenaTheme
) {
    val cx = rect.center.x
    val cy = rect.center.y
    val alpha = if (arena.isDarkIce) 0.85f else 0.72f

    drawLine(
        color = arena.centerLine.copy(alpha = alpha),
        start = Offset(0f, cy),
        end = Offset(rect.width, cy),
        strokeWidth = 1.6f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.2f, 2.6f), 0f)
    )
    listOf(cy - 44f, cy + 44f).forEach { y ->
        drawLine(arena.blueLine.copy(alpha = alpha * 0.9f), Offset(0f, y), Offset(rect.width, y), strokeWidth = 1.4f)
    }
    drawLine(arena.creaseStroke.copy(alpha = alpha * 0.72f), Offset(0f, 3.8f), Offset(rect.width, 3.8f), strokeWidth = 0.75f)
    drawLine(arena.creaseStroke.copy(alpha = alpha * 0.72f), Offset(0f, rect.height - 3.8f), Offset(rect.width, rect.height - 3.8f), strokeWidth = 0.75f)

    drawCircle(arena.blueLine.copy(alpha = alpha * 0.85f), 19f, Offset(cx, cy), style = Stroke(width = 1.0f))
    for (i in 0 until 6) {
        val a = (i * 60.0) * PI / 180.0
        drawLine(
            color = arena.blueLine.copy(alpha = 0.22f),
            start = Offset(cx, cy),
            end = Offset(cx + (cos(a) * 10.5).toFloat(), cy + (sin(a) * 10.5).toFloat()),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(arena.centerLine.copy(alpha = 0.85f), 2.2f, Offset(cx, cy))

    listOf(
        Offset(cx - 34f, 52f),
        Offset(cx + 34f, 52f),
        Offset(cx - 34f, rect.height - 52f),
        Offset(cx + 34f, rect.height - 52f)
    ).forEach { c ->
        drawCircle(arena.centerLine.copy(alpha = 0.42f), 13.5f, c, style = Stroke(width = 0.7f))
        drawCircle(arena.centerLine.copy(alpha = 0.65f), 1.6f, c)
    }

    val cr = (goalRight - goalLeft) * 0.56f
    drawArc(arena.creaseFill, 0f, 180f, true, Offset(cx - cr, -cr), Size(cr * 2f, cr * 2f))
    drawArc(arena.creaseStroke.copy(alpha = 0.85f), 0f, 180f, false, Offset(cx - cr, -cr), Size(cr * 2f, cr * 2f), style = Stroke(0.85f))

    drawArc(arena.creaseFill, 180f, 180f, true, Offset(cx - cr, rect.height - cr), Size(cr * 2f, cr * 2f))
    drawArc(arena.creaseStroke.copy(alpha = 0.85f), 180f, 180f, false, Offset(cx - cr, rect.height - cr), Size(cr * 2f, cr * 2f), style = Stroke(0.85f))
}

private fun DrawScope.drawGoalNetWorld(
    left: Float,
    right: Float,
    goalLineY: Float,
    depth: Float,
    isTop: Boolean,
    bulge: Float,
    hitXOffset: Float,
    flash: Float,
    accent: Color,
    cord: Color
) {
    val dir = if (isTop) -1f else 1f
    val width = right - left
    val cx = (left + right) * 0.5f
    val backY = goalLineY + dir * depth
    val inset = width * 0.08f
    val path = Path().apply {
        moveTo(left, goalLineY)
        lineTo(left + inset, backY)
        quadraticTo(cx + hitXOffset, backY + dir * bulge * 1.3f, right - inset, backY)
        lineTo(right, goalLineY)
        close()
    }
    drawPath(path, Color(0xFF0A1424).copy(alpha = 0.85f))
    if (flash > 0.05f) drawPath(path, accent.copy(alpha = flash * 0.5f))

    for (i in 1 until 9) {
        val t = i / 9f
        val fx = left + t * width
        val bx = left + inset + t * (width - inset * 2f)
        val df = (1f - abs(bx - (cx + hitXOffset)) / (width * 0.65f)).coerceIn(0f, 1f)
        drawLine(cord.copy(alpha = 0.42f + flash * 0.35f), Offset(fx, goalLineY), Offset(bx, backY + dir * bulge * df * df), 0.32f)
    }
    drawPath(path, if (flash > 0.15f) TrophyGold else accent.copy(alpha = 0.9f), style = Stroke(1.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    val lamp = Offset(cx, backY + dir * (bulge * 0.5f + 1.8f))
    if (flash > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(listOf(BlazeRed.copy(alpha = flash * 0.9f), Color.Transparent), lamp, 16f),
            radius = 16f, center = lamp
        )
    }
    drawCircle(if (flash > 0.2f) Color(0xFFFF6E6E) else BlazeRed.copy(alpha = 0.55f), 1.6f, lamp)
}

private fun DrawScope.drawBoardTrimWorld(
    rect: Rect,
    cr: Float,
    goalLeft: Float,
    goalRight: Float,
    arena: ArenaTheme,
    sirenPhase: Float
) {
    val rim = arena.boardTrim
    val w = 1.0f
    drawLine(rim, Offset(0f, cr), Offset(0f, rect.height - cr), w)
    drawLine(rim, Offset(rect.width, cr), Offset(rect.width, rect.height - cr), w)
    drawLine(rim, Offset(cr, 0f), Offset(goalLeft, 0f), w)
    drawLine(rim, Offset(goalRight, 0f), Offset(rect.width - cr, 0f), w)
    drawLine(rim, Offset(cr, rect.height), Offset(goalLeft, rect.height), w)
    drawLine(rim, Offset(goalRight, rect.height), Offset(rect.width - cr, rect.height), w)
    val aSize = Size(cr * 2f, cr * 2f)
    drawArc(rim, 180f, 90f, false, Offset.Zero, aSize, style = Stroke(w))
    drawArc(rim, 270f, 90f, false, Offset(rect.width - cr * 2f, 0f), aSize, style = Stroke(w))
    drawArc(rim, 90f, 90f, false, Offset(0f, rect.height - cr * 2f), aSize, style = Stroke(w))
    drawArc(rim, 0f, 90f, false, Offset(rect.width - cr * 2f, rect.height - cr * 2f), aSize, style = Stroke(w))
    if (sirenPhase > 0.05f) {
        val pulse = 0.5f + 0.5f * sin(sirenPhase)
        drawRoundRect(BlazeRed.copy(alpha = pulse * 0.35f), Offset.Zero, rect.size, CornerRadius(cr, cr), style = Stroke(2.8f))
    }
}

private fun DrawScope.drawWorldPuck(puck: PuckState, arena: ArenaTheme, time: Float) {
    val cx = puck.x
    val cy = puck.y
    val r = puck.radius

    drawCircle(Color.Black.copy(alpha = if (arena.isDarkIce) 0.55f else 0.32f), r * 1.12f, Offset(cx + 0.4f, cy + 0.6f))

    if (puck.heatLevel > 0.14f) {
        val pulse = 1f + 0.16f * sin(time * 26f)
        val col = if (puck.heatLevel > 0.5f) BlazeOrange else arena.puckTrail
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(col.copy(alpha = puck.heatLevel * 0.88f), TrophyGold.copy(alpha = puck.heatLevel * 0.35f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 2.5f * pulse
            ),
            radius = r * 2.5f * pulse,
            center = Offset(cx, cy)
        )
    }

    val rimColor = if (puck.heatLevel > 0.45f) BlazeOrange else arena.puckRim
    drawCircle(
        brush = Brush.radialGradient(listOf(arena.puckBase, rimColor), Offset(cx - r * 0.25f, cy - r * 0.25f), r * 1.2f),
        radius = r,
        center = Offset(cx, cy)
    )
    rotate(degrees = Math.toDegrees(puck.angle.toDouble()).toFloat(), pivot = Offset(cx, cy)) {
        val mark = (if (puck.heatLevel > 0.35f) TrophyGold else arena.puckTrail).copy(alpha = 0.78f)
        drawArc(mark, 0f, 55f, false, Offset(cx - r * 0.62f, cy - r * 0.62f), Size(r * 1.24f, r * 1.24f), style = Stroke(0.5f, cap = StrokeCap.Round))
        drawArc(mark, 180f, 55f, false, Offset(cx - r * 0.62f, cy - r * 0.62f), Size(r * 1.24f, r * 1.24f), style = Stroke(0.5f, cap = StrokeCap.Round))
    }
    drawCircle(if (puck.heatLevel > 0.45f) TrophyGold else arena.puckTrail.copy(alpha = 0.8f), r * 0.94f, Offset(cx, cy), style = Stroke(0.45f))
    drawCircle(Color.White.copy(alpha = 0.5f), r * 0.35f, Offset(cx - r * 0.3f, cy - r * 0.3f))
}

private fun DrawScope.drawMiniRadar(
    snapshot: TeamMatchSnapshot,
    arena: ArenaTheme,
    vw: Float
) {
    val rw = (vw * 0.16f).coerceIn(56f, 88f)
    val rh = rw * (snapshot.worldHeight / snapshot.worldWidth)
    val rx = vw - rw - 14f
    val ry = 12f

    drawRoundRect(Color(0xFF06101F).copy(alpha = 0.72f), Offset(rx, ry), Size(rw, rh), CornerRadius(10f, 10f))
    drawRoundRect(arena.boardTrim.copy(alpha = 0.55f), Offset(rx, ry), Size(rw, rh), CornerRadius(10f, 10f), style = Stroke(1.6f))
    drawLine(arena.centerLine.copy(alpha = 0.55f), Offset(rx + 2f, ry + rh * 0.5f), Offset(rx + rw - 2f, ry + rh * 0.5f), 1.2f)

    snapshot.players.forEach { p ->
        val px = rx + (p.x / snapshot.worldWidth) * rw
        val py = ry + (p.y / snapshot.worldHeight) * rh
        val col = if (p.team == 1) arena.p1Glow else arena.p2Glow
        if (p.isUserControlled) drawCircle(IceWhite, 5.4f, Offset(px, py))
        drawCircle(col, if (p.isUserControlled) 3.8f else 3.0f, Offset(px, py))
    }

    val bx = rx + (snapshot.puck.x / snapshot.worldWidth) * rw
    val by = ry + (snapshot.puck.y / snapshot.worldHeight) * rh
    drawCircle(TrophyGold, 3.0f, Offset(bx, by))
}
