package com.ascend.workout.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.ascend.workout.data.preferences.PhysiqueProfile
import com.ascend.workout.domain.model.BiologicalSex
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.WorkoutMath
import com.ascend.workout.ui.components.AscendCard
import com.ascend.workout.ui.viewmodel.ProgressAndLibraryViewModel

private val PHYSIQUE_GOALS = listOf(
    "Hypertrophy (Muscle Growth)",
    "Strength",
    "Powerbuilding",
    "Fat Loss & Conditioning",
    "General Fitness"
)
private val PHYSIQUE_LEVELS = listOf("Beginner", "Intermediate", "Advanced")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PhysiqueSetupScreen(
    viewModel: ProgressAndLibraryViewModel,
    isEditingFromSettings: Boolean,
    onDone: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedProfile by viewModel.profile.collectAsStateWithLifecycle()

    var currentUnit by remember(settings.weightUnit) { mutableStateOf(settings.weightUnit) }

    var weightText by remember(savedProfile.weightKg, currentUnit) {
        mutableStateOf(
            savedProfile.weightKg?.let { WorkoutMath.formatWeightNumber(it, currentUnit) } ?: ""
        )
    }
    var heightCmText by remember(savedProfile.heightCm) {
        mutableStateOf(
            savedProfile.heightCm?.let { kotlin.math.round(it).toInt().toString() } ?: ""
        )
    }
    var heightFeetText by remember(savedProfile.heightCm) {
        mutableStateOf(
            savedProfile.heightCm?.let { WorkoutMath.cmToFeetAndInches(it).first.toString() } ?: ""
        )
    }
    var heightInchesText by remember(savedProfile.heightCm) {
        mutableStateOf(
            savedProfile.heightCm?.let { WorkoutMath.cmToFeetAndInches(it).second.toString() } ?: ""
        )
    }
    var ageText by remember(savedProfile.age) {
        mutableStateOf(savedProfile.age?.toString() ?: "")
    }
    var sex by remember(savedProfile.biologicalSex) { mutableStateOf(savedProfile.biologicalSex) }
    var goal by remember(savedProfile.primaryGoal) { mutableStateOf(savedProfile.primaryGoal) }
    var experience by remember(savedProfile.experienceLevel) { mutableStateOf(savedProfile.experienceLevel) }
    var daysPerWeek by remember(savedProfile.daysPerWeek) { mutableIntStateOf(savedProfile.daysPerWeek) }
    var equipment by remember(savedProfile.availableEquipment) { mutableStateOf(savedProfile.availableEquipment) }
    var focusNotes by remember(savedProfile.focusAndNotes) { mutableStateOf(savedProfile.focusAndNotes) }

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
        unfocusedIndicatorColor = Color.Transparent
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEditingFromSettings) "Physique Profile" else "Your Physique & Goals",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Offline personal baseline & AI prompt defaults",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (isEditingFromSettings) {
                        IconButton(onClick = onDone) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (!isEditingFromSettings) {
                        TextButton(
                            onClick = {
                                viewModel.skipOnboarding()
                                onDone()
                            }
                        ) {
                            Text("Skip")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.setWeightUnit(currentUnit)
                            val weightKg = weightText.toDoubleOrNull()
                                ?.takeIf { it > 0.0 }
                                ?.let { WorkoutMath.toCanonicalKg(it, currentUnit) }
                            val heightCm = when (currentUnit) {
                                WeightUnit.KG -> heightCmText.toDoubleOrNull()?.takeIf { it > 0.0 }
                                WeightUnit.LBS -> {
                                    val ft = heightFeetText.toIntOrNull()
                                    val inc = heightInchesText.toDoubleOrNull() ?: 0.0
                                    if (ft != null && (ft > 0 || inc > 0.0)) {
                                        WorkoutMath.feetInchesToCm(ft, inc)
                                    } else null
                                }
                            }
                            viewModel.savePhysiqueProfile(
                                PhysiqueProfile(
                                    weightKg = weightKg,
                                    heightCm = heightCm,
                                    age = ageText.toIntOrNull()?.takeIf { it in 10..110 },
                                    biologicalSex = sex,
                                    primaryGoal = goal,
                                    experienceLevel = experience,
                                    daysPerWeek = daysPerWeek,
                                    availableEquipment = equipment,
                                    focusAndNotes = focusNotes
                                ),
                                seedWeightBaseline = true
                            )
                            onDone()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (isEditingFromSettings) "Save Profile" else "Save & Start Training",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "measurements", contentType = "measurements") {
                AscendCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Units", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = currentUnit == WeightUnit.KG,
                                onClick = { currentUnit = WeightUnit.KG },
                                label = { Text("kg / cm") }
                            )
                            FilterChip(
                                selected = currentUnit == WeightUnit.LBS,
                                onClick = { currentUnit = WeightUnit.LBS },
                                label = { Text("lbs / ft-in") }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            label = { Text("Weight (${currentUnit.label})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        if (currentUnit == WeightUnit.KG) {
                            TextField(
                                value = heightCmText,
                                onValueChange = { heightCmText = it.filter(Char::isDigit) },
                                label = { Text("Height (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            TextField(
                                value = heightFeetText,
                                onValueChange = { heightFeetText = it.filter(Char::isDigit) },
                                label = { Text("Ft") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.5f)
                            )
                            TextField(
                                value = heightInchesText,
                                onValueChange = { heightInchesText = it },
                                label = { Text("In") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.5f)
                            )
                        }
                        TextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Biological Sex (for BMR estimate)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BiologicalSex.entries.forEach { item ->
                            FilterChip(
                                selected = sex == item,
                                onClick = { sex = item },
                                label = { Text(item.displayName) }
                            )
                        }
                    }
                }
            }

            item(key = "training", contentType = "training") {
                AscendCard {
                    Text("Primary Training Goal", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PHYSIQUE_GOALS.forEach { g ->
                            FilterChip(
                                selected = goal == g,
                                onClick = { goal = g },
                                label = { Text(g) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Experience Level", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PHYSIQUE_LEVELS.forEach { lvl ->
                            FilterChip(
                                selected = experience == lvl,
                                onClick = { experience = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Weekly Training Frequency", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (2..6).forEach { days ->
                            FilterChip(
                                selected = daysPerWeek == days,
                                onClick = { daysPerWeek = days },
                                label = { Text("$days days") }
                            )
                        }
                    }
                }
            }

            item(key = "equipment", contentType = "equipment") {
                AscendCard {
                    Text("Available Equipment", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Equipment.entries.filter { it != Equipment.OTHER }.forEach { eq ->
                            FilterChip(
                                selected = eq in equipment,
                                onClick = {
                                    equipment = if (eq in equipment) equipment - eq else equipment + eq
                                },
                                label = { Text(eq.displayName) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    TextField(
                        value = focusNotes,
                        onValueChange = { focusNotes = it },
                        label = { Text("Injuries, limitations, or focus muscles") },
                        placeholder = { Text("e.g. Mild shoulder sensitivity, focus on upper back & quads") },
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            }
        }
    }
}
