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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.huly.core.AppModule
import com.huly.core.HomeLayout
import com.huly.core.Shortcut
import com.huly.designsystem.Huly
import com.huly.domain.UserPreferences
import com.huly.feature.finance.FinanceScreen
import com.huly.feature.finance.TransactionScreen
import com.huly.feature.growth.EntryScreen
import com.huly.feature.growth.GrowthScreen
import com.huly.feature.growth.HabitScreen
import com.huly.feature.health.HealthScreen
import com.huly.feature.health.SessionScreen
import com.huly.feature.home.HomeActions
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
import com.huly.feature.profile.HomeSettingsScreen
import com.huly.feature.profile.ModuleSettingsScreen
import com.huly.feature.profile.NotificationScreen
import com.huly.feature.profile.PrivacyScreen
import com.huly.feature.profile.ProfileScreen
import com.huly.navigation.HulyBottomBar
import com.huly.navigation.Routes
import com.huly.navigation.TopLevel
import com.huly.navigation.navigateTopLevel
import java.time.LocalDate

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
    LifecycleResumeEffect(Unit) {
        updateModel.resumed()
        onPauseOrDispose {}
    }
    val homeModel: HomeViewModel = hiltViewModel()
    val home by homeModel.ui.collectAsStateWithLifecycle()
    // Alarms are lost when an app is force stopped, so set them again on every start.
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        ReminderScheduler.refresh(context)
        PomodoroAlarm.refresh(context)
    }

    // Deep screens live under Modules so the bottom bar stays truthful.
    fun openModule(target: String) {
        navController.navigateTopLevel(TopLevel.MODULES.route)
        // Start from the module list, so going back never lands on a screen left open earlier.
        navController.popBackStack(TopLevel.MODULES.route, inclusive = false)
        navController.navigate(target) { launchSingleTop = true }
    }

    fun openFor(module: AppModule) = openModule(
        when (module) {
            AppModule.ISLAMIC -> Routes.islamic(0)
            AppModule.FINANCE -> Routes.FINANCE
            AppModule.HEALTH -> Routes.HEALTH
            AppModule.PRODUCTIVITY -> Routes.PRODUCTIVITY
            AppModule.LEARNING -> Routes.learning(0)
            AppModule.GROWTH -> Routes.GROWTH
        },
    )

    fun follow(shortcut: Shortcut) {
        val today = LocalDate.now().toEpochDay()
        when (shortcut) {
            Shortcut.QURAN -> openFor(AppModule.ISLAMIC)
            Shortcut.WORKOUT -> openFor(AppModule.HEALTH)
            Shortcut.FOCUS -> openModule(Routes.learning(2))
            Shortcut.TRANSACTION -> {
                openFor(AppModule.FINANCE)
                navController.navigate(Routes.transaction(0))
            }
            Shortcut.TASK -> {
                openFor(AppModule.PRODUCTIVITY)
                navController.navigate(Routes.task(0, today))
            }
            Shortcut.NOTE -> {
                openFor(AppModule.LEARNING)
                navController.navigate(Routes.note(0))
            }
            Shortcut.JOURNAL -> {
                openFor(AppModule.GROWTH)
                navController.navigate(Routes.entry(today))
            }
        }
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
                        layout = preferences.home,
                        hiddenModules = preferences.hiddenModules,
                        ui = home,
                        actions = HomeActions(
                            customize = { navController.navigate(Routes.HOME_LAYOUT) { launchSingleTop = true } },
                            prayer = { openModule(Routes.islamic(1)) },
                            quran = { openModule(Routes.islamic(0)) },
                            continueReading = { openModule(Routes.surah(it.surah, it.ayah)) },
                            shortcut = { follow(it) },
                            open = { openFor(it) },
                            taskDone = homeModel::setTaskDone,
                            habitDone = homeModel::setHabitDone,
                            addWater = { homeModel.addWater() },
                        ),
                    )
                }
                composable(TopLevel.MODULES.route) {
                    ModulesScreen(
                        onIslamic = { navController.navigate(Routes.islamic(0)) },
                        onFinance = { navController.navigate(Routes.FINANCE) },
                        onHealth = { navController.navigate(Routes.HEALTH) },
                        onProductivity = { navController.navigate(Routes.PRODUCTIVITY) },
                        onLearning = { navController.navigate(Routes.learning(0)) },
                        onGrowth = { navController.navigate(Routes.GROWTH) },
                        hidden = preferences.hiddenModules,
                    )
                }
                composable(
                    Routes.LEARNING,
                    arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 }),
                ) { backStack ->
                    LearningScreen(
                        initialTab = backStack.arguments?.getInt("tab") ?: 0,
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
                composable(TopLevel.INSIGHTS.route) { InsightsScreen(preferences.hiddenModules) }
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
                        onHomeLayout = { navController.navigate(Routes.HOME_LAYOUT) },
                        onModules = { navController.navigate(Routes.MODULE_SETTINGS) },
                        onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onPrivacy = { navController.navigate(Routes.PRIVACY) },
                        onClearAudio = { viewModel.clearAudio() },
                        onAccount = { navController.navigate(Routes.ACCOUNT) },
                        onAbout = { navController.navigate(Routes.ABOUT) },
                        onGallery = if (BuildConfig.DEBUG) {
                            { navController.navigate(Routes.GALLERY) }
                        } else null,
                    )
                }
                composable(Routes.HOME_LAYOUT) {
                    HomeSettingsScreen(
                        layout = preferences.home,
                        hiddenModules = preferences.hiddenModules,
                        onShown = { section, shown -> viewModel.updateHome { it.setShown(section, shown) } },
                        onMove = { section, by -> viewModel.updateHome { it.move(section, by) } },
                        onShortcut = { shortcut -> viewModel.updateHome { it.toggle(shortcut) } },
                        onReset = { viewModel.updateHome { HomeLayout() } },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.MODULE_SETTINGS) {
                    ModuleSettingsScreen(
                        hidden = preferences.hiddenModules,
                        onShown = { module, shown -> viewModel.setModuleShown(module, shown) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.NOTIFICATIONS) { NotificationScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.PRIVACY) { PrivacyScreen(onBack = { navController.popBackStack() }) }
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
