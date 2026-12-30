package com.raspberry.client.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raspberry.client.ui.theme.RaspberryPink
import com.raspberry.client.ui.theme.RaspberryPinkBright
import com.raspberry.client.ui.theme.RaspberryThemeDefaults

enum class MainTab(val route: String, val label: String) {
    HOME("home", "Home"),
    MODULES("modules", "Modules"),
    SETTINGS("settings", "Settings")
}

@Composable
fun LiquidGlassBackground(
    ramSaverMode: Boolean,
    content: @Composable () -> Unit
) {
    val colors = RaspberryThemeDefaults.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        if (!ramSaverMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle obsidian-raspberry radial ambience (zero blur pass overhead)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RaspberryPink.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.10f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.10f),
                    radius = size.maxDimension * 0.55f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF3B82F6).copy(alpha = if (colors.isDark) 0.08f else 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.82f),
                        radius = size.maxDimension * 0.48f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.82f),
                    radius = size.maxDimension * 0.48f
                )
            }
        }
        content()
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = RaspberryThemeDefaults.colors
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (elevated) colors.surfaceElevated else colors.surface
    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, colors.border, shape),
        content = content
    )
}

@Composable
fun GlassInsetDivider(modifier: Modifier = Modifier) {
    val colors = RaspberryThemeDefaults.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.8.dp)
            .background(colors.divider)
    )
}

@Composable
fun RaspberryEmblem(modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Minimal leaf pair
        drawPath(
            path = Path().apply {
                moveTo(w * 0.50f, h * 0.25f)
                cubicTo(w * 0.50f, h * 0.12f, w * 0.67f, h * 0.09f, w * 0.74f, h * 0.16f)
                cubicTo(w * 0.66f, h * 0.24f, w * 0.57f, h * 0.26f, w * 0.50f, h * 0.25f)
                close()
            },
            color = Color(0xFF22C55E)
        )
        drawPath(
            path = Path().apply {
                moveTo(w * 0.50f, h * 0.25f)
                cubicTo(w * 0.50f, h * 0.12f, w * 0.33f, h * 0.09f, w * 0.26f, h * 0.16f)
                cubicTo(w * 0.34f, h * 0.24f, w * 0.43f, h * 0.26f, w * 0.50f, h * 0.25f)
                close()
            },
            color = Color(0xFF16A34A)
        )

        val r = w * 0.135f
        val drupelets = listOf(
            Triple(0.33f, 0.39f, RaspberryPink),
            Triple(0.50f, 0.34f, RaspberryPinkBright),
            Triple(0.67f, 0.39f, RaspberryPink),
            Triple(0.25f, 0.54f, Color(0xFFBE124F)),
            Triple(0.42f, 0.52f, RaspberryPink),
            Triple(0.58f, 0.52f, RaspberryPinkBright),
            Triple(0.75f, 0.54f, Color(0xFFBE124F)),
            Triple(0.34f, 0.69f, Color(0xFFBE124F)),
            Triple(0.50f, 0.71f, RaspberryPink),
            Triple(0.66f, 0.69f, Color(0xFFBE124F)),
            Triple(0.50f, 0.84f, RaspberryPink)
        )
        for ((cx, cy, color) in drupelets) {
            drawCircle(
                color = color,
                radius = r,
                center = Offset(w * cx, h * cy)
            )
        }
        // Subtle specular dots
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = r * 0.34f,
            center = Offset(w * 0.46f, h * 0.31f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.24f),
            radius = r * 0.32f,
            center = Offset(w * 0.39f, h * 0.49f)
        )
    }
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    ramSaverMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = RaspberryThemeDefaults.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.switchOffTrack,
        animationSpec = if (ramSaverMode) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = if (ramSaverMode) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 48.dp) // 48dp min touch target
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 26.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(0.5.dp, colors.borderHighlight, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset, y = 2.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun FloatingPillTabBar(
    currentTab: MainTab,
    ramSaverMode: Boolean,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RaspberryThemeDefaults.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(30.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val pillColor by animateColorAsState(
                    targetValue = if (selected) colors.accentSoft else Color.Transparent,
                    animationSpec = if (ramSaverMode) snap() else spring(stiffness = Spring.StiffnessMedium),
                    label = "tabPill"
                )
                val tintColor by animateColorAsState(
                    targetValue = if (selected) colors.accent else colors.textSecondary,
                    animationSpec = if (ramSaverMode) snap() else spring(stiffness = Spring.StiffnessMedium),
                    label = "tabTint"
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onTabSelected(tab) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TabGlyph(tab = tab, tint = tintColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tab.label,
                        color = tintColor,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TabGlyph(tab: MainTab, tint: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            MainTab.HOME -> {
                val path = Path().apply {
                    moveTo(w * 0.15f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.85f, h * 0.48f)
                    moveTo(w * 0.25f, h * 0.44f)
                    lineTo(w * 0.25f, h * 0.84f)
                    lineTo(w * 0.75f, h * 0.84f)
                    lineTo(w * 0.75f, h * 0.44f)
                }
                drawPath(path, color = tint, style = stroke)
            }
            MainTab.MODULES -> {
                val s = w * 0.30f
                val gap = w * 0.12f
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.14f), androidx.compose.ui.geometry.Size(s, s), androidx.compose.ui.geometry.CornerRadius(3f, 3f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.14f + s + gap, h * 0.14f), androidx.compose.ui.geometry.Size(s, s), androidx.compose.ui.geometry.CornerRadius(3f, 3f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.14f + s + gap), androidx.compose.ui.geometry.Size(s, s), androidx.compose.ui.geometry.CornerRadius(3f, 3f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.14f + s + gap, h * 0.14f + s + gap), androidx.compose.ui.geometry.Size(s, s), androidx.compose.ui.geometry.CornerRadius(3f, 3f), style = stroke)
            }
            MainTab.SETTINGS -> {
                drawLine(tint, Offset(w * 0.15f, h * 0.30f), Offset(w * 0.85f, h * 0.30f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.15f, h * 0.70f), Offset(w * 0.85f, h * 0.70f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.36f, h * 0.30f))
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.64f, h * 0.70f))
            }
        }
    }
}

@Composable
fun ChevronRightIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(14.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.32f, size.height * 0.18f)
            lineTo(size.width * 0.68f, size.height * 0.50f)
            lineTo(size.width * 0.32f, size.height * 0.82f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun SearchGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp)) {
        drawCircle(
            color = tint,
            radius = size.width * 0.30f,
            center = Offset(size.width * 0.42f, size.height * 0.42f),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.64f, size.height * 0.64f),
            end = Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PlayTriangleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.16f)
            lineTo(size.width * 0.84f, size.height * 0.50f)
            lineTo(size.width * 0.24f, size.height * 0.84f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}
