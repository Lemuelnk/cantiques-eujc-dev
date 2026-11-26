package com.eujc.cantiques

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eujc.cantiques.core.design.CantiquesTheme
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.feature.CategoryScreen
import com.eujc.cantiques.feature.FavoritesScreen
import com.eujc.cantiques.feature.HistoryScreen
import com.eujc.cantiques.feature.HomeScreen
import com.eujc.cantiques.feature.HymnReaderScreen
import com.eujc.cantiques.feature.LibraryScreen
import com.eujc.cantiques.feature.SearchScreen
import com.eujc.cantiques.feature.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CantiquesApp()
        }
    }
}

@Composable
fun CantiquesApp(vm: CantiquesAppViewModel = viewModel()) {
    val context = LocalContext.current
    val preferences by vm.preferences.collectAsState()
    val otaState by vm.otaState.collectAsState()

    LaunchedEffect(otaState.pendingInstallIntent, otaState.pendingPermissionIntent) {
        val perm = otaState.pendingPermissionIntent
        val install = otaState.pendingInstallIntent
        if (perm != null) {
            vm.consumePendingIntents()
            context.startActivity(perm)
        } else if (install != null) {
            vm.consumePendingIntents()
            context.startActivity(install)
        }
    }

    CantiquesTheme(themePreference = preferences.theme) {
        val colors = LocalCantiquesColors.current
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: "home"
        val showBottomBar = !currentRoute.startsWith("hymn/")

        val navigateTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            containerColor = colors.bgPage,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(containerColor = colors.bgElevated) {
                        val tabs = listOf(
                            Triple("home", vm.t("nav.home"), Icons.Outlined.Home),
                            Triple("search?q=", vm.t("nav.search"), Icons.Outlined.Search),
                            Triple("library?domain=", vm.t("nav.libraryShort"), Icons.Outlined.LibraryBooks),
                            Triple("favorites", vm.t("nav.favorites"), Icons.Outlined.FavoriteBorder),
                            Triple("settings", vm.t("nav.settings"), Icons.Outlined.Settings),
                        )
                        tabs.forEach { (route, label, icon) ->
                            val selected = when {
                                route == "home" -> currentRoute == "home"
                                route.startsWith("search") -> currentRoute.startsWith("search")
                                route.startsWith("library") -> currentRoute.startsWith("library") || currentRoute.startsWith("category/")
                                else -> currentRoute == route
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "home",
                ) {
                    composable("home") {
                        HomeScreen(
                            vm = vm,
                            onNavigateSearch = { q ->
                                navController.navigate("search?q=${Uri.encode(q)}")
                            },
                            onNavigateLibrary = { domain ->
                                navController.navigate("library?domain=${Uri.encode(domain.orEmpty())}")
                            },
                            onNavigateHymn = { catId, routeKey ->
                                navController.navigate("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                            onNavigateHistory = {
                                navController.navigate("history")
                            },
                        )
                    }

                    composable(
                        route = "search?q={q}",
                        arguments = listOf(navArgument("q") { type = NavType.StringType; defaultValue = "" }),
                    ) { entry ->
                        val initialQ = entry.arguments?.getString("q").orEmpty()
                        SearchScreen(
                            vm = vm,
                            initialQuery = initialQ,
                            onNavigateHymn = { catId, routeKey ->
                                navController.navigate("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                        )
                    }

                    composable(
                        route = "library?domain={domain}",
                        arguments = listOf(navArgument("domain") { type = NavType.StringType; defaultValue = "" }),
                    ) { entry ->
                        val domain = entry.arguments?.getString("domain").orEmpty().ifBlank { null }
                        LibraryScreen(
                            vm = vm,
                            initialDomain = domain,
                            onNavigateCategory = { catId ->
                                navController.navigate("category/${Uri.encode(catId)}")
                            },
                        )
                    }

                    composable(
                        route = "category/{categoryId}",
                        arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                    ) { entry ->
                        val catId = entry.arguments?.getString("categoryId").orEmpty()
                        CategoryScreen(
                            vm = vm,
                            categoryId = catId,
                            onBack = { navController.popBackStack() },
                            onNavigateHymn = { cId, rKey ->
                                navController.navigate("hymn/${Uri.encode(cId)}/${Uri.encode(rKey)}")
                            },
                        )
                    }

                    composable(
                        route = "hymn/{categoryId}/{routeKey}",
                        arguments = listOf(
                            navArgument("categoryId") { type = NavType.StringType },
                            navArgument("routeKey") { type = NavType.StringType },
                        ),
                    ) { entry ->
                        val catId = entry.arguments?.getString("categoryId").orEmpty()
                        val rKey = entry.arguments?.getString("routeKey").orEmpty()
                        HymnReaderScreen(
                            vm = vm,
                            categoryId = catId,
                            routeKey = rKey,
                            onBack = { navController.popBackStack() },
                            onRedirectHymn = { targetCat, targetKey ->
                                navController.navigate("hymn/${Uri.encode(targetCat)}/${Uri.encode(targetKey)}") {
                                    popUpTo("hymn/{categoryId}/{routeKey}") { inclusive = true }
                                }
                            },
                            onOpenCategory = { cId ->
                                navController.navigate("category/${Uri.encode(cId)}")
                            },
                        )
                    }

                    composable("favorites") {
                        FavoritesScreen(
                            vm = vm,
                            onNavigateHymn = { catId, routeKey ->
                                navController.navigate("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                            onNavigateLibrary = { navigateTab("library?domain=") },
                        )
                    }

                    composable("history") {
                        HistoryScreen(
                            vm = vm,
                            onNavigateHymn = { catId, routeKey ->
                                navController.navigate("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            vm = vm,
                            onNavigateHistory = { navController.navigate("history") },
                        )
                    }
                }
            }
        }
    }
}
