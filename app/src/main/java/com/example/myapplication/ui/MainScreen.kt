package com.example.myapplication.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.myapplication.data.ExecutionStats
import com.example.myapplication.data.QueueItem
import com.example.myapplication.data.RepeatKind
import com.example.myapplication.data.UserSettings
import com.example.myapplication.ui.theme.DoneGreen
import com.example.myapplication.ui.theme.SignalOrange
import com.example.myapplication.ui.theme.SignalOrangeSoft
import java.time.LocalDate
import kotlin.math.roundToInt
import androidx.compose.foundation.BorderStroke

@Composable
fun MainScreen(
    settings: UserSettings,
    queue: List<QueueItem>,
    stats: ExecutionStats,
    notificationsGranted: Boolean,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    viewModel: MainViewModel,
) {
    var editor by remember { mutableStateOf<ActionEditorValue?>(null) }
    var deleting by remember { mutableStateOf<QueueItem?>(null) }
    val current = queue.firstOrNull()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberLazyListState(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                BrandHeader(
                    onHistory = onOpenHistory,
                    onSettings = onOpenSettings,
                )
            }
            item {
                StatsStrip(
                    todayCount = stats.todayCount,
                    streak = stats.currentStreak,
                    lastSevenDays = stats.lastSevenDays,
                )
            }
            if (!notificationsGranted) {
                item {
                    PermissionWarning(onOpenSettings = onOpenNotificationSettings)
                }
            }
            if (settings.isPausedToday()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = "Paused until tomorrow / 已暂停到今天结束",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                if (current == null) {
                    EmptyQueueCard(
                        onAdd = { editor = ActionEditorValue() },
                    )
                } else {
                    CurrentActionCard(
                        item = current,
                        onComplete = { viewModel.openCompletion(current) },
                        onDefer = viewModel::deferTenMinutes,
                    )
                }
            }
            item {
                SectionHeading(
                    english = "On deck",
                    chinese = "队列",
                    action = {
                        TextButton(onClick = { editor = ActionEditorValue() }) {
                            Text("+ Add / 添加")
                        }
                    },
                )
            }
            if (queue.isEmpty()) {
                item {
                    Text(
                        text = "Nothing waiting. Add one next step when you are ready. / 没有待办，准备好时再加一步。",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    ReorderableQueue(
                        items = queue,
                        onReorder = viewModel::reorder,
                        onEdit = { editor = it.toEditorValue() },
                        onDelete = { deleting = it },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(22.dp),
        ) {
            Button(
                onClick = { editor = ActionEditorValue() },
                shape = CircleShape,
            ) {
                Text("+  Step")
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
                        title = edited.title,
                        estimatedMinutes = edited.estimatedMinutes,
                        repeatKind = edited.repeatKind,
                        weekdaysMask = edited.weekdaysMask,
                        monthDay = edited.monthDay,
                    )
                } else {
                    viewModel.updateAction(
                        ruleId = edited.ruleId,
                        title = edited.title,
                        estimatedMinutes = edited.estimatedMinutes,
                        repeatKind = edited.repeatKind,
                        weekdaysMask = edited.weekdaysMask,
                        monthDay = edited.monthDay,
                    )
                }
                editor = null
            },
        )
    }

    deleting?.let { item ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Remove this action? / 移除这个行动？") },
            text = {
                Text(
                    if (item.repeatKind == RepeatKind.ONCE) {
                        "\"${item.title}\" will be removed from the queue. / 将从队列移除。"
                    } else {
                        "Only this occurrence will be removed. The repeating rule stays active. / 只移除本次，重复规则仍保留。"
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteOccurrence(item.occurrenceId)
                        deleting = null
                    },
                ) {
                    Text("Remove / 移除")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("Cancel / 取消")
                }
            },
        )
    }
}

