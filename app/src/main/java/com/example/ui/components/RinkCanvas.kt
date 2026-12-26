package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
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
import com.example.game.ArenaTheme
import com.example.game.GameSnapshot
import com.example.game.MalletState
import com.example.game.PuckState
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeRed
import com.example.ui.theme.IceWhite
import com.example.ui.theme.TrophyGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun RinkCanvas(
    snapshot: GameSnapshot,
    arena: ArenaTheme,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 20f || h <= 20f) return@Canvas

        // Reserve space for stadium boards + top/bottom goal net cavities
        val boardPadX = w * 0.042f
        val netReserveY = h * 0.058f
        val rinkW = (w - boardPadX * 2f).coerceAtLeast(10f)
        val rinkH = (h - netReserveY * 2f).coerceAtLeast(10f)

        val scaleX = rinkW / snapshot.worldWidth
        val scaleY = rinkH / snapshot.worldHeight
        val scale = minOf(scaleX, scaleY)

        val drawRinkW = snapshot.worldWidth * scale
        val drawRinkH = snapshot.worldHeight * scale
        val originX = (w - drawRinkW) * 0.5f + snapshot.shakeX * scale
        val originY = (h - drawRinkH) * 0.5f + snapshot.shakeY * scale
        val cr = snapshot.cornerRadius * scale

        val rinkRect = Rect(originX, originY, originX + drawRinkW, originY + drawRinkH)
        val rinkPath = Path().apply {
            addRoundRect(RoundRect(rinkRect, CornerRadius(cr, cr)))
        }

        val goalW = snapshot.goalWidth * scale
        val goalD = snapshot.goalDepth * scale
        val goalLeft = originX + (drawRinkW - goalW) * 0.5f
        val goalRight = goalLeft + goalW

        // 1. Ambient outer stadium backdrop & glow beneath rink
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (arena.isDarkIce) arena.p1Primary.copy(alpha = 0.2f) else Color(0xFF143055),
                    Color(0xFF040A14)
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.72f
            )
        )

        // 2. Heavy outer bevel stadium wall frame
        val boardThickness = (scale * 2.5f).coerceAtLeast(7f)
        val outerRect = Rect(
            originX - boardThickness,
            originY - boardThickness,
            originX + drawRinkW + boardThickness,
            originY + drawRinkH + boardThickness
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(outerRect.left, outerRect.top + boardThickness * 0.5f),
            size = outerRect.size,
            cornerRadius = CornerRadius(cr + boardThickness, cr + boardThickness)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    arena.boardOuter.copy(alpha = 1f),
                    Color(0xFF06101F),
                    arena.boardOuter.copy(alpha = 1f)
                ),
                startY = outerRect.top,
                endY = outerRect.bottom
            ),
            topLeft = outerRect.topLeft,
            size = outerRect.size,
            cornerRadius = CornerRadius(cr + boardThickness, cr + boardThickness)
        )

        // 3. Draw goal nets BEHIND ice/frame edges with deformable woven mesh
        drawGoalNet(
            left = goalLeft,
            right = goalRight,
            goalLineY = originY,
            depth = goalD,
            isTop = true,
            bulge = snapshot.net.topBulge * scale,
            hitXOffset = snapshot.net.topHitX * scale,
            lightFlash = snapshot.net.topLightFlash,
            accent = arena.p1Glow,
            cordColor = arena.netCord,
            scale = scale
        )
        drawGoalNet(
            left = goalLeft,
            right = goalRight,
            goalLineY = originY + drawRinkH,
            depth = goalD,
            isTop = false,
            bulge = snapshot.net.bottomBulge * scale,
            hitXOffset = snapshot.net.bottomHitX * scale,
            lightFlash = snapshot.net.bottomLightFlash,
            accent = arena.p2Glow,
            cordColor = arena.netCord,
            scale = scale
        )

        // 4. Clipped Ice Surface + Markings + Skate Marks + Glass Sheen
        clipPath(rinkPath) {
            drawIceSurface(rinkRect, arena, snapshot.frameTimeSec)
            drawRinkMarkings(rinkRect, goalLeft, goalRight, scale, arena)
            drawSkateMarks(snapshot, originX, originY, scale, arena)
            drawAmbientFrost(snapshot, originX, originY, scale)

            // Sweeping subtle overhead arena spotlight beams
            val beamOffset = sin(snapshot.frameTimeSec * 0.45f) * drawRinkW * 0.14f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (arena.isDarkIce) 0.08f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(rinkRect.center.x + beamOffset, rinkRect.top + drawRinkH * 0.25f),
                    radius = drawRinkW * 0.56f
                ),
                radius = drawRinkW * 0.56f,
                center = Offset(rinkRect.center.x + beamOffset, rinkRect.top + drawRinkH * 0.25f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (arena.isDarkIce) 0.06f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(rinkRect.center.x - beamOffset, rinkRect.bottom - drawRinkH * 0.25f),
                    radius = drawRinkW * 0.52f
                ),
                radius = drawRinkW * 0.52f,
                center = Offset(rinkRect.center.x - beamOffset, rinkRect.bottom - drawRinkH * 0.25f)
            )

            // Diagonal glass reflection sheen
            val sheenPath = Path().apply {
                moveTo(rinkRect.left - drawRinkW * 0.1f, rinkRect.top + drawRinkH * 0.28f)
                lineTo(rinkRect.right + drawRinkW * 0.1f, rinkRect.top + drawRinkH * 0.06f)
                lineTo(rinkRect.right + drawRinkW * 0.1f, rinkRect.top + drawRinkH * 0.20f)
                lineTo(rinkRect.left - drawRinkW * 0.1f, rinkRect.top + drawRinkH * 0.42f)
                close()
            }
            drawPath(
                path = sheenPath,
                color = Color.White.copy(alpha = if (arena.isDarkIce) 0.04f else 0.09f)
            )

            // Goal siren wash inside the ice on score celebration
            if (snapshot.goalSirenPhase > 0.01f) {
                val pulse = (0.5f + 0.5f * sin(snapshot.goalSirenPhase)).coerceIn(0f, 1f)
                val scorerColor = if (snapshot.lastScorer == 1) arena.p1Glow else BlazeRed
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(scorerColor.copy(alpha = 0.22f * pulse), Color.Transparent),
                        center = Offset(rinkRect.center.x, if (snapshot.lastScorer == 1) rinkRect.top else rinkRect.bottom),
                        radius = drawRinkH * 0.55f
                    ),
                    topLeft = rinkRect.topLeft,
                    size = rinkRect.size
                )
            }
        }

        // 5. Crisp Inner Board Trim & Glowing Rim (with open goal mouths)
        drawRinkBoardTrim(rinkRect, cr, goalLeft, goalRight, boardThickness, arena, snapshot.goalSirenPhase)

        // 6. Goal Posts (metallic chrome cylindrical bumpers)
        val postR = (1.85f * scale).coerceAtLeast(4.5f)
        listOf(
            Offset(goalLeft, originY),
            Offset(goalRight, originY),
            Offset(goalLeft, originY + drawRinkH),
            Offset(goalRight, originY + drawRinkH)
        ).forEach { post ->
            drawCircle(Color.Black.copy(alpha = 0.45f), postR * 1.15f, Offset(post.x, post.y + postR * 0.28f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(IceWhite, Color(0xFFB5C4D4), arena.creaseStroke),
                    center = Offset(post.x - postR * 0.28f, post.y - postR * 0.28f),
                    radius = postR * 1.2f
                ),
                radius = postR,
                center = post
            )
            drawCircle(arena.creaseStroke.copy(alpha = 0.85f), postR, post, style = Stroke(width = scale * 0.4f))
        }

        // 7. Shockwaves (under puck & mallets for grounded impact feel)
        snapshot.shockwaves.forEach { sw ->
            val lifeFrac = (sw.life / sw.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = sw.color.copy(alpha = lifeFrac * 0.82f),
                radius = sw.radius * scale,
                center = Offset(originX + sw.x * scale, originY + sw.y * scale),
                style = Stroke(width = sw.strokeWidth * scale * (0.4f + lifeFrac * 0.6f))
            )
        }

        // 8. Smooth Comet / Flame Puck Trail Ribbon
        snapshot.trail.forEach { tp ->
            val cx = originX + tp.x * scale
            val cy = originY + tp.y * scale
            val r = tp.radius * scale
            val color = if (tp.isHot) arena.puckHotTrail else arena.puckTrail
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = tp.alpha * 0.65f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * (if (tp.isHot) 1.95f else 1.45f)
                ),
                radius = r * (if (tp.isHot) 1.95f else 1.45f),
                center = Offset(cx, cy)
            )
            if (tp.isHot && tp.alpha > 0.35f) {
                drawCircle(
                    color = TrophyGold.copy(alpha = tp.alpha * 0.45f),
                    radius = r * 0.72f,
                    center = Offset(cx, cy)
                )
            }
        }

        // 9. Glossy 3D Vulcanized Puck
        drawPuck(snapshot.puck, originX, originY, scale, arena, snapshot.frameTimeSec)

        // 10. Metallic 3D Striker Mallets
        drawMallet(snapshot.p2, originX, originY, scale, arena.p2Primary, arena.p2Glow, isDark = arena.isDarkIce)
        drawMallet(snapshot.p1, originX, originY, scale, arena.p1Primary, arena.p1Glow, isDark = arena.isDarkIce)

        // 11. Particles, Spark Streaks, Ice Shavings & Rotating Confetti
        drawParticles(snapshot, originX, originY, scale)
    }
}

