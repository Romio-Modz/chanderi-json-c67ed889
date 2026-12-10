// language: Kotlin, file: ui/navigation/AppNav.kt, target: Jetpack Compose Navigation
package com.romio.remotecontrol.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.AppViewModelFactory
import com.romio.remotecontrol.ui.components.LiquidBackground
import com.romio.remotecontrol.ui.components.isDarkGlass
import com.romio.remotecontrol.ui.screens.DashboardScreen
import com.romio.remotecontrol.ui.screens.GithubManagerScreen
import com.romio.remotecontrol.ui.screens.ProjectEditScreen
import com.romio.remotecontrol.ui.screens.ProjectsScreen
import com.romio.remotecontrol.ui.screens.SettingsScreen
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Violet

object Routes {
    const val DASHBOARD = "dashboard"
    const val PROJECTS = "projects"
    const val PROJECT_EDIT = "project_edit/{id}"
    const val GITHUB = "github"
    const val SETTINGS = "settings"

    fun projectEdit(id: String): String = "project_edit/$id"
}

private data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomItems = listOf(
    NavItem(Routes.DASHBOARD, "Home", Icons.Rounded.Dashboard),
    NavItem(Routes.PROJECTS, "JSON", Icons.Rounded.DataObject),
    NavItem(Routes.GITHUB, "GitHub", Icons.Rounded.Cloud),
    NavItem(Routes.SETTINGS, "Settings", Icons.Rounded.Settings)
)

@Composable
fun RomioNav(container: AppContainer) {
    val navController = rememberNavController()
    val factory = AppViewModelFactory(container)
    val settings by container.settings.state.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = bottomItems.any { it.route == currentRoute }

    val animations = settings.animations

    val navigateTo: (String) -> Unit = { route ->
        when {
            // Home is the graph root: pop back to it instead of pushing a new copy.
            route == Routes.DASHBOARD ->
                navController.popBackStack(Routes.DASHBOARD, inclusive = false)
            route == currentRoute -> Unit
            bottomItems.any { it.route == route } ->
                navController.navigate(route) {
                    popUpTo(Routes.DASHBOARD) { inclusive = false }
                    launchSingleTop = true
                }
            else -> navController.navigate(route)
        }
    }

    LiquidBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBar) {
                    GlassBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateTo
                    )
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                modifier = Modifier.padding(padding),
                enterTransition = {
                    if (animations) {
                        fadeIn(tween(220)) + slideInHorizontally(tween(280)) { it / 10 }
                    } else EnterTransition.None
                },
                exitTransition = {
                    if (animations) fadeOut(tween(150)) else ExitTransition.None
                },
                popEnterTransition = {
                    if (animations) {
                        fadeIn(tween(220)) + slideInHorizontally(tween(280)) { -it / 10 }
                    } else EnterTransition.None
                },
                popExitTransition = {
                    if (animations) {
                        fadeOut(tween(150)) + slideOutHorizontally(tween(220)) { it / 12 }
                    } else ExitTransition.None
                }
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        factory = factory,
                        onNavigate = navigateTo
                    )
                }
                composable(Routes.PROJECTS) {
                    ProjectsScreen(
                        factory = factory,
                        onOpenProject = { id ->
                            navController.navigate(Routes.projectEdit(id))
                        }
                    )
                }
                composable(
                    route = Routes.PROJECT_EDIT,
                    arguments = listOf(
                        navArgument("id") { type = NavType.StringType }
                    )
                ) { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    ProjectEditScreen(
                        factory = factory,
                        projectId = id,
                        onBack = { navController.popBackStack() },
                        onOpenGithub = { navController.navigate(Routes.GITHUB) }
                    )
                }
                composable(Routes.GITHUB) {
                    GithubManagerScreen(
                        factory = factory,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        factory = factory,
                        onBack = { navController.popBackStack() },
                        onOpenGithub = { navController.navigate(Routes.GITHUB) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassBottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    val dark = isDarkGlass()
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    if (dark) {
                        listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.035f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.65f))
                    }
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent,
                        Cyan.copy(alpha = 0.16f)
                    )
                ),
                RoundedCornerShape(26.dp)
            )
            .padding(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomItems.forEach { item ->
                val selected = currentRoute == item.route
                val interaction = remember { MutableInteractionSource() }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { onNavigate(item.route) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .then(
                                    if (selected) {
                                        Modifier
                                            .background(Violet.copy(alpha = 0.15f))
                                            .border(
                                                1.dp,
                                                Violet.copy(alpha = 0.70f),
                                                RoundedCornerShape(50)
                                            )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onNavigate(item.route) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                item.icon,
                                contentDescription = item.label,
                                tint = if (selected) Violet
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
