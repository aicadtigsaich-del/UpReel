package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.ThemeWallpaperBackdrop
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateText
import com.example.ui.viewmodel.UpReelViewModel

const val ROUTE_HOME = "home"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_CREATE = "create"
const val ROUTE_NOTIFICATIONS = "notifications"
const val ROUTE_PROFILE = "profile"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_CREATOR_PROFILE = "creator/{userId}"
const val ROUTE_CHAT = "chat/{otherUserId}"
const val ROUTE_VIDEO_PLAYER = "player/{videoId}"

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isCreate: Boolean = false
)

private val bottomTabs = listOf(
    BottomNavTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(ROUTE_DISCOVER, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    BottomNavTab(ROUTE_CREATE, "Create", Icons.Rounded.Add, Icons.Rounded.Add, isCreate = true),
    BottomNavTab(ROUTE_NOTIFICATIONS, "Inbox", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    BottomNavTab(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun UpReelMainScaffold(viewModel: UpReelViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val themeWallpaper by viewModel.themeWallpaper.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    val showPrimaryNavigation = currentRoute in setOf(
        ROUTE_HOME,
        "$ROUTE_DISCOVER?query={query}",
        ROUTE_DISCOVER,
        ROUTE_CREATE,
        ROUTE_NOTIFICATIONS,
        ROUTE_PROFILE
    )

    val showWallpaperBackdrop = themeWallpaper.uri.isNotBlank() &&
        currentRoute !in setOf(ROUTE_HOME, ROUTE_CREATE, ROUTE_VIDEO_PLAYER)

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        if (showWallpaperBackdrop) {
            ThemeWallpaperBackdrop(
                uri = themeWallpaper.uri,
                mediaType = themeWallpaper.mediaType,
                modifier = Modifier.fillMaxSize()
            )
            val baseDim = themeWallpaper.dimAlpha.coerceIn(0.10f, 0.82f)
            val bgColor = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                bgColor.copy(alpha = (baseDim * 0.72f).coerceIn(0.06f, 0.72f)),
                                bgColor.copy(alpha = baseDim),
                                bgColor.copy(alpha = (baseDim + 0.22f).coerceAtMost(0.88f))
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ElectricPurple.copy(alpha = 0.08f),
                                CrimsonRed.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = if (showWallpaperBackdrop) Color.Transparent else MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showPrimaryNavigation && !useRail) {
                    val isDarkFeed = currentRoute == ROUTE_HOME || currentRoute == ROUTE_CREATE
                    NavigationBar(
                        containerColor = when {
                            isDarkFeed -> ObsidianBlack.copy(alpha = 0.96f)
                            showWallpaperBackdrop -> MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        contentColor = if (isDarkFeed) CrispWhite else MaterialTheme.colorScheme.onSurface,
                        windowInsets = NavigationBarDefaults.windowInsets
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab.route == ROUTE_DISCOVER && currentRoute.startsWith(ROUTE_DISCOVER))
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                icon = {
                                    BottomNavIcon(
                                        tab = tab,
                                        selected = selected,
                                        unreadCount = unreadCount
                                    )
                                },
                                label = if (tab.isCreate) null else {
                                    {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrimsonRed,
                                    selectedTextColor = if (isDarkFeed) CrispWhite else MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = SlateText,
                                    unselectedTextColor = SlateText,
                                    indicatorColor = CrimsonRed.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showPrimaryNavigation && useRail) {
                    NavigationRail(
                        containerColor = if (showWallpaperBackdrop) ObsidianSurface.copy(alpha = 0.84f) else ObsidianSurface,
                        contentColor = CrispWhite
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab.route == ROUTE_DISCOVER && currentRoute.startsWith(ROUTE_DISCOVER))
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    BottomNavIcon(
                                        tab = tab,
                                        selected = selected,
                                        unreadCount = unreadCount
                                    )
                                },
                                label = if (tab.isCreate) null else {
                                    { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrimsonRed,
                                    selectedTextColor = CrispWhite,
                                    unselectedIconColor = SlateText,
                                    unselectedTextColor = SlateText,
                                    indicatorColor = CrimsonRed.copy(alpha = 0.18f)
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        HomeFeedScreen(
                            viewModel = viewModel,
                            onOpenCreate = { navigateToTab(ROUTE_CREATE) },
                            onOpenCreatorProfile = { uid ->
                                if (uid == viewModel.currentUserId) navigateToTab(ROUTE_PROFILE)
                                else navController.navigate("creator/$uid")
                            },
                            onHashtagClick = { tag ->
                                navController.navigate("$ROUTE_DISCOVER?query=${Uri.encode("#$tag")}")
                            }
                        )
                    }

                    composable(
                        route = "$ROUTE_DISCOVER?query={query}",
                        arguments = listOf(navArgument("query") { defaultValue = ""; type = NavType.StringType })
                    ) { entry ->
                        val query = entry.arguments?.getString("query").orEmpty()
                        DiscoverScreen(
                            viewModel = viewModel,
                            initialQuery = query,
                            onOpenVideo = { videoId -> navController.navigate("player/$videoId") },
                            onOpenCreatorProfile = { uid ->
                                if (uid == viewModel.currentUserId) navigateToTab(ROUTE_PROFILE)
                                else navController.navigate("creator/$uid")
                            }
                        )
                    }

                    composable(ROUTE_DISCOVER) {
                        DiscoverScreen(
                            viewModel = viewModel,
                            onOpenVideo = { videoId -> navController.navigate("player/$videoId") },
                            onOpenCreatorProfile = { uid ->
                                if (uid == viewModel.currentUserId) navigateToTab(ROUTE_PROFILE)
                                else navController.navigate("creator/$uid")
                            }
                        )
                    }

                    composable(ROUTE_CREATE) {
                        CreateScreen(
                            viewModel = viewModel,
                            onPublished = {
                                navController.navigate(ROUTE_HOME) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_NOTIFICATIONS) {
                        NotificationsScreen(
                            viewModel = viewModel,
                            onOpenVideo = { videoId -> navController.navigate("player/$videoId") },
                            onOpenCreatorProfile = { uid ->
                                if (uid == viewModel.currentUserId) navigateToTab(ROUTE_PROFILE)
                                else navController.navigate("creator/$uid")
                            },
                            onOpenChat = { otherUid -> navController.navigate("chat/$otherUid") }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            viewModel = viewModel,
                            targetUserId = viewModel.currentUserId,
                            isNestedRoute = false,
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            onOpenVideo = { videoId -> navController.navigate("player/$videoId") },
                            onOpenChat = { otherUid -> navController.navigate("chat/$otherUid") },
                            onOpenCreate = { navigateToTab(ROUTE_CREATE) }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = ROUTE_CREATOR_PROFILE,
                        arguments = listOf(navArgument("userId") { type = NavType.StringType })
                    ) { entry ->
                        val uid = entry.arguments?.getString("userId").orEmpty()
                        ProfileScreen(
                            viewModel = viewModel,
                            targetUserId = uid,
                            isNestedRoute = true,
                            onBack = { navController.popBackStack() },
                            onOpenVideo = { videoId -> navController.navigate("player/$videoId") },
                            onOpenChat = { otherUid -> navController.navigate("chat/$otherUid") }
                        )
                    }

                    composable(
                        route = ROUTE_CHAT,
                        arguments = listOf(navArgument("otherUserId") { type = NavType.StringType })
                    ) { entry ->
                        val otherUid = entry.arguments?.getString("otherUserId").orEmpty()
                        ChatScreen(
                            otherUserId = otherUid,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenCreatorProfile = { uid -> navController.navigate("creator/$uid") }
                        )
                    }

                    composable(
                        route = ROUTE_VIDEO_PLAYER,
                        arguments = listOf(navArgument("videoId") { type = NavType.StringType })
                    ) { entry ->
                        val videoId = entry.arguments?.getString("videoId").orEmpty()
                        Box(modifier = Modifier.fillMaxSize()) {
                            HomeFeedScreen(
                                viewModel = viewModel,
                                initialVideoId = videoId,
                                onOpenCreate = { navigateToTab(ROUTE_CREATE) },
                                onOpenCreatorProfile = { uid ->
                                    if (uid == viewModel.currentUserId) navigateToTab(ROUTE_PROFILE)
                                    else navController.navigate("creator/$uid")
                                },
                                onHashtagClick = { tag ->
                                    navController.navigate("$ROUTE_DISCOVER?query=${Uri.encode("#$tag")}")
                                }
                            )
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .padding(start = 8.dp, top = 56.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.65f))
                                    .align(Alignment.TopStart)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = CrispWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavIcon(
    tab: BottomNavTab,
    selected: Boolean,
    unreadCount: Int
) {
    if (tab.isCreate) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(listOf(CrimsonRed, ElectricPurple))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create Short",
                tint = CrispWhite,
                modifier = Modifier.size(24.dp)
            )
        }
    } else if (tab.route == ROUTE_NOTIFICATIONS && unreadCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = CrimsonRed, contentColor = CrispWhite) {
                    Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label
            )
        }
    } else {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label
        )
    }
}
