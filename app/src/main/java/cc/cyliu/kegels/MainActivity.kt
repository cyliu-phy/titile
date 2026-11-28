package cc.cyliu.kegels

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cc.cyliu.kegels.ui.exercise.CompletionScreen
import cc.cyliu.kegels.ui.exercise.ExerciseScreen
import cc.cyliu.kegels.ui.exercise.Phase
import cc.cyliu.kegels.ui.exercise.ExerciseViewModel
import cc.cyliu.kegels.ui.exercise.SessionState
import cc.cyliu.kegels.ui.components.StudioInk
import cc.cyliu.kegels.ui.components.StudioGreen
import cc.cyliu.kegels.ui.components.StudioBlue
import cc.cyliu.kegels.ui.components.StudioPink
import cc.cyliu.kegels.ui.home.HomeScreen
import cc.cyliu.kegels.ui.onboarding.OnboardingScreen
import cc.cyliu.kegels.ui.settings.SettingsScreen
import cc.cyliu.kegels.ui.stats.StatsScreen
import cc.cyliu.kegels.data.datastore.AppPreferences
import cc.cyliu.kegels.data.datastore.dataStore
import cc.cyliu.kegels.ui.theme.Kegels_ktTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // On API < 33, re-apply the saved locale every time the Activity (re)creates its context,
    // including after recreate() is called from the language switcher.
    override fun attachBaseContext(newBase: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val tag = runBlocking {
                newBase.dataStore.data.first()[AppPreferences.LANGUAGE_TAG]
            }
            if (tag != null && tag != "system") {
                val locale = Locale.forLanguageTag(tag)
                val config = Configuration(newBase.resources.configuration)
                config.setLocale(locale)
                super.attachBaseContext(newBase.createConfigurationContext(config))
                return
            }
        }
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Kegels_ktTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot(viewModel: AppViewModel = hiltViewModel()) {
    val isOnboardingComplete by viewModel.isOnboardingComplete.collectAsStateWithLifecycle()
    when (isOnboardingComplete) {
        null -> Box(modifier = Modifier.fillMaxSize()) // brief loading state
        false -> OnboardingScreen(
            onFinished = { languageTag ->
                viewModel.saveLanguage(languageTag)
                viewModel.completeOnboarding()
            }
        )
        true -> KagelApp()
    }
}

// ── Navigation ────────────────────────────────────────────────────────────────

sealed class Screen(
    val route: String,
    val labelRes: Int,
    val icon: @Composable () -> Unit
) {
    object Home : Screen("home", R.string.nav_home,
        { Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(22.dp)) })
    object Exercise : Screen("exercise", R.string.nav_exercise,
        { Icon(painterResource(R.drawable.ic_training_bloom), contentDescription = null, modifier = Modifier.size(22.dp)) }) {
        const val pattern = "exercise?start={start}"
        const val startRoute = "exercise?start=true"
    }
    object Stats : Screen("stats", R.string.nav_stats,
        { Icon(painterResource(R.drawable.ic_show_chart), contentDescription = null, modifier = Modifier.size(22.dp)) })
    object Settings : Screen("settings", R.string.nav_settings,
        { Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(22.dp)) })
}

private val bottomNavScreens = listOf(
    Screen.Home,
    Screen.Exercise,
    Screen.Stats,
    Screen.Settings,
)

private fun NavController.openTab(screen: Screen) {
    navigate(screen.route) {
        popUpTo(Screen.Home.route) { saveState = true }
        launchSingleTop = true
        // The root can be associated with the tab just popped by saveState.
        restoreState = screen != Screen.Home
    }
}

@Composable
fun KagelApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val exerciseViewModel = navBackStackEntry
        ?.takeIf { it.destination.route == Screen.Exercise.pattern }
        ?.let { hiltViewModel<ExerciseViewModel>(it) }
    val exerciseState = exerciseViewModel?.sessionState?.collectAsStateWithLifecycle()?.value
    val immersive = exerciseState != null && exerciseState != SessionState.Idle
    val phase = when (val state = exerciseState) {
        is SessionState.Running -> state.phase
        is SessionState.Paused -> state.phase
        else -> Phase.RELAX
    }
    val immersiveColor = if (phase == Phase.RELAX) StudioBlue else StudioPink
    val focused = immersive || currentDestination?.route?.startsWith("completion/") == true

    val view = LocalView.current
    val window = (view.context as? ComponentActivity)?.window
    DisposableEffect(window, immersive) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBehavior = controller?.systemBarsBehavior
        if (immersive && controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (immersive && controller != null && previousBehavior != null) {
                controller.systemBarsBehavior = previousBehavior
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    val useDarkSystemIcons = immersive || !isSystemInDarkTheme()
    SideEffect {
        window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = useDarkSystemIcons
                isAppearanceLightNavigationBars = useDarkSystemIcons
            }
        }
    }

    val sceneColor by animateColorAsState(
        if (immersive) immersiveColor else MaterialTheme.colorScheme.background,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "training background"
    )
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = sceneColor,
        bottomBar = {
            AnimatedVisibility(
                visible = !focused,
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(200)) { it / 3 }
            ) {
                Surface(
                    modifier = Modifier.navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(27.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        Modifier.fillMaxWidth().selectableGroup().padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        bottomNavScreens.forEach { screen ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == if (screen == Screen.Exercise) Screen.Exercise.pattern else screen.route
                            } == true
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(22.dp),
                                color = if (selected) StudioGreen else Color.Transparent,
                                contentColor = if (selected) StudioInk else MaterialTheme.colorScheme.onSurface
                            ) {
                                Column(
                                    modifier = Modifier.selectable(
                                        selected = selected,
                                        role = Role.Tab,
                                        enabled = !focused,
                                        onClick = { if (!selected) navController.openTab(screen) }
                                    ).heightIn(min = 56.dp).padding(vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    screen.icon()
                                    Text(stringResource(screen.labelRes), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val topInset by animateDpAsState(innerPadding.calculateTopPadding(), tween(230), label = "top inset")
        val bottomInset by animateDpAsState(innerPadding.calculateBottomPadding(), tween(230), label = "bottom inset")
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
                top = topInset,
                bottom = bottomInset
            ),
            enterTransition = { fadeIn(tween(160)) },
            exitTransition = { fadeOut(tween(120)) }
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onStartExercise = {
                        navController.navigate(Screen.Exercise.startRoute) { launchSingleTop = true }
                    },
                    onOpenStatistics = { navController.openTab(Screen.Stats) },
                    onOpenReminders = { navController.openTab(Screen.Settings) }
                )
            }
            composable(
                route = Screen.Exercise.pattern,
                arguments = listOf(navArgument("start") {
                    type = NavType.BoolType
                    defaultValue = false
                })
            ) { entry ->
                ExerciseScreen(
                    navController = navController,
                    autoStart = entry.arguments?.getBoolean("start") == true
                )
            }
            composable(Screen.Stats.route) {
                StatsScreen()
            }
            composable(Screen.Settings.route) {
                SettingsScreen()
            }
            composable(
                route = "completion/{totalCount}/{durationSeconds}",
                arguments = listOf(
                    navArgument("totalCount") { type = NavType.IntType },
                    navArgument("durationSeconds") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                CompletionScreen(
                    navController = navController,
                    totalCount = backStackEntry.arguments?.getInt("totalCount") ?: 0,
                    durationSeconds = backStackEntry.arguments?.getLong("durationSeconds") ?: 0L
                )
            }
        }
    }
}
