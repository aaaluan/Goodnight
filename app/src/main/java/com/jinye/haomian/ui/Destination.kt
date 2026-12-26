package com.jinye.haomian.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class Destination(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME("home", "首页", Icons.Outlined.Bedtime, Icons.Rounded.Bedtime),
    HISTORY("history", "历史", Icons.Outlined.History, Icons.Rounded.History),
    STATS("stats", "统计", Icons.Outlined.BarChart, Icons.Rounded.BarChart),
    SETTINGS("settings", "设置", Icons.Outlined.Settings, Icons.Rounded.Settings),
}
