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
import com.huly.core.Prayer
import com.huly.core.greetingFor
import com.huly.core.nextPrayer
import com.huly.core.weekOf
import com.huly.designsystem.Depth
import com.huly.designsystem.GroupDivider
import com.huly.designsystem.Huly
import com.huly.designsystem.HulySurface
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.R
import com.huly.designsystem.SectionHeader
import com.huly.designsystem.SettingsGroup
import com.huly.designsystem.SettingsRow
import com.huly.domain.IslamicSettings
import com.huly.domain.LastRead
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    name: String,
    islamic: IslamicSettings,
    lastRead: LastRead?,
    onPrayer: () -> Unit,
    onQuran: () -> Unit,
    onContinue: (LastRead) -> Unit,
    onRecord: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", IndonesianLocale)),
                color = c.textSecondary, style = MaterialTheme.typography.bodyMedium,
            )
            Text(greetingFor(now.hour), color = c.textPrimary, style = MaterialTheme.typography.headlineMedium)
            if (name.isNotBlank()) Text(name, color = c.accent, style = MaterialTheme.typography.headlineMedium)
        }

        Row(Modifier.fillMaxWidth()) {
            weekOf(now.toLocalDate()).forEach { day ->
                val today = day == now.toLocalDate()
                Column(
                    Modifier.weight(1f).heightIn(min = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        day.dayOfWeek.getDisplayName(TextStyle.SHORT, IndonesianLocale),
                        color = c.textSecondary, style = MaterialTheme.typography.labelSmall,
                    )
                    HulySurface(
                        depth = if (today) Depth.RAISED else Depth.FLAT,
                        shape = RoundedCornerShape(10.dp),
                        color = if (today) c.accent else c.background,
                    ) {
                        Text(
                            day.dayOfMonth.toString(),
                            Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            color = if (today) c.onAccent else c.textPrimary,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }
        }

        val place = islamic.place
        if (place != null) {
            val zone = place.zone?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
            val next = nextPrayer(
                now.atZone(ZoneId.systemDefault()).withZoneSameInstant(zone),
                place.latitude, place.longitude, islamic.method, islamic.hanafi,
                Prayer.entries.filter { it.obligatory }.toSet(),
            )
            if (next != null) {
                HulySurface(Modifier.fillMaxWidth(), color = c.accentSoft) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Salat berikutnya", color = c.textSecondary, style = MaterialTheme.typography.labelMedium)
                            Text(next.prayer.label, color = c.textPrimary, style = MaterialTheme.typography.titleLarge)
                            Text(place.name, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            next.time.format(DateTimeFormatter.ofPattern("HH:mm")),
                            color = c.textPrimary, style = MaterialTheme.typography.displaySmall,
                        )
                    }
                }
            }
        }

        SectionHeader("Lanjutkan")
        SettingsGroup {
            if (lastRead != null) {
                SettingsRow(
                    R.drawable.ic_book, lastRead.surahName, value = "Ayat ${lastRead.ayah}",
                    onClick = { onContinue(lastRead) },
                )
            } else {
                SettingsRow(R.drawable.ic_book, "Mulai membaca Al-Qur'an", onClick = onQuran)
            }
            GroupDivider()
            if (place == null) {
                SettingsRow(R.drawable.ic_prayer, "Atur lokasi salat", onClick = onPrayer)
            } else {
                SettingsRow(R.drawable.ic_prayer, "Jadwal dan kiblat", onClick = onPrayer)
            }
            GroupDivider()
            SettingsRow(R.drawable.ic_wallet, "Catat transaksi", onClick = onRecord)
        }
    }
}
