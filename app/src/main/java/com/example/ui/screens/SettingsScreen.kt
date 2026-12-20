package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BrowserTab
import com.example.data.model.EngineCapabilities
import com.example.data.model.PrivacyProfileType
import com.example.data.model.SearchEngine
import com.example.data.model.ThemeMode
import com.example.i18n.appString

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    capabilities: EngineCapabilities,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetHomepageUrl: (String) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDefaultProfile: (PrivacyProfileType) -> Unit,
    onSetShowStartupPrompt: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    onReopenStartupDialog: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var showHomepageDialog by remember { mutableStateOf(false) }
    var homepageDraft by remember(settings.homepageUrl) { mutableStateOf(settings.homepageUrl) }
    var showClearDialog by remember { mutableStateOf(false) }

    if (showHomepageDialog) {
        AlertDialog(
            onDismissRequest = { showHomepageDialog = false },
            title = { Text(appString(R.string.settings_homepage)) },
            text = {
                OutlinedTextField(
                    value = homepageDraft,
                    onValueChange = { homepageDraft = it },
                    placeholder = { Text(BrowserTab.NEW_TAB_URL) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetHomepageUrl(homepageDraft)
                        showHomepageDialog = false
                    },
                ) {
                    Text(appString(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showHomepageDialog = false }) {
                    Text(appString(R.string.action_cancel))
                }
            },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(appString(R.string.settings_clear_browsing_data)) },
            text = { Text(appString(R.string.settings_clear_browsing_data_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearDialog = false
                    },
                ) {
                    Text(appString(R.string.action_clear), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(appString(R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(appString(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, appString(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Appearance & Language
                SettingsCard(title = appString(R.string.settings_section_appearance), icon = Icons.Rounded.Palette) {
                    Text(
                        text = appString(R.string.settings_language),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoicePill(
                            label = appString(R.string.settings_language_vi),
                            selected = settings.language == AppLanguage.VI,
                            tag = "settings_lang_vi",
                            onClick = { onSetLanguage(AppLanguage.VI) },
                        )
                        ChoicePill(
                            label = appString(R.string.settings_language_en),
                            selected = settings.language == AppLanguage.EN,
                            tag = "settings_lang_en",
                            onClick = { onSetLanguage(AppLanguage.EN) },
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = appString(R.string.settings_theme),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChoicePill(
                            label = appString(R.string.settings_theme_dark),
                            selected = settings.themeMode == ThemeMode.DARK,
                            tag = "settings_theme_dark",
                            onClick = { onSetThemeMode(ThemeMode.DARK) },
                        )
                        ChoicePill(
                            label = appString(R.string.settings_theme_light),
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            tag = "settings_theme_light",
                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                        )
                        ChoicePill(
                            label = appString(R.string.settings_theme_system),
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            tag = "settings_theme_system",
                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                        )
                    }
                }

                // General: Search Engine & Homepage
                SettingsCard(title = appString(R.string.settings_section_general), icon = Icons.Rounded.Search) {
                    Text(
                        text = appString(R.string.settings_search_engine),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchEngine.entries.forEach { engine ->
                            ChoicePill(
                                label = engine.displayName,
                                selected = settings.searchEngine == engine,
                                tag = "settings_engine_${engine.name.lowercase()}",
                                onClick = { onSetSearchEngine(engine) },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                homepageDraft = settings.homepageUrl
                                showHomepageDialog = true
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Home, null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = appString(R.string.settings_homepage),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = settings.homepageUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = appString(R.string.action_edit),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Privacy & Data
                SettingsCard(title = appString(R.string.settings_section_privacy), icon = Icons.Rounded.Shield) {
                    Text(
                        text = appString(R.string.settings_default_profile),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            PrivacyProfileType.BALANCED,
                            PrivacyProfileType.STRICT,
                            PrivacyProfileType.MINIMAL,
                            PrivacyProfileType.CUSTOM,
                        ).forEach { profile ->
                            ChoicePill(
                                label = profileLabel(profile),
                                selected = settings.defaultProfile == profile,
                                tag = "settings_default_${profile.name.lowercase()}",
                                onClick = { onSetDefaultProfile(profile) },
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = appString(R.string.settings_startup_prompt),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = appString(R.string.settings_startup_prompt_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.showStartupPrompt,
                            onCheckedChange = onSetShowStartupPrompt,
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onReopenStartupDialog,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Security, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(appString(R.string.menu_randomizer), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_clear_data_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DeleteForever,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                appString(R.string.action_clear),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // About & Engine Capabilities
                SettingsCard(title = appString(R.string.settings_section_about), icon = Icons.Rounded.Language) {
                    InfoLine(appString(R.string.settings_engine_label), "${capabilities.webViewPackage} (${capabilities.webViewVersion})")
                    InfoLine(
                        appString(R.string.settings_multi_profile_label),
                        appString(
                            if (capabilities.supportsMultiProfile) R.string.settings_supported
                            else R.string.settings_fallback,
                        ),
                    )
                    InfoLine(
                        appString(R.string.settings_document_start_js_label),
                        appString(
                            if (capabilities.supportsDocumentStartScript) R.string.settings_supported
                            else R.string.settings_fallback,
                        ),
                    )
                    InfoLine("App", appString(R.string.settings_version))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = appString(R.string.randomizer_limitation_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
