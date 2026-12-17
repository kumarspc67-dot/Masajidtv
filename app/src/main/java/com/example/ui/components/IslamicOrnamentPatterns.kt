package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.model.BackgroundGradientStyle
import com.example.data.model.IslamicOrnamentStyle
import com.example.data.model.OrnamentFrameStyle
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

internal fun buildBackdropBrush(
    top: Color,
    bottom: Color,
    style: BackgroundGradientStyle,
    size: Size
): Brush {
    if (size.width <= 0f || size.height <= 0f) {
        return Brush.verticalGradient(listOf(top, bottom))
    }
    return when (style) {
        BackgroundGradientStyle.VERTICAL -> Brush.verticalGradient(listOf(top, bottom))
        BackgroundGradientStyle.DIAGONAL -> Brush.linearGradient(
            colors = listOf(top, bottom),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        BackgroundGradientStyle.RADIAL_CENTER -> Brush.radialGradient(
            colors = listOf(top, bottom),
            center = Offset(size.width * 0.5f, size.height * 0.42f),
            radius = size.maxDimension * 0.72f
        )
        BackgroundGradientStyle.SOLID -> Brush.verticalGradient(listOf(top, top))
    }
}

internal fun DrawScope.drawBackdropOrnament(
    style: IslamicOrnamentStyle,
    color: Color,
    accentColor: Color,
    scale: Float,
    rotationDeg: Float = 0f
) {
    if (color.alpha <= 0.004f || size.width <= 1f || size.height <= 1f) return
    val baseStroke = (size.minDimension * 0.0028f).coerceIn(0.95.dp.toPx(), 2.2.dp.toPx())
    when (style) {
        IslamicOrnamentStyle.OCTAGRAM_CORNERS ->
            drawOctagramCornersPattern(color, accentColor, scale, baseStroke, rotationDeg)
        IslamicOrnamentStyle.MOROCCAN_ZELLIJ ->
            drawMoroccanZellijPattern(color, accentColor, scale, baseStroke)
        IslamicOrnamentStyle.OTTOMAN_ARCH ->
            drawOttomanArchPattern(color, accentColor, scale, baseStroke)
        IslamicOrnamentStyle.ARABESQUE_MANDALA ->
            drawArabesqueMandalaPattern(color, accentColor, scale, baseStroke, rotationDeg)
        IslamicOrnamentStyle.TRELLIS_LATTICE ->
            drawTrellisLatticePattern(color, accentColor, scale, baseStroke)
        IslamicOrnamentStyle.MINIMAL_FRAME ->
            drawMinimalFramePattern(color, accentColor, scale, baseStroke)
    }
}

private fun DrawScope.drawOctagramCornersPattern(
    color: Color,
    accentColor: Color,
    scale: Float,
    stroke: Float,
    rotationDeg: Float
) {
    val topRadius = size.minDimension * 0.14f * scale
    val bottomRadius = size.minDimension * 0.115f * scale
    val corners = listOf(
        Triple(Offset(size.width * 0.07f, size.height * 0.12f), topRadius, 1f),
        Triple(Offset(size.width * 0.93f, size.height * 0.12f), topRadius, 1f),
        Triple(Offset(size.width * 0.07f, size.height * 0.88f), bottomRadius, 0.75f),
        Triple(Offset(size.width * 0.93f, size.height * 0.88f), bottomRadius, 0.75f)
    )
    corners.forEachIndexed { idx, (center, radius, alphaFactor) ->
        val dir = if (idx % 2 == 0) 1f else -1f
        rotate(degrees = rotationDeg * dir, pivot = center) {
            drawIslamicStar(
                center = center,
                outerRadius = radius,
                points = 8,
                color = color.copy(alpha = color.alpha * alphaFactor),
                strokeWidth = stroke
            )
            drawCircle(
                color = accentColor.copy(alpha = color.alpha * 0.45f * alphaFactor),
                radius = radius * 0.18f,
                center = center,
                style = Stroke(width = stroke * 0.85f)
            )
        }
    }
    // Delicate outer framing line linking corners
    val inset = (size.minDimension * 0.03f).coerceIn(4.dp.toPx(), 18.dp.toPx())
    drawRoundRect(
        color = color.copy(alpha = color.alpha * 0.35f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(inset * 1.1f, inset * 1.1f),
        style = Stroke(width = stroke * 0.75f)
    )
}

private fun DrawScope.drawMoroccanZellijPattern(
    color: Color,
    accentColor: Color,
    scale: Float,
    stroke: Float
) {
    val cell = (size.minDimension * 0.28f * scale).coerceIn(22.dp.toPx(), 160.dp.toPx())
    val cols = (ceil(size.width / cell).toInt() + 1).coerceAtMost(28)
    val rows = (ceil(size.height / cell).toInt() + 1).coerceAtMost(28)
    val offsetX = (size.width - (cols - 1) * cell) * 0.5f
    val offsetY = (size.height - (rows - 1) * cell) * 0.5f
    val starRadius = cell * 0.34f
    val diamondRadius = cell * 0.18f
    val primaryColor = color.copy(alpha = color.alpha * 0.90f)
    val secondaryColor = accentColor.copy(alpha = color.alpha * 0.55f)
    val tileStroke = stroke * 0.88f

    for (r in 0..rows) {
        val cy = offsetY + (r - 0.5f) * cell
        for (c in 0..cols) {
            val cx = offsetX + (c - 0.5f) * cell
            val center = Offset(cx, cy)
            drawRubElHizbSimple(center, starRadius, primaryColor, tileStroke)
            drawCircle(
                color = secondaryColor,
                radius = starRadius * 0.12f,
                center = center
            )
            // Interlocking diamond at tile corner midpoint
            val mid = Offset(cx + cell * 0.5f, cy + cell * 0.5f)
            drawDiamond(mid, diamondRadius, primaryColor.copy(alpha = primaryColor.alpha * 0.65f), tileStroke)
        }
    }
}

private fun DrawScope.drawOttomanArchPattern(
    color: Color,
    accentColor: Color,
    scale: Float,
    stroke: Float
) {
    val cx = size.width * 0.5f
    val mainWidth = (size.width * 0.56f * (0.85f + scale * 0.15f)).coerceAtMost(size.width * 0.92f)
    val archTop = size.height * 0.08f
    val archBottom = size.height * 0.92f
    val springY = size.height * 0.36f

    // Main double pointed ogee arch
    drawPointedArch(
        centerX = cx,
        width = mainWidth,
        topY = archTop,
        springY = springY,
        bottomY = archBottom,
        color = color,
        strokeWidth = stroke * 1.3f
    )
    val innerGap = (size.minDimension * 0.03f).coerceIn(3.dp.toPx(), 16.dp.toPx())
    drawPointedArch(
        centerX = cx,
        width = (mainWidth - innerGap * 2f).coerceAtLeast(12f),
        topY = archTop + innerGap * 1.1f,
        springY = springY + innerGap * 0.5f,
        bottomY = archBottom,
        color = color.copy(alpha = color.alpha * 0.55f),
        strokeWidth = stroke * 0.85f
    )

    // Hanging finial & small star at apex
    val finialLen = (size.height * 0.10f).coerceIn(7.dp.toPx(), 44.dp.toPx())
    val finialEnd = Offset(cx, archTop + finialLen)
    drawLine(color = color.copy(alpha = color.alpha * 0.7f), start = Offset(cx, archTop), end = finialEnd, strokeWidth = stroke)
    drawDiamond(finialEnd, finialLen * 0.22f, accentColor.copy(alpha = color.alpha * 0.85f), stroke * 0.9f)

    // Side arcade niches on wider viewports
    if (size.width > size.height * 1.15f) {
        val sideWidth = (size.width - mainWidth) * 0.42f
        val sideTop = size.height * 0.22f
        val sideSpring = size.height * 0.44f
        if (sideWidth > 20f) {
            listOf(cx - mainWidth * 0.5f - sideWidth * 0.62f, cx + mainWidth * 0.5f + sideWidth * 0.62f).forEach { sx ->
                drawPointedArch(
                    centerX = sx,
                    width = sideWidth,
                    topY = sideTop,
                    springY = sideSpring,
                    bottomY = archBottom,
                    color = color.copy(alpha = color.alpha * 0.5f),
                    strokeWidth = stroke * 0.9f
                )
            }
        }
    }

    // Dado horizontal line near base
    drawLine(
        color = color.copy(alpha = color.alpha * 0.45f),
        start = Offset(size.width * 0.04f, archBottom),
        end = Offset(size.width * 0.96f, archBottom),
        strokeWidth = stroke
    )
}

private fun DrawScope.drawArabesqueMandalaPattern(
    color: Color,
    accentColor: Color,
    scale: Float,
    stroke: Float,
    rotationDeg: Float
) {
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val radius = size.minDimension * 0.46f * scale

    rotate(degrees = rotationDeg * 0.6f, pivot = center) {
        drawShamsaRosette(center, radius, color, accentColor, stroke * 1.05f)
    }

    if (size.width > size.height * 1.2f) {
        val sideRadius = radius * 0.52f
        val sideColor = color.copy(alpha = color.alpha * 0.55f)
        rotate(degrees = -rotationDeg * 0.8f, pivot = Offset(0f, center.y)) {
            drawShamsaRosette(Offset(0f, center.y), sideRadius, sideColor, accentColor.copy(alpha = color.alpha * 0.4f), stroke * 0.85f)
        }
        rotate(degrees = -rotationDeg * 0.8f, pivot = Offset(size.width, center.y)) {
            drawShamsaRosette(Offset(size.width, center.y), sideRadius, sideColor, accentColor.copy(alpha = color.alpha * 0.4f), stroke * 0.85f)
        }
    }
}

private fun DrawScope.drawTrellisLatticePattern(
    color: Color,
    accentColor: Color,
    scale: Float,
    stroke: Float
) {
    val step = (size.minDimension * 0.22f * scale).coerceIn(18.dp.toPx(), 128.dp.toPx())
    val cols = (ceil(size.width / step).toInt() + 1).coerceAtMost(32)
    val rows = (ceil(size.height / step).toInt() + 1).coerceAtMost(32)
    val startX = (size.width - cols * step) * 0.5f
    val startY = (size.height - rows * step) * 0.5f
    val lineColor = color.copy(alpha = color.alpha * 0.82f)
    val innerColor = color.copy(alpha = color.alpha * 0.48f)
    val nodeColor = accentColor.copy(alpha = color.alpha * 0.72f)
    val tileStroke = stroke * 0.88f

    for (r in 0..rows) {
        for (c in 0..cols) {
            val cx = startX + c * step + if (r % 2 == 0) 0f else step * 0.5f
            val cy = startY + r * step * 0.75f
            val center = Offset(cx, cy)
            drawDiamond(center, step * 0.46f, lineColor, tileStroke)
            drawDiamond(center, step * 0.28f, innerColor, tileStroke * 0.8f)
            drawCircle(color = nodeColor, radius = (step * 0.045f).coerceIn(1.2f, 3.5f), center = center)
        }
    }
}

private fun DrawScope.drawMinimalFramePattern(
    color: Color,
    accentColor: Color,
    scale: Float,
    stroke: Float
) {
    val outerInset = (size.minDimension * 0.055f * (1.2f - (scale - 1f) * 0.25f)).coerceIn(4.dp.toPx(), 24.dp.toPx())
    val gap = (size.minDimension * 0.024f).coerceIn(2.5.dp.toPx(), 10.dp.toPx())
    val cornerR = outerInset * 0.9f

    drawRoundRect(
        color = color.copy(alpha = color.alpha * 0.9f),
        topLeft = Offset(outerInset, outerInset),
        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
        cornerRadius = CornerRadius(cornerR, cornerR),
        style = Stroke(width = stroke * 1.15f)
    )
    val innerInset = outerInset + gap
    if (size.width > innerInset * 2.5f && size.height > innerInset * 2.5f) {
        drawRoundRect(
            color = color.copy(alpha = color.alpha * 0.42f),
            topLeft = Offset(innerInset, innerInset),
            size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
            cornerRadius = CornerRadius((cornerR - gap).coerceAtLeast(2f), (cornerR - gap).coerceAtLeast(2f)),
            style = Stroke(width = stroke * 0.75f)
        )
    }

    val dSize = (gap * 1.35f).coerceIn(3.dp.toPx(), 12.dp.toPx())
    val midPoints = listOf(
        Offset(size.width * 0.5f, outerInset),
        Offset(size.width * 0.5f, size.height - outerInset),
        Offset(outerInset, size.height * 0.5f),
        Offset(size.width - outerInset, size.height * 0.5f)
    )
    midPoints.forEach { pt ->
        drawDiamond(pt, dSize, accentColor.copy(alpha = color.alpha * 0.95f), stroke)
    }
}

internal fun DrawScope.drawMihrabFrameOrnament(
    frameStyle: OrnamentFrameStyle,
    ornamentColor: Color,
    accentColor: Color
) {
    val stroke = (size.minDimension * 0.008f).coerceIn(0.95.dp.toPx(), 2.dp.toPx())
    val margin = (size.minDimension * 0.06f).coerceIn(4.dp.toPx(), 14.dp.toPx())

    when (frameStyle) {
        OrnamentFrameStyle.MIHRAB_ARCH -> {
            val archColor = ornamentColor.copy(alpha = 0.38f)
            val cx = size.width * 0.5f
            val archWidth = (size.width * 0.32f).coerceAtMost(240.dp.toPx())
            val archDepth = (size.height * 0.16f).coerceIn(6.dp.toPx(), 28.dp.toPx())
            val archPath = Path().apply {
                moveTo(cx - archWidth * 0.5f, 0f)
                quadraticTo(cx - archWidth * 0.22f, archDepth * 0.78f, cx, archDepth)
                quadraticTo(cx + archWidth * 0.22f, archDepth * 0.78f, cx + archWidth * 0.5f, 0f)
            }
            drawPath(archPath, color = archColor, style = Stroke(width = stroke * 1.05f))

            val bLen = (size.minDimension * 0.11f).coerceIn(6.dp.toPx(), 22.dp.toPx())
            val bColor = ornamentColor.copy(alpha = 0.55f)
            drawLine(bColor, Offset(margin, margin), Offset(margin + bLen, margin), stroke * 1.2f)
            drawLine(bColor, Offset(margin, margin), Offset(margin, margin + bLen), stroke * 1.2f)
            drawLine(bColor, Offset(size.width - margin, margin), Offset(size.width - margin - bLen, margin), stroke * 1.2f)
            drawLine(bColor, Offset(size.width - margin, margin), Offset(size.width - margin, margin + bLen), stroke * 1.2f)
            drawLine(bColor, Offset(margin, size.height - margin), Offset(margin + bLen, size.height - margin), stroke * 1.2f)
            drawLine(bColor, Offset(margin, size.height - margin), Offset(margin, size.height - margin - bLen), stroke * 1.2f)
            drawLine(bColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin - bLen, size.height - margin), stroke * 1.2f)
            drawLine(bColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin, size.height - margin - bLen), stroke * 1.2f)
        }
        OrnamentFrameStyle.DOUBLE_GOLD_BORDER -> {
            if (size.width > margin * 3f && size.height > margin * 3f) {
                val cornerR = (size.minDimension * 0.09f).coerceIn(5.dp.toPx(), 18.dp.toPx())
                drawRoundRect(
                    color = ornamentColor.copy(alpha = 0.45f),
                    topLeft = Offset(margin, margin),
                    size = Size(size.width - margin * 2f, size.height - margin * 2f),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                    style = Stroke(width = stroke * 0.9f)
                )
                val d = (margin * 0.48f).coerceIn(2.5.dp.toPx(), 6.dp.toPx())
                val dColor = accentColor.copy(alpha = 0.70f)
                drawDiamond(Offset(size.width * 0.5f, margin), d, dColor, stroke)
                drawDiamond(Offset(size.width * 0.5f, size.height - margin), d, dColor, stroke)
            }
        }
        OrnamentFrameStyle.CORNER_MEDALLION -> {
            val r = (size.minDimension * 0.09f).coerceIn(5.dp.toPx(), 18.dp.toPx())
            val inset = margin + r * 0.65f
            val cColor = ornamentColor.copy(alpha = 0.52f)
            listOf(
                Offset(inset, inset),
                Offset(size.width - inset, inset),
                Offset(inset, size.height - inset),
                Offset(size.width - inset, size.height - inset)
            ).forEach { pt ->
                drawRubElHizbSimple(pt, r, cColor, stroke * 0.9f)
            }
        }
        OrnamentFrameStyle.CLEAN_MODERN -> {
            val barHalf = (size.width * 0.12f).coerceAtMost(72f.dp.toPx())
            drawLine(
                color = accentColor.copy(alpha = 0.45f),
                start = Offset(size.width * 0.5f - barHalf, stroke * 2f),
                end = Offset(size.width * 0.5f + barHalf, stroke * 2f),
                strokeWidth = stroke * 1.4f
            )
        }
    }
}

