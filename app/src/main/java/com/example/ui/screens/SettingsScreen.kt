package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.AppPreferences
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import com.example.model.WaveformStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.PhoenixMascotBadge
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMid
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.LibraryUiState

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    libraryState: LibraryUiState,
    eqState: EqualizerState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onToggleAdaptiveTheme: (Boolean) -> Unit,
    onToggleGlassBlur: (Boolean) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onWaveformStyleChange: (WaveformStyle) -> Unit,
    onToggleSleepFade: (Boolean) -> Unit,
    onSelectDefaultSpeed: (Float, Boolean) -> Unit,
    onEqEnabledChange: (Boolean) -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onEqBandChange: (Int, Int) -> Unit,
    onRescanLibrary: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val glass = LocalPhoenixGlass.current
    var showEqSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                    Text("AUDIO, VISUALS & PRIVACY", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Audio Engine Group
        item {
            GroupHeader("Audio Engine")
            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionRow(
                        icon = Icons.Outlined.GraphicEq,
                        title = "Equalizer",
                        subtitle = if (eqState.enabled) "${eqState.preset.displayName} preset active" else "Disabled",
                        onClick = { showEqSheet = true },
                    )
                    HorizontalDivider(color = GlassWhiteMid, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsActionRow(
                        icon = Icons.Outlined.Speed,
                        title = "Default Playback Speed",
                        subtitle = "${"%.2f".format(preferences.defaultPlaybackSpeed).trimEnd('0').trimEnd('.')}×",
                        onClick = { showSpeedSheet = true },
                    )
                    HorizontalDivider(color = GlassWhiteMid, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Bedtime,
                        title = "Sleep Timer Fade-Out",
                        subtitle = "Gently lowers volume over final 10 seconds",
                        checked = preferences.sleepFadeEnabled,
                        onCheckedChange = onToggleSleepFade,
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Appearance Group
        item {
            GroupHeader("Backdrop & Waveform")
            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Palette,
                        title = "Dynamic Artwork Colours",
                        subtitle = "Match background tint to current album cover",
                        checked = preferences.adaptiveThemeEnabled,
                        onCheckedChange = onToggleAdaptiveTheme,
                    )
                    HorizontalDivider(color = GlassWhiteMid, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.BlurOn,
                        title = "Background Artwork Blur",
                        subtitle = "Full-screen Gaussian blur behind controls",
                        checked = preferences.glassBlurEnabled,
                        onCheckedChange = onToggleGlassBlur,
                    )
                    if (preferences.glassBlurEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 52.dp, end = 20.dp, bottom = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Blur Intensity", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                Text(
                                    "${(preferences.backgroundBlurIntensity * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.accent,
                                )
                            }
                            Slider(
                                value = preferences.backgroundBlurIntensity,
                                onValueChange = onBlurIntensityChange,
                                valueRange = 0.2f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = glass.accent,
                                    activeTrackColor = glass.accent,
                                    inactiveTrackColor = GlassWhiteMid,
                                ),
                            )
                        }
                    }
                    HorizontalDivider(color = GlassWhiteMid, modifier = Modifier.padding(horizontal = 16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text("Waveform Appearance", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WaveformStyle.entries.forEach { style ->
                                val selected = preferences.waveformStyle == style
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) glass.accent.copy(alpha = 0.24f) else GlassWhiteLow)
                                        .clickable { onWaveformStyleChange(style) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) glass.accent else InkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Library & Permissions Group
        item {
            GroupHeader("Library & Permissions")
            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionRow(
                        icon = Icons.Outlined.Refresh,
                        title = "Rescan Local Audio",
                        subtitle = "${libraryState.tracks.size} tracks indexed across ${libraryState.albums.size} albums",
                        onClick = onRescanLibrary,
                    )
                    HorizontalDivider(color = GlassWhiteMid, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsStatusRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Audio Library Access",
                        statusLabel = if (libraryState.hasAudioPermission) "Granted" else "Required",
                        isOk = libraryState.hasAudioPermission,
                        onClick = if (libraryState.hasAudioPermission) onOpenAppSettings else onRequestAudioPermission,
                    )
                    HorizontalDivider(color = GlassWhiteMid, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsStatusRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Media Notifications",
                        statusLabel = if (libraryState.hasNotificationPermission) "Enabled" else "Optional",
                        isOk = libraryState.hasNotificationPermission,
                        onClick = if (libraryState.hasNotificationPermission) onOpenAppSettings else onRequestNotificationPermission,
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // About PHOENIX & Offline Privacy Section
        item {
            GroupHeader("About PHOENIX")
            GlassCard(
                shape = RoundedCornerShape(24.dp),
                accentTinted = true,
                modifier = Modifier.testTag("about_phoenix_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PhoenixMascotBadge(
                            size = 64.dp,
                            cornerRadius = 18.dp,
                            modifier = Modifier.testTag("about_phoenix_mascot"),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PHOENIX",
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} · ${BuildConfig.APPLICATION_ID}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Offline-first native Android music player",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = GlassWhiteMid)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(glass.accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = glass.accentSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.privacy_headline),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.privacy_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEqSheet) {
        EqualizerSheet(
            eqState = eqState,
            onDismiss = { showEqSheet = false },
            onEnabledChange = onEqEnabledChange,
            onSelectPreset = onSelectEqPreset,
            onBandChange = onEqBandChange,
        )
    }
    if (showSpeedSheet) {
        PlaybackSpeedSheet(
            currentSpeed = preferences.defaultPlaybackSpeed,
            onDismiss = { showSpeedSheet = false },
            onSelectSpeed = onSelectDefaultSpeed,
        )
    }
}

@Composable
private fun GroupHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = LocalPhoenixGlass.current.accentSecondary,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkTertiary)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = glass.accent,
                uncheckedThumbColor = InkSecondary,
                uncheckedTrackColor = GlassWhiteLow,
            ),
        )
    }
}

@Composable
private fun SettingsStatusRow(
    icon: ImageVector,
    title: String,
    statusLabel: String,
    isOk: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = InkPrimary, modifier = Modifier.weight(1f))
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelLarge,
            color = if (isOk) StatusPositive else StatusWarning,
        )
    }
}
