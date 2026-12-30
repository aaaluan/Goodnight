package com.jinye.haomian.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    val homeRequests by vm.homeRequests.collectAsStateWithLifecycle()
    LaunchedEffect(homeRequests) {
        if (homeRequests > 0 && currentRoute != Destination.HOME.route) {
            navController.navigate(Destination.HOME.route) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                launchSingleTop = true
            }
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
            // Tablets, foldables and Android 16 large-screen windows (which ignore the portrait
            // lock) get a centered column instead of cards stretched across the whole screen.
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Destination.HOME.route,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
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

private val NavTabWidth = 60.dp
private val NavBarHeight = 50.dp
private val NavBarPadding = 6.dp
private val ContentMaxWidth = 560.dp

@Composable
private fun GlassBottomBar(
    backdrop: Backdrop,
    currentRoute: String,
    onSelect: (Destination) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val destinations = Destination.entries
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val capsuleShape = RoundedCornerShape(percent = 50)
    val lensOffset by animateDpAsState(
        targetValue = NavTabWidth * selectedIndex,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "nav_lens_offset",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 16.dp,
                    shape = capsuleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.10f),
                    spotColor = Color.Black.copy(alpha = 0.16f),
                )
                .glassSurface(
                    backdrop = backdrop,
                    shape = capsuleShape,
                    tint = glassTintColor(),
                    borderColor = palette.glassBorder,
                    blurRadius = 16.dp,
                    refractionHeight = 12.dp,
                    refractionAmount = 22.dp,
                )
                .padding(NavBarPadding),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = lensOffset)
                    .width(NavTabWidth)
                    .height(NavBarHeight)
                    .clip(capsuleShape)
                    .background(palette.primary.copy(alpha = if (palette.isDark) 0.24f else 0.18f))
                    .border(1.dp, palette.primary.copy(alpha = 0.32f), capsuleShape),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                destinations.forEachIndexed { index, destination ->
                    NavTabItem(
                        destination = destination,
                        selected = index == selectedIndex,
                        onClick = { onSelect(destination) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavTabItem(
    destination: Destination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "nav_tab_press",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow),
        label = "nav_tab_icon_scale",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.textSecondary,
        animationSpec = tween(220),
        label = "nav_tab_fg",
    )
    Column(
        modifier = Modifier
            .width(NavTabWidth)
            .height(NavBarHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(percent = 50))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (selected) destination.selectedIcon else destination.icon,
            contentDescription = destination.label,
            tint = foreground,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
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
