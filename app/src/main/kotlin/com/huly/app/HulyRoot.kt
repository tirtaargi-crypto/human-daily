package com.huly.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.huly.designsystem.Huly
import com.huly.domain.UserPreferences
import com.huly.feature.finance.FinanceScreen
import com.huly.feature.finance.TransactionScreen
import com.huly.feature.growth.EntryScreen
import com.huly.feature.growth.GrowthScreen
import com.huly.feature.growth.HabitScreen
import com.huly.feature.health.HealthScreen
import com.huly.feature.health.SessionScreen
import com.huly.feature.home.HomeScreen
import com.huly.feature.insights.InsightsScreen
import com.huly.feature.islamic.IslamicScreen
import com.huly.feature.islamic.ReaderScreen
import com.huly.feature.learning.DeckScreen
import com.huly.feature.learning.LearningScreen
import com.huly.feature.learning.NoteScreen
import com.huly.feature.learning.PomodoroAlarm
import com.huly.feature.learning.StudyScreen
import com.huly.feature.modules.ModulesScreen
import com.huly.feature.productivity.ProductivityScreen
import com.huly.feature.productivity.ReminderScheduler
import com.huly.feature.productivity.TaskScreen
import com.huly.feature.profile.AboutScreen
import com.huly.feature.profile.AccountActions
import com.huly.feature.profile.AccountScreen
import com.huly.feature.profile.AppearanceScreen
import com.huly.feature.profile.GalleryScreen
import com.huly.feature.profile.ProfileScreen
import com.huly.navigation.HulyBottomBar
import com.huly.navigation.Routes
import com.huly.navigation.TopLevel
import com.huly.navigation.navigateTopLevel

