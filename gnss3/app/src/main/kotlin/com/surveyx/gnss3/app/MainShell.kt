package com.surveyx.gnss3.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.surveyx.gnss3.designsystem.SxIcons

/** The four tabs, never more */
enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", SxIcons.Home), SURVEY("survey", "Survey", SxIcons.Survey), MAP("map", "Map", SxIcons.Map), STAKE("stake", "Stake", SxIcons.Stake);
    companion object { fun of(route: String?) = entries.firstOrNull { route?.startsWith(it.route) == true } }
}

@Composable
fun MainShell(current: Tab, onTab: (Tab) -> Unit, content: @Composable () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = androidx.compose.ui.unit.Dp(0f)) {
            Tab.entries.forEach { t ->
                NavigationBarItem(selected = t == current, onClick = { onTab(t) }, icon = { Icon(t.icon, null) }, label = { Text(t.label, style = MaterialTheme.typography.labelLarge) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary, indicatorColor = MaterialTheme.colorScheme.primaryContainer))
            }
        }
    }) { pad -> Box(Modifier.fillMaxSize().padding(pad)) { content() } }
}
