package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

data class Month2027Info(
    val index: Int, // 0..11
    val shortName: String,
    val fullName: String,
    val daysCount: Int,
    val startDayOfYear: Int, // 1-based inclusive
    val endDayOfYear: Int // 1-based inclusive
)

data class ProjectionResult(
    val days: Int,
    val annualRatePercent: Double,
    val progressivePrincipal: Double,
    val progressiveCompounded: Double,
    val avgDailyRate: Double,
    val avgPrincipal: Double,
    val avgCompounded: Double
)

enum class StreakStatus {
    NOT_STARTED,
    DONE_TODAY,
    DUE_TODAY,
    MISSED
}

data class StreakState(
    val status: StreakStatus = StreakStatus.NOT_STARTED,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val targetDayNumber: Int = 1,
    val milestoneTarget: Int = 7,
    val lastPaidDayNumber: Int? = null
) {
    val milestoneProgress: Float
        get() = if (milestoneTarget <= 0) 0f else (currentStreak.toFloat() / milestoneTarget.toFloat()).coerceIn(0f, 1f)
}

object ChallengeCalendar {
    const val TOTAL_DAYS = 365
    const val TARGET_TOTAL_AMOUNT = 66795 // 365 * 366 / 2

    val months2027: List<Month2027Info> = buildList {
        val names = listOf(
            "Jan" to "January", "Feb" to "February", "Mar" to "March",
            "Apr" to "April", "May" to "May", "Jun" to "June",
            "Jul" to "July", "Aug" to "August", "Sep" to "September",
            "Oct" to "October", "Nov" to "November", "Dec" to "December"
        )
        val dayCounts = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var cursor = 1
        names.forEachIndexed { idx, (short, full) ->
            val count = dayCounts[idx]
            add(
                Month2027Info(
                    index = idx,
                    shortName = short,
                    fullName = full,
                    daysCount = count,
                    startDayOfYear = cursor,
                    endDayOfYear = cursor + count - 1
                )
            )
            cursor += count
        }
    }

    private val SHORT_DATES: Array<String> = Array(TOTAL_DAYS + 1) { day ->
        if (day == 0) "" else {
            val month = months2027.first { day in it.startDayOfYear..it.endDayOfYear }
            val dom = day - month.startDayOfYear + 1
            "${month.shortName} $dom"
        }
    }

    private val RUPEE_LABELS: Array<String> = Array(TOTAL_DAYS + 1) { day ->
        "₹$day"
    }

    fun getMonthForDay(dayNumber: Int): Month2027Info {
        val clamped = dayNumber.coerceIn(1, TOTAL_DAYS)
        return months2027.first { clamped in it.startDayOfYear..it.endDayOfYear }
    }

    fun formatShortDate(dayNumber: Int): String {
        return SHORT_DATES[dayNumber.coerceIn(1, TOTAL_DAYS)]
    }

    fun rupeeLabel(dayNumber: Int): String {
        return RUPEE_LABELS[dayNumber.coerceIn(1, TOTAL_DAYS)]
    }

    fun formatFullDate(dayNumber: Int): String {
        val month = getMonthForDay(dayNumber)
        val dom = dayNumber - month.startDayOfYear + 1
        return "${month.fullName} $dom, 2027"
    }

