package com.example.intervalalarm.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.intervalalarm.R
import com.example.intervalalarm.alarm.AlarmScheduler
import com.example.intervalalarm.service.AlarmFiringService
import com.example.intervalalarm.ui.AlarmViewModel
import com.example.intervalalarm.ui.components.AdjustmentPickerDialog
import com.example.intervalalarm.ui.components.DurationPresetDialog
import com.example.intervalalarm.ui.components.IntervalRangePickerDialog
import com.example.intervalalarm.ui.components.OutlinedDisplayCard
import com.example.intervalalarm.ui.components.TimeAloneKeypadDialog
import com.example.intervalalarm.ui.components.TimeWindowRangeDialog
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(vm: AlarmViewModel) {
    val cfg by vm.config.collectAsState()
    val isFiring by AlarmFiringService.isFiring.collectAsState()
    val scroll = rememberScrollState()
    val ctx = LocalContext.current

    val currentTime by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(10_000L)
            value = System.currentTimeMillis()
        }
    }
    var showSettings by remember(cfg.isActive) { mutableStateOf(false) }
    var showIncludeTodayDialog by remember { mutableStateOf(false) }

    LaunchedEffect(cfg.isActive) {
        vm.checkAndRescheduleIfOverdue()
    }

    if (showIncludeTodayDialog) {
        AlertDialog(
            onDismissRequest = { showIncludeTodayDialog = false },
            title = { Text(stringResource(R.string.dialog_include_today_title)) },
            text = { Text(stringResource(R.string.dialog_include_today_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showIncludeTodayDialog = false
                        vm.saveAndToggleActive(
                            cfg.minIntervalMin,
                            cfg.maxIntervalMin,
                            cfg.adjustmentPercent,
                            includeTodayOverride = true
                        )
                    }
                ) {
                    Text(stringResource(R.string.btn_include_today))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showIncludeTodayDialog = false
                        vm.saveAndToggleActive(
                            cfg.minIntervalMin,
                            cfg.maxIntervalMin,
                            cfg.adjustmentPercent,
                            includeTodayOverride = false
                        )
                    }
                ) {
                    Text(stringResource(R.string.btn_repeat_days_only))
                }
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val screenHeight = maxHeight
        val scaleFactor = (screenHeight / 740.dp).coerceIn(0.88f, 1.35f)
        val labelStyle = MaterialTheme.typography.labelMedium.copy(fontSize = (MaterialTheme.typography.labelMedium.fontSize * scaleFactor))
        val bodyStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = (MaterialTheme.typography.bodyMedium.fontSize * scaleFactor))
        val titleStyle = MaterialTheme.typography.titleMedium.copy(fontSize = (MaterialTheme.typography.titleMedium.fontSize * scaleFactor))
        val largeStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = (MaterialTheme.typography.headlineSmall.fontSize * scaleFactor))
        val sectionHeaderStyle = MaterialTheme.typography.titleSmall.copy(
            fontSize = (MaterialTheme.typography.titleSmall.fontSize * scaleFactor),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        val sectionTopPadding = (4.dp * scaleFactor).coerceIn(3.dp, 12.dp)
        val sectionBottomPadding = (8.dp * scaleFactor).coerceIn(6.dp, 12.dp)
        val cardVerticalPadding = (8.dp * scaleFactor).coerceIn(6.dp, 12.dp)
        val distributeEvenly = !cfg.isActive && !isFiring

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .heightIn(min = screenHeight)
                .padding(
                    horizontal = 16.dp,
                    vertical = (8.dp * scaleFactor).coerceIn(6.dp, 16.dp)
                ),
            verticalArrangement = if (distributeEvenly) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.spacedBy(4.dp)
            }
        ) {
            // Firing Status Card
            if (isFiring) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.notif_alarm_title), style = titleStyle)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    if (AlarmFiringService.isFiring.value) {
                                        val intent = Intent(ctx, AlarmFiringService::class.java).apply { action = AlarmFiringService.ACTION_ACCEPT }
                                        ctx.startService(intent)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(stringResource(R.string.btn_accept), fontSize = bodyStyle.fontSize) }
                            OutlinedButton(
                                onClick = {
                                    if (AlarmFiringService.isFiring.value) {
                                        val intent = Intent(ctx, AlarmFiringService::class.java).apply { action = AlarmFiringService.ACTION_DISMISS }
                                        ctx.startService(intent)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(stringResource(R.string.btn_dismiss), fontSize = bodyStyle.fontSize) }
                        }
                    }
                }
            }

            // Status Section
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (cfg.isActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = (64.dp * scaleFactor).coerceIn(60.dp, 84.dp))
                        .padding(horizontal = 16.dp, vertical = (10.dp * scaleFactor).coerceIn(8.dp, 16.dp)),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            if (cfg.isActive) stringResource(R.string.status_active) else stringResource(R.string.status_inactive),
                            style = titleStyle,
                            color = if (cfg.isActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (cfg.isActive) {
                            Text(
                                stringResource(R.string.running_range, fmtTime(cfg.startHour, cfg.startMinute), fmtTime(cfg.endHour, cfg.endMinute)),
                                style = bodyStyle,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { vm.startManualAloneTime() },
                            modifier = Modifier.height((44.dp * scaleFactor).coerceIn(40.dp, 56.dp)),
                            contentPadding = PaddingValues(horizontal = (12.dp * scaleFactor).coerceIn(8.dp, 16.dp))
                        ) {
                            Text(stringResource(R.string.btn_alone_time), fontSize = bodyStyle.fontSize)
                        }
                        FilledTonalButton(
                            onClick = {
                                if (!cfg.isActive && cfg.repeatDays.isNotEmpty()) {
                                    val zone = java.time.ZoneId.systemDefault()
                                    val now = java.time.ZonedDateTime.now(zone)
                                    val today = now.toLocalDate()
                                    if (!cfg.repeatDays.contains(today.dayOfWeek.value) && cfg.windowMinutes >= cfg.minIntervalMin) {
                                        val todayStart = today.atTime(cfg.startHour, cfg.startMinute).atZone(zone)
                                        val todayEnd = today.atTime(cfg.endHour, cfg.endMinute).atZone(zone)
                                        val remainingMsToday = if (now.isBefore(todayStart)) {
                                            java.time.Duration.between(todayStart, todayEnd).toMillis()
                                        } else if (now.isBefore(todayEnd)) {
                                            java.time.Duration.between(now, todayEnd).toMillis()
                                        } else {
                                            0L
                                        }
                                        if (remainingMsToday >= cfg.minIntervalMin * 60_000L) {
                                            showIncludeTodayDialog = true
                                            return@FilledTonalButton
                                        }
                                    }
                                }
                                vm.saveAndToggleActive(cfg.minIntervalMin, cfg.maxIntervalMin, cfg.adjustmentPercent)
                            },
                            colors = if (cfg.isActive) {
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color(0xFFFFD1DC),
                                    contentColor = Color(0xFF4A151C)
                                )
                            } else {
                                ButtonDefaults.filledTonalButtonColors()
                            },
                            modifier = Modifier.height((44.dp * scaleFactor).coerceIn(40.dp, 56.dp)),
                            contentPadding = PaddingValues(horizontal = (12.dp * scaleFactor).coerceIn(8.dp, 16.dp))
                        ) {
                            Text(if (cfg.isActive) stringResource(R.string.btn_stop) else stringResource(R.string.btn_start), fontSize = bodyStyle.fontSize)
                        }
                    }
                }
            }

            if (cfg.isActive) {
                // Next Alone Time Section (under "Alarm Active" and above "Alerts")
                NextAloneTimeSection(
                    cfg = cfg,
                    nowMillis = currentTime,
                    headerStyle = sectionHeaderStyle,
                    bodyStyle = bodyStyle,
                    scaleFactor = scaleFactor,
                    topPadding = sectionTopPadding,
                    bottomPadding = sectionBottomPadding,
                    onPickTimeAlone = { vm.setTimeAloneSeconds(it) },
                    onTogglePreviousTimeAlone = { vm.togglePreviousTimeAlone() },
                    onToggleTimeAloneLocked = { vm.toggleTimeAloneLocked() },
                    onStartForToday = { vm.startForToday() }
                )

                // When active: Alerts section is always visible and editable
                AlertsSection(
                    cfg = cfg, vm = vm,
                    headerStyle = sectionHeaderStyle, bodyStyle = bodyStyle, scaleFactor = scaleFactor,
                    topPadding = sectionTopPadding, bottomPadding = sectionBottomPadding
                )

                // Edit Settings / Hide Settings toggle button
                OutlinedButton(
                    onClick = { showSettings = !showSettings },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = sectionTopPadding, bottom = sectionBottomPadding)
                ) {
                    Icon(
                        imageVector = if (showSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(if (showSettings) R.string.btn_hide_settings else R.string.btn_view_settings),
                        fontSize = bodyStyle.fontSize
                    )
                }

                if (showSettings) {
                    Text(
                        text = stringResource(R.string.settings_applies_next_alone_time),
                        style = labelStyle.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                    AlmostDoneAndAdjustmentSection(
                        cfg = cfg,
                        vm = vm,
                        enabled = true,
                        headerStyle = sectionHeaderStyle,
                        largeStyle = largeStyle,
                        labelStyle = labelStyle,
                        cardVerticalPadding = cardVerticalPadding,
                        topPadding = sectionTopPadding,
                        bottomPadding = sectionBottomPadding
                    )

                    HorizontalDivider(modifier = Modifier.padding(top = sectionTopPadding + 4.dp, bottom = 4.dp))

                    Text(
                        text = stringResource(R.string.settings_applies_after_alone_time),
                        style = labelStyle.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                    ScheduleSection(
                        cfg = cfg,
                        vm = vm,
                        enabled = true,
                        headerStyle = sectionHeaderStyle,
                        valueStyle = titleStyle,
                        labelStyle = labelStyle,
                        scaleFactor = scaleFactor,
                        topPadding = sectionTopPadding,
                        bottomPadding = sectionBottomPadding
                    )
                    RepeatDaysSection(cfg, vm, true, sectionHeaderStyle, labelStyle, scaleFactor, sectionTopPadding, sectionBottomPadding)

                    if (cfg.windowMinutes < cfg.minIntervalMin) {
                        Text(
                            stringResource(R.string.warning_window_too_small),
                            color = MaterialTheme.colorScheme.error,
                            style = bodyStyle,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                ScheduleSection(
                    cfg = cfg,
                    vm = vm,
                    enabled = true,
                    headerStyle = sectionHeaderStyle,
                    valueStyle = titleStyle,
                    labelStyle = labelStyle,
                    scaleFactor = scaleFactor,
                    topPadding = 0.dp,
                    bottomPadding = sectionBottomPadding
                )
                TimeAloneSection(cfg, vm, true, sectionHeaderStyle, largeStyle, labelStyle, cardVerticalPadding, sectionTopPadding, sectionBottomPadding)
                AlertsSection(cfg, vm, sectionHeaderStyle, bodyStyle, scaleFactor, sectionTopPadding, sectionBottomPadding)
                AlmostDoneSection(cfg, vm, true, sectionHeaderStyle, largeStyle, cardVerticalPadding, sectionTopPadding, sectionBottomPadding)
                Column(modifier = Modifier.fillMaxWidth()) {
                    RepeatDaysSection(cfg, vm, true, sectionHeaderStyle, labelStyle, scaleFactor, sectionTopPadding, sectionBottomPadding)
                    if (cfg.windowMinutes < cfg.minIntervalMin) {
                        Text(
                            stringResource(R.string.warning_window_too_small),
                            color = MaterialTheme.colorScheme.error,
                            style = bodyStyle,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

// ── Sections ─────────────────────────────────────────────

@Composable
private fun NextAloneTimeSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    nowMillis: Long,
    headerStyle: androidx.compose.ui.text.TextStyle,
    bodyStyle: androidx.compose.ui.text.TextStyle,
    scaleFactor: Float,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPickTimeAlone: (Long) -> Unit,
    onTogglePreviousTimeAlone: () -> Unit,
    onToggleTimeAloneLocked: () -> Unit,
    onStartForToday: () -> Unit
) {
    val ctx = LocalContext.current
    var showDurationDialog by remember { mutableStateOf(false) }
    val display = remember(cfg.nextTriggerMillis, nowMillis) {
        AlarmScheduler.getNextTriggerDisplay(ctx, cfg.nextTriggerMillis, nowMillis)
    }
    val canStartForToday = remember(
        cfg.repeatDays,
        cfg.overrideTodayDate,
        cfg.nextTriggerMillis,
        cfg.startHour,
        cfg.startMinute,
        cfg.endHour,
        cfg.endMinute,
        cfg.minIntervalMin,
        nowMillis
    ) {
        if (cfg.repeatDays.isEmpty()) {
            false
        } else {
            val zone = java.time.ZoneId.systemDefault()
            val now = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = now.toLocalDate()
            val alreadyScheduledToday = cfg.nextTriggerMillis?.takeIf { it > 0L }?.let { triggerMs ->
                java.time.Instant.ofEpochMilli(triggerMs).atZone(zone).toLocalDate() == today
            } ?: false
            if (cfg.repeatDays.contains(today.dayOfWeek.value) ||
                cfg.overrideTodayDate == today.toString() ||
                alreadyScheduledToday
            ) {
                false
            } else {
                val todayStart = today.atTime(cfg.startHour, cfg.startMinute).atZone(zone)
                val todayEnd = today.atTime(cfg.endHour, cfg.endMinute).atZone(zone)
                if (!now.isBefore(todayStart) && now.isBefore(todayEnd)) {
                    val remainingMsToday = java.time.Duration.between(now, todayEnd).toMillis()
                    remainingMsToday >= cfg.minIntervalMin * 60_000L
                } else {
                    false
                }
            }
        }
    }

    Text(
        stringResource(R.string.section_next_alone_time),
        style = headerStyle,
        modifier = Modifier.padding(top = topPadding, bottom = bottomPadding)
    )
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = (18.dp * scaleFactor).coerceIn(14.dp, 26.dp), horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = display.timeText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = (MaterialTheme.typography.displaySmall.fontSize * scaleFactor),
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (display.countdownText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp * scaleFactor))
                Text(
                    text = display.countdownText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (MaterialTheme.typography.titleMedium.fontSize * scaleFactor),
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp * scaleFactor))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { showDurationDialog = true },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = (12.dp * scaleFactor).coerceIn(10.dp, 16.dp),
                            vertical = (6.dp * scaleFactor).coerceIn(4.dp, 8.dp)
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.next_alone_duration,
                                fmtCompactDuration(cfg.timeAloneSeconds)
                            ),
                            style = bodyStyle.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.label_time_alone),
                            modifier = Modifier.size((15.dp * scaleFactor).coerceIn(13.dp, 18.dp)),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
                val canTogglePrev = cfg.previousTimeAloneSeconds != null &&
                    cfg.previousTimeAloneSeconds != cfg.timeAloneSeconds
                if (canTogglePrev) {
                    Surface(
                        onClick = onTogglePreviousTimeAlone,
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)
                    ) {
                        Box(
                            modifier = Modifier.padding(
                                horizontal = (8.dp * scaleFactor).coerceIn(6.dp, 12.dp),
                                vertical = (6.dp * scaleFactor).coerceIn(4.dp, 8.dp)
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cfg.isTimeAloneReverted) {
                                    Icons.AutoMirrored.Filled.Redo
                                } else {
                                    Icons.AutoMirrored.Filled.Undo
                                },
                                contentDescription = stringResource(
                                    if (cfg.isTimeAloneReverted) R.string.cd_redo_time_alone else R.string.cd_undo_time_alone
                                ),
                                modifier = Modifier.size((18.dp * scaleFactor).coerceIn(16.dp, 22.dp)),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Surface(
                    onClick = onToggleTimeAloneLocked,
                    shape = MaterialTheme.shapes.small,
                    color = if (cfg.isTimeAloneLocked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)
                    }
                ) {
                    Box(
                        modifier = Modifier.padding(
                            horizontal = (8.dp * scaleFactor).coerceIn(6.dp, 12.dp),
                            vertical = (6.dp * scaleFactor).coerceIn(4.dp, 8.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (cfg.isTimeAloneLocked) {
                                Icons.Default.Lock
                            } else {
                                Icons.Default.LockOpen
                            },
                            contentDescription = stringResource(
                                if (cfg.isTimeAloneLocked) R.string.cd_unlock_time_alone else R.string.cd_lock_time_alone
                            ),
                            modifier = Modifier.size((18.dp * scaleFactor).coerceIn(16.dp, 22.dp)),
                            tint = if (cfg.isTimeAloneLocked) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            }
                        )
                    }
                }
            }
        }
    }
    if (showDurationDialog) {
        TimeAloneKeypadDialog(
            seconds = cfg.timeAloneSeconds,
            onDismiss = { showDurationDialog = false },
            onConfirm = {
                onPickTimeAlone(it)
                showDurationDialog = false
            }
        )
    }
    if (canStartForToday) {
        FilledTonalButton(
            onClick = onStartForToday,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(44.dp * scaleFactor)
        ) {
            Text(stringResource(R.string.btn_start_for_today), fontSize = bodyStyle.fontSize)
        }
    }
}

@Composable
private fun ScheduleSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    enabled: Boolean,
    headerStyle: androidx.compose.ui.text.TextStyle,
    valueStyle: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    scaleFactor: Float,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    var showTimeWindowDialog by remember { mutableStateOf(false) }
    var showIntervalDialog by remember { mutableStateOf(false) }

    val windowMinutes = cfg.windowMinutes
    val windowValue = "${fmtTime(cfg.startHour, cfg.startMinute)} – ${fmtTime(cfg.endHour, cfg.endMinute)}"
    val windowPill = fmtWindowMinutes(windowMinutes)

    val intervalValue = if (cfg.minIntervalMin == cfg.maxIntervalMin) {
        "${cfg.minIntervalMin}m"
    } else {
        "${cfg.minIntervalMin}m – ${cfg.maxIntervalMin}m"
    }
    val intervalExceedsWindow = windowMinutes <= 0 || cfg.minIntervalMin > windowMinutes
    val intervalPill = if (intervalExceedsWindow) {
        stringResource(R.string.pill_exceeds_window)
    } else {
        val low = (windowMinutes / cfg.maxIntervalMin).coerceAtLeast(1)
        val high = (windowMinutes / cfg.minIntervalMin).coerceAtLeast(low)
        if (low == high) {
            stringResource(R.string.pill_alarms_per_day_single, low)
        } else {
            stringResource(R.string.pill_alarms_per_day_range, low, high)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.section_schedule),
            style = headerStyle,
            modifier = Modifier.padding(top = topPadding, bottom = bottomPadding)
        )
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScheduleRow(
                    label = stringResource(R.string.time_window),
                    value = windowValue,
                    pillText = windowPill,
                    pillIsError = false,
                    enabled = enabled,
                    labelStyle = labelStyle,
                    valueStyle = valueStyle,
                    scaleFactor = scaleFactor,
                    onClick = { showTimeWindowDialog = true }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                ScheduleRow(
                    label = stringResource(R.string.label_interval_range_short),
                    value = intervalValue,
                    pillText = intervalPill,
                    pillIsError = intervalExceedsWindow,
                    enabled = enabled,
                    labelStyle = labelStyle,
                    valueStyle = valueStyle,
                    scaleFactor = scaleFactor,
                    onClick = { showIntervalDialog = true }
                )
            }
        }
    }

    if (showTimeWindowDialog) {
        TimeWindowRangeDialog(
            startHour = cfg.startHour,
            startMinute = cfg.startMinute,
            endHour = cfg.endHour,
            endMinute = cfg.endMinute,
            onDismiss = { showTimeWindowDialog = false },
            onConfirm = { sH, sM, eH, eM ->
                vm.updateConfig {
                    copy(
                        startHour = sH,
                        startMinute = sM,
                        endHour = eH,
                        endMinute = eM
                    )
                }
                showTimeWindowDialog = false
            }
        )
    }

    if (showIntervalDialog) {
        IntervalRangePickerDialog(
            minIntervalMin = cfg.minIntervalMin,
            maxIntervalMin = cfg.maxIntervalMin,
            windowMinutes = cfg.windowMinutes,
            onDismiss = { showIntervalDialog = false },
            onConfirm = { newMin, newMax ->
                vm.updateConfig {
                    copy(
                        minIntervalMin = newMin,
                        maxIntervalMin = newMax
                    )
                }
                showIntervalDialog = false
            }
        )
    }
}

