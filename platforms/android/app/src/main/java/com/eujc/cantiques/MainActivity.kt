package com.eujc.cantiques

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.eujc.cantiques.feature.AboutScreen
import com.eujc.cantiques.feature.CategoryScreen
import com.eujc.cantiques.feature.ContributeScreen
import com.eujc.cantiques.feature.FavoritesScreen
import com.eujc.cantiques.feature.HistoryScreen
import com.eujc.cantiques.feature.HomeScreen
import com.eujc.cantiques.feature.HymnReaderScreen
import com.eujc.cantiques.feature.LibraryScreen
import com.eujc.cantiques.feature.MoreScreen
import com.eujc.cantiques.feature.SearchScreen
import com.eujc.cantiques.feature.SettingsScreen
import com.eujc.cantiques.ui.PwaTopAppBar

private data class PwaNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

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
        val isHymnScreen = currentRoute.startsWith("hymn/")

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
            topBar = {
                if (!isHymnScreen) {
                    PwaTopAppBar(
                        vm = vm,
                        onLogoClick = { navigateTab("home") },
                        showSearchAction = currentRoute.startsWith("category/"),
                        onSearchClick = { navigateTab("search?q=") },
                    )
                }
            },
            bottomBar = {
                if (!isHymnScreen) {
                    val tabs = listOf(
                        PwaNavTab("home", vm.t("nav.home"), Icons.Outlined.Home),
                        PwaNavTab("search?q=", vm.t("nav.search"), Icons.Outlined.Search),
                        PwaNavTab("library?domain=", vm.t("nav.libraryShort"), Icons.Outlined.MenuBook),
                        PwaNavTab("more", vm.t("nav.more"), Icons.Outlined.Menu),
                    )
                    Surface(
                        color = colors.bgPageTranslucent,
                        shadowElevation = 0.dp,
                    ) {
                        Column(modifier = Modifier.navigationBarsPadding()) {
                            HorizontalDivider(color = colors.borderSoft)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp)
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                tabs.forEach { tab ->
                                    val selected = when {
                                        tab.route == "home" -> currentRoute == "home"
                                        tab.route.startsWith("search") -> currentRoute.startsWith("search")
                                        tab.route.startsWith("library") ->
                                            currentRoute.startsWith("library") || currentRoute.startsWith("category/")
                                        tab.route == "more" -> currentRoute in setOf(
                                            "more",
                                            "favorites",
                                            "history",
                                            "settings",
                                            "about",
                                            "contribute",
                                        )
                                        else -> currentRoute == tab.route
                                    }
                                    val tint = if (selected) colors.accentPrimary else colors.textTertiary
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { navigateTab(tab.route) }
                                            .padding(vertical = 7.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = tint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = tint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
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
                            onNavigateCategory = { catId ->
                                navController.navigate("category/${Uri.encode(catId)}")
                            },
                            onNavigateHymn = { catId, routeKey ->
                                navController.navigate("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                            onNavigateFavorites = {
                                navController.navigate("favorites")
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
                            onOpenSearch = {
                                navigateTab("search?q=")
                            },
                        )
                    }

                    composable("more") {
                        MoreScreen(
                            vm = vm,
                            onNavigateFavorites = { navController.navigate("favorites") },
                            onNavigateHistory = { navController.navigate("history") },
                            onNavigateSettings = { navController.navigate("settings") },
                            onNavigateContribute = { navController.navigate("contribute") },
                            onNavigateAbout = { navController.navigate("about") },
                        )
                    }

                    composable("favorites") {
                        FavoritesScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onNavigateHymn = { catId, routeKey ->
                                navController.navigate("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                            onNavigateLibrary = { navigateTab("library?domain=") },
                        )
                    }

                    composable("history") {
                        HistoryScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onNavigateHymn = { catId, routeKey ->
                                navController.navigate("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                            onNavigateSearch = { navigateTab("search?q=") },
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                            onNavigateHistory = { navController.navigate("history") },
                        )
                    }

                    composable("about") {
                        AboutScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("contribute") {
                        ContributeScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
