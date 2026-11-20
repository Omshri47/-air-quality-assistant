package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.AirQualityState
import com.example.data.model.BudgetTier
import com.example.data.model.CheckInCategory
import com.example.data.model.DailyCheckIn
import com.example.data.model.FiltrationAccess
import com.example.data.model.HouseholdProfile
import com.example.data.model.HousingType
import com.example.data.model.MobilityMode
import com.example.data.model.PersonalizedRecommendation
import com.example.data.model.SensitivityGroup
import com.example.data.model.UiState
import com.example.ui.components.AqiStatusHeroCard
import com.example.ui.components.ImpactBreakdownBlock
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.viewmodel.DailyPlanUiState

@Composable
fun TodayScreen(
    profile: HouseholdProfile,
    airQualityState: AirQualityState,
    dailyPlanState: DailyPlanUiState,
    checkInsState: UiState<List<DailyCheckIn>>,
    onChangeCityClick: () -> Unit,
    onRefreshAqiClick: () -> Unit,
    onGeneratePlanClick: () -> Unit,
    onSaveRecommendation: (PersonalizedRecommendation) -> Unit,
    onAddCustomCheckIn: (String, CheckInCategory, String, String) -> Unit,
    onToggleCheckIn: (DailyCheckIn) -> Unit,
    onDeleteCheckIn: (String) -> Unit,
    onOpenAssistantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val sensitiveLabels = remember(profile.sensitivityGroups) {
        profile.sensitivityGroups.mapNotNull { SensitivityGroup.fromRaw(it)?.label }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AqiStatusHeroCard(
                    cityName = profile.cityName,
                    airQualityState = airQualityState,
                    onChangeCityClick = onChangeCityClick,
                    onRefreshClick = onRefreshAqiClick
                )

                MedicalSafetyBanner(sensitiveGroupLabels = sensitiveLabels)

                // Household Context Summary Pill Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Tailored to Your Household",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${HousingType.fromRaw(profile.housingType).label} · " +
                                "${FiltrationAccess.fromRaw(profile.filtrationAccess).label} · " +
                                "${MobilityMode.fromRaw(profile.mobilityMode).label} · " +
                                BudgetTier.fromRaw(profile.budgetTier).label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // AI Personalized Daily Plan Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Daily Smog Plan",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Prioritized indoor, commute & energy steps for today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onGeneratePlanClick,
                                enabled = dailyPlanState !is DailyPlanUiState.Loading,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("generate_daily_plan_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (dailyPlanState is DailyPlanUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Planning...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (dailyPlanState is DailyPlanUiState.Ready) "Refresh Plan"
                                        else "Build Today's Plan"
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenAssistantClick,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_assistant_shortcut"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Ask AI")
                            }
                        }

                        when (dailyPlanState) {
                            DailyPlanUiState.Idle -> {
                                Text(
                                    text = "Tap \"Build Today's Plan\" to generate 4 personalized steps separating personal exposure protection from household emissions—matched to your budget and housing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            DailyPlanUiState.Loading -> {
                                Text(
                                    text = "Analyzing current air conditions and your household profile...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            is DailyPlanUiState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = dailyPlanState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            is DailyPlanUiState.Ready -> {
                                if (dailyPlanState.briefing.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = dailyPlanState.briefing,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    dailyPlanState.recommendations.forEach { rec ->
                                        RecommendationCard(
                                            rec = rec,
                                            onSaveClick = { onSaveRecommendation(rec) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Household Checklist Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Household Check-Ins",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Saved routines & smog actions synced to your account",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_custom_checkin_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add custom check-in",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        when (checkInsState) {
            UiState.Loading -> {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                }
            }

            is UiState.Error -> {
                item {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                        )
                    ) {
                        Text(
                            text = checkInsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val items = checkInsState.data
                if (items.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No saved actions yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Build Today's Plan above, pick an item from the Indoor & Swaps guide, or tap Add to track your family's clean-air habits.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(items, key = { it.id }) { item ->
                        CheckInRowCard(
                            checkIn = item,
                            onToggle = { onToggleCheckIn(item) },
                            onDelete = { onDeleteCheckIn(item.id) },
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        AddCustomCheckInDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, cat, exp, emis ->
                onAddCustomCheckIn(title, cat, exp, emis)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RecommendationCard(
    rec: PersonalizedRecommendation,
    onSaveClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rec.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = rec.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onSaveClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = "Save action to checklist",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (rec.whyItFits.isNotBlank()) {
                Text(
                    text = rec.whyItFits,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ImpactBreakdownBlock(
                personalExposure = rec.personalExposureImpact,
                emissionsImpact = rec.householdEmissionsImpact,
                certaintyLabel = rec.evidenceLevel,
                tradeOff = rec.costAndConvenience
            )
        }
    }
}

@Composable
private fun CheckInRowCard(
    checkIn: DailyCheckIn,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (checkIn.completed) Icons.Filled.CheckCircle
                    else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (checkIn.completed) "Mark incomplete" else "Mark completed",
                    tint = if (checkIn.completed) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.outline
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CheckInCategory.fromRaw(checkIn.category).label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (checkIn.aqiAvailable && checkIn.aqiAtCheckIn >= 0) {
                            "${checkIn.dateLabel} · AQI ${checkIn.aqiAtCheckIn}"
                        } else {
                            "${checkIn.dateLabel} · AQI N/A"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = checkIn.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (checkIn.completed) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (checkIn.completed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Exposure: ${checkIn.exposureBenefit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Emissions: ${checkIn.emissionsBenefit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete check-in",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddCustomCheckInDialog(
    onDismiss: () -> Unit,
    onSave: (String, CheckInCategory, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CheckInCategory.INDOOR) }
    var exposure by remember { mutableStateOf("Estimated personal exposure reduction") }
    var emissions by remember { mutableStateOf("Lower household emissions (Qualitative)") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Household Action") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 140) title = it },
                    label = { Text("Action (e.g., Combine errands into 1 trip)") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_checkin_title_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CheckInCategory.entries.take(2).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CheckInCategory.entries.drop(2).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = exposure,
                    onValueChange = { if (it.length <= 120) exposure = it },
                    label = { Text("Personal exposure effect") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emissions,
                    onValueChange = { if (it.length <= 120) emissions = it },
                    label = { Text("Emissions effect") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, exposure, emissions) },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_custom_checkin_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
