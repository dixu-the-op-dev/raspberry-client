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
    val position: HudPosition = HudPosition.TOP_LEFT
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
            description = "Live overlay refresh / frame estimate pill",
            enabled = true,
            scale = 1.0f,
            opacity = 0.85f,
            position = HudPosition.TOP_LEFT
        ),
        ModuleConfig(
            id = "session_timer",
            name = "Session Timer",
            description = "Elapsed playtime stopwatch displayed in overlay",
            enabled = true,
            scale = 1.0f,
            opacity = 0.85f,
            position = HudPosition.TOP_RIGHT
        ),
        ModuleConfig(
            id = "ram_monitor",
            name = "RAM Monitor",
            description = "Live available device RAM in MB via ActivityManager",
            enabled = true,
            scale = 0.95f,
            opacity = 0.85f,
            position = HudPosition.TOP_LEFT
        ),
        ModuleConfig(
            id = "battery_temp",
            name = "Battery & Temp",
            description = "Live battery percentage and device temperature (°C)",
            enabled = false,
            scale = 0.95f,
            opacity = 0.85f,
            position = HudPosition.TOP_RIGHT
        ),
        ModuleConfig(
            id = "clock_pill",
            name = "System Clock",
            description = "Compact 24h/local time pill inside overlay",
            enabled = false,
            scale = 0.95f,
            opacity = 0.85f,
            position = HudPosition.TOP_RIGHT
        ),
        ModuleConfig(
            id = "network_status",
            name = "Network Status",
            description = "Live connection badge (Wi-Fi / Cell / Offline)",
            enabled = false,
            scale = 0.90f,
            opacity = 0.85f,
            position = HudPosition.BOTTOM_RIGHT
        ),
        ModuleConfig(
            id = "free_storage",
            name = "Free Storage",
            description = "Remaining device storage in GB for worlds & packs",
            enabled = false,
            scale = 0.90f,
            opacity = 0.80f,
            position = HudPosition.BOTTOM_RIGHT
        ),
        ModuleConfig(
            id = "reach_display",
            name = "Crosshair Dot",
            description = "Minimal centered dot overlay (touch-passthrough)",
            enabled = false,
            scale = 1.0f,
            opacity = 0.90f,
            position = HudPosition.TOP_LEFT
        ),
        ModuleConfig(
            id = "crosshair_plus",
            name = "Crosshair Plus",
            description = "Crisp centered + reticle overlay (touch-passthrough)",
            enabled = false,
            scale = 1.0f,
            opacity = 0.90f,
            position = HudPosition.TOP_LEFT
        ),
        ModuleConfig(
            id = "keystrokes",
            name = "Keystrokes Visual",
            description = "Static compact WASD visual pill (no input capture)",
            enabled = false,
            scale = 0.95f,
            opacity = 0.75f,
            position = HudPosition.BOTTOM_LEFT
        ),
        ModuleConfig(
            id = "keep_awake",
            name = "Keep Screen On",
            description = "Prevents screen dimming while the HUD overlay is live",
            enabled = false,
            scale = 1.0f,
            opacity = 1.0f,
            position = HudPosition.BOTTOM_RIGHT
        ),
        ModuleConfig(
            id = "low_ram_boost",
            name = "Low-RAM Boost",
            description = "Trims cache, disables animations, and calls GC before launch",
            enabled = true,
            scale = 1.0f,
            opacity = 1.0f,
            position = HudPosition.BOTTOM_RIGHT
        )
    )

    val hudModuleIds: Set<String> = setOf(
        "fps_counter",
        "session_timer",
        "ram_monitor",
        "battery_temp",
        "clock_pill",
        "network_status",
        "free_storage",
        "reach_display",
        "crosshair_plus",
        "keystrokes",
        "keep_awake"
    )
}