@Composable
private fun ScheduleRow(
    label: String,
    value: String,
    pillText: String,
    pillIsError: Boolean,
    enabled: Boolean,
    labelStyle: androidx.compose.ui.text.TextStyle,
    valueStyle: androidx.compose.ui.text.TextStyle,
    scaleFactor: Float,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(
                horizontal = 14.dp,
                vertical = (10.dp * scaleFactor).coerceIn(8.dp, 14.dp)
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = labelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = valueStyle.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                }
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (pillIsError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
            ) {
                Text(
                    text = pillText,
                    style = labelStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = if (pillIsError) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size((20.dp * scaleFactor).coerceIn(18.dp, 24.dp))
            )
        }
    }
}

@Composable
private fun TimeAloneSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    enabled: Boolean,
    headerStyle: androidx.compose.ui.text.TextStyle,
    largeStyle: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    cardVerticalPadding: androidx.compose.ui.unit.Dp,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topPadding, bottom = bottomPadding + 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    stringResource(R.string.label_time_alone),
                    style = headerStyle
                )
                val canTogglePrev = enabled &&
                    cfg.previousTimeAloneSeconds != null &&
                    cfg.previousTimeAloneSeconds != cfg.timeAloneSeconds
                if (canTogglePrev) {
                    IconButton(
                        onClick = { vm.togglePreviousTimeAlone() },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = if (cfg.isTimeAloneReverted) {
                                Icons.AutoMirrored.Filled.Redo
                            } else {
                                Icons.AutoMirrored.Filled.Undo
                            },
                            contentDescription = stringResource(
                                if (cfg.isTimeAloneReverted) R.string.cd_redo_time_alone else R.string.cd_undo_time_alone
                            ),
                            modifier = Modifier.size(19.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = { vm.toggleTimeAloneLocked() },
                    enabled = enabled,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = if (cfg.isTimeAloneLocked) {
                            Icons.Default.Lock
                        } else {
                            Icons.Default.LockOpen
                        },
                        contentDescription = stringResource(
                            if (cfg.isTimeAloneLocked) R.string.cd_unlock_time_alone else R.string.cd_lock_time_alone
                        ),
                        modifier = Modifier.size(18.dp),
                        tint = when {
                            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            cfg.isTimeAloneLocked -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        }
                    )
                }
            }
            Text(
                stringResource(R.string.label_adjustment),
                style = headerStyle,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DurationPickerCard(
                seconds = cfg.timeAloneSeconds, enabled = enabled, textStyle = largeStyle,
                verticalPadding = cardVerticalPadding,
                onPick = { vm.setTimeAloneSeconds(it) },
                modifier = Modifier.weight(1f)
            )
            AdjustmentPickerCard(
                cfg = cfg,
                enabled = enabled,
                textStyle = largeStyle,
                labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onPick = { pct -> vm.updateConfig { copy(adjustmentPercent = pct) } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AlmostDoneAndAdjustmentSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    enabled: Boolean,
    headerStyle: androidx.compose.ui.text.TextStyle,
    largeStyle: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    cardVerticalPadding: androidx.compose.ui.unit.Dp,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topPadding, bottom = bottomPadding + 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.section_almost_done),
                style = headerStyle,
                modifier = Modifier.weight(1f)
            )
            Text(
                stringResource(R.string.label_adjustment),
                style = headerStyle,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlmostDonePickerCard(
                seconds = cfg.almostDoneSeconds,
                enabled = enabled,
                textStyle = largeStyle,
                verticalPadding = cardVerticalPadding,
                onPick = { vm.updateConfig { copy(almostDoneSeconds = it) } },
                modifier = Modifier.weight(1f)
            )
            AdjustmentPickerCard(
                cfg = cfg,
                enabled = enabled,
                textStyle = largeStyle,
                labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onPick = { pct -> vm.updateConfig { copy(adjustmentPercent = pct) } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AlertsSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    headerStyle: androidx.compose.ui.text.TextStyle,
    bodyStyle: androidx.compose.ui.text.TextStyle,
    scaleFactor: Float,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.section_alerts),
            style = headerStyle,
            modifier = Modifier.padding(top = topPadding, bottom = bottomPadding)
        )
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = (4.dp * scaleFactor).coerceIn(3.dp, 8.dp)),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ToggleRow(
                    label = stringResource(R.string.alert_sound),
                    checked = cfg.soundEnabled,
                    durationSeconds = cfg.soundDurationSeconds,
                    textStyle = bodyStyle,
                    scale = scaleFactor,
                    onDurationPick = { vm.updateConfig { copy(soundDurationSeconds = it) } },
                    onToggle = { vm.updateConfig { copy(soundEnabled = it) } }
                )
                ToggleRow(
                    label = stringResource(R.string.alert_vibration),
                    checked = cfg.vibrationEnabled,
                    durationSeconds = cfg.vibrationDurationSeconds,
                    textStyle = bodyStyle,
                    scale = scaleFactor,
                    onDurationPick = { vm.updateConfig { copy(vibrationDurationSeconds = it) } },
                    onToggle = { vm.updateConfig { copy(vibrationEnabled = it) } }
                )
            }
        }
    }
}

