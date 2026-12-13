package com.example.myapplication.ui

import android.app.DatePickerDialog
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.myapplication.data.CompletionRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<CompletionRecordEntity>,
    onBack: () -> Unit,
    viewModel: MainViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showRangeDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CompletionRecordEntity?>(null) }
    var deleting by remember { mutableStateOf<CompletionRecordEntity?>(null) }
    var clearAll by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BackHeader(
                english = "Journal",
                chinese = "执行记录",
                onBack = onBack,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showRangeDialog = true },
                    enabled = history.isNotEmpty() && !exporting,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (exporting) "Building PDF… / 生成中" else "Export PDF / 导出")
                }
                OutlinedButton(
                    onClick = { clearAll = true },
                    enabled = history.isNotEmpty(),
                ) {
                    Text("Clear all / 清空")
                }
            }
        }
        exportError?.let { error ->
            item {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        if (history.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(22.dp)) {
                        BilingualText(
                            english = "No completed steps yet.",
                            chinese = "还没有完成记录。",
                            primaryStyle = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Finish one action and leave a sentence. It will appear here. / 完成一项并写下复盘后，会显示在这里。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        val zone = ZoneId.systemDefault()
        history.groupBy {
            Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate()
        }.forEach { (date, records) ->
            item(key = "date-$date") {
                val labels = date.dateLabelPair()
                Text(
                    text = "${labels.first} · ${labels.second} · ${records.size} done",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            records.forEach { record ->
                item(key = record.id) {
                    RecordCard(
                        record = record,
                        onEdit = { editing = record },
                        onDelete = { deleting = record },
                    )
                }
            }
        }
    }

    if (showRangeDialog) {
        ExportRangeDialog(
            onDismiss = { showRangeDialog = false },
            onExport = { start, end ->
                showRangeDialog = false
                exportError = null
                exporting = true
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        PdfReportExporter.export(context, history, start, end)
                    }
                    exporting = false
                    if (file == null) {
                        exportError = "No records in that range / 所选日期没有记录"
                    } else {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Get to It execution report")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, "Share PDF / 分享报告"))
                    }
                }
            },
        )
    }

    editing?.let { record ->
        EditReviewDialog(
            record = record,
            onDismiss = { editing = null },
            onSave = { review ->
                viewModel.updateReview(record.id, review)
                editing = null
            },
        )
    }

    deleting?.let { record ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this record? / 删除这条记录？") },
            text = {
                Text(
                    "Counts and streak will be recalculated. The action will not return to the queue. / 统计会重算，但行动不会回到队列。",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteHistoryRecord(record.id)
                        deleting = null
                    },
                ) {
                    Text("Delete / 删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("Cancel / 取消")
                }
            },
        )
    }

    if (clearAll) {
        AlertDialog(
            onDismissRequest = { clearAll = false },
            title = { Text("Clear all history? / 清空全部记录？") },
            text = {
                Text(
                    "Every reflection and all statistics will be removed. / 所有复盘和统计都会被删除。",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearHistory()
                        clearAll = false
                    },
                ) {
                    Text("Clear all / 清空")
                }
            },
            dismissButton = {
                TextButton(onClick = { clearAll = false }) {
                    Text("Cancel / 取消")
                }
            },
        )
    }
}

@Composable
private fun RecordCard(
    record: CompletionRecordEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val time = Instant.ofEpochMilli(record.completedAt)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = record.titleSnapshot,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "$time · ${record.estimatedMinutesSnapshot?.let { "$it min" } ?: "open-ended"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "✓",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = record.reviewText,
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onEdit) {
                    Text("Edit / 编辑")
                }
                TextButton(onClick = onDelete) {
                    Text("Delete / 删除")
                }
            }
        }
    }
}

@Composable
private fun EditReviewDialog(
    record: CompletionRecordEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var review by remember(record.id) { mutableStateOf(record.reviewText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit reflection / 修改复盘") },
        text = {
            OutlinedTextField(
                value = review,
                onValueChange = { review = it.take(500) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                supportingText = { Text("${review.length} / 500") },
            )
        },
        confirmButton = {
            Button(
                enabled = review.isNotBlank(),
                onClick = { onSave(review) },
            ) {
                Text("Save / 保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel / 取消")
            }
        },
    )
}

@Composable
private fun ExportRangeDialog(
    onDismiss: () -> Unit,
    onExport: (LocalDate, LocalDate) -> Unit,
) {
    val context = LocalContext.current
    val today = LocalDate.now()
    var start by remember { mutableStateOf(today.minusDays(29)) }
    var end by remember { mutableStateOf(today) }
    var preset by remember { mutableStateOf(30) }

    fun chooseDate(initial: LocalDate, onPicked: (LocalDate) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onPicked(LocalDate.of(year, month + 1, day))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth,
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export range / 导出范围") },
        text = {
            Column {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7, 30, 90).forEach { days ->
                        FilterChip(
                            selected = preset == days,
                            onClick = {
                                preset = days
                                end = LocalDate.now()
                                start = end.minusDays(days.toLong() - 1)
                            },
                            label = { Text("$days days / 天") },
                        )
                    }
                    FilterChip(
                        selected = preset == 0,
                        onClick = { preset = 0 },
                        label = { Text("Custom / 自定义") },
                    )
                }
                if (preset == 0) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { chooseDate(start) { start = it } }) {
                            Text(start.toString())
                        }
                        OutlinedButton(onClick = { chooseDate(end) { end = it } }) {
                            Text(end.toString())
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !start.isAfter(end),
                onClick = { onExport(start, end) },
            ) {
                Text("Create PDF / 生成")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel / 取消")
            }
        },
    )
}
