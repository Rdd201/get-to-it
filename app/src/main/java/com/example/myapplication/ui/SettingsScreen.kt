package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.UserSettings

@Composable
fun SettingsScreen(
    settings: UserSettings,
    notificationsGranted: Boolean,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenRepeating: () -> Unit,
    viewModel: MainViewModel,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            BackHeader(
                english = "Settings",
                chinese = "设置",
                onBack = onBack,
            )
        }
        item {
            SettingsCard {
                ToggleRow(
                    title = "Reminders / 提醒",
                    subtitle = "Master switch / 总开关",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = viewModel::setNotificationsEnabled,
                )
                if (settings.notificationsEnabled && !notificationsGranted) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Android has not granted notification access. / 系统尚未允许通知。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(
                        onClick = onRequestPermission,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Allow notifications / 开启通知权限")
                    }
                }
            }
        }
        item {
            SettingsCard {
                Text(
                    text = "Repeating actions / 重复行动",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Manage future schedules without cluttering the queue. / 管理未来规则，不占用当前队列。",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenRepeating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open repeating actions / 查看重复行动")
                }
            }
        }
        item {
            SettingsCard {
                Text(
                    text = "Active window / 活动时段",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            showTimePicker(context, settings.startMinutes) { picked ->
                                viewModel.setSchedule(
                                    picked,
                                    settings.endMinutes,
                                    settings.intervalMinutes,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(minutesToLabel(settings.startMinutes))
                    }
                    OutlinedButton(
                        onClick = {
                            showTimePicker(context, settings.endMinutes) { picked ->
                                viewModel.setSchedule(
                                    settings.startMinutes,
                                    picked,
                                    settings.intervalMinutes,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(minutesToLabel(settings.endMinutes))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Every / 间隔",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60).forEach { option ->
                        FilterChip(
                            selected = settings.intervalMinutes == option,
                            onClick = {
                                viewModel.setSchedule(
                                    settings.startMinutes,
                                    settings.endMinutes,
                                    option,
                                )
                            },
                            label = { Text("$option min / 分钟") },
                        )
                    }
                }
            }
        }
        item {
            SettingsCard {
                ToggleRow(
                    title = "Pause until tomorrow / 暂停到今天结束",
                    subtitle = "Automatically resumes at the next active start / 次日自动恢复",
                    checked = settings.isPausedToday(),
                    onCheckedChange = viewModel::setPausedToday,
                )
            }
        }
        item {
            SettingsCard {
                Text(
                    text = "About scheduling / 关于调度",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "WorkManager provides best-effort reminders, usually within a few minutes. No exact-alarm permission is requested.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "提醒由系统尽力调度，通常误差几分钟；不会申请精确闹钟权限。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
