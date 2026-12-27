package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.WealthSnapshot
import java.io.OutputStream
import kotlin.math.roundToInt

object WealthReportPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in pt
    private const val PAGE_HEIGHT = 842 // A4 height in pt
    private const val MARGIN = 32f

    // Clean professional classic blue palette
    private val COLOR_DARK_HEADER = Color.parseColor("#1877F2")
    private val COLOR_DARK_HEADER_END = Color.parseColor("#145DBF")
    private val COLOR_EMERALD = Color.parseColor("#248A3D")
    private val COLOR_EMERALD_BRIGHT = Color.parseColor("#31A24C")
    private val COLOR_EMERALD_SOFT = Color.parseColor("#E8F5EB")
    private val COLOR_BLUE = Color.parseColor("#1877F2")
    private val COLOR_BLUE_SOFT = Color.parseColor("#E7F3FF")
    private val COLOR_INDIGO = Color.parseColor("#4F6DF5")
    private val COLOR_INDIGO_SOFT = Color.parseColor("#EEF1FE")
    private val COLOR_AMBER = Color.parseColor("#D97706")
    private val COLOR_BG_CARD = Color.parseColor("#F5F6F8")
    private val COLOR_BORDER = Color.parseColor("#E4E6EB")
    private val COLOR_TEXT_PRIMARY = Color.parseColor("#1C1E21")
    private val COLOR_TEXT_MUTED = Color.parseColor("#65676B")
    private val COLOR_CELL_EMPTY = Color.parseColor("#E4E6EB")

    fun writeReportPdf(snapshot: WealthSnapshot, outputStream: OutputStream) {
        val pdf = PdfDocument()
        try {
            val todayDay = ChallengeCalendar.getTodayChallengeDay()
            val (currentStreak, bestStreak) = ChallengeCalendar.calculateStreaks(
                snapshot.paidDaysSet,
                todayDay
            )
            val generatedAt = ChallengeCalendar.formatTimestamp(System.currentTimeMillis())

            // PAGE 1: Net Wealth, Mutual Funds, Savings Goals
            val page1Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page1 = pdf.startPage(page1Info)
            drawPage1(
                canvas = page1.canvas,
                snapshot = snapshot,
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                generatedAt = generatedAt
            )
            pdf.finishPage(page1)

            // PAGE 2: 365-Day Grid Matrix Chart + Monthly Bar Chart
            val page2Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
            val page2 = pdf.startPage(page2Info)
            drawPage2(
                canvas = page2.canvas,
                snapshot = snapshot,
                todayDay = todayDay,
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                generatedAt = generatedAt
            )
            pdf.finishPage(page2)

            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    private fun drawPage1(
        canvas: Canvas,
        snapshot: WealthSnapshot,
        currentStreak: Int,
        bestStreak: Int,
        generatedAt: String
    ) {
        canvas.drawColor(Color.WHITE)
        val contentWidth = PAGE_WIDTH - MARGIN * 2

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = COLOR_BORDER
        }

        // Top Branded Banner
        val headerRect = RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 108f)
        fillPaint.shader = LinearGradient(
            headerRect.left,
            headerRect.top,
            headerRect.right,
            headerRect.bottom,
            COLOR_DARK_HEADER,
            COLOR_DARK_HEADER_END,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(headerRect, 14f, 14f, fillPaint)
        fillPaint.shader = null

        textPaint.color = Color.parseColor("#DBEAFE")
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 9f
        canvas.drawText("FINANCIAL PROGRESS REPORT  •  2027 EDITION", MARGIN + 20f, MARGIN + 28f, textPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 21f
        canvas.drawText("2027 Wealth Challenge", MARGIN + 20f, MARGIN + 55f, textPaint)

        textPaint.color = Color.parseColor("#E0ECFF")
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 9.5f
        canvas.drawText("Generated on $generatedAt", MARGIN + 20f, MARGIN + 75f, textPaint)

        // Completion Pill inside header (right)
        val completionPct = ((snapshot.daysCompleted.toFloat() / ChallengeCalendar.TOTAL_DAYS) * 100f).roundToInt()
        val badgeRect = RectF(headerRect.right - 122f, MARGIN + 28f, headerRect.right - 18f, MARGIN + 80f)
        fillPaint.color = Color.parseColor("#1152A8")
        canvas.drawRoundRect(badgeRect, 10f, 10f, fillPaint)
        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 18f
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("$completionPct%", badgeRect.centerX(), badgeRect.top + 27f, textPaint)
        textPaint.color = Color.parseColor("#DBEAFE")
        textPaint.textSize = 8f
        canvas.drawText("${snapshot.daysCompleted} / 365 DAYS", badgeRect.centerX(), badgeRect.top + 41f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        var y = headerRect.bottom + 18f

        // Total Net Wealth Summary Card
        val heroRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 114f)
        fillPaint.color = COLOR_BG_CARD
        canvas.drawRoundRect(heroRect, 12f, 12f, fillPaint)
        canvas.drawRoundRect(heroRect, 12f, 12f, strokePaint)

        textPaint.color = COLOR_TEXT_MUTED
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 9f
        canvas.drawText("TOTAL NET WEALTH", MARGIN + 18f, y + 23f, textPaint)

        textPaint.color = COLOR_TEXT_PRIMARY
        textPaint.textSize = 26f
        canvas.drawText(ChallengeCalendar.formatInr(snapshot.totalNetWealth), MARGIN + 18f, y + 53f, textPaint)

        // Divider line
        strokePaint.color = COLOR_BORDER
        canvas.drawLine(MARGIN + 18f, y + 66f, PAGE_WIDTH - MARGIN - 18f, y + 66f, strokePaint)

        val colW = (contentWidth - 36f) / 3f
        val breakdowns = listOf(
            Triple("365-DAY GRID", ChallengeCalendar.formatInr(snapshot.gridSaved), COLOR_EMERALD),
            Triple("MUTUAL FUNDS", ChallengeCalendar.formatInr(snapshot.mutualFundTotal), COLOR_BLUE),
            Triple("SAVINGS GOALS", ChallengeCalendar.formatInr(snapshot.goalsTotal), COLOR_INDIGO)
        )
        breakdowns.forEachIndexed { idx, (label, value, dotColor) ->
            val bx = MARGIN + 18f + idx * colW
            fillPaint.color = dotColor
            canvas.drawCircle(bx + 4f, y + 83f, 3.5f, fillPaint)
            textPaint.color = COLOR_TEXT_MUTED
            textPaint.textSize = 7.8f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(label, bx + 12f, y + 86f, textPaint)

            textPaint.color = COLOR_TEXT_PRIMARY
            textPaint.textSize = 13.5f
            canvas.drawText(value, bx + 12f, y + 103f, textPaint)
        }

        y = heroRect.bottom + 16f

        // 365-Day Challenge Stats Strip
        val statsRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 68f)
        fillPaint.color = COLOR_EMERALD_SOFT
        canvas.drawRoundRect(statsRect, 10f, 10f, fillPaint)

        val statItems = listOf(
            "SAVED (₹)" to ChallengeCalendar.formatInr(snapshot.gridSaved),
            "REMAINING (₹)" to ChallengeCalendar.formatInr(snapshot.gridRemaining),
            "CURRENT STREAK" to "$currentStreak days",
            "BEST STREAK" to "$bestStreak days"
        )
        val statColW = contentWidth / 4f
        statItems.forEachIndexed { idx, (label, value) ->
            val sx = MARGIN + idx * statColW + 14f
            textPaint.color = COLOR_EMERALD
            textPaint.textSize = 7.5f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(label, sx, y + 21f, textPaint)
            textPaint.color = COLOR_TEXT_PRIMARY
            textPaint.textSize = 13f
            canvas.drawText(value, sx, y + 38f, textPaint)
        }

        // Mini progress bar inside stats strip
        val pBarLeft = MARGIN + 14f
        val pBarRight = PAGE_WIDTH - MARGIN - 14f
        val pBarTop = y + 50f
        val pBarRect = RectF(pBarLeft, pBarTop, pBarRight, pBarTop + 7f)
        fillPaint.color = Color.parseColor("#C7EAD9")
        canvas.drawRoundRect(pBarRect, 3.5f, 3.5f, fillPaint)
        val gridFrac = (snapshot.gridSaved / ChallengeCalendar.TARGET_TOTAL_AMOUNT.toDouble()).toFloat().coerceIn(0f, 1f)
        if (gridFrac > 0f) {
            fillPaint.color = COLOR_EMERALD
            canvas.drawRoundRect(
                RectF(pBarLeft, pBarTop, pBarLeft + (pBarRight - pBarLeft) * gridFrac, pBarTop + 7f),
                3.5f,
                3.5f,
                fillPaint
            )
        }

        y = statsRect.bottom + 22f

        // Section: Mutual Fund Breakdown
        y = drawSectionTitle(canvas, "Mutual Fund (SIP & Top-up) Breakdown", COLOR_BLUE, y)

        val mfSummaryRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 40f)
        fillPaint.color = COLOR_BLUE_SOFT
        canvas.drawRoundRect(mfSummaryRect, 8f, 8f, fillPaint)

        val avgMf = if (snapshot.mutualFundEntries.isEmpty()) 0.0 else snapshot.mutualFundTotal / snapshot.mutualFundEntries.size
        val mfMetrics = listOf(
            "Total Invested: ${ChallengeCalendar.formatInr(snapshot.mutualFundTotal)}",
            "Entries: ${snapshot.mutualFundEntries.size}",
            "Avg Contribution: ${ChallengeCalendar.formatInr(avgMf)}"
        )
        mfMetrics.forEachIndexed { idx, txt ->
            textPaint.color = if (idx == 0) COLOR_BLUE else COLOR_TEXT_PRIMARY
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 9.5f
            canvas.drawText(txt, MARGIN + 14f + idx * (contentWidth / 3f), y + 24f, textPaint)
        }
        y = mfSummaryRect.bottom + 8f

        if (snapshot.mutualFundEntries.isEmpty()) {
            textPaint.color = COLOR_TEXT_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            textPaint.textSize = 9.5f
            canvas.drawText("No mutual fund SIP or top-up entries recorded yet.", MARGIN + 6f, y + 16f, textPaint)
            y += 28f
        } else {
            // Table Header
            fillPaint.color = COLOR_BG_CARD
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, fillPaint)
            textPaint.color = COLOR_TEXT_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 8f
            canvas.drawText("DATE", MARGIN + 10f, y + 13f, textPaint)
            canvas.drawText("TYPE / LABEL", MARGIN + 140f, y + 13f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("AMOUNT", PAGE_WIDTH - MARGIN - 10f, y + 13f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            y += 20f

            val maxRows = snapshot.mutualFundEntries.take(8)
            maxRows.forEachIndexed { idx, entry ->
                if (idx % 2 == 1) {
                    fillPaint.color = Color.parseColor("#FAFBFC")
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, fillPaint)
                }
                textPaint.color = COLOR_TEXT_MUTED
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textPaint.textSize = 8.8f
                canvas.drawText(ChallengeCalendar.formatShortTimestamp(entry.timestamp), MARGIN + 10f, y + 13f, textPaint)

                textPaint.color = COLOR_TEXT_PRIMARY
                val label = if (entry.label.length > 36) entry.label.take(33) + "..." else entry.label
                canvas.drawText(label, MARGIN + 140f, y + 13f, textPaint)

                textPaint.color = COLOR_BLUE
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(ChallengeCalendar.formatInr(entry.amount), PAGE_WIDTH - MARGIN - 10f, y + 13f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
                y += 20f
            }
            if (snapshot.mutualFundEntries.size > 8) {
                textPaint.color = COLOR_TEXT_MUTED
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                textPaint.textSize = 8f
                canvas.drawText("+ ${snapshot.mutualFundEntries.size - 8} earlier entries not shown", MARGIN + 10f, y + 12f, textPaint)
                y += 16f
            }
        }

        y += 20f

        // Section: Savings Goals Status
        y = drawSectionTitle(canvas, "Savings Goals Status", COLOR_INDIGO, y)

        if (snapshot.goalsWithContributions.isEmpty()) {
            textPaint.color = COLOR_TEXT_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            textPaint.textSize = 9.5f
            canvas.drawText("No savings goals configured yet.", MARGIN + 6f, y + 16f, textPaint)
        } else {
            val maxGoals = snapshot.goalsWithContributions.take(6)
            maxGoals.forEach { goalItem ->
                if (y + 52f > PAGE_HEIGHT - 56f) return@forEach
                val cardRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 46f)
                fillPaint.color = COLOR_BG_CARD
                canvas.drawRoundRect(cardRect, 8f, 8f, fillPaint)
                canvas.drawRoundRect(cardRect, 8f, 8f, strokePaint)

                textPaint.color = COLOR_TEXT_PRIMARY
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = 10.5f
                canvas.drawText(goalItem.goal.name, MARGIN + 12f, y + 17f, textPaint)

                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = if (goalItem.isAchieved) COLOR_EMERALD else COLOR_INDIGO
                textPaint.textSize = 10f
                val badgeText = if (goalItem.isAchieved) "100% • ACHIEVED" else "${goalItem.percentageInt}%"
                canvas.drawText(badgeText, PAGE_WIDTH - MARGIN - 12f, y + 17f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                val barLeft = MARGIN + 12f
                val barRight = PAGE_WIDTH - MARGIN - 12f
                val barTop = y + 24f
                fillPaint.color = COLOR_INDIGO_SOFT
                canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + 6f), 3f, 3f, fillPaint)
                if (goalItem.progressFraction > 0f) {
                    fillPaint.color = if (goalItem.isAchieved) COLOR_EMERALD else COLOR_INDIGO
                    canvas.drawRoundRect(
                        RectF(barLeft, barTop, barLeft + (barRight - barLeft) * goalItem.progressFraction, barTop + 6f),
                        3f,
                        3f,
                        fillPaint
                    )
                }

                textPaint.color = COLOR_TEXT_MUTED
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textPaint.textSize = 8f
                val leftText = "Saved: ${ChallengeCalendar.formatInr(goalItem.savedAmount)} of ${ChallengeCalendar.formatInr(goalItem.goal.targetAmount)}"
                canvas.drawText(leftText, MARGIN + 12f, y + 40f, textPaint)
                textPaint.textAlign = Paint.Align.RIGHT
                val rightText = if (goalItem.isAchieved) "Completed!" else "Remaining: ${ChallengeCalendar.formatInr(goalItem.remainingAmount)}"
                canvas.drawText(rightText, PAGE_WIDTH - MARGIN - 12f, y + 40f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y += 53f
            }
        }

        drawFooter(canvas, "2027 Wealth Challenge  •  Personal Financial Report", "Page 1 of 2")
    }

    private fun drawPage2(
        canvas: Canvas,
        snapshot: WealthSnapshot,
        todayDay: Int,
        currentStreak: Int,
        bestStreak: Int,
        generatedAt: String
    ) {
        canvas.drawColor(Color.WHITE)
        val contentWidth = PAGE_WIDTH - MARGIN * 2

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Page 2 Compact Header
        val hdrRect = RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 58f)
        fillPaint.color = COLOR_DARK_HEADER
        canvas.drawRoundRect(hdrRect, 12f, 12f, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 15.5f
        canvas.drawText("365-Day Grid Progress Chart (2027)", MARGIN + 18f, MARGIN + 28f, textPaint)

        textPaint.color = Color.parseColor("#CBD5E1")
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 8.5f
        canvas.drawText("Day 1 = ₹1  to  Day 365 = ₹365  •  Total Target ₹66,795  •  $generatedAt", MARGIN + 18f, MARGIN + 45f, textPaint)

        var y = hdrRect.bottom + 20f

        // Matrix Card Container
        val matrixHeight = 355f
        val matrixRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + matrixHeight)
        fillPaint.color = COLOR_BG_CARD
        canvas.drawRoundRect(matrixRect, 12f, 12f, fillPaint)
        strokePaint.color = COLOR_BORDER
        strokePaint.strokeWidth = 0.8f
        canvas.drawRoundRect(matrixRect, 12f, 12f, strokePaint)

        textPaint.color = COLOR_TEXT_PRIMARY
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 10.5f
        canvas.drawText("Calendar Completion Matrix (Jan – Dec 2027)", MARGIN + 14f, y + 22f, textPaint)

        // Legend (top-right inside matrix card)
        val legY = y + 18f
        val legRight = PAGE_WIDTH - MARGIN - 14f
        fillPaint.color = COLOR_EMERALD_BRIGHT
        canvas.drawRoundRect(RectF(legRight - 165f, legY - 7f, legRight - 155f, legY + 3f), 2f, 2f, fillPaint)
        textPaint.color = COLOR_TEXT_MUTED
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 7.8f
        canvas.drawText("Paid (${snapshot.daysCompleted})", legRight - 151f, legY + 1.5f, textPaint)

        fillPaint.color = COLOR_CELL_EMPTY
        canvas.drawRoundRect(RectF(legRight - 102f, legY - 7f, legRight - 92f, legY + 3f), 2f, 2f, fillPaint)
        canvas.drawText("Pending (${365 - snapshot.daysCompleted})", legRight - 88f, legY + 1.5f, textPaint)

        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(RectF(legRight - 36f, legY - 7f, legRight - 26f, legY + 3f), 2f, 2f, fillPaint)
        strokePaint.color = COLOR_AMBER
        strokePaint.strokeWidth = 1.3f
        canvas.drawRoundRect(RectF(legRight - 36f, legY - 7f, legRight - 26f, legY + 3f), 2f, 2f, strokePaint)
        canvas.drawText("Today", legRight - 22f, legY + 1.5f, textPaint)

        // Draw 12 Month Rows x up to 31 Day Squares
        val labelWidth = 34f
        val rightStatsW = 54f
        val gridLeft = MARGIN + 14f + labelWidth
        val gridRight = PAGE_WIDTH - MARGIN - 14f - rightStatsW
        val gridWidth = gridRight - gridLeft
        val gap = 2.2f
        val cellSize = ((gridWidth - gap * 30f) / 31f).coerceAtMost(13.2f)
        val rowPitch = 25f
        val startRowY = y + 38f

        ChallengeCalendar.months2027.forEachIndexed { idx, month ->
            val ry = startRowY + idx * rowPitch
            textPaint.color = COLOR_TEXT_PRIMARY
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 8.5f
            canvas.drawText(month.shortName.uppercase(), MARGIN + 14f, ry + cellSize * 0.78f, textPaint)

            var paidInMonth = 0
            for (dom in 1..month.daysCount) {
                val dayNum = month.startDayOfYear + dom - 1
                val isPaid = snapshot.paidDaysSet.contains(dayNum)
                if (isPaid) paidInMonth++

                val cx = gridLeft + (dom - 1) * (cellSize + gap)
                val cellRect = RectF(cx, ry, cx + cellSize, ry + cellSize)
                fillPaint.color = if (isPaid) COLOR_EMERALD_BRIGHT else COLOR_CELL_EMPTY
                canvas.drawRoundRect(cellRect, 2.5f, 2.5f, fillPaint)

                if (dayNum == todayDay) {
                    strokePaint.color = COLOR_AMBER
                    strokePaint.strokeWidth = 1.4f
                    canvas.drawRoundRect(cellRect, 2.5f, 2.5f, strokePaint)
                }

                // Tiny day number for instant readability
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.textSize = 5.1f
                textPaint.typeface = Typeface.create(
                    Typeface.SANS_SERIF,
                    if (isPaid) Typeface.BOLD else Typeface.NORMAL
                )
                textPaint.color = if (isPaid) Color.WHITE else Color.parseColor("#64748B")
                canvas.drawText(dom.toString(), cellRect.centerX(), cellRect.centerY() + 1.8f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
            }

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = if (paidInMonth == month.daysCount) COLOR_EMERALD else COLOR_TEXT_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 7.8f
            canvas.drawText("$paidInMonth/${month.daysCount}", PAGE_WIDTH - MARGIN - 14f, ry + cellSize * 0.78f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }

        y = matrixRect.bottom + 24f

        // Monthly Progress Bar Chart
        y = drawSectionTitle(canvas, "Monthly Completion & Savings Chart", COLOR_EMERALD, y)

        val chartRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 205f)
        fillPaint.color = COLOR_BG_CARD
        canvas.drawRoundRect(chartRect, 12f, 12f, fillPaint)
        strokePaint.color = COLOR_BORDER
        strokePaint.strokeWidth = 0.8f
        canvas.drawRoundRect(chartRect, 12f, 12f, strokePaint)

        val chartLeft = chartRect.left + 36f
        val chartRight = chartRect.right - 16f
        val chartTop = chartRect.top + 24f
        val chartBottom = chartRect.bottom - 38f
        val chartHeight = chartBottom - chartTop

        // Horizontal grid lines (0%, 50%, 100%)
        listOf(0f to "0%", 0.5f to "50%", 1f to "100%").forEach { (frac, label) ->
            val gy = chartBottom - frac * chartHeight
            strokePaint.color = Color.parseColor("#DDE3EA")
            strokePaint.strokeWidth = 0.7f
            canvas.drawLine(chartLeft, gy, chartRight, gy, strokePaint)
            textPaint.color = COLOR_TEXT_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 7.2f
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(label, chartLeft - 6f, gy + 2.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }

        val slotW = (chartRight - chartLeft) / 12f
        val barW = (slotW * 0.58f).coerceAtMost(24f)

        ChallengeCalendar.months2027.forEachIndexed { idx, month ->
            var paidInMonth = 0
            var monthSaved = 0.0
            for (d in month.startDayOfYear..month.endDayOfYear) {
                if (snapshot.paidDaysSet.contains(d)) {
                    paidInMonth++
                    monthSaved += d
                }
            }
            val pct = paidInMonth.toFloat() / month.daysCount.toFloat()
            val cx = chartLeft + idx * slotW + slotW / 2f
            val bxLeft = cx - barW / 2f
            val bxRight = cx + barW / 2f

            // Track background
            fillPaint.color = Color.parseColor("#E2E8F0")
            canvas.drawRoundRect(RectF(bxLeft, chartTop, bxRight, chartBottom), 4f, 4f, fillPaint)

            if (pct > 0f) {
                val topY = chartBottom - (pct * chartHeight).coerceAtLeast(3f)
                fillPaint.color = if (pct >= 1f) COLOR_EMERALD else COLOR_EMERALD_BRIGHT
                canvas.drawRoundRect(RectF(bxLeft, topY, bxRight, chartBottom), 4f, 4f, fillPaint)
            }

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = COLOR_TEXT_PRIMARY
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 7.5f
            canvas.drawText(month.shortName, cx, chartBottom + 13f, textPaint)

            textPaint.color = COLOR_TEXT_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 6.2f
            val savedLabel = if (monthSaved >= 1000) String.format("₹%.1fk", monthSaved / 1000.0) else "₹${monthSaved.toInt()}"
            canvas.drawText(savedLabel, cx, chartBottom + 24f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }

        y = chartRect.bottom + 24f

        // Key Takeaways Summary Strip
        val takeawayRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 72f)
        fillPaint.color = COLOR_EMERALD_SOFT
        canvas.drawRoundRect(takeawayRect, 10f, 10f, fillPaint)
        textPaint.color = COLOR_EMERALD
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 9.5f
        canvas.drawText("CHALLENGE SUMMARY INSIGHTS", MARGIN + 14f, y + 20f, textPaint)

        textPaint.color = COLOR_TEXT_PRIMARY
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 9f
        val avgTxt = if (snapshot.daysCompleted > 0) ChallengeCalendar.formatInr(snapshot.averageDailyGridSaving) else "₹0"
        canvas.drawText(
            "• Total Combined Net Wealth: ${ChallengeCalendar.formatInr(snapshot.totalNetWealth)}   • Avg Paid Day: $avgTxt",
            MARGIN + 14f,
            y + 39f,
            textPaint
        )
        canvas.drawText(
            "• Current Streak: $currentStreak days   • Best Streak: $bestStreak days   • Remaining Grid Target: ${ChallengeCalendar.formatInr(snapshot.gridRemaining)}",
            MARGIN + 14f,
            y + 55f,
            textPaint
        )

        drawFooter(canvas, "2027 Wealth Challenge  •  Personal Financial Report", "Page 2 of 2")
    }

    private fun drawSectionTitle(canvas: Canvas, title: String, accentColor: Int, y: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + 4f, y + 14f), 2f, 2f, paint)
        paint.color = COLOR_TEXT_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 11.5f
        canvas.drawText(title, MARGIN + 10f, y + 11.5f, paint)
        return y + 22f
    }

    private fun drawFooter(canvas: Canvas, leftText: String, rightText: String) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, linePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8f
        }
        canvas.drawText(leftText, MARGIN, PAGE_HEIGHT - 21f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(rightText, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 21f, textPaint)
    }
}
