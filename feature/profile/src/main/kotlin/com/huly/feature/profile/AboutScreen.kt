package com.huly.feature.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyIconButton
import com.huly.designsystem.R

@Composable
fun AboutScreen(version: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = Huly.colors
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        HulyIconButton(R.drawable.ic_back, "Kembali", onBack)
        Column(
            Modifier.align(Alignment.CenterHorizontally).padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(painterResource(R.drawable.huly_logo), "Logo HULY", Modifier.size(128.dp))
            Text("huly", color = c.textPrimary, style = MaterialTheme.typography.headlineLarge)
            Text("human daily", color = c.textSecondary, style = MaterialTheme.typography.bodyLarge)
            Text("Versi $version", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
            Text("Font Inter · SIL Open Font License 1.1", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}
