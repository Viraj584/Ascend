package com.ascend.workout.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.RoutineWithExercises
import com.ascend.workout.data.repository.RoutineExerciseInput
import com.ascend.workout.domain.model.RoutineSource
import com.ascend.workout.ui.components.AscendCard
import com.ascend.workout.ui.components.PillBadge
import com.ascend.workout.ui.viewmodel.RoutinesViewModel
import kotlinx.coroutines.flow.StateFlow

private data class DraftRoutineRow(
    val rowId: String = java.util.UUID.randomUUID().toString(),
    val exercise: ExerciseEntity,
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val restSeconds: Int,
    val supersetGroup: Int? = null
)

private fun supersetLabel(group: Int?): String? = when (group) {
    1 -> "SS A"
    2 -> "SS B"
    3 -> "SS C"
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    viewModel: RoutinesViewModel,
    onStartWorkoutFromRoutine: (Long) -> Unit,
    onOpenAiWizard: () -> Unit
) {
    val routines by viewModel.routines.collectAsStateWithLifecycle()

    var editingRoutine by remember { mutableStateOf<RoutineWithExercises?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    if (showEditor) {
        RoutineEditorDialog(
            initial = editingRoutine,
            allExercises = viewModel.exercises,
            onDismiss = {
                showEditor = false
                editingRoutine = null
            },
            onSave = { name, splitTag, description, items ->
                viewModel.saveRoutine(
                    routineId = editingRoutine?.routine?.id,
                    name = name,
                    description = description,
                    splitTag = splitTag,
                    items = items
                )
                showEditor = false
                editingRoutine = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Routines",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${routines.size} workout templates",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onOpenAiWizard) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI")
                    }
                    Button(
                        onClick = {
                            editingRoutine = null
                            showEditor = true
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
        }

        items(
            items = routines,
            key = { it.routine.id },
            contentType = { "routine_card" }
        ) { rw ->
            val ordered = remember(rw.exercises) { rw.exercises.sortedBy { it.routineExercise.orderIndex } }
            val sourceLabel = when (rw.routine.source) {
                RoutineSource.AI_JSON -> "AI Plan"
                RoutineSource.PRESET -> "Preset"
                RoutineSource.MANUAL -> "Custom"
            }
            AscendCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillBadge(
                            text = rw.routine.splitTag,
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        PillBadge(
                            text = sourceLabel,
                            backgroundColor = if (rw.routine.source == RoutineSource.AI_JSON) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (rw.routine.source == RoutineSource.AI_JSON) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Row {
                        IconButton(onClick = {
                            editingRoutine = rw
                            showEditor = true
                        }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.duplicateRoutine(rw) }) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Duplicate",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteRoutine(rw.routine.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Text(
                    text = rw.routine.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (rw.routine.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = rw.routine.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))
                ordered.forEach { item ->
                    val ss = supersetLabel(item.routineExercise.supersetGroup)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (ss != null) {
                            PillBadge(
                                text = ss,
                                backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = item.exercise.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${item.routineExercise.targetSets} × ${item.routineExercise.targetRepMin}-${item.routineExercise.targetRepMax}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = { onStartWorkoutFromRoutine(rw.routine.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Start Workout", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineEditorDialog(
    initial: RoutineWithExercises?,
    allExercises: StateFlow<List<ExerciseEntity>>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<RoutineExerciseInput>) -> Unit
) {
    var name by remember { mutableStateOf(initial?.routine?.name ?: "") }
    var splitTag by remember { mutableStateOf(initial?.routine?.splitTag ?: "Custom") }
    var description by remember { mutableStateOf(initial?.routine?.description ?: "") }
    val rows = remember {
        mutableStateListOf<DraftRoutineRow>().apply {
            initial?.exercises?.sortedBy { it.routineExercise.orderIndex }?.forEach { item ->
                add(
                    DraftRoutineRow(
                        exercise = item.exercise,
                        sets = item.routineExercise.targetSets,
                        repMin = item.routineExercise.targetRepMin,
                        repMax = item.routineExercise.targetRepMax,
                        restSeconds = item.routineExercise.restSeconds,
                        supersetGroup = item.routineExercise.supersetGroup
                    )
                )
            }
        }
    }
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            ExercisePickerSheetContent(
                exercises = allExercises.collectAsStateWithLifecycle().value,
                onSelect = { ex ->
                    rows.add(
                        DraftRoutineRow(
                            exercise = ex,
                            sets = 3,
                            repMin = 8,
                            repMax = 12,
                            restSeconds = ex.defaultRestSeconds
                        )
                    )
                    showPicker = false
                }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(if (initial == null) "New Routine" else "Edit Routine") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "name", contentType = "name") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Routine Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item(key = "split", contentType = "split") {
                    OutlinedTextField(
                        value = splitTag,
                        onValueChange = { splitTag = it },
                        label = { Text("Split Tag (e.g. PPL, Upper/Lower)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item(key = "description", contentType = "description") {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(
                    count = rows.size,
                    key = { index -> rows[index].rowId },
                    contentType = { "routine_editor_row" }
                ) { index ->
                    val row = rows[index]
                    AscendCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                row.exercise.name,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                if (index > 0) {
                                    IconButton(
                                        onClick = {
                                            val item = rows.removeAt(index)
                                            rows.add(index - 1, item)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (index < rows.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val item = rows.removeAt(index)
                                            rows.add(index + 1, item)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { rows.removeAt(index) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = row.sets.toString(),
                                onValueChange = { v ->
                                    rows[index] = row.copy(sets = v.toIntOrNull()?.coerceIn(1, 20) ?: row.sets)
                                },
                                label = { Text("Sets") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = row.repMin.toString(),
                                onValueChange = { v ->
                                    rows[index] = row.copy(repMin = v.toIntOrNull()?.coerceIn(1, 100) ?: row.repMin)
                                },
                                label = { Text("Min") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = row.repMax.toString(),
                                onValueChange = { v ->
                                    rows[index] = row.copy(repMax = v.toIntOrNull()?.coerceIn(1, 100) ?: row.repMax)
                                },
                                label = { Text("Max") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = row.restSeconds.toString(),
                                onValueChange = { v ->
                                    rows[index] = row.copy(restSeconds = v.toIntOrNull()?.coerceIn(15, 600) ?: row.restSeconds)
                                },
                                label = { Text("Rest(s)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Superset:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            listOf<Int?>(null, 1, 2, 3).forEach { group ->
                                FilterChip(
                                    selected = row.supersetGroup == group,
                                    onClick = { rows[index] = row.copy(supersetGroup = group) },
                                    label = { Text(supersetLabel(group) ?: "None") }
                                )
                            }
                        }
                    }
                }
                item(key = "add_exercise", contentType = "add_exercise") {
                    OutlinedButton(
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Exercise")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && rows.isNotEmpty(),
                onClick = {
                    onSave(
                        name,
                        splitTag,
                        description,
                        rows.map {
                            RoutineExerciseInput(
                                exerciseId = it.exercise.id,
                                targetSets = it.sets,
                                targetRepMin = it.repMin,
                                targetRepMax = maxOf(it.repMin, it.repMax),
                                restSeconds = it.restSeconds,
                                supersetGroup = it.supersetGroup
                            )
                        }
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
