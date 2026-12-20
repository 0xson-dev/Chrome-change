package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BrowserSession
import com.example.data.model.ColorSchemePref
import com.example.data.model.EngineCapabilities
import com.example.data.model.PrivacyConfig
import com.example.data.model.PrivacyProfileType
import com.example.data.model.WebRtcPolicy
import com.example.i18n.appString
import com.example.privacy.PrivacyRandomizerEngine

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RandomizerDashboardScreen(
    session: BrowserSession,
    capabilities: EngineCapabilities,
    onApplyToCurrent: (PrivacyConfig) -> Unit,
    onCreateIsolated: (PrivacyProfileType, PrivacyConfig) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var draft by remember(session.id) { mutableStateOf(session.config) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = appString(R.string.randomizer_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = appString(R.string.randomizer_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("randomizer_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, appString(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val target = if (draft.profileType == PrivacyProfileType.NORMAL) {
                                PrivacyProfileType.BALANCED
                            } else {
                                draft.profileType
                            }
                            draft = PrivacyRandomizerEngine.generateConfig(target)
                        },
                        modifier = Modifier.testTag("randomizer_shuffle_button"),
                    ) {
                        Icon(Icons.Rounded.Shuffle, appString(R.string.action_randomize_now))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onApplyToCurrent(draft) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("randomizer_apply_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = appString(R.string.action_apply),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = { onCreateIsolated(draft.profileType, draft) },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("randomizer_create_session_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.AddCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = appString(R.string.randomizer_create_isolated),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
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
                // Profile selector cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        PrivacyProfileType.BALANCED,
                        PrivacyProfileType.STRICT,
                        PrivacyProfileType.MINIMAL,
                        PrivacyProfileType.CUSTOM,
                    ).forEach { type ->
                        val selected = draft.profileType == type
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    draft = if (type == PrivacyProfileType.CUSTOM) {
                                        draft.copy(profileType = PrivacyProfileType.CUSTOM, isRandomized = true)
                                    } else {
                                        PrivacyRandomizerEngine.generateConfig(type)
                                    }
                                }
                                .testTag("randomizer_profile_${type.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Text(
                                text = profileLabel(type),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            )
                        }
                    }
                }

                // Profile description banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "${session.name} · ${profileLabel(draft.profileType)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when (draft.profileType) {
                                    PrivacyProfileType.BALANCED -> appString(R.string.profile_balanced_desc)
                                    PrivacyProfileType.STRICT -> appString(R.string.profile_strict_desc)
                                    PrivacyProfileType.MINIMAL -> appString(R.string.profile_minimal_desc)
                                    PrivacyProfileType.CUSTOM -> appString(R.string.profile_custom_desc)
                                    PrivacyProfileType.NORMAL -> appString(R.string.profile_normal_desc)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // User-Agent Selector
                ConfigSectionCard(title = appString(R.string.randomizer_ua_label)) {
                    Text(
                        text = draft.userAgent.ifBlank { "System default WebView User-Agent" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PrivacyRandomizerEngine.userAgentPresets.forEach { preset ->
                            SelectablePill(
                                label = preset.label.substringBefore(" ("),
                                selected = draft.userAgent == preset.mobileUa,
                                onClick = {
                                    draft = draft.copy(
                                        profileType = PrivacyProfileType.CUSTOM,
                                        isRandomized = true,
                                        userAgent = preset.mobileUa,
                                        desktopUserAgent = preset.desktopUa,
                                        userAgentLabel = preset.label,
                                    )
                                },
                            )
                        }
                    }
                }

                // Language Selector
                ConfigSectionCard(title = appString(R.string.randomizer_language_label)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PrivacyRandomizerEngine.languagePresets.forEach { preset ->
                            SelectablePill(
                                label = preset.primary,
                                selected = draft.primaryLanguage == preset.primary,
                                onClick = {
                                    draft = draft.copy(
                                        profileType = PrivacyProfileType.CUSTOM,
                                        isRandomized = true,
                                        acceptLanguage = preset.acceptLanguage,
                                        primaryLanguage = preset.primary,
                                        languages = preset.list,
                                    )
                                },
                            )
                        }
                    }
                }

                // Timezone Selector
                ConfigSectionCard(title = appString(R.string.randomizer_timezone_label)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectablePill(
                            label = "System",
                            selected = draft.timezoneId.isBlank(),
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    timezoneId = "",
                                    timezoneOffsetMinutes = 0,
                                )
                            },
                        )
                        PrivacyRandomizerEngine.timezonePresets.forEach { tz ->
                            SelectablePill(
                                label = tz.id.substringAfterLast('/'),
                                selected = draft.timezoneId == tz.id,
                                onClick = {
                                    draft = draft.copy(
                                        profileType = PrivacyProfileType.CUSTOM,
                                        isRandomized = true,
                                        timezoneId = tz.id,
                                        timezoneOffsetMinutes = tz.jsOffsetMinutes,
                                    )
                                },
                            )
                        }
                    }
                }

                // Viewport & Color Scheme
                ConfigSectionCard(title = appString(R.string.randomizer_viewport_label)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectablePill(
                            label = "Natural",
                            selected = draft.viewportWidth == 0,
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    viewportWidth = 0,
                                    viewportHeight = 0,
                                )
                            },
                        )
                        PrivacyRandomizerEngine.viewportPresets.forEach { vp ->
                            SelectablePill(
                                label = "${vp.width}×${vp.height}",
                                selected = draft.viewportWidth == vp.width,
                                onClick = {
                                    draft = draft.copy(
                                        profileType = PrivacyProfileType.CUSTOM,
                                        isRandomized = true,
                                        viewportWidth = vp.width,
                                        viewportHeight = vp.height,
                                    )
                                },
                            )
                        }
                    }
                }

                ConfigSectionCard(title = appString(R.string.randomizer_color_scheme_label)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePill(
                            label = appString(R.string.color_system),
                            selected = draft.colorScheme == ColorSchemePref.SYSTEM,
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    colorScheme = ColorSchemePref.SYSTEM,
                                )
                            },
                        )
                        SelectablePill(
                            label = appString(R.string.color_light),
                            selected = draft.colorScheme == ColorSchemePref.LIGHT,
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    isRandomized = true,
                                    colorScheme = ColorSchemePref.LIGHT,
                                )
                            },
                        )
                        SelectablePill(
                            label = appString(R.string.color_dark),
                            selected = draft.colorScheme == ColorSchemePref.DARK,
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    isRandomized = true,
                                    colorScheme = ColorSchemePref.DARK,
                                )
                            },
                        )
                    }
                }

                // WebRTC Policy
                ConfigSectionCard(title = appString(R.string.randomizer_webrtc_label)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectablePill(
                            label = appString(R.string.webrtc_normal),
                            selected = draft.webRtcPolicy == WebRtcPolicy.DEFAULT,
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    webRtcPolicy = WebRtcPolicy.DEFAULT,
                                )
                            },
                        )
                        SelectablePill(
                            label = appString(R.string.webrtc_disable_non_proxied),
                            selected = draft.webRtcPolicy == WebRtcPolicy.RESTRICT_CANDIDATES,
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    isRandomized = true,
                                    webRtcPolicy = WebRtcPolicy.RESTRICT_CANDIDATES,
                                )
                            },
                        )
                        SelectablePill(
                            label = appString(R.string.webrtc_block_all),
                            selected = draft.webRtcPolicy == WebRtcPolicy.BLOCK_ALL,
                            onClick = {
                                draft = draft.copy(
                                    profileType = PrivacyProfileType.CUSTOM,
                                    isRandomized = true,
                                    webRtcPolicy = WebRtcPolicy.BLOCK_ALL,
                                )
                            },
                        )
                    }
                }

                // Boolean Switches Card
                ConfigSectionCard(title = appString(R.string.settings_section_privacy)) {
                    SwitchRow(
                        label = appString(R.string.randomizer_dnt_label),
                        checked = draft.doNotTrack,
                        onCheckedChange = {
                            draft = draft.copy(
                                profileType = PrivacyProfileType.CUSTOM,
                                doNotTrack = it,
                                globalPrivacyControl = it,
                            )
                        },
                    )
                    SwitchRow(
                        label = appString(R.string.randomizer_cookies_label),
                        checked = draft.blockThirdPartyCookies,
                        onCheckedChange = {
                            draft = draft.copy(
                                profileType = PrivacyProfileType.CUSTOM,
                                blockThirdPartyCookies = it,
                            )
                        },
                    )
                    SwitchRow(
                        label = appString(R.string.randomizer_geolocation_label),
                        checked = draft.blockGeolocation,
                        onCheckedChange = {
                            draft = draft.copy(
                                profileType = PrivacyProfileType.CUSTOM,
                                blockGeolocation = it,
                            )
                        },
                    )
                    SwitchRow(
                        label = appString(R.string.randomizer_canvas_noise_label),
                        checked = draft.canvasNoiseEnabled,
                        onCheckedChange = {
                            draft = draft.copy(
                                profileType = PrivacyProfileType.CUSTOM,
                                isRandomized = true,
                                canvasNoiseEnabled = it,
                                canvasNoiseSeed = if (it && draft.canvasNoiseSeed == 0) 42719 else draft.canvasNoiseSeed,
                            )
                        },
                    )
                    SwitchRow(
                        label = appString(R.string.randomizer_js_storage_label),
                        checked = draft.javaScriptEnabled,
                        onCheckedChange = {
                            draft = draft.copy(
                                profileType = PrivacyProfileType.CUSTOM,
                                javaScriptEnabled = it,
                            )
                        },
                    )
                }

                // Engine Capabilities & Honest Limitations Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text(
                                text = appString(R.string.randomizer_engine_capabilities),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        CapabilityRow("WebView Engine", capabilities.webViewVersion)
                        CapabilityRow(
                            "MULTI_PROFILE",
                            appString(
                                if (capabilities.supportsMultiProfile) R.string.settings_supported
                                else R.string.settings_fallback,
                            ),
                        )
                        CapabilityRow(
                            "DOCUMENT_START_SCRIPT",
                            appString(
                                if (capabilities.supportsDocumentStartScript) R.string.settings_supported
                                else R.string.settings_fallback,
                            ),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = appString(R.string.randomizer_limitation_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ConfigSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CapabilityRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