    /**
     * Maps current system date to a 1..365 challenge day index.
     * In 2027, this is the exact day of year. Outside 2027, it safely maps
     * day-of-year (clamped to 365) so daily reminders and "Mark Today" always work.
     */
    fun getTodayChallengeDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.DAY_OF_YEAR).coerceIn(1, TOTAL_DAYS)
    }

    fun calculateStreaks(paidDays: Set<Int>, todayDay: Int): Pair<Int, Int> {
        var best = 0
        var run = 0
        for (d in 1..TOTAL_DAYS) {
            if (paidDays.contains(d)) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }
        // Current streak ending today (or yesterday if today isn't paid yet)
        var current = 0
        val startCheck = when {
            paidDays.contains(todayDay) -> todayDay
            todayDay > 1 && paidDays.contains(todayDay - 1) -> todayDay - 1
            else -> 0
        }
        if (startCheck > 0) {
            var d = startCheck
            while (d >= 1 && paidDays.contains(d)) {
                current++
                d--
            }
        }
        return current to best
    }

    /** Returns a local-timezone day counter (days since 1970-01-01 adjusted by timezone offset) */
    fun localDayEpoch(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val offsetMillis = cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)
        return Math.floorDiv(nowMillis + offsetMillis, 86_400_000L)
    }

    /** Finds the next unpaid calendar day strictly after [afterDay], or falls back to first unpaid day in 1..365 */
    fun nextUnpaidDayAfter(paidDays: Set<Int>, afterDay: Int?): Int {
        if (paidDays.size >= TOTAL_DAYS) return TOTAL_DAYS
        val start = ((afterDay ?: 0) + 1).coerceIn(1, TOTAL_DAYS)
        for (d in start..TOTAL_DAYS) {
            if (!paidDays.contains(d)) return d
        }
        for (d in 1 until start) {
            if (!paidDays.contains(d)) return d
        }
        return start
    }

    fun nextStreakMilestone(currentStreak: Int): Int {
        return listOf(7, 30, 90, 180, 365).firstOrNull { currentStreak < it } ?: 365
    }

    fun buildStreakState(
        paidDays: Set<Int>,
        streakCount: Int,
        bestStreak: Int,
        lastStreakDateEpoch: Long,
        lastCompletedChallengeDay: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): StreakState {
        val todayEpoch = localDayEpoch(nowMillis)
        val effectiveLastDay = if (lastCompletedChallengeDay in 1..TOTAL_DAYS) {
            lastCompletedChallengeDay
        } else {
            paidDays.maxOrNull()
        }
        val nextUnpaid = nextUnpaidDayAfter(paidDays, effectiveLastDay)

        val status = when {
            lastStreakDateEpoch <= 0L && paidDays.isEmpty() -> StreakStatus.NOT_STARTED
            lastStreakDateEpoch == todayEpoch -> StreakStatus.DONE_TODAY
            lastStreakDateEpoch <= 0L -> StreakStatus.DUE_TODAY
            todayEpoch - lastStreakDateEpoch == 1L -> StreakStatus.DUE_TODAY
            else -> StreakStatus.MISSED
        }

        val resolvedStreak = streakCount.coerceAtLeast(0)
        val resolvedBest = maxOf(bestStreak, resolvedStreak)
        return StreakState(
            status = status,
            currentStreak = resolvedStreak,
            bestStreak = resolvedBest,
            targetDayNumber = nextUnpaid,
            milestoneTarget = nextStreakMilestone(resolvedStreak),
            lastPaidDayNumber = effectiveLastDay
        )
    }

    fun calculateProjection(
        days: Int,
        annualRatePercent: Double,
        currentAverageDaily: Double
    ): ProjectionResult {
        val safeDays = days.coerceIn(1, 20000)
        val safeRate = annualRatePercent.coerceIn(0.0, 50.0)
        val dailyRate = safeRate / 100.0 / 365.0
        val avgDaily = if (currentAverageDaily > 0.0) currentAverageDaily else 183.0

        val progPrincipal = safeDays.toDouble() * (safeDays + 1).toDouble() / 2.0
        var progCompounded = 0.0
        var avgCompounded = 0.0
        val avgPrincipal = avgDaily * safeDays

        // Iterative daily compounding (fast even for 20,000 days)
        for (day in 1..safeDays) {
            progCompounded = progCompounded * (1.0 + dailyRate) + day.toDouble()
            avgCompounded = avgCompounded * (1.0 + dailyRate) + avgDaily
        }

        // Guard against any floating edge cases
        if (safeRate == 0.0) {
            progCompounded = progPrincipal
            avgCompounded = avgPrincipal
        }

        return ProjectionResult(
            days = safeDays,
            annualRatePercent = safeRate,
            progressivePrincipal = progPrincipal,
            progressiveCompounded = progCompounded,
            avgDailyRate = avgDaily,
            avgPrincipal = avgPrincipal,
            avgCompounded = avgCompounded
        )
    }

    data class LiveProjectionResult(
        val days: Int,
        val annualRatePercent: Double,
        val startingBalance: Double,
        val dailyAddition: Double,
        val futureAdditions: Double,
        val totalPrincipal: Double,
        val estimatedReturns: Double,
        val projectedTotal: Double
    )

    fun calculateLiveProjection(
        startingBalance: Double,
        dailyAddition: Double,
        days: Int,
        annualRatePercent: Double
    ): LiveProjectionResult {
        val safeStart = startingBalance.coerceAtLeast(0.0)
        val safeDaily = dailyAddition.coerceAtLeast(0.0)
        val safeDays = days.coerceIn(1, 20000)
        val safeRate = annualRatePercent.coerceIn(0.0, 50.0)
        val dailyRate = safeRate / 100.0 / 365.0

        var balance = safeStart
        for (day in 1..safeDays) {
            balance = balance * (1.0 + dailyRate) + safeDaily
        }
        val futureAdd = safeDaily * safeDays
        val totalPrincipal = safeStart + futureAdd
        val finalTotal = if (safeRate == 0.0) totalPrincipal else balance
        val returns = (finalTotal - totalPrincipal).coerceAtLeast(0.0)

        return LiveProjectionResult(
            days = safeDays,
            annualRatePercent = safeRate,
            startingBalance = safeStart,
            dailyAddition = safeDaily,
            futureAdditions = futureAdd,
            totalPrincipal = totalPrincipal,
            estimatedReturns = returns,
            projectedTotal = finalTotal
        )
    }

    /** Returns list of (progressFraction 0..1, projectedTotal, totalPrincipal) for growth curve chart */
    fun buildLiveGrowthCurvePoints(
        startingBalance: Double,
        dailyAddition: Double,
        days: Int,
        annualRatePercent: Double,
        steps: Int = 24
    ): List<Triple<Float, Double, Double>> {
        val safeStart = startingBalance.coerceAtLeast(0.0)
        val safeDaily = dailyAddition.coerceAtLeast(0.0)
        val safeDays = days.coerceIn(1, 20000)
        val dailyRate = annualRatePercent.coerceIn(0.0, 50.0) / 100.0 / 365.0

        val points = ArrayList<Triple<Float, Double, Double>>(steps + 1)
        points.add(Triple(0f, safeStart, safeStart))

        var balance = safeStart
        var principal = safeStart
        val sampleInterval = (safeDays.toFloat() / steps.toFloat()).coerceAtLeast(1f)
        var nextSample = sampleInterval

        for (day in 1..safeDays) {
            balance = balance * (1.0 + dailyRate) + safeDaily
            principal += safeDaily
            if (day >= nextSample || day == safeDays) {
                points.add(Triple(day.toFloat() / safeDays.toFloat(), balance, principal))
                nextSample += sampleInterval
            }
        }
        return points
    }

    /** Computes compact yearly checkpoints for rendering the compounding curve chart */
    fun buildGrowthCurvePoints(
        days: Int,
        annualRatePercent: Double,
        currentAverageDaily: Double,
        steps: Int = 24
    ): List<Triple<Float, Double, Double>> {
        val safeDays = days.coerceIn(1, 20000)
        val dailyRate = annualRatePercent.coerceIn(0.0, 50.0) / 100.0 / 365.0
        val avgDaily = if (currentAverageDaily > 0.0) currentAverageDaily else 183.0
        val result = ArrayList<Triple<Float, Double, Double>>(steps + 1)
        result.add(Triple(0f, 0.0, 0.0))

        var progComp = 0.0
        var avgComp = 0.0
        val sampleInterval = (safeDays.toFloat() / steps.toFloat()).coerceAtLeast(1f)
        var nextSample = sampleInterval

        for (day in 1..safeDays) {
            progComp = progComp * (1.0 + dailyRate) + day.toDouble()
            avgComp = avgComp * (1.0 + dailyRate) + avgDaily
            if (day >= nextSample || day == safeDays) {
                result.add(Triple(day.toFloat() / safeDays.toFloat(), progComp, avgComp))
                nextSample += sampleInterval
            }
        }
        return result
    }

    fun formatInr(amount: Double, showDecimals: Boolean = false): String {
        val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
        if (showDecimals) {
            formatter.minimumFractionDigits = 2
            formatter.maximumFractionDigits = 2
            return "₹${formatter.format(amount)}"
        } else {
            formatter.maximumFractionDigits = 0
            return "₹${formatter.format(amount.roundToLong())}"
        }
    }

    fun formatInrCompact(amount: Double): String {
        return when {
            amount >= 10_000_000 -> String.format(Locale.US, "₹%.2f Cr", amount / 10_000_000.0)
            amount >= 100_000 -> String.format(Locale.US, "₹%.2f L", amount / 100_000.0)
            else -> formatInr(amount)
        }
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatShortTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatTime12Hour(hour24: Int, minute: Int): String {
        val period = if (hour24 >= 12) "PM" else "AM"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, minute, period)
    }

    /** Sanity compound helper for quick verification */
    fun compoundEstimate(principal: Double, annualRate: Double, years: Double): Double {
        return principal * (1.0 + annualRate / 100.0).pow(years)
    }
}
