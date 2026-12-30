package com.raspberry.client.data

import kotlinx.serialization.Serializable

@Serializable
enum class HudPosition(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right")
}

@Serializable
enum class GraphicsPreset(val label: String, val summary: String) {
    ULTRA_LITE("Ultra-Lite", "Minimal memory, flat surfaces"),
    BALANCED("Balanced", "Crisp translucency, low overhead"),
    SHARP("Sharp", "Full Liquid Glass depth & motion")
}

@Serializable
enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

@Serializable
data class ModuleConfig(
    val id: String,
    val name: String,
    val description: String,
    val enabled: Boolean,
    val scale: Float = 1.0f,
    val opacity: Float = 0.85f,
    val position: HudPosition = HudPosition.TOP_LEFT,
    val fovZoom: Int = 30
)

@Serializable
data class LauncherSettings(
    val packageName: String = DEFAULT_PACKAGE_NAME,
    val graphicsPreset: GraphicsPreset = GraphicsPreset.ULTRA_LITE,
    val ramSaverMode: Boolean = true,
    val overlayOpacity: Float = 0.75f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val gameVersionLabel: String = "1.26",
    val lastLaunchedMs: Long = 0L
) {
    companion object {
        const val DEFAULT_PACKAGE_NAME = "com.mojang.minecraftpe"
    }
}

@Serializable
data class LauncherBackup(
    val schemaVersion: Int = 1,
    val settings: LauncherSettings = LauncherSettings(),
    val modules: List<ModuleConfig> = DefaultData.modules()
)

data class LauncherState(
    val settings: LauncherSettings = LauncherSettings(),
    val modules: List<ModuleConfig> = DefaultData.modules()
)

object DefaultData {
    fun settings(): LauncherSettings = LauncherSettings()

    fun modules(): List<ModuleConfig> = listOf(
        ModuleConfig(
            id = "fps_counter",
            name = "FPS Counter",
            description = "Live device refresh & frame estimate pill in overlay",
            enabled = true,
            scale = 1.0f,
            opacity = 0.85f,
            position = HudPosition.TOP_LEFT,
            fovZoom = 30
        ),
        ModuleConfig(
            id = "session_timer",
            name = "Session Timer",
            description = "Elapsed playtime stopwatch displayed in overlay",
            enabled = true,
            scale = 1.0f,
            opacity = 0.85f,
            position = HudPosition.TOP_RIGHT,
            fovZoom = 30
        ),
        ModuleConfig(
            id = "keystrokes",
            name = "Keystrokes Config",
            description = "Compact WASD visual indicator pill for overlay",
            enabled = false,
            scale = 0.95f,
            opacity = 0.75f,
            position = HudPosition.BOTTOM_LEFT,
            fovZoom = 30
        ),
        ModuleConfig(
            id = "reach_display",
            name = "Crosshair Dot",
            description = "Minimal center dot overlay (touch-passthrough)",
            enabled = false,
            scale = 1.0f,
            opacity = 0.9f,
            position = HudPosition.TOP_LEFT,
            fovZoom = 30
        ),
        ModuleConfig(
            id = "low_ram_boost",
            name = "Low-RAM Boost",
            description = "Trims cache, disables blur/animations, and calls GC before launch",
            enabled = true,
            scale = 1.0f,
            opacity = 1.0f,
            position = HudPosition.BOTTOM_RIGHT,
            fovZoom = 30
        )
    )

    val hudModuleIds: Set<String> = setOf(
        "fps_counter",
        "session_timer",
        "keystrokes",
        "reach_display"
    )
}
