package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * Draws a crisp technical joinery elevation diagram (prozor / vrata / klizna stijena)
 * with frame color, roller shutter box, glass fill, opening direction triangles/arrows,
 * handle position, sill bar, and optional millimeter dimension callouts.
 */
@Composable
fun WindowSchematicCanvas(
    elementType: String,
    openingDirection: String,
    colorDecor: String,
    widthMm: Int,
    heightMm: Int,
    workingWidthMm: Int,
    workingHeightMm: Int,
    hasShutter: Boolean,
    hasGrilje: Boolean = false,
    griljaKind: String = "Prozorska",
    griljaWings: String = "Jednokrilna",
    hasMosquitoNet: Boolean,
    mosquitoNetType: String = "Rolo",
    mosquitoNetWings: String = "Jednokrilna",
    hasSill: Boolean,
    handlePosition: String = "Na sredini",
    hasPodstok: Boolean = false,
    extTopMm: Int = 0,
    extBottomMm: Int = 0,
    extLeftMm: Int = 0,
    extRightMm: Int = 0,
    shutterType: String = "NONE", // "NADPROZORSKA", "PREDPROZORSKA", "NONE"
    shutterDrive: String = "Ručni pogon",
    showDimensions: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val dimensionColor = MaterialTheme.colorScheme.primary
    val subtleText = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(if (showDimensions) 10.dp else 6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topDimPad = if (showDimensions) 22.dp.toPx() else 2.dp.toPx()
            val rightDimPad = if (showDimensions) 34.dp.toPx() else 2.dp.toPx()
            val bottomPad = if (showDimensions) 14.dp.toPx() else 3.dp.toPx()
            val leftPad = 6.dp.toPx()

            val availW = max(24f, size.width - leftPad - rightDimPad)
            val availH = max(24f, size.height - topDimPad - bottomPad)

            val aspect = if (widthMm > 0 && heightMm > 0) {
                (widthMm.toFloat() / heightMm.toFloat()).coerceIn(0.45f, 2.3f)
            } else {
                1.0f
            }

            val drawW: Float
            val drawH: Float
            if (availW / availH > aspect) {
                drawH = availH
                drawW = availH * aspect
            } else {
                drawW = availW
                drawH = availW / aspect
            }

            val startX = leftPad + (availW - drawW) / 2f
            val startY = topDimPad + (availH - drawH) / 2f

            val frameColor = frameColorForDecor(colorDecor)
            val frameStroke = if (showDimensions) 3.dp.toPx() else 1.8.dp.toPx()
            val effectiveShutterType = when {
                shutterType != "NONE" -> shutterType
                hasShutter -> "NADPROZORSKA"
                else -> "NONE"
            }
            val isNadprozorska = effectiveShutterType == "NADPROZORSKA"
            val isPredprozorska = effectiveShutterType == "PREDPROZORSKA"
            val shutterH = if (isNadprozorska) (drawH * 0.16f).coerceAtLeast(10.dp.toPx()) else 0f
            val windowY = startY + shutterH
            val windowH = (drawH - shutterH).coerceAtLeast(16f)

            // Subtle blueprint grid in full preview mode
            if (showDimensions) {
                val step = 16.dp.toPx()
                val gridCol = dimensionColor.copy(alpha = 0.06f)
                var gx = 0f
                while (gx < size.width) {
                    drawLine(gridCol, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += step
                }
                var gy = 0f
                while (gy < size.height) {
                    drawLine(gridCol, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += step
                }
            }

            // Nadprozorska roleta box (above window frame, 185 mm)
            if (isNadprozorska) {
                drawRect(
                    color = frameColor,
                    topLeft = Offset(startX, startY),
                    size = Size(drawW, shutterH)
                )
                drawRect(
                    color = Color(0xFF1F2A36),
                    topLeft = Offset(startX, startY),
                    size = Size(drawW, shutterH),
                    style = Stroke(width = frameStroke * 0.65f)
                )
                val slats = 3
                for (i in 1..slats) {
                    val sy = startY + (shutterH * i / (slats + 1))
                    drawLine(
                        color = Color(0xFF1F2A36).copy(alpha = 0.35f),
                        start = Offset(startX + 4f, sy),
                        end = Offset(startX + drawW - 4f, sy),
                        strokeWidth = 1.2f
                    )
                }
                if (showDimensions) {
                    val motorTag = if (shutterDrive.contains("motor", true)) " • M" else ""
                    val boxPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.rgb(21, 75, 125)
                        textSize = 9.dp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "185 mm$motorTag",
                        startX + drawW / 2f,
                        startY + shutterH / 2f + 3.dp.toPx(),
                        boxPaint
                    )
                }
            }

            // Outer frame
            drawRect(
                color = frameColor,
                topLeft = Offset(startX, windowY),
                size = Size(drawW, windowH)
            )
            drawRect(
                color = Color(0xFF1E2936),
                topLeft = Offset(startX, windowY),
                size = Size(drawW, windowH),
                style = Stroke(width = frameStroke * 0.6f)
            )

            // Inner frame padding
            val inset = min(drawW, windowH) * 0.075f
            val glassX = startX + inset
            val glassY = windowY + inset
            val glassW = (drawW - inset * 2f).coerceAtLeast(8f)
            val glassH = (windowH - inset * 2f).coerceAtLeast(8f)

            val isDouble = elementType.contains("Dvokrilni", ignoreCase = true)
            val isSliding = elementType.contains("Klizna", ignoreCase = true)
            val isFixed = elementType.contains("Fiksna", ignoreCase = true) || openingDirection == "Fiksno"
            val isEntranceDoor = elementType.contains("Ulazna", ignoreCase = true)
            val isBalconyDoor = elementType.contains("Balkonska", ignoreCase = true)
            val isGriljaElement = elementType.contains("Grilja", ignoreCase = true)

            if (isGriljaElement) {
                val wingCount = com.example.data.JoineryOptions.griljaWingCount(griljaWings)
                val isBalconyGrilja = griljaKind.equals("Balkonska", ignoreCase = true)
                val louverBg = when {
                    colorDecor.contains("Antracit", true) -> Color(0xFF475569)
                    colorDecor.contains("Zlatni", true) -> Color(0xFFA66E32)
                    colorDecor.contains("Orah", true) -> Color(0xFF5D3A1A)
                    colorDecor.contains("Bijela", true) -> Color(0xFFDDE5EE)
                    else -> Color(0xFF2E5C45)
                }
                val slatColor = if (colorDecor.contains("Bijela", true)) Color(0xFF64748B).copy(alpha = 0.55f)
                else Color.White.copy(alpha = 0.42f)
                val leafGap = if (wingCount > 1) (if (showDimensions) 2.5.dp.toPx() else 1.4.dp.toPx()) else 0f
                val leafW = (glassW - leafGap * (wingCount - 1)) / wingCount
                val slatStep = if (showDimensions) 7.dp.toPx() else 4.5.dp.toPx()

                for (i in 0 until wingCount) {
                    val lx = glassX + i * (leafW + leafGap)
                    drawRect(
                        color = louverBg,
                        topLeft = Offset(lx, glassY),
                        size = Size(leafW, glassH)
                    )
                    var sy = glassY + slatStep
                    while (sy < glassY + glassH - 2f) {
                        drawLine(
                            color = slatColor,
                            start = Offset(lx + 1.5f, sy),
                            end = Offset(lx + leafW - 1.5f, sy),
                            strokeWidth = if (showDimensions) 1.1.dp.toPx() else 0.75f
                        )
                        sy += slatStep
                    }
                    if (isBalconyGrilja) {
                        val safeH = workingHeightMm.coerceAtLeast(1000).toFloat()
                        val ratioFromBottom = (com.example.data.JoineryOptions.BALCONY_GRILJA_RAIL_HEIGHT_MM / safeH)
                            .coerceIn(0.20f, 0.70f)
                        val railY = glassY + glassH - glassH * ratioFromBottom
                        val railH = if (showDimensions) 5.dp.toPx() else 2.5.dp.toPx()
                        drawRect(
                            color = frameColor,
                            topLeft = Offset(lx, railY - railH / 2f),
                            size = Size(leafW, railH)
                        )
                        drawLine(
                            color = Color(0xFF1E2936).copy(alpha = 0.75f),
                            start = Offset(lx, railY - railH / 2f),
                            end = Offset(lx + leafW, railY - railH / 2f),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = Color(0xFF1E2936).copy(alpha = 0.75f),
                            start = Offset(lx, railY + railH / 2f),
                            end = Offset(lx + leafW, railY + railH / 2f),
                            strokeWidth = 1f
                        )
                    }
                    drawRect(
                        color = Color(0xFF1E2936).copy(alpha = 0.85f),
                        topLeft = Offset(lx, glassY),
                        size = Size(leafW, glassH),
                        style = Stroke(width = if (showDimensions) 1.4.dp.toPx() else 0.9.dp.toPx())
                    )
                }
                // Handle on the active grilja leaf (Desno opening -> handle on LEFT side of the leaf; Lijevo -> RIGHT side)
                val (griljaSide, _) = com.example.data.JoineryOptions.parseOpening(openingDirection)
                if (!isFixed && (griljaSide == "Desno" || griljaSide == "Lijevo")) {
                    val activeIdx = when {
                        wingCount == 1 -> 0
                        griljaSide == "Desno" -> wingCount - 1
                        else -> 0
                    }
                    val activeLx = glassX + activeIdx * (leafW + leafGap)
                    val isLowered = handlePosition.contains("300", ignoreCase = true) ||
                        handlePosition.contains("Spušten", ignoreCase = true)
                    val handleY = if (isLowered) {
                        val ratioFromBottom = (300f / workingHeightMm.coerceAtLeast(500).toFloat()).coerceIn(0.18f, 0.38f)
                        glassY + glassH - glassH * ratioFromBottom
                    } else {
                        glassY + glassH / 2f
                    }
                    val hW = if (showDimensions) 6.5.dp.toPx() else 3.8.dp.toPx()
                    val hH = (glassH * 0.22f).coerceAtLeast(if (showDimensions) 18.dp.toPx() else 10.dp.toPx())
                    val insetH = if (showDimensions) 2.5.dp.toPx() else 1.2.dp.toPx()
                    val hX = if (griljaSide == "Desno") {
                        activeLx + insetH
                    } else {
                        activeLx + leafW - insetH - hW
                    }
                    drawVerticalJoineryHandle(
                        topLeft = Offset(hX, handleY - hH / 2f),
                        width = hW,
                        height = hH,
                        fillColor = Color(0xFFD96B00),
                        isDetailed = showDimensions
                    )
                }
                if (isBalconyGrilja && showDimensions) {
                    val safeH = workingHeightMm.coerceAtLeast(1000).toFloat()
                    val ratioFromBottom = (com.example.data.JoineryOptions.BALCONY_GRILJA_RAIL_HEIGHT_MM / safeH)
                        .coerceIn(0.20f, 0.70f)
                    val railY = glassY + glassH - glassH * ratioFromBottom
                    val bottomY = glassY + glassH
                    val orange = Color(0xFFD96B00)
                    val markerX = glassX + 10.dp.toPx()
                    drawLine(orange, Offset(markerX, railY), Offset(markerX, bottomY), 1.3.dp.toPx())
                    drawLine(orange, Offset(markerX - 3.dp.toPx(), railY), Offset(markerX + 3.dp.toPx(), railY), 1.3.dp.toPx())
                    drawLine(orange, Offset(markerX - 3.dp.toPx(), bottomY), Offset(markerX + 3.dp.toPx(), bottomY), 1.3.dp.toPx())
                    val rp = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.rgb(217, 107, 0)
                        textSize = 9.dp.toPx()
                        typeface = android.graphics.Typeface.create(
                            android.graphics.Typeface.MONOSPACE,
                            android.graphics.Typeface.BOLD
                        )
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "800",
                        markerX + 4.dp.toPx(),
                        (railY + bottomY) / 2f + 3.dp.toPx(),
                        rp
                    )
                }
                if (showDimensions) {
                    val gp = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 8.dp.toPx()
                        typeface = android.graphics.Typeface.create(
                            android.graphics.Typeface.SANS_SERIF,
                            android.graphics.Typeface.BOLD
                        )
                    }
                    val tag = if (isBalconyGrilja) "BALK. ${wingCount}K • 800" else "PROZ. ${wingCount}K"
                    val tw = gp.measureText(tag) + 8.dp.toPx()
                    val th = 13.dp.toPx()
                    val bx = startX + 4.dp.toPx()
                    val by = windowY + windowH - th - 4.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFF1E2936).copy(alpha = 0.82f),
                        topLeft = Offset(bx, by),
                        size = Size(tw, th),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    gp.color = android.graphics.Color.WHITE
                    drawContext.canvas.nativeCanvas.drawText(
                        tag,
                        bx + 4.dp.toPx(),
                        by + th - 3.5.dp.toPx(),
                        gp
                    )
                }
            } else if (isDouble || isSliding) {
                val halfW = (glassW - inset * 0.7f) / 2f
                val leftPane = Offset(glassX, glassY)
                val rightPane = Offset(glassX + halfW + inset * 0.7f, glassY)
                val paneSize = Size(halfW, glassH)

                drawGlassPane(
                    leftPane,
                    paneSize,
                    isFixed = false,
                    hasMosquitoNet = hasMosquitoNet,
                    mosquitoNetType = mosquitoNetType,
                    isDoorPanel = false
                )
                drawGlassPane(
                    rightPane,
                    paneSize,
                    isFixed = false,
                    hasMosquitoNet = hasMosquitoNet,
                    mosquitoNetType = mosquitoNetType,
                    isDoorPanel = false
                )

                val (openSide, mech) = com.example.data.JoineryOptions.parseOpening(openingDirection)
                if (isSliding) {
                    drawSlidingArrow(leftPane, paneSize, pointRight = true, lineColor = dimensionColor)
                    drawSlidingArrow(rightPane, paneSize, pointRight = false, lineColor = dimensionColor)
                } else {
                    // Dvokrilni: active/main sash defaults to Desno (Otklopno zaokretni or Zaokretni),
                    // passive sash is always Zaokretni with NO handle.
                    val mainIsLeft = openSide == "Lijevo"
                    val mainMech = if (mech == "Zaokretni") "Zaokretni" else "Otklopno zaokretni"
                    val leftDir = if (mainIsLeft) "Lijevo - $mainMech" else "Lijevo - Zaokretni"
                    val rightDir = if (mainIsLeft) "Desno - Zaokretni" else "Desno - $mainMech"

                    drawOpeningSymbols(
                        paneTopLeft = leftPane,
                        paneSize = paneSize,
                        direction = leftDir,
                        lineColor = dimensionColor,
                        showHandle = mainIsLeft,
                        handlePosition = handlePosition,
                        workingHeightMm = workingHeightMm,
                        showHandleCallout = showDimensions && mainIsLeft,
                        isDetailed = showDimensions
                    )
                    drawOpeningSymbols(
                        paneTopLeft = rightPane,
                        paneSize = paneSize,
                        direction = rightDir,
                        lineColor = dimensionColor,
                        showHandle = !mainIsLeft,
                        handlePosition = handlePosition,
                        workingHeightMm = workingHeightMm,
                        showHandleCallout = showDimensions && !mainIsLeft,
                        isDetailed = showDimensions
                    )
                }
            } else {
                drawGlassPane(
                    topLeft = Offset(glassX, glassY),
                    paneSize = Size(glassW, glassH),
                    isFixed = isFixed,
                    hasMosquitoNet = hasMosquitoNet,
                    mosquitoNetType = mosquitoNetType,
                    isDoorPanel = isEntranceDoor
                )

                if (isBalconyDoor) {
                    val transomY = glassY + glassH * 0.68f
                    drawLine(
                        color = frameColor,
                        start = Offset(glassX, transomY),
                        end = Offset(glassX + glassW, transomY),
                        strokeWidth = inset * 0.85f
                    )
                    drawLine(
                        color = Color(0xFF1E2936),
                        start = Offset(glassX, transomY),
                        end = Offset(glassX + glassW, transomY),
                        strokeWidth = 1.4f
                    )
                }

                if (isEntranceDoor) {
                    val midY = glassY + glassH * 0.56f
                    drawRect(
                        color = frameColor.copy(alpha = 0.92f),
                        topLeft = Offset(glassX + 2f, midY),
                        size = Size(glassW - 4f, glassH - (midY - glassY) - 2f)
                    )
                    drawRect(
                        color = Color(0xFF1E2936).copy(alpha = 0.45f),
                        topLeft = Offset(glassX + glassW * 0.14f, midY + glassH * 0.06f),
                        size = Size(glassW * 0.72f, glassH * 0.31f),
                        style = Stroke(width = 1.5f)
                    )
                }

                if (!isFixed) {
                    drawOpeningSymbols(
                        paneTopLeft = Offset(glassX, glassY),
                        paneSize = Size(glassW, glassH),
                        direction = openingDirection,
                        lineColor = dimensionColor,
                        showHandle = true,
                        handlePosition = handlePosition,
                        workingHeightMm = workingHeightMm,
                        showHandleCallout = showDimensions,
                        isDetailed = showDimensions
                    )
                } else {
                    drawFixedCross(Offset(glassX, glassY), Size(glassW, glassH), subtleText)
                }
            }

            // Predprozorska roleta box (front-mounted overlapping upper frame face)
            if (isPredprozorska) {
                val frontH = (windowH * 0.16f).coerceAtLeast(9.dp.toPx())
                drawRect(
                    color = Color(0xFF455A64).copy(alpha = 0.88f),
                    topLeft = Offset(startX - 1.dp.toPx(), windowY + 1.dp.toPx()),
                    size = Size(drawW + 2.dp.toPx(), frontH)
                )
                drawRect(
                    color = Color(0xFF1E2936),
                    topLeft = Offset(startX - 1.dp.toPx(), windowY + 1.dp.toPx()),
                    size = Size(drawW + 2.dp.toPx(), frontH),
                    style = Stroke(width = 1.dp.toPx())
                )
                if (showDimensions) {
                    val motorTag = if (shutterDrive.contains("motor", true)) " • M" else ""
                    val fp = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.WHITE
                        textSize = 8.5.dp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "PREDPROZ.$motorTag",
                        startX + drawW / 2f,
                        windowY + 1.dp.toPx() + frontH / 2f + 3.dp.toPx(),
                        fp
                    )
                }
            }

            // Grilje (exterior hinged louvered shutters flanking the frame)
            if (hasGrilje) {
                val flapW = (if (showDimensions) 10.dp.toPx() else 5.dp.toPx()).coerceAtMost(drawW * 0.22f)
                val gap = if (showDimensions) 1.5.dp.toPx() else 0.8.dp.toPx()
                val shutterColor = Color(0xFF2E5C45)
                val leftFlapX = startX - gap - flapW
                val rightFlapX = startX + drawW + gap
                listOf(leftFlapX, rightFlapX).forEach { fx ->
                    drawRect(
                        color = shutterColor,
                        topLeft = Offset(fx, windowY),
                        size = Size(flapW, windowH)
                    )
                    drawRect(
                        color = Color(0xFF1E2936),
                        topLeft = Offset(fx, windowY),
                        size = Size(flapW, windowH),
                        style = Stroke(width = if (showDimensions) 1.2.dp.toPx() else 0.7.dp.toPx())
                    )
                    val slatStep = if (showDimensions) 6.dp.toPx() else 4.dp.toPx()
                    var sy = windowY + slatStep
                    while (sy < windowY + windowH - 2f) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(fx + 1.5f, sy),
                            end = Offset(fx + flapW - 1.5f, sy),
                            strokeWidth = if (showDimensions) 1.dp.toPx() else 0.7f
                        )
                        sy += slatStep
                    }
                }
                if (showDimensions) {
                    val gp = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 8.dp.toPx()
                        typeface = android.graphics.Typeface.create(
                            android.graphics.Typeface.SANS_SERIF,
                            android.graphics.Typeface.BOLD
                        )
                    }
                    val label = "GRILJE"
                    val tw = gp.measureText(label) + 8.dp.toPx()
                    val th = 13.dp.toPx()
                    val bx = startX + drawW - tw - 4.dp.toPx()
                    val by = windowY + windowH - th - 4.dp.toPx()
                    drawRoundRect(
                        color = shutterColor.copy(alpha = 0.9f),
                        topLeft = Offset(bx, by),
                        size = Size(tw, th),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    gp.color = android.graphics.Color.WHITE
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        bx + 4.dp.toPx(),
                        by + th - 3.5.dp.toPx(),
                        gp
                    )
                }
            }

            // Mosquito net badge in full preview mode
            if (hasMosquitoNet && showDimensions) {
                val isSlidingNet = mosquitoNetType.equals("Klizna komarica", ignoreCase = true)
                val badgeText = when {
                    isSlidingNet && mosquitoNetWings.equals("Dvokrilna", ignoreCase = true) -> "KOM: KLIZNA 2K"
                    isSlidingNet -> "KOM: KLIZNA 1K"
                    mosquitoNetType.equals("Plisse", ignoreCase = true) -> "KOM: PLISSE"
                    else -> "KOM: ROLO"
                }
                val bp = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textSize = 8.dp.toPx()
                    typeface = android.graphics.Typeface.create(
                        android.graphics.Typeface.SANS_SERIF,
                        android.graphics.Typeface.BOLD
                    )
                }
                val tw = bp.measureText(badgeText) + 8.dp.toPx()
                val th = 13.dp.toPx()
                val bx = startX + 4.dp.toPx()
                val by = windowY + windowH - th - 4.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF1E2936).copy(alpha = 0.78f),
                    topLeft = Offset(bx, by),
                    size = Size(tw, th),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                bp.color = android.graphics.Color.WHITE
                drawContext.canvas.nativeCanvas.drawText(
                    badgeText,
                    bx + 4.dp.toPx(),
                    by + th - 3.5.dp.toPx(),
                    bp
                )
            }

            // Frame extenders (proširivači) around the outer frame
            val extBand = if (showDimensions) 4.dp.toPx() else 2.2.dp.toPx()
            val extColor = Color(0xFFD96B00).copy(alpha = 0.72f)
            if (extTopMm > 0) {
                drawRect(extColor, Offset(startX, windowY - extBand), Size(drawW, extBand))
            }
            if (extBottomMm > 0) {
                drawRect(extColor, Offset(startX, windowY + windowH), Size(drawW, extBand))
            }
            if (extLeftMm > 0) {
                drawRect(extColor, Offset(startX - extBand, windowY), Size(extBand, windowH))
            }
            if (extRightMm > 0) {
                drawRect(extColor, Offset(startX + drawW, windowY), Size(extBand, windowH))
            }

            val bottomOffsetAfterExt = if (extBottomMm > 0) extBand else 0f

            // Podštok bar beneath the frame
            if (hasPodstok) {
                val podH = if (showDimensions) 5.5.dp.toPx() else 3.dp.toPx()
                val podY = windowY + windowH + bottomOffsetAfterExt
                drawRect(
                    color = Color(0xFF5D4037),
                    topLeft = Offset(startX, podY),
                    size = Size(drawW, podH)
                )
                drawRect(
                    color = Color(0xFF1E2936),
                    topLeft = Offset(startX, podY),
                    size = Size(drawW, podH),
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }

            // Window sill at bottom
            if (hasSill) {
                val sillH = if (showDimensions) 4.dp.toPx() else 2.5.dp.toPx()
                val overhang = if (showDimensions) 4.dp.toPx() else 2.dp.toPx()
                val extraPod = if (hasPodstok) (if (showDimensions) 5.5.dp.toPx() else 3.dp.toPx()) else 0f
                drawRect(
                    color = Color(0xFF455A64),
                    topLeft = Offset(startX - overhang, windowY + windowH + bottomOffsetAfterExt + extraPod),
                    size = Size(drawW + overhang * 2f, sillH)
                )
            }

            // Dimension lines & labels
            if (showDimensions) {
                val dimStroke = 1.2.dp.toPx()
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.rgb(21, 75, 125)
                    textSize = 11.dp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.create(
                        android.graphics.Typeface.MONOSPACE,
                        android.graphics.Typeface.BOLD
                    )
                }

                // Top width callout
                val dimY = startY - 8.dp.toPx()
                drawLine(dimensionColor, Offset(startX, dimY), Offset(startX + drawW, dimY), dimStroke)
                drawLine(dimensionColor, Offset(startX, dimY - 4.dp.toPx()), Offset(startX, dimY + 4.dp.toPx()), dimStroke)
                drawLine(dimensionColor, Offset(startX + drawW, dimY - 4.dp.toPx()), Offset(startX + drawW, dimY + 4.dp.toPx()), dimStroke)
                drawContext.canvas.nativeCanvas.drawText(
                    "$workingWidthMm mm",
                    startX + drawW / 2f,
                    dimY - 3.dp.toPx(),
                    textPaint
                )

                // Right height callout
                val dimX = startX + drawW + 10.dp.toPx()
                drawLine(dimensionColor, Offset(dimX, startY), Offset(dimX, startY + drawH), dimStroke)
                drawLine(dimensionColor, Offset(dimX - 4.dp.toPx(), startY), Offset(dimX + 4.dp.toPx(), startY), dimStroke)
                drawLine(dimensionColor, Offset(dimX - 4.dp.toPx(), startY + drawH), Offset(dimX + 4.dp.toPx(), startY + drawH), dimStroke)

                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.rotate(90f, dimX + 12.dp.toPx(), startY + drawH / 2f)
                drawContext.canvas.nativeCanvas.drawText(
                    "$workingHeightMm mm",
                    dimX + 12.dp.toPx(),
                    startY + drawH / 2f + 4.dp.toPx(),
                    textPaint
                )
                drawContext.canvas.nativeCanvas.restore()
            }
        }
    }
}

