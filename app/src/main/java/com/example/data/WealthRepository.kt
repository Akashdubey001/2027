package com.example.data

import androidx.room.withTransaction
import com.example.util.ChallengeCalendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject

data class GoalWithContributions(
    val goal: SavingsGoalEntity,
    val contributions: List<GoalContributionEntity>,
    val savedAmount: Double
) {
    val remainingAmount: Double get() = (goal.targetAmount - savedAmount).coerceAtLeast(0.0)
    val progressFraction: Float
        get() = if (goal.targetAmount <= 0.0) 0f else (savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
    val percentageInt: Int get() = (progressFraction * 100f).toInt()
    val isAchieved: Boolean get() = goal.targetAmount > 0.0 && savedAmount >= goal.targetAmount
}

data class WealthSnapshot(
    val days: List<ChallengeDayEntity>,
    val paidDaysSet: Set<Int>,
    val mutualFundEntries: List<MutualFundEntryEntity>,
    val goalsWithContributions: List<GoalWithContributions>,
    val settings: UserSettings
) {
    val gridSaved: Double get() = paidDaysSet.sum().toDouble()
    val gridRemaining: Double get() = (ChallengeCalendar.TARGET_TOTAL_AMOUNT - gridSaved).coerceAtLeast(0.0)
    val daysCompleted: Int get() = paidDaysSet.size
    val mutualFundTotal: Double get() = mutualFundEntries.sumOf { it.amount }
    val goalsTotal: Double get() = goalsWithContributions.sumOf { it.savedAmount }
    val totalNetWealth: Double get() = gridSaved + mutualFundTotal + goalsTotal
    val averageDailyGridSaving: Double
        get() = if (daysCompleted == 0) 0.0 else gridSaved / daysCompleted.toDouble()
}

enum class DayUndoState {
    UNPAID,
    UNDOABLE,
    LOCKED
}

data class WidgetSummaryData(
    val totalNetWealth: Double,
    val daysCompleted: Int,
    val streakState: com.example.util.StreakState
)

class WealthRepository(
    private val database: WealthDatabase,
    private val preferences: WealthPreferences
) {
    companion object {
        const val UNDO_WINDOW_MILLIS: Long = 60L * 60L * 1000L

        fun getDayUndoState(
            isPaid: Boolean,
            paidAtMillis: Long?,
            nowMillis: Long = System.currentTimeMillis()
        ): DayUndoState {
            if (!isPaid) return DayUndoState.UNPAID
            if (paidAtMillis == null || paidAtMillis <= 0L) return DayUndoState.LOCKED
            val elapsed = nowMillis - paidAtMillis
            return if (elapsed in 0L until UNDO_WINDOW_MILLIS) {
                DayUndoState.UNDOABLE
            } else {
                DayUndoState.LOCKED
            }
        }

        fun remainingUndoMinutes(
            paidAtMillis: Long?,
            nowMillis: Long = System.currentTimeMillis()
        ): Int {
            if (paidAtMillis == null || paidAtMillis <= 0L) return 0
            val remainingMillis = (UNDO_WINDOW_MILLIS - (nowMillis - paidAtMillis)).coerceAtLeast(0L)
            if (remainingMillis <= 0L) return 0
            return ((remainingMillis + 59_999L) / 60_000L).toInt().coerceIn(1, 60)
        }
    }

    private val dao = database.wealthDao()

    val wealthSnapshotFlow: Flow<WealthSnapshot> = combine(
        dao.observeAllDays(),
        dao.observeMutualFundEntries(),
        dao.observeGoals(),
        dao.observeAllContributions(),
        preferences.settingsFlow
    ) { days, mfEntries, goals, contributions, settings ->
        val paidSet = days.filter { it.isPaid }.map { it.dayNumber }.toSet()
        val contribByGoal = contributions.groupBy { it.goalId }
        val goalsWithContribs = goals.map { goal ->
            val list = contribByGoal[goal.id].orEmpty()
            GoalWithContributions(
                goal = goal,
                contributions = list,
                savedAmount = list.sumOf { it.amount }
            )
        }
        WealthSnapshot(
            days = days,
            paidDaysSet = paidSet,
            mutualFundEntries = mfEntries,
            goalsWithContributions = goalsWithContribs,
            settings = settings
        )
    }

    suspend fun ensureInitialized() {
        database.withTransaction {
            val existingDays = dao.getAllDaysOnce()
            if (existingDays.size < ChallengeCalendar.TOTAL_DAYS) {
                val existingMap = existingDays.associateBy { it.dayNumber }
                val allDays = (1..ChallengeCalendar.TOTAL_DAYS).map { d ->
                    existingMap[d] ?: ChallengeDayEntity(dayNumber = d, isPaid = false)
                }
                dao.upsertDays(allDays)
            }
            val existingGoals = dao.getGoalsOnce()
            if (existingGoals.isEmpty()) {
                dao.insertGoal(
                    SavingsGoalEntity(
                        name = "Emergency Fund",
                        targetAmount = 50000.0,
                        colorKey = "emerald",
                        iconKey = "shield",
                        isDefault = true
                    )
                )
                dao.insertGoal(
                    SavingsGoalEntity(
                        name = "Travel 2028",
                        targetAmount = 30000.0,
                        colorKey = "blue",
                        iconKey = "flight",
                        isDefault = true
                    )
                )
            }
        }
    }

    suspend fun toggleDayPaid(dayNumber: Int): Boolean {
        val validDay = dayNumber.coerceIn(1, ChallengeCalendar.TOTAL_DAYS)
        val current = dao.getDayOnce(validDay)
        val isCurrentlyPaid = current?.isPaid ?: false
        if (!isCurrentlyPaid) {
            markDayPaid(validDay, paid = true)
            return true
        }
        val result = undoDayPayment(validDay)
        return result.isFailure
    }

    /**
     * Marks a day as paid (with undo timestamp + streak snapshot) or unmarks it directly.
     * Returns true if the day was newly transitioned to paid.
     */
    suspend fun markDayPaid(dayNumber: Int, paid: Boolean = true): Boolean {
        val validDay = dayNumber.coerceIn(1, ChallengeCalendar.TOTAL_DAYS)
        val existing = dao.getDayOnce(validDay)
        if (paid && existing?.isPaid == true) {
            return false
        }
        val now = System.currentTimeMillis()
        dao.upsertDay(
            ChallengeDayEntity(
                dayNumber = validDay,
                isPaid = paid,
                paidAtMillis = if (paid) now else null
            )
        )
        if (paid) {
            recordStreakCompletion(validDay, now)
            return true
        }
        return false
    }

    /**
     * Undoes a paid day ONLY if it is still within the 60-minute undo window.
     * Safely rolls back today's streak if no other day remains paid today.
     */
    suspend fun undoDayPayment(
        dayNumber: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        val validDay = dayNumber.coerceIn(1, ChallengeCalendar.TOTAL_DAYS)
        val existing = dao.getDayOnce(validDay)
            ?: return Result.failure(IllegalStateException("Day $validDay not found"))
        if (!existing.isPaid) {
            return Result.failure(IllegalStateException("Day $validDay is not paid"))
        }
        val undoState = getDayUndoState(existing.isPaid, existing.paidAtMillis, nowMillis)
        if (undoState != DayUndoState.UNDOABLE) {
            return Result.failure(IllegalStateException("Day $validDay is permanently locked"))
        }

        dao.upsertDay(
            ChallengeDayEntity(
                dayNumber = validDay,
                isPaid = false,
                paidAtMillis = null
            )
        )

        val todayEpoch = ChallengeCalendar.localDayEpoch(nowMillis)
        val settings = preferences.getSettingsOnce()
        val remainingPaidToday = dao.getAllDaysOnce().any { day ->
            day.isPaid && day.paidAtMillis != null &&
                ChallengeCalendar.localDayEpoch(day.paidAtMillis) == todayEpoch
        }

        if (!remainingPaidToday && settings.streakAwardedDateEpoch == todayEpoch) {
            preferences.restorePreviousStreak()
        } else if (settings.lastCompletedChallengeDay == validDay) {
            val maxPaidDay = dao.getAllDaysOnce()
                .filter { it.isPaid }
                .maxOfOrNull { it.dayNumber } ?: 0
            preferences.updateStreakProgress(
                streakCount = settings.streakCount,
                bestStreak = settings.bestStreak,
                lastStreakDateEpoch = settings.lastStreakDateEpoch,
                lastCompletedChallengeDay = maxPaidDay
            )
        }

        return Result.success("Day $validDay undone")
    }

    private suspend fun recordStreakCompletion(dayNumber: Int, nowMillis: Long) {
        val settings = preferences.getSettingsOnce()
        val todayEpoch = ChallengeCalendar.localDayEpoch(nowMillis)
        val isFirstPaymentToday = settings.lastStreakDateEpoch != todayEpoch
        val newStreak = if (!isFirstPaymentToday) {
            settings.streakCount.coerceAtLeast(1)
        } else {
            // Awards +1 streak on consecutive day OR restores & continues (+1) when catching up after a miss
            settings.streakCount.coerceAtLeast(0) + 1
        }
        val newBest = maxOf(settings.bestStreak, newStreak)
        val newLastDay = maxOf(settings.lastCompletedChallengeDay, dayNumber)

        if (isFirstPaymentToday) {
            preferences.updateStreakWithSnapshot(
                newStreakCount = newStreak,
                newBestStreak = newBest,
                newLastStreakDateEpoch = todayEpoch,
                newLastCompletedChallengeDay = newLastDay,
                prevStreakCount = settings.streakCount,
                prevBestStreak = settings.bestStreak,
                prevLastStreakDateEpoch = settings.lastStreakDateEpoch,
                prevLastCompletedChallengeDay = settings.lastCompletedChallengeDay,
                awardedDayNumber = dayNumber,
                awardedDateEpoch = todayEpoch
            )
        } else {
            preferences.updateStreakProgress(
                streakCount = newStreak,
                bestStreak = newBest,
                lastStreakDateEpoch = todayEpoch,
                lastCompletedChallengeDay = newLastDay
            )
        }
    }

    suspend fun getStreakStateOnce(nowMillis: Long = System.currentTimeMillis()): com.example.util.StreakState {
        val settings = preferences.getSettingsOnce()
        val paidSet = dao.getAllDaysOnce().filter { it.isPaid }.map { it.dayNumber }.toSet()
        return ChallengeCalendar.buildStreakState(
            paidDays = paidSet,
            streakCount = settings.streakCount,
            bestStreak = settings.bestStreak,
            lastStreakDateEpoch = settings.lastStreakDateEpoch,
            lastCompletedChallengeDay = settings.lastCompletedChallengeDay,
            nowMillis = nowMillis
        )
    }

    suspend fun getWidgetSummaryOnce(nowMillis: Long = System.currentTimeMillis()): WidgetSummaryData {
        val settings = preferences.getSettingsOnce()
        val days = dao.getAllDaysOnce()
        val paidSet = days.filter { it.isPaid }.map { it.dayNumber }.toSet()
        val gridTotal = paidSet.sum().toDouble()
        val mfTotal = dao.getMutualFundEntriesOnce().sumOf { it.amount }
        val goalsTotal = dao.getAllContributionsOnce().sumOf { it.amount }
        val streakState = ChallengeCalendar.buildStreakState(
            paidDays = paidSet,
            streakCount = settings.streakCount,
            bestStreak = settings.bestStreak,
            lastStreakDateEpoch = settings.lastStreakDateEpoch,
            lastCompletedChallengeDay = settings.lastCompletedChallengeDay,
            nowMillis = nowMillis
        )
        return WidgetSummaryData(
            totalNetWealth = gridTotal + mfTotal + goalsTotal,
            daysCompleted = paidSet.size,
            streakState = streakState
        )
    }

    suspend fun addMutualFundEntry(amount: Double, label: String) {
        if (amount <= 0.0) return
        dao.insertMutualFundEntry(
            MutualFundEntryEntity(
                amount = amount,
                label = label.ifBlank { "Top-up" },
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMutualFundEntry(id: Long) {
        dao.deleteMutualFundEntry(id)
    }

    suspend fun addSavingsGoal(
        name: String,
        targetAmount: Double,
        colorKey: String,
        iconKey: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || targetAmount <= 0.0) return
        dao.insertGoal(
            SavingsGoalEntity(
                name = cleanName,
                targetAmount = targetAmount,
                colorKey = colorKey,
                iconKey = iconKey,
                isDefault = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGoal(goalId: Long) {
        dao.deleteGoal(goalId)
    }

    suspend fun addGoalContribution(goalId: Long, amount: Double, note: String = "") {
        if (amount <= 0.0) return
        dao.insertContribution(
            GoalContributionEntity(
                goalId = goalId,
                amount = amount,
                note = note.trim(),
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGoalContribution(contributionId: Long) {
        dao.deleteContribution(contributionId)
    }

    // Settings mutations
    suspend fun setNotificationsEnabled(enabled: Boolean) =
        preferences.setNotificationsEnabled(enabled)

    suspend fun setMorningTime(hour: Int, minute: Int) =
        preferences.setMorningTime(hour, minute)

    suspend fun setEveningTime(hour: Int, minute: Int) =
        preferences.setEveningTime(hour, minute)

    suspend fun setMonthlyIncome(income: Double) =
        preferences.setMonthlyIncome(income)

    suspend fun setProjectionParams(days: Int, ratePercent: Double) =
        preferences.setProjectionParams(days, ratePercent)

    suspend fun setThemeMode(mode: ThemeMode) =
        preferences.setThemeMode(mode)

    suspend fun getSettingsOnce(): UserSettings = preferences.getSettingsOnce()

    suspend fun isDayPaidOnce(dayNumber: Int): Boolean {
        return dao.getDayOnce(dayNumber.coerceIn(1, ChallengeCalendar.TOTAL_DAYS))?.isPaid == true
    }

    // JSON Backup & Restore
    suspend fun exportBackupJson(): String {
        val days = dao.getAllDaysOnce()
        val mf = dao.getMutualFundEntriesOnce()
        val goals = dao.getGoalsOnce()
        val contribs = dao.getAllContributionsOnce()
        val settings = preferences.getSettingsOnce()

        val root = JSONObject().apply {
            put("app", "2027 Wealth Challenge")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())

            put("days", JSONArray().apply {
                days.filter { it.isPaid }.forEach { d ->
                    put(JSONObject().apply {
                        put("dayNumber", d.dayNumber)
                        put("isPaid", true)
                        put("paidAtMillis", d.paidAtMillis ?: JSONObject.NULL)
                    })
                }
            })

            put("mutualFunds", JSONArray().apply {
                mf.forEach { entry ->
                    put(JSONObject().apply {
                        put("id", entry.id)
                        put("amount", entry.amount)
                        put("label", entry.label)
                        put("timestamp", entry.timestamp)
                    })
                }
            })

            put("goals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("targetAmount", g.targetAmount)
                        put("colorKey", g.colorKey)
                        put("iconKey", g.iconKey)
                        put("isDefault", g.isDefault)
                        put("createdAtMillis", g.createdAtMillis)
                    })
                }
            })

            put("goalContributions", JSONArray().apply {
                contribs.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("goalId", c.goalId)
                        put("amount", c.amount)
                        put("note", c.note)
                        put("timestamp", c.timestamp)
                    })
                }
            })

            put("settings", JSONObject().apply {
                put("notificationsEnabled", settings.notificationsEnabled)
                put("morningHour", settings.morningHour)
                put("morningMinute", settings.morningMinute)
                put("eveningHour", settings.eveningHour)
                put("eveningMinute", settings.eveningMinute)
                put("monthlyIncome", settings.monthlyIncome)
                put("projectionDays", settings.projectionDays)
                put("projectionAnnualRate", settings.projectionAnnualRate)
                put("themeMode", settings.themeMode.ordinal)
                put("streakCount", settings.streakCount)
                put("bestStreak", settings.bestStreak)
                put("lastStreakDateEpoch", settings.lastStreakDateEpoch)
                put("lastCompletedChallengeDay", settings.lastCompletedChallengeDay)
            })
        }
        return root.toString(2)
    }

    suspend fun restoreBackupJson(rawJson: String): Result<String> {
        return runCatching {
            val root = JSONObject(rawJson)
            require(root.has("days") || root.has("mutualFunds") || root.has("goals")) {
                "Invalid backup file format"
            }

            val paidMap = mutableMapOf<Int, Long?>()
            root.optJSONArray("days")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val day = obj.optInt("dayNumber", -1)
                    if (day in 1..ChallengeCalendar.TOTAL_DAYS && obj.optBoolean("isPaid", true)) {
                        val paidAt = if (obj.isNull("paidAtMillis")) null else obj.optLong("paidAtMillis")
                        paidMap[day] = paidAt
                    }
                }
            }

            val parsedMf = mutableListOf<MutualFundEntryEntity>()
            root.optJSONArray("mutualFunds")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val amount = obj.optDouble("amount", 0.0)
                    if (amount > 0.0) {
                        parsedMf.add(
                            MutualFundEntryEntity(
                                amount = amount,
                                label = obj.optString("label", "SIP").ifBlank { "SIP" },
                                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }

            val parsedGoals = mutableListOf<Pair<Long, SavingsGoalEntity>>()
            root.optJSONArray("goals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val oldId = obj.optLong("id", i.toLong() + 1)
                    val name = obj.optString("name", "").trim()
                    val target = obj.optDouble("targetAmount", 0.0)
                    if (name.isNotEmpty() && target > 0.0) {
                        parsedGoals.add(
                            oldId to SavingsGoalEntity(
                                name = name,
                                targetAmount = target,
                                colorKey = obj.optString("colorKey", "emerald"),
                                iconKey = obj.optString("iconKey", "savings"),
                                isDefault = obj.optBoolean("isDefault", false),
                                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }

            val parsedContribs = mutableListOf<Triple<Long, Double, Pair<String, Long>>>()
            root.optJSONArray("goalContributions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val oldGoalId = obj.optLong("goalId", -1L)
                    val amount = obj.optDouble("amount", 0.0)
                    if (oldGoalId >= 0 && amount > 0.0) {
                        parsedContribs.add(
                            Triple(
                                oldGoalId,
                                amount,
                                obj.optString("note", "") to obj.optLong("timestamp", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }

            database.withTransaction {
                dao.clearContributions()
                dao.clearGoals()
                dao.clearMutualFundEntries()
                dao.clearAllDays()

                val allDays = (1..ChallengeCalendar.TOTAL_DAYS).map { d ->
                    ChallengeDayEntity(
                        dayNumber = d,
                        isPaid = paidMap.containsKey(d),
                        paidAtMillis = paidMap[d]
                    )
                }
                dao.upsertDays(allDays)

                if (parsedMf.isNotEmpty()) {
                    dao.insertMutualFundEntries(parsedMf)
                }

                if (parsedGoals.isNotEmpty()) {
                    val idMap = mutableMapOf<Long, Long>()
                    parsedGoals.forEach { (oldId, goal) ->
                        val newId = dao.insertGoal(goal)
                        idMap[oldId] = newId
                    }
                    val mappedContribs = parsedContribs.mapNotNull { (oldGoalId, amount, meta) ->
                        val newGoalId = idMap[oldGoalId] ?: return@mapNotNull null
                        GoalContributionEntity(
                            goalId = newGoalId,
                            amount = amount,
                            note = meta.first,
                            timestamp = meta.second
                        )
                    }
                    if (mappedContribs.isNotEmpty()) {
                        dao.insertContributions(mappedContribs)
                    }
                }
            }

            if (parsedGoals.isEmpty()) {
                ensureInitialized()
            }

            root.optJSONObject("settings")?.let { s ->
                val themeOrd = s.optInt("themeMode", ThemeMode.SYSTEM.ordinal)
                preferences.restoreSettings(
                    UserSettings(
                        notificationsEnabled = s.optBoolean("notificationsEnabled", true),
                        morningHour = s.optInt("morningHour", 9),
                        morningMinute = s.optInt("morningMinute", 0),
                        eveningHour = s.optInt("eveningHour", 19).coerceIn(19, 20),
                        eveningMinute = s.optInt("eveningMinute", 30).coerceIn(0, 59),
                        monthlyIncome = s.optDouble("monthlyIncome", 50000.0).coerceAtLeast(0.0),
                        projectionDays = s.optInt("projectionDays", 2000).coerceIn(1, 20000),
                        projectionAnnualRate = s.optDouble("projectionAnnualRate", 7.0).coerceIn(0.0, 50.0),
                        themeMode = ThemeMode.entries.getOrElse(themeOrd) { ThemeMode.SYSTEM },
                        streakCount = s.optInt("streakCount", 0).coerceAtLeast(0),
                        bestStreak = s.optInt("bestStreak", 0).coerceAtLeast(0),
                        lastStreakDateEpoch = s.optLong("lastStreakDateEpoch", 0L),
                        lastCompletedChallengeDay = s.optInt("lastCompletedChallengeDay", 0)
                    )
                )
            }

            "Restored ${paidMap.size} days, ${parsedMf.size} MF logs, and ${parsedGoals.size} goals"
        }
    }

    suspend fun resetAllData() {
        database.withTransaction {
            dao.clearContributions()
            dao.clearGoals()
            dao.clearMutualFundEntries()
            dao.clearAllDays()
        }
        preferences.resetDefaults()
        ensureInitialized()
    }
}
