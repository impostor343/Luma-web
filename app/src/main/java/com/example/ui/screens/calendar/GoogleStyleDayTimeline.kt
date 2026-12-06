package com.example.ui.screens.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.time.LumaTimeEngine
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CalendarItemType
import com.example.data.db.FreestyleLogEntity
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.theme.parseHexColor
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class PositionedDayEvent(
    val item: CalendarItemEntity,
    val startMin: Int,
    val endMin: Int,
    val columnIndex: Int,
    val totalColumns: Int
)

/**
 * Spacious Google Calendar-style Day View with:
 * - Compact 7-day horizontal week strip
 * - All-day event shelf
 * - Generous 88dp/hour continuous timeline with half-hour dashed hairlines
 * - Live red current-time indicator line on Today
 * - Tap-to-create on any empty time slot
 * - Side-by-side column layout for overlapping events
 * - Interactive Google Calendar circular top/bottom resize handles + vertical drag-to-reschedule
 */
@Composable
fun GoogleStyleDayTimeline(
    selectedDateIso: String,
    todayIso: String,
    nowMinuteOfDay: Int,
    weekStartIsoDay: Int,
    use24Hour: Boolean,
    manualTimeZoneId: String,
    locale: Locale,
    dayItems: List<CalendarItemEntity>,
    dayFreestyle: List<FreestyleLogEntity>,
    onSelectDate: (String) -> Unit,
    onCreateAtMinute: (startMinute: Int, endMinute: Int) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit,
    onUpdateItemTime: (CalendarItemEntity, newStartMin: Int, newEndMin: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val hourHeight: Dp = 88.dp
    val timeGutterWidth: Dp = 64.dp
    val totalHours = 24
    val density = LocalDensity.current
    val hourHeightPx = with(density) { hourHeight.toPx() }
    val pxPerMinute = hourHeightPx / 60f

    val scrollState = rememberScrollState()
    var selectedEventId by remember(selectedDateIso) { mutableStateOf<Long?>(null) }

    // Scroll automatically near current time (or 8:00 AM on other dates)
    LaunchedEffect(selectedDateIso) {
        val targetHour = if (selectedDateIso == todayIso) {
            ((nowMinuteOfDay / 60) - 1).coerceIn(0, 20)
        } else {
            7
        }
        scrollState.scrollTo((targetHour * hourHeightPx).roundToInt())
    }

    val allDayItems = remember(dayItems) {
        dayItems.filter { it.itemType == CalendarItemType.EVENT || it.startMinute == null }
    }
    val timedItems = remember(dayItems) {
        dayItems.filter { it.itemType != CalendarItemType.EVENT && it.startMinute != null }
    }
    val positionedEvents = remember(timedItems) {
        computeOverlappingColumns(timedItems)
    }

    // Build 7-day week strip containing selectedDateIso
    val weekDates = remember(selectedDateIso, weekStartIsoDay, manualTimeZoneId) {
        val dow = LumaTimeEngine.isoDayOfWeek(selectedDateIso, manualTimeZoneId)
        val deltaToStart = ((dow - weekStartIsoDay) + 7) % 7
        val startIso = LumaTimeEngine.addDays(selectedDateIso, -deltaToStart, manualTimeZoneId)
        (0 until 7).map { LumaTimeEngine.addDays(startIso, it, manualTimeZoneId) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("google_day_timeline")
    ) {
        // 1. Google Calendar compact 7-day week strip header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        onSelectDate(LumaTimeEngine.addDays(selectedDateIso, -7, manualTimeZoneId))
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous week")
                    }
                    Text(
                        text = LumaTimeEngine.formatDisplayDate(selectedDateIso, manualTimeZoneId, locale),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = {
                        onSelectDate(LumaTimeEngine.addDays(selectedDateIso, 7, manualTimeZoneId))
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next week")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    weekDates.forEach { iso ->
                        val isSelected = iso == selectedDateIso
                        val isToday = iso == todayIso
                        val dow = LumaTimeEngine.isoDayOfWeek(iso, manualTimeZoneId)
                        val dayNum = iso.takeLast(2).trimStart('0')
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectDate(iso) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = LumaTimeEngine.dayOfWeekLabel(dow, locale).take(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected || isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. All-day events shelf
        if (allDayItems.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All day",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(52.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allDayItems.forEach { ev ->
                            val accent = parseHexColor(ev.colorOverrideHex ?: ev.categoryColorSnapshot, LumaEmerald)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!ev.isDiaryMarker) onEditItem(ev) }
                            ) {
                                Text(
                                    text = if (ev.isDiaryMarker) "Journal Entry (Private)" else ev.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active selection hint bar (matches Google Calendar adjust UX)
        val activeSelected = positionedEvents.firstOrNull { it.item.id == selectedEventId }
        if (activeSelected != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Drag handles to resize or drag card to move",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onEditItem(activeSelected.item) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit details", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { selectedEventId = null },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = "Done adjusting", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        // 3. Spacious 24-hour continuous timeline canvas
        val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
        val halfHourColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        val totalHeightDp = hourHeight * totalHours

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeightDp)
                    .padding(bottom = 24.dp)
            ) {
                // Left time gutter
                Box(
                    modifier = Modifier
                        .width(timeGutterWidth)
                        .fillMaxHeight()
                ) {
                    for (hour in 0 until totalHours) {
                        val yDp = hourHeight * hour
                        Text(
                            text = if (use24Hour) {
                                String.format(locale, "%02d:00", hour)
                            } else {
                                when {
                                    hour == 0 -> "12 AM"
                                    hour < 12 -> "$hour AM"
                                    hour == 12 -> "12 PM"
                                    else -> "${hour - 12} PM"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(y = (yDp - 7.dp).coerceAtLeast(2.dp))
                                .padding(end = 10.dp)
                        )
                    }
                }

                // Right interactive timeline surface
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(end = 12.dp)
                        .pointerInput(selectedDateIso, selectedEventId) {
                            detectTapGestures { tapOffset ->
                                if (selectedEventId != null) {
                                    selectedEventId = null
                                } else {
                                    val tappedMin = ((tapOffset.y / pxPerMinute).roundToInt() / 30) * 30
                                    val clampedStart = tappedMin.coerceIn(0, 23 * 60)
                                    val clampedEnd = (clampedStart + 60).coerceAtMost(24 * 60)
                                    onCreateAtMinute(clampedStart, clampedEnd)
                                }
                            }
                        }
                ) {
                    val gridWidthDp = maxWidth

                    // Background hourly + half-hourly hairlines + left gutter rail
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle left vertical axis line
                        drawLine(
                            color = outlineColor,
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        for (hour in 0..totalHours) {
                            val y = hour * hourHeightPx
                            drawLine(
                                color = outlineColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            if (hour < totalHours) {
                                val halfY = y + hourHeightPx / 2f
                                drawLine(
                                    color = halfHourColor,
                                    start = Offset(0f, halfY),
                                    end = Offset(size.width, halfY),
                                    strokeWidth = 0.8.dp.toPx(),
                                    pathEffect = dash
                                )
                            }
                        }
                    }

                    // Freestyle blocks (subtle pill overlays)
                    dayFreestyle.forEach { log ->
                        val startMin = LumaTimeEngine.currentMinuteOfDay(log.startMillis, manualTimeZoneId)
                        val durMin = log.durationMinutes.coerceAtLeast(20)
                        val topDp = hourHeight * (startMin / 60f)
                        val heightDp = (hourHeight * (durMin / 60f)).coerceAtLeast(30.dp)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .offset(x = 6.dp, y = topDp)
                                .width((gridWidthDp - 12.dp).coerceAtLeast(60.dp))
                                .height(heightDp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Text(
                                    text = "Freestyle • ${log.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (heightDp >= 44.dp) {
                                    Text(
                                        text = LumaTimeEngine.formatDurationMinutes(log.durationMinutes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Timed calendar events with Google Calendar selection & resize handles
                    positionedEvents.forEach { pos ->
                        val isSelected = selectedEventId == pos.item.id
                        GoogleStyleEventBlock(
                            positioned = pos,
                            gridWidthDp = gridWidthDp,
                            hourHeight = hourHeight,
                            pxPerMinute = pxPerMinute,
                            use24Hour = use24Hour,
                            locale = locale,
                            isSelected = isSelected,
                            onSelect = {
                                if (!pos.item.isDiaryMarker) {
                                    selectedEventId = if (isSelected) null else pos.item.id
                                }
                            },
                            onDoubleTapEdit = {
                                if (!pos.item.isDiaryMarker) onEditItem(pos.item)
                            },
                            onCommitTimeChange = { newStart, newEnd ->
                                onUpdateItemTime(pos.item, newStart, newEnd)
                            }
                        )
                    }

                    // Live Google Calendar red current-time line (Today only)
                    if (selectedDateIso == todayIso) {
                        val nowYDp = hourHeight * (nowMinuteOfDay / 60f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = nowYDp - 5.dp)
                                .zIndex(10f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = (-5).dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(LumaDanger)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(2.dp)
                                        .background(LumaDanger)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleStyleEventBlock(
    positioned: PositionedDayEvent,
    gridWidthDp: Dp,
    hourHeight: Dp,
    pxPerMinute: Float,
    use24Hour: Boolean,
    locale: Locale,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDoubleTapEdit: () -> Unit,
    onCommitTimeChange: (Int, Int) -> Unit
) {
    val item = positioned.item
    val accent = parseHexColor(item.colorOverrideHex ?: item.categoryColorSnapshot, LumaEmerald)

    // Local live preview state during drag/resize so gestures are silky smooth at 60-120fps
    var liveStartMin by remember(item.id, positioned.startMin) { mutableIntStateOf(positioned.startMin) }
    var liveEndMin by remember(item.id, positioned.endMin) { mutableIntStateOf(positioned.endMin) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    val colWidth = (gridWidthDp - 8.dp) / positioned.totalColumns.coerceAtLeast(1)
    val leftOffset = 4.dp + colWidth * positioned.columnIndex
    val blockWidth = (colWidth - 4.dp).coerceAtLeast(64.dp)

    val topDp = hourHeight * (liveStartMin / 60f)
    val durationMin = (liveEndMin - liveStartMin).coerceAtLeast(15)
    val blockHeight = (hourHeight * (durationMin / 60f)).coerceAtLeast(36.dp)

    Box(
        modifier = Modifier
            .offset(x = leftOffset, y = topDp)
            .width(blockWidth)
            .height(blockHeight)
            .zIndex(if (isSelected) 8f else 2f)
    ) {
        // Main event card (draggable vertically when selected!)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) accent.copy(alpha = 0.28f) else accent.copy(alpha = 0.16f),
            border = BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) accent else accent.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxSize()
                .then(if (isSelected) Modifier.shadow(6.dp, RoundedCornerShape(12.dp)) else Modifier)
                .pointerInput(item.id, isSelected, positioned.startMin, positioned.endMin) {
                    detectTapGestures(
                        onTap = { onSelect() },
                        onDoubleTap = { onDoubleTapEdit() }
                    )
                }
                .then(
                    if (isSelected && !item.isDiaryMarker) {
                        Modifier.pointerInput(item.id, positioned.startMin, positioned.endMin) {
                            detectDragGestures(
                                onDragStart = { dragAccumY = 0f },
                                onDragCancel = {
                                    liveStartMin = positioned.startMin
                                    liveEndMin = positioned.endMin
                                },
                                onDragEnd = {
                                    if (liveStartMin != positioned.startMin || liveEndMin != positioned.endMin) {
                                        onCommitTimeChange(liveStartMin, liveEndMin)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccumY += dragAmount.y
                                    val deltaMins = ((dragAccumY / pxPerMinute) / 15f).roundToInt() * 15
                                    val dur = (positioned.endMin - positioned.startMin).coerceAtLeast(15)
                                    val clampedStart = (positioned.startMin + deltaMins).coerceIn(0, 1440 - dur)
                                    liveStartMin = clampedStart
                                    liveEndMin = clampedStart + dur
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Google Calendar crisp left accent bar
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(accent)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (item.isDiaryMarker) "Journal Entry (Private)" else item.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (blockHeight >= 60.dp) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (blockHeight >= 46.dp) {
                        Text(
                            text = "${LumaTimeEngine.formatTime(liveStartMin, use24Hour, locale)} – ${LumaTimeEngine.formatTime(liveEndMin, use24Hour, locale)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (blockHeight >= 76.dp && item.location.isNotBlank()) {
                        Text(
                            text = item.location,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Google Calendar Top-Left Circular Resize Handle (adjusts start time in 15m steps)
        if (isSelected && !item.isDiaryMarker) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(16, -24) }
                    .size(48.dp) // 48dp accessible touch target
                    .testTag("day_event_top_handle_${item.id}")
                    .pointerInput(item.id, positioned.startMin, positioned.endMin) {
                        detectDragGestures(
                            onDragStart = { dragAccumY = 0f },
                            onDragCancel = { liveStartMin = positioned.startMin },
                            onDragEnd = {
                                if (liveStartMin != positioned.startMin) {
                                    onCommitTimeChange(liveStartMin, liveEndMin)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumY += dragAmount.y
                                val deltaMins = ((dragAccumY / pxPerMinute) / 15f).roundToInt() * 15
                                liveStartMin = (positioned.startMin + deltaMins).coerceIn(0, liveEndMin - 15)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.5.dp, accent, CircleShape)
                )
            }

            // Google Calendar Bottom-Right Circular Resize Handle (adjusts end time in 15m steps)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset { IntOffset(-16, 24) }
                    .size(48.dp) // 48dp accessible touch target
                    .testTag("day_event_bottom_handle_${item.id}")
                    .pointerInput(item.id, positioned.startMin, positioned.endMin) {
                        detectDragGestures(
                            onDragStart = { dragAccumY = 0f },
                            onDragCancel = { liveEndMin = positioned.endMin },
                            onDragEnd = {
                                if (liveEndMin != positioned.endMin) {
                                    onCommitTimeChange(liveStartMin, liveEndMin)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumY += dragAmount.y
                                val deltaMins = ((dragAccumY / pxPerMinute) / 15f).roundToInt() * 15
                                liveEndMin = (positioned.endMin + deltaMins).coerceIn(liveStartMin + 15, 1440)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.5.dp, accent, CircleShape)
                )
            }
        }
    }
}

/**
 * Deterministic Google Calendar overlap layout algorithm:
 * Clusters overlapping timed events and assigns side-by-side column indices cleanly.
 */
private fun computeOverlappingColumns(items: List<CalendarItemEntity>): List<PositionedDayEvent> {
    if (items.isEmpty()) return emptyList()
    val sorted = items.mapNotNull { item ->
        val start = item.startMinute ?: return@mapNotNull null
        val end = max(start + 15, item.endMinute ?: (start + 60)).coerceAtMost(1440)
        Triple(item, start, end)
    }.sortedWith(compareBy<Triple<CalendarItemEntity, Int, Int>> { it.second }.thenByDescending { it.third - it.second })

    val result = mutableListOf<PositionedDayEvent>()
    val cluster = mutableListOf<Triple<CalendarItemEntity, Int, Int>>()
    var clusterEnd = -1

    fun flushCluster() {
        if (cluster.isEmpty()) return
        val columnEnds = mutableListOf<Int>()
        val assigned = mutableListOf<Pair<Triple<CalendarItemEntity, Int, Int>, Int>>()
        for (entry in cluster) {
            var col = columnEnds.indexOfFirst { it <= entry.second }
            if (col == -1) {
                col = columnEnds.size
                columnEnds.add(entry.third)
            } else {
                columnEnds[col] = entry.third
            }
            assigned.add(entry to col)
        }
        val totalCols = max(1, columnEnds.size)
        assigned.forEach { (entry, col) ->
            result.add(PositionedDayEvent(entry.first, entry.second, entry.third, col, totalCols))
        }
        cluster.clear()
        clusterEnd = -1
    }

    for (entry in sorted) {
        if (cluster.isEmpty() || entry.second < clusterEnd) {
            cluster.add(entry)
            clusterEnd = max(clusterEnd, entry.third)
        } else {
            flushCluster()
            cluster.add(entry)
            clusterEnd = entry.third
        }
    }
    flushCluster()
    return result
}
