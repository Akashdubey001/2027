package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSettings
import com.example.ui.theme.LocalWealthColors
import com.example.util.ChallengeCalendar
import kotlin.math.roundToInt

/**
 * Compact top-bar Notification Bell icon with subtle status dot.
 * Tapping opens the clean NotificationControlsDialog.
 */
@Composable
fun NotificationBellButton(
    isEnabledAndPermitted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wealthColors = LocalWealthColors.current
    Box(modifier = modifier) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag("top_notification_icon")
        ) {
            Icon(
                imageVector = if (isEnabledAndPermitted) {
                    Icons.Rounded.NotificationsActive
                } else {
                    Icons.Rounded.NotificationsOff
                },
                contentDescription = "Notification settings",
                tint = if (isEnabledAndPermitted) {
                    wealthColors.primaryBlue
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(23.dp)
            )
        }
        if (isEnabledAndPermitted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 11.dp, end = 11.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(wealthColors.primaryBlue)
            )
        }
    }
}

@Composable
fun NotificationControlsDialog(
    settings: UserSettings,
    hasSystemPermission: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSetMorningTime: (Int, Int) -> Unit,
    onSetEveningTime: (Int, Int) -> Unit,
    onTestMorning: () -> Unit,
    onTestEvening: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val wealthColors = LocalWealthColors.current
    val haptics = LocalHapticFeedback.current
    val morningLabel = ChallengeCalendar.formatTime12Hour(settings.morningHour, settings.morningMinute)
    val eveningMinutesFrom7Pm = ((settings.eveningHour - 19) * 60 + settings.eveningMinute).coerceIn(0, 60)
    var sliderMinutes by remember(eveningMinutesFrom7Pm) { mutableFloatStateOf(eveningMinutesFrom7Pm.toFloat()) }

    val previewMin = sliderMinutes.roundToInt().coerceIn(0, 60)
    val previewHour = 19 + previewMin / 60
    val previewMinute = previewMin % 60
    val eveningLabel = ChallengeCalendar.formatTime12Hour(previewHour, previewMinute)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = settings.notificationsEnabled && hasSystemPermission,
                    onCheckedChange = { enabled ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleEnabled(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = wealthColors.primaryBlue
                    ),
                    modifier = Modifier.testTag("dialog_notifications_switch")
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasSystemPermission) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = wealthColors.amberSoft,
                        border = BorderStroke(0.8.dp, wealthColors.amber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Notifications are blocked by Android settings.",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = wealthColors.amber
                            )
                            TextButton(
                                onClick = onOpenSystemSettings,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = "Open System Settings →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = wealthColors.primaryBlue
                                )
                            }
                        }
                    }
                }

                // Morning row + minimal time selector chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = wealthColors.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Morning · $morningLabel",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Daily amount + Pay button",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onTestMorning,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dialog_test_morning")
                        ) {
                            Text("Test", fontSize = 13.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(8, 0, "8 AM"),
                            Triple(9, 0, "9 AM"),
                            Triple(10, 0, "10 AM")
                        ).forEach { (h, m, lbl) ->
                            val selected = settings.morningHour == h && settings.morningMinute == m
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetMorningTime(h, m)
                                },
                                label = { Text(lbl, fontSize = 12.sp) },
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
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dialog_morning_chip_$h")
                            )
                        }
                    }
                }

                HorizontalDivider(color = wealthColors.hairline)

                // Evening row + adjustable slider
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = null,
                                tint = wealthColors.indigo,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Evening · $eveningLabel",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Only if today is unpaid",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onTestEvening,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = wealthColors.indigo),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dialog_test_evening")
                        ) {
                            Text("Test", fontSize = 13.sp)
                        }
                    }

                    Slider(
                        value = sliderMinutes,
                        onValueChange = { sliderMinutes = it },
                        onValueChangeFinished = {
                            val totalMin = sliderMinutes.roundToInt().coerceIn(0, 60)
                            onSetEveningTime(19 + totalMin / 60, totalMin % 60)
                        },
                        valueRange = 0f..60f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = wealthColors.primaryBlue,
                            activeTrackColor = wealthColors.primaryBlue
                        ),
                        modifier = Modifier.testTag("dialog_evening_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(19, 0, "7:00"),
                            Triple(19, 30, "7:30"),
                            Triple(20, 0, "8:00")
                        ).forEach { (h, m, lbl) ->
                            val selected = settings.eveningHour == h && settings.eveningMinute == m
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetEveningTime(h, m)
                                },
                                label = { Text("$lbl PM", fontSize = 12.sp) },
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
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (!isIgnoringBatteryOptimizations) {
                    HorizontalDivider(color = wealthColors.hairline)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = wealthColors.primaryBlueSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = wealthColors.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Keep reminders on time",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Battery → Unrestricted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onOpenBatterySettings,
                                modifier = Modifier.testTag("dialog_battery_settings_button")
                            ) {
                                Text(
                                    text = "Fix",
                                    color = wealthColors.primaryBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dialog_notifications_done")
            ) {
                Text("Done")
            }
        }
    )
}
