package com.example.myapplication.ui

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.ui.theme.SignalOrange
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun OnboardingScreen(
    onFinish: (
        startMinutes: Int,
        endMinutes: Int,
        intervalMinutes: Int,
        firstTitle: String,
        firstMinutes: Int?,
    ) -> Unit,
) {
    val context = LocalContext.current
    var page by rememberSaveable { mutableIntStateOf(0) }
    var permissionGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var startMinutes by rememberSaveable { mutableIntStateOf(8 * 60 + 30) }
    var endMinutes by rememberSaveable { mutableIntStateOf(21 * 60 + 30) }
    var interval by rememberSaveable { mutableIntStateOf(30) }
    var title by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf<Int?>(5) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted || hasNotificationPermission(context)
        page = 1
    }

    BackHandler(enabled = page > 0) { page = 0 }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) { index ->
                    Box(
                        Modifier
                            .size(if (page == index) 32.dp else 10.dp, 10.dp)
                            .background(
                                if (page >= index) SignalOrange else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                CircleShape,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            if (page == 0) {
                BilingualText(
                    english = "Less planning.\nMore starting.",
                    chinese = "少想一点，先开始。",
                    primaryStyle = MaterialTheme.typography.headlineLarge,
                    secondaryStyle = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Get one small next step when it matters. Finish it, leave one sentence, move on.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "在合适的时候提醒你一个小行动。完成后留一句话，再继续下一步。",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                NotificationPermissionCard(
                    granted = permissionGranted,
                    onRequest = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            permissionGranted = hasNotificationPermission(context)
                            page = 1
                        }
                    },
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (permissionGranted) page = 1 else {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                page = 1
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (permissionGranted) "Continue / 继续" else "Allow reminders / 开启提醒")
                }
                TextButton(
                    onClick = { page = 1 },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Continue without reminders / 暂不开启")
                }
            } else {
                BilingualText(
                    english = "Set a useful rhythm.",
                    chinese = "设一个有用的节奏。",
                    primaryStyle = MaterialTheme.typography.headlineLarge,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Reminders use a best-effort schedule and never request exact-alarm access.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "提醒会尽量准时；不会申请精确闹钟权限。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(22.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            text = "Active window / 活动时段",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TimeButton(
                                label = minutesToLabel(startMinutes),
                                onClick = {
                                    showTimePicker(context, startMinutes) { startMinutes = it }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TimeButton(
                                label = minutesToLabel(endMinutes),
                                onClick = {
                                    showTimePicker(context, endMinutes) { endMinutes = it }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Every / 间隔",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 60).forEach { option ->
                                FilterChip(
                                    selected = interval == option,
                                    onClick = { interval = option },
                                    label = { Text("$option min / 分钟") },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                BilingualText(
                    english = "What is one small next step?",
                    chinese = "现在最小的下一步是什么？",
                    primaryStyle = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("First action / 第一个行动") },
                    placeholder = { Text("Open the document / 打开文档") },
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 5, 10).forEach { option ->
                        FilterChip(
                            selected = minutes == option,
                            onClick = { minutes = option },
                            label = { Text("$option min") },
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (startMinutes >= endMinutes) {
                    Text(
                        text = "End time must be later than start time / 结束必须晚于开始",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Button(
                    enabled = startMinutes < endMinutes,
                    onClick = {
                        onFinish(startMinutes, endMinutes, interval, title, minutes)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Start with one step / 开始")
                }
                TextButton(
                    onClick = { page = 0 },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Back / 返回")
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionCard(
    granted: Boolean,
    onRequest: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        if (granted) MaterialTheme.colorScheme.secondaryContainer else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (granted) "✓" else "!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = if (granted) "Reminders are ready / 提醒已就绪" else {
                        "Turn on reminders / 开启提醒"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = "You can change this later / 之后可以再修改",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!granted) {
                OutlinedButton(onClick = onRequest) {
                    Text("Allow", textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun TimeButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Text(label)
    }
}

fun showTimePicker(
    context: android.content.Context,
    initialMinutes: Int,
    onPicked: (Int) -> Unit,
) {
    val hour = initialMinutes / 60
    val minute = initialMinutes % 60
    TimePickerDialog(
        context,
        { _, selectedHour, selectedMinute ->
            onPicked(selectedHour * 60 + selectedMinute)
        },
        hour,
        minute,
        true,
    ).show()
}

fun minutesToLabel(minutes: Int): String =
    LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofPattern("HH:mm"))
