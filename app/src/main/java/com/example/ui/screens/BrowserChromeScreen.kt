package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.UrlResolver
import com.example.browser.WebViewPool
import com.example.data.local.BookmarkEntity
import com.example.data.model.AppScreen
import com.example.data.model.AppSettings
import com.example.data.model.BrowserSession
import com.example.data.model.BrowserTab
import com.example.data.model.EngineCapabilities
import com.example.i18n.appString
import com.example.ui.FindState

@Composable
fun BrowserChromeScreen(
    tab: BrowserTab,
    session: BrowserSession,
    tabCount: Int,
    settings: AppSettings,
    capabilities: EngineCapabilities,
    bookmarks: List<BookmarkEntity>,
    findState: FindState,
    darkMode: Boolean,
    webViewPool: WebViewPool,
    onNavigate: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onRefreshOrStop: () -> Unit,
    onHome: () -> Unit,
    onOpenScreen: (AppScreen) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onQuickRandomize: () -> Unit,
    onOpenFind: () -> Unit,
    onCloseFind: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val omniboxFocus = remember { FocusRequester() }

    var isOmniboxFocused by remember { mutableStateOf(false) }
    var omniboxText by remember { mutableStateOf(if (tab.isInternalPage) "" else tab.url) }
    var menuExpanded by remember { mutableStateOf(false) }

    val isBookmarked = remember(bookmarks, tab.url) {
        !tab.isInternalPage && bookmarks.any { it.url == tab.url }
    }

    LaunchedEffect(tab.id, tab.url, isOmniboxFocused) {
        if (!isOmniboxFocused) {
            omniboxText = if (tab.isInternalPage) "" else tab.url
        }
    }

    val copiedMsg = appString(R.string.menu_url_copied)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // ---- Top Chrome-style Toolbar ----
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
        ) {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Omnibox pill
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (isOmniboxFocused) 1.5.dp else 1.dp,
                            color = if (isOmniboxFocused) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    tab.isInternalPage && tab.isIncognito -> Icons.Rounded.VisibilityOff
                                    tab.isInternalPage -> Icons.Rounded.Shield
                                    UrlResolver.isSecureHttps(tab.url) -> Icons.Rounded.Lock
                                    else -> Icons.Rounded.LockOpen
                                },
                                contentDescription = when {
                                    tab.isInternalPage -> appString(R.string.security_local)
                                    UrlResolver.isSecureHttps(tab.url) -> appString(R.string.security_https)
                                    else -> appString(R.string.security_http)
                                },
                                tint = when {
                                    tab.isInternalPage && session.config.isRandomized -> MaterialTheme.colorScheme.primary
                                    UrlResolver.isSecureHttps(tab.url) -> MaterialTheme.colorScheme.primary
                                    tab.isInternalPage -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.tertiary
                                },
                                modifier = Modifier.size(18.dp),
                            )

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (omniboxText.isEmpty() && !isOmniboxFocused) {
                                    Text(
                                        text = if (tab.isInternalPage) {
                                            appString(R.string.omnibox_hint)
                                        } else {
                                            UrlResolver.displayHost(tab.url)
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = if (isOmniboxFocused) omniboxText else UrlResolver.displayHost(tab.url),
                                    onValueChange = { omniboxText = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(
                                        onGo = {
                                            focusManager.clearFocus()
                                            onNavigate(omniboxText)
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(omniboxFocus)
                                        .onFocusChanged { state ->
                                            isOmniboxFocused = state.isFocused
                                            if (state.isFocused) {
                                                omniboxText = if (tab.isInternalPage) "" else tab.url
                                            }
                                        }
                                        .testTag("omnibox_input"),
                                )
                            }

                            if (isOmniboxFocused && omniboxText.isNotEmpty()) {
                                IconButton(
                                    onClick = { omniboxText = "" },
                                    modifier = Modifier.testTag("omnibox_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = appString(R.string.action_clear),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else if (!tab.isInternalPage) {
                                IconButton(
                                    onClick = onRefreshOrStop,
                                    modifier = Modifier.testTag("toolbar_refresh_button"),
                                ) {
                                    Icon(
                                        imageVector = if (tab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                        contentDescription = appString(
                                            if (tab.isLoading) R.string.action_stop else R.string.action_refresh,
                                        ),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Overflow menu
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("toolbar_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = appString(R.string.action_menu),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            if (!tab.isInternalPage) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            appString(
                                                if (isBookmarked) R.string.action_remove_bookmark
                                                else R.string.action_bookmark,
                                            ),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (isBookmarked) Icons.Rounded.Bookmark
                                            else Icons.Rounded.BookmarkBorder,
                                            null,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleBookmark()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.action_copy_url)) },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = {
                                        menuExpanded = false
                                        clipboard.setText(AnnotatedString(tab.url))
                                        onNotify(copiedMsg)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.action_share)) },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    onClick = {
                                        menuExpanded = false
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, tab.url)
                                            putExtra(Intent.EXTRA_SUBJECT, tab.title)
                                        }
                                        context.startActivity(Intent.createChooser(share, null))
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_find_in_page)) },
                                    leadingIcon = { Icon(Icons.Rounded.FindInPage, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenFind()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            appString(R.string.menu_desktop_site) +
                                                if (tab.isDesktopMode) "  ✓" else "",
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.DesktopWindows, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleDesktopMode()
                                    },
                                )
                                HorizontalDivider()
                            }
                            DropdownMenuItem(
                                text = { Text(appString(R.string.menu_incognito)) },
                                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                                onClick = {
                                    menuExpanded = false
                                    onNewIncognitoTab()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.menu_randomizer)) },
                                leadingIcon = { Icon(Icons.Rounded.Shield, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenScreen(AppScreen.RANDOMIZER)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.menu_sessions)) },
                                leadingIcon = { Icon(Icons.Rounded.Layers, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenScreen(AppScreen.SESSIONS)
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(appString(R.string.menu_bookmarks)) },
                                leadingIcon = { Icon(Icons.Rounded.Bookmark, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenScreen(AppScreen.BOOKMARKS)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.menu_history)) },
                                leadingIcon = { Icon(Icons.Rounded.History, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenScreen(AppScreen.HISTORY)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.menu_downloads)) },
                                leadingIcon = { Icon(Icons.Rounded.Download, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenScreen(AppScreen.DOWNLOADS)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(appString(R.string.menu_settings)) },
                                leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenScreen(AppScreen.SETTINGS)
                                },
                            )
                        }
                    }
                }

                // Loading progress bar
                if (tab.isLoading && !tab.isInternalPage) {
                    LinearProgressIndicator(
                        progress = { tab.progress.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }

                // Find-in-page bar
                AnimatedVisibility(
                    visible = findState.isVisible,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicTextField(
                            value = findState.query,
                            onValueChange = onFindQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("find_in_page_input"),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (findState.query.isEmpty()) {
                                        Text(
                                            text = appString(R.string.find_hint),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        Text(
                            text = appString(R.string.find_matches, findState.activeIndex, findState.totalMatches),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        IconButton(onClick = { onFindNext(false) }) {
                            Icon(Icons.Rounded.KeyboardArrowUp, appString(R.string.action_back))
                        }
                        IconButton(onClick = { onFindNext(true) }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, appString(R.string.action_forward))
                        }
                        IconButton(onClick = onCloseFind) {
                            Icon(Icons.Rounded.Close, appString(R.string.action_close))
                        }
                    }
                }
            }
        }

        // ---- Active Page Area ----
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (tab.isInternalPage) {
                BrowserNewTabContent(
                    session = session,
                    capabilities = capabilities,
                    searchEngine = settings.searchEngine,
                    bookmarks = bookmarks,
                    onNavigate = onNavigate,
                    onQuickRandomize = onQuickRandomize,
                    onOpenRandomizer = { onOpenScreen(AppScreen.RANDOMIZER) },
                    onFocusSearch = {
                        omniboxFocus.requestFocus()
                    },
                )
            } else {
                key(tab.id, session.id) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("browser_webview"),
                        factory = { ctx ->
                            webViewPool.getOrCreate(ctx, tab, session, darkMode)
                        },
                        update = { /* WebView lifecycle managed directly by WebViewPool */ },
                    )
                }
            }
        }

        // ---- Bottom Navigation Toolbar ----
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                IconButton(
                    onClick = onGoBack,
                    enabled = tab.canGoBack || !tab.isInternalPage,
                    modifier = Modifier.testTag("nav_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = appString(R.string.action_back),
                    )
                }
                IconButton(
                    onClick = onGoForward,
                    enabled = tab.canGoForward,
                    modifier = Modifier.testTag("nav_forward_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = appString(R.string.action_forward),
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("nav_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = appString(R.string.action_home),
                    )
                }
                // Tab counter badge button (48dp touch target)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onOpenScreen(AppScreen.TABS) }
                        .testTag("nav_tabs_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = RoundedCornerShape(7.dp),
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.onSurface),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (tabCount > 99) "∞" else tabCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onOpenScreen(AppScreen.RANDOMIZER) },
                    modifier = Modifier.testTag("nav_randomizer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = appString(R.string.menu_randomizer),
                        tint = if (session.config.isRandomized) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}
