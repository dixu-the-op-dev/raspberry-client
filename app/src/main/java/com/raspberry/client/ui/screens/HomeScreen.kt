package com.raspberry.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raspberry.client.data.LauncherState
import com.raspberry.client.data.ValidationResult
import com.raspberry.client.ui.components.GlassInsetDivider
import com.raspberry.client.ui.components.GlassSurface
import com.raspberry.client.ui.components.PlayTriangleIcon
import com.raspberry.client.ui.components.RaspberryEmblem
import com.raspberry.client.ui.theme.RaspberryThemeDefaults
import com.raspberry.client.util.InstalledGameInfo
import com.raspberry.client.util.PackageUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: LauncherState,
    installedGame: InstalledGameInfo,
    hasOverlayPermission: Boolean,
    overlayRunning: Boolean,
    onLaunchClick: () -> Boolean,
    onToggleHudPreview: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onSavePackageName: (String, (ValidationResult<String>) -> Unit) -> Unit
) {
    val colors = RaspberryThemeDefaults.colors
    val context = LocalContext.current
    var showNotFoundSheet by remember { mutableStateOf(false) }

    val enabledCount = state.modules.count { it.enabled }
    val versionLabel = if (installedGame.installed) {
        installedGame.versionName ?: state.settings.gameVersionLabel
    } else {
        state.settings.gameVersionLabel
    }
    val statusText = if (installedGame.installed) {
        "Ready • $versionLabel"
    } else {
        "MCPE Not Found"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Frosted Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(28.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RaspberryEmblem(size = 24.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Raspberry Client",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (installedGame.installed) colors.success else colors.warning)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = statusText,
                color = colors.textSecondary,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Spacer(modifier = Modifier.height(36.dp))

        // Centered Liquid Glass Game Card
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.accentSoft)
                        .border(1.dp, colors.borderHighlight, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    RaspberryEmblem(size = 44.dp)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Minecraft: Bedrock",
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (installedGame.installed) {
                        "Version $versionLabel detected"
                    } else {
                        state.settings.packageName
                    },
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Preset Badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accentSoft)
                        .border(1.dp, colors.accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.settings.graphicsPreset.label,
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "  •  ",
                        color = colors.textTertiary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (state.settings.ramSaverMode) "RAM Saver ON" else "Standard",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
                GlassInsetDivider()
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(
                        label = "MODULES",
                        value = "$enabledCount/${state.modules.size}"
                    )
                    StatColumn(
                        label = "LAST LAUNCH",
                        value = PackageUtils.formatLastLaunched(state.settings.lastLaunchedMs)
                    )
                    StatColumn(
                        label = "OVERLAY",
                        value = when {
                            overlayRunning -> "Live"
                            hasOverlayPermission -> "Ready"
                            else -> "Off"
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Primary Translucent Launch Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.accent.copy(alpha = 0.90f))
                .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
                .clickable {
                    val launched = onLaunchClick()
                    if (!launched) {
                        showNotFoundSheet = true
                    }
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayTriangleIcon(tint = Color.White)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Launch Minecraft",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Subtle secondary utility row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (overlayRunning) "Stop Floating HUD" else "Test Floating HUD",
                color = if (hasOverlayPermission) colors.textSecondary else colors.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (hasOverlayPermission || overlayRunning) {
                            onToggleHudPreview()
                        } else {
                            onRequestOverlayPermission()
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }

    if (showNotFoundSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var packageDraft by remember(state.settings.packageName) {
            mutableStateOf(state.settings.packageName)
        }
        var packageError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showNotFoundSheet = false },
            sheetState = sheetState,
            containerColor = colors.surfaceElevated,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = "Minecraft Not Detected",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Verify the package name below or test the floating HUD overlay directly.",
                    color = colors.textSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = packageDraft,
                    onValueChange = {
                        packageDraft = it
                        packageError = null
                    },
                    label = { Text("Package Name") },
                    singleLine = true,
                    isError = packageError != null,
                    supportingText = packageError?.let { msg -> { Text(msg) } },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .clickable {
                                if (hasOverlayPermission || overlayRunning) {
                                    onToggleHudPreview()
                                    showNotFoundSheet = false
                                } else {
                                    onRequestOverlayPermission()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (overlayRunning) "Stop HUD" else if (hasOverlayPermission) "Test HUD" else "Allow Overlay",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.accent)
                            .clickable {
                                onSavePackageName(packageDraft) { res ->
                                    when (res) {
                                        is ValidationResult.Success -> {
                                            showNotFoundSheet = false
                                            // Re-check installed status after save
                                            PackageUtils.getInstalledGameInfo(context, res.value)
                                        }
                                        is ValidationResult.Error -> {
                                            packageError = res.message
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save Package",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    val colors = RaspberryThemeDefaults.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = colors.textTertiary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp
        )
    }
}
