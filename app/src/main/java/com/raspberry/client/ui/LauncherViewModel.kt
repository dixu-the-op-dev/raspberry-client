package com.raspberry.client.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.raspberry.client.RaspberryApp
import com.raspberry.client.data.DefaultData
import com.raspberry.client.data.GraphicsPreset
import com.raspberry.client.data.LauncherState
import com.raspberry.client.data.ModuleConfig
import com.raspberry.client.data.ThemeMode
import com.raspberry.client.data.ValidationResult
import com.raspberry.client.overlay.HudOverlayService
import com.raspberry.client.util.InstalledGameInfo
import com.raspberry.client.util.PackageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StatusBanner(
    val message: String,
    val isError: Boolean = false
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as RaspberryApp).repository

    val state: StateFlow<LauncherState> = repository.stateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LauncherState()
        )

    val overlayRunning: StateFlow<Boolean> = HudOverlayService.isRunning

    private val _installedGame = MutableStateFlow(InstalledGameInfo(installed = false))
    val installedGame: StateFlow<InstalledGameInfo> = _installedGame.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(false)
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _statusBanner = MutableStateFlow<StatusBanner?>(null)
    val statusBanner: StateFlow<StatusBanner?> = _statusBanner.asStateFlow()

    init {
        refreshSystemStatus()
        viewModelScope.launch {
            state.collect { launcherState ->
                _installedGame.value = PackageUtils.getInstalledGameInfo(
                    getApplication(),
                    launcherState.settings.packageName
                )
            }
        }
    }

    fun refreshSystemStatus() {
        val ctx = getApplication<Application>()
        _hasOverlayPermission.value = PackageUtils.canDrawOverlays(ctx)
        _installedGame.value = PackageUtils.getInstalledGameInfo(
            ctx,
            state.value.settings.packageName
        )
    }

    fun toggleModule(moduleId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleModule(moduleId, enabled)
        }
    }

    fun updateModule(module: ModuleConfig) {
        viewModelScope.launch {
            repository.updateModule(module)
        }
    }

    fun updateGraphicsPreset(preset: GraphicsPreset) {
        viewModelScope.launch {
            repository.updateGraphicsPreset(preset)
        }
    }

    fun updateRamSaverMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateRamSaverMode(enabled)
        }
    }

    fun updateOverlayOpacity(opacity: Float) {
        viewModelScope.launch {
            repository.updateOverlayOpacity(opacity)
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun updatePackageName(rawPackage: String, onComplete: (ValidationResult<String>) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.updatePackageName(rawPackage)
            if (result is ValidationResult.Success) {
                _installedGame.value = PackageUtils.getInstalledGameInfo(getApplication(), result.value)
                showBanner("Package updated to ${result.value}")
            }
            onComplete(result)
        }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            repository.resetDefaults()
            showBanner("Settings and modules reset to defaults.")
        }
    }

    fun launchMinecraft(context: Context): Boolean {
        val currentState = state.value
        val pkg = currentState.settings.packageName
        val gameInfo = PackageUtils.getInstalledGameInfo(context, pkg)
        _installedGame.value = gameInfo

        if (!gameInfo.installed) {
            return false
        }

        val lowRamEnabled = currentState.modules.any { it.id == "low_ram_boost" && it.enabled }
        if (lowRamEnabled || currentState.settings.ramSaverMode) {
            PackageUtils.trimLauncherMemory(context)
        }

        val anyHudEnabled = currentState.modules.any { it.enabled && it.id in DefaultData.hudModuleIds }
        if (anyHudEnabled && PackageUtils.canDrawOverlays(context)) {
            HudOverlayService.start(context)
        }

        val launchIntent = PackageUtils.getLaunchIntent(context, pkg)
        if (launchIntent != null) {
            viewModelScope.launch {
                repository.recordLaunchTimestamp(System.currentTimeMillis())
            }
            context.startActivity(launchIntent)
            return true
        }
        showBanner("Could not resolve launch activity for $pkg", isError = true)
        return false
    }

    fun toggleHudPreview(context: Context) {
        if (overlayRunning.value) {
            HudOverlayService.stop(context)
            showBanner("Floating HUD stopped.")
            return
        }
        if (!PackageUtils.canDrawOverlays(context)) {
            showBanner("Grant Display Over Other Apps permission first.", isError = true)
            return
        }
        val started = HudOverlayService.start(context)
        if (started) {
            showBanner("Floating HUD overlay started.")
        } else {
            showBanner("Unable to start floating HUD.", isError = true)
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonText = repository.exportBackupJson(state.value)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }
                showBanner("Backup exported successfully.")
            } catch (e: Exception) {
                showBanner("Export failed: ${e.message ?: "I/O error"}", isError = true)
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytes()
                        if (bytes.size > 64 * 1024) {
                            throw IllegalArgumentException("File exceeds 64 KB limit.")
                        }
                        bytes.toString(Charsets.UTF_8)
                    } ?: error("Input stream unavailable")
                }
                when (val result = repository.importBackupJson(raw)) {
                    is ValidationResult.Success -> showBanner("Backup imported & applied.")
                    is ValidationResult.Error -> showBanner(result.message, isError = true)
                }
            } catch (e: Exception) {
                showBanner("Import failed: ${e.message ?: "invalid file"}", isError = true)
            }
        }
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _statusBanner.value = StatusBanner(message = message, isError = isError)
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }
}
