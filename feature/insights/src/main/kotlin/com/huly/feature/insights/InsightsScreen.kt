package com.huly.feature.insights

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly

@Composable
fun InsightsScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(
            "Insights", Modifier.semantics { heading() },
            color = Huly.colors.textPrimary, style = MaterialTheme.typography.headlineMedium,
        )
        EmptyState("Belum ada aktivitas", hint = "Ringkasan muncul dari data Anda")
    }
}
