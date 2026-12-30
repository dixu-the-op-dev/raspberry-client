package com.raspberry.client.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed class ValidationResult<out T> {
    data class Success<T>(val value: T) : ValidationResult<T>()
    data class Error(val message: String) : ValidationResult<Nothing>()
}

object BackupValidator {
    private val packageRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    private val allowedModuleIds = DefaultData.modules().map { it.id }.toSet()
    private val defaultModuleMap = DefaultData.modules().associateBy { it.id }

    const val MAX_BACKUP_BYTES = 64 * 1024 // 64 KB cap to protect low-RAM devices

    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
        encodeDefaults = true
        isLenient = false
    }

    fun validatePackageName(raw: String): ValidationResult<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Error("Package name cannot be empty.")
        }
        if (trimmed.length > 120) {
            return ValidationResult.Error("Package name is too long (max 120 chars).")
        }
        if (!packageRegex.matches(trimmed)) {
            return ValidationResult.Error("Invalid format. Example: com.mojang.minecraftpe")
        }
        return ValidationResult.Success(trimmed)
    }

    fun sanitizeSettings(settings: LauncherSettings): LauncherSettings {
        val validPkg = when (val res = validatePackageName(settings.packageName)) {
            is ValidationResult.Success -> res.value
            is ValidationResult.Error -> LauncherSettings.DEFAULT_PACKAGE_NAME
        }
        val cleanVersion = settings.gameVersionLabel
            .trim()
            .filter { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }
            .take(24)
            .ifEmpty { "1.26" }

        return settings.copy(
            packageName = validPkg,
            overlayOpacity = settings.overlayOpacity.coerceIn(0.2f, 1.0f),
            gameVersionLabel = cleanVersion,
            lastLaunchedMs = settings.lastLaunchedMs.coerceAtLeast(0L)
        )
    }

    fun sanitizeModule(module: ModuleConfig): ModuleConfig? {
        if (module.id !in allowedModuleIds) return null
        val default = defaultModuleMap[module.id] ?: return null
        val cleanName = module.name.trim().take(40).ifEmpty { default.name }
        val cleanDesc = module.description.trim().take(120).ifEmpty { default.description }
        return module.copy(
            name = cleanName,
            description = cleanDesc,
            scale = if (module.scale.isFinite()) module.scale.coerceIn(0.6f, 1.4f) else default.scale,
            opacity = if (module.opacity.isFinite()) module.opacity.coerceIn(0.2f, 1.0f) else default.opacity,
            fovZoom = module.fovZoom.coerceIn(15, 50)
        )
    }

    fun encodeBackup(settings: LauncherSettings, modules: List<ModuleConfig>): String {
        val sanitized = LauncherBackup(
            schemaVersion = 1,
            settings = sanitizeSettings(settings),
            modules = modules.mapNotNull { sanitizeModule(it) }.ifEmpty { DefaultData.modules() }
        )
        return json.encodeToString(sanitized)
    }

    fun decodeAndValidateBackup(rawJson: String): ValidationResult<LauncherBackup> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Error("Backup file is empty.")
        }
        if (trimmed.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return ValidationResult.Error("Backup file exceeds maximum allowed size (64 KB).")
        }

        val parsed = try {
            json.decodeFromString<LauncherBackup>(trimmed)
        } catch (e: SerializationException) {
            return ValidationResult.Error("Invalid backup JSON: ${e.message?.take(80) ?: "malformed structure"}")
        } catch (e: IllegalArgumentException) {
            return ValidationResult.Error("Invalid backup values: ${e.message?.take(80) ?: "check fields"}")
        }

        if (parsed.schemaVersion != 1) {
            return ValidationResult.Error("Unsupported backup schema version: ${parsed.schemaVersion}")
        }

        val pkgValidation = validatePackageName(parsed.settings.packageName)
        if (pkgValidation is ValidationResult.Error) {
            return ValidationResult.Error("Backup packageName invalid: ${pkgValidation.message}")
        }

        val sanitizedSettings = sanitizeSettings(parsed.settings)
        val mergedById = DefaultData.modules().associateBy { it.id }.toMutableMap()
        var validModuleCount = 0
        for (mod in parsed.modules) {
            val clean = sanitizeModule(mod)
            if (clean != null) {
                mergedById[clean.id] = clean
                validModuleCount++
            }
        }
        if (parsed.modules.isNotEmpty() && validModuleCount == 0) {
            return ValidationResult.Error("Backup contains no recognized Raspberry Client modules.")
        }

        val orderedModules = DefaultData.modules().map { mergedById[it.id] ?: it }
        return ValidationResult.Success(
            LauncherBackup(
                schemaVersion = 1,
                settings = sanitizedSettings,
                modules = orderedModules
            )
        )
    }
}
