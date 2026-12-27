package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WealthDao {
    // 365 Challenge Days
    @Query("SELECT * FROM challenge_days ORDER BY dayNumber ASC")
    fun observeAllDays(): Flow<List<ChallengeDayEntity>>

    @Query("SELECT * FROM challenge_days ORDER BY dayNumber ASC")
    suspend fun getAllDaysOnce(): List<ChallengeDayEntity>

    @Query("SELECT * FROM challenge_days WHERE dayNumber = :dayNumber LIMIT 1")
    suspend fun getDayOnce(dayNumber: Int): ChallengeDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(day: ChallengeDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDays(days: List<ChallengeDayEntity>)

    @Query("DELETE FROM challenge_days")
    suspend fun clearAllDays()

    // Mutual Fund Entries
    @Query("SELECT * FROM mutual_fund_entries ORDER BY timestamp DESC, id DESC")
    fun observeMutualFundEntries(): Flow<List<MutualFundEntryEntity>>

    @Query("SELECT * FROM mutual_fund_entries ORDER BY timestamp DESC, id DESC")
    suspend fun getMutualFundEntriesOnce(): List<MutualFundEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMutualFundEntry(entry: MutualFundEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMutualFundEntries(entries: List<MutualFundEntryEntity>)

    @Query("DELETE FROM mutual_fund_entries WHERE id = :id")
    suspend fun deleteMutualFundEntry(id: Long)

    @Query("DELETE FROM mutual_fund_entries")
    suspend fun clearMutualFundEntries()

    // Savings Goals
    @Query("SELECT * FROM savings_goals ORDER BY isDefault DESC, createdAtMillis ASC, id ASC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY isDefault DESC, createdAtMillis ASC, id ASC")
    suspend fun getGoalsOnce(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoalEntity): Long

    @Query("DELETE FROM savings_goals WHERE id = :goalId")
    suspend fun deleteGoal(goalId: Long)

    @Query("DELETE FROM savings_goals")
    suspend fun clearGoals()

    // Goal Contributions
    @Query("SELECT * FROM goal_contributions ORDER BY timestamp DESC, id DESC")
    fun observeAllContributions(): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllContributionsOnce(): List<GoalContributionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContribution(contribution: GoalContributionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContributions(contributions: List<GoalContributionEntity>)

    @Query("DELETE FROM goal_contributions WHERE id = :id")
    suspend fun deleteContribution(id: Long)

    @Query("DELETE FROM goal_contributions")
    suspend fun clearContributions()
}
