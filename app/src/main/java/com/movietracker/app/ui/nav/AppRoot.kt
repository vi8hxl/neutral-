package com.movietracker.app.ui.nav

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.movietracker.app.data.model.SuggestionStatus
import com.movietracker.app.data.repository.AuthRepository
import com.movietracker.app.data.repository.SuggestionRepository
import com.movietracker.app.ui.auth.LoginScreen
import com.movietracker.app.ui.auth.ProfileEditScreen
import com.movietracker.app.ui.auth.SignUpScreen
import com.movietracker.app.ui.auth.SplashScreen
import com.movietracker.app.ui.profile.FollowListScreen
import com.movietracker.app.ui.profile.ProfileScreen
import com.movietracker.app.ui.search.SearchScreen
import com.movietracker.app.ui.suggestions.SuggestionsScreen
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaBackground
import com.movietracker.app.ui.theme.CinemaSurface
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextMuted
import com.movietracker.app.ui.watchlist.WatchlistScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    authRepository: AuthRepository,
    suggestionRepository: SuggestionRepository,
) : ViewModel() {
    val pendingCount: StateFlow<Int> = (
        authRepository.currentUid?.let { uid ->
            suggestionRepository.observeReceived(uid).map { list ->
                list.count { it.status == SuggestionStatus.PENDING }
            }
        } ?: flowOf(0)
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val rootVm: RootViewModel = hiltViewModel()
    val pendingCount by rootVm.pendingCount.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(
        Routes.WATCHLIST,
        Routes.SEARCH,
        Routes.SUGGESTIONS,
        Routes.PROFILE,
    )

    Scaffold(
        containerColor = CinemaBackground,
        bottomBar = {
            if (showBottomBar) {
                MovieTrackerBottomBar(
                    currentRoute = currentRoute,
                    pendingCount = pendingCount,
                    onSelect = { route -> navController.navigateTab(route) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 14 }
            },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(200)) },
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onNavigate = { target ->
                        navController.navigate(target) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onLoginSuccess = { target ->
                        navController.navigate(target) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onSignUpClick = { navController.navigate(Routes.SIGNUP) },
                )
            }
            composable(Routes.SIGNUP) {
                SignUpScreen(
                    onSignedUp = {
                        navController.navigate(Routes.SETUP) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onBackToLogin = { navController.popBackStack() },
                )
            }
            composable(Routes.SETUP) {
                ProfileEditScreen(
                    isSetup = true,
                    onDone = {
                        navController.navigate(Routes.WATCHLIST) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onSkip = {
                        navController.navigate(Routes.WATCHLIST) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.WATCHLIST) {
                WatchlistScreen(
                    onAddMovie = { navController.navigateTab(Routes.SEARCH) },
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    onOpenProfile = { uid -> navController.navigate(Routes.profile(uid)) },
                )
            }
            composable(Routes.SUGGESTIONS) {
                SuggestionsScreen()
            }
            composable(
                route = Routes.PROFILE,
                arguments = listOf(
                    navArgument("uid") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                ),
            ) { entry ->
                val uid = entry.arguments?.getString("uid")
                ProfileScreen(
                    uid = uid,
                    onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onOpenFollows = { targetUid, type ->
                        navController.navigate(Routes.follows(targetUid, type))
                    },
                    onOpenProfile = { target -> navController.navigate(Routes.profile(target)) },
                    onSignOut = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.EDIT_PROFILE) {
                ProfileEditScreen(
                    isSetup = false,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.FOLLOW_LIST,
                arguments = listOf(
                    navArgument("uid") { type = NavType.StringType },
                    navArgument("type") { type = NavType.StringType },
                ),
            ) { entry ->
                val uid = entry.arguments?.getString("uid").orEmpty()
                val type = entry.arguments?.getString("type") ?: "followers"
                FollowListScreen(
                    uid = uid,
                    type = type,
                    onBack = { navController.popBackStack() },
                    onOpenProfile = { target -> navController.navigate(Routes.profile(target)) },
                )
            }
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(Routes.WATCHLIST) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private data class BottomItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MovieTrackerBottomBar(
    currentRoute: String?,
    pendingCount: Int,
    onSelect: (String) -> Unit,
) {
    val items = listOf(
        BottomItem(Routes.WATCHLIST, "Watchlist", Icons.Rounded.Bookmarks),
        BottomItem(Routes.SEARCH, "Search", Icons.Rounded.Search),
        BottomItem(Routes.SUGGESTIONS, "Suggestions", Icons.Rounded.Notifications),
        BottomItem(Routes.PROFILE, "Profile", Icons.Rounded.Person),
    )
    NavigationBar(
        containerColor = CinemaSurface,
        contentColor = CinemaText,
        tonalElevation = 0.dp,
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = { onSelect(item.route) },
                icon = {
                    if (item.route == Routes.SUGGESTIONS && pendingCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = CinemaAccent, contentColor = CinemaText) {
                                    Text(pendingCount.toString())
                                }
                            }
                        ) {
                            Icon(item.icon, contentDescription = item.label)
                        }
                    } else {
                        Icon(item.icon, contentDescription = item.label)
                    }
                },
                label = { Text(item.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CinemaAccent,
                    selectedTextColor = CinemaAccent,
                    indicatorColor = CinemaAccent.copy(alpha = 0.15f),
                    unselectedIconColor = CinemaTextMuted,
                    unselectedTextColor = CinemaTextMuted,
                ),
            )
        }
    }
}
