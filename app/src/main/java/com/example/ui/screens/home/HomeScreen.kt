package com.example.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.locale.LumaLocaleManager
import com.example.core.time.LumaTimeEngine
import com.example.data.db.AttendanceStatus
import com.example.data.db.CalendarItemEntity
import com.example.data.db.CalendarItemType
import com.example.data.prefs.FreestyleStatus
import com.example.domain.engine.BlockBreakdown
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.MascotExpression
import com.example.platform.ads.AdPlacement
import com.example.platform.ads.LumaResponsibleAdSlot
import com.example.ui.components.LumaCard
import com.example.ui.components.LumaCategoryDot
import com.example.ui.components.LumaCircularProgressRing
import com.example.ui.components.LumaEmptyState
import com.example.ui.components.LumaIconPillButton
import com.example.ui.components.LumaMascotView
import com.example.ui.components.LumaPillBadge
import com.example.ui.components.LumaPrimaryButton
import com.example.ui.components.LumaSecondaryButton
import com.example.ui.components.LumaSectionHeader
import com.example.ui.components.LumaTonalButton
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.LumaEmerald
import com.example.ui.theme.LumaRoyalBlue
import com.example.ui.theme.LumaTeal
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.FlashInterruptionPayload
import com.example.ui.viewmodel.LumaViewModel

