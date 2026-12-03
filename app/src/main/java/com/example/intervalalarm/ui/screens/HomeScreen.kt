package com.example.intervalalarm.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.intervalalarm.R
import com.example.intervalalarm.alarm.AlarmScheduler
import com.example.intervalalarm.ui.AlarmViewModel
import com.example.intervalalarm.service.AlarmFiringService
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AlarmViewModel) {
    val cfg by vm.config.collectAsState()
    val isFiring by AlarmFiringService.isFiring.collectAsState()
    val scroll = rememberScrollState()
    val ctx = LocalContext.current
    val focusManager = LocalFocusManager.current

    var minText by remember(cfg.minIntervalMin) { mutableStateOf(cfg.minIntervalMin.toString()) }
    var maxText by remember(cfg.maxIntervalMin) { mutableStateOf(cfg.maxIntervalMin.toString()) }
    var adjText by remember(cfg.adjustmentPercent) { mutableStateOf(cfg.adjustmentPercent.toString()) }
    var validationToast by remember { mutableStateOf<Toast?>(null) }

    val resolveValidatedFields: () -> Triple<Int, Int, Int> = {
        val currentMin = (minText.toIntOrNull() ?: cfg.minIntervalMin).coerceAtLeast(1)
        val currentMax = (maxText.toIntOrNull() ?: cfg.maxIntervalMin).coerceAtLeast(1)
        val validMax = maxOf(currentMin, currentMax)
        val validMin = currentMin.coerceIn(1, validMax)
        val validAdj = (adjText.toIntOrNull() ?: cfg.adjustmentPercent).coerceIn(1, 100)

        minText = validMin.toString()
        maxText = validMax.toString()
        adjText = validAdj.toString()

        Triple(validMin, validMax, validAdj)
    }

    val commitFields: () -> Unit = {
        val (validMin, validMax, validAdj) = resolveValidatedFields()
        if (validMin != cfg.minIntervalMin || validMax != cfg.maxIntervalMin || validAdj != cfg.adjustmentPercent) {
            vm.updateConfig {
                copy(
                    minIntervalMin = validMin,
                    maxIntervalMin = validMax,
                    adjustmentPercent = validAdj
                )
            }
        }
    }

    val onMinTextChange: (String) -> Unit = { newText ->
        val currentMax = maxText.toIntOrNull()?.coerceAtLeast(1) ?: cfg.maxIntervalMin
        val parsed = newText.toIntOrNull()
        if (newText.isEmpty()) {
            minText = newText
        } else if (newText.all { it.isDigit() } && newText.length <= 4 && parsed != null) {
            if (parsed > currentMax) {
                validationToast?.cancel()
                validationToast = Toast.makeText(
                    ctx,
                    ctx.getString(R.string.msg_min_exceeds_max),
                    Toast.LENGTH_SHORT
                ).also { it.show() }
            } else if (parsed >= 1) {
                minText = newText
            }
        }
    }

    val onMaxTextChange: (String) -> Unit = { newText ->
        val parsed = newText.toIntOrNull()
        if (newText.isEmpty() || (newText.all { it.isDigit() } && newText.length <= 4 && parsed != null && parsed >= 1)) {
            maxText = newText
        }
    }

    val onAdjTextChange: (String) -> Unit = { newText ->
        val parsed = newText.toIntOrNull()
        if (newText.isEmpty() || (newText.all { it.isDigit() } && newText.length <= 3 && parsed != null && parsed in 1..100)) {
            adjText = newText
        }
    }

    val currentTime by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(10_000L)
            value = System.currentTimeMillis()
        }
    }
    var showSettings by remember(cfg.isActive) { mutableStateOf(false) }
    var pendingStartFields by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }

    LaunchedEffect(cfg.isActive) {
        vm.checkAndRescheduleIfOverdue()
    }

    pendingStartFields?.let { (validMin, validMax, validAdj) ->
        AlertDialog(
            onDismissRequest = { pendingStartFields = null },
            title = { Text(stringResource(R.string.dialog_include_today_title)) },
            text = { Text(stringResource(R.string.dialog_include_today_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingStartFields = null
                        vm.saveAndToggleActive(validMin, validMax, validAdj, includeTodayOverride = true)
                    }
                ) {
                    Text(stringResource(R.string.btn_include_today))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingStartFields = null
                        vm.saveAndToggleActive(validMin, validMax, validAdj, includeTodayOverride = false)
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
                            onClick = {
                                commitFields()
                                focusManager.clearFocus()
                                vm.startManualAloneTime()
                            },
                            modifier = Modifier.height((44.dp * scaleFactor).coerceIn(40.dp, 56.dp)),
                            contentPadding = PaddingValues(horizontal = (12.dp * scaleFactor).coerceIn(8.dp, 16.dp))
                        ) {
                            Text(stringResource(R.string.btn_alone_time), fontSize = bodyStyle.fontSize)
                        }
                        FilledTonalButton(
                            onClick = {
                                val (validMin, validMax, validAdj) = resolveValidatedFields()
                                focusManager.clearFocus()
                                if (!cfg.isActive && cfg.repeatDays.isNotEmpty()) {
                                    val zone = java.time.ZoneId.systemDefault()
                                    val now = java.time.ZonedDateTime.now(zone)
                                    val today = now.toLocalDate()
                                    if (!cfg.repeatDays.contains(today.dayOfWeek.value) && cfg.windowMinutes >= validMin) {
                                        val todayStart = today.atTime(cfg.startHour, cfg.startMinute).atZone(zone)
                                        val todayEnd = today.atTime(cfg.endHour, cfg.endMinute).atZone(zone)
                                        val remainingMsToday = if (now.isBefore(todayStart)) {
                                            java.time.Duration.between(todayStart, todayEnd).toMillis()
                                        } else if (now.isBefore(todayEnd)) {
                                            java.time.Duration.between(now, todayEnd).toMillis()
                                        } else {
                                            0L
                                        }
                                        if (remainingMsToday >= validMin * 60_000L) {
                                            pendingStartFields = Triple(validMin, validMax, validAdj)
                                            return@FilledTonalButton
                                        }
                                    }
                                }
                                vm.saveAndToggleActive(validMin, validMax, validAdj)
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
                    onClick = {
                        if (showSettings) {
                            commitFields()
                            focusManager.clearFocus()
                        }
                        showSettings = !showSettings
                    },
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
                        adjText = adjText,
                        onAdjTextChange = onAdjTextChange,
                        onCommit = commitFields,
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
                    TimeWindowSection(cfg, vm, true, sectionHeaderStyle, largeStyle, labelStyle, cardVerticalPadding, sectionTopPadding, sectionBottomPadding)
                    IntervalRangeSection(minText, onMinTextChange, maxText, onMaxTextChange, commitFields, true, sectionHeaderStyle, largeStyle, labelStyle, cardVerticalPadding, sectionTopPadding, sectionBottomPadding)
                    RepeatDaysSection(cfg, vm, true, sectionHeaderStyle, labelStyle, scaleFactor, sectionTopPadding, sectionBottomPadding)

                    val effectiveMin = minText.toIntOrNull() ?: cfg.minIntervalMin
                    if (cfg.windowMinutes < effectiveMin) {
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
                TimeWindowSection(cfg, vm, true, sectionHeaderStyle, largeStyle, labelStyle, cardVerticalPadding, 0.dp, sectionBottomPadding)
                TimeAloneSection(cfg, vm, adjText, onAdjTextChange, commitFields, true, sectionHeaderStyle, largeStyle, labelStyle, cardVerticalPadding, sectionTopPadding, sectionBottomPadding)
                IntervalRangeSection(minText, onMinTextChange, maxText, onMaxTextChange, commitFields, true, sectionHeaderStyle, largeStyle, labelStyle, cardVerticalPadding, sectionTopPadding, sectionBottomPadding)
                AlertsSection(cfg, vm, sectionHeaderStyle, bodyStyle, scaleFactor, sectionTopPadding, sectionBottomPadding)
                AlmostDoneSection(cfg, vm, true, sectionHeaderStyle, largeStyle, cardVerticalPadding, sectionTopPadding, sectionBottomPadding)
                Column(modifier = Modifier.fillMaxWidth()) {
                    RepeatDaysSection(cfg, vm, true, sectionHeaderStyle, labelStyle, scaleFactor, sectionTopPadding, sectionBottomPadding)
                    val effectiveMin = minText.toIntOrNull() ?: cfg.minIntervalMin
                    if (cfg.windowMinutes < effectiveMin) {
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
        TimeAlonePickerDialog(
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
private fun TimeWindowSection(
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
        Text(
            stringResource(R.string.time_window),
            style = headerStyle,
            modifier = Modifier.padding(top = topPadding, bottom = bottomPadding + 2.dp)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimePickerCard(
                label = stringResource(R.string.label_start),
                hour = cfg.startHour, minute = cfg.startMinute,
                enabled = enabled, textStyle = largeStyle, labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onPick = { h, m -> vm.updateConfig { copy(startHour = h, startMinute = m) } },
                modifier = Modifier.weight(1f)
            )
            TimePickerCard(
                label = stringResource(R.string.label_end),
                hour = cfg.endHour, minute = cfg.endMinute,
                enabled = enabled, textStyle = largeStyle, labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onPick = { h, m -> vm.updateConfig { copy(endHour = h, endMinute = m) } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TimeAloneSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    adjText: String,
    onAdjTextChange: (String) -> Unit,
    onCommit: () -> Unit,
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
            IntervalField(
                label = "%", value = adjText, enabled = enabled, textStyle = largeStyle, labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onValueChange = onAdjTextChange,
                onCommit = onCommit,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AlmostDoneAndAdjustmentSection(
    cfg: com.example.intervalalarm.model.AlarmConfig,
    vm: AlarmViewModel,
    adjText: String,
    onAdjTextChange: (String) -> Unit,
    onCommit: () -> Unit,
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
            IntervalField(
                label = "%",
                value = adjText,
                enabled = enabled,
                textStyle = largeStyle,
                labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onValueChange = onAdjTextChange,
                onCommit = onCommit,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun IntervalRangeSection(
    minText: String,
    onMinTextChange: (String) -> Unit,
    maxText: String,
    onMaxTextChange: (String) -> Unit,
    onCommit: () -> Unit,
    enabled: Boolean,
    headerStyle: androidx.compose.ui.text.TextStyle,
    largeStyle: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    cardVerticalPadding: androidx.compose.ui.unit.Dp,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.interval_range),
            style = headerStyle,
            modifier = Modifier.padding(top = topPadding, bottom = bottomPadding + 2.dp)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IntervalField(
                label = stringResource(R.string.label_min_int), value = minText, enabled = enabled, textStyle = largeStyle, labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onValueChange = onMinTextChange,
                onCommit = onCommit,
                modifier = Modifier.weight(1f)
            )
            IntervalField(
                label = stringResource(R.string.label_max_int), value = maxText, enabled = enabled, textStyle = largeStyle, labelStyle = labelStyle,
                verticalPadding = cardVerticalPadding,
                onValueChange = onMaxTextChange,
                onCommit = onCommit,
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
        Card(modifier = Modifier.fillMaxWidth()) {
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
        var localM by remember { mutableStateOf(m.toString()) }
        var localS by remember { mutableStateOf(s.toString()) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val newM = localM.toLongOrNull() ?: 0L
                    val newS = localS.toLongOrNull() ?: 0L
                    val total = (newM * 60 + newS).coerceIn(1L, 3600L)
                    onDurationPick(total)
                    showDialog = false
                }) { Text(stringResource(R.string.dialog_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.dialog_cancel)) }
            },
            title = { Text(label) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = localM,
                        onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) localM = it },
                        label = { Text(stringResource(R.string.unit_minutes)) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = localS,
                        onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) localS = it },
                        label = { Text(stringResource(R.string.unit_seconds)) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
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
        TimeAlonePickerDialog(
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
private fun TimeAlonePickerDialog(
    seconds: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    var localH by remember { mutableStateOf(h.toString()) }
    var localM by remember { mutableStateOf(m.toString()) }
    var localS by remember { mutableStateOf(s.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val newH = localH.toLongOrNull() ?: 0L
                val newM = localM.toLongOrNull() ?: 0L
                val newS = localS.toLongOrNull() ?: 0L
                val total = (newH * 3600 + newM * 60 + newS).coerceIn(1L, 14400L)
                onConfirm(total)
            }) { Text(stringResource(R.string.dialog_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
        },
        title = { Text(stringResource(R.string.label_time_alone)) },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = localH,
                    onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) localH = it },
                    label = { Text(stringResource(R.string.unit_hours)) },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = localM,
                    onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) localM = it },
                    label = { Text(stringResource(R.string.unit_minutes)) },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = localS,
                    onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) localS = it },
                    label = { Text(stringResource(R.string.unit_seconds)) },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
    )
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
        var localM by remember { mutableStateOf(m.toString()) }
        var localS by remember { mutableStateOf(s.toString()) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val newM = localM.toLongOrNull() ?: 0L
                    val newS = localS.toLongOrNull() ?: 0L
                    val total = (newM * 60 + newS).coerceIn(0L, 3600L)
                    onPick(total)
                    showDialog = false
                }) { Text(stringResource(R.string.dialog_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.dialog_cancel)) }
            },
            title = { Text(stringResource(R.string.section_almost_done)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.hint_almost_done_dialog),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = localM,
                            onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) localM = it },
                            label = { Text(stringResource(R.string.unit_minutes)) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = localS,
                            onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) localS = it },
                            label = { Text(stringResource(R.string.unit_seconds)) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerCard(
    label: String, hour: Int, minute: Int, enabled: Boolean,
    textStyle: androidx.compose.ui.text.TextStyle, labelStyle: androidx.compose.ui.text.TextStyle,
    verticalPadding: androidx.compose.ui.unit.Dp = 8.dp,
    onPick: (Int, Int) -> Unit, modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val formatted = fmtTime(hour, minute)
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    )

    Box(
        modifier = modifier.clickable(enabled = enabled) { showDialog = true }
    ) {
        OutlinedTextFieldDefaults.DecorationBox(
            value = formatted,
            innerTextField = {
                Text(
                    text = formatted,
                    style = textStyle,
                    textAlign = TextAlign.Center,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            enabled = enabled,
            singleLine = true,
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            label = { Text(label, style = labelStyle) },
            colors = colors,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = verticalPadding),
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = enabled,
                    isError = false,
                    interactionSource = interactionSource,
                    colors = colors,
                    shape = CardDefaults.outlinedShape,
                    focusedBorderThickness = 2.dp,
                    unfocusedBorderThickness = 1.dp
                )
            }
        )
    }
    if (showDialog) {
        val tpState = rememberTimePickerState(initialHour = hour, initialMinute = minute)
        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    onPick(tpState.hour, tpState.minute)
                    showDialog = false
                }) { Text(stringResource(R.string.dialog_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.dialog_cancel)) }
            },
            text = { TimePicker(state = tpState) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IntervalField(
    label: String,
    value: String,
    enabled: Boolean,
    textStyle: androidx.compose.ui.text.TextStyle,
    labelStyle: androidx.compose.ui.text.TextStyle,
    verticalPadding: androidx.compose.ui.unit.Dp = 8.dp,
    onValueChange: (String) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    var wasFocused by remember { mutableStateOf(false) }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        interactionSource = interactionSource,
        textStyle = textStyle.copy(
            textAlign = TextAlign.Center,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                onCommit()
                focusManager.clearFocus()
            }
        ),
        modifier = modifier.onFocusChanged { focusState ->
            if (focusState.isFocused) {
                wasFocused = true
            } else if (wasFocused) {
                wasFocused = false
                onCommit()
            }
        },
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = innerTextField,
                enabled = enabled,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                label = { Text(label, style = labelStyle) },
                colors = colors,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = verticalPadding),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = enabled,
                        isError = false,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = CardDefaults.outlinedShape,
                        focusedBorderThickness = 2.dp,
                        unfocusedBorderThickness = 1.dp
                    )
                }
            )
        }
    )
}

private fun fmtTime(h: Int, m: Int): String =
    "%02d:%02d".format(h, m)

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