private fun DrawScope.drawPointedArch(
    centerX: Float,
    width: Float,
    topY: Float,
    springY: Float,
    bottomY: Float,
    color: Color,
    strokeWidth: Float
) {
    val halfW = width * 0.5f
    val path = Path().apply {
        moveTo(centerX - halfW, bottomY)
        lineTo(centerX - halfW, springY)
        cubicTo(
            centerX - halfW, springY - (springY - topY) * 0.62f,
            centerX - halfW * 0.24f, topY + (springY - topY) * 0.22f,
            centerX, topY
        )
        cubicTo(
            centerX + halfW * 0.24f, topY + (springY - topY) * 0.22f,
            centerX + halfW, springY - (springY - topY) * 0.62f,
            centerX + halfW, springY
        )
        lineTo(centerX + halfW, bottomY)
    }
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawShamsaRosette(
    center: Offset,
    radius: Float,
    color: Color,
    accentColor: Color,
    strokeWidth: Float
) {
    drawCircle(color = color.copy(alpha = color.alpha * 0.45f), radius = radius, center = center, style = Stroke(strokeWidth * 0.85f))
    drawCircle(color = color.copy(alpha = color.alpha * 0.30f), radius = radius * 0.72f, center = center, style = Stroke(strokeWidth * 0.75f))
    drawIslamicStar(center, radius * 0.96f, points = 12, color = color, strokeWidth = strokeWidth)
    drawIslamicStar(center, radius * 0.56f, points = 12, color = accentColor.copy(alpha = color.alpha * 0.72f), strokeWidth = strokeWidth * 0.85f)
    // 12 petal radial spokes
    for (i in 0 until 12) {
        val angle = (i * 30.0) * Math.PI / 180.0
        val start = Offset(center.x + (radius * 0.20f * cos(angle)).toFloat(), center.y + (radius * 0.20f * sin(angle)).toFloat())
        val end = Offset(center.x + (radius * 0.96f * cos(angle)).toFloat(), center.y + (radius * 0.96f * sin(angle)).toFloat())
        drawLine(color = color.copy(alpha = color.alpha * 0.32f), start = start, end = end, strokeWidth = strokeWidth * 0.65f)
    }
    drawCircle(color = color.copy(alpha = color.alpha * 0.6f), radius = radius * 0.18f, center = center, style = Stroke(strokeWidth * 0.9f))
}

private fun DrawScope.drawRubElHizbSimple(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val half = radius * 0.72f
    drawRect(
        color = color,
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(half * 2f, half * 2f),
        style = Stroke(width = strokeWidth)
    )
    drawDiamond(center, radius, color, strokeWidth)
}

private fun DrawScope.drawDiamond(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawIslamicStar(
    center: Offset,
    outerRadius: Float,
    points: Int,
    color: Color,
    strokeWidth: Float
) {
    val total = points * 2
    val innerRadius = outerRadius * if (points >= 12) 0.64f else 0.58f
    val path = Path()
    for (i in 0 until total) {
        val angle = (i * (360.0 / total)) * Math.PI / 180.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
    if (points == 8) {
        drawRubElHizbSimple(center, outerRadius * 0.88f, color.copy(alpha = color.alpha * 0.8f), strokeWidth * 0.85f)
    }
}
