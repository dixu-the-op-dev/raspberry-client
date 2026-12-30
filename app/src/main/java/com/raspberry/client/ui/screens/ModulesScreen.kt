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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raspberry.client.data.HudPosition
import com.raspberry.client.data.LauncherState
import com.raspberry.client.data.ModuleConfig
import com.raspberry.client.ui.components.GlassInsetDivider
import com.raspberry.client.ui.components.GlassSurface
import com.raspberry.client.ui.components.IosSwitch
import com.raspberry.client.ui.components.SearchGlyph
import com.raspberry.client.ui.theme.RaspberryThemeDefaults
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModulesScreen(
    state: LauncherState,
    onToggleModule: (String, Boolean) -> Unit,
    onUpdateModule: (ModuleConfig) -> Unit
) {
    val colors = RaspberryThemeDefaults.colors
    var searchQuery by remember { mutableStateOf("") }
    var editingModuleId by remember { mutableStateOf<String?>(null) }

    val filteredModules = remember(state.modules, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.modules
        else state.modules.filter {
            it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
        }
    }

    val enabledCount = state.modules.count { it.enabled }
    val ramTier = if (state.settings.ramSaverMode || enabledCount <= 3) "Ultra-Lite" else "Light"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 20.dp, bottom = 108.dp)
    ) {
        Text(
            text = "Modules",
            color = colors.textPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.5).sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Tap any module to adjust position, scale, and opacity.",
            color = colors.textSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Translucent search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchGlyph(tint = colors.textTertiary)
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search modules...",
                        color = colors.textTertiary,
                        fontSize = 15.sp
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = 15.sp
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                Text(
                    text = "Clear",
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable { searchQuery = "" }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Grouped Inset Module List
        GlassSurface(cornerRadius = 22.dp) {
            if (filteredModules.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching modules",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                filteredModules.forEachIndexed { index, module ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp)
                            .clickable { editingModuleId = module.id }
                            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = module.name,
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = module.description,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${module.position.label} • ${(module.scale * 100).roundToInt()}% • ${(module.opacity * 100).roundToInt()}%",
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IosSwitch(
                            checked = module.enabled,
                            onCheckedChange = { checked -> onToggleModule(module.id, checked) },
                            ramSaverMode = state.settings.ramSaverMode
                        )
                    }
                    if (index < filteredModules.lastIndex) {
                        GlassInsetDivider()
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Footer Pill
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$enabledCount enabled",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = "  •  RAM Overhead: ",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = ramTier,
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    val editingModule = state.modules.firstOrNull { it.id == editingModuleId }
    if (editingModule != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var scaleDraft by remember(editingModule.id) { mutableFloatStateOf(editingModule.scale) }
        var opacityDraft by remember(editingModule.id) { mutableFloatStateOf(editingModule.opacity) }
        var positionDraft by remember(editingModule.id) { mutableStateOf(editingModule.position) }

        ModalBottomSheet(
            onDismissRequest = { editingModuleId = null },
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
                    text = editingModule.name,
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = editingModule.description,
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Position",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))

                // 2x2 Position Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PositionChip(
                            label = HudPosition.TOP_LEFT.label,
                            selected = positionDraft == HudPosition.TOP_LEFT,
                            modifier = Modifier.weight(1f)
                        ) {
                            positionDraft = HudPosition.TOP_LEFT
                            onUpdateModule(
                                editingModule.copy(
                                    position = positionDraft,
                                    scale = scaleDraft,
                                    opacity = opacityDraft
                                )
                            )
                        }
                        PositionChip(
                            label = HudPosition.TOP_RIGHT.label,
                            selected = positionDraft == HudPosition.TOP_RIGHT,
                            modifier = Modifier.weight(1f)
                        ) {
                            positionDraft = HudPosition.TOP_RIGHT
                            onUpdateModule(
                                editingModule.copy(
                                    position = positionDraft,
                                    scale = scaleDraft,
                                    opacity = opacityDraft
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PositionChip(
                            label = HudPosition.BOTTOM_LEFT.label,
                            selected = positionDraft == HudPosition.BOTTOM_LEFT,
                            modifier = Modifier.weight(1f)
                        ) {
                            positionDraft = HudPosition.BOTTOM_LEFT
                            onUpdateModule(
                                editingModule.copy(
                                    position = positionDraft,
                                    scale = scaleDraft,
                                    opacity = opacityDraft
                                )
                            )
                        }
                        PositionChip(
                            label = HudPosition.BOTTOM_RIGHT.label,
                            selected = positionDraft == HudPosition.BOTTOM_RIGHT,
                            modifier = Modifier.weight(1f)
                        ) {
                            positionDraft = HudPosition.BOTTOM_RIGHT
                            onUpdateModule(
                                editingModule.copy(
                                    position = positionDraft,
                                    scale = scaleDraft,
                                    opacity = opacityDraft
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Scale", color = colors.textSecondary, fontSize = 13.sp)
                    Text(
                        text = "${(scaleDraft * 100).roundToInt()}%",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                Slider(
                    value = scaleDraft,
                    onValueChange = { scaleDraft = it },
                    onValueChangeFinished = {
                        onUpdateModule(
                            editingModule.copy(
                                position = positionDraft,
                                scale = scaleDraft,
                                opacity = opacityDraft
                            )
                        )
                    },
                    valueRange = 0.6f..1.4f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.switchOffTrack
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Opacity", color = colors.textSecondary, fontSize = 13.sp)
                    Text(
                        text = "${(opacityDraft * 100).roundToInt()}%",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                Slider(
                    value = opacityDraft,
                    onValueChange = { opacityDraft = it },
                    onValueChangeFinished = {
                        onUpdateModule(
                            editingModule.copy(
                                position = positionDraft,
                                scale = scaleDraft,
                                opacity = opacityDraft
                            )
                        )
                    },
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.switchOffTrack
                    )
                )
            }
        }
    }
}

@Composable
private fun PositionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = RaspberryThemeDefaults.colors
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.accentSoft else colors.surface)
            .border(
                1.dp,
                if (selected) colors.accent else colors.border,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) colors.accent else colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
