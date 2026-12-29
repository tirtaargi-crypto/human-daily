package com.huly.feature.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyIconButton
import com.huly.designsystem.HulySurface
import com.huly.designsystem.R

private const val DEVELOPER = "danrey"

private class Social(val icon: Int, val label: String, val link: String)

private val socials = listOf(
    Social(R.drawable.ic_tiktok, "TikTok dnreywn_", "https://www.tiktok.com/@dnreywn_"),
    Social(R.drawable.ic_instagram, "Instagram devreyw_", "https://www.instagram.com/devreyw_"),
)

@Composable
fun AboutScreen(
    version: String,
    onBack: () -> Unit,
    /** Null hides the button, as in debug builds that cannot update themselves. */
    onCheckUpdate: (() -> Unit)?,
    checking: Boolean,
    updateMessage: String?,
    modifier: Modifier = Modifier,
) {
    val c = Huly.colors
    val links = LocalUriHandler.current
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        HulyIconButton(R.drawable.ic_back, "Kembali", onBack)
        Column(
            Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(painterResource(R.drawable.huly_logo), "Logo HULY", Modifier.size(112.dp))
            Text("huly", color = c.textPrimary, style = MaterialTheme.typography.headlineLarge)
            Text("human daily", color = c.textSecondary, style = MaterialTheme.typography.bodyLarge)
            Text("Versi $version", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)

            if (onCheckUpdate != null) {
                HulyButton(
                    "Periksa pembaruan", onCheckUpdate, kind = ButtonKind.SECONDARY,
                    enabled = !checking, loading = checking,
                )
                updateMessage?.let {
                    Text(
                        it, color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Text(
                "Dikembangkan oleh $DEVELOPER", Modifier.padding(top = 24.dp),
                color = c.textPrimary, style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "Ada saran atau kendala? Hubungi owner:",
                color = c.textSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                socials.forEach { social ->
                    HulySurface(Modifier.size(56.dp), shape = CircleShape) {
                        Box(
                            Modifier.fillMaxSize().clip(CircleShape).clickable(role = Role.Button) {
                                // A phone without a browser must not crash the app.
                                runCatching { links.openUri(social.link) }
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(social.icon), social.label, Modifier.size(24.dp), tint = c.textPrimary)
                        }
                    }
                }
            }
            Text(
                "Font Inter · SIL Open Font License 1.1", Modifier.padding(top = 32.dp),
                color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
