package com.example.intervalalarm.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.intervalalarm.R
import com.example.intervalalarm.data.AlarmPreferences
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// ── Shared Main-Screen Notched Display Card ───────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutlinedDisplayCard(
    label: String,
    value: String,
    enabled: Boolean,
    textStyle: TextStyle,
    labelStyle: TextStyle,
    verticalPadding: Dp = 8.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
        modifier = modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        OutlinedTextFieldDefaults.DecorationBox(
            value = value,
            innerTextField = {
                Text(
                    text = value,
                    style = textStyle,
                    textAlign = TextAlign.Center,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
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
}

// ── 1A. Time Alone — Clock-Style Numeric Keypad ───────────────────────────────

@Composable
fun TimeAloneKeypadDialog(
    seconds: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    title: String = stringResource(R.string.label_time_alone),
    onRemove: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var digits by remember { mutableStateOf(secondsToHhMmSsDigits(seconds)) }
    var isFreshInput by remember { mutableStateOf(true) }

    val h = digits.substring(0, 2).toLong()
    val m = digits.substring(2, 4).toLong()
    val s = digits.substring(4, 6).toLong()
    val rawTotalSeconds = h * 3600L + m * 60L + s

    fun appendDigits(input: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val base = if (isFreshInput) "000000" else digits
        isFreshInput = false
        var next = base
        for (ch in input) {
            if (next[0] == '0') {
                next = next.substring(1) + ch
            }
        }
        digits = next
    }

    fun deleteDigit() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isFreshInput = false
        digits = "0" + digits.substring(0, 5)
    }

    fun clearAll() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isFreshInput = false
        digits = "000000"
    }

    fun nudge(deltaSeconds: Long) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val updated = (rawTotalSeconds + deltaSeconds).coerceIn(1L, 14400L)
        digits = secondsToHhMmSsDigits(updated)
        isFreshInput = false
    }

    val activeColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val unitActiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hasHours = h > 0L
    val hasMinutes = hasHours || m > 0L
    val hasSeconds = hasMinutes || s > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title)
                if (onRemove != null) {
                    TextButton(onClick = onRemove) {
                        Text(
                            text = stringResource(R.string.btn_remove),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = rawTotalSeconds > 0L,
                onClick = { onConfirm(rawTotalSeconds.coerceIn(1L, 14400L)) }
            ) {
                Text(stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Big HHh MMm SSs display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Bottom
                ) {
                    DurationUnitText(
                        value = digits.substring(0, 2),
                        unit = "h",
                        valueColor = if (hasHours) activeColor else mutedColor,
                        unitColor = if (hasHours) unitActiveColor else mutedColor
                    )
                    Spacer(Modifier.width(12.dp))
                    DurationUnitText(
                        value = digits.substring(2, 4),
                        unit = "m",
                        valueColor = if (hasMinutes) activeColor else mutedColor,
                        unitColor = if (hasMinutes) unitActiveColor else mutedColor
                    )
                    Spacer(Modifier.width(12.dp))
                    DurationUnitText(
                        value = digits.substring(4, 6),
                        unit = "s",
                        valueColor = if (hasSeconds) activeColor else mutedColor,
                        unitColor = if (hasSeconds) unitActiveColor else mutedColor
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Quick nudge chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val nudges = listOf("-10s" to -10L, "-5s" to -5L, "+5s" to 5L, "+10s" to 10L, "+30s" to 30L)
                    for ((lbl, delta) in nudges) {
                        CompactPillButton(
                            text = lbl,
                            selected = false,
                            tonal = true,
                            onClick = { nudge(delta) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3x4 Numeric Keypad
                NumericKeypadGrid(
                    onDigit = { appendDigits(it) },
                    onDelete = { deleteDigit() },
                    onClearAll = { clearAll() },
                    keySize = 50.dp
                )
            }
        }
    )
}

@Composable
private fun DurationUnitText(
    value: String,
    unit: String,
    valueColor: Color,
    unitColor: Color
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = value,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            text = unit,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = unitColor,
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumericKeypadGrid(
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onClearAll: () -> Unit,
    keySize: Dp
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("00", "0", "DEL")
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (row in rows) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (key in row) {
                    if (key == "DEL") {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .size(keySize)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = onDelete,
                                    onLongClick = onClearAll
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = stringResource(R.string.cd_keypad_delete),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = { onDigit(key) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.size(keySize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    fontSize = if (key == "00") 15.sp else 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 2C. Start & End — Circular 24-Hour Range Dial ─────────────────────────────

private enum class TimeTarget { START, END }
private enum class DialDragMode { NONE, START, END, WHOLE_ARC }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeWindowRangeDialog(
    startHour: Int,
    startMinute: Int,
    endHour: Int,
    endMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (startHour: Int, startMinute: Int, endHour: Int, endMinute: Int) -> Unit
) {
    val initialStart = (startHour * 60 + startMinute).coerceIn(0, 1438)
    val initialEndRaw = (endHour * 60 + endMinute).coerceIn(1, 1439)
    val initialEnd = if (initialEndRaw > initialStart) {
        initialEndRaw
    } else {
        (initialStart + 60).coerceAtMost(1439)
    }

    var startMin by remember { mutableIntStateOf(initialStart) }
    var endMin by remember { mutableIntStateOf(initialEnd) }
    var exactTarget by remember { mutableStateOf<TimeTarget?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.time_window)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(startMin / 60, startMin % 60, endMin / 60, endMin % 60)
                }
            ) {
                Text(stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Clickable Start / End cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeSummaryChip(
                        label = stringResource(R.string.label_start_with_marker),
                        timeText = fmtTime(startMin / 60, startMin % 60),
                        onClick = { exactTarget = TimeTarget.START },
                        modifier = Modifier.weight(1f)
                    )
                    TimeSummaryChip(
                        label = stringResource(R.string.label_end_with_marker),
                        timeText = fmtTime(endMin / 60, endMin % 60),
                        onClick = { exactTarget = TimeTarget.END },
                        modifier = Modifier.weight(1f)
                    )
                }

                // 24h Circular Range Dial
                CircularRangeDial(
                    startMin = startMin,
                    endMin = endMin,
                    onRangeChange = { newStart, newEnd ->
                        startMin = newStart
                        endMin = newEnd
                    },
                    modifier = Modifier
                        .size(236.dp)
                        .padding(vertical = 2.dp)
                )

                Text(
                    text = stringResource(R.string.hint_tap_time_exact),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    )

    exactTarget?.let { target ->
        val curMin = if (target == TimeTarget.START) startMin else endMin
        val tpState = rememberTimePickerState(
            initialHour = curMin / 60,
            initialMinute = curMin % 60
        )
        AlertDialog(
            onDismissRequest = { exactTarget = null },
            title = {
                Text(
                    stringResource(
                        if (target == TimeTarget.START) R.string.title_start_time else R.string.title_end_time
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = (tpState.hour * 60 + tpState.minute).coerceIn(0, 1439)
                        if (target == TimeTarget.START) {
                            val clampedStart = picked.coerceAtMost(1438)
                            startMin = clampedStart
                            if (endMin <= clampedStart) {
                                endMin = (clampedStart + 5).coerceAtMost(1439)
                            }
                        } else {
                            val clampedEnd = picked.coerceAtLeast(1)
                            endMin = clampedEnd
                            if (startMin >= clampedEnd) {
                                startMin = (clampedEnd - 5).coerceAtLeast(0)
                            }
                        }
                        exactTarget = null
                    }
                ) {
                    Text(stringResource(R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { exactTarget = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
            text = { TimePicker(state = tpState) }
        )
    }
}

@Composable
private fun TimeSummaryChip(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CircularRangeDial(
    startMin: Int,
    endMin: Int,
    onRangeChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val currentStart by rememberUpdatedState(startMin)
    val currentEnd by rememberUpdatedState(endMin)
    val onRangeChangeState by rememberUpdatedState(onRangeChange)

    var activeDragMode by remember { mutableStateOf(DialDragMode.NONE) }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val arcColor = MaterialTheme.colorScheme.primary
    val handleFill = MaterialTheme.colorScheme.surface
    val majorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val minorTickColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val handleLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        color = arcColor
    )
    val startShort = stringResource(R.string.label_start_short)
    val endShort = stringResource(R.string.label_end_short)

    val trackStrokePx = with(density) { 20.dp.toPx() }
    val handleRadiusPx = with(density) { 12.dp.toPx() }
    val activeHandleRadiusPx = with(density) { 14.5.dp.toPx() }
    val handleHitRadiusPx = with(density) { 34.dp.toPx() }
    val ringHitBandPx = with(density) { 28.dp.toPx() }
    val labelInsetPx = with(density) { 26.dp.toPx() }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragMode = DialDragMode.NONE
                    var anchorTouchMin = 0
                    var initialStart = 0
                    var initialEnd = 0

                    fun minutesToPoint(min: Int, center: Offset, radius: Float): Offset {
                        val rad = ((min / 1440.0) * 2.0 * PI) + (PI / 2.0)
                        return Offset(
                            x = center.x + (radius * cos(rad)).toFloat(),
                            y = center.y + (radius * sin(rad)).toFloat()
                        )
                    }

                    fun pointToMinutes(pos: Offset, center: Offset): Int {
                        var deg = Math.toDegrees(atan2((pos.y - center.y).toDouble(), (pos.x - center.x).toDouble())).toFloat() - 90f
                        if (deg < 0f) deg += 360f
                        return ((deg / 360f) * 1440f).roundToInt().coerceIn(0, 1439)
                    }

                    fun snap5(m: Int): Int = ((m + 2) / 5 * 5).coerceIn(0, 1435)

                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = (minOf(size.width, size.height) / 2f) - labelInsetPx
                            val startPt = minutesToPoint(currentStart, center, radius)
                            val endPt = minutesToPoint(currentEnd, center, radius)
                            val distStart = hypot(startOffset.x - startPt.x, startOffset.y - startPt.y)
                            val distEnd = hypot(startOffset.x - endPt.x, startOffset.y - endPt.y)
                            val distCenter = hypot(startOffset.x - center.x, startOffset.y - center.y)

                            dragMode = when {
                                distStart <= handleHitRadiusPx && distStart <= distEnd -> DialDragMode.START
                                distEnd <= handleHitRadiusPx -> DialDragMode.END
                                abs(distCenter - radius) <= ringHitBandPx -> {
                                    val touchMin = pointToMinutes(startOffset, center)
                                    if (touchMin in currentStart..currentEnd) {
                                        anchorTouchMin = touchMin
                                        initialStart = currentStart
                                        initialEnd = currentEnd
                                        DialDragMode.WHOLE_ARC
                                    } else {
                                        DialDragMode.NONE
                                    }
                                }
                                else -> DialDragMode.NONE
                            }
                            activeDragMode = dragMode
                        },
                        onDragEnd = {
                            dragMode = DialDragMode.NONE
                            activeDragMode = DialDragMode.NONE
                        },
                        onDragCancel = {
                            dragMode = DialDragMode.NONE
                            activeDragMode = DialDragMode.NONE
                        },
                        onDrag = { change, _ ->
                            if (dragMode == DialDragMode.NONE) return@detectDragGestures
                            change.consume()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val touchMin = pointToMinutes(change.position, center)

                            when (dragMode) {
                                DialDragMode.START -> {
                                    var snapped = snap5(touchMin)
                                    if (currentStart < 180 && snapped > 1260) snapped = 0
                                    val newStart = snapped.coerceIn(0, (currentEnd - 5).coerceAtLeast(0))
                                    if (newStart != currentStart) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRangeChangeState(newStart, currentEnd)
                                    }
                                }
                                DialDragMode.END -> {
                                    var snapped = snap5(touchMin)
                                    if (currentEnd > 1260 && snapped < 180) snapped = 1435
                                    val newEnd = snapped.coerceIn((currentStart + 5).coerceAtMost(1435), 1435)
                                    if (newEnd != currentEnd) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRangeChangeState(currentStart, newEnd)
                                    }
                                }
                                DialDragMode.WHOLE_ARC -> {
                                    var delta = touchMin - anchorTouchMin
                                    if (delta > 720) delta -= 1440
                                    if (delta < -720) delta += 1440
                                    val snappedDelta = ((delta + if (delta >= 0) 2 else -2) / 5) * 5
                                    val duration = initialEnd - initialStart
                                    val newStart = (initialStart + snappedDelta).coerceIn(0, (1435 - duration).coerceAtLeast(0))
                                    val newEnd = (newStart + duration).coerceAtMost(1439)
                                    if (newStart != currentStart || newEnd != currentEnd) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRangeChangeState(newStart, newEnd)
                                    }
                                }
                                DialDragMode.NONE -> Unit
                            }
                        }
                    )
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (minOf(size.width, size.height) / 2f) - labelInsetPx

            // Background 24h track
            drawCircle(
                color = trackColor,
                radius = radius,
                center = center,
                style = Stroke(width = trackStrokePx)
            )

            // 24 hour tick marks inside track (00 bottom, 06 left, 12 top, 18 right)
            for (h in 0 until 24) {
                val rad = Math.toRadians(h * 15.0 + 90.0)
                val isMajor = h % 6 == 0
                val outerR = radius - trackStrokePx / 2f - 4.dp.toPx()
                val innerR = outerR - (if (isMajor) 7.dp.toPx() else 4.dp.toPx())
                drawLine(
                    color = if (isMajor) majorTickColor else minorTickColor,
                    start = Offset(
                        center.x + (outerR * cos(rad)).toFloat(),
                        center.y + (outerR * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (innerR * cos(rad)).toFloat(),
                        center.y + (innerR * sin(rad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Cardinal labels (00 bottom, 06 left, 12 top, 18 right) outside ring
            val cardinals = listOf(0 to "00", 6 to "06", 12 to "12", 18 to "18")
            val labelRingR = radius + trackStrokePx / 2f + 11.dp.toPx()
            for ((hourMark, text) in cardinals) {
                val rad = Math.toRadians(hourMark * 15.0 + 90.0)
                val measured = textMeasurer.measure(text, style = labelStyle)
                val lx = center.x + (labelRingR * cos(rad)).toFloat() - measured.size.width / 2f
                val ly = center.y + (labelRingR * sin(rad)).toFloat() - measured.size.height / 2f
                drawText(measured, topLeft = Offset(lx, ly))
            }

            // Active shaded arc
            val startAngle = (startMin / 1440f) * 360f + 90f
            val sweepAngle = (((endMin - startMin).coerceAtLeast(1)) / 1440f) * 360f
            drawArc(
                color = arcColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = trackStrokePx, cap = StrokeCap.Round)
            )

            // Start handle
            val startRad = Math.toRadians(startAngle.toDouble())
            val startPos = Offset(
                center.x + (radius * cos(startRad)).toFloat(),
                center.y + (radius * sin(startRad)).toFloat()
            )
            val sR = if (activeDragMode == DialDragMode.START) activeHandleRadiusPx else handleRadiusPx
            drawCircle(color = handleFill, radius = sR, center = startPos)
            drawCircle(color = arcColor, radius = sR, center = startPos, style = Stroke(width = 2.5.dp.toPx()))
            val sMeasured = textMeasurer.measure(startShort, style = handleLabelStyle)
            drawText(
                sMeasured,
                topLeft = Offset(
                    startPos.x - sMeasured.size.width / 2f,
                    startPos.y - sMeasured.size.height / 2f
                )
            )

            // End handle
            val endRad = Math.toRadians((startAngle + sweepAngle).toDouble())
            val endPos = Offset(
                center.x + (radius * cos(endRad)).toFloat(),
                center.y + (radius * sin(endRad)).toFloat()
            )
            val eR = if (activeDragMode == DialDragMode.END) activeHandleRadiusPx else handleRadiusPx
            drawCircle(color = handleFill, radius = eR, center = endPos)
            drawCircle(color = arcColor, radius = eR, center = endPos, style = Stroke(width = 2.5.dp.toPx()))
            val eMeasured = textMeasurer.measure(endShort, style = handleLabelStyle)
            drawText(
                eMeasured,
                topLeft = Offset(
                    endPos.x - eMeasured.size.width / 2f,
                    endPos.y - eMeasured.size.height / 2f
                )
            )
        }

        // Center active window duration readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = fmtWindowMinutes(endMin - startMin),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.label_active_window),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── 3. Adjustment (%) — Presets, Stepper, Slider & Live Preview ──────────────

@Composable
fun AdjustmentPickerDialog(
    currentPercent: Int,
    currentTimeAloneSeconds: Long,
    isTimeAloneLocked: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var value by remember { mutableIntStateOf(currentPercent.coerceIn(1, 100)) }
    var isTyping by remember { mutableStateOf(false) }
    var draftText by remember { mutableStateOf(value.toString()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isTyping) {
        if (isTyping) {
            focusRequester.requestFocus()
        }
    }

    fun commitTyped() {
        if (!isTyping) return
        val parsed = draftText.toIntOrNull()
        if (parsed != null) {
            value = parsed.coerceIn(1, 100)
        }
        isTyping = false
    }

    val previewPercent = if (isTyping) {
        draftText.toIntOrNull()?.coerceIn(1, 100) ?: value
    } else {
        value
    }
    val successSeconds = AlarmPreferences.calculateAdjustedTimeAlone(currentTimeAloneSeconds, previewPercent, true)
    val failedSeconds = AlarmPreferences.calculateAdjustedTimeAlone(currentTimeAloneSeconds, previewPercent, false)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_adjustment_percent)) },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalVal = if (isTyping) {
                        draftText.toIntOrNull()?.coerceIn(1, 100) ?: value
                    } else {
                        value
                    }
                    onConfirm(finalVal)
                }
            ) {
                Text(stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Stepper + tappable value box
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            commitTyped()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            value = (value - 1).coerceAtLeast(1)
                        },
                        enabled = value > 1
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.cd_decrease)
                        )
                    }

                    Surface(
                        onClick = {
                            if (!isTyping) {
                                draftText = value.toString()
                                isTyping = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (isTyping) 2.dp else 1.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .width(108.dp)
                            .height(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isTyping) {
                                BasicTextField(
                                    value = draftText,
                                    onValueChange = { input ->
                                        if (input.isEmpty() || (input.length <= 3 && input.all { it.isDigit() })) {
                                            draftText = input
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { commitTyped() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                )
                            } else {
                                Text(
                                    text = "$value%",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    FilledTonalIconButton(
                        onClick = {
                            commitTyped()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            value = (value + 1).coerceAtMost(100)
                        },
                        enabled = value < 100
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.cd_increase)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.hint_tap_value_exact),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Quick presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(5, 10, 15, 20, 25)
                    for (preset in presets) {
                        CompactPillButton(
                            text = "$preset%",
                            selected = previewPercent == preset,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isTyping = false
                                value = preset
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Slider
                Slider(
                    value = previewPercent.toFloat(),
                    onValueChange = {
                        isTyping = false
                        value = it.roundToInt().coerceIn(1, 100)
                    },
                    valueRange = 1f..100f,
                    modifier = Modifier.fillMaxWidth()
                )

                // Live preview card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.preview_from_current,
                                fmtReadableDuration(currentTimeAloneSeconds)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (isTimeAloneLocked) {
                                stringResource(
                                    R.string.preview_success_locked_failed,
                                    fmtReadableDuration(successSeconds),
                                    fmtReadableDuration(failedSeconds)
                                )
                            } else {
                                stringResource(
                                    R.string.preview_success_failed,
                                    fmtReadableDuration(successSeconds),
                                    fmtReadableDuration(failedSeconds)
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    )
}

// ── 4. Min & Max Interval — Unified Range Picker ──────────────────────────────

private enum class IntervalTarget { MIN, MAX }

@Composable
fun IntervalRangePickerDialog(
    minIntervalMin: Int,
    maxIntervalMin: Int,
    windowMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (minIntervalMin: Int, maxIntervalMin: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var minVal by remember { mutableIntStateOf(minIntervalMin.coerceAtLeast(1)) }
    var maxVal by remember { mutableIntStateOf(maxIntervalMin.coerceAtLeast(minVal)) }
    var sliderUpperBound by remember { mutableIntStateOf(maxOf(180, maxVal)) }
    var editingTarget by remember { mutableStateOf<IntervalTarget?>(null) }
    var draftText by remember { mutableStateOf("") }

    fun applyValues(newMin: Int, newMax: Int) {
        val clampedMin = newMin.coerceIn(1, 9999)
        val clampedMax = newMax.coerceIn(clampedMin, 9999)
        minVal = clampedMin
        maxVal = clampedMax
        if (clampedMax > sliderUpperBound) {
            sliderUpperBound = clampedMax
        }
    }

    fun commitTyped() {
        val target = editingTarget ?: return
        val parsed = draftText.toIntOrNull()?.coerceIn(1, 9999)
        if (parsed != null) {
            when (target) {
                IntervalTarget.MIN -> applyValues(parsed, maxOf(parsed, maxVal))
                IntervalTarget.MAX -> applyValues(minOf(minVal, parsed), parsed)
            }
        }
        editingTarget = null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.interval_range)) },
        confirmButton = {
            TextButton(
                onClick = {
                    commitTyped()
                    onConfirm(minVal, maxVal)
                }
            ) {
                Text(stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Side-by-side Min / Max stepper cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IntervalStepperBox(
                        label = stringResource(R.string.label_min_interval),
                        value = minVal,
                        isEditing = editingTarget == IntervalTarget.MIN,
                        draftText = draftText,
                        onStartEdit = {
                            commitTyped()
                            draftText = minVal.toString()
                            editingTarget = IntervalTarget.MIN
                        },
                        onDraftChange = { input ->
                            if (input.isEmpty() || (input.length <= 4 && input.all { it.isDigit() })) {
                                draftText = input
                            }
                        },
                        onCommitEdit = { commitTyped() },
                        onDecrement = {
                            commitTyped()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            applyValues((minVal - 1).coerceAtLeast(1), maxVal)
                        },
                        onIncrement = {
                            commitTyped()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextMin = (minVal + 1).coerceAtMost(9999)
                            applyValues(nextMin, maxOf(maxVal, nextMin))
                        },
                        canDecrement = minVal > 1,
                        modifier = Modifier.weight(1f)
                    )

                    IntervalStepperBox(
                        label = stringResource(R.string.label_max_interval),
                        value = maxVal,
                        isEditing = editingTarget == IntervalTarget.MAX,
                        draftText = draftText,
                        onStartEdit = {
                            commitTyped()
                            draftText = maxVal.toString()
                            editingTarget = IntervalTarget.MAX
                        },
                        onDraftChange = { input ->
                            if (input.isEmpty() || (input.length <= 4 && input.all { it.isDigit() })) {
                                draftText = input
                            }
                        },
                        onCommitEdit = { commitTyped() },
                        onDecrement = {
                            commitTyped()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextMax = (maxVal - 1).coerceAtLeast(1)
                            applyValues(minOf(minVal, nextMax), nextMax)
                        },
                        onIncrement = {
                            commitTyped()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            applyValues(minVal, (maxVal + 1).coerceAtMost(9999))
                        },
                        canDecrement = maxVal > 1,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = stringResource(R.string.hint_tap_interval_exact),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Dual-thumb RangeSlider
                Column(modifier = Modifier.fillMaxWidth()) {
                    RangeSlider(
                        value = minVal.toFloat()..maxVal.toFloat(),
                        onValueChange = { range ->
                            editingTarget = null
                            val newMin = range.start.roundToInt().coerceAtLeast(1)
                            val newMax = range.endInclusive.roundToInt().coerceAtLeast(newMin)
                            minVal = newMin
                            maxVal = newMax
                        },
                        valueRange = 1f..sliderUpperBound.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${sliderUpperBound / 2}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${sliderUpperBound}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Quick range presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(
                        Triple("15–30m", 15, 30),
                        Triple("40–80m", 40, 80),
                        Triple("60–120m", 60, 120)
                    )
                    for ((lbl, pMin, pMax) in presets) {
                        CompactPillButton(
                            text = lbl,
                            selected = minVal == pMin && maxVal == pMax,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                editingTarget = null
                                applyValues(pMin, pMax)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Estimated alarms/day readout
                if (windowMinutes > 0) {
                    val windowText = fmtWindowMinutes(windowMinutes)
                    val exceedsWindow = minVal > windowMinutes
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (exceedsWindow) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val summaryText = if (exceedsWindow) {
                            stringResource(R.string.interval_exceeds_window, windowText)
                        } else {
                            val low = (windowMinutes / maxVal).coerceAtLeast(1)
                            val high = (windowMinutes / minVal).coerceAtLeast(low)
                            if (low == high) {
                                stringResource(R.string.interval_alarms_per_day_single, windowText, low)
                            } else {
                                stringResource(R.string.interval_alarms_per_day_range, windowText, low, high)
                            }
                        }
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (exceedsWindow) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun IntervalStepperBox(
    label: String,
    value: Int,
    isEditing: Boolean,
    draftText: String,
    onStartEdit: () -> Unit,
    onDraftChange: (String) -> Unit,
    onCommitEdit: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isEditing) {
        if (isEditing) {
            focusRequester.requestFocus()
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (isEditing) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.cd_decrease),
                            tint = if (canDecrement) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onStartEdit)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isEditing) {
                        BasicTextField(
                            value = draftText,
                            onValueChange = onDraftChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onCommitEdit() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    } else {
                        Text(
                            text = "${value}m",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    onClick = onIncrement,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.cd_increase),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

// ── 5. Almost Done & Alert Durations — Presets, Nudges, Turn Off & Keypad ────

@Composable
fun DurationPresetDialog(
    title: String,
    seconds: Long,
    allowOff: Boolean,
    presets: List<Pair<String, Long>>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val minAllowed = if (allowOff) 0L else 1L
    var currentSeconds by remember { mutableLongStateOf(seconds.coerceIn(minAllowed, 3600L)) }
    var showKeypad by remember { mutableStateOf(false) }
    var digits by remember { mutableStateOf(secondsToMmSsDigits(currentSeconds)) }
    var isFreshInput by remember { mutableStateOf(true) }

    fun setSecondsDirect(newVal: Long, freshInput: Boolean = true) {
        val clamped = newVal.coerceIn(minAllowed, 3600L)
        currentSeconds = clamped
        digits = secondsToMmSsDigits(clamped)
        isFreshInput = freshInput
    }

    fun appendDigits(input: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val base = if (isFreshInput) "0000" else digits
        isFreshInput = false
        var next = base
        for (ch in input) {
            if (next[0] == '0') {
                next = next.substring(1) + ch
            }
        }
        digits = next
        val mm = next.substring(0, 2).toLong()
        val ss = next.substring(2, 4).toLong()
        currentSeconds = (mm * 60L + ss).coerceAtMost(3600L)
    }

    fun deleteDigit() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isFreshInput = false
        val next = "0" + digits.substring(0, 3)
        digits = next
        val mm = next.substring(0, 2).toLong()
        val ss = next.substring(2, 4).toLong()
        currentSeconds = (mm * 60L + ss).coerceAtMost(3600L)
    }

    fun clearAll() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isFreshInput = false
        digits = "0000"
        currentSeconds = 0L
    }

    val displayText = if (allowOff && currentSeconds == 0L && (!showKeypad || isFreshInput)) {
        stringResource(R.string.label_off)
    } else if (showKeypad && !isFreshInput) {
        "${digits.substring(0, 2)}:${digits.substring(2, 4)}"
    } else {
        "%02d:%02d".format(currentSeconds / 60L, currentSeconds % 60L)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = {
            TextButton(
                enabled = allowOff || currentSeconds > 0L,
                onClick = { onConfirm(currentSeconds.coerceIn(minAllowed, 3600L)) }
            ) {
                Text(stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top time display pill + optional Turn Off button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            showKeypad = !showKeypad
                            if (showKeypad) {
                                digits = secondsToMmSsDigits(currentSeconds)
                                isFreshInput = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (showKeypad) 2.dp else 1.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = displayText,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (allowOff) {
                        val isAlreadyOff = currentSeconds == 0L
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showKeypad = false
                                setSecondsDirect(0L)
                            },
                            enabled = !isAlreadyOff,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isAlreadyOff) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            modifier = Modifier.height(52.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_turn_off),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isAlreadyOff) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(
                        if (showKeypad) R.string.hint_tap_time_hide_keypad else R.string.hint_tap_time_keypad
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Optional embedded compact keypad
                if (showKeypad) {
                    NumericKeypadGrid(
                        onDigit = { appendDigits(it) },
                        onDelete = { deleteDigit() },
                        onClearAll = { clearAll() },
                        keySize = 44.dp
                    )
                }

                // Quick presets
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_quick_presets),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for ((lbl, presetSec) in presets) {
                            CompactPillButton(
                                text = lbl,
                                selected = currentSeconds == presetSec,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    setSecondsDirect(presetSec)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Nudge row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val nudges = listOf("-5s" to -5L, "-1s" to -1L, "+1s" to 1L, "+5s" to 5L)
                    for ((lbl, delta) in nudges) {
                        CompactPillButton(
                            text = lbl,
                            selected = false,
                            tonal = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                setSecondsDirect(currentSeconds + delta, freshInput = false)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    )
}

// ── Shared Compact Pill Button & Formatters ──────────────────────────────────

@Composable
private fun CompactPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = false
) {
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primary
        tonal -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        tonal -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (!selected && !tonal) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        null
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = border,
        modifier = modifier.height(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

private fun secondsToHhMmSsDigits(seconds: Long): String {
    val clamped = seconds.coerceIn(0L, 14400L)
    val h = clamped / 3600L
    val m = (clamped % 3600L) / 60L
    val s = clamped % 60L
    return "%02d%02d%02d".format(h, m, s)
}

private fun secondsToMmSsDigits(seconds: Long): String {
    val clamped = seconds.coerceIn(0L, 3600L)
    val m = clamped / 60L
    val s = clamped % 60L
    return "%02d%02d".format(m, s)
}

private fun fmtTime(h: Int, m: Int): String = "%02d:%02d".format(h, m)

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

private fun fmtReadableDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return when {
        h > 0L -> "%dh %02dm %02ds".format(h, m, s)
        m > 0L -> "%dm %02ds".format(m, s)
        else -> "${s}s"
    }
}
