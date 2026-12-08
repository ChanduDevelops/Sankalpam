@file:OptIn(ExperimentalMaterial3Api::class)

package com.personal.sankalpam

import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalTime

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var times by remember { mutableStateOf(ReminderKind.values().associateWith { Prefs.time(ctx, it) }) }
    var weeklyDays by remember { mutableStateOf(ReminderKind.values().filter { it.type == TodoType.WEEKLY }.associateWith { Prefs.weeklyDay(ctx, it) }) }
    var monthlyDays by remember { mutableStateOf(ReminderKind.values().filter { it.type == TodoType.MONTHLY }.associateWith { Prefs.monthlyDaysFromEnd(ctx, it) }) }

    var timerRingtoneTitle by remember { mutableStateOf(Prefs.getTimerRingtoneTitle(ctx)) }
    var notifToneTitle by remember { mutableStateOf(Prefs.getNotificationToneTitle(ctx)) }

    var pickingTime by remember { mutableStateOf<ReminderKind?>(null) }
    var pickingDay by remember { mutableStateOf<ReminderKind?>(null) }
    var currentTheme by remember { mutableStateOf(Prefs.getTheme(ctx)) }
    var pickingTheme by remember { mutableStateOf(false) }

    var currentAccent by remember { mutableStateOf(Prefs.getAccent(ctx)) }
    var pickingAccent by remember { mutableStateOf(false) }

    var quickAddEnabled by remember { mutableStateOf(Prefs.isTimerQuickAddEnabled(ctx)) }
    var quickAddText by remember { mutableStateOf(Prefs.getTimerQuickAddValue(ctx).toString()) }
    var quickAddIsHours by remember { mutableStateOf(Prefs.isTimerQuickAddHours(ctx)) }

    var showLivePillSettings by remember { mutableStateOf(false) }
    BackHandler(enabled = showLivePillSettings) { showLivePillSettings = false }

    if (showLivePillSettings) {
        LivePillSettingsScreen(onBack = { showLivePillSettings = false })
        return
    }

    // Launcher for Timer Ringtone Picker
    val timerRingtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val title = uri?.let { runCatching { RingtoneManager.getRingtone(ctx, it)?.getTitle(ctx) }.getOrNull() }
                ?: if (uri == null) "Silent" else "Default alarm tone"
            Prefs.setTimerRingtone(ctx, uri?.toString() ?: "", title)
            timerRingtoneTitle = title
        }
    }

    // Launcher for Notification Tone Picker
    val notifToneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val title = uri?.let { runCatching { RingtoneManager.getRingtone(ctx, it)?.getTitle(ctx) }.getOrNull() }
                ?: if (uri == null) "Silent" else "Default notification tone"
            Prefs.setNotificationTone(ctx, uri?.toString() ?: "", title)
            notifToneTitle = title
            Notifier.ensureChannel(ctx)
        }
    }

    Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Settings") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SettingsGroup("APPEARANCE") {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        ) {
                            listOf(
                                AppTheme.SYSTEM to "Auto",
                                AppTheme.AMOLED to "AMOLED",
                                AppTheme.DARK to "Dark",
                                AppTheme.LIGHT to "Light",
                            ).forEach { (theme, label) ->
                                val selected = currentTheme == theme
                                Surface(
                                    onClick = {
                                        Prefs.setTheme(ctx, theme)
                                        currentTheme = theme
                                        if (ctx is MainActivity) ctx.recreate()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                ) {
                                    Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Text("Accent color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AccentColor.entries.take(6).forEach { accent ->
                                val isSelected = currentAccent == accent
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) Modifier.border(2.dp, Color.White, CircleShape).padding(3.dp)
                                            else Modifier
                                        )
                                        .clip(CircleShape)
                                        .background(Color(accent.colorValue))
                                        .clickable {
                                            Prefs.setAccent(ctx, accent)
                                            currentAccent = accent
                                            if (ctx is MainActivity) ctx.recreate()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF0B1F3A),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            // '>' button to open full accent color popup
                            Surface(
                                onClick = { pickingAccent = true },
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "All accent colors",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Sounds & Tones: 1. Ringtone (for timers), 2. Notification tone (for reminders)
                SettingsGroup("Sounds & Tones") {
                    ListItem(
                        headlineContent = { Text("Timer ringtone") },
                        supportingContent = { Text(timerRingtoneTitle) },
                        leadingContent = {
                            Icon(
                                Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        trailingContent = {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier.clickable {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TYPE,
                                    RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE
                                )
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TITLE,
                                    "Select Timer Ringtone"
                                )
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                    Prefs.getTimerRingtoneUri(ctx)
                                )
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            }
                            timerRingtoneLauncher.launch(intent)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )

                    ListItem(
                        headlineContent = { Text("Notification tone") },
                        supportingContent = { Text(notifToneTitle) },
                        leadingContent = {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        modifier = Modifier.clickable {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TYPE,
                                    RingtoneManager.TYPE_NOTIFICATION
                                )
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TITLE,
                                    "Select Notification Tone"
                                )
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                    Prefs.getNotificationToneUri(ctx)
                                )
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                            }
                            notifToneLauncher.launch(intent)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }

                SettingsGroup("Weekly Reminders") {
                    ReminderKind.values().filter { it.type == TodoType.WEEKLY }.forEach { kind ->
                        val dayName = weeklyDays.getValue(kind).name.lowercase()
                            .replaceFirstChar { it.titlecase() }
                        val hint =
                            "Every $dayName" + (if (kind.isFinal) ", only if something is left" else "")
                        TimeRow(
                            kind,
                            times.getValue(kind),
                            hint,
                            onPickTime = { pickingTime = kind },
                            onPickDay = { pickingDay = kind })
                    }
                }

                SettingsGroup("Monthly Reminders") {
                    ReminderKind.values().filter { it.type == TodoType.MONTHLY }.forEach { kind ->
                        val daysFromEnd = monthlyDays.getValue(kind)
                        val dayText =
                            if (daysFromEnd == 0L) "Last day of the month" else if (daysFromEnd == 1L) "Second-to-last day of the month" else "${daysFromEnd} days before end of month"
                        val hint =
                            dayText + (if (kind.isFinal) ", only if something is left" else "")
                        TimeRow(
                            kind,
                            times.getValue(kind),
                            hint,
                            onPickTime = { pickingTime = kind },
                            onPickDay = { pickingDay = kind })
                    }
                }

                SettingsGroup("TIMERS") {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val previewLabel = "+${quickAddText.toIntOrNull()?.coerceAtLeast(1) ?: 1} ${if (quickAddIsHours) "hr" else "min"}"
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Notification quick-add", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (quickAddEnabled) {
                                        "Show $previewLabel button in timer notifications"
                                    } else {
                                        "Quick-add button hidden in timer notifications"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = quickAddEnabled,
                                onCheckedChange = { enabled ->
                                    quickAddEnabled = enabled
                                    Prefs.setTimerQuickAddEnabled(ctx, enabled)
                                    TimerNotificationManager.updateRunningNotification(
                                        ctx,
                                        TimerManager.get(ctx).timers.value
                                    )
                                },
                            )
                        }

                        if (quickAddEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = quickAddText,
                                    onValueChange = { input ->
                                        val digits = input.filter { it.isDigit() }.take(3)
                                        quickAddText = digits
                                        val parsed = digits.toIntOrNull()
                                        if (parsed != null && parsed >= 1) {
                                            Prefs.setTimerQuickAdd(ctx, parsed, quickAddIsHours)
                                            TimerNotificationManager.updateRunningNotification(
                                                ctx,
                                                TimerManager.get(ctx).timers.value
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Amount") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )

                                FilterChip(
                                    selected = !quickAddIsHours,
                                    onClick = {
                                        quickAddIsHours = false
                                        val parsed = quickAddText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                        Prefs.setTimerQuickAdd(ctx, parsed, false)
                                        TimerNotificationManager.updateRunningNotification(
                                            ctx,
                                            TimerManager.get(ctx).timers.value
                                        )
                                    },
                                    modifier = Modifier.height(56.dp),
                                    label = { Text("min") },
                                )

                                FilterChip(
                                    selected = quickAddIsHours,
                                    onClick = {
                                        quickAddIsHours = true
                                        val parsed = quickAddText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                        Prefs.setTimerQuickAdd(ctx, parsed, true)
                                        TimerNotificationManager.updateRunningNotification(
                                            ctx,
                                            TimerManager.get(ctx).timers.value
                                        )
                                    },
                                    modifier = Modifier.height(56.dp),
                                    label = { Text("hr") },
                                )
                            }
                        }
                    }
                }

                SettingsGroup("Live Pill (Dynamic Island)") {
                    ListItem(
                        headlineContent = { Text("Live pill position & size") },
                        supportingContent = { Text("Adjust width, height, and X/Y offset around camera") },
                        leadingContent = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                        modifier = Modifier.clickable { showLivePillSettings = true },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }

                SettingsGroup("Delivery") {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Make sure reminders arrive",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Some phones stop background apps to save battery. Allow background activity and set battery to Unrestricted.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Button(
                            onClick = { allowBackground(ctx) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                        ) { Text("Allow background activity") }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            TextButton(onClick = {
                                Notifier.show(
                                    ctx,
                                    ReminderKind.WEEKLY_REVIEW,
                                    force = true
                                )
                            }) {
                                Text("Send a test")
                            }
                            TextButton(onClick = { openNotificationSettings(ctx) }) {
                                Text("Notification settings")
                            }
                        }
                    }
                }
            }
        }

    if (pickingTheme) {
        ThemeDialog(
            initial = currentTheme,
            onConfirm = { theme ->
                Prefs.setTheme(ctx, theme)
                currentTheme = theme
                if (ctx is MainActivity) ctx.recreate()
                pickingTheme = false
            },
            onDismiss = { pickingTheme = false },
        )
    }

    if (pickingAccent) {
        AccentDialog(
            initial = currentAccent,
            onConfirm = { accent ->
                Prefs.setAccent(ctx, accent)
                currentAccent = accent
                if (ctx is MainActivity) ctx.recreate()
                pickingAccent = false
            },
            onDismiss = { pickingAccent = false },
        )
    }

    pickingTime?.let { kind ->
        TimeDialog(
            title = kind.title,
            initial = times.getValue(kind),
            onConfirm = { time ->
                Prefs.setTime(ctx, kind, time)
                times = times + (kind to time)
                Scheduler.scheduleAll(ctx)
                pickingTime = null
            },
            onDismiss = { pickingTime = null },
        )
    }

    pickingDay?.let { kind ->
        if (kind.type == TodoType.WEEKLY) {
            WeeklyDayDialog(
                initial = weeklyDays.getValue(kind),
                onConfirm = { day ->
                    Prefs.setWeeklyDay(ctx, kind, day)
                    weeklyDays = weeklyDays + (kind to day)
                    Scheduler.scheduleAll(ctx)
                    pickingDay = null
                },
                onDismiss = { pickingDay = null },
            )
        } else {
            MonthlyDayDialog(
                initial = monthlyDays.getValue(kind),
                onConfirm = { days ->
                    Prefs.setMonthlyDaysFromEnd(ctx, kind, days)
                    monthlyDays = monthlyDays + (kind to days)
                    Scheduler.scheduleAll(ctx)
                    pickingDay = null
                },
                onDismiss = { pickingDay = null },
            )
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun TimeRow(kind: ReminderKind, time: LocalTime, hint: String, onPickTime: () -> Unit, onPickDay: () -> Unit) {
    ListItem(
        headlineContent = { Text(kind.title) },
        supportingContent = {
            Text(
                hint,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { onPickDay() }
                    .padding(vertical = 4.dp),
            )
        },
        trailingContent = { FilledTonalButton(onClick = onPickTime) { Text(time.pretty()) } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
private fun TimeDialog(title: String, initial: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun WeeklyDayDialog(initial: DayOfWeek, onConfirm: (DayOfWeek) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select day") },
        text = {
            Column {
                DayOfWeek.values().forEach { day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = day }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == day, onClick = { selected = day })
                        Spacer(Modifier.width(12.dp))
                        Text(day.name.lowercase().replaceFirstChar { it.titlecase() })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selected) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun MonthlyDayDialog(initial: Long, onConfirm: (Long) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(initial) }
    val options = listOf(
        0L to "Last day of month",
        1L to "1 day before end",
        2L to "2 days before end",
        3L to "3 days before end",
        4L to "4 days before end",
        5L to "5 days before end",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select day") },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = value }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == value, onClick = { selected = value })
                        Spacer(Modifier.width(12.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selected) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ThemeDialog(initial: AppTheme, onConfirm: (AppTheme) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(initial) }
    val options = listOf(
        AppTheme.SYSTEM to "System default",
        AppTheme.LIGHT to "Light",
        AppTheme.DARK to "Dark",
        AppTheme.AMOLED to "AMOLED",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select theme") },
        text = {
            Column {
                options.forEach { (theme, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = theme }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == theme, onClick = { selected = theme })
                        Spacer(Modifier.width(12.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selected) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentDialog(initial: AccentColor, onConfirm: (AccentColor) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select accent color") },
        text = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AccentColor.values().forEach { accent ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(accent.colorValue))
                            .clickable { selected = accent },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected == accent) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selected) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun openNotificationSettings(ctx: Context) {
    runCatching {
        ctx.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun allowBackground(ctx: Context) {
    runCatching {
        ctx.startActivity(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure {
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

@Composable
fun LivePillSettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current

    var style by remember { mutableStateOf(Prefs.getLiveIndicatorStyle(ctx)) }
    var barWidthPercent by remember { mutableStateOf(Prefs.getBarWidthPercent(ctx)) }
    var barHeightDp by remember { mutableStateOf(Prefs.getBarHeightDp(ctx)) }

    val lifecycleOwner = LocalLifecycleOwner.current

    var hasOverlayPerm by remember { mutableStateOf(Settings.canDrawOverlays(ctx)) }
    var enabled by remember { mutableStateOf(Prefs.isLivePillEnabled(ctx)) }
    var preview by remember { mutableStateOf(Prefs.isLivePillPreview(ctx)) }
    var widthDp by remember { mutableStateOf(Prefs.getPillWidthDp(ctx)) }
    var heightDp by remember { mutableStateOf(Prefs.getPillHeightDp(ctx)) }
    var ringSizeDp by remember { mutableStateOf(Prefs.getRingSizeDp(ctx)) }
    var strokeDp by remember { mutableStateOf(Prefs.getRingStrokeDp(ctx)) }
    var offsetX by remember { mutableStateOf(Prefs.getPillOffsetX(ctx)) }
    var offsetY by remember { mutableStateOf(Prefs.getPillOffsetY(ctx)) }
    var colorMode by remember { mutableStateOf(Prefs.getRingColorMode(ctx)) }

    // Re-check overlay permission when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPerm = Settings.canDrawOverlays(ctx)
                TimerOverlayService.sync(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            Prefs.setLivePillPreview(ctx, false)
            TimerOverlayService.sync(ctx)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Pill Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!hasOverlayPerm) {
                SettingsGroup("Permission required") {
                    Text(
                        "Allow Sankalpam to display over other apps so the live timer pill can appear around your camera.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${ctx.packageName}")
                            )
                            ctx.startActivity(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    ) {
                        Text("Grant Overlay Permission")
                    }
                }
            }

            SettingsGroup("Behavior") {
                ListItem(
                    headlineContent = { Text("Enable Live Pill") },
                    supportingContent = { Text("Show floating pill while a timer is running") },
                    trailingContent = {
                        Switch(
                            checked = enabled,
                            enabled = hasOverlayPerm,
                            onCheckedChange = {
                                enabled = it
                                Prefs.setLivePillEnabled(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                ListItem(
                    headlineContent = { Text("Show Preview Pill") },
                    supportingContent = { Text("Keep pill visible while adjusting position") },
                    trailingContent = {
                        Switch(
                            checked = preview,
                            enabled = hasOverlayPerm,
                            onCheckedChange = {
                                preview = it
                                Prefs.setLivePillPreview(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }

            SettingsGroup("Style") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(30))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LiveIndicatorStyle.entries.forEach { option ->
                        val selected = style == option
                        Surface(
                            onClick = {
                                style = option
                                Prefs.setLiveIndicatorStyle(ctx, option)
                                TimerOverlayService.sync(ctx)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        ) {
                            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            SettingsGroup("Color") {
                val currentAccent = remember { Prefs.getAccent(ctx) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RingColorMode.entries.forEach { mode ->
                        val selected = colorMode == mode
                        Surface(
                            onClick = {
                                colorMode = mode
                                Prefs.setRingColorMode(ctx, mode)
                                TimerOverlayService.sync(ctx)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (mode != RingColorMode.AUTO) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (mode) {
                                                    RingColorMode.BLACK -> Color.Black
                                                    RingColorMode.WHITE -> Color.White
                                                    RingColorMode.ACCENT -> Color(currentAccent.colorValue)
                                                    RingColorMode.AUTO -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                if (mode == RingColorMode.BLACK) Color.White.copy(alpha = 0.45f)
                                                else Color.Black.copy(alpha = 0.25f),
                                                CircleShape
                                            )
                                    )
                                    Spacer(Modifier.width(5.dp))
                                }
                                Text(
                                    mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            if (style == LiveIndicatorStyle.RING) {
                SettingsGroup("Size & Camera Cutout Offset (1:1 Circle)") {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Circle Size (W & H 1:1): ${ringSizeDp.toInt()} dp",
                            style = MaterialTheme.typography.labelLarge
                        )

                        StepperSlider(
                            value = ringSizeDp,
                            valueRange = 20f..80f,
                            step = 1f,
                            onValueChange = {
                                ringSizeDp = it
                                Prefs.setRingSizeDp(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )

                        Text(
                            "Ring Thickness: ${"%.1f".format(strokeDp)} dp",
                            style = MaterialTheme.typography.labelLarge
                        )

                        StepperSlider(
                            value = strokeDp,
                            valueRange = 2f..8f,
                            step = 0.5f,
                            onValueChange = {
                                strokeDp = it
                                Prefs.setRingStrokeDp(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )

                        Text(
                            "X Offset (Horizontal): ${offsetX.toInt()} dp",
                            style = MaterialTheme.typography.labelLarge
                        )

                        StepperSlider(
                            value = offsetX,
                            valueRange = -150f..150f,
                            step = 1f,
                            onValueChange = {
                                offsetX = it
                                Prefs.setPillOffsetX(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )

                        Text(
                            "Y Offset (Vertical): ${offsetY.toInt()} dp",
                            style = MaterialTheme.typography.labelLarge
                        )

                        StepperSlider(
                            value = offsetY,
                            valueRange = -20f..120f,
                            step = 1f,
                            onValueChange = {
                                offsetY = it
                                Prefs.setPillOffsetY(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )

                        OutlinedButton(
                            onClick = {
                                ringSizeDp = 36f; strokeDp = 3.5f; offsetX = 0f; offsetY = 10f
                                colorMode = RingColorMode.AUTO
                                Prefs.setRingSizeDp(ctx, 36f)
                                Prefs.setRingStrokeDp(ctx, 3.5f)
                                Prefs.setPillOffsetX(ctx, 0f)
                                Prefs.setPillOffsetY(ctx, 10f)
                                Prefs.setRingColorMode(ctx, RingColorMode.AUTO)
                                TimerOverlayService.sync(ctx)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Reset to Default")
                        }
                    }
                }
            } else {
                SettingsGroup("Progress Bar Size") {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Bar Width: ${barWidthPercent.toInt()}%", style = MaterialTheme.typography.labelLarge)

                        StepperSlider(
                            value = barWidthPercent,
                            valueRange = 20f..100f,
                            step = 1f,
                            onValueChange = {
                                barWidthPercent = it
                                Prefs.setBarWidthPercent(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )

                        Text("Bar Height: ${"%.1f".format(barHeightDp)} dp", style = MaterialTheme.typography.labelLarge)

                        StepperSlider(
                            value = barHeightDp,
                            valueRange = 2f..12f,
                            step = 0.5f,
                            onValueChange = {
                                barHeightDp = it
                                Prefs.setBarHeightDp(ctx, it)
                                TimerOverlayService.sync(ctx)
                            },
                        )

                        OutlinedButton(
                            onClick = {
                                barWidthPercent = 100f; barHeightDp = 4f
                                colorMode = RingColorMode.AUTO
                                Prefs.setBarWidthPercent(ctx, 100f)
                                Prefs.setBarHeightDp(ctx, 4f)
                                Prefs.setRingColorMode(ctx, RingColorMode.AUTO)
                                TimerOverlayService.sync(ctx)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Reset to Default")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalIconButton(
            onClick = { onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive)) },
            modifier = Modifier.size(34.dp),
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.weight(1f),
        )

        FilledTonalIconButton(
            onClick = { onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive)) },
            modifier = Modifier.size(34.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
        }
    }
}

// -------------------------------------------------------------
// COMPOSE PREVIEW FOR SETTINGS
// -------------------------------------------------------------

@Preview(showBackground = true, name = "Settings Screen Preview")
@Composable
private fun SettingsScreenPreview() {
    sankalpamTheme {
        SettingsScreen(onBack = {})
    }
}

