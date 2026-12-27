package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.ui.GridFilter
import com.example.ui.WealthUiState
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.WealthCard
import com.example.ui.theme.LocalWealthColors
import com.example.util.ChallengeCalendar

@Composable
fun Grid365Screen(
    uiState: WealthUiState,
    notificationsActive: Boolean,
    onOpenNotifications: () -> Unit,
    onToggleDay: (Int) -> Unit,
    onSelectFilter: (GridFilter) -> Unit,
    onSelectMonth: (Int?) -> Unit,
    onDownloadPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wealthColors = LocalWealthColors.current
    val haptics = LocalHapticFeedback.current
    val paidSet = uiState.snapshot.paidDaysSet

    val filteredDays by remember(paidSet, uiState.gridFilter, uiState.selectedMonthIndex) {
        derivedStateOf {
            val range = if (uiState.selectedMonthIndex == null) {
                1..ChallengeCalendar.TOTAL_DAYS
            } else {
                val m = ChallengeCalendar.months2027[uiState.selectedMonthIndex]
                m.startDayOfYear..m.endDayOfYear
            }
            range.filter { day ->
                val isPaid = paidSet.contains(day)
                when (uiState.gridFilter) {
                    GridFilter.ALL -> true
                    GridFilter.PENDING -> !isPaid
                    GridFilter.PAID -> isPaid
                }
            }
        }
    }

    val progressFraction = (uiState.snapshot.gridSaved / ChallengeCalendar.TARGET_TOTAL_AMOUNT.toDouble())
        .toFloat()
        .coerceIn(0f, 1f)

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
                            tint = wealthColors.primaryBlue,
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
                        color = wealthColors.primaryBlue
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
                    color = wealthColors.primaryBlue,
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
                            selectedLabelColor = wealthColors.primaryBlue
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = wealthColors.primaryBlue.copy(alpha = 0.35f),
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
                item {
                    val selected = uiState.selectedMonthIndex == null
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMonth(null)
                        },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = wealthColors.primaryBlue,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = wealthColors.primaryBlue,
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
                            selectedContainerColor = wealthColors.primaryBlue,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = wealthColors.primaryBlue,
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
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 68.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredDays, key = { it }) { dayNumber ->
                        DayTile(
                            dayNumber = dayNumber,
                            isPaid = paidSet.contains(dayNumber),
                            isToday = dayNumber == uiState.todayDay,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleDay(dayNumber)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayTile(
    dayNumber: Int,
    isPaid: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val wealthColors = LocalWealthColors.current
    val bgColor by animateColorAsState(
        targetValue = if (isPaid) wealthColors.successSoft else MaterialTheme.colorScheme.surface,
        label = "tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isToday -> wealthColors.primaryBlue
            isPaid -> wealthColors.success.copy(alpha = 0.4f)
            else -> wealthColors.hairline
        },
        label = "tile_border"
    )

    Surface(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("day_tile_$dayNumber"),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isToday) 1.8.dp else 1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            if (isToday && !isPaid) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(wealthColors.primaryBlue)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = ChallengeCalendar.formatShortDate(dayNumber),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = if (isPaid) wealthColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "₹$dayNumber",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        textDecoration = if (isPaid) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isPaid) wealthColors.success else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }

            AnimatedVisibility(
                visible = isPaid,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioNoBouncy)) + fadeIn(),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(wealthColors.success),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Paid",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}
