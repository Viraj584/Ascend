package com.ascend.workout.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.MuscleGroup
import com.ascend.workout.domain.util.WorkoutMath
import com.ascend.workout.ui.components.AscendCard
import com.ascend.workout.ui.components.PillBadge
import com.ascend.workout.ui.components.StatTile
import com.ascend.workout.ui.components.TrendLineChart
import com.ascend.workout.ui.viewmodel.ProgressAndLibraryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(viewModel: ProgressAndLibraryViewModel) {
    val exercises by viewModel.filteredExercises.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val muscleFilter by viewModel.muscleFilter.collectAsStateWithLifecycle()
    val equipmentFilter by viewModel.equipmentFilter.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedStats by viewModel.selectedExerciseStats.collectAsStateWithLifecycle()

    var inspectedExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CreateCustomExerciseDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, muscle, equip, instructions, rest ->
                viewModel.createCustomExercise(name, muscle, equip, instructions, rest)
                showCreateDialog = false
            }
        )
    }

    inspectedExercise?.let { ex ->
        ModalBottomSheet(
            onDismissRequest = {
                inspectedExercise = null
                viewModel.selectExerciseForStats(null)
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            ex.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "${ex.muscleGroup.displayName} • ${ex.equipment.displayName} • ${ex.defaultRestSeconds}s default rest",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ex.isCustom) {
                        IconButton(onClick = {
                            viewModel.deleteCustomExercise(ex)
                            inspectedExercise = null
                            viewModel.selectExerciseForStats(null)
                        }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (ex.instructions.isNotBlank()) {
                    AscendCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            "Form Cues",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(ex.instructions, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Best Weight",
                        value = WorkoutMath.formatWeight(selectedStats.bestWeightKg, settings.weightUnit),
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Est. 1RM",
                        value = WorkoutMath.formatWeight(selectedStats.bestEstimated1RmKg, settings.weightUnit),
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    "Estimated 1RM Progression (${settings.weightUnit.label})",
                    style = MaterialTheme.typography.titleMedium
                )
                TrendLineChart(
                    points = selectedStats.trendPoints,
                    unitSuffix = " ${settings.weightUnit.label}"
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Exercises",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${exercises.size} movements",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom")
                }
            }
        }

        item {
            TextField(
                value = searchQuery,
                onValueChange = viewModel::setSearchQuery,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search exercises or muscles...") },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MuscleGroup.entries.forEach { muscle ->
                    FilterChip(
                        selected = muscleFilter == muscle,
                        onClick = { viewModel.setMuscleFilter(muscle) },
                        label = { Text(muscle.displayName) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Equipment.entries.forEach { equip ->
                    FilterChip(
                        selected = equipmentFilter == equip,
                        onClick = { viewModel.setEquipmentFilter(equip) },
                        label = { Text(equip.displayName) }
                    )
                }
            }
        }

        items(
            items = exercises,
            key = { it.id },
            contentType = { "exercise_item" }
        ) { ex ->
            AscendCard(
                modifier = Modifier.clickable {
                    viewModel.selectExerciseForStats(ex.id)
                    inspectedExercise = ex
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ex.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillBadge(
                                text = ex.muscleGroup.displayName,
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            PillBadge(text = ex.equipment.displayName)
                            if (ex.isCustom) {
                                PillBadge(
                                    text = "Custom",
                                    backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    Text(
                        text = "${ex.defaultRestSeconds}s",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateCustomExerciseDialog(
    onDismiss: () -> Unit,
    onCreate: (String, MuscleGroup, Equipment, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf(MuscleGroup.CHEST) }
    var equipment by remember { mutableStateOf(Equipment.DUMBBELL) }
    var instructions by remember { mutableStateOf("") }
    var restText by remember { mutableStateOf("90") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Create Custom Exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Muscle Group",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MuscleGroup.entries.forEach { m ->
                        FilterChip(
                            selected = muscle == m,
                            onClick = { muscle = m },
                            label = { Text(m.displayName) }
                        )
                    }
                }
                Text(
                    "Equipment",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Equipment.entries.forEach { e ->
                        FilterChip(
                            selected = equipment == e,
                            onClick = { equipment = e },
                            label = { Text(e.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = restText,
                    onValueChange = { restText = it.filter(Char::isDigit) },
                    label = { Text("Default Rest (seconds)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Form Cues (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(
                        name,
                        muscle,
                        equipment,
                        instructions,
                        restText.toIntOrNull() ?: 90
                    )
                }
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