private fun frameColorForDecor(decor: String): Color = when {
    decor.contains("Antracit", ignoreCase = true) -> Color(0xFF3E4650)
    decor.contains("Zlatni hrast", ignoreCase = true) -> Color(0xFFB57C3C)
    decor.contains("Orah", ignoreCase = true) -> Color(0xFF6B4423)
    decor.contains("Ostalo", ignoreCase = true) -> Color(0xFF7D8C9B)
    else -> Color(0xFFF7F9FC) // Bijela
}

private fun DrawScope.drawGlassPane(
    topLeft: Offset,
    paneSize: Size,
    isFixed: Boolean,
    hasMosquitoNet: Boolean,
    mosquitoNetType: String = "Rolo",
    isDoorPanel: Boolean
) {
    val brush = Brush.linearGradient(
        colors = listOf(Color(0xFFCFE6F7), Color(0xFFEBF5FC), Color(0xFFB7D9F2)),
        start = topLeft,
        end = Offset(topLeft.x + paneSize.width, topLeft.y + paneSize.height)
    )
    drawRect(brush = brush, topLeft = topLeft, size = paneSize)

    // Diagonal glass reflection
    if (!isDoorPanel) {
        val reflPath = Path().apply {
            moveTo(topLeft.x + paneSize.width * 0.12f, topLeft.y + paneSize.height * 0.85f)
            lineTo(topLeft.x + paneSize.width * 0.55f, topLeft.y + paneSize.height * 0.15f)
            lineTo(topLeft.x + paneSize.width * 0.72f, topLeft.y + paneSize.height * 0.15f)
            lineTo(topLeft.x + paneSize.width * 0.29f, topLeft.y + paneSize.height * 0.85f)
            close()
        }
        drawPath(reflPath, color = Color.White.copy(alpha = 0.45f))
    }

    // Mosquito net hatch based on selected type
    if (hasMosquitoNet) {
        val meshColor = Color(0xFF334155).copy(alpha = 0.22f)
        if (mosquitoNetType.equals("Plisse", ignoreCase = true)) {
            val pleatStep = 7.dp.toPx()
            var px = topLeft.x + pleatStep
            var alt = false
            while (px < topLeft.x + paneSize.width) {
                drawLine(
                    meshColor.copy(alpha = if (alt) 0.28f else 0.14f),
                    Offset(px, topLeft.y),
                    Offset(px, topLeft.y + paneSize.height),
                    if (alt) 1.2f else 0.7f
                )
                px += pleatStep
                alt = !alt
            }
        } else {
            val meshStep = 6.dp.toPx()
            var mx = topLeft.x + meshStep
            while (mx < topLeft.x + paneSize.width) {
                drawLine(meshColor, Offset(mx, topLeft.y), Offset(mx, topLeft.y + paneSize.height), 0.7f)
                mx += meshStep
            }
            var my = topLeft.y + meshStep
            while (my < topLeft.y + paneSize.height) {
                drawLine(meshColor, Offset(topLeft.x, my), Offset(topLeft.x + paneSize.width, my), 0.7f)
                my += meshStep
            }
        }
    }

    drawRect(
        color = Color(0xFF1E2936).copy(alpha = if (isFixed) 0.55f else 0.75f),
        topLeft = topLeft,
        size = paneSize,
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawOpeningSymbols(
    paneTopLeft: Offset,
    paneSize: Size,
    direction: String,
    lineColor: Color,
    showHandle: Boolean = true,
    handlePosition: String = "Na sredini",
    workingHeightMm: Int = 1400,
    showHandleCallout: Boolean = false,
    isDetailed: Boolean = true
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    val left = paneTopLeft.x
    val top = paneTopLeft.y
    val right = left + paneSize.width
    val bottom = top + paneSize.height
    val midX = left + paneSize.width / 2f

    val isLowered = handlePosition.contains("300", ignoreCase = true) ||
        handlePosition.contains("Spušten", ignoreCase = true)
    val handleY = if (isLowered) {
        val ratioFromBottom = (300f / workingHeightMm.coerceAtLeast(500).toFloat()).coerceIn(0.18f, 0.38f)
        bottom - paneSize.height * ratioFromBottom
    } else {
        top + paneSize.height / 2f
    }
    val handleW = if (isDetailed) 6.5.dp.toPx() else 3.8.dp.toPx()
    val handleH = (paneSize.height * 0.22f).coerceAtLeast(if (isDetailed) 18.dp.toPx() else 10.dp.toPx())
    val handleInset = if (isDetailed) 2.5.dp.toPx() else 1.2.dp.toPx()

    val (side, mechanism) = com.example.data.JoineryOptions.parseOpening(direction)

    when {
        side == "Fiksno" -> {
            drawFixedCross(paneTopLeft, paneSize, lineColor.copy(alpha = 0.55f))
        }
        side == "Ventus" || mechanism == "Ventus" -> {
            // Tilt-only (ventus): hinged at bottom, apex at top center, handle on top center
            drawLine(lineColor, Offset(left, bottom), Offset(midX, top), 1.8f, pathEffect = dash)
            drawLine(lineColor, Offset(right, bottom), Offset(midX, top), 1.8f, pathEffect = dash)
            if (showHandle) {
                val hW = (paneSize.width * 0.24f).coerceAtLeast(if (isDetailed) 18.dp.toPx() else 10.dp.toPx())
                val hH = if (isDetailed) 6.dp.toPx() else 3.6.dp.toPx()
                drawHorizontalJoineryHandle(
                    topLeft = Offset(midX - hW / 2f, top + handleInset),
                    width = hW,
                    height = hH,
                    fillColor = Color(0xFFD96B00),
                    isDetailed = isDetailed
                )
            }
        }
        mechanism == "Otklopno zaokretni" -> {
            val apexY = if (showHandle && isLowered) handleY else (top + paneSize.height / 2f)
            if (side == "Desno") {
                drawLine(lineColor, Offset(right, top), Offset(left, apexY), 1.8f, pathEffect = dash)
                drawLine(lineColor, Offset(right, bottom), Offset(left, apexY), 1.8f, pathEffect = dash)
                if (showHandle) {
                    drawVerticalJoineryHandle(
                        topLeft = Offset(left + handleInset, handleY - handleH / 2f),
                        width = handleW,
                        height = handleH,
                        fillColor = Color(0xFFD96B00),
                        isDetailed = isDetailed
                    )
                }
            } else {
                drawLine(lineColor, Offset(left, top), Offset(right, apexY), 1.8f, pathEffect = dash)
                drawLine(lineColor, Offset(left, bottom), Offset(right, apexY), 1.8f, pathEffect = dash)
                if (showHandle) {
                    drawVerticalJoineryHandle(
                        topLeft = Offset(right - handleInset - handleW, handleY - handleH / 2f),
                        width = handleW,
                        height = handleH,
                        fillColor = Color(0xFFD96B00),
                        isDetailed = isDetailed
                    )
                }
            }
            // Tilt triangle
            drawLine(lineColor.copy(alpha = 0.78f), Offset(left, bottom), Offset(midX, top), 1.6f, pathEffect = dash)
            drawLine(lineColor.copy(alpha = 0.78f), Offset(right, bottom), Offset(midX, top), 1.6f, pathEffect = dash)
        }
        side == "Desno" -> {
            val apexY = if (showHandle && isLowered) handleY else (top + paneSize.height / 2f)
            drawLine(lineColor, Offset(right, top), Offset(left, apexY), 1.8f, pathEffect = dash)
            drawLine(lineColor, Offset(right, bottom), Offset(left, apexY), 1.8f, pathEffect = dash)
            if (showHandle) {
                drawVerticalJoineryHandle(
                    topLeft = Offset(left + handleInset, handleY - handleH / 2f),
                    width = handleW,
                    height = handleH,
                    fillColor = Color(0xFF1E2936),
                    isDetailed = isDetailed
                )
            }
        }
        else -> {
            val apexY = if (showHandle && isLowered) handleY else (top + paneSize.height / 2f)
            drawLine(lineColor, Offset(left, top), Offset(right, apexY), 1.8f, pathEffect = dash)
            drawLine(lineColor, Offset(left, bottom), Offset(right, apexY), 1.8f, pathEffect = dash)
            if (showHandle) {
                drawVerticalJoineryHandle(
                    topLeft = Offset(right - handleInset - handleW, handleY - handleH / 2f),
                    width = handleW,
                    height = handleH,
                    fillColor = Color(0xFF1E2936),
                    isDetailed = isDetailed
                )
            }
        }
    }

    if (showHandle && showHandleCallout && isLowered && side != "Fiksno" && side != "Ventus") {
        val markerX = if (side == "Desno") left + 16.dp.toPx() else right - 16.dp.toPx()
        val orange = Color(0xFFD96B00)
        drawLine(orange, Offset(markerX, handleY), Offset(markerX, bottom), 1.2.dp.toPx())
        drawLine(orange, Offset(markerX - 3.dp.toPx(), handleY), Offset(markerX + 3.dp.toPx(), handleY), 1.2.dp.toPx())
        drawLine(orange, Offset(markerX - 3.dp.toPx(), bottom), Offset(markerX + 3.dp.toPx(), bottom), 1.2.dp.toPx())
        val lblPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.rgb(217, 107, 0)
            textSize = 9.dp.toPx()
            textAlign = if (side == "Desno") android.graphics.Paint.Align.LEFT else android.graphics.Paint.Align.RIGHT
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
        }
        val textX = if (side == "Desno") markerX + 4.dp.toPx() else markerX - 4.dp.toPx()
        drawContext.canvas.nativeCanvas.drawText("300", textX, (handleY + bottom) / 2f + 3.dp.toPx(), lblPaint)
    }
}

private fun DrawScope.drawVerticalJoineryHandle(
    topLeft: Offset,
    width: Float,
    height: Float,
    fillColor: Color,
    isDetailed: Boolean
) {
    val strokeW = if (isDetailed) 1.3.dp.toPx() else 0.8.dp.toPx()
    val corner = androidx.compose.ui.geometry.CornerRadius(width * 0.45f, width * 0.45f)
    // Base rosette plate at upper end
    val plateH = (height * 0.36f).coerceAtLeast(width * 1.1f)
    drawRoundRect(
        color = fillColor,
        topLeft = topLeft,
        size = Size(width, plateH),
        cornerRadius = corner
    )
    drawRoundRect(
        color = Color(0xFF1E2936),
        topLeft = topLeft,
        size = Size(width, plateH),
        cornerRadius = corner,
        style = Stroke(width = strokeW)
    )
    // Prominent lever arm extending downward
    val leverW = width * 0.68f
    val leverX = topLeft.x + (width - leverW) / 2f
    val leverCorner = androidx.compose.ui.geometry.CornerRadius(leverW * 0.5f, leverW * 0.5f)
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(leverX, topLeft.y + plateH * 0.35f),
        size = Size(leverW, height - plateH * 0.35f),
        cornerRadius = leverCorner
    )
    drawRoundRect(
        color = Color(0xFF1E2936),
        topLeft = Offset(leverX, topLeft.y + plateH * 0.35f),
        size = Size(leverW, height - plateH * 0.35f),
        cornerRadius = leverCorner,
        style = Stroke(width = strokeW)
    )
}

