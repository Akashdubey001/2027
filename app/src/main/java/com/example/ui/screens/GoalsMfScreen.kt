package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.GoalWithContributions
import com.example.ui.WealthUiState
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.QuickAmountChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.WealthCard
import com.example.ui.theme.LocalWealthColors
import com.example.util.ChallengeCalendar

@Composable
fun GoalsMfScreen(
    uiState: WealthUiState,
    notificationsActive: Boolean,
    onOpenNotifications: () -> Unit,
    onAddMfEntry: (Double, String) -> Unit,
    onDeleteMfEntry: (Long) -> Unit,
    onAddGoal: (String, Double, String, String) -> Unit,
    onDeleteGoal: (Long, String) -> Unit,
    onAddGoalContribution: (Long, Double, String) -> Unit,
    onDeleteGoalContribution: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val wealthColors = LocalWealthColors.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val snapshot = uiState.snapshot

    var extraMfText by remember { mutableStateOf("") }
    var showMfHistory by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }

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
            // Minimal Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Goals & MF",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "SIP & savings targets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NotificationBellButton(
                        isEnabledAndPermitted = notificationsActive,
                        onClick = onOpenNotifications
                    )
                }
            }

            // Minimal Mutual Fund Card
            item {
                WealthCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Mutual Fund SIP",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${snapshot.mutualFundEntries.size} entries",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = wealthColors.primaryBlueSoft
                        ) {
                            Text(
                                text = ChallengeCalendar.formatInr(snapshot.mutualFundTotal),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = wealthColors.primaryBlue,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("mf_total_badge")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddMfEntry(100.0, "Daily ₹100 SIP")
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mf_quick_100_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ ₹100 SIP")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = extraMfText,
                            onValueChange = { value ->
                                extraMfText = value.filter { it.isDigit() || it == '.' }.take(10)
                            },
                            placeholder = { Text("Extra ₹") },
                            prefix = { Text("₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = wealthColors.primaryBlue,
                                unfocusedBorderColor = wealthColors.hairline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mf_extra_input")
                        )
                        Button(
                            onClick = {
                                val amt = extraMfText.toDoubleOrNull()
                                if (amt != null && amt > 0.0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onAddMfEntry(amt, "Extra Top-up")
                                    extraMfText = ""
                                    focusManager.clearFocus()
                                }
                            },
                            enabled = (extraMfText.toDoubleOrNull() ?: 0.0) > 0.0,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("mf_add_extra_button")
                        ) {
                            Text("Add")
                        }
                    }

                    if (snapshot.mutualFundEntries.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showMfHistory = !showMfHistory }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "History (${snapshot.mutualFundEntries.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (showMfHistory) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showMfHistory) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = showMfHistory) {
                            Column {
                                snapshot.mutualFundEntries.forEachIndexed { idx, entry ->
                                    if (idx > 0) HorizontalDivider(color = wealthColors.hairline)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = ChallengeCalendar.formatShortTimestamp(entry.timestamp),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "+${ChallengeCalendar.formatInr(entry.amount)}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = wealthColors.primaryBlue
                                        )
                                        IconButton(
                                            onClick = { onDeleteMfEntry(entry.id) },
                                            modifier = Modifier.testTag("delete_mf_${entry.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete entry",
                                                tint = wealthColors.rose,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Savings Goals Section Header
            item {
                Spacer(modifier = Modifier.height(2.dp))
                SectionHeader(
                    title = "Savings Goals",
                    subtitle = "Total: ${ChallengeCalendar.formatInr(snapshot.goalsTotal)}",
                    trailing = {
                        TextButton(
                            onClick = { showAddGoalDialog = true },
                            modifier = Modifier.testTag("add_new_goal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = wealthColors.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "New Goal",
                                color = wealthColors.primaryBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                )
            }

            items(snapshot.goalsWithContributions, key = { it.goal.id }) { goalItem ->
                SavingsGoalCard(
                    goalItem = goalItem,
                    onAddContribution = { amt ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAddGoalContribution(goalItem.goal.id, amt, "")
                    },
                    onDeleteContribution = onDeleteGoalContribution,
                    onDeleteGoal = { onDeleteGoal(goalItem.goal.id, goalItem.goal.name) }
                )
            }
        }
    }

    if (showAddGoalDialog) {
        AddCustomGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onCreate = { name, target, colorKey, iconKey ->
                showAddGoalDialog = false
                onAddGoal(name, target, colorKey, iconKey)
            }
        )
    }
}

@Composable
private fun SavingsGoalCard(
    goalItem: GoalWithContributions,
    onAddContribution: (Double) -> Unit,
    onDeleteContribution: (Long) -> Unit,
    onDeleteGoal: () -> Unit
) {
    val wealthColors = LocalWealthColors.current
    val focusManager = LocalFocusManager.current
    var customAmountText by remember { mutableStateOf("") }
    var showLog by remember { mutableStateOf(false) }

    val accentColor = if (goalItem.isAchieved) wealthColors.success else wealthColors.primaryBlue
    val softBg = if (goalItem.isAchieved) wealthColors.successSoft else wealthColors.primaryBlueSoft
    val goalIcon = goalIconForKey(goalItem.goal.iconKey)

    WealthCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = goalIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = goalItem.goal.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${ChallengeCalendar.formatInr(goalItem.savedAmount)} / ${ChallengeCalendar.formatInr(goalItem.goal.targetAmount)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = softBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (goalItem.isAchieved) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Achieved",
                                tint = wealthColors.success,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = if (goalItem.isAchieved) "Done" else "${goalItem.percentageInt}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = accentColor
                        )
                    }
                }

                if (!goalItem.goal.isDefault) {
                    IconButton(
                        onClick = onDeleteGoal,
                        modifier = Modifier.testTag("delete_goal_${goalItem.goal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete goal",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { goalItem.progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = accentColor,
            trackColor = softBg
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (goalItem.isAchieved) {
                "Goal reached"
            } else {
                "Remaining ${ChallengeCalendar.formatInr(goalItem.remainingAmount)}"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(100.0, 500.0, 1000.0).forEach { chipAmt ->
                QuickAmountChip(
                    label = "+₹${chipAmt.toInt()}",
                    accentColor = wealthColors.primaryBlue,
                    backgroundColor = wealthColors.primaryBlueSoft,
                    onClick = { onAddContribution(chipAmt) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_${goalItem.goal.id}_chip_${chipAmt.toInt()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customAmountText,
                onValueChange = { v -> customAmountText = v.filter { it.isDigit() || it == '.' }.take(10) },
                placeholder = { Text("Custom ₹") },
                prefix = { Text("₹") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = wealthColors.primaryBlue,
                    unfocusedBorderColor = wealthColors.hairline
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("goal_${goalItem.goal.id}_input")
            )
            Button(
                onClick = {
                    val amt = customAmountText.toDoubleOrNull()
                    if (amt != null && amt > 0.0) {
                        onAddContribution(amt)
                        customAmountText = ""
                        focusManager.clearFocus()
                    }
                },
                enabled = (customAmountText.toDoubleOrNull() ?: 0.0) > 0.0,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("goal_${goalItem.goal.id}_add_button")
            ) {
                Text("Add")
            }
        }

        if (goalItem.contributions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showLog = !showLog }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "History (${goalItem.contributions.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (showLog) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showLog) "Hide" else "Show",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = showLog) {
                Column {
                    goalItem.contributions.forEachIndexed { idx, contrib ->
                        if (idx > 0) HorizontalDivider(color = wealthColors.hairline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ChallengeCalendar.formatShortTimestamp(contrib.timestamp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "+${ChallengeCalendar.formatInr(contrib.amount)}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accentColor
                            )
                            IconButton(
                                onClick = { onDeleteContribution(contrib.id) },
                                modifier = Modifier.testTag("delete_contrib_${contrib.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete contribution",
                                    tint = wealthColors.rose,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun goalIconForKey(key: String): ImageVector = when (key) {
    "shield" -> Icons.Rounded.Shield
    "flight" -> Icons.Rounded.Flight
    "home" -> Icons.Rounded.Home
    "laptop" -> Icons.Rounded.LaptopMac
    "school" -> Icons.Rounded.School
    else -> Icons.Rounded.Savings
}

@Composable
private fun AddCustomGoalDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Double, String, String) -> Unit
) {
    val wealthColors = LocalWealthColors.current
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("savings") }
    val iconOptions = listOf("savings", "home", "flight", "laptop", "school", "shield")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text("Goal Name") },
                    placeholder = { Text("e.g., Laptop Fund") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_goal_name_input")
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { v -> target = v.filter { it.isDigit() }.take(9) },
                    label = { Text("Target (₹)") },
                    prefix = { Text("₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_goal_target_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    iconOptions.forEach { key ->
                        val isSelected = selectedIcon == key
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedIcon = key },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) wealthColors.primaryBlueSoft else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = goalIconForKey(key),
                                    contentDescription = key,
                                    tint = if (isSelected) wealthColors.primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val validTarget = target.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onCreate(name.trim(), validTarget, "blue", selectedIcon) },
                enabled = name.isNotBlank() && validTarget > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = wealthColors.primaryBlue),
                modifier = Modifier.testTag("create_goal_confirm_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
