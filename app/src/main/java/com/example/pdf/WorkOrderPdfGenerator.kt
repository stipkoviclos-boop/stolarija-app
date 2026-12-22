package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.JoineryPositionEntity
import com.example.data.WorkOrderWithPositions
import com.example.data.formatArea
import com.example.data.formatCroatianDate
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Generates a clean multi-page A4 (595 x 842 pt) workshop PDF work order
 * with full Croatian diacritics, header metadata, mini vector window schematics,
 * technical dimensions table, addons, notes, and signature blocks.
 */
object WorkOrderPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 30f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun generatePdfFile(context: Context, orderData: WorkOrderWithPositions): File {
        val exportDir = File(context.cacheDir, "pdf_exports").apply { mkdirs() }
        val safeNumber = orderData.order.orderNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(exportDir, "Radni_nalog_${safeNumber}.pdf")

        val document = PdfDocument()
        try {
            val positions = orderData.sortedPositions
            val pagesNeeded = if (positions.isEmpty()) 1 else calculatePages(positions)

            var posIndex = 0
            for (pageNo in 1..pagesNeeded) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                var y = MARGIN
                if (pageNo == 1) {
                    y = drawFirstPageHeader(canvas, orderData, y)
                } else {
                    y = drawContinuationHeader(canvas, orderData, pageNo, pagesNeeded, y)
                }

                // Table header
                y = drawTableHeader(canvas, y)

                if (positions.isEmpty()) {
                    val emptyPaint = paint(Color.rgb(90, 102, 118), 10f)
                    canvas.drawText(
                        "Nema dodanih pozicija u ovom radnom nalogu.",
                        MARGIN + 10f,
                        y + 24f,
                        emptyPaint
                    )
                    y += 40f
                } else {
                    while (posIndex < positions.size) {
                        val pos = positions[posIndex]
                        val rowHeight = estimateRowHeight(pos)
                        val bottomLimit = PAGE_HEIGHT - 95f
                        if (y + rowHeight > bottomLimit && posIndex > 0) {
                            break
                        }
                        drawPositionRow(canvas, posIndex + 1, pos, y, rowHeight)
                        y += rowHeight
                        posIndex++
                    }
                }

                // Draw summary & signature block on the final page
                if (pageNo == pagesNeeded) {
                    drawSummaryAndSignatures(canvas, orderData, y + 14f)
                }

                // Footer page number
                val footerPaint = paint(Color.rgb(110, 122, 136), 8f)
                canvas.drawText(
                    "Radni nalog ${orderData.order.orderNumber}  •  Izrađeno za radionicu (PVC / ALU stolarija)",
                    MARGIN,
                    PAGE_HEIGHT - 16f,
                    footerPaint
                )
                footerPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    "Stranica $pageNo / $pagesNeeded",
                    PAGE_WIDTH - MARGIN,
                    PAGE_HEIGHT - 16f,
                    footerPaint
                )

