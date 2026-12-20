package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.UrlResolver
import com.example.data.model.BrowserSession
import com.example.data.model.BrowserTab
import com.example.i18n.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabOverviewScreen(
    tabs: List<BrowserTab>,
    sessions: List<BrowserSession>,
    activeTabId: String,
    showIncognito: Boolean,
    onSetIncognitoFilter: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAll: (Boolean) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val sessionMap = sessions.associateBy { it.id }
    val filteredTabs = tabs.filter { it.isIncognito == showIncognito }
    val regularCount = tabs.count { !it.isIncognito }
    val incognitoCount = tabs.count { it.isIncognito }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TabSegmentChip(
                            label = "${appString(R.string.tabs_regular)} ($regularCount)",
                            selected = !showIncognito,
                            isIncognitoStyle = false,
                            tag = "tabs_segment_regular",
                            onClick = { onSetIncognitoFilter(false) },
                        )
                        TabSegmentChip(
                            label = "${appString(R.string.tabs_incognito)} ($incognitoCount)",
                            selected = showIncognito,
                            isIncognitoStyle = true,
                            tag = "tabs_segment_incognito",
                            onClick = { onSetIncognitoFilter(true) },
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tabs_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, appString(R.string.action_back))
                    }
                },
                actions = {
                    if (filteredTabs.isNotEmpty()) {
                        IconButton(
                            onClick = { onCloseAll(showIncognito) },
                            modifier = Modifier.testTag("tabs_close_all_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, appString(R.string.tabs_close_all))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNewTab(showIncognito) },
                icon = {
                    Icon(
                        if (showIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Add,
                        contentDescription = null,
                    )
                },
                text = {
                    Text(
                        appString(if (showIncognito) R.string.action_new_incognito else R.string.action_new_tab),
                    )
                },
                containerColor = if (showIncognito) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (showIncognito) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
                modifier = Modifier.testTag("tabs_new_tab_fab"),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        if (filteredTabs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (showIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Language,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = appString(
                            if (showIncognito) R.string.tabs_empty_incognito else R.string.tabs_empty,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = 96.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredTabs, key = { it.id }) { tab ->
                    val session = sessionMap[tab.sessionId]
                    val isActive = tab.id == activeTabId
                    TabGridCard(
                        tab = tab,
                        session = session,
                        isActive = isActive,
                        onSelect = { onSelectTab(tab.id) },
                        onClose = { onCloseTab(tab.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TabSegmentChip(
    label: String,
    selected: Boolean,
    isIncognitoStyle: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val bg = when {
        selected && isIncognitoStyle -> MaterialTheme.colorScheme.secondaryContainer
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        selected && isIncognitoStyle -> MaterialTheme.colorScheme.onSecondaryContainer
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        color = bg,
        shape = RoundedCornerShape(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun TabGridCard(
    tab: BrowserTab,
    session: BrowserSession?,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
) {
    val borderColor = when {
        isActive && tab.isIncognito -> MaterialTheme.colorScheme.secondary
        isActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(178.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("tab_card_${tab.id.take(6)}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isActive) 6.dp else 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(start = 12.dp, end = 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = when {
                        tab.isIncognito -> Icons.Rounded.VisibilityOff
                        session?.config?.isRandomized == true -> Icons.Rounded.Shield
                        else -> Icons.Rounded.Language
                    },
                    contentDescription = null,
                    tint = if (tab.isIncognito) {
                        MaterialTheme.colorScheme.secondary
                    } else if (session?.config?.isRandomized == true) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (tab.isInternalPage) {
                        appString(if (tab.isIncognito) R.string.incognito_tab_title else R.string.new_tab_title)
                    } else {
                        tab.title.ifBlank { UrlResolver.displayHost(tab.url) }
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = appString(R.string.action_close),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Card preview area
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = if (tab.isInternalPage) {
                            appString(R.string.app_name)
                        } else {
                            UrlResolver.displayHost(tab.url)
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!tab.isInternalPage) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tab.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = session?.name ?: "Session",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            maxLines = 1,
                        )
                    }
                    if (tab.isDesktopMode) {
                        Icon(
                            imageVector = Icons.Rounded.DesktopWindows,
                            contentDescription = appString(R.string.menu_desktop_site),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
