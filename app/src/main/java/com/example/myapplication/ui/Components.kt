package com.example.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.DayCompletion
import com.example.myapplication.ui.theme.DoneGreen
import com.example.myapplication.ui.theme.SignalOrange
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

@Composable
fun BilingualText(
    english: String,
    chinese: String,
    modifier: Modifier = Modifier,
    primaryStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    secondaryStyle: TextStyle = MaterialTheme.typography.labelSmall,
    primaryColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign: TextAlign = TextAlign.Start,
) {
    Column(modifier = modifier) {
        Text(
            text = english,
            style = primaryStyle,
            color = primaryColor,
            textAlign = textAlign,
        )
        Text(
            text = chinese,
            style = secondaryStyle,
            color = secondaryColor,
            textAlign = textAlign,
        )
    }
}

@Composable
fun BrandHeader(
    modifier: Modifier = Modifier,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BilingualText(
            english = "Get to It",
            chinese = "该做正事了",
            primaryStyle = MaterialTheme.typography.headlineMedium,
            primaryColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onHistory) {
            Text("Journal / 记录", fontSize = 12.sp)
        }
        TextButton(onClick = onSettings) {
            Text("Settings / 设置", fontSize = 12.sp)
        }
    }
}

@Composable
fun StatsStrip(
    todayCount: Int,
    streak: Int,
    lastSevenDays: List<DayCompletion>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox(
                value = todayCount.toString(),
                primary = "Today / 今日",
                modifier = Modifier.weight(1f),
            )
            StatBox(
                value = streak.toString(),
                primary = "Streak / 连续",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = "Last 7 days / 最近七天",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    lastSevenDays.forEach { day ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(
                                    color = if (day.completedCount > 0) {
                                        DoneGreen
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day.date.dayOfWeek
                                    .getDisplayName(JavaTextStyle.NARROW, Locale.ENGLISH)
                                    .take(1),
                                color = if (day.completedCount > 0) Color.White else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(
    value: String,
    primary: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = primary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PermissionWarning(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSettings),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(SignalOrange, CircleShape),
            )
            Spacer(Modifier.width(12.dp))
            BilingualText(
                english = "Reminders are off. Tap to fix.",
                chinese = "提醒未开启，点此去设置。",
                modifier = Modifier.weight(1f),
                primaryStyle = MaterialTheme.typography.bodyLarge,
                secondaryStyle = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
fun SectionHeading(
    english: String,
    chinese: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BilingualText(
            english = english,
            chinese = chinese,
            modifier = Modifier.weight(1f),
            primaryStyle = MaterialTheme.typography.titleLarge,
        )
        action?.invoke()
    }
}

@Composable
fun BackHeader(
    english: String,
    chinese: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onBack) {
            Text("‹ Back / 返回")
        }
        BilingualText(
            english = english,
            chinese = chinese,
            modifier = Modifier.weight(1f),
            primaryStyle = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.End,
        )
    }
}

val EnglishDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
val ChineseDate: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.SIMPLIFIED_CHINESE)

fun LocalDate.dateLabelPair(): Pair<String, String> = format(EnglishDate) to format(ChineseDate)
