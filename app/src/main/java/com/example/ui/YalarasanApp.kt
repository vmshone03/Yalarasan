package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.local.ArticleEntity
import com.example.data.preferences.LaunchTab
import com.example.data.preferences.ThemeMode
import com.example.ui.screens.ArticleDetailScreen
import com.example.ui.screens.HeadlinesScreen
import com.example.ui.screens.PortalScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.YalarasanTheme
import kotlinx.coroutines.launch

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PORTAL(
        labelRes = R.string.nav_portal,
        selectedIcon = Icons.Filled.Public,
        unselectedIcon = Icons.Outlined.Public,
        testTag = "nav_tab_portal"
    ),
    HEADLINES(
        labelRes = R.string.nav_headlines,
        selectedIcon = Icons.Filled.Newspaper,
        unselectedIcon = Icons.Outlined.Newspaper,
        testTag = "nav_tab_headlines"
    ),
    SAVED(
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_tab_saved"
    ),
    SETTINGS(
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
}

@Composable
fun YalarasanApp(
    viewModel: YalarasanViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val feedState by viewModel.feedUiState.collectAsStateWithLifecycle()
    val portalState by viewModel.portalState.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedItems.collectAsStateWithLifecycle()
    val savedUrls by viewModel.savedUrls.collectAsStateWithLifecycle()
    val savedSearchQuery by viewModel.savedSearchQuery.collectAsStateWithLifecycle()
    val cachedArticleCount by viewModel.cachedArticleCount.collectAsStateWithLifecycle()

    val isDark = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var activeTab by rememberSaveable { mutableStateOf(AppTab.PORTAL) }
    var initializedStartTab by rememberSaveable { mutableStateOf(false) }
    var activeArticle by remember { mutableStateOf<ArticleEntity?>(null) }

    LaunchedEffect(preferences.launchTab) {
        if (!initializedStartTab) {
            activeTab = when (preferences.launchTab) {
                LaunchTab.PORTAL -> AppTab.PORTAL
                LaunchTab.HEADLINES -> AppTab.HEADLINES
            }
            initializedStartTab = true
        }
    }

    YalarasanTheme(darkTheme = isDark) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useNavigationRail = maxWidth >= 600.dp
            val isReaderOpen = activeArticle != null

            if (!isReaderOpen && activeTab != AppTab.PORTAL) {
                BackHandler {
                    activeTab = AppTab.PORTAL
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail && !isReaderOpen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Vertical + WindowInsetsSides.Start
                                )
                            )
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        savedCount = savedItems.size
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = if (useNavigationRail) {
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Vertical + WindowInsetsSides.End
                        )
                    } else {
                        WindowInsets.safeDrawing
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail && !isReaderOpen) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                savedCount = savedItems.size
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // Keep PortalScreen mounted so the WebView preserves live browsing state across tabs
                        PortalScreen(
                            portalState = portalState,
                            isPortalVisible = activeTab == AppTab.PORTAL && !isReaderOpen,
                            textScale = preferences.readerTextScale,
                            savedUrls = savedUrls,
                            onUpdateNavigationState = { url, title, progress, loading, back, forward, err, msg ->
                                viewModel.updatePortalNavigationState(
                                    currentUrl = url,
                                    currentTitle = title,
                                    progress = progress,
                                    isLoading = loading,
                                    canGoBack = back,
                                    canGoForward = forward,
                                    hasError = err,
                                    errorMessage = msg
                                )
                            },
                            onLoadUrl = { url -> viewModel.loadPortalUrl(url) },
                            onToggleBookmark = { url, title ->
                                viewModel.toggleWebPageBookmark(url, title) { saved ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(
                                                if (saved) R.string.portal_saved_toast
                                                else R.string.portal_removed_toast
                                            )
                                        )
                                    }
                                }
                            },
                            onNavigateToSaved = { activeTab = AppTab.SAVED },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Active non-portal tab overlays cleanly without losing WebView state
                        if (activeTab != AppTab.PORTAL) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                awaitPointerEvent()
                                            }
                                        }
                                    }
                            ) {
                                when (activeTab) {
                                    AppTab.HEADLINES -> {
                                        HeadlinesScreen(
                                            feedState = feedState,
                                            savedUrls = savedUrls,
                                            onSearchChange = viewModel::updateFeedSearch,
                                            onSelectCategory = viewModel::selectFeedCategory,
                                            onRefresh = viewModel::refreshFeed,
                                            onOpenArticle = { article -> activeArticle = article },
                                            onToggleBookmark = { article ->
                                                viewModel.toggleArticleBookmark(article) { saved ->
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            context.getString(
                                                                if (saved) R.string.portal_saved_toast
                                                                else R.string.portal_removed_toast
                                                            )
                                                        )
                                                    }
                                                }
                                            },
                                            onOpenLivePortal = { activeTab = AppTab.PORTAL }
                                        )
                                    }

                                    AppTab.SAVED -> {
                                        SavedScreen(
                                            savedItems = savedItems,
                                            searchQuery = savedSearchQuery,
                                            onSearchChange = viewModel::updateSavedSearch,
                                            onOpenSavedItem = { item ->
                                                if (item.isArticle && item.contentPlain.isNotBlank()) {
                                                    activeArticle = ArticleEntity(
                                                        id = "saved_${item.url.hashCode()}",
                                                        title = item.title,
                                                        excerpt = item.excerpt,
                                                        contentPlain = item.contentPlain,
                                                        url = item.url,
                                                        imageUrl = item.imageUrl,
                                                        category = item.category,
                                                        author = item.author,
                                                        publishedAt = item.publishedAt,
                                                        fetchedAt = item.savedAt
                                                    )
                                                } else {
                                                    viewModel.loadPortalUrl(item.url)
                                                    activeTab = AppTab.PORTAL
                                                }
                                            },
                                            onRemoveSavedItem = { item ->
                                                viewModel.removeSavedItem(item.url)
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = context.getString(R.string.portal_removed_toast),
                                                        actionLabel = context.getString(R.string.saved_undo),
                                                        duration = SnackbarDuration.Short
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        viewModel.restoreSavedItem(item)
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    AppTab.SETTINGS -> {
                                        SettingsScreen(
                                            preferences = preferences,
                                            cachedArticleCount = cachedArticleCount,
                                            onSelectTheme = viewModel::setThemeMode,
                                            onSelectTextScale = viewModel::setReaderTextScale,
                                            onSelectLaunchTab = viewModel::setLaunchTab,
                                            onClearCache = {
                                                viewModel.clearArticleCache()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        context.getString(R.string.settings_cache_cleared)
                                                    )
                                                }
                                            }
                                        )
                                    }

                                    AppTab.PORTAL -> Unit
                                }
                            }
                        }

                        // Native Article Reader Screen
                        activeArticle?.let { article ->
                            ArticleDetailScreen(
                                article = article,
                                textScale = preferences.readerTextScale,
                                isBookmarked = savedUrls.contains(article.url),
                                onBack = { activeArticle = null },
                                onToggleBookmark = { target ->
                                    viewModel.toggleArticleBookmark(target) { saved ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(
                                                    if (saved) R.string.portal_saved_toast
                                                    else R.string.portal_removed_toast
                                                )
                                            )
                                        }
                                    }
                                },
                                onOpenInPortal = { url ->
                                    activeArticle = null
                                    viewModel.loadPortalUrl(url)
                                    activeTab = AppTab.PORTAL
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    savedCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AppTab.SAVED && savedCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(text = if (savedCount > 99) "99+" else savedCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(tab.labelRes)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(tab.labelRes)
        )
    }
}
