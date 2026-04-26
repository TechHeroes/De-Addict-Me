package com.techheroes.de_addict_me.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.techheroes.de_addict_me.data.preferences.PreferencesRepository
import com.techheroes.de_addict_me.ui.screens.active.ActiveSessionScreen
import com.techheroes.de_addict_me.ui.screens.apps.AppPickerScreen
import com.techheroes.de_addict_me.ui.screens.home.HomeScreen
import com.techheroes.de_addict_me.ui.screens.onboarding.OnboardingScreen
import com.techheroes.de_addict_me.ui.screens.schedules.SchedulesScreen
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first

/**
 * Top-level navigation. We pick the start destination based on whether
 * onboarding has completed; everything else is reachable from Home.
 */
@Composable
fun AppNav() {
    val navController = rememberNavController()
    val context = LocalContext.current

    // Read onboarding flag once on launch to decide start destination.
    var startRoute by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val prefs = EntryPointAccessors
            .fromApplication(context.applicationContext, PrefsEntryPoint::class.java)
            .preferencesRepository()
        val done = prefs.onboardingDone.first()
        startRoute = if (done) Routes.HOME else Routes.ONBOARDING
    }

    val route = startRoute ?: return // brief flash; we render nothing until decided

    NavHost(navController = navController, startDestination = route) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onFinished = {
                navController.navigate(Routes.HOME) {
                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                }
            })
        }
        composable(Routes.HOME) {
            HomeScreen(
                onOpenAppPicker = { navController.navigate(Routes.APP_PICKER) },
                onOpenSchedules = { navController.navigate(Routes.SCHEDULES) },
                onSessionActive = {
                    navController.navigate(Routes.ACTIVE) {
                        popUpTo(Routes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.APP_PICKER) {
            AppPickerScreen(
                onDone = { navController.popBackStack() },
                onCancel = { navController.popBackStack() },
            )
        }
        composable(Routes.SCHEDULES) {
            SchedulesScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.ACTIVE) {
            ActiveSessionScreen(onSessionEnded = {
                // Only pop if we are actually on the Active screen, to avoid
                // double-popping if the state emits Idle multiple times or
                // if there's a race during navigation.
                if (navController.currentDestination?.route == Routes.ACTIVE) {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                }
            })
        }
    }
}

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface PrefsEntryPoint {
    fun preferencesRepository(): PreferencesRepository
}
