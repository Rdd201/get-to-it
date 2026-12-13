package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.data.QueueItem
import com.example.myapplication.data.RepeatKind
import com.example.myapplication.domain.RecurrenceCalculator
import java.time.DayOfWeek

data class ActionEditorValue(
    val ruleId: Long? = null,
    val title: String = "",
    val estimatedMinutes: Int? = null,
    val repeatKind: RepeatKind = RepeatKind.ONCE,
    val weekdaysMask: Int = 0,
    val monthDay: Int? = null,
)

fun QueueItem.toEditorValue(): ActionEditorValue = ActionEditorValue(
    ruleId = ruleId,
    title = title,
    estimatedMinutes = estimatedMinutes,
    repeatKind = repeatKind,
    weekdaysMask = weekdaysMask,
    monthDay = monthDay,
)

@Composable
fun ActionEditorDialog(
    initial: ActionEditorValue,
    onDismiss: () -> Unit,
    onSave: (ActionEditorValue) -> Unit,
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var minutes by remember(initial) { mutableStateOf(initial.estimatedMinutes) }
    var repeatKind by remember(initial) { mutableStateOf(initial.repeatKind) }
    var weekdaysMask by remember(initial) {
        mutableIntStateOf(
            initial.weekdaysMask.takeIf { it != 0 }
                ?: listOf(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY,
                ).fold(0) { mask, day -> mask or RecurrenceCalculator.weekdayBit(day) },
        )
    }
    var monthDayText by remember(initial) {
        mutableStateOf(initial.monthDay?.toString() ?: "1")
    }

    val monthDay = monthDayText.toIntOrNull()
    val valid = title.trim().isNotEmpty() &&
        (repeatKind != RepeatKind.WEEKDAYS || weekdaysMask != 0) &&
        (repeatKind != RepeatKind.MONTHLY || monthDay in 1..31)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                BilingualText(
                    english = if (initial.ruleId == null) "One small next step" else "Edit action",
                    chinese = if (initial.ruleId == null) "一个小行动" else "编辑行动",
                    primaryStyle = MaterialTheme.typography.headlineMedium,
                )
                if (initial.ruleId != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Changes apply to this series / 修改会作用于整组提醒",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Action / 行动") },
                    placeholder = { Text("Open the document / 打开文档") },
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(18.dp))
                FieldLabel("Time box / 预计时长")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = minutes == null,
                        onClick = { minutes = null },
                        label = { Text("Open / 不限") },
                    )
                    listOf(2, 5, 10).forEach { option ->
                        FilterChip(
                            selected = minutes == option,
                            onClick = { minutes = option },
                            label = { Text("$option min / $option 分钟") },
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                FieldLabel("Repeat / 重复")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RepeatKind.entries.forEach { kind ->
                        FilterChip(
                            selected = repeatKind == kind,
                            onClick = { repeatKind = kind },
                            label = { Text(repeatLabel(kind)) },
                        )
                    }
                }
                if (repeatKind == RepeatKind.WEEKDAYS) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        WeekdayOptions.forEach { (day, label) ->
                            val bit = RecurrenceCalculator.weekdayBit(day)
                            FilterChip(
                                selected = weekdaysMask and bit != 0,
                                onClick = { weekdaysMask = weekdaysMask xor bit },
                                label = { Text(label) },
                            )
                        }
                    }
                }
                if (repeatKind == RepeatKind.MONTHLY) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = monthDayText,
                        onValueChange = { value ->
                            monthDayText = value.filter(Char::isDigit).take(2)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Day of month / 每月几号") },
                        isError = monthDay == null || monthDay !in 1..31,
                        supportingText = { Text("1–31; missing dates are skipped / 不存在的日期会跳过") },
                    )
                }
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel / 取消")
                    }
                    Button(
                        enabled = valid,
                        onClick = {
                            onSave(
                                ActionEditorValue(
                                    ruleId = initial.ruleId,
                                    title = title.trim(),
                                    estimatedMinutes = minutes,
                                    repeatKind = repeatKind,
                                    weekdaysMask = if (repeatKind == RepeatKind.WEEKDAYS) {
                                        weekdaysMask
                                    } else {
                                        0
                                    },
                                    monthDay = if (repeatKind == RepeatKind.MONTHLY) {
                                        monthDay
                                    } else {
                                        null
                                    },
                                ),
                            )
                        },
                    ) {
                        Text("Save / 保存")
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewDialog(
    actionTitle: String,
    onDismiss: () -> Unit,
    onComplete: (String) -> Unit,
) {
    var review by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BilingualText(
                english = "Done. What changed?",
                chinese = "完成了。留下了什么？",
                primaryStyle = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                Text(
                    text = actionTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = review,
                    onValueChange = { review = it.take(500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("One sentence / 一句话复盘") },
                    minLines = 3,
                    supportingText = { Text("${review.length} / 500") },
                )
            }
        },
        confirmButton = {
            Button(
                enabled = review.isNotBlank(),
                onClick = { onComplete(review) },
            ) {
                Text("Complete / 完成")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not yet / 还没")
            }
        },
    )
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

private fun repeatLabel(kind: RepeatKind): String = when (kind) {
    RepeatKind.ONCE -> "Once / 一次"
    RepeatKind.DAILY -> "Daily / 每天"
    RepeatKind.WEEKDAYS -> "Weekdays / 星期"
    RepeatKind.MONTHLY -> "Monthly / 每月"
}

private val WeekdayOptions = listOf(
    DayOfWeek.MONDAY to "M",
    DayOfWeek.TUESDAY to "T",
    DayOfWeek.WEDNESDAY to "W",
    DayOfWeek.THURSDAY to "T",
    DayOfWeek.FRIDAY to "F",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "S",
)