@Composable
private fun CurrentActionCard(
    item: QueueItem,
    onComplete: () -> Unit,
    onDefer: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.onBackground,
        contentColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(9.dp)
                        .background(SignalOrange, CircleShape),
                )
                Spacer(Modifier.size(9.dp))
                Text(
                    text = "CURRENT / 当前",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
                )
            }
            Spacer(Modifier.height(16.dp))
            BilingualText(
                english = item.title,
                chinese = itemMeta(item),
                primaryStyle = MaterialTheme.typography.headlineLarge,
                secondaryStyle = MaterialTheme.typography.bodyLarge,
                primaryColor = MaterialTheme.colorScheme.background,
                secondaryColor = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onComplete,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Done / 完成")
                }
                OutlinedButton(
                    onClick = onDefer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.background,
                    ),
                ) {
                    Text("+10 min / 延后")
                }
            }
        }
    }
}

private fun itemMeta(item: QueueItem): String {
    val duration = item.estimatedMinutes?.let { "$it min / $it 分钟" } ?: "Open-ended / 不限时"
    val repeat = when (item.repeatKind) {
        RepeatKind.ONCE -> "One step / 一次"
        RepeatKind.DAILY -> "Daily / 每天"
        RepeatKind.WEEKDAYS -> "Scheduled weekdays / 指定星期"
        RepeatKind.MONTHLY -> "Monthly / 每月"
    }
    val due = when {
        item.dueDate.isBefore(LocalDate.now()) -> " · Overdue / 已逾期"
        item.repeatKind != RepeatKind.ONCE -> " · Due today / 今日到期"
        else -> ""
    }
    return "$duration · $repeat$due"
}

@Composable
private fun EmptyQueueCard(onAdd: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(26.dp)) {
            BilingualText(
                english = "All clear.",
                chinese = "队列清空了。",
                primaryStyle = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Add one step you can start in the next few minutes. / 加一个几分钟内就能开始的步骤。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAdd) {
                Text("Add next step / 添加下一步")
            }
        }
    }
}

@Composable
private fun ReorderableQueue(
    items: List<QueueItem>,
    onReorder: (List<Long>) -> Unit,
    onEdit: (QueueItem) -> Unit,
    onDelete: (QueueItem) -> Unit,
) {
    val density = LocalDensity.current
    val itemHeightPx = with(density) { 88.dp.toPx() }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var targetIndex by remember { mutableIntStateOf(-1) }
    var menuFor by remember { mutableStateOf<Long?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEachIndexed { index, item ->
            val isDragging = draggingId == item.occurrenceId
            val visualOffset = if (isDragging) dragOffset else 0f
            Surface(
                color = if (index == 0) MaterialTheme.colorScheme.secondaryContainer else {
                    MaterialTheme.colorScheme.surface
                },
                shape = RoundedCornerShape(18.dp),
                tonalElevation = if (isDragging) 10.dp else 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 78.dp)
                    .zIndex(if (isDragging) 2f else 0f)
                    .graphicsLayer { translationY = visualOffset },
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "≡",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .pointerInput(item.occurrenceId, items) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingId = item.occurrenceId
                                        draggingIndex = index
                                        targetIndex = index
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val proposed = index + (dragOffset / itemHeightPx).roundToInt()
                                        targetIndex = proposed.coerceIn(0, items.lastIndex)
                                    },
                                    onDragEnd = {
                                        if (targetIndex >= 0 && targetIndex != draggingIndex) {
                                            val ids = items.map(QueueItem::occurrenceId).toMutableList()
                                            val moved = ids.removeAt(draggingIndex)
                                            ids.add(targetIndex, moved)
                                            onReorder(ids)
                                        }
                                        draggingId = null
                                        draggingIndex = -1
                                        targetIndex = -1
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        draggingIndex = -1
                                        targetIndex = -1
                                        dragOffset = 0f
                                    },
                                )
                            },
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                        )
                        Text(
                            text = itemMeta(item),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box {
                        TextButton(onClick = { menuFor = item.occurrenceId }) {
                            Text("•••")
                        }
                        DropdownMenu(
                            expanded = menuFor == item.occurrenceId,
                            onDismissRequest = { menuFor = null },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit / 编辑") },
                                onClick = {
                                    menuFor = null
                                    onEdit(item)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Remove / 移除") },
                                onClick = {
                                    menuFor = null
                                    onDelete(item)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

