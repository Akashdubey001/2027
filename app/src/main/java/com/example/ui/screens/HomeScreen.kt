package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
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
import com.example.ui.components.WealthCard
import com.example.ui.components.liquidPress
import com.example.ui.components.rememberAnimatedFloatValue
import com.example.ui.components.rememberAnimatedRupeeText
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalWealthColors
import com.example.util.ChallengeCalendar
import com.example.util.StreakStatus

@Composable
fun HomeScreen(
    uiState: WealthUiState,
    openAnimationKey: Int,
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

    // Smooth app-open count-up animations
    val totalWealthAnimated by rememberAnimatedRupeeText(
        target = snapshot.totalNetWealth,
        replayKey = openAnimationKey,
        durationMillis = 1050,
        delayMillis = 60
    )
    val gridSavedAnimated by rememberAnimatedRupeeText(
        target = snapshot.gridSaved,
        replayKey = openAnimationKey,
        durationMillis = 900,
        delayMillis = 140
    )
    val mfSavedAnimated by rememberAnimatedRupeeText(
        target = snapshot.mutualFundTotal,
        replayKey = openAnimationKey,
        durationMillis = 900,
        delayMillis = 200
    )
    val goalsSavedAnimated by rememberAnimatedRupeeText(
        target = snapshot.goalsTotal,
        replayKey = openAnimationKey,
        durationMillis = 900,
        delayMillis = 260
    )
    val remainingAnimated by rememberAnimatedRupeeText(
        target = snapshot.gridRemaining,
        replayKey = openAnimationKey,
        durationMillis = 950,
        delayMillis = 180
    )
    val streakBarAnimated = rememberAnimatedFloatValue(
        target = uiState.streakState.milestoneProgress,
        replayKey = openAnimationKey,
        durationMillis = 850,
        delayMillis = 240
    )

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
            // Minimal Clean Top Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 0, replayKey = openAnimationKey),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wealth",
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

            // Solid Classic Blue Total Net Wealth Card with Live Counting Animation
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = wealthColors.primaryBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 1, replayKey = openAnimationKey)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Total Net Wealth",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = totalWealthAnimated,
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
                            AnimatedBreakdownCol("365 Grid", gridSavedAnimated, Color.White, Modifier.weight(1f))
                            AnimatedBreakdownCol("Mutual Fund", mfSavedAnimated, Color(0xFFBFDBFE), Modifier.weight(1f))
                            AnimatedBreakdownCol("Goals", goalsSavedAnimated, Color(0xFF93C5FD), Modifier.weight(1f))
                        }
                    }
                }
            }

            // 365-Day Challenge Ring Card with Sweep-In Animation
            item {
                WealthCard(
                    modifier = Modifier.staggeredEntrance(index = 2, replayKey = openAnimationKey)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = gridProgress,
                            daysDone = snapshot.daysCompleted,
                            totalDays = ChallengeCalendar.TOTAL_DAYS,
                            replayKey = openAnimationKey,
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
                                        text = gridSavedAnimated,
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
                                        text = remainingAnimated,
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
                val todayInteraction = remember { MutableInteractionSource() }
                WealthCard(
                    modifier = Modifier.staggeredEntrance(index = 3, replayKey = openAnimationKey)
                ) {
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
                            .liquidPress(todayInteraction, pressedScale = 0.97f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = todayInteraction,
                                indication = null,
                                enabled = !todayPaid
                            ) {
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
                WealthCard(
                    modifier = Modifier.staggeredEntrance(index = 4, replayKey = openAnimationKey)
                ) {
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

                WealthCard(
                    modifier = Modifier
                        .staggeredEntrance(index = 5, replayKey = openAnimationKey)
                        .testTag("home_streak_card")
                ) {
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
                        progress = { streakBarAnimated },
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

@Composable
private fun AnimatedBreakdownCol(
    label: String,
    formattedAmount: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = formattedAmount,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}
