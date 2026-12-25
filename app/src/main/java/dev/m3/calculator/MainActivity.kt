package dev.m3.calculator

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.m3.calculator.service.FloatingCalcService
import dev.m3.calculator.ui.AppMode
import dev.m3.calculator.ui.CalcViewModel
import dev.m3.calculator.ui.screens.CalculatorScreen
import dev.m3.calculator.ui.screens.HistoryFullSheet
import dev.m3.calculator.ui.screens.ModeBottomSheet
import dev.m3.calculator.ui.screens.SettingsFullSheet
import dev.m3.calculator.ui.screens.ToolsScreen
import dev.m3.calculator.ui.theme.CalculatorTheme
import dev.m3.calculator.ui.theme.LocalCalcPalette

class MainActivity : ComponentActivity() {

    private val vm: CalcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val ui by vm.ui.collectAsStateWithLifecycle()
            val history by vm.history.collectAsStateWithLifecycle()

            CalculatorTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset,
                reduceMotion = prefs.reduceMotion
            ) {
                val pal = LocalCalcPalette.current

                // Keep system bar icons & screen-awake flag synced live with theme & settings
                LaunchedEffect(pal.isLight) {
                    val style = if (pal.isLight) {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                LaunchedEffect(prefs.keepScreenAwake) {
                    if (prefs.keepScreenAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                val showToast: (String) -> Unit = { msg ->
                    runOnUiThread { Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show() }
                }

                val launchFloating: () -> Unit = {
                    if (!Settings.canDrawOverlays(this@MainActivity)) {
                        showToast("Grant 'Display over other apps' permission")
                        try {
                            startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                            )
                        } catch (_: Throwable) { }
                    } else {
                        try { startService(Intent(this@MainActivity, FloatingCalcService::class.java)) }
                        catch (_: Throwable) { showToast("Could not start overlay") }
                    }
                }

                if (ui.mode == AppMode.STANDARD || ui.mode == AppMode.SCIENTIFIC) {
                    CalculatorScreen(
                        ui = ui,
                        prefs = prefs,
                        vm = vm,
                        onToast = showToast,
                        onLaunchFloating = launchFloating
                    )
                } else {
                    ToolsScreen(
                        ui = ui,
                        prefs = prefs,
                        vm = vm,
                        onToast = showToast
                    )
                }

                if (ui.showModeSheet) {
                    ModeBottomSheet(
                        activeMode = ui.mode,
                        onSelect = { vm.setMode(it) },
                        onLaunchFloating = launchFloating,
                        onDismiss = { vm.setModeSheetVisible(false) }
                    )
                }

                if (ui.showHistorySheet) {
                    HistoryFullSheet(
                        items = history,
                        query = ui.historyQuery,
                        numFormat = prefs.numberFormat,
                        vm = vm,
                        onToast = showToast,
                        onDismiss = { vm.setHistorySheetVisible(false) }
                    )
                }

                if (ui.showSettingsSheet) {
                    SettingsFullSheet(
                        prefs = prefs,
                        vm = vm,
                        onDismiss = { vm.setSettingsSheetVisible(false) }
                    )
                }
            }
        }
    }
}
