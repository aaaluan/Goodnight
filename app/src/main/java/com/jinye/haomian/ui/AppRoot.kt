package com.jinye.haomian.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jinye.haomian.ui.components.glassSurface
import com.jinye.haomian.ui.components.glassTintColor
import com.jinye.haomian.ui.screens.HistoryScreen
import com.jinye.haomian.ui.screens.HomeScreen
import com.jinye.haomian.ui.screens.SettingsScreen
import com.jinye.haomian.ui.screens.StatsScreen
import com.jinye.haomian.ui.theme.LiquidBackground
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch

@Composable
fun AppRoot(vm: AppViewModel) {
    val backdrop = rememberLayerBackdrop()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Destination.HOME.route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    LiquidBackground(backdrop = backdrop) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = LocalGoodnightPalette.current.textPrimary,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data -> GlassSnackbar(data) }
            },
            bottomBar = {
                GlassBottomBar(
                    backdrop = backdrop,
                    currentRoute = currentRoute,
                    onSelect = { destination ->
                        if (destination.route != currentRoute) {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Destination.HOME.route,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(260)) },
                exitTransition = { fadeOut(animationSpec = tween(160)) },
                popEnterTransition = { fadeIn(animationSpec = tween(260)) },
                popExitTransition = { fadeOut(animationSpec = tween(160)) },
            ) {
                composable(Destination.HOME.route) { HomeScreen(vm, backdrop, showMessage) }
                composable(Destination.HISTORY.route) { HistoryScreen(vm, backdrop) }
                composable(Destination.STATS.route) { StatsScreen(vm, backdrop) }
                composable(Destination.SETTINGS.route) { SettingsScreen(vm, backdrop, showMessage) }
            }
        }
    }
}

@Composable
private fun GlassSnackbar(data: SnackbarData) {
    val palette = LocalGoodnightPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.textPrimary.copy(alpha = 0.94f),
        contentColor = palette.background,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun GlassBottomBar(
    backdrop: Backdrop,
    currentRoute: String,
    onSelect: (Destination) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .glassSurface(
                    backdrop = backdrop,
                    shape = shape,
                    tint = glassTintColor(),
                    borderColor = palette.glassBorder,
                    blurRadius = 14.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 18.dp,
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Destination.entries.forEach { destination ->
                val selected = destination.route == currentRoute
                val background by animateColorAsState(
                    targetValue = if (selected) palette.primary.copy(alpha = 0.20f) else Color.Transparent,
                    animationSpec = tween(220),
                    label = "nav_bg",
                )
                val foreground by animateColorAsState(
                    targetValue = if (selected) palette.primary else palette.textSecondary,
                    animationSpec = tween(220),
                    label = "nav_fg",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(background)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(destination) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.icon,
                        contentDescription = destination.label,
                        tint = foreground,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = foreground,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