                document.finishPage(page)
            }

            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
        return outFile
    }

    private fun calculatePages(positions: List<JoineryPositionEntity>): Int {
        var page = 1
        var y = 215f // approx after first page header + table header
        val bottomLimit = PAGE_HEIGHT - 95f
        positions.forEachIndexed { idx, pos ->
            val h = estimateRowHeight(pos)
            if (y + h > bottomLimit && idx > 0) {
                page++
                y = 92f + h
            } else {
                y += h
            }
        }
        return page
    }

    private fun estimateRowHeight(pos: JoineryPositionEntity): Float {
        var base = 66f
        if (pos.notes.isNotBlank()) base += 14f
        if (pos.selectedAddons().size >= 4 || pos.addonsSummary().length > 52) base += 10f
        return base
    }

    private fun drawFirstPageHeader(
        canvas: Canvas,
        data: WorkOrderWithPositions,
        startY: Float
    ): Float {
        var y = startY
        // Top accent bar
        val accentPaint = Paint().apply { color = Color.rgb(21, 75, 125) }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 6f, accentPaint)
        y += 24f

        // Title left
        val titlePaint = paint(Color.rgb(20, 28, 38), 18f, bold = true)
        canvas.drawText("RADNI NALOG ZA STOLARIJU", MARGIN, y, titlePaint)

        // Order badge right
        val boxW = 148f
        val boxLeft = PAGE_WIDTH - MARGIN - boxW
        val badgeBg = Paint().apply { color = Color.rgb(214, 230, 246) }
        canvas.drawRoundRect(RectF(boxLeft, startY + 12f, PAGE_WIDTH - MARGIN, startY + 52f), 6f, 6f, badgeBg)

        val numPaint = paint(Color.rgb(21, 75, 125), 12f, bold = true, mono = true)
        numPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(data.order.orderNumber, boxLeft + boxW / 2f, startY + 30f, numPaint)

        val datePaint = paint(Color.rgb(55, 71, 88), 9f)
        datePaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Datum: ${formatCroatianDate(data.order.dateMillis)}", boxLeft + boxW / 2f, startY + 44f, datePaint)

        val subPaint = paint(Color.rgb(75, 89, 106), 9.5f)
        canvas.drawText("PVC & ALU prozori, vrata i klizne stijene — tehnički list za radionicu", MARGIN, y + 14f, subPaint)
        y += 38f

        // Client box
        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 76f)
        val fillBox = Paint().apply { color = Color.rgb(245, 248, 251) }
        val strokeBox = Paint().apply {
            color = Color.rgb(204, 214, 226)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(boxRect, 6f, 6f, fillBox)
        canvas.drawRoundRect(boxRect, 6f, 6f, strokeBox)

        val lblPaint = paint(Color.rgb(95, 108, 124), 7.5f, bold = true)
        val valPaint = paint(Color.rgb(20, 28, 38), 10f, bold = true)
        val regPaint = paint(Color.rgb(35, 45, 58), 9f)

        val col2X = MARGIN + CONTENT_WIDTH * 0.52f
        canvas.drawText("KUPAC / NARUČITELJ", MARGIN + 10f, y + 15f, lblPaint)
        canvas.drawText(data.order.customerName.ifBlank { "—" }, MARGIN + 10f, y + 29f, valPaint)

        canvas.drawText("TELEFON", col2X, y + 15f, lblPaint)
        canvas.drawText(data.order.phoneNumber.ifBlank { "—" }, col2X, y + 29f, valPaint)

        canvas.drawText("ADRESA OBJEKTA", MARGIN + 10f, y + 48f, lblPaint)
        canvas.drawText(truncateText(data.order.siteAddress.ifBlank { "—" }, regPaint, CONTENT_WIDTH * 0.48f), MARGIN + 10f, y + 62f, regPaint)

        canvas.drawText("OPĆE NAPOMENE (kat, pristup)", col2X, y + 48f, lblPaint)
        val noteLines = wrapText(data.order.generalNotes.ifBlank { "—" }, regPaint, CONTENT_WIDTH * 0.45f, 2)
        noteLines.forEachIndexed { idx, line ->
            canvas.drawText(line, col2X, y + 60f + idx * 10.5f, regPaint)
        }

        y += 90f
        return y
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        data: WorkOrderWithPositions,
        pageNo: Int,
        totalPages: Int,
        startY: Float
    ): Float {
        val paintHeader = paint(Color.rgb(21, 75, 125), 11f, bold = true)
        canvas.drawText("RADNI NALOG ${data.order.orderNumber} — nastavak ($pageNo/$totalPages)", MARGIN, startY + 14f, paintHeader)
        val sub = paint(Color.rgb(75, 89, 106), 9f)
        canvas.drawText(
            "Kupac: ${data.order.customerName.ifBlank { "—" }}   |   Adresa: ${data.order.siteAddress.ifBlank { "—" }}",
            MARGIN,
            startY + 28f,
            sub
        )
        return startY + 42f
    }

    private fun drawTableHeader(canvas: Canvas, y: Float): Float {
        val h = 22f
        val bg = Paint().apply { color = Color.rgb(21, 75, 125) }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + h, bg)

        val tp = paint(Color.WHITE, 7.6f, bold = true)
        // Column positions (total = 535pt)
        canvas.drawText("#", MARGIN + 4f, y + 14f, tp)
        canvas.drawText("SKICA", MARGIN + 22f, y + 14f, tp)
        canvas.drawText("POZICIJA / ELEMENT", MARGIN + 78f, y + 14f, tp)
        canvas.drawText("OTVOR / ODB. / RADNA (mm)", MARGIN + 214f, y + 14f, tp)
        canvas.drawText("PROFIL / STAKLO / BOJA", MARGIN + 332f, y + 14f, tp)
        canvas.drawText("DODACI", MARGIN + 440f, y + 14f, tp)
        tp.textAlign = Paint.Align.RIGHT
        canvas.drawText("KOM", PAGE_WIDTH - MARGIN - 5f, y + 14f, tp)

        return y + h
    }

    private fun drawPositionRow(
        canvas: Canvas,
        index: Int,
        pos: JoineryPositionEntity,
        y: Float,
        rowHeight: Float
    ) {
        if (index % 2 == 0) {
            val zebra = Paint().apply { color = Color.rgb(248, 250, 252) }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, zebra)
        }
        val border = Paint().apply {
            color = Color.rgb(210, 220, 232)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, border)

        val dims = pos.dimensions
        val textDark = paint(Color.rgb(20, 28, 38), 8.2f, bold = true)
        val textReg = paint(Color.rgb(45, 56, 70), 7.6f)
        val textMonoBold = paint(Color.rgb(21, 75, 125), 9f, bold = true, mono = true)
        val textMonoSmall = paint(Color.rgb(70, 82, 96), 7.3f, mono = true)

        // #
        canvas.drawText("$index.", MARGIN + 4f, y + 18f, textDark)

        // Mini schematic
        drawMiniSchematicOnPdf(canvas, RectF(MARGIN + 22f, y + 6f, MARGIN + 68f, y + 54f), pos)

        // Label / element / material
        val colPosX = MARGIN + 78f
        canvas.drawText(truncateText(pos.label.trim().ifBlank { "Poz. $index" }, textDark, 128f), colPosX, y + 16f, textDark)
        canvas.drawText(truncateText(pos.displayElementType(), textReg, 128f), colPosX, y + 29f, textReg)
        val pdfOpenLine = if (pos.handlePosition.contains("300", true)) {
            "${pos.material} • ${pos.openingDirection} (ručka 300mm)"
        } else {
            "${pos.material}  •  ${pos.openingDirection}"
        }
        canvas.drawText(truncateText(pdfOpenLine, paint(Color.rgb(21, 75, 125), 7.4f, bold = true), 130f), colPosX, y + 42f, paint(Color.rgb(21, 75, 125), 7.4f, bold = true))

        // Dimensions (opening, deduction, working!)
        val colDimX = MARGIN + 214f
        canvas.drawText("Otvor: ${pos.widthMm}×${pos.heightMm}", colDimX, y + 16f, textMonoSmall)
        val dedLabel = buildString {
            if (pos.extension) {
                append("Odb. Š:${dims.widthDeductionMm} V:${dims.heightDeductionMm} (p.${pos.podstokHeightMm.coerceAtLeast(30)})")
            } else if (pos.applyDeductionBothSides) {
                append("Odb.: ${pos.deductionPerSideMm}×2/str.")
            } else {
                append("Odb.: ${pos.deductionPerSideMm} uk.")
            }
            if (pos.innerShutter) append(" r.-${pos.shutterBoxHeightMm}")
        }
        canvas.drawText(dedLabel, colDimX, y + 28f, textMonoSmall)
        canvas.drawText("${dims.workingWidthMm} × ${dims.workingHeightMm}", colDimX, y + 43f, textMonoBold)
        canvas.drawText("(${formatArea(dims.areaSqmPerUnit)} / kom)", colDimX, y + 54f, textMonoSmall)

        // Profile / glass / color
        val colTechX = MARGIN + 332f
        val profLines = wrapText(pos.displayProfileSystem, textReg, 102f, 2)
        profLines.forEachIndexed { idx, line ->
            canvas.drawText(line, colTechX, y + 15f + idx * 10f, textReg)
        }
        val techY = y + 15f + profLines.size * 10f + 2f
        canvas.drawText(truncateText("Staklo: ${pos.glassType}", textReg, 102f), colTechX, techY, textReg)
        canvas.drawText(truncateText("Boja: ${pos.displayColor}", textReg, 102f), colTechX, techY + 11f, textReg)

        // Addons
        val colAddX = MARGIN + 440f
        val addonLines = wrapText(pos.addonsSummary(), textReg, 64f, 4)
        addonLines.forEachIndexed { idx, line ->
            canvas.drawText(line, colAddX, y + 15f + idx * 10f, textReg)
        }

        // Quantity
        val qtyPaint = paint(Color.rgb(20, 28, 38), 11f, bold = true, mono = true)
        qtyPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("${pos.quantity}", PAGE_WIDTH - MARGIN - 6f, y + 24f, qtyPaint)

        // Position notes strip
        if (pos.notes.isNotBlank()) {
            val notePaint = paint(Color.rgb(120, 62, 0), 7.6f, bold = true)
            canvas.drawText(
                truncateText("Napomena: ${pos.notes}", notePaint, CONTENT_WIDTH - 30f),
                colPosX,
                y + rowHeight - 7f,
                notePaint
            )
        }
    }

    private fun drawMiniSchematicOnPdf(canvas: Canvas, bounds: RectF, pos: JoineryPositionEntity) {
        val aspect = if (pos.widthMm > 0 && pos.heightMm > 0) {
            (pos.widthMm.toFloat() / pos.heightMm.toFloat()).coerceIn(0.55f, 1.8f)
        } else 1f
        val w: Float
        val h: Float
        if (bounds.width() / bounds.height() > aspect) {
            h = bounds.height()
            w = h * aspect
        } else {
            w = bounds.width()
            h = w / aspect
        }
        val left = bounds.left + (bounds.width() - w) / 2f
        val top = bounds.top + (bounds.height() - h) / 2f

        val isNadprozorska = pos.innerShutter
        val isPredprozorska = pos.outerShutter
        val shutterH = if (isNadprozorska) h * 0.16f else 0f
        val framePaint = Paint().apply {
            color = when {
                pos.colorDecor.contains("Antracit", true) -> Color.rgb(62, 70, 80)
                pos.colorDecor.contains("Zlatni", true) -> Color.rgb(181, 124, 60)
                pos.colorDecor.contains("Orah", true) -> Color.rgb(107, 68, 35)
                else -> Color.rgb(245, 247, 250)
            }
        }
        val strokePaint = Paint().apply {
            color = Color.rgb(30, 41, 54)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val glassPaint = Paint().apply { color = Color.rgb(210, 232, 248) }
        val dashPaint = Paint().apply {
            color = Color.rgb(21, 75, 125)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            pathEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f)
        }

        if (isNadprozorska) {
            canvas.drawRect(left, top, left + w, top + shutterH, framePaint)
            canvas.drawRect(left, top, left + w, top + shutterH, strokePaint)
        }
        val wy = top + shutterH
        val wh = h - shutterH
        // Frame extender bands on PDF mini schematic
        val extPaint = Paint().apply { color = Color.rgb(217, 107, 0) }
        val eb = 2.0f
        if (pos.extTopMm > 0) canvas.drawRect(left, wy - eb, left + w, wy, extPaint)
        if (pos.extBottomMm > 0) canvas.drawRect(left, wy + wh, left + w, wy + wh + eb, extPaint)
        if (pos.extLeftMm > 0) canvas.drawRect(left - eb, wy, left, wy + wh, extPaint)
        if (pos.extRightMm > 0) canvas.drawRect(left + w, wy, left + w + eb, wy + wh, extPaint)
        // Podštok bar beneath frame
        if (pos.extension) {
            val podPaint = Paint().apply { color = Color.rgb(93, 64, 55) }
            val py = wy + wh + if (pos.extBottomMm > 0) eb else 0f
            canvas.drawRect(left, py, left + w, py + 2.8f, podPaint)
        }
        canvas.drawRect(left, wy, left + w, wy + wh, framePaint)
        canvas.drawRect(left, wy, left + w, wy + wh, strokePaint)
        if (pos.grilje) {
            val fw = 3.6f
            val griljePaint = Paint().apply { color = Color.rgb(46, 92, 69) }
            val slatPaint = Paint().apply {
                color = Color.argb(130, 255, 255, 255)
                strokeWidth = 0.6f
            }
            listOf(left - fw - 0.8f, left + w + 0.8f).forEach { fx ->
                canvas.drawRect(fx, wy, fx + fw, wy + wh, griljePaint)
                canvas.drawRect(fx, wy, fx + fw, wy + wh, strokePaint)
                var sy = wy + 3.2f
                while (sy < wy + wh - 1.5f) {
                    canvas.drawLine(fx + 0.6f, sy, fx + fw - 0.6f, sy, slatPaint)
                    sy += 3.2f
                }
            }
        }
        if (isPredprozorska) {
            val frontPaint = Paint().apply { color = Color.rgb(69, 90, 100) }
            canvas.drawRect(left - 1f, wy, left + w + 1f, wy + wh * 0.16f, frontPaint)
            canvas.drawRect(left - 1f, wy, left + w + 1f, wy + wh * 0.16f, strokePaint)
        }

        val pad = 3.2f
        val gl = left + pad
        val gt = wy + pad
        val gr = left + w - pad
        val gb = wy + wh - pad
        val isGriljaElement = pos.elementType.contains("Grilja", true)
        if (isGriljaElement) {
            val wingCount = com.example.data.JoineryOptions.griljaWingCount(pos.griljaWings)
            val isBalconyGrilja = pos.griljaKind.equals("Balkonska", true)
            val lBg = Paint().apply {
                color = when {
                    pos.colorDecor.contains("Antracit", true) -> Color.rgb(71, 85, 105)
                    pos.colorDecor.contains("Zlatni", true) -> Color.rgb(166, 110, 50)
                    pos.colorDecor.contains("Orah", true) -> Color.rgb(93, 58, 26)
                    pos.colorDecor.contains("Bijela", true) -> Color.rgb(221, 229, 238)
                    else -> Color.rgb(46, 92, 69)
                }
            }
            val lLine = Paint().apply {
                color = if (pos.colorDecor.contains("Bijela", true)) Color.rgb(100, 116, 139) else Color.argb(130, 255, 255, 255)
                strokeWidth = 0.65f
            }
            val leafGap = if (wingCount > 1) 1.0f else 0f
            val leafW = (gr - gl - leafGap * (wingCount - 1)) / wingCount
            for (i in 0 until wingCount) {
                val lx = gl + i * (leafW + leafGap)
                canvas.drawRect(lx, gt, lx + leafW, gb, lBg)
                var sy = gt + 3.2f
                while (sy < gb - 1.5f) {
                    canvas.drawLine(lx + 0.8f, sy, lx + leafW - 0.8f, sy, lLine)
                    sy += 3.2f
                }
                if (isBalconyGrilja) {
                    val safeH = pos.dimensions.workingHeightMm.coerceAtLeast(1000).toFloat()
                    val ratioFromBottom = (com.example.data.JoineryOptions.BALCONY_GRILJA_RAIL_HEIGHT_MM / safeH)
                        .coerceIn(0.20f, 0.70f)
                    val railY = gb - (gb - gt) * ratioFromBottom
                    canvas.drawRect(lx, railY - 1.2f, lx + leafW, railY + 1.2f, framePaint)
                }
                canvas.drawRect(lx, gt, lx + leafW, gb, strokePaint)
            }
            val (griljaSide, _) = com.example.data.JoineryOptions.parseOpening(pos.openingDirection)
            if (griljaSide == "Desno" || griljaSide == "Lijevo") {
                val activeIdx = when {
                    wingCount == 1 -> 0
                    griljaSide == "Desno" -> wingCount - 1
                    else -> 0
                }
                val activeLx = gl + activeIdx * (leafW + leafGap)
                val isLowered = pos.handlePosition.contains("300", true)
                val handleY = if (isLowered) {
                    val ratio = (300f / pos.dimensions.workingHeightMm.coerceAtLeast(500).toFloat()).coerceIn(0.18f, 0.38f)
                    gb - (gb - gt) * ratio
                } else {
                    (gt + gb) / 2f
                }
                val hp = Paint().apply { color = Color.rgb(217, 107, 0) }
                val hStroke = Paint().apply {
                    color = Color.rgb(30, 41, 54)
                    style = Paint.Style.STROKE
                    strokeWidth = 0.7f
                }
                val hw = 3.2f
                val hh = 9.6f
                val hx = if (griljaSide == "Desno") activeLx + 1.0f else activeLx + leafW - 1.0f - hw
                canvas.drawRect(hx, handleY - hh / 2f, hx + hw, handleY + hh / 2f, hp)
                canvas.drawRect(hx, handleY - hh / 2f, hx + hw, handleY + hh / 2f, hStroke)
            }
            return
        } else {
            canvas.drawRect(gl, gt, gr, gb, glassPaint)
            canvas.drawRect(gl, gt, gr, gb, strokePaint)
        }

        val isSliding = pos.elementType.contains("Klizna", true)
        val isDouble = pos.elementType.contains("Dvokrilni", true) || isSliding
        val (side, mechanism) = com.example.data.JoineryOptions.parseOpening(pos.openingDirection)
        val isLowered = pos.handlePosition.contains("300", true)
        val handleY = if (isLowered) {
            val ratio = (300f / pos.dimensions.workingHeightMm.coerceAtLeast(500).toFloat()).coerceIn(0.18f, 0.38f)
            gb - (gb - gt) * ratio
        } else {
            (gt + gb) / 2f
        }
        val handlePaint = Paint().apply { color = Color.rgb(217, 107, 0) }
        val darkHandle = Paint().apply { color = Color.rgb(30, 41, 54) }
        val handleStroke = Paint().apply {
            color = Color.rgb(30, 41, 54)
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val hW = 3.2f
        val hH = 9.6f

        if (isDouble) {
            val mid = (gl + gr) / 2f
            canvas.drawLine(mid, gt, mid, gb, strokePaint)
            if (isSliding) {
                val cy = (gt + gb) / 2f
                canvas.drawLine(gl + 4f, cy, mid - 4f, cy, dashPaint)
                canvas.drawLine(mid + 4f, cy, gr - 4f, cy, dashPaint)
            } else {
                val mainIsLeft = side == "Lijevo"
                val mainIsTiltTurn = mechanism != "Zaokretni"
                // Left wing
                val lApex = if (mainIsLeft && isLowered) handleY else (gt + gb) / 2f
                canvas.drawLine(gl, gt, mid, lApex, dashPaint)
                canvas.drawLine(gl, gb, mid, lApex, dashPaint)
                if (mainIsLeft && mainIsTiltTurn) {
                    canvas.drawLine(gl, gb, (gl + mid) / 2f, gt, dashPaint)
                    canvas.drawLine(mid, gb, (gl + mid) / 2f, gt, dashPaint)
                }
                // Right wing
                val rApex = if (!mainIsLeft && isLowered) handleY else (gt + gb) / 2f
                canvas.drawLine(gr, gt, mid, rApex, dashPaint)
                canvas.drawLine(gr, gb, mid, rApex, dashPaint)
                if (!mainIsLeft && mainIsTiltTurn) {
                    canvas.drawLine(mid, gb, (mid + gr) / 2f, gt, dashPaint)
                    canvas.drawLine(gr, gb, (mid + gr) / 2f, gt, dashPaint)
                }
                // Single handle on active wing only
                val hp = if (mainIsTiltTurn) handlePaint else darkHandle
                val hx = if (mainIsLeft) mid - 1.0f - hW else mid + 1.0f
                canvas.drawRect(hx, handleY - hH / 2f, hx + hW, handleY + hH / 2f, hp)
                canvas.drawRect(hx, handleY - hH / 2f, hx + hW, handleY + hH / 2f, handleStroke)
            }
        } else {
            when {
                side == "Fiksno" -> {
                    val cx = (gl + gr) / 2f
                    val cy = (gt + gb) / 2f
                    canvas.drawLine(cx - 4f, cy, cx + 4f, cy, strokePaint)
                    canvas.drawLine(cx, cy - 4f, cx, cy + 4f, strokePaint)
                }
                side == "Ventus" || mechanism == "Ventus" -> {
                    canvas.drawLine(gl, gb, (gl + gr) / 2f, gt, dashPaint)
                    canvas.drawLine(gr, gb, (gl + gr) / 2f, gt, dashPaint)
                    val cx = (gl + gr) / 2f
                    canvas.drawRect(cx - 4.8f, gt + 0.9f, cx + 4.8f, gt + 3.6f, handlePaint)
                    canvas.drawRect(cx - 4.8f, gt + 0.9f, cx + 4.8f, gt + 3.6f, handleStroke)
                }
                mechanism == "Otklopno zaokretni" -> {
                    val apexY = if (isLowered) handleY else (gt + gb) / 2f
                    if (side == "Desno") {
                        canvas.drawLine(gr, gt, gl, apexY, dashPaint)
                        canvas.drawLine(gr, gb, gl, apexY, dashPaint)
                        canvas.drawRect(gl + 1.0f, handleY - hH / 2f, gl + 1.0f + hW, handleY + hH / 2f, handlePaint)
                        canvas.drawRect(gl + 1.0f, handleY - hH / 2f, gl + 1.0f + hW, handleY + hH / 2f, handleStroke)
                    } else {
                        canvas.drawLine(gl, gt, gr, apexY, dashPaint)
                        canvas.drawLine(gl, gb, gr, apexY, dashPaint)
                        canvas.drawRect(gr - 1.0f - hW, handleY - hH / 2f, gr - 1.0f, handleY + hH / 2f, handlePaint)
                        canvas.drawRect(gr - 1.0f - hW, handleY - hH / 2f, gr - 1.0f, handleY + hH / 2f, handleStroke)
                    }
                    canvas.drawLine(gl, gb, (gl + gr) / 2f, gt, dashPaint)
                    canvas.drawLine(gr, gb, (gl + gr) / 2f, gt, dashPaint)
                }
                side == "Desno" -> {
                    val apexY = if (isLowered) handleY else (gt + gb) / 2f
                    canvas.drawLine(gr, gt, gl, apexY, dashPaint)
                    canvas.drawLine(gr, gb, gl, apexY, dashPaint)
                    canvas.drawRect(gl + 1.0f, handleY - hH / 2f, gl + 1.0f + hW, handleY + hH / 2f, darkHandle)
                    canvas.drawRect(gl + 1.0f, handleY - hH / 2f, gl + 1.0f + hW, handleY + hH / 2f, handleStroke)
                }
                else -> {
                    val apexY = if (isLowered) handleY else (gt + gb) / 2f
                    canvas.drawLine(gl, gt, gr, apexY, dashPaint)
                    canvas.drawLine(gl, gb, gr, apexY, dashPaint)
                    canvas.drawRect(gr - 1.0f - hW, handleY - hH / 2f, gr - 1.0f, handleY + hH / 2f, darkHandle)
                    canvas.drawRect(gr - 1.0f - hW, handleY - hH / 2f, gr - 1.0f, handleY + hH / 2f, handleStroke)
                }
            }
        }
    }

    private fun drawSummaryAndSignatures(canvas: Canvas, data: WorkOrderWithPositions, startY: Float) {
        val y = startY.coerceAtMost(PAGE_HEIGHT - 84f)
        val sumBg = Paint().apply { color = Color.rgb(237, 243, 250) }
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f), 5f, 5f, sumBg)
        val sp = paint(Color.rgb(20, 28, 38), 9f, bold = true)
        val summaryText = "UKUPNO: ${data.positions.size} poz.  |  ${data.totalPieces} kom  |  Površina: ${formatArea(data.totalAreaSqm)}  |  PVC: ${data.pvcCount} kom  •  ALU: ${data.aluCount} kom"
        canvas.drawText(summaryText, MARGIN + 10f, y + 16.5f, sp)

        val sigY = y + 54f
        val linePaint = Paint().apply {
            color = Color.rgb(120, 132, 148)
            strokeWidth = 0.8f
        }
        val lbl = paint(Color.rgb(90, 102, 118), 8f)
        canvas.drawLine(MARGIN, sigY, MARGIN + 160f, sigY, linePaint)
        canvas.drawText("Mjerač / voditelj naloga", MARGIN, sigY + 11f, lbl)

        val sig2X = PAGE_WIDTH - MARGIN - 160f
        canvas.drawLine(sig2X, sigY, PAGE_WIDTH - MARGIN, sigY, linePaint)
        canvas.drawText("Kupac (potpis potvrde mjera)", sig2X, sigY + 11f, lbl)
    }

    fun printOrderPdf(context: Context, orderData: WorkOrderWithPositions) {
        val pdfFile = generatePdfFile(context, orderData)
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "Radni_nalog_${orderData.order.orderNumber}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination!!.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }

        val a4Attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        printManager.print(jobName, adapter, a4Attributes)
    }

    fun shareOrderPdf(context: Context, orderData: WorkOrderWithPositions) {
        val pdfFile = generatePdfFile(context, orderData)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Radni nalog ${orderData.order.orderNumber}")
            putExtra(
                Intent.EXTRA_TEXT,
                "U prilogu je radni nalog ${orderData.order.orderNumber} (${orderData.order.customerName.ifBlank { "bez naziva kupca" }})."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Podijeli radni nalog (PDF)"))
    }

    private fun paint(color: Int, size: Float, bold: Boolean = false, mono: Boolean = false): Paint =
        Paint().apply {
            isAntiAlias = true
            this.color = color
            textSize = size
            typeface = when {
                mono && bold -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                mono -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                bold -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                else -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return listOf("—")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
                if (lines.size == maxLines - 1) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(truncateText(current, paint, maxWidth))
        }
        return lines
    }
}
