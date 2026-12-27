package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DayUndoState
import com.example.data.WealthRepository
import com.example.ui.GridFilter
import com.example.ui.WealthUiState
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.WealthCard
import com.example.ui.components.liquidPress
import com.example.ui.theme.LocalWealthColors
import com.example.util.ChallengeCalendar
import kotlinx.coroutines.delay

private val TileShape = RoundedCornerShape(12.dp)

@Composable
fun Grid365Screen(
    uiState: WealthUiState,
    notificationsActive: Boolean,
    onOpenNotifications: () -> Unit,
    onMarkDayPaid: (Int) -> Unit,
    onUndoDay: (Int) -> Unit,
    onShowLockedMessage: (Int) -> Unit,
    onSelectFilter: (GridFilter) -> Unit,
    onSelectMonth: (Int?) -> Unit,
    onDownloadPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wealthColors = LocalWealthColors.current
    val haptics = LocalHapticFeedback.current
    val paidSet = uiState.snapshot.paidDaysSet
    val paidAtMap = uiState.paidAtMap
    val gridState = rememberLazyGridState()

    var pendingUndoDay by remember { mutableStateOf<Int?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Refresh lock/undo indicator once per minute while Grid is visible
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val filteredDays by remember(paidSet, uiState.gridFilter, uiState.selectedMonthIndex) {
        derivedStateOf {
            val range = if (uiState.selectedMonthIndex == null) {
                1..ChallengeCalendar.TOTAL_DAYS
            } else {
                val m = ChallengeCalendar.months2027[uiState.selectedMonthIndex]
                m.startDayOfYear..m.endDayOfYear
            }
            when (uiState.gridFilter) {
                GridFilter.ALL -> range.toList()
                GridFilter.PENDING -> range.filter { !paidSet.contains(it) }
                GridFilter.PAID -> range.filter { paidSet.contains(it) }
            }
        }
    }

    // Hoisted reusable borders/styles to eliminate per-tile allocations during fast scroll
    val unpaidBg = MaterialTheme.colorScheme.surface
    val paidBg = wealthColors.successSoft
    val unpaidBorder = remember(wealthColors.hairline) { BorderStroke(1.dp, wealthColors.hairline) }
    val paidBorder = remember(wealthColors.success) { BorderStroke(1.dp, wealthColors.success.copy(alpha = 0.4f)) }
    val todayBorder = remember(wealthColors.primaryBlue) { BorderStroke(1.8.dp, wealthColors.primaryBlue) }

    val progressFraction = (uiState.snapshot.gridSaved / ChallengeCalendar.TARGET_TOTAL_AMOUNT.toDouble())
        .toFloat()
        .coerceIn(0f, 1f)

    val paidTextColor = wealthColors.success
    val unpaidTextColor = MaterialTheme.colorScheme.onSurface
    val dateUnpaidColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryBlue = wealthColors.primaryBlue

    val dateStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp)
    val amountUnpaidStyle = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    )
    val amountPaidStyle = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        textDecoration = TextDecoration.LineThrough
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 660.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Minimal Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "365 Grid",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${paidSet.size}/365 paid · ${ChallengeCalendar.formatInr(uiState.snapshot.gridSaved)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    NotificationBellButton(
                        isEnabledAndPermitted = notificationsActive,
                        onClick = onOpenNotifications
                    )
                    IconButton(
                        onClick = onDownloadPdf,
                        modifier = Modifier.testTag("grid_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "Download PDF chart",
                            tint = primaryBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Slim Progress Bar Card
            WealthCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${(progressFraction * 100f).toInt()}% complete",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = primaryBlue
                    )
                    Text(
                        text = "Target ₹66,795",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = primaryBlue,
                    trackColor = wealthColors.primaryBlueSoft
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Filter Chips Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GridFilter.entries.forEach { filter ->
                    val selected = uiState.gridFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectFilter(filter)
                        },
                        label = {
                            Text(
                                text = filter.label,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = wealthColors.primaryBlueSoft,
                            selectedLabelColor = primaryBlue
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = primaryBlue.copy(alpha = 0.35f),
                            borderColor = wealthColors.hairline
                        ),
                        modifier = Modifier.testTag("grid_filter_${filter.name.lowercase()}")
                    )
                }
            }

            // Month Filter Row
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item(key = "all_months") {
                    val selected = uiState.selectedMonthIndex == null
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMonth(null)
                        },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primaryBlue,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = primaryBlue,
                            borderColor = wealthColors.hairline
                        ),
                        modifier = Modifier.testTag("month_filter_all")
                    )
                }
                items(ChallengeCalendar.months2027, key = { it.index }) { month ->
                    val selected = uiState.selectedMonthIndex == month.index
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMonth(month.index)
                        },
                        label = { Text(month.shortName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primaryBlue,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = primaryBlue,
                            borderColor = wealthColors.hairline
                        ),
                        modifier = Modifier.testTag("month_filter_${month.shortName.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (filteredDays.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (uiState.gridFilter == GridFilter.PAID) {
                                "No paid days yet"
                            } else {
                                "All days completed"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                // Zero-allocation, recycled 120fps smooth LazyVerticalGrid
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 68.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filteredDays,
                        key = { it },
                        contentType = { "day_tile" }
                    ) { dayNumber ->
                        val isPaid = paidSet.contains(dayNumber)
                        val isToday = dayNumber == uiState.todayDay
                        val paidAtMillis = if (isPaid) paidAtMap[dayNumber] else null
                        val undoState = if (isPaid) {
                            WealthRepository.getDayUndoState(true, paidAtMillis, nowMillis)
                        } else {
                            DayUndoState.UNPAID
                        }
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .liquidPress(interactionSource, pressedScale = 0.92f)
                                .clip(TileShape)
                                .background(if (isPaid) paidBg else unpaidBg)
                                .border(
                                    border = when {
                                        isToday -> todayBorder
                                        isPaid -> paidBorder
                                        else -> unpaidBorder
                                    },
                                    shape = TileShape
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val freshNow = System.currentTimeMillis()
                                    nowMillis = freshNow
                                    if (!isPaid) {
                                        onMarkDayPaid(dayNumber)
                                    } else {
                                        val liveState = WealthRepository.getDayUndoState(
                                            isPaid = true,
                                            paidAtMillis = paidAtMap[dayNumber],
                                            nowMillis = freshNow
                                        )
                                        if (liveState == DayUndoState.UNDOABLE) {
                                            pendingUndoDay = dayNumber
                                        } else {
                                            onShowLockedMessage(dayNumber)
                                        }
                                    }
                                }
                                .padding(6.dp)
                                .testTag("day_tile_$dayNumber")
                        ) {
                            if (isToday && !isPaid) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(primaryBlue)
                                )
                            } else if (isPaid) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(paidTextColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Paid",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                if (undoState == DayUndoState.UNDOABLE) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(primaryBlue)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Permanently locked",
                                        tint = paidTextColor.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(11.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = ChallengeCalendar.formatShortDate(dayNumber),
                                    style = dateStyle,
                                    color = if (isPaid) paidTextColor else dateUnpaidColor,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = ChallengeCalendar.rupeeLabel(dayNumber),
                                    style = if (isPaid) amountPaidStyle else amountUnpaidStyle,
                                    color = if (isPaid) paidTextColor else unpaidTextColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingUndoDay?.let { targetDay ->
        val freshNow = System.currentTimeMillis()
        val minsLeft = WealthRepository.remainingUndoMinutes(paidAtMap[targetDay], freshNow)
        val canStillUndo = minsLeft > 0

        AlertDialog(
            onDismissRequest = { pendingUndoDay = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = if (canStillUndo) {
                        "Undo Day $targetDay (₹$targetDay)?"
                    } else {
                        "Day $targetDay is locked"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = if (canStillUndo) {
                        "$minsLeft min left before this payment locks permanently."
                    } else {
                        "The 60-minute undo window has ended. This payment is permanent."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                if (canStillUndo) {
                    Button(
                        onClick = {
                            pendingUndoDay = null
                            onUndoDay(targetDay)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = wealthColors.rose),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("confirm_undo_day_button")
                    ) {
                        Text("Undo")
                    }
                } else {
                    Button(
                        onClick = { pendingUndoDay = null },
                        colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("OK")
                    }
                }
            },
            dismissButton = {
                if (canStillUndo) {
                    TextButton(
                        onClick = { pendingUndoDay = null },
                        modifier = Modifier.testTag("keep_undo_day_button")
                    ) {
                        Text("Keep")
                    }
                }
            }
        )
    }
}
