package com.ascend.workout.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.workout.domain.ai.AiParseResult
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.ui.components.AscendCard
import com.ascend.workout.ui.components.PillBadge
import com.ascend.workout.ui.viewmodel.RoutinesViewModel

private val AI_GOALS = listOf(
    "Hypertrophy (Muscle Growth)",
    "Strength",
    "Powerbuilding",
    "Fat Loss & Conditioning",
    "General Fitness"
)
private val AI_LEVELS = listOf("Beginner", "Intermediate", "Advanced")
private val AI_DURATIONS = listOf(30, 45, 60, 75, 90)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiRoutineScreen(
    viewModel: RoutinesViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val aiConfig by viewModel.aiConfig.collectAsStateWithLifecycle()
    val generatedPrompt by viewModel.generatedPrompt.collectAsStateWithLifecycle()
    val rawJsonInput by viewModel.rawJsonInput.collectAsStateWithLifecycle()
    val parseResult by viewModel.parseResult.collectAsStateWithLifecycle()

    var showPromptPreview by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("AI Routine Builder") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Step 1: Guided Prompt Builder
            item(key = "configuration", contentType = "configuration") {
                AscendCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PillBadge(
                            text = "STEP 1",
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Configure Your Split", style = MaterialTheme.typography.titleMedium)
                    }
                    if (aiConfig.physiqueSummary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Pre-filled from profile • ${aiConfig.physiqueSummary}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    Text("Goal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AI_GOALS.forEach { goal ->
                            FilterChip(
                                selected = aiConfig.goal == goal,
                                onClick = { viewModel.updateAiGoal(goal) },
                                label = { Text(goal) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Experience", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AI_LEVELS.forEach { lvl ->
                            FilterChip(
                                selected = aiConfig.experience == lvl,
                                onClick = { viewModel.updateAiExperience(lvl) },
                                label = { Text(lvl) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Days / Week", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (2..6).forEach { days ->
                            FilterChip(
                                selected = aiConfig.daysPerWeek == days,
                                onClick = { viewModel.updateAiDays(days) },
                                label = { Text("$days days") }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Session Duration", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AI_DURATIONS.forEach { mins ->
                            FilterChip(
                                selected = aiConfig.sessionMinutes == mins,
                                onClick = { viewModel.updateAiDuration(mins) },
                                label = { Text("${mins}m") }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Available Equipment", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Equipment.entries.filter { it != Equipment.OTHER }.forEach { eq ->
                            FilterChip(
                                selected = eq in aiConfig.availableEquipment,
                                onClick = { viewModel.toggleAiEquipment(eq) },
                                label = { Text(eq.displayName) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = aiConfig.focusAndNotes,
                        onValueChange = viewModel::updateAiNotes,
                        label = { Text("Focus muscles, injuries, or notes (optional)") },
                        placeholder = { Text("e.g. Prioritize upper chest & rear delts, avoid heavy barbell squats") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Include 4-Week Training History", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Embeds recent volume, top sets & average RPE for deload or mesocycle tuning.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = aiConfig.includeHistorySummary,
                            onCheckedChange = viewModel::toggleAiIncludeHistory
                        )
                    }
                }
            }

            // Step 2: Copy Prompt
            item(key = "prompt", contentType = "prompt") {
                AscendCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PillBadge(
                            text = "STEP 2",
                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Prompt & Ask Any AI", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Includes your Ascend exercise catalog and strict JSON schema so ChatGPT, Claude, Gemini, or local models return ready-to-import routines.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                copyToClipboard(context, "Ascend AI Routine Prompt", generatedPrompt)
                                copiedBanner = true
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Copy Prompt")
                        }
                        OutlinedButton(
                            onClick = { showPromptPreview = !showPromptPreview }
                        ) {
                            Text(if (showPromptPreview) "Hide" else "Preview")
                        }
                    }
                    if (copiedBanner) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Prompt copied! Ask your AI model, copy its JSON reply, and paste it in Step 3.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (showPromptPreview) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = generatedPrompt,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp)
                        )
                    }
                }
            }

            // Step 3: Paste JSON & Validate
            item(key = "json_input", contentType = "json_input") {
                AscendCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PillBadge(
                            text = "STEP 3",
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Paste AI JSON Response", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val pasted = readFromClipboard(context)
                                if (pasted != null) {
                                    viewModel.parseJsonInput(pasted)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Paste & Parse")
                        }
                        Button(
                            onClick = { viewModel.parseJsonInput() },
                            enabled = rawJsonInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Validate JSON")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rawJsonInput,
                        onValueChange = viewModel::updateRawJsonInput,
                        label = { Text("JSON Response") },
                        placeholder = { Text("{ \"schemaVersion\": 1, \"routines\": [ ... ] }") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            }

            // Parsed Output Preview or Error
            when (val result = parseResult) {
                is AiParseResult.Error -> {
                    item(key = "parse_error", contentType = "parse_error") {
                        AscendCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            borderColor = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                "Could Not Parse JSON",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(result.message, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
                is AiParseResult.Success -> {
                    if (result.warnings.isNotEmpty()) {
                        item(key = "warnings", contentType = "warnings") {
                            AscendCard(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                borderColor = MaterialTheme.colorScheme.tertiary
                            ) {
                                result.warnings.forEach { warn ->
                                    Text(
                                        "• $warn",
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(
                        items = result.routines,
                        key = { _, draft -> draft.sourceIndex },
                        contentType = { _, _ -> "routine_draft" }
                    ) { rIdx, draft ->
                        AscendCard {
                            OutlinedTextField(
                                value = draft.name,
                                onValueChange = { viewModel.renameDraftRoutine(rIdx, it) },
                                label = { Text("Routine Name (${draft.splitTag})") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (draft.description.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(draft.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(10.dp))
                            draft.exercises.forEachIndexed { eIdx, ex ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                ex.name,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            PillBadge(
                                                text = if (ex.willCreateCustomExercise) "New Custom" else "Matched",
                                                backgroundColor = if (ex.willCreateCustomExercise) {
                                                    MaterialTheme.colorScheme.tertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                },
                                                contentColor = if (ex.willCreateCustomExercise) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                }
                                            )
                                        }
                                        Text(
                                            "${ex.targetSets} sets × ${ex.targetRepMin}-${ex.targetRepMax} reps • ${ex.restSeconds}s rest • ${ex.muscleGroup.displayName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.removeDraftExercise(rIdx, eIdx) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove exercise",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "save", contentType = "save") {
                        Button(
                            onClick = {
                                viewModel.saveImportedRoutines(onSaved = onBack)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                "Save ${result.routines.size} Routine(s) to Library",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                null -> Unit
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readFromClipboard(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = clipboard?.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
