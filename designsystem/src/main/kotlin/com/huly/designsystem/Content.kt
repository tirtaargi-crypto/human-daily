package com.huly.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huly.core.monthCells
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier.padding(top = 8.dp).semantics { heading() },
        color = Huly.colors.textSecondary,
        style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
fun HulyListItem(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Huly.colors
    Row(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(title, Modifier.weight(1f), color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
        if (trailing != null) Text(trailing, color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun EmptyState(title: String, modifier: Modifier = Modifier, hint: String? = null) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = Huly.colors.textPrimary, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (hint != null) {
            Text(hint, color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(message, color = Huly.colors.error, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        HulyButton("Coba lagi", onRetry, kind = ButtonKind.SECONDARY)
    }
}

@Composable
fun Skeleton(modifier: Modifier = Modifier) {
    val alpha by rememberInfiniteTransition(label = "skeleton").animateFloat(
        .4f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "alpha",
    )
    Box(modifier.height(20.dp).alpha(alpha).background(Huly.colors.pressed, RoundedCornerShape(8.dp)))
}

@Composable
fun HulyProgress(
    progress: Float,
    label: String,
    modifier: Modifier = Modifier,
    color: Color = Huly.colors.accent,
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth().height(8.dp).semantics { contentDescription = label },
        color = color,
        trackColor = Huly.colors.pressed,
    )
}

/** Simple bar chart. Callers must pass real records; it never invents values. */
@Composable
fun BarChart(values: List<Pair<String, Float>>, description: String, modifier: Modifier = Modifier) {
    if (values.isEmpty()) {
        EmptyState("Belum ada data", modifier)
        return
    }
    val max = values.maxOf { it.second }.takeIf { it > 0f } ?: 1f
    Row(
        modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        values.forEach { (label, value) ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight((value / max).coerceIn(0f, 1f))
                            .background(Huly.colors.accent, RoundedCornerShape(6.dp)),
                    )
                }
                Text(label, color = Huly.colors.textSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun MonthCalendar(
    month: YearMonth,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    /** Days that get a dot. */
    marked: Set<LocalDate> = emptySet(),
) {
    val c = Huly.colors
    Column(modifier.fillMaxWidth()) {
        Text(
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy", IndonesianLocale)),
            color = c.textPrimary, style = MaterialTheme.typography.titleMedium,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach {
                Text(it, Modifier.weight(1f), color = c.textSecondary, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
        monthCells(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val active = day != null && day == selected
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).padding(2.dp)
                            .background(if (active) c.accent else c.accent.copy(alpha = 0f), CircleShape)
                            .then(if (day != null) Modifier.selectable(active) { onSelect(day) } else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (day != null) {
                            Text(
                                day.dayOfMonth.toString(),
                                color = if (active) c.onAccent else c.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (day in marked) {
                                Box(
                                    Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).size(5.dp)
                                        .background(if (active) c.onAccent else c.gold, CircleShape),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Stateless player controls. Playback (Media3) is wired by the feature that owns it. */
@Composable
fun AudioPlayerBar(
    title: String,
    playing: Boolean,
    position: Float,
    onToggle: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    HulySurface(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HulyIconButton(if (playing) R.drawable.ic_pause else R.drawable.ic_play, if (playing) "Jeda" else "Putar", onToggle)
            Column(Modifier.weight(1f)) {
                Text(title, color = Huly.colors.textPrimary, style = MaterialTheme.typography.titleSmall)
                Slider(position, onSeek, Modifier.semantics { contentDescription = "Posisi audio" })
                actions()
            }
        }
    }
}

/** Two series per label, scaled to the largest value: accent for the first, gold for the second. */
@Composable
fun PairedBarChart(values: List<Triple<String, Long, Long>>, description: String, modifier: Modifier = Modifier) {
    val c = Huly.colors
    val max = values.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(1L) ?: 1L
    val bar = if (values.size > 6) 6.dp else 12.dp
    Row(
        modifier.fillMaxWidth().height(148.dp).semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        values.forEach { (label, first, second) ->
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf(first to c.accent, second to c.gold).forEach { (value, color) ->
                        Box(
                            Modifier.width(bar)
                                .fillMaxHeight((value.toFloat() / max).coerceIn(0f, 1f))
                                .background(color, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                        )
                    }
                }
                Text(label, color = c.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}

/** A quiet text button that asks before it destroys something. */
@Composable
fun DeleteButton(label: String, question: String, onDelete: () -> Unit, detail: String? = null) {
    var asking by rememberSaveable { mutableStateOf(false) }
    TextButton({ asking = true }) { Text(label, color = Huly.colors.error) }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(question) },
            text = detail?.let { { Text(it) } },
            confirmButton = {
                TextButton({
                    asking = false
                    onDelete()
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton({ asking = false }) { Text("Batal") } },
        )
    }
}