@Composable
private fun AlmostDoneSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    enabled: Boolean,
    headerStyle: androidx.compose.ui.text.TextStyle,
    largeStyle: androidx.compose.ui.text.TextStyle,
    cardVerticalPadding: androidx.compose.ui.unit.Dp,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.section_almost_done),
            style = headerStyle,
            modifier = Modifier.padding(top = topPadding, bottom = bottomPadding)
        )
        AlmostDonePickerCard(
            seconds = cfg.almostDoneSeconds,
            enabled = enabled,
            textStyle = largeStyle,
            verticalPadding = cardVerticalPadding,
            onPick = { vm.updateConfig { copy(almostDoneSeconds = it) } }
        )
    }
}

@Composable
private fun RepeatDaysSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    enabled: Boolean,
    headerStyle: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    scaleFactor: Float,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.section_repeat),
            style = headerStyle,
            modifier = Modifier.padding(top = topPadding, bottom = bottomPadding)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (dow in DayOfWeek.entries) {
                val selected = cfg.repeatDays.contains(dow.value)
                FilterChip(
                    selected = selected, enabled = enabled,
                    onClick = {
                        val newDays = if (selected) cfg.repeatDays - dow.value else cfg.repeatDays + dow.value
                        vm.updateConfig { copy(repeatDays = newDays) }
                    },
                    label = { Text(dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()), fontSize = labelStyle.fontSize) },
                    modifier = Modifier
                        .weight(1f)
                        .height((36.dp * scaleFactor).coerceIn(32.dp, 44.dp)),
                    shape = MaterialTheme.shapes.extraSmall
                )
            }
        }
        if (cfg.repeatDays.isEmpty()) {
            Text(
                stringResource(R.string.repeat_hint),
                style = labelStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// ── Helpers ──────────────────────────────────────────────

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    durationSeconds: Long,
    textStyle: androidx.compose.ui.text.TextStyle,
    scale: Float,
    onDurationPick: (Long) -> Unit,
    onToggle: (Boolean) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val m = durationSeconds / 60
    val s = durationSeconds % 60

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height((34.dp * scale).coerceIn(32.dp, 46.dp)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = textStyle)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedCard(
                onClick = { showDialog = true }
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("%02d:%02d".format(m, s), style = textStyle)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                modifier = Modifier.scale(0.7f * scale)
            )
        }
    }

    if (showDialog) {
        DurationPresetDialog(
            title = label,
            seconds = durationSeconds,
            allowOff = false,
            presets = listOf("2s" to 2L, "5s" to 5L, "10s" to 10L, "15s" to 15L, "30s" to 30L),
            onDismiss = { showDialog = false },
            onConfirm = {
                onDurationPick(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun AdjustmentPickerCard(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    enabled: Boolean,
    textStyle: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    verticalPadding: androidx.compose.ui.unit.Dp = 8.dp,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedDisplayCard(
        label = "%",
        value = cfg.adjustmentPercent.toString(),
        enabled = enabled,
        textStyle = textStyle,
        labelStyle = labelStyle,
        verticalPadding = verticalPadding,
        onClick = { showDialog = true },
        modifier = modifier
    )

    if (showDialog) {
        AdjustmentPickerDialog(
            currentPercent = cfg.adjustmentPercent,
            currentTimeAloneSeconds = cfg.timeAloneSeconds,
            isTimeAloneLocked = cfg.isTimeAloneLocked,
            onDismiss = { showDialog = false },
            onConfirm = {
                onPick(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun DurationPickerCard(
    seconds: Long, enabled: Boolean, textStyle: androidx.compose.ui.text.TextStyle,
    verticalPadding: androidx.compose.ui.unit.Dp = 8.dp,
    onPick: (Long) -> Unit, modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60

    OutlinedCard(onClick = { if (enabled) showDialog = true }, modifier = modifier, enabled = enabled) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            Text("%02d:%02d:%02d".format(h, m, s), style = textStyle)
        }
    }
    if (showDialog) {
        TimeAloneKeypadDialog(
            seconds = seconds,
            onDismiss = { showDialog = false },
            onConfirm = {
                onPick(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun AlmostDonePickerCard(
    seconds: Long,
    enabled: Boolean,
    textStyle: androidx.compose.ui.text.TextStyle,
    verticalPadding: androidx.compose.ui.unit.Dp = 8.dp,
    onPick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val m = seconds / 60
    val s = seconds % 60

    OutlinedCard(onClick = { if (enabled) showDialog = true }, modifier = modifier, enabled = enabled) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            val display = if (seconds == 0L) {
                stringResource(R.string.label_off)
            } else {
                "%02d:%02d".format(m, s)
            }
            Text(display, style = textStyle)
        }
    }

    if (showDialog) {
        DurationPresetDialog(
            title = stringResource(R.string.section_almost_done),
            seconds = seconds,
            allowOff = true,
            presets = listOf("15s" to 15L, "30s" to 30L, "1m" to 60L, "2m" to 120L),
            onDismiss = { showDialog = false },
            onConfirm = {
                onPick(it)
                showDialog = false
            }
        )
    }
}

private fun fmtTime(h: Int, m: Int): String =
    "%02d:%02d".format(h, m)

private fun fmtWindowMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

private fun fmtCompactDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return buildList {
        if (h > 0L) add("${h}h")
        if (m > 0L) add("${m}m")
        if (s > 0L || (h == 0L && m == 0L)) add("${s}s")
    }.joinToString(" ")
}
