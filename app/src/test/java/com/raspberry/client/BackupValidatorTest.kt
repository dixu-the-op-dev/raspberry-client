package com.raspberry.client

import com.raspberry.client.data.BackupValidator
import com.raspberry.client.data.DefaultData
import com.raspberry.client.data.GraphicsPreset
import com.raspberry.client.data.HudPosition
import com.raspberry.client.data.LauncherSettings
import com.raspberry.client.data.ThemeMode
import com.raspberry.client.data.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorTest {

    @Test
    fun defaultModules_includesAllTwelveNonRootModules() {
        val ids = DefaultData.modules().map { it.id }.toSet()
        assertEquals(12, ids.size)
        assertTrue(ids.contains("ram_monitor"))
        assertTrue(ids.contains("battery_temp"))
        assertTrue(ids.contains("clock_pill"))
        assertTrue(ids.contains("network_status"))
        assertTrue(ids.contains("free_storage"))
        assertTrue(ids.contains("crosshair_plus"))
        assertTrue(ids.contains("keep_awake"))
    }

    @Test
    fun validatePackageName_acceptsValidMinecraftPackage() {
        val result = BackupValidator.validatePackageName("com.mojang.minecraftpe")
        assertTrue(result is ValidationResult.Success)
        assertEquals("com.mojang.minecraftpe", (result as ValidationResult.Success).value)
    }

    @Test
    fun validatePackageName_rejectsInvalidFormats() {
        assertTrue(BackupValidator.validatePackageName("") is ValidationResult.Error)
        assertTrue(BackupValidator.validatePackageName("minecraft") is ValidationResult.Error)
        assertTrue(BackupValidator.validatePackageName("com.mojang.") is ValidationResult.Error)
        assertTrue(BackupValidator.validatePackageName("com..mojang.mc") is ValidationResult.Error)
        assertTrue(BackupValidator.validatePackageName("123.bad.pkg") is ValidationResult.Error)
        assertTrue(BackupValidator.validatePackageName("com.mojang.minecraft pe") is ValidationResult.Error)
    }

    @Test
    fun roundTripBackup_preservesSanitizedSettingsAndModules() {
        val settings = LauncherSettings(
            packageName = "com.mojang.minecraftpe",
            graphicsPreset = GraphicsPreset.BALANCED,
            ramSaverMode = false,
            overlayOpacity = 0.65f,
            themeMode = ThemeMode.LIGHT,
            gameVersionLabel = "1.26.2",
            lastLaunchedMs = 1_700_000_000_000L
        )
        val modules = DefaultData.modules().map {
            if (it.id == "fps_counter") it.copy(scale = 1.25f, position = HudPosition.TOP_RIGHT) else it
        }

        val json = BackupValidator.encodeBackup(settings, modules)
        val decoded = BackupValidator.decodeAndValidateBackup(json)

        assertTrue(decoded is ValidationResult.Success)
        val backup = (decoded as ValidationResult.Success).value
        assertEquals(GraphicsPreset.BALANCED, backup.settings.graphicsPreset)
        assertEquals(false, backup.settings.ramSaverMode)
        assertEquals(0.65f, backup.settings.overlayOpacity, 0.001f)
        assertEquals(ThemeMode.LIGHT, backup.settings.themeMode)
        val fps = backup.modules.first { it.id == "fps_counter" }
        assertEquals(1.25f, fps.scale, 0.001f)
        assertEquals(HudPosition.TOP_RIGHT, fps.position)
    }

    @Test
    fun decodeBackup_rejectsMalformedJson() {
        val res = BackupValidator.decodeAndValidateBackup("{not valid json")
        assertTrue(res is ValidationResult.Error)
    }

    @Test
    fun decodeBackup_rejectsEmptyOrUnsupportedSchema() {
        assertTrue(BackupValidator.decodeAndValidateBackup("   ") is ValidationResult.Error)
        val badSchema = """{"schemaVersion":99,"settings":{},"modules":[]}"""
        assertTrue(BackupValidator.decodeAndValidateBackup(badSchema) is ValidationResult.Error)
    }

    @Test
    fun decodeBackup_clampsOutOfRangeNumericFields() {
        val raw = """
            {
              "schemaVersion": 1,
              "settings": {
                "packageName": "com.mojang.minecraftpe",
                "graphicsPreset": "ULTRA_LITE",
                "ramSaverMode": true,
                "overlayOpacity": 9.9,
                "themeMode": "DARK",
                "gameVersionLabel": "1.26",
                "lastLaunchedMs": -50
              },
              "modules": [
                {
                  "id": "fps_counter",
                  "name": "FPS Counter",
                  "description": "Live FPS",
                  "enabled": true,
                  "scale": 5.0,
                  "opacity": 0.01,
                  "position": "TOP_LEFT"
                }
              ]
            }
        """.trimIndent()

        val result = BackupValidator.decodeAndValidateBackup(raw)
        assertTrue(result is ValidationResult.Success)
        val backup = (result as ValidationResult.Success).value
        assertEquals(1.0f, backup.settings.overlayOpacity, 0.001f)
        assertEquals(0L, backup.settings.lastLaunchedMs)
        val fps = backup.modules.first { it.id == "fps_counter" }
        assertEquals(1.4f, fps.scale, 0.001f)
        assertEquals(0.2f, fps.opacity, 0.001f)
    }

    @Test
    fun decodeBackup_rejectsUnknownPackageFormat() {
        val raw = """
            {
              "schemaVersion": 1,
              "settings": {
                "packageName": "invalid package!",
                "graphicsPreset": "ULTRA_LITE",
                "ramSaverMode": true,
                "overlayOpacity": 0.75,
                "themeMode": "DARK",
                "gameVersionLabel": "1.26",
                "lastLaunchedMs": 0
              },
              "modules": []
            }
        """.trimIndent()
        assertTrue(BackupValidator.decodeAndValidateBackup(raw) is ValidationResult.Error)
    }
}