@Composable
fun HulyRoot(preferences: UserPreferences, viewModel: MainViewModel) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty()
    val root = route.substringBefore('/').substringBefore('?')
    val current = TopLevel.entries.firstOrNull { root == it.route } ?: TopLevel.HOME
    val islamic by viewModel.islamic.collectAsStateWithLifecycle()
    val lastRead by viewModel.lastRead.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    // Held by the activity, so a running backup or restore survives leaving the screen.
    val accountModel: AccountViewModel = hiltViewModel()
    val account by accountModel.ui.collectAsStateWithLifecycle()
    val updateModel: UpdateViewModel = hiltViewModel()
    val update by updateModel.ui.collectAsStateWithLifecycle()
    UpdateDialog(update, updateModel::start, updateModel::later)
    // Alarms are lost when an app is force stopped, so set them again on every start.
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        ReminderScheduler.refresh(context)
        PomodoroAlarm.refresh(context)
    }

    // Deep screens live under Modules so the bottom bar stays truthful.
    fun openModule(target: String) {
        navController.navigateTopLevel(TopLevel.MODULES.route)
        navController.navigate(target) { launchSingleTop = true }
    }

    Scaffold(
        containerColor = Huly.colors.background,
        bottomBar = {
            // The reader, writing screens, study sessions and a running workout are distraction free.
            val focused = route in listOf(
                Routes.SURAH, Routes.TRANSACTION, Routes.WORKOUT, Routes.TASK,
                Routes.NOTE, Routes.STUDY, Routes.HABIT, Routes.ENTRY,
            )
            if (!focused) {
                HulyBottomBar(current) {
                    // Tapping the active tab returns to its root.
                    if (it == current) navController.popBackStack(it.route, inclusive = false)
                    else navController.navigateTopLevel(it.route)
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController, startDestination = TopLevel.HOME.route) {
                composable(TopLevel.HOME.route) {
                    HomeScreen(
                        name = preferences.name,
                        islamic = islamic,
                        lastRead = lastRead,
                        onPrayer = { openModule(Routes.islamic(1)) },
                        onQuran = { openModule(Routes.islamic(0)) },
                        onContinue = { openModule(Routes.surah(it.surah, it.ayah)) },
                        onRecord = {
                            openModule(Routes.FINANCE)
                            navController.navigate(Routes.transaction(0))
                        },
                    )
                }
                composable(TopLevel.MODULES.route) {
                    ModulesScreen(
                        onIslamic = { navController.navigate(Routes.islamic(0)) },
                        onFinance = { navController.navigate(Routes.FINANCE) },
                        onHealth = { navController.navigate(Routes.HEALTH) },
                        onProductivity = { navController.navigate(Routes.PRODUCTIVITY) },
                        onLearning = { navController.navigate(Routes.LEARNING) },
                        onGrowth = { navController.navigate(Routes.GROWTH) },
                    )
                }
                composable(Routes.LEARNING) {
                    LearningScreen(
                        onBack = { navController.popBackStack() },
                        onNote = { navController.navigate(Routes.note(it)) { launchSingleTop = true } },
                        onDeck = { navController.navigate(Routes.deck(it)) { launchSingleTop = true } },
                    )
                }
                composable(
                    Routes.NOTE,
                    arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L }),
                ) {
                    NoteScreen(onBack = { navController.popBackStack(Routes.NOTE, inclusive = true) })
                }
                composable(Routes.DECK, arguments = listOf(navArgument("deck") { type = NavType.LongType })) { entry ->
                    val deck = entry.arguments?.getLong("deck") ?: 0L
                    DeckScreen(
                        onBack = { navController.popBackStack(Routes.DECK, inclusive = true) },
                        onStudy = { navController.navigate(Routes.study(deck)) { launchSingleTop = true } },
                    )
                }
                composable(Routes.STUDY, arguments = listOf(navArgument("deck") { type = NavType.LongType })) {
                    StudyScreen(onBack = { navController.popBackStack(Routes.STUDY, inclusive = true) })
                }
                composable(Routes.GROWTH) {
                    GrowthScreen(
                        onBack = { navController.popBackStack() },
                        onHabit = { navController.navigate(Routes.habit(it)) { launchSingleTop = true } },
                        onEntry = { navController.navigate(Routes.entry(it)) { launchSingleTop = true } },
                    )
                }
                composable(
                    Routes.HABIT,
                    arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L }),
                ) {
                    HabitScreen(onBack = { navController.popBackStack(Routes.HABIT, inclusive = true) })
                }
                composable(Routes.ENTRY, arguments = listOf(navArgument("day") { type = NavType.LongType })) {
                    EntryScreen(onBack = { navController.popBackStack(Routes.ENTRY, inclusive = true) })
                }
                composable(Routes.PRODUCTIVITY) {
                    ProductivityScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { id, day -> navController.navigate(Routes.task(id, day)) { launchSingleTop = true } },
                    )
                }
                composable(
                    Routes.TASK,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("day") { type = NavType.LongType; defaultValue = -1L },
                    ),
                ) {
                    TaskScreen(onBack = { navController.popBackStack(Routes.TASK, inclusive = true) })
                }
                composable(Routes.HEALTH) {
                    HealthScreen(
                        onBack = { navController.popBackStack() },
                        onStart = { navController.navigate(Routes.WORKOUT) { launchSingleTop = true } },
                    )
                }
                composable(Routes.WORKOUT) {
                    SessionScreen(onBack = { navController.popBackStack(Routes.WORKOUT, inclusive = true) })
                }
                composable(Routes.FINANCE) {
                    FinanceScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.transaction(it)) { launchSingleTop = true } },
                    )
                }
                composable(
                    Routes.TRANSACTION,
                    arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L }),
                ) {
                    TransactionScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    Routes.ISLAMIC,
                    arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 }),
                ) { backStack ->
                    IslamicScreen(
                        initialTab = backStack.arguments?.getInt("tab") ?: 0,
                        onBack = { navController.popBackStack() },
                        onOpenAyah = { surah, ayah -> navController.navigate(Routes.surah(surah, ayah)) },
                    )
                }
                composable(
                    Routes.SURAH,
                    arguments = listOf(
                        navArgument("number") { type = NavType.IntType },
                        navArgument("ayah") { type = NavType.IntType; defaultValue = 1 },
                    ),
                ) {
                    ReaderScreen(onBack = { navController.popBackStack() })
                }
                composable(TopLevel.INSIGHTS.route) { InsightsScreen() }
                composable(TopLevel.PROFILE.route) {
                    LaunchedEffect(Unit) { viewModel.refreshStorage() }
                    ProfileScreen(
                        preferences = preferences,
                        summary = summary,
                        account = account.email,
                        onName = { viewModel.setName(it) },
                        onPhoto = { viewModel.setPhoto(it) },
                        onAppearance = { navController.navigate(Routes.APPEARANCE) },
                        onPrayer = { openModule(Routes.islamic(1)) },
                        onClearAudio = { viewModel.clearAudio() },
                        onAccount = { navController.navigate(Routes.ACCOUNT) },
                        onAbout = { navController.navigate(Routes.ABOUT) },
                        onGallery = if (BuildConfig.DEBUG) {
                            { navController.navigate(Routes.GALLERY) }
                        } else null,
                    )
                }
                composable(Routes.APPEARANCE) {
                    AppearanceScreen(
                        style = preferences.style,
                        mode = preferences.mode,
                        onStyle = { viewModel.setStyle(it) },
                        onMode = { viewModel.setMode(it) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ACCOUNT) {
                    AccountScreen(
                        ui = account,
                        actions = AccountActions(
                            signIn = accountModel::signIn,
                            signUp = accountModel::signUp,
                            signOut = accountModel::signOut,
                            backup = accountModel::backup,
                            restore = accountModel::restore,
                            delete = accountModel::delete,
                            setAuto = accountModel::setAuto,
                            dismissConflict = accountModel::dismissConflict,
                        ),
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ABOUT) {
                    AboutScreen(
                        version = BuildConfig.VERSION_NAME,
                        onBack = { navController.popBackStack() },
                        onCheckUpdate = if (BuildConfig.DEBUG) null else {
                            { updateModel.check(manual = true) }
                        },
                        checking = update.checking,
                        updateMessage = update.message,
                    )
                }
                if (BuildConfig.DEBUG) {
                    composable(Routes.GALLERY) { GalleryScreen({ navController.popBackStack() }) }
                }
            }
        }
    }
}
