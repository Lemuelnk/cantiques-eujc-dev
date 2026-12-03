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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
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
import com.eujc.cantiques.core.design.rememberAdaptiveLayoutSpec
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
import com.eujc.cantiques.ui.EujcBrandEmblem
import com.eujc.cantiques.ui.MiniAudioPlayerBar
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
    val audioState by vm.audioState.collectAsState()
    val effectiveLocale = vm.i18n.resolveEffectiveLocale(preferences.uiLanguage)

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

    CantiquesTheme(
        themePreference = preferences.theme,
        uiFontPreference = preferences.uiFont,
        effectiveLocale = effectiveLocale,
    ) {
        val colors = LocalCantiquesColors.current
        val adaptive = rememberAdaptiveLayoutSpec()
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: "home"
        val isHymnScreen = currentRoute.startsWith("hymn/")

        val tabs = listOf(
            PwaNavTab("home", vm.tr("nav.home"), Icons.Outlined.Home),
            PwaNavTab("search?q=", vm.tr("nav.search"), Icons.Outlined.Search),
            PwaNavTab("library?domain=", vm.tr("nav.libraryShort"), Icons.Outlined.MenuBook),
            PwaNavTab("more", vm.tr("nav.more"), Icons.Outlined.Menu),
        )

        val isTabSelected: (PwaNavTab) -> Boolean = { tab ->
            when {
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
        }

        val navigateTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val navigateForward: (String) -> Unit = { route ->
            val currentState = navController.currentBackStackEntry?.lifecycle?.currentState
            if (currentState == null || currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        }

        val navigateHymn: (String, String, String?) -> Unit = { catId, routeKey, lang ->
            val base = "hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}"
            val target = if (!lang.isNullOrBlank()) "$base?lang=${Uri.encode(lang)}" else base
            navigateForward(target)
        }

        val popBackSafe: () -> Unit = {
            if (navController.currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                navController.popBackStack()
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (adaptive.useNavigationRail && !isHymnScreen) {
                Surface(
                    color = colors.bgPageTranslucent,
                    shadowElevation = 0.dp,
                ) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        NavigationRail(
                            modifier = Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .displayCutoutPadding()
                                .padding(horizontal = 4.dp),
                            containerColor = Color.Transparent,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            header = {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 10.dp, bottom = 14.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { navigateTab("home") }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    EujcBrandEmblem(isDark = colors.isDark, size = 34.dp)
                                }
                            },
                        ) {
                            tabs.forEach { tab ->
                                val selected = isTabSelected(tab)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = colors.accentPrimary,
                                        selectedTextColor = colors.accentPrimary,
                                        indicatorColor = colors.accentPrimarySoft,
                                        unselectedIconColor = colors.textTertiary,
                                        unselectedTextColor = colors.textTertiary,
                                    ),
                                )
                            }
                        }
                        VerticalDivider(color = colors.borderSoft)
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = colors.bgPage,
                topBar = {
                    if (!isHymnScreen) {
                        PwaTopAppBar(
                            vm = vm,
                            onLogoClick = { navigateTab("home") },
                            showSearchAction = currentRoute.startsWith("category/"),
                            onSearchClick = { navigateTab("search?q=") },
                            showBrandEmblem = !adaptive.useNavigationRail,
                        )
                    }
                },
                bottomBar = {
                    if (!isHymnScreen) {
                        if (!adaptive.useNavigationRail) {
                            Surface(
                                color = colors.bgPageTranslucent,
                                shadowElevation = 0.dp,
                            ) {
                                Column(modifier = Modifier.navigationBarsPadding()) {
                                    if (audioState.currentTrack != null) {
                                        MiniAudioPlayerBar(
                                            vm = vm,
                                            audioState = audioState,
                                            onOpenHymn = { catId, rKey, lang ->
                                                navigateHymn(catId, rKey, lang)
                                            },
                                        )
                                    }
                                    HorizontalDivider(color = colors.borderSoft)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (adaptive.isUltraCompact) 58.dp else 62.dp)
                                            .padding(horizontal = if (adaptive.isUltraCompact) 2.dp else 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        tabs.forEach { tab ->
                                            val selected = isTabSelected(tab)
                                            val tint = if (selected) colors.accentPrimary else colors.textTertiary
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { navigateTab(tab.route) }
                                                    .padding(
                                                        vertical = if (adaptive.isUltraCompact) 6.dp else 7.dp,
                                                        horizontal = 2.dp,
                                                    ),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    tint = tint,
                                                    modifier = Modifier.size(if (adaptive.isUltraCompact) 19.dp else 21.dp),
                                                )
                                                Text(
                                                    text = tab.label,
                                                    fontSize = if (adaptive.isUltraCompact) 10.sp else 11.sp,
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
                        } else if (audioState.currentTrack != null) {
                            Box(modifier = Modifier.navigationBarsPadding()) {
                                MiniAudioPlayerBar(
                                    vm = vm,
                                    audioState = audioState,
                                    onOpenHymn = { catId, rKey, lang ->
                                        navigateHymn(catId, rKey, lang)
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
                                navigateForward("search?q=${Uri.encode(q)}")
                            },
                            onNavigateLibrary = { domain ->
                                navigateForward("library?domain=${Uri.encode(domain.orEmpty())}")
                            },
                            onNavigateCategory = { catId ->
                                navigateForward("category/${Uri.encode(catId)}")
                            },
                            onNavigateHymn = { catId, routeKey, lang ->
                                navigateHymn(catId, routeKey, lang)
                            },
                            onNavigateFavorites = {
                                navigateForward("favorites")
                            },
                            onNavigateHistory = {
                                navigateForward("history")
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
                            onNavigateHymn = { catId, routeKey, lang ->
                                navigateHymn(catId, routeKey, lang)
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
                                navigateForward("category/${Uri.encode(catId)}")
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
                            onBack = popBackSafe,
                            onNavigateHymn = { cId, rKey, lang ->
                                navigateHymn(cId, rKey, lang)
                            },
                        )
                    }

                    composable(
                        route = "hymn/{categoryId}/{routeKey}?lang={lang}",
                        arguments = listOf(
                            navArgument("categoryId") { type = NavType.StringType },
                            navArgument("routeKey") { type = NavType.StringType },
                            navArgument("lang") { type = NavType.StringType; defaultValue = "" },
                        ),
                    ) { entry ->
                        val catId = entry.arguments?.getString("categoryId").orEmpty()
                        val rKey = entry.arguments?.getString("routeKey").orEmpty()
                        val initialLang = entry.arguments?.getString("lang").orEmpty().ifBlank { null }
                        HymnReaderScreen(
                            vm = vm,
                            categoryId = catId,
                            routeKey = rKey,
                            initialLang = initialLang,
                            onBack = popBackSafe,
                            onRedirectHymn = { targetCat, targetKey ->
                                navController.navigate("hymn/${Uri.encode(targetCat)}/${Uri.encode(targetKey)}") {
                                    popUpTo("hymn/{categoryId}/{routeKey}?lang={lang}") { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onOpenCategory = { cId ->
                                navigateForward("category/${Uri.encode(cId)}")
                            },
                            onOpenSearch = {
                                navigateTab("search?q=")
                            },
                        )
                    }

                    composable("more") {
                        MoreScreen(
                            vm = vm,
                            onNavigateFavorites = { navigateForward("favorites") },
                            onNavigateHistory = { navigateForward("history") },
                            onNavigateSettings = { navigateForward("settings") },
                            onNavigateContribute = { navigateForward("contribute") },
                            onNavigateAbout = { navigateForward("about") },
                        )
                    }

                    composable("favorites") {
                        FavoritesScreen(
                            vm = vm,
                            onBack = popBackSafe,
                            onNavigateHymn = { catId, routeKey ->
                                navigateForward("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                            onNavigateLibrary = { navigateTab("library?domain=") },
                        )
                    }

                    composable("history") {
                        HistoryScreen(
                            vm = vm,
                            onBack = popBackSafe,
                            onNavigateHymn = { catId, routeKey ->
                                navigateForward("hymn/${Uri.encode(catId)}/${Uri.encode(routeKey)}")
                            },
                            onNavigateSearch = { navigateTab("search?q=") },
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            vm = vm,
                            onBack = popBackSafe,
                            onNavigateHistory = { navigateForward("history") },
                        )
                    }

                    composable("about") {
                        AboutScreen(
                            vm = vm,
                            onBack = popBackSafe,
                        )
                    }

                    composable("contribute") {
                        ContributeScreen(
                            vm = vm,
                            onBack = popBackSafe,
                        )
                    }
                }
            }
        }
        }
    }
}
