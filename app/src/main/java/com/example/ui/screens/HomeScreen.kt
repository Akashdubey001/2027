package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ThemeMode
import com.example.ui.WealthUiState
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.StatDotBadge
import com.example.ui.components.WealthCard
import com.example.ui.theme.LocalWealthColors
import com.example.util.ChallengeCalendar
import com.example.util.StreakStatus

@Composable
fun HomeScreen(
    uiState: WealthUiState,
    notificationsActive: Boolean,
    onOpenNotifications: () -> Unit,
    onQuickMarkDay: (Int) -> Unit,
    onOpenGrid: () -> Unit,
    onCycleTheme: (ThemeMode) -> Unit,
    onDownloadPdf: () -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wealthColors = LocalWealthColors.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val snapshot = uiState.snapshot

    var quickDayText by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    val todayPaid = snapshot.paidDaysSet.contains(uiState.todayDay)
    val gridProgress = (snapshot.gridSaved / ChallengeCalendar.TARGET_TOTAL_AMOUNT.toDouble())
        .toFloat()
        .coerceIn(0f, 1f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Minimal Clean Top Header with Bell Icon Only
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2027 Wealth",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Day ${uiState.todayDay} · ${ChallengeCalendar.formatShortDate(uiState.todayDay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NotificationBellButton(
                            isEnabledAndPermitted = notificationsActive,
                            onClick = onOpenNotifications
                        )
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val next = when (snapshot.settings.themeMode) {
                                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.SYSTEM
                                }
                                onCycleTheme(next)
                            },
                            modifier = Modifier.testTag("home_theme_toggle")
                        ) {
                            Icon(
                                imageVector = when (snapshot.settings.themeMode) {
                                    ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                                },
                                contentDescription = "Switch theme (${snapshot.settings.themeMode.label})",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Clean Solid Facebook-Blue Total Net Wealth Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = wealthColors.primaryBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Total Net Wealth",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ChallengeCalendar.formatInr(snapshot.totalNetWealth),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 36.sp,
                                lineHeight = 42.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("total_net_wealth_text")
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatDotBadge(
                                label = "365 Grid",
                                amount = snapshot.gridSaved,
                                dotColor = Color.White,
                                textColor = Color.White,
                                subTextColor = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.weight(1f)
                            )
                            StatDotBadge(
                                label = "Mutual Fund",
                                amount = snapshot.mutualFundTotal,
                                dotColor = Color(0xFFBFDBFE),
                                textColor = Color.White,
                                subTextColor = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.weight(1f)
                            )
                            StatDotBadge(
                                label = "Goals",
                                amount = snapshot.goalsTotal,
                                dotColor = Color(0xFF93C5FD),
                                textColor = Color.White,
                                subTextColor = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Minimal 365-Day Challenge Progress Card
            item {
                WealthCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = gridProgress,
                            daysDone = snapshot.daysCompleted,
                            totalDays = ChallengeCalendar.TOTAL_DAYS,
                            size = 104.dp,
                            strokeWidth = 9.dp
                        )

                        Spacer(modifier = Modifier.width(18.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "365-Day Challenge",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Saved",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = ChallengeCalendar.formatInr(snapshot.gridSaved),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = wealthColors.primaryBlue
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Remaining",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = ChallengeCalendar.formatInr(snapshot.gridRemaining),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Streak: ${uiState.currentStreak}d · Best: ${uiState.bestStreak}d",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "View Grid →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = wealthColors.primaryBlue,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onOpenGrid)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("open_grid_text_button")
                                )
                            }
                        }
                    }
                }
            }

            // Streamlined Quick Cross Card
            item {
                WealthCard {
                    Text(
                        text = "Quick Cross",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickDayText,
                            onValueChange = { value ->
                                quickDayText = value.filter { it.isDigit() }.take(3)
                            },
                            placeholder = { Text("Day 1–365") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val day = quickDayText.toIntOrNull()
                                    if (day != null && day in 1..365) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onQuickMarkDay(day)
                                        quickDayText = ""
                                        focusManager.clearFocus()
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = wealthColors.primaryBlue,
                                unfocusedBorderColor = wealthColors.hairline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_cross_input")
                        )

                        val parsedDay = quickDayText.toIntOrNull()
                        val validDay = parsedDay != null && parsedDay in 1..365
                        Button(
                            onClick = {
                                if (validDay && parsedDay != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onQuickMarkDay(parsedDay)
                                    quickDayText = ""
                                    focusManager.clearFocus()
                                }
                            },
                            enabled = validDay,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("quick_cross_button")
                        ) {
                            Text(if (validDay) "Pay ₹$parsedDay" else "Mark Paid")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !todayPaid) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onQuickMarkDay(uiState.todayDay)
                            }
                            .testTag("mark_today_chip"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (todayPaid) wealthColors.successSoft else wealthColors.primaryBlueSoft
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (todayPaid) wealthColors.success else wealthColors.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (todayPaid) {
                                    "Today (Day ${uiState.todayDay} · ₹${uiState.todayDay}) paid"
                                } else {
                                    "Mark Today paid · Day ${uiState.todayDay} (₹${uiState.todayDay})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (todayPaid) wealthColors.success else wealthColors.primaryBlue
                            )
                        }
                    }
                }
            }

            // Minimal Report & Backup Card
            item {
                WealthCard {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDownloadPdf()
                        },
                        enabled = !uiState.isGeneratingPdf,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("download_pdf_report_button")
                    ) {
                        if (uiState.isGeneratingPdf) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generating PDF...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download PDF Report")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, wealthColors.hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export", fontSize = 13.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onRestoreJson,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, wealthColors.hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("restore_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore", fontSize = 13.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = wealthColors.rose),
                            border = BorderStroke(1.dp, wealthColors.hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reset_data_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", fontSize = 13.sp, maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Data auto-saves locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Bottom Daily Streak Progress Bar Card
            item {
                val streak = uiState.streakState
                val isMissed = streak.status == StreakStatus.MISSED
                val isDone = streak.status == StreakStatus.DONE_TODAY
                val accentColor = when {
                    isDone -> wealthColors.success
                    isMissed -> wealthColors.amber
                    else -> wealthColors.primaryBlue
                }
                val badgeBg = when {
                    isDone -> wealthColors.successSoft
                    isMissed -> wealthColors.amberSoft
                    else -> wealthColors.primaryBlueSoft
                }
                val badgeLabel = when (streak.status) {
                    StreakStatus.DONE_TODAY -> "Done"
                    StreakStatus.MISSED -> "Pending ₹${streak.targetDayNumber}"
                    StreakStatus.DUE_TODAY -> "Due ₹${streak.targetDayNumber}"
                    StreakStatus.NOT_STARTED -> "Start"
                }

                WealthCard(modifier = Modifier.testTag("home_streak_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Daily Streak",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "${streak.currentStreak} / ${streak.milestoneTarget} days",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Best: ${streak.bestStreak}d",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { streak.milestoneProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accentColor,
                        trackColor = badgeBg
                    )

                    if (!isDone) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isMissed) {
                                    "Missed a day · Pay Day ${streak.targetDayNumber}"
                                } else {
                                    "Next target: Day ${streak.targetDayNumber}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isMissed) wealthColors.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onQuickMarkDay(streak.targetDayNumber)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("streak_pay_pending_button")
                            ) {
                                Text(
                                    text = "Pay ₹${streak.targetDayNumber}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = wealthColors.rose
                )
            },
            title = { Text("Reset all data?") },
            text = {
                Text(
                    "This removes all 365 crossed-off days, mutual fund logs, and savings goals. Export a backup first if needed."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = wealthColors.rose),
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
