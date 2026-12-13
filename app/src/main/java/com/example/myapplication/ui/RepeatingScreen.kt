package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.ActionRuleEntity
import com.example.myapplication.data.RepeatKind
import java.time.DayOfWeek

@Composable
fun RepeatingScreen(
    rules: List<ActionRuleEntity>,
    onBack: () -> Unit,
    viewModel: MainViewModel,
) {
    var editor by remember { mutableStateOf<ActionEditorValue?>(null) }
    var deleting by remember { mutableStateOf<ActionRuleEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BackHeader(
                english = "Repeating actions",
                chinese = "重复行动",
                onBack = onBack,
            )
        }
        item {
            Text(
                text = "Rules stay here until they are due. Due instances join the queue. / 规则到日期后才进入队列。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Button(
                onClick = {
                    editor = ActionEditorValue(repeatKind = RepeatKind.DAILY)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("+ New repeating action / 新建重复行动")
            }
        }
        if (rules.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No repeating rules yet. / 还没有重复规则。",
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(rules, key = ActionRuleEntity::id) { rule ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = rule.title,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = ruleSummary(rule),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = { editor = rule.toEditorValue() },
                    ) {
                        Text("Edit / 编辑")
                    }
                    TextButton(onClick = { deleting = rule }) {
                        Text("Delete / 删除")
                    }
                }
            }
        }
    }

    editor?.let { value ->
        ActionEditorDialog(
            initial = value,
            onDismiss = { editor = null },
            onSave = { edited ->
                if (edited.ruleId == null) {
                    viewModel.addAction(
                        edited.title,
                        edited.estimatedMinutes,
                        edited.repeatKind,
                        edited.weekdaysMask,
                        edited.monthDay,
                    )
                } else {
                    viewModel.updateAction(
                        edited.ruleId,
                        edited.title,
                        edited.estimatedMinutes,
                        edited.repeatKind,
                        edited.weekdaysMask,
                        edited.monthDay,
                    )
                }
                editor = null
            },
        )
    }

    deleting?.let { rule ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete repeating action? / 删除重复行动？") },
            text = {
                Text(
                    "Choose whether to remove already-generated pending instances. Completed history is kept. / 已完成记录会保留。",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRule(rule.id, removePending = true)
                        deleting = null
                    },
                ) {
                    Text("Remove pending too / 连待办删除")
                }
            },
            dismissButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(
                        onClick = {
                            viewModel.deleteRule(rule.id, removePending = false)
                            deleting = null
                        },
                    ) {
                        Text("Stop future only / 仅停止未来")
                    }
                    TextButton(onClick = { deleting = null }) {
                        Text("Cancel / 取消")
                    }
                }
            },
        )
    }
}

private fun ActionRuleEntity.toEditorValue(): ActionEditorValue = ActionEditorValue(
    ruleId = id,
    title = title,
    estimatedMinutes = estimatedMinutes,
    repeatKind = repeatKind,
    weekdaysMask = weekdaysMask,
    monthDay = monthDay,
)

private fun ruleSummary(rule: ActionRuleEntity): String {
    val repeat = when (rule.repeatKind) {
        RepeatKind.ONCE -> "Once / 一次"
        RepeatKind.DAILY -> "Every day / 每天"
        RepeatKind.WEEKDAYS -> DayOfWeek.entries
            .filter { com.example.myapplication.domain.RecurrenceCalculator.matchesWeekday(
                rule.weekdaysMask,
                it,
            ) }
            .joinToString(" · ") { it.name.take(3) }
        RepeatKind.MONTHLY -> "Day ${rule.monthDay} each month / 每月 ${rule.monthDay} 日"
    }
    val duration = rule.estimatedMinutes?.let { " · $it min" } ?: ""
    return repeat + duration
}
