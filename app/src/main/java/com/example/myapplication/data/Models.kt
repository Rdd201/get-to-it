package com.example.myapplication.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

enum class RepeatKind {
    ONCE,
    DAILY,
    WEEKDAYS,
    MONTHLY,
}

@Entity(tableName = "action_rules")
data class ActionRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "estimated_minutes")
    val estimatedMinutes: Int?,
    @ColumnInfo(name = "repeat_kind")
    val repeatKind: RepeatKind,
    @ColumnInfo(name = "weekdays_mask")
    val weekdaysMask: Int = 0,
    @ColumnInfo(name = "month_day")
    val monthDay: Int? = null,
    @ColumnInfo(name = "created_on")
    val createdOn: LocalDate,
    @ColumnInfo(name = "generated_through")
    val generatedThrough: LocalDate,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
)

@Entity(
    tableName = "pending_actions",
    foreignKeys = [
        ForeignKey(
            entity = ActionRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["rule_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("rule_id"), Index("sort_order")],
)
data class PendingActionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "rule_id")
    val ruleId: Long,
    @ColumnInfo(name = "due_date")
    val dueDate: LocalDate,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Long,
)

@Entity(
    tableName = "completion_records",
    indices = [Index("completed_at"), Index("rule_id")],
)
data class CompletionRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "rule_id")
    val ruleId: Long?,
    @ColumnInfo(name = "title_snapshot")
    val titleSnapshot: String,
    @ColumnInfo(name = "estimated_minutes_snapshot")
    val estimatedMinutesSnapshot: Int?,
    @ColumnInfo(name = "review_text")
    val reviewText: String,
    @ColumnInfo(name = "due_date")
    val dueDate: LocalDate?,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long,
)

data class QueueRow(
    val occurrenceId: Long,
    val ruleId: Long,
    val title: String,
    val estimatedMinutes: Int?,
    val repeatKind: String,
    val weekdaysMask: Int,
    val monthDay: Int?,
    val dueDate: LocalDate,
    val sortOrder: Long,
)

data class QueueItem(
    val occurrenceId: Long,
    val ruleId: Long,
    val title: String,
    val estimatedMinutes: Int?,
    val repeatKind: RepeatKind,
    val weekdaysMask: Int,
    val monthDay: Int?,
    val dueDate: LocalDate,
    val sortOrder: Long,
)

data class ExecutionStats(
    val todayCount: Int = 0,
    val currentStreak: Int = 0,
    val lastSevenDays: List<DayCompletion> = emptyList(),
)

data class DayCompletion(
    val date: LocalDate,
    val completedCount: Int,
)