@Composable
fun HomeScreen(
    viewModel: LumaViewModel,
    onOpenSettings: () -> Unit,
    onOpenRulebook: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenFreestyle: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenCollege: () -> Unit,
    onOpenPointsLedger: () -> Unit,
    onQuickAddCalendar: () -> Unit
) {
    val core by viewModel.coreUiState.collectAsStateWithLifecycle()
    val items by viewModel.calendarItems.collectAsStateWithLifecycle()
    val semesters by viewModel.semesters.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val lectures by viewModel.lectures.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()

    val settings = core.settings
    val locale = LumaLocaleManager.resolveLocale(settings.languageCode)
    val todayIso = core.todayIso
    val todayDisplay = LumaTimeEngine.formatDisplayDate(todayIso, settings.manualTimeZoneId, locale)

    var selectedBlock by remember { mutableStateOf<BlockBreakdown?>(null) }
    var showCustomizeDashboard by remember { mutableStateOf(false) }
    var companionQuip by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(companionQuip) {
        if (companionQuip != null) {
            delay(3600)
            companionQuip = null
        }
    }

    val hiddenCards = remember(settings.hiddenDashboardCardsCsv) {
        settings.hiddenDashboardCardsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    val orderedCards = remember(settings.dashboardOrderCsv) {
        settings.dashboardOrderCsv.split(",").filter { it.isNotBlank() }
    }

    val todayAgenda = remember(items, todayIso) {
        items.filter { it.dateIso == todayIso }
    }
    val activeSemester = semesters.firstOrNull { it.isActive && !it.isArchived }
    val todayDow = LumaTimeEngine.isoDayOfWeek(todayIso, settings.manualTimeZoneId)
    val todayLectures = remember(activeSemester, lectures, todayDow) {
        if (activeSemester == null) emptyList()
        else lectures.filter { it.semesterId == activeSemester.id && it.dayOfWeek == todayDow }
            .sortedBy { it.startMinute }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (settings.compactDashboard) 10.dp else 14.dp)
    ) {
        // Sleek Minimalist Editorial Header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = todayDisplay,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    LumaIconPillButton(
                        icon = Icons.Outlined.MenuBook,
                        contentDescription = stringResource(R.string.rulebook_title),
                        onClick = onOpenRulebook,
                        tag = "home_rulebook_btn"
                    )
                    LumaIconPillButton(
                        icon = Icons.Outlined.Tune,
                        contentDescription = "Customize dashboard layout",
                        onClick = { showCustomizeDashboard = true },
                        tag = "home_customize_btn"
                    )
                    LumaIconPillButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        onClick = onOpenSettings,
                        tag = "home_settings_btn"
                    )
                }
            }
        }

        // Quick Action Pills Row
        item(key = "quick_actions") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    LumaPrimaryButton(
                        text = stringResource(R.string.home_quick_add),
                        icon = Icons.Outlined.Add,
                        onClick = onQuickAddCalendar,
                        tag = "home_quick_add_btn"
                    )
                }
                if (settings.scoringModuleEnabled) {
                    item {
                        LumaTonalButton(
                            text = "Points Ledger",
                            icon = Icons.Outlined.ReceiptLong,
                            onClick = onOpenPointsLedger,
                            tag = "home_ledger_btn"
                        )
                    }
                }
                if (settings.globalFlashEnabled) {
                    item {
                        LumaSecondaryButton(
                            text = "Flash Check",
                            icon = Icons.Outlined.Bolt,
                            onClick = {
                                viewModel.triggerFlashInterruption(
                                    FlashInterruptionPayload(
                                        title = "Quick Focus Check-In",
                                        contextLabel = "Flash Interruption",
                                        detail = "Log what you've been doing in this 3-hour block or snooze for 10 minutes.",
                                        isFreestyleCheckIn = settings.freestyleStatus == FreestyleStatus.ON
                                    )
                                )
                            },
                            tag = "home_flash_preview_btn"
                        )
                    }
                }
            }
        }

        // Dynamic User-Ordered Dashboard Cards
        orderedCards.forEach { cardId ->
            if (cardId in hiddenCards) return@forEach

            when (cardId) {
                "MASCOT", "PROGRESS" -> {
                    if (cardId == "MASCOT" && (settings.mascotModuleEnabled || settings.scoringModuleEnabled)) {
                        item(key = "hero_mascot_progress") {
                            val daily = core.dailyScore
                            val monthly = core.monthScore
                            val mood = core.mascotMood
                            val companion = MascotEngine.companionById(settings.selectedMascotId)

                            LumaCard(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (settings.mascotModuleEnabled && mood != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LumaMascotView(
                                            mascotId = companion.id,
                                            expression = mood.expression,
                                            size = 92.dp,
                                            deadlineBadgeCount = mood.urgentDeadlineCount,
                                            showDeadlineBadge = mood.showDeadlineBadge,
                                            interactive = true,
                                            onTapReaction = { quip -> companionQuip = quip },
                                            modifier = Modifier.testTag("home_interactive_mascot")
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(companion.name, style = MaterialTheme.typography.titleLarge)
                                                LumaPillBadge(mood.expression.label, MaterialTheme.colorScheme.primary)
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            AnimatedContent(
                                                targetState = companionQuip ?: mood.explanation,
                                                transitionSpec = {
                                                    fadeIn(tween(if (settings.reducedMotion) 0 else 180)) togetherWith
                                                        fadeOut(tween(if (settings.reducedMotion) 0 else 140))
                                                },
                                                label = "mascot_speech"
                                            ) { line ->
                                                Text(
                                                    text = line,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (companionQuip != null) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    fontWeight = if (companionQuip != null) FontWeight.Medium else FontWeight.Normal
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Tap or hold ${companion.name}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                }

                                if (settings.scoringModuleEnabled && daily != null && monthly != null) {
                                    if (settings.mascotModuleEnabled) {
                                        Spacer(Modifier.height(14.dp))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                                        Spacer(Modifier.height(14.dp))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            LumaCircularProgressRing(
                                                progress = daily.dailyAveragePercent / 100f,
                                                label = stringResource(R.string.home_daily_progress),
                                                valueText = "${daily.dailyAveragePercent}%",
                                                ringColor = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "${daily.cumulativePoints.toInt()} pts • ${daily.startedBlockCount}/8 blocks",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            LumaCircularProgressRing(
                                                progress = monthly.monthlyAveragePercent / 100f,
                                                label = stringResource(R.string.home_monthly_progress),
                                                valueText = "${monthly.monthlyAveragePercent}%",
                                                ringColor = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "${monthly.cumulativePoints.toInt()} pts • ${monthly.eligibleDayCount}d",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "BLOCKS" -> if (settings.scoringModuleEnabled) {
                    item(key = "blocks_card") {
                        val daily = core.dailyScore ?: return@item
                        LumaCard {
                            LumaSectionHeader(
                                title = stringResource(R.string.home_time_blocks),
                                actionLabel = "Rulebook",
                                onActionClick = onOpenRulebook
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                daily.blocks.forEach { block ->
                                    val isSelected = selectedBlock?.blockIndex == block.blockIndex
                                    val fillRatio = (block.finalScore / settings.blockMaxPoints.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                                    val barColor = when {
                                        block.isFuture -> MaterialTheme.colorScheme.surfaceVariant
                                        block.isCurrent -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    val animRatio by animateFloatAsState(
                                        targetValue = if (block.isFuture) 0f else fillRatio.coerceAtLeast(0.08f),
                                        animationSpec = tween(if (settings.reducedMotion) 0 else 360),
                                        label = "block_bar_${block.blockIndex}"
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                selectedBlock = if (isSelected) null else block
                                            }
                                            .padding(vertical = 6.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (block.isFuture) "—" else "${block.finalScore.toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (block.isFuture) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            if (!block.isFuture) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height((48f * animRatio).dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(barColor)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "B${block.blockIndex + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (block.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (block.isCurrent) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            AnimatedVisibility(visible = selectedBlock != null) {
                                selectedBlock?.let { b ->
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                "Block ${b.blockIndex + 1} (${LumaTimeEngine.formatBlockRange(b.blockIndex, settings.use24HourFormat, locale)})",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            if (b.isFuture) {
                                                Text(
                                                    "Future block — excluded from today's denominator so it never lowers your average.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                Text(
                                                    "Sleep: +${b.sleepPoints} • Planned: +${b.plannedPoints} • Unplanned: +${b.unplannedPoints} • Bonuses: +${b.bonusPoints} • Deductions: -${b.deductionPoints}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    "Final Block Score: ${b.finalScore} / ${settings.blockMaxPoints.toInt()} (${b.elapsedMinutes}m elapsed)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "DEADLINES" -> {
                    item(key = "deadlines_card") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LumaSectionHeader(
                                title = stringResource(R.string.home_upcoming_deadlines),
                                actionLabel = "Calendar",
                                onActionClick = onOpenCalendar
                            )
                            if (core.urgentDeadlines.isEmpty()) {
                                LumaEmptyState(
                                    icon = Icons.Outlined.Flag,
                                    title = "No urgent deadlines",
                                    subtitle = "Deadlines within ${settings.mascotDeadlineWindowDays} days appear here.",
                                    actionLabel = "Add Deadline",
                                    onAction = onQuickAddCalendar
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(core.urgentDeadlines, key = { it.id }) { item ->
                                        val daysLeft = LumaTimeEngine.daysBetween(todayIso, item.dateIso, settings.manualTimeZoneId)
                                        val urgencyColor = when {
                                            daysLeft <= 0 -> LumaDanger
                                            daysLeft == 1 -> LumaAmber
                                            else -> LumaRoyalBlue
                                        }
                                        LumaCard(
                                            modifier = Modifier.width(210.dp),
                                            borderColor = urgencyColor.copy(alpha = 0.5f),
                                            onClick = { viewModel.toggleCalendarItemCompleted(item) }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                LumaPillBadge(
                                                    text = when {
                                                        daysLeft < 0 -> "${-daysLeft}d overdue"
                                                        daysLeft == 0 -> "Due today"
                                                        daysLeft == 1 -> "Tomorrow"
                                                        else -> "In ${daysLeft}d"
                                                    },
                                                    color = urgencyColor
                                                )
                                                Icon(
                                                    imageVector = Icons.Outlined.RadioButtonUnchecked,
                                                    contentDescription = "Mark complete",
                                                    tint = urgencyColor,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                item.categoryNameSnapshot,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "LECTURES" -> if (settings.collegeModuleEnabled && activeSemester != null) {
                    item(key = "lectures_card") {
                        LumaCard {
                            LumaSectionHeader(
                                title = stringResource(R.string.home_today_lectures),
                                actionLabel = settings.collegeModuleTitle,
                                onActionClick = onOpenCollege
                            )
                            Spacer(Modifier.height(8.dp))
                            if (todayLectures.isEmpty()) {
                                Text(
                                    "No scheduled classes today in ${activeSemester.name}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                todayLectures.forEach { lec ->
                                    val sub = subjects.firstOrNull { it.id == lec.subjectId }
                                    val att = attendance.firstOrNull {
                                        it.semesterId == activeSemester.id && it.lectureId == lec.id && it.dateIso == todayIso
                                    }
                                    val status = att?.status ?: AttendanceStatus.PENDING
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            LumaCategoryDot(parseHexColor(sub?.colorHex, LumaRoyalBlue))
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(sub?.name ?: "Lecture #${lec.lectureNumber}", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${LumaTimeEngine.formatTime(lec.startMinute, settings.use24HourFormat, locale)} • ${lec.room.ifBlank { sub?.defaultRoom ?: "" }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            QuickAttendChip("P", status == AttendanceStatus.ATTENDED, LumaEmerald) {
                                                viewModel.markAttendance(activeSemester.id, lec.subjectId, lec.id, todayIso, AttendanceStatus.ATTENDED)
                                            }
                                            QuickAttendChip("A", status == AttendanceStatus.ABSENT, LumaDanger) {
                                                viewModel.markAttendance(activeSemester.id, lec.subjectId, lec.id, todayIso, AttendanceStatus.ABSENT)
                                            }
                                            QuickAttendChip("C", status == AttendanceStatus.CANCELLED, LumaAmber) {
                                                viewModel.markAttendance(activeSemester.id, lec.subjectId, lec.id, todayIso, AttendanceStatus.CANCELLED)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "SLEEP" -> {
                    item(key = "sleep_card") {
                        val activeSleep = core.activeSleep
                        val lastSleep = core.latestClosedSleep
                        LumaCard(onClick = onOpenSleep) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.home_sleep_card), style = MaterialTheme.typography.titleMedium)
                                }
                                if (activeSleep != null) {
                                    LumaPillBadge("Sleeping", MaterialTheme.colorScheme.secondary)
                                } else {
                                    LumaPillBadge("Max ${settings.sleepMaxMinutes / 60}h", MaterialTheme.colorScheme.primary)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (activeSleep != null) {
                                val elapsed = LumaTimeEngine.durationMinutesBetween(activeSleep.startMillis, System.currentTimeMillis())
                                Text(
                                    "Started at ${LumaTimeEngine.formatTimeFromMillis(activeSleep.startMillis, settings.use24HourFormat, settings.manualTimeZoneId, locale)} • ${LumaTimeEngine.formatDurationMinutes(elapsed)} elapsed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                LumaPrimaryButton(
                                    text = "Wake Up & Log Sleep",
                                    onClick = { viewModel.wakeUpSleep() },
                                    tag = "home_sleep_wake_btn"
                                )
                            } else {
                                Text(
                                    if (lastSleep != null) {
                                        "Last sleep: ${LumaTimeEngine.formatDurationMinutes(lastSleep.durationMinutes)} (Target ${LumaTimeEngine.formatDurationMinutes(settings.sleepTargetMinutes)})"
                                    } else {
                                        "No sleep logged yet. Target: ${LumaTimeEngine.formatDurationMinutes(settings.sleepTargetMinutes)}."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LumaTonalButton(
                                        text = "Start Sleep",
                                        onClick = { viewModel.startSleep() },
                                        tag = "home_sleep_start_btn"
                                    )
                                    LumaSecondaryButton(
                                        text = "Sleep Logs",
                                        onClick = onOpenSleep
                                    )
                                }
                            }
                        }
                    }
                }

                "FREESTYLE" -> if (settings.freestyleModuleEnabled) {
                    item(key = "freestyle_card") {
                        LumaCard(onClick = onOpenFreestyle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.home_freestyle_card), style = MaterialTheme.typography.titleMedium)
                                LumaPillBadge(
                                    text = settings.freestyleStatus.name,
                                    color = when (settings.freestyleStatus) {
                                        FreestyleStatus.ON -> LumaEmerald
                                        FreestyleStatus.PAUSE -> LumaAmber
                                        FreestyleStatus.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            val runningMs = if (settings.freestyleStatus == FreestyleStatus.ON && settings.freestyleCurrentStartMillis > 0) {
                                (System.currentTimeMillis() - settings.freestyleCurrentStartMillis).coerceAtLeast(0L)
                            } else 0L
                            val totalMin = ((settings.freestyleAccumulatedMillis + runningMs) / 60_000L).toInt()
                            Text(
                                text = when (settings.freestyleStatus) {
                                    FreestyleStatus.OFF -> "Track unplanned sessions without cluttering your calendar."
                                    FreestyleStatus.ON -> "Active: ${settings.freestyleCurrentActivityType} • ${LumaTimeEngine.formatDurationMinutes(totalMin)}"
                                    FreestyleStatus.PAUSE -> "Paused: ${settings.freestyleCurrentActivityType} • ${LumaTimeEngine.formatDurationMinutes(totalMin)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (settings.freestyleStatus != FreestyleStatus.ON) {
                                    LumaPrimaryButton(
                                        text = if (settings.freestyleStatus == FreestyleStatus.PAUSE) "Resume" else "Start",
                                        icon = Icons.Outlined.PlayArrow,
                                        onClick = { viewModel.startFreestyle(settings.freestyleCurrentActivityType) },
                                        tag = "home_freestyle_start"
                                    )
                                } else {
                                    LumaTonalButton(
                                        text = "Pause",
                                        icon = Icons.Outlined.Pause,
                                        onClick = { viewModel.pauseFreestyle() },
                                        tag = "home_freestyle_pause"
                                    )
                                }
                                if (settings.freestyleStatus != FreestyleStatus.OFF) {
                                    LumaSecondaryButton(
                                        text = "Stop & Log",
                                        icon = Icons.Outlined.Stop,
                                        onClick = {
                                            viewModel.stopAndSaveFreestyle(
                                                title = settings.freestyleCurrentActivityType,
                                                activityType = settings.freestyleCurrentActivityType,
                                                notes = ""
                                            )
                                        },
                                        tag = "home_freestyle_stop"
                                    )
                                }
                            }
                        }
                    }
                }

                "AGENDA" -> {
                    item(key = "agenda_card") {
                        LumaCard {
                            LumaSectionHeader(
                                title = stringResource(R.string.home_today_agenda),
                                actionLabel = "View All",
                                onActionClick = onOpenCalendar
                            )
                            Spacer(Modifier.height(8.dp))
                            if (todayAgenda.isEmpty()) {
                                Text(
                                    "Your schedule is open today. Tap Quick Log to add an event, task, or reminder.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                todayAgenda.take(5).forEach { item ->
                                    AgendaCompactRow(
                                        item = item,
                                        use24Hour = settings.use24HourFormat,
                                        locale = locale,
                                        onToggle = { viewModel.toggleCalendarItemCompleted(item) }
                                    )
                                }
                            }
                        }
                    }
                }

                "QUOTE" -> if (settings.quoteVisibleOnHome && core.dailyQuote != null) {
                    item(key = "quote_card") {
                        val quote = core.dailyQuote!!
                        LumaCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Outlined.FormatQuote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(quote.text, style = MaterialTheme.typography.titleMedium)
                                    if (quote.attribution.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "— ${quote.attribution}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Responsible Ad Slot at bottom of Home (never on Alarms, Diary, Lock, or Flash)
        item(key = "home_ad_slot") {
            LumaResponsibleAdSlot(
                placement = AdPlacement.HOME_FOOTER_BANNER,
                adsEnabled = settings.adsEnabled,
                nonPersonalizedOnly = settings.nonPersonalizedAdsOnly
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCustomizeDashboard) {
        val allCardDefs = listOf(
            "MASCOT" to "Companion & Progress Rings",
            "BLOCKS" to "Daily 3-Hour Blocks",
            "DEADLINES" to "Upcoming Deadlines",
            "LECTURES" to "Today's Lectures",
            "SLEEP" to "Sleep & Rest Card",
            "FREESTYLE" to "Freestyle Timer",
            "AGENDA" to "Today's Agenda",
            "QUOTE" to "Daily Motivational Note"
        )
        AlertDialog(
            onDismissRequest = { showCustomizeDashboard = false },
            title = { Text("Customize Home Dashboard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Compact density", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.compactDashboard,
                            onCheckedChange = { c -> viewModel.updateSettings { it.copy(compactDashboard = c) } }
                        )
                    }
                    allCardDefs.forEach { (id, title) ->
                        val visible = id !in hiddenCards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(title, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = visible,
                                onCheckedChange = { show ->
                                    val nextHidden = hiddenCards.toMutableSet()
                                    if (show) nextHidden.remove(id) else nextHidden.add(id)
                                    viewModel.updateSettings { it.copy(hiddenDashboardCardsCsv = nextHidden.joinToString(",")) }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomizeDashboard = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun QuickAttendChip(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AgendaCompactRow(
    item: CalendarItemEntity,
    use24Hour: Boolean,
    locale: java.util.Locale,
    onToggle: () -> Unit
) {
    val dotColor = parseHexColor(item.colorOverrideHex ?: item.categoryColorSnapshot, LumaTeal)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !item.isDiaryMarker, onClick = onToggle)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.itemType == CalendarItemType.TASK) {
            Icon(
                imageVector = if (item.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = "Toggle task completion",
                tint = if (item.isCompleted) LumaEmerald else dotColor,
                modifier = Modifier.size(20.dp)
            )
        } else {
            LumaCategoryDot(dotColor)
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (item.isDiaryMarker) "Journal Entry (Private)" else item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val timeStr = when {
                item.itemType == CalendarItemType.EVENT -> "All day"
                item.startMinute != null && item.endMinute != null ->
                    "${LumaTimeEngine.formatTime(item.startMinute, use24Hour, locale)} – ${LumaTimeEngine.formatTime(item.endMinute, use24Hour, locale)}"
                item.startMinute != null -> LumaTimeEngine.formatTime(item.startMinute, use24Hour, locale)
                else -> item.itemType
            }
            Text(
                text = "$timeStr • ${item.categoryNameSnapshot}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LumaPillBadge(
            text = if (item.isCollege) "College" else item.itemType.lowercase().replaceFirstChar { it.uppercase() },
            color = if (item.isCollege) LumaRoyalBlue else dotColor
        )
    }
}