private fun DrawScope.drawIceSurface(rect: Rect, arena: ArenaTheme, time: Float) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(arena.iceCenter, arena.iceEdge),
            center = rect.center,
            radius = maxOf(rect.width, rect.height) * 0.65f
        ),
        topLeft = rect.topLeft,
        size = rect.size
    )

    // Subtle brushed Zamboni ice bands
    val bandCount = 9
    val bandH = rect.height / bandCount
    for (i in 0 until bandCount) {
        if (i % 2 == 0) {
            drawRect(
                color = if (arena.isDarkIce) Color.White.copy(alpha = 0.018f) else Color.White.copy(alpha = 0.16f),
                topLeft = Offset(rect.left, rect.top + i * bandH),
                size = Size(rect.width, bandH)
            )
        }
    }

    // Subtle edge ambient vignette inside boards
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Black.copy(alpha = if (arena.isDarkIce) 0.28f else 0.10f),
                Color.Transparent,
                Color.Transparent,
                Color.Black.copy(alpha = if (arena.isDarkIce) 0.28f else 0.10f)
            ),
            startX = rect.left,
            endX = rect.right
        ),
        topLeft = rect.topLeft,
        size = rect.size
    )
}

private fun DrawScope.drawRinkMarkings(
    rect: Rect,
    goalLeft: Float,
    goalRight: Float,
    scale: Float,
    arena: ArenaTheme
) {
    val cx = rect.center.x
    val cy = rect.center.y
    val lineAlpha = if (arena.isDarkIce) 0.85f else 0.72f

    // Center red line (classic dashed stripe)
    drawLine(
        color = arena.centerLine.copy(alpha = lineAlpha),
        start = Offset(rect.left, cy),
        end = Offset(rect.right, cy),
        strokeWidth = scale * 1.45f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(scale * 4f, scale * 2.4f), 0f)
    )
    if (arena.isDarkIce) {
        drawLine(
            color = arena.centerLine.copy(alpha = 0.22f),
            start = Offset(rect.left, cy),
            end = Offset(rect.right, cy),
            strokeWidth = scale * 4.2f
        )
    }

    // Twin blue lines
    val blueOffset = rect.height * 0.195f
    listOf(cy - blueOffset, cy + blueOffset).forEach { y ->
        drawLine(
            color = arena.blueLine.copy(alpha = lineAlpha * 0.9f),
            start = Offset(rect.left, y),
            end = Offset(rect.right, y),
            strokeWidth = scale * 1.1f
        )
        if (arena.isDarkIce) {
            drawLine(
                color = arena.blueLine.copy(alpha = 0.18f),
                start = Offset(rect.left, y),
                end = Offset(rect.right, y),
                strokeWidth = scale * 3.5f
            )
        }
    }

    // Goal lines
    val goalLineInset = scale * 3.2f
    drawLine(
        color = arena.creaseStroke.copy(alpha = lineAlpha * 0.75f),
        start = Offset(rect.left, rect.top + goalLineInset),
        end = Offset(rect.right, rect.top + goalLineInset),
        strokeWidth = scale * 0.65f
    )
    drawLine(
        color = arena.creaseStroke.copy(alpha = lineAlpha * 0.75f),
        start = Offset(rect.left, rect.bottom - goalLineInset),
        end = Offset(rect.right, rect.bottom - goalLineInset),
        strokeWidth = scale * 0.65f
    )

    // Center face-off circle + subtle Glacier crest emblem under the ice
    val centerR = scale * 14.5f
    if (arena.isDarkIce) {
        drawCircle(
            color = arena.blueLine.copy(alpha = 0.18f),
            radius = centerR + scale * 1.6f,
            center = Offset(cx, cy),
            style = Stroke(width = scale * 2.5f)
        )
    }
    drawCircle(
        color = arena.blueLine.copy(alpha = lineAlpha * 0.85f),
        radius = centerR,
        center = Offset(cx, cy),
        style = Stroke(width = scale * 0.95f)
    )
    // Inner ice snowflake / star crest
    val spokeCount = 6
    val innerEmblemR = scale * 7.8f
    for (i in 0 until spokeCount) {
        val ang = (i * 60.0) * PI / 180.0
        val ex = cx + (cos(ang) * innerEmblemR).toFloat()
        val ey = cy + (sin(ang) * innerEmblemR).toFloat()
        drawLine(
            color = (if (arena.isDarkIce) arena.blueLine else arena.blueLine).copy(alpha = 0.22f),
            start = Offset(cx, cy),
            end = Offset(ex, ey),
            strokeWidth = scale * 0.9f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = arena.centerLine.copy(alpha = 0.8f),
        radius = scale * 2.1f,
        center = Offset(cx, cy)
    )

    // 4 Zone face-off circles with red center dots
    val fxOffset = rect.width * 0.24f
    val fyOffset = rect.height * 0.31f
    val smallCircleR = scale * 9.0f
    listOf(
        Offset(cx - fxOffset, cy - fyOffset),
        Offset(cx + fxOffset, cy - fyOffset),
        Offset(cx - fxOffset, cy + fyOffset),
        Offset(cx + fxOffset, cy + fyOffset)
    ).forEach { center ->
        drawCircle(
            color = arena.centerLine.copy(alpha = 0.38f),
            radius = smallCircleR,
            center = center,
            style = Stroke(width = scale * 0.6f)
        )
        drawCircle(
            color = arena.centerLine.copy(alpha = 0.55f),
            radius = scale * 1.25f,
            center = center
        )
    }

    // Goal Creases (top & bottom glowing arcs)
    val creaseR = (goalRight - goalLeft) * 0.52f
    val topCreaseRect = Rect(cx - creaseR, rect.top - creaseR, cx + creaseR, rect.top + creaseR)
    drawArc(
        color = arena.creaseFill,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = topCreaseRect.topLeft,
        size = topCreaseRect.size
    )
    drawArc(
        color = arena.creaseStroke.copy(alpha = 0.88f),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = topCreaseRect.topLeft,
        size = topCreaseRect.size,
        style = Stroke(width = scale * 0.72f)
    )

    val botCreaseRect = Rect(cx - creaseR, rect.bottom - creaseR, cx + creaseR, rect.bottom + creaseR)
    drawArc(
        color = arena.creaseFill,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = botCreaseRect.topLeft,
        size = botCreaseRect.size
    )
    drawArc(
        color = arena.creaseStroke.copy(alpha = 0.88f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = botCreaseRect.topLeft,
        size = botCreaseRect.size,
        style = Stroke(width = scale * 0.72f)
    )
}

private fun DrawScope.drawSkateMarks(
    snapshot: GameSnapshot,
    originX: Float,
    originY: Float,
    scale: Float,
    arena: ArenaTheme
) {
    val baseColor = if (arena.isDarkIce) Color(0xFF8EF3FF) else Color.White
    snapshot.skateMarks.forEach { m ->
        drawLine(
            color = baseColor.copy(alpha = m.alpha * (if (arena.isDarkIce) 0.22f else 0.65f)),
            start = Offset(originX + m.x1 * scale, originY + m.y1 * scale),
            end = Offset(originX + m.x2 * scale, originY + m.y2 * scale),
            strokeWidth = scale * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawAmbientFrost(
    snapshot: GameSnapshot,
    originX: Float,
    originY: Float,
    scale: Float
) {
    snapshot.ambientFrost.forEach { f ->
        drawCircle(
            color = f.color,
            radius = f.size * scale,
            center = Offset(originX + f.x * scale, originY + f.y * scale)
        )
    }
}

private fun DrawScope.drawGoalNet(
    left: Float,
    right: Float,
    goalLineY: Float,
    depth: Float,
    isTop: Boolean,
    bulge: Float,
    hitXOffset: Float,
    lightFlash: Float,
    accent: Color,
    cordColor: Color,
    scale: Float
) {
    val dir = if (isTop) -1f else 1f
    val width = right - left
    val cx = (left + right) * 0.5f
    val hitX = cx + hitXOffset
    val backBaseY = goalLineY + dir * depth
    val netInset = width * 0.08f

    // Glowing goal cavity backdrop
    val netPath = Path().apply {
        moveTo(left, goalLineY)
        lineTo(left + netInset, backBaseY)
        quadraticTo(
            hitX,
            backBaseY + dir * bulge * 1.35f,
            right - netInset,
            backBaseY
        )
        lineTo(right, goalLineY)
        close()
    }

    drawPath(
        path = netPath,
        brush = Brush.verticalGradient(
            colors = if (isTop) {
                listOf(
                    Color(0xFF0A1424).copy(alpha = 0.88f),
                    accent.copy(alpha = 0.14f + lightFlash * 0.55f)
                )
            } else {
                listOf(
                    accent.copy(alpha = 0.14f + lightFlash * 0.55f),
                    Color(0xFF0A1424).copy(alpha = 0.88f)
                )
            },
            startY = minOf(goalLineY, backBaseY),
            endY = maxOf(goalLineY, backBaseY)
        )
    )

    // Deforming woven net cords
    val cols = 9
    for (i in 1 until cols) {
        val t = i.toFloat() / cols
        val frontX = left + t * width
        val backX = (left + netInset) + t * (width - netInset * 2f)
        val distFactor = (1f - (kotlin.math.abs(backX - hitX) / (width * 0.65f))).coerceIn(0f, 1f)
        val curvedY = backBaseY + dir * bulge * distFactor * distFactor
        drawLine(
            color = cordColor.copy(alpha = 0.42f + lightFlash * 0.35f),
            start = Offset(frontX, goalLineY),
            end = Offset(backX, curvedY),
            strokeWidth = scale * 0.28f
        )
    }
    val rows = 3
    for (r in 1..rows) {
        val rf = r.toFloat() / rows
        val yLeft = goalLineY + dir * depth * rf
        val xL = left + netInset * rf
        val xR = right - netInset * rf
        drawLine(
            color = cordColor.copy(alpha = 0.38f + lightFlash * 0.35f),
            start = Offset(xL, yLeft),
            end = Offset(xR, yLeft + dir * bulge * rf * 0.3f),
            strokeWidth = scale * 0.26f
        )
    }

    // Thick steel goal frame outline
    drawPath(
        path = netPath,
        color = if (lightFlash > 0.15f) TrophyGold else accent.copy(alpha = 0.88f),
        style = Stroke(width = scale * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Mounted red goal siren lamp directly behind center of net
    val lampCenter = Offset(cx, backBaseY + dir * (bulge * 0.55f + scale * 1.6f))
    if (lightFlash > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BlazeRed.copy(alpha = 0.9f * lightFlash), Color.Transparent),
                center = lampCenter,
                radius = scale * 14f
            ),
            radius = scale * 14f,
            center = lampCenter
        )
    }
    drawCircle(
        color = if (lightFlash > 0.2f) Color(0xFFFF6E6E) else BlazeRed.copy(alpha = 0.5f),
        radius = scale * 1.45f,
        center = lampCenter
    )
}

private fun DrawScope.drawRinkBoardTrim(
    rect: Rect,
    cr: Float,
    goalLeft: Float,
    goalRight: Float,
    boardThickness: Float,
    arena: ArenaTheme,
    goalSirenPhase: Float
) {
    val trimStroke = (boardThickness * 0.24f).coerceAtLeast(2.2f)

    // Subtle outer neon halo when neon arena or scoring siren
    val sirenPulse = if (goalSirenPhase > 0.01f) 0.5f + 0.5f * sin(goalSirenPhase) else 0f
    if (arena.isDarkIce || sirenPulse > 0.05f) {
        drawRoundRect(
            color = (if (sirenPulse > 0.05f) BlazeRed else arena.boardTrim).copy(alpha = 0.28f + sirenPulse * 0.28f),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = trimStroke * 3.2f)
        )
    }

    // Crisp rim outline with goal mouth openings masked cleanly by drawing segments
    val leftEdgeX = rect.left
    val rightEdgeX = rect.right
    val topEdgeY = rect.top
    val botEdgeY = rect.bottom
    val rimColor = arena.boardTrim

    // Left & right vertical boards
    drawLine(rimColor, Offset(leftEdgeX, topEdgeY + cr), Offset(leftEdgeX, botEdgeY - cr), strokeWidth = trimStroke)
    drawLine(rimColor, Offset(rightEdgeX, topEdgeY + cr), Offset(rightEdgeX, botEdgeY - cr), strokeWidth = trimStroke)

    // Top horizontal segments flanking goal mouth
    drawLine(rimColor, Offset(leftEdgeX + cr, topEdgeY), Offset(goalLeft, topEdgeY), strokeWidth = trimStroke)
    drawLine(rimColor, Offset(goalRight, topEdgeY), Offset(rightEdgeX - cr, topEdgeY), strokeWidth = trimStroke)

    // Bottom horizontal segments flanking goal mouth
    drawLine(rimColor, Offset(leftEdgeX + cr, botEdgeY), Offset(goalLeft, botEdgeY), strokeWidth = trimStroke)
    drawLine(rimColor, Offset(goalRight, botEdgeY), Offset(rightEdgeX - cr, botEdgeY), strokeWidth = trimStroke)

    // 4 Corner arcs
    val arcSize = Size(cr * 2f, cr * 2f)
    drawArc(rimColor, 180f, 90f, false, Offset(leftEdgeX, topEdgeY), arcSize, style = Stroke(trimStroke))
    drawArc(rimColor, 270f, 90f, false, Offset(rightEdgeX - cr * 2f, topEdgeY), arcSize, style = Stroke(trimStroke))
    drawArc(rimColor, 90f, 90f, false, Offset(leftEdgeX, botEdgeY - cr * 2f), arcSize, style = Stroke(trimStroke))
    drawArc(rimColor, 0f, 90f, false, Offset(rightEdgeX - cr * 2f, botEdgeY - cr * 2f), arcSize, style = Stroke(trimStroke))
}

private fun DrawScope.drawPuck(
    puck: PuckState,
    originX: Float,
    originY: Float,
    scale: Float,
    arena: ArenaTheme,
    time: Float
) {
    val cx = originX + puck.x * scale
    val cy = originY + puck.y * scale
    val r = puck.radius * scale

    // Soft grounded drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = if (arena.isDarkIce) 0.55f else 0.30f),
        radius = r * 1.06f,
        center = Offset(cx + r * 0.14f, cy + r * 0.28f)
    )

    // Fiery / Plasma corona when charged from a slapshot!
    if (puck.heatLevel > 0.12f) {
        val pulse = 1f + 0.16f * sin(time * 28f)
        val heatColor = if (puck.heatLevel > 0.55f) BlazeOrange else arena.puckTrail
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    heatColor.copy(alpha = puck.heatLevel * 0.85f),
                    TrophyGold.copy(alpha = puck.heatLevel * 0.35f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 2.2f * pulse
            ),
            radius = r * 2.2f * pulse,
            center = Offset(cx, cy)
        )
    }

    // Thick outer rubber edge
    val rimColor = if (puck.heatLevel > 0.45f) BlazeOrange else arena.puckRim
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(arena.puckBase, rimColor),
            center = Offset(cx - r * 0.25f, cy - r * 0.25f),
            radius = r * 1.15f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Rotating subtle markings so you see puck spin on ice!
    rotate(degrees = Math.toDegrees(puck.angle.toDouble()).toFloat(), pivot = Offset(cx, cy)) {
        drawArc(
            color = (if (puck.heatLevel > 0.35f) TrophyGold else arena.puckTrail).copy(alpha = 0.72f),
            startAngle = 0f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
            size = Size(r * 1.24f, r * 1.24f),
            style = Stroke(width = scale * 0.58f, cap = StrokeCap.Round)
        )
        drawArc(
            color = (if (puck.heatLevel > 0.35f) TrophyGold else arena.puckTrail).copy(alpha = 0.72f),
            startAngle = 180f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
            size = Size(r * 1.24f, r * 1.24f),
            style = Stroke(width = scale * 0.58f, cap = StrokeCap.Round)
        )
    }

    // Specular ice-light gloss highlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.52f), Color.Transparent),
            center = Offset(cx - r * 0.32f, cy - r * 0.34f),
            radius = r * 0.55f
        ),
        radius = r * 0.55f,
        center = Offset(cx - r * 0.32f, cy - r * 0.34f)
    )

    // Crisp rim accent
    drawCircle(
        color = if (puck.heatLevel > 0.45f) TrophyGold else arena.puckTrail.copy(alpha = 0.75f),
        radius = r * 0.94f,
        center = Offset(cx, cy),
        style = Stroke(width = scale * 0.35f)
    )
}

