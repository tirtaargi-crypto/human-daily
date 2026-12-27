package com.huly.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.huly.core.greetingFor
import com.huly.core.weekOf
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulySurface
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.SectionHeader
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(name: String, modifier: Modifier = Modifier) {
    val owner = LocalLifecycleOwner.current
    val now by produceState(LocalDateTime.now(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDateTime.now()
                delay(30_000)
            }
        }
    }
    val c = Huly.colors
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", IndonesianLocale)),
                color = c.textSecondary, style = MaterialTheme.typography.bodyMedium,
            )
            Text(greetingFor(now.hour), color = c.textPrimary, style = MaterialTheme.typography.headlineMedium)
            if (name.isNotBlank()) {
                Text(name, color = c.accent, style = MaterialTheme.typography.headlineMedium)
            }
        }
        HulySurface(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp)) {
                weekOf(now.toLocalDate()).forEach { day ->
                    val today = day == now.toLocalDate()
                    Column(
                        Modifier.weight(1f).heightIn(min = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, IndonesianLocale),
                            color = c.textSecondary, style = MaterialTheme.typography.labelSmall,
                        )
                        HulySurface(
                            depth = if (today) com.huly.designsystem.Depth.PRESSED else com.huly.designsystem.Depth.FLAT,
                            shape = RoundedCornerShape(10.dp),
                            color = if (today) c.accentSoft else c.surface,
                        ) {
                            Text(
                                day.dayOfMonth.toString(),
                                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = c.textPrimary, style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }
        }
        SectionHeader("Agenda")
        EmptyState("Belum ada agenda")
    }
}
