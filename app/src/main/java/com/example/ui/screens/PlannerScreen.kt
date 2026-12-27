package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.WealthUiState
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.QuickAmountChip
import com.example.ui.components.WealthCard
import com.example.ui.theme.LocalWealthColors
import com.example.util.ChallengeCalendar
import kotlin.math.roundToInt

private enum class PlannerMode(val label: String, val testTag: String) {
    HOME_WEALTH("Home Wealth", "planner_mode_home"),
    MUTUAL_FUND("Mutual Fund", "planner_mode_mf")
}

@Composable
fun PlannerScreen(
    uiState: WealthUiState,
    notificationsActive: Boolean,
    onOpenNotifications: () -> Unit,
    onUpdateIncome: (Double) -> Unit,
    onUpdateProjection: (Int, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val wealthColors = LocalWealthColors.current
    val haptics = LocalHapticFeedback.current
    val snapshot = uiState.snapshot
    val settings = snapshot.settings

    var selectedModeIndex by remember { mutableIntStateOf(0) }
    val selectedMode = PlannerMode.entries[selectedModeIndex]

    // Shared projection horizon
    var daysText by remember { mutableStateOf(settings.projectionDays.toString()) }
    var wealthRateText by remember {
        mutableStateOf(formatCleanRate(settings.projectionAnnualRate))
    }
    var mfRateText by remember { mutableStateOf("12") }
    var incomeText by remember { mutableStateOf(settings.monthlyIncome.roundToInt().toString()) }

    // Live pace defaults derived from real user records
    val liveGridDailyAvg = snapshot.averageDailyGridSaving
    val mfDistinctDays = remember(snapshot.mutualFundEntries) {
        snapshot.mutualFundEntries
            .map { ChallengeCalendar.localDayEpoch(it.timestamp) }
            .distinct()
            .size
            .coerceAtLeast(1)
    }
    val liveMfDailyPace = if (snapshot.mutualFundEntries.isNotEmpty()) {
        snapshot.mutualFundTotal / mfDistinctDays.toDouble()
    } else {
        0.0
    }

    var customWealthDailyText by remember(liveGridDailyAvg.roundToInt()) {
        mutableStateOf(liveGridDailyAvg.roundToInt().toString())
    }
    var customMfDailyText by remember(liveMfDailyPace.roundToInt()) {
        mutableStateOf(liveMfDailyPace.roundToInt().toString())
    }

    LaunchedEffect(settings.projectionDays) {
        if (daysText.toIntOrNull() != settings.projectionDays) {
            daysText = settings.projectionDays.toString()
        }
    }
    LaunchedEffect(settings.monthlyIncome) {
        if (incomeText.toDoubleOrNull()?.roundToInt() != settings.monthlyIncome.roundToInt()) {
            incomeText = settings.monthlyIncome.roundToInt().toString()
        }
    }

    val activeDays = (daysText.toIntOrNull() ?: settings.projectionDays).coerceIn(1, 20000)
    val activeIncome = (incomeText.toDoubleOrNull() ?: settings.monthlyIncome).coerceAtLeast(0.0)

    val activeRate = if (selectedMode == PlannerMode.HOME_WEALTH) {
        (wealthRateText.toDoubleOrNull() ?: settings.projectionAnnualRate).coerceIn(0.0, 50.0)
    } else {
        (mfRateText.toDoubleOrNull() ?: 12.0).coerceIn(0.0, 50.0)
    }

    val activeStartBalance = if (selectedMode == PlannerMode.HOME_WEALTH) {
        snapshot.totalNetWealth
    } else {
        snapshot.mutualFundTotal
    }
    val activeDailyAdd = if (selectedMode == PlannerMode.HOME_WEALTH) {
        (customWealthDailyText.toDoubleOrNull() ?: liveGridDailyAvg).coerceAtLeast(0.0)
    } else {
        (customMfDailyText.toDoubleOrNull() ?: liveMfDailyPace).coerceAtLeast(0.0)
    }

    val liveProjection = remember(activeStartBalance, activeDailyAdd, activeDays, activeRate) {
        ChallengeCalendar.calculateLiveProjection(
            startingBalance = activeStartBalance,
            dailyAddition = activeDailyAdd,
            days = activeDays,
            annualRatePercent = activeRate
        )
    }
    val growthPoints = remember(activeStartBalance, activeDailyAdd, activeDays, activeRate) {
        ChallengeCalendar.buildLiveGrowthCurvePoints(
            startingBalance = activeStartBalance,
            dailyAddition = activeDailyAdd,
            days = activeDays,
            annualRatePercent = activeRate
        )
    }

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
            // Minimal Header with Bell Icon Only
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Planner",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (selectedMode == PlannerMode.HOME_WEALTH) {
                                "Based on your live Home wealth"
                            } else {
                                "Based on your live Mutual Fund"
                            },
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

            // 2-Button Segmented Control: Home Wealth | Mutual Fund
            item {
                PlannerModeSwitcher(
                    selectedIndex = selectedModeIndex,
                    onSelect = { idx ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedModeIndex = idx
                    }
                )
            }

            // Live Current Balance Summary Card
            item {
                WealthCard {
                    if (selectedMode == PlannerMode.HOME_WEALTH) {
                        Text(
                            text = "Current Total Net Wealth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ChallengeCalendar.formatInr(snapshot.totalNetWealth),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = wealthColors.primaryBlue,
                            modifier = Modifier.testTag("planner_live_wealth_value")
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        val total = snapshot.totalNetWealth
                        if (total > 0.0) {
                            val gFrac = (snapshot.gridSaved / total).toFloat().coerceAtLeast(0.02f)
                            val mFrac = (snapshot.mutualFundTotal / total).toFloat().coerceAtLeast(
                                if (snapshot.mutualFundTotal > 0.0) 0.02f else 0f
                            )
                            val sFrac = (snapshot.goalsTotal / total).toFloat().coerceAtLeast(
                                if (snapshot.goalsTotal > 0.0) 0.02f else 0f
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            ) {
                                if (snapshot.gridSaved > 0.0) {
                                    Box(modifier = Modifier.weight(gFrac).fillMaxSize().background(wealthColors.primaryBlue))
                                }
                                if (snapshot.mutualFundTotal > 0.0) {
                                    Box(modifier = Modifier.weight(mFrac).fillMaxSize().background(wealthColors.indigo))
                                }
                                if (snapshot.goalsTotal > 0.0) {
                                    Box(modifier = Modifier.weight(sFrac).fillMaxSize().background(wealthColors.success))
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BreakdownItem("Grid", snapshot.gridSaved, wealthColors.primaryBlue)
                            BreakdownItem("Mutual Fund", snapshot.mutualFundTotal, wealthColors.indigo)
                            BreakdownItem("Goals", snapshot.goalsTotal, wealthColors.success)
                        }
                    } else {
                        Text(
                            text = "Current Mutual Fund",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ChallengeCalendar.formatInr(snapshot.mutualFundTotal),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = wealthColors.primaryBlue,
                            modifier = Modifier.testTag("planner_live_mf_value")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val avgEntry = if (snapshot.mutualFundEntries.isEmpty()) {
                            0.0
                        } else {
                            snapshot.mutualFundTotal / snapshot.mutualFundEntries.size.toDouble()
                        }
                        Text(
                            text = if (snapshot.mutualFundEntries.isEmpty()) {
                                "No SIP entries yet. Add one in Goals & MF."
                            } else {
                                "${snapshot.mutualFundEntries.size} entries · Avg ${ChallengeCalendar.formatInr(avgEntry)}/entry"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live Projection Calculator & Chart Card
            item {
                WealthCard {
                    Text(
                        text = if (selectedMode == PlannerMode.HOME_WEALTH) {
                            "Wealth Growth Forecast"
                        } else {
                            "Mutual Fund Growth Forecast"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { v ->
                                val clean = v.filter { it.isDigit() }.take(5)
                                daysText = clean
                                clean.toIntOrNull()?.let { d ->
                                    if (d in 1..20000) onUpdateProjection(d, settings.projectionAnnualRate)
                                }
                            },
                            label = { Text("Days") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = wealthColors.primaryBlue,
                                unfocusedBorderColor = wealthColors.hairline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("planner_days_input")
                        )
                        OutlinedTextField(
                            value = if (selectedMode == PlannerMode.HOME_WEALTH) wealthRateText else mfRateText,
                            onValueChange = { v ->
                                val clean = v.filter { it.isDigit() || it == '.' }.take(5)
                                if (selectedMode == PlannerMode.HOME_WEALTH) {
                                    wealthRateText = clean
                                    clean.toDoubleOrNull()?.let { r ->
                                        if (r in 0.0..50.0) onUpdateProjection(activeDays, r)
                                    }
                                } else {
                                    mfRateText = clean
                                }
                            },
                            label = { Text("Return %") },
                            suffix = { Text("%") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = wealthColors.primaryBlue,
                                unfocusedBorderColor = wealthColors.hairline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("planner_rate_input")
                        )
                        OutlinedTextField(
                            value = if (selectedMode == PlannerMode.HOME_WEALTH) customWealthDailyText else customMfDailyText,
                            onValueChange = { v ->
                                val clean = v.filter { it.isDigit() || it == '.' }.take(7)
                                if (selectedMode == PlannerMode.HOME_WEALTH) {
                                    customWealthDailyText = clean
                                } else {
                                    customMfDailyText = clean
                                }
                            },
                            label = { Text("₹/day") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = wealthColors.primaryBlue,
                                unfocusedBorderColor = wealthColors.hairline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("planner_daily_input")
                        )
                    }

                    if (selectedMode == PlannerMode.MUTUAL_FUND) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("8", "12", "15").forEach { ratePreset ->
                                QuickAmountChip(
                                    label = "$ratePreset%",
                                    accentColor = wealthColors.primaryBlue,
                                    backgroundColor = wealthColors.primaryBlueSoft,
                                    onClick = { mfRateText = ratePreset },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Big Projected Value
                    Text(
                        text = "Projected value after ${liveProjection.days} days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ChallengeCalendar.formatInr(liveProjection.projectedTotal),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = wealthColors.primaryBlue,
                        modifier = Modifier.testTag("planner_projected_total")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = wealthColors.hairline)
                    Spacer(modifier = Modifier.height(10.dp))

                    SummaryValueRow("Current Balance", liveProjection.startingBalance, MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(6.dp))
                    SummaryValueRow("Future Additions", liveProjection.futureAdditions, MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(6.dp))
                    SummaryValueRow("Estimated Returns", liveProjection.estimatedReturns, wealthColors.success)

                    Spacer(modifier = Modifier.height(14.dp))

                    GrowthCurveChart(
                        points = growthPoints,
                        projectedColor = wealthColors.primaryBlue,
                        principalColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        gridColor = wealthColors.hairline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendDot(wealthColors.primaryBlue, "Projected Value")
                        LegendDot(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), "Invested Only")
                    }
                }
            }

            // 60 / 20 / 20 Budget Card (shown on Home Wealth mode)
            if (selectedMode == PlannerMode.HOME_WEALTH) {
                item {
                    WealthCard {
                        Text(
                            text = "60 / 20 / 20 Budget",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = incomeText,
                            onValueChange = { v ->
                                val clean = v.filter { it.isDigit() }.take(9)
                                incomeText = clean
                                clean.toDoubleOrNull()?.let { inc -> onUpdateIncome(inc) }
                            },
                            label = { Text("Monthly Income (₹)") },
                            prefix = { Text("₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = wealthColors.primaryBlue,
                                unfocusedBorderColor = wealthColors.hairline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_income_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(25000.0 to "₹25k", 50000.0 to "₹50k", 100000.0 to "₹1L").forEach { (amt, lbl) ->
                                QuickAmountChip(
                                    label = lbl,
                                    accentColor = wealthColors.primaryBlue,
                                    backgroundColor = wealthColors.primaryBlueSoft,
                                    onClick = {
                                        incomeText = amt.roundToInt().toString()
                                        onUpdateIncome(amt)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            Box(modifier = Modifier.weight(0.6f).fillMaxSize().background(wealthColors.primaryBlue))
                            Box(modifier = Modifier.weight(0.2f).fillMaxSize().background(wealthColors.indigo))
                            Box(modifier = Modifier.weight(0.2f).fillMaxSize().background(wealthColors.success))
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BudgetRow("Needs · 60%", activeIncome * 0.60, wealthColors.primaryBlue)
                            BudgetRow("Wants · 20%", activeIncome * 0.20, wealthColors.indigo)
                            BudgetRow("Savings · 20%", activeIncome * 0.20, wealthColors.success)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerModeSwitcher(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val wealthColors = LocalWealthColors.current
    val modes = PlannerMode.entries

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, wealthColors.hairline, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / modes.size
        val offsetX by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "planner_mode_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = offsetX)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(wealthColors.primaryBlue)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            modes.forEachIndexed { idx, mode ->
                val isSelected = idx == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "planner_mode_text"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .testTag(mode.testTag)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(idx) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownItem(label: String, amount: Double, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = ChallengeCalendar.formatInr(amount),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SummaryValueRow(label: String, amount: Double, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = ChallengeCalendar.formatInr(amount),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}

@Composable
private fun BudgetRow(title: String, amount: Double, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = ChallengeCalendar.formatInr(amount),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GrowthCurveChart(
    points: List<Triple<Float, Double, Double>>,
    projectedColor: Color,
    principalColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val pad = 8f
        val plotH = h - pad * 2

        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = pad + (1f - frac) * plotH
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.2f
            )
        }

        val maxVal = points.maxOf { maxOf(it.second, it.third) }.coerceAtLeast(1.0)

        fun buildCurve(selector: (Triple<Float, Double, Double>) -> Double): Path {
            return Path().apply {
                points.forEachIndexed { idx, p ->
                    val x = p.first * w
                    val y = pad + (1f - (selector(p) / maxVal).toFloat()) * plotH
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
        }

        val projPath = buildCurve { it.second }
        val prinPath = buildCurve { it.third }

        val projFill = Path().apply {
            addPath(projPath)
            lineTo(w, h - pad)
            lineTo(0f, h - pad)
            close()
        }
        drawPath(
            path = projFill,
            brush = Brush.verticalGradient(
                colors = listOf(projectedColor.copy(alpha = 0.16f), Color.Transparent),
                startY = pad,
                endY = h - pad
            )
        )
        drawPath(prinPath, color = principalColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(projPath, color = projectedColor, style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun formatCleanRate(rate: Double): String {
    return if (rate % 1.0 == 0.0) rate.toInt().toString() else rate.toString()
}