private fun DrawScope.drawMallet(
    mallet: MalletState,
    originX: Float,
    originY: Float,
    scale: Float,
    primary: Color,
    glow: Color,
    isDark: Boolean
) {
    val cx = originX + mallet.x * scale
    val cy = originY + mallet.y * scale
    val r = mallet.radius * scale * (1f + mallet.hitPulse * 0.085f)

    // Speed-reactive kinetic outer aura
    if (mallet.heatAura > 0.15f || mallet.hitPulse > 0.05f) {
        val auraAlpha = (mallet.heatAura * 0.35f + mallet.hitPulse * 0.5f).coerceIn(0f, 0.78f)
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

    // Offset soft drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = if (isDark) 0.58f else 0.32f),
        radius = r * 1.05f,
        center = Offset(cx + r * 0.10f, cy + r * 0.24f)
    )

    // Outer base rim (3D anodized metal flange)
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(glow, primary, Color(0xFF0A1424)),
            startY = cy - r,
            endY = cy + r
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Recessed matte inner ring
    drawCircle(
        color = Color(0xFF0A1626).copy(alpha = 0.76f),
        radius = r * 0.76f,
        center = Offset(cx, cy)
    )

    // Glowing LED team ring
    drawCircle(
        color = glow.copy(alpha = 0.92f),
        radius = r * 0.67f,
        center = Offset(cx, cy),
        style = Stroke(width = scale * 0.78f)
    )

    // Raised ergonomic center striker knob
    val knobR = r * 0.44f
    drawCircle(
        color = Color.Black.copy(alpha = 0.42f),
        radius = knobR * 1.08f,
        center = Offset(cx, cy + knobR * 0.18f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(IceWhite, primary, Color(0xFF0D1D33)),
            center = Offset(cx - knobR * 0.28f, cy - knobR * 0.30f),
            radius = knobR * 1.35f
        ),
        radius = knobR,
        center = Offset(cx, cy)
    )

    // Crisp rim specular crescent on top
    drawArc(
        color = Color.White.copy(alpha = 0.65f),
        startAngle = 210f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.9f, cy - r * 0.9f),
        size = Size(r * 1.8f, r * 1.8f),
        style = Stroke(width = scale * 0.38f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawParticles(
    snapshot: GameSnapshot,
    originX: Float,
    originY: Float,
    scale: Float
) {
    snapshot.particles.forEach { p ->
        val lifeFrac = (p.life / p.maxLife).coerceIn(0f, 1f)
        val cx = originX + p.x * scale
        val cy = originY + p.y * scale
        val sz = p.size * scale

        if (p.isConfetti) {
            rotate(degrees = p.rotation, pivot = Offset(cx, cy)) {
                drawRect(
                    color = p.color.copy(alpha = lifeFrac),
                    topLeft = Offset(cx - sz * 1.2f, cy - sz * 0.55f),
                    size = Size(sz * 2.4f, sz * 1.1f)
                )
            }
        } else if (p.isGlow && hypot(p.vx, p.vy) > 25f) {
            // Elongated spark streak along velocity vector!
            val tailLen = (hypot(p.vx, p.vy) * 0.035f).coerceIn(1.2f, 6f) * scale
            val inv = 1f / hypot(p.vx, p.vy).coerceAtLeast(1f)
            val tx = cx - p.vx * inv * tailLen
            val ty = cy - p.vy * inv * tailLen
            drawLine(
                color = p.color.copy(alpha = lifeFrac * 0.95f),
                start = Offset(tx, ty),
                end = Offset(cx, cy),
                strokeWidth = sz * 0.9f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = IceWhite.copy(alpha = lifeFrac * 0.8f),
                radius = sz * 0.45f,
                center = Offset(cx, cy)
            )
        } else {
            drawCircle(
                color = p.color.copy(alpha = lifeFrac),
                radius = sz * (0.4f + lifeFrac * 0.6f),
                center = Offset(cx, cy)
            )
        }
    }
}