private fun DrawScope.drawHorizontalJoineryHandle(
    topLeft: Offset,
    width: Float,
    height: Float,
    fillColor: Color,
    isDetailed: Boolean
) {
    val strokeW = if (isDetailed) 1.3.dp.toPx() else 0.8.dp.toPx()
    val corner = androidx.compose.ui.geometry.CornerRadius(height * 0.45f, height * 0.45f)
    drawRoundRect(
        color = fillColor,
        topLeft = topLeft,
        size = Size(width, height),
        cornerRadius = corner
    )
    drawRoundRect(
        color = Color(0xFF1E2936),
        topLeft = topLeft,
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = strokeW)
    )
}

private fun DrawScope.drawSlidingArrow(
    paneTopLeft: Offset,
    paneSize: Size,
    pointRight: Boolean,
    lineColor: Color
) {
    val cy = paneTopLeft.y + paneSize.height / 2f
    val startX = paneTopLeft.x + paneSize.width * 0.22f
    val endX = paneTopLeft.x + paneSize.width * 0.78f
    drawLine(lineColor, Offset(startX, cy), Offset(endX, cy), 2.4f)
    val head = min(10f, paneSize.width * 0.16f)
    if (pointRight) {
        drawLine(lineColor, Offset(endX, cy), Offset(endX - head, cy - head * 0.7f), 2.4f)
        drawLine(lineColor, Offset(endX, cy), Offset(endX - head, cy + head * 0.7f), 2.4f)
    } else {
        drawLine(lineColor, Offset(startX, cy), Offset(startX + head, cy - head * 0.7f), 2.4f)
        drawLine(lineColor, Offset(startX, cy), Offset(startX + head, cy + head * 0.7f), 2.4f)
    }
}

private fun DrawScope.drawFixedCross(topLeft: Offset, paneSize: Size, color: Color) {
    val cx = topLeft.x + paneSize.width / 2f
    val cy = topLeft.y + paneSize.height / 2f
    val r = min(paneSize.width, paneSize.height) * 0.14f
    drawLine(color, Offset(cx - r, cy), Offset(cx + r, cy), 1.8f)
    drawLine(color, Offset(cx, cy - r), Offset(cx, cy + r), 1.8f)
}
