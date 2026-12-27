package com.huly.feature.modules

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyListItem

/** A module gets a route here only once its phase is implemented. */
private val modules = listOf("Islamic Center", "Finance", "Health", "Productivity", "Learning", "Self Growth", "Utilities")

@Composable
fun ModulesScreen(modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)) {
        item(key = "title") {
            Text(
                "Modules", Modifier.semantics { heading() },
                color = Huly.colors.textPrimary, style = MaterialTheme.typography.headlineMedium,
            )
        }
        items(modules, key = { it }) { name ->
            HulyListItem(name, trailing = "Segera")
            HorizontalDivider(color = Huly.colors.border)
        }
    }
}
