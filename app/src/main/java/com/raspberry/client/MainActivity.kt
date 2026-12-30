package com.raspberry.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.raspberry.client.ui.LauncherViewModel
import com.raspberry.client.ui.components.FloatingPillTabBar
import com.raspberry.client.ui.components.LiquidGlassBackground
import com.raspberry.client.ui.components.MainTab
import com.raspberry.client.ui.screens.HomeScreen
import com.raspberry.client.ui.screens.ModulesScreen
import com.raspberry.client.ui.screens.SettingsScreen
import com.raspberry.client.ui.theme.RaspberryTheme
import com.raspberry.client.ui.theme.RaspberryThemeDefaults
import com.raspberry.client.util.PackageUtils
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RaspberryClientRoot()
        }
    }
}

@Composable
private fun RaspberryClientRoot(vm: LauncherViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val installedGame by vm.installedGame.collectAsStateWithLifecycle()
    val hasOverlayPermission by vm.hasOverlayPermission.collectAsStateWithLifecycle()
    val overlayRunning by vm.overlayRunning.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.HOME.route
    val currentTab = MainTab.entries.firstOrNull { it.route == currentRoute } ?: MainTab.HOME

    // Refresh overlay permission & installed MCPE status whenever user returns to app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            vm.exportBackupToUri(context, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importBackupFromUri(context, uri)
        }
    }

    val packImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/octet-stream")
                setPackage(state.settings.packageName)
                addFlags(
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                )
            }
            try {
                context.startActivity(viewIntent)
                vm.showBanner("Opening pack in Minecraft...")
            } catch (_: Exception) {
                vm.showBanner("Minecraft could not open this file.", isError = true)
            }
        }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200L)
            vm.dismissBanner()
        }
    }

    RaspberryTheme(
        themeMode = state.settings.themeMode,
        ramSaverMode = state.settings.ramSaverMode
    ) {
        val colors = RaspberryThemeDefaults.colors

        LiquidGlassBackground(ramSaverMode = state.settings.ramSaverMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = MainTab.HOME.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(MainTab.HOME.route) {
                        HomeScreen(
                            state = state,
                            installedGame = installedGame,
                            hasOverlayPermission = hasOverlayPermission,
                            overlayRunning = overlayRunning,
                            onLaunchClick = { vm.launchMinecraft(context) },
                            onToggleHudPreview = { vm.toggleHudPreview(context) },
                            onRequestOverlayPermission = {
                                context.startActivity(PackageUtils.createOverlayPermissionIntent(context))
                            },
                            onSavePackageName = { raw, cb -> vm.updatePackageName(raw, cb) }
                        )
                    }
                    composable(MainTab.MODULES.route) {
                        ModulesScreen(
                            state = state,
                            onToggleModule = { id, enabled -> vm.toggleModule(id, enabled) },
                            onUpdateModule = { updated -> vm.updateModule(updated) }
                        )
                    }
                    composable(MainTab.SETTINGS.route) {
                        SettingsScreen(
                            state = state,
                            hasOverlayPermission = hasOverlayPermission,
                            onSelectGraphicsPreset = { vm.updateGraphicsPreset(it) },
                            onToggleRamSaver = { vm.updateRamSaverMode(it) },
                            onRequestOverlayPermission = {
                                context.startActivity(PackageUtils.createOverlayPermissionIntent(context))
                            },
                            onSavePackageName = { raw, cb -> vm.updatePackageName(raw, cb) },
                            onOverlayOpacityChange = { vm.updateOverlayOpacity(it) },
                            onSelectTheme = { vm.updateThemeMode(it) },
                            onImportPack = {
                                packImportLauncher.launch(arrayOf("*/*"))
                            },
                            onExportBackup = {
                                exportLauncher.launch("raspberry-client-backup.json")
                            },
                            onImportBackup = {
                                importLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onResetDefaults = { vm.resetDefaults() }
                        )
                    }
                }

                // Inline frosted status toast banner
                AnimatedVisibility(
                    visible = statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    statusBanner?.let { banner ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (banner.isError) colors.danger.copy(alpha = 0.65f) else colors.border,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { vm.dismissBanner() }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = banner.message,
                                color = if (banner.isError) colors.danger else colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Floating Bottom Pill Tab Bar
                FloatingPillTabBar(
                    currentTab = currentTab,
                    ramSaverMode = state.settings.ramSaverMode,
                    onTabSelected = { target ->
                        if (target != currentTab) {
                            navController.navigate(target.route) {
                                popUpTo(MainTab.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
        }
    }
}
