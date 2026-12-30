package com.huly.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.huly.designsystem.Depth
import com.huly.designsystem.Huly
import com.huly.designsystem.HulySurface
import com.huly.designsystem.R
import com.huly.designsystem.hulyDepth

enum class TopLevel(val route: String, val label: String, val icon: Int) {
    HOME("home", "Home", R.drawable.ic_home),
    MODULES("modules", "Modules", R.drawable.ic_modules),
    INSIGHTS("insights", "Insights", R.drawable.ic_insights),
    PROFILE("profile", "Profile", R.drawable.ic_profile),
}

object Routes {
    const val ABOUT = "profile/about"
    const val GALLERY = "profile/gallery"
    const val APPEARANCE = "profile/appearance"
    const val ACCOUNT = "profile/account"
    const val HOME_LAYOUT = "profile/home"
    const val MODULE_SETTINGS = "profile/modules"
    const val NOTIFICATIONS = "profile/notifications"
    const val PRIVACY = "profile/privacy"
    const val ISLAMIC = "modules/islamic?tab={tab}"
    const val SURAH = "modules/islamic/surah/{number}?ayah={ayah}"

    const val PRODUCTIVITY = "modules/productivity"
    const val TASK = "modules/productivity/task?id={id}&day={day}"
    fun task(id: Long, day: Long) = "modules/productivity/task?id=$id&day=$day"
    const val LEARNING = "modules/learning?tab={tab}"
    fun learning(tab: Int) = "modules/learning?tab=$tab"
    const val NOTE = "modules/learning/note?id={id}"
    const val DECK = "modules/learning/deck/{deck}"
    const val STUDY = "modules/learning/deck/{deck}/study"
    fun note(id: Long) = "modules/learning/note?id=$id"
    fun deck(id: Long) = "modules/learning/deck/$id"
    fun study(id: Long) = "modules/learning/deck/$id/study"
    const val GROWTH = "modules/growth"
    const val HABIT = "modules/growth/habit?id={id}"
    const val ENTRY = "modules/growth/journal/{day}"
    fun habit(id: Long) = "modules/growth/habit?id=$id"
    fun entry(day: Long) = "modules/growth/journal/$day"
    const val HEALTH = "modules/health"
    const val WORKOUT = "modules/health/workout"
    const val FINANCE = "modules/finance"
    const val TRANSACTION = "modules/finance/transaction?id={id}"

    /** Id 0 records a new one. */
    fun transaction(id: Long) = "modules/finance/transaction?id=$id"
    fun islamic(tab: Int) = "modules/islamic?tab=$tab"
    fun surah(number: Int, ayah: Int) = "modules/islamic/surah/$number?ayah=$ayah"
}

fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun HulyBottomBar(current: TopLevel, onSelect: (TopLevel) -> Unit) {
    val c = Huly.colors
    HulySurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(
            Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TopLevel.entries.forEach { item ->
                val active = item == current
                Column(
                    Modifier.weight(1f).heightIn(min = 56.dp)
                        .selectable(active, role = Role.Tab) { onSelect(item) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.then(
                            if (active) Modifier.hulyDepth(RoundedCornerShape(12.dp), Depth.PRESSED, c.accentSoft) else Modifier,
                        ).padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Icon(painterResource(item.icon), null, Modifier.size(22.dp), tint = if (active) c.textPrimary else c.textSecondary)
                    }
                    Text(
                        item.label,
                        color = if (active) c.textPrimary else c.textSecondary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
