package com.huly.feature.health

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.AgeGroup
import com.huly.core.BodyArea
import com.huly.core.EXERCISES
import com.huly.core.FitnessLevel
import com.huly.core.HealthProfile
import com.huly.core.Pattern
import com.huly.core.buildWorkout
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.SectionHeader
import com.huly.domain.HealthSettings
import java.time.LocalDate

private const val SAFETY =
    "Hentikan bila nyeri, pusing, atau sesak. Bila punya penyakit, sedang hamil, atau baru pulih dari cedera, " +
        "tanyakan dokter dulu."

@Composable
internal fun WorkoutTab(state: HealthState, settings: HealthSettings, viewModel: HealthViewModel, onStart: () -> Unit) {
    val profile = settings.profile
    var editing by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var opened by rememberSaveable { mutableStateOf("") }
    val c = Huly.colors

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (profile == null || editing) {
            ProfileForm(profile ?: HealthProfile()) { next ->
                viewModel.update { it.copy(profile = next) }
                editing = false
            }
        } else {
            val plan = buildWorkout(profile, state.workouts, LocalDate.now())
            SectionHeader(if (plan.recovery) "Pemulihan hari ini" else "Program hari ini")
            Text("Sekitar ${plan.minutes} menit", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
            plan.advice?.let { Text(it, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium) }
            plan.items.forEach { item ->
                Line(item.exercise.id, item.exercise.name, target(item)) { opened = item.exercise.id }
            }
            HulyButton("Mulai latihan", onStart, Modifier.fillMaxWidth())
            TextButton({ editing = true }) { Text("Ubah profil latihan") }
            Text(SAFETY, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
            if (profile.age == AgeGroup.TEEN) {
                Text(
                    "Utamakan teknik dan minta orang dewasa mendampingi.",
                    color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                )
            }

            SectionHeader("Pustaka gerakan")
            Chips(listOf("Semua") + Pattern.entries.map { it.label }, { it == filter }) { filter = it }
            EXERCISES.filter { filter == 0 || it.pattern == Pattern.entries[filter - 1] }.forEach {
                Line(it.id, it.name, it.level.label) { opened = it.id }
            }
        }
    }

    EXERCISES.firstOrNull { it.id == opened }?.let {
        ExerciseDialog(it, profile ?: HealthProfile()) { opened = "" }
    }
}

@Composable
private fun Line(id: String, title: String, value: String, onClick: () -> Unit) {
    val c = Huly.colors
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Lihat panduan", onClick = onClick)) {
        Row(
            Modifier.heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ExerciseFigure(id, c.background, Modifier.size(52.dp), animate = false)
            Text(title, Modifier.weight(1f), color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
            Text(value, color = c.textSecondary, style = MaterialTheme.typography.titleSmall)
        }
        HorizontalDivider(color = c.border)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun Chips(labels: List<String>, selected: (Int) -> Boolean, onClick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index, label ->
            FilterChip(selected(index), { onClick(index) }, { Text(label) })
        }
    }
}

@Composable
private fun ProfileForm(initial: HealthProfile, onSave: (HealthProfile) -> Unit) {
    var age by rememberSaveable { mutableStateOf(initial.age) }
    var level by rememberSaveable { mutableStateOf(initial.level) }
    var minutes by rememberSaveable { mutableIntStateOf(initial.minutes) }
    var areas by rememberSaveable { mutableStateOf(initial.limitations.joinToString(",") { it.name }) }
    val chosen = BodyArea.entries.filter { it.name in areas.split(",") }.toSet()
    val durations = listOf(10, 20, 30)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Usia")
        Chips(AgeGroup.entries.map { "${it.label} tahun" }, { AgeGroup.entries[it] == age }) {
            age = AgeGroup.entries[it]
        }
        SectionHeader("Pengalaman")
        Chips(FitnessLevel.entries.map { it.label }, { FitnessLevel.entries[it] == level }) {
            level = FitnessLevel.entries[it]
        }
        SectionHeader("Waktu per sesi")
        Chips(durations.map { "$it menit" }, { durations[it] == minutes }) { minutes = durations[it] }
        SectionHeader("Yang perlu dijaga")
        Chips(BodyArea.entries.map { it.label }, { BodyArea.entries[it] in chosen }) {
            val area = BodyArea.entries[it]
            val next = if (area in chosen) chosen - area else chosen + area
            areas = next.joinToString(",") { item -> item.name }
        }
        Text(SAFETY, color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
        HulyButton(
            "Simpan", { onSave(HealthProfile(age, level, minutes, chosen)) }, Modifier.fillMaxWidth(),
        )
    }
}
