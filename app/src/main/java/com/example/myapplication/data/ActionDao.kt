package com.example.myapplication.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ActionDao {
    @Query("SELECT * FROM action_rules WHERE is_active = 1 ORDER BY id")
    suspend fun getActiveRules(): List<ActionRuleEntity>

    @Query("SELECT * FROM action_rules WHERE id = :id")
    suspend fun getRule(id: Long): ActionRuleEntity?

    @Query(
        """
        SELECT * FROM action_rules
        WHERE is_active = 1 AND repeat_kind != 'ONCE'
        ORDER BY id
        """,
    )
    fun observeRepeatingRules(): Flow<List<ActionRuleEntity>>

    @Insert
    suspend fun insertRule(rule: ActionRuleEntity): Long

    @Update
    suspend fun updateRule(rule: ActionRuleEntity)

    @Query("UPDATE action_rules SET is_active = 0 WHERE id = :ruleId")
    suspend fun deactivateRule(ruleId: Long)

    @Query("UPDATE action_rules SET generated_through = :through WHERE id = :ruleId")
    suspend fun updateGeneratedThrough(ruleId: Long, through: LocalDate)

    @Query("DELETE FROM action_rules WHERE id = :ruleId")
    suspend fun deleteRule(ruleId: Long)

    @Query(
        """
        SELECT p.id AS occurrenceId,
               p.rule_id AS ruleId,
               r.title AS title,
               r.estimated_minutes AS estimatedMinutes,
               r.repeat_kind AS repeatKind,
               r.weekdays_mask AS weekdaysMask,
               r.month_day AS monthDay,
               p.due_date AS dueDate,
               p.sort_order AS sortOrder
        FROM pending_actions p
        JOIN action_rules r ON r.id = p.rule_id
        ORDER BY p.sort_order ASC, p.id ASC
        """,
    )
    fun observeQueue(): Flow<List<QueueRow>>

    @Query(
        """
        SELECT p.id AS occurrenceId,
               p.rule_id AS ruleId,
               r.title AS title,
               r.estimated_minutes AS estimatedMinutes,
               r.repeat_kind AS repeatKind,
               r.weekdays_mask AS weekdaysMask,
               r.month_day AS monthDay,
               p.due_date AS dueDate,
               p.sort_order AS sortOrder
        FROM pending_actions p
        JOIN action_rules r ON r.id = p.rule_id
        WHERE p.id = :occurrenceId
        """,
    )
    suspend fun getQueueRow(occurrenceId: Long): QueueRow?

    @Query("SELECT * FROM pending_actions ORDER BY sort_order ASC, id ASC")
    suspend fun getPendingActions(): List<PendingActionEntity>

    @Query("SELECT * FROM pending_actions WHERE id = :occurrenceId")
    suspend fun getPendingAction(occurrenceId: Long): PendingActionEntity?

    @Query("SELECT COALESCE(MAX(sort_order), 0) FROM pending_actions")
    suspend fun getMaxSortOrder(): Long

    @Insert
    suspend fun insertPending(action: PendingActionEntity): Long

    @Query("DELETE FROM pending_actions WHERE id = :occurrenceId")
    suspend fun deletePending(occurrenceId: Long)

    @Query("DELETE FROM pending_actions WHERE rule_id = :ruleId")
    suspend fun deletePendingForRule(ruleId: Long)

    @Query("UPDATE pending_actions SET sort_order = :sortOrder WHERE id = :occurrenceId")
    suspend fun updateSortOrder(occurrenceId: Long, sortOrder: Long)

    @Insert
    suspend fun insertCompletion(record: CompletionRecordEntity): Long

    @Query("SELECT * FROM completion_records ORDER BY completed_at DESC, id DESC")
    fun observeCompletions(): Flow<List<CompletionRecordEntity>>

    @Query("SELECT * FROM completion_records ORDER BY completed_at ASC, id ASC")
    suspend fun getAllCompletions(): List<CompletionRecordEntity>

    @Query("UPDATE completion_records SET review_text = :review WHERE id = :id")
    suspend fun updateReview(id: Long, review: String)

    @Query("DELETE FROM completion_records WHERE id = :id")
    suspend fun deleteCompletion(id: Long)

    @Query("DELETE FROM completion_records")
    suspend fun clearCompletions()
}
