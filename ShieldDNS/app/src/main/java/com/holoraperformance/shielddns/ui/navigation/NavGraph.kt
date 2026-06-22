package com.holoraperformance.shielddns.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.holoraperformance.shielddns.ui.screens.AboutScreen
import com.holoraperformance.shielddns.ui.screens.BlocklistsScreen
import com.holoraperformance.shielddns.ui.screens.ChainsScreen
import com.holoraperformance.shielddns.ui.screens.DashboardScreen
import com.holoraperformance.shielddns.ui.screens.DnsScreen
import com.holoraperformance.shielddns.ui.screens.FirewallScreen
import com.holoraperformance.shielddns.ui.screens.LogsScreen
import com.holoraperformance.shielddns.ui.screens.OnboardingScreen
import com.holoraperformance.shielddns.ui.screens.ProtectionScreen
import com.holoraperformance.shielddns.ui.screens.SettingsScreen
import com.holoraperformance.shielddns.ui.screens.StatisticsScreen
import com.holoraperformance.shielddns.ui.screens.WhitelistScreen
import kotlin.reflect.KClass

private data class TabItem(val dest: Dest, val label: String, val icon: ImageVector, val route: KClass<out Dest>)

private val TABS = listOf(
    TabItem(Dest.Dashboard, "Dashboard", Icons.Filled.Shield, Dest.Dashboard::class),
    TabItem(Dest.Chains, "Chains", Icons.Filled.Link, Dest.Chains::class),
    TabItem(Dest.Logs, "Logs", Icons.AutoMirrored.Filled.List, Dest.Logs::class),
    TabItem(Dest.Statistics, "Stats", Icons.Filled.BarChart, Dest.Statistics::class),
    TabItem(Dest.Settings, "Settings", Icons.Filled.Settings, Dest.Settings::class),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShieldNavGraph(
    startWithOnboarding: Boolean,
    onEnableProtection: () -> Unit,
    onDisableProtection: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val onboarding = currentDest?.hasRoute(Dest.Onboarding::class) == true
    val isRoot = TABS.any { currentDest?.hasRoute(it.route) == true }

    Scaffold(
        topBar = {
            if (!onboarding) {
                TopAppBar(
                    title = { Text(titleFor(currentDest)) },
                    navigationIcon = {
                        if (!isRoot) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (!onboarding) {
                NavigationBar {
                    TABS.forEach { tab ->
                        val selected = currentDest?.hasRoute(tab.route) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.dest) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (startWithOnboarding) Dest.Onboarding else Dest.Dashboard,
            modifier = Modifier.padding(padding),
        ) {
            composable<Dest.Onboarding> {
                OnboardingScreen(
                    onEnableProtection = onEnableProtection,
                    onComplete = {
                        navController.navigate(Dest.Dashboard) {
                            popUpTo(Dest.Onboarding) { inclusive = true }
                        }
                    },
                )
            }
            composable<Dest.Dashboard> {
                DashboardScreen(
                    onEnableProtection = onEnableProtection,
                    onDisableProtection = onDisableProtection,
                    onNavigate = { navController.navigate(it) },
                )
            }
            composable<Dest.Chains> { ChainsScreen() }
            composable<Dest.Logs> { LogsScreen() }
            composable<Dest.Statistics> { StatisticsScreen() }
            composable<Dest.Settings> { SettingsScreen(onNavigate = { navController.navigate(it) }) }
            composable<Dest.Protection> { ProtectionScreen() }
            composable<Dest.Dns> { DnsScreen() }
            composable<Dest.Blocklists> { BlocklistsScreen() }
            composable<Dest.Firewall> { FirewallScreen() }
            composable<Dest.Whitelist> { WhitelistScreen() }
            composable<Dest.About> { AboutScreen() }
        }
    }
}

private fun titleFor(dest: NavDestination?): String = when {
    dest == null -> "ShieldDNS"
    dest.hasRoute(Dest.Dashboard::class) -> "ShieldDNS"
    dest.hasRoute(Dest.Chains::class) -> "Redirect chains"
    dest.hasRoute(Dest.Logs::class) -> "Logs"
    dest.hasRoute(Dest.Statistics::class) -> "Statistics"
    dest.hasRoute(Dest.Settings::class) -> "Settings"
    dest.hasRoute(Dest.Protection::class) -> "Protection"
    dest.hasRoute(Dest.Dns::class) -> "DNS"
    dest.hasRoute(Dest.Blocklists::class) -> "Blocklists"
    dest.hasRoute(Dest.Firewall::class) -> "Firewall"
    dest.hasRoute(Dest.Whitelist::class) -> "Whitelist"
    dest.hasRoute(Dest.About::class) -> "About"
    else -> "ShieldDNS"
}
